package br.com.dwnl.spicehub.orders.infrastructure.persistence.adapter;

import br.com.dwnl.spicehub.catalog.domain.storage.ImageStorage;
import br.com.dwnl.spicehub.config.PostgresTestContainerConfig;
import br.com.dwnl.spicehub.config.RedisTestContainerConfig;
import br.com.dwnl.spicehub.identity.infrastructure.persistence.entity.UserEntity;
import br.com.dwnl.spicehub.identity.infrastructure.persistence.repository.SpringDataUserRepository;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderItem;
import br.com.dwnl.spicehub.orders.domain.model.OrderStatus;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import({
        PostgresTestContainerConfig.class,
        RedisTestContainerConfig.class
})
class JpaOrderRepositoryAdapterIT {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SpringDataUserRepository userRepository;

    @MockitoBean
    private ImageStorage imageStorage;

    @Test
    void shouldSaveOrderWithItems() {
        UUID userId = createUser();

        OrderItem firstItem = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Canela",
                100,
                "G",
                2,
                new BigDecimal("12.50")
        );

        OrderItem secondItem = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Camomila",
                200,
                "G",
                3,
                new BigDecimal("10.00")
        );

        Order order = Order.create(
                userId,
                List.of(firstItem, secondItem)
        );

        Order savedOrder = orderRepository.save(order);

        assertEquals(order.getId(), savedOrder.getId());
        assertEquals(userId, savedOrder.getUserId());
        assertEquals(2, savedOrder.getItems().size());
        assertEquals(
                new BigDecimal("55.00"),
                savedOrder.getTotalAmount()
        );

        Order persistedOrder = orderRepository.findById(order.getId())
                .orElseThrow();

        assertEquals(order.getId(), persistedOrder.getId());
        assertEquals(userId, persistedOrder.getUserId());
        assertEquals(
                OrderStatus.PENDING_PAYMENT,
                persistedOrder.getStatus()
        );

        assertEquals(2, persistedOrder.getItems().size());

        assertEquals(
                new BigDecimal("55.00"),
                persistedOrder.getTotalAmount()
        );

        OrderItem persistedFirstItem = persistedOrder.getItems()
                .stream()
                .filter(item -> item.getId().equals(firstItem.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(
                firstItem.getVariantId(),
                persistedFirstItem.getVariantId()
        );

        assertEquals("Canela", persistedFirstItem.getProductName());
        assertEquals(2, persistedFirstItem.getQuantity());

        assertEquals(
                new BigDecimal("12.50"),
                persistedFirstItem.getUnitPrice()
        );

        assertEquals(
                new BigDecimal("25.00"),
                persistedFirstItem.getSubtotal()
        );

        OrderItem persistedSecondItem = persistedOrder.getItems()
                .stream()
                .filter(item -> item.getId().equals(secondItem.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals("Camomila", persistedSecondItem.getProductName());
        assertEquals(3, persistedSecondItem.getQuantity());

        assertEquals(
                new BigDecimal("30.00"),
                persistedSecondItem.getSubtotal()
        );
    }

    private UUID createUser() {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();

        UserEntity user = new UserEntity(
                userId,
                "Order Integration User",
                "order-" + userId + "@example.com",
                "test-password-hash",
                true,
                true,
                Set.of(),
                now,
                now
        );

        userRepository.saveAndFlush(user);

        return userId;
    }


    @Test
    void shouldFindOrderOnlyForItsOwner() {
        UUID ownerId = createUser();
        UUID anotherUserId = createUser();

        OrderItem item = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Chá Verde",
                100,
                "GRAM",
                2,
                new BigDecimal("15.00")
        );

        Order order = Order.create(
                ownerId,
                List.of(item)
        );

        orderRepository.save(order);

        Order foundById = orderRepository.findById(order.getId())
                .orElseThrow();

        Order foundByOwner = orderRepository.findByIdAndUserId(
                order.getId(),
                ownerId
        ).orElseThrow();

        assertEquals(order.getId(), foundById.getId());
        assertEquals(ownerId, foundById.getUserId());

        assertEquals(order.getId(), foundByOwner.getId());
        assertEquals(ownerId, foundByOwner.getUserId());

        assertTrue(
                orderRepository.findByIdAndUserId(
                        order.getId(),
                        anotherUserId
                ).isEmpty()
        );

        assertTrue(
                orderRepository.findByIdAndUserId(
                        UUID.randomUUID(),
                        ownerId
                ).isEmpty()
        );
    }


    @Test
    void shouldListOrdersWithPaginationAndCountOnlyUserOrders() {
        UUID userId = createUser();
        UUID anotherUserId = createUser();

        Order oldestOrder = createOrderAt(
                userId,
                Instant.parse("2026-01-01T10:00:00Z")
        );

        Order middleOrder = createOrderAt(
                userId,
                Instant.parse("2026-01-01T11:00:00Z")
        );

        Order newestOrder = createOrderAt(
                userId,
                Instant.parse("2026-01-01T12:00:00Z")
        );

        Order anotherUserOrder = createOrderAt(
                anotherUserId,
                Instant.parse("2026-01-01T13:00:00Z")
        );

        orderRepository.save(oldestOrder);
        orderRepository.save(middleOrder);
        orderRepository.save(newestOrder);
        orderRepository.save(anotherUserOrder);

        assertEquals(3L, orderRepository.countByUserId(userId));
        assertEquals(1L, orderRepository.countByUserId(anotherUserId));

        List<Order> firstPage = orderRepository.findByUserId(userId, 0, 2);
        List<Order> secondPage = orderRepository.findByUserId(userId, 1, 2);
        List<Order> thirdPage = orderRepository.findByUserId(userId, 2, 2);

        assertEquals(
                List.of(newestOrder.getId(), middleOrder.getId()),
                firstPage.stream().map(Order::getId).toList()
        );

        assertEquals(
                List.of(oldestOrder.getId()),
                secondPage.stream().map(Order::getId).toList()
        );

        assertTrue(thirdPage.isEmpty());

        assertTrue(
                firstPage.stream()
                        .allMatch(order -> order.getUserId().equals(userId))
        );

        assertTrue(
                secondPage.stream()
                        .allMatch(order -> order.getUserId().equals(userId))
        );
    }


    @Test
    void shouldReturnEmptyListAndZeroCountForUserWithoutOrders() {
        UUID userId = createUser();

        List<Order> orders = orderRepository.findByUserId(
                userId,
                0,
                10
        );

        long total = orderRepository.countByUserId(userId);

        assertTrue(orders.isEmpty());
        assertEquals(0L, total);
    }


    @Test
    void shouldOrderByIdDescendingWhenCreationDatesAreEqual() {
        UUID userId = createUser();

        Instant createdAt = Instant.parse("2026-01-01T10:00:00Z");

        OrderItem firstItem = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Canela",
                100,
                "G",
                1,
                new BigDecimal("10.00")
        );

        OrderItem secondItem = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Camomila",
                200,
                "G",
                1,
                new BigDecimal("20.00")
        );

        Order lowerIdOrder = Order.restore(
                UUID.fromString("00000000-0000-0000-0000-000000000011"),
                userId,
                List.of(firstItem),
                OrderStatus.PENDING_PAYMENT,
                createdAt,
                createdAt
        );

        Order higherIdOrder = Order.restore(
                UUID.fromString("00000000-0000-0000-0000-000000000012"),
                userId,
                List.of(secondItem),
                OrderStatus.PENDING_PAYMENT,
                createdAt,
                createdAt
        );

        orderRepository.save(lowerIdOrder);
        orderRepository.save(higherIdOrder);

        List<Order> orders = orderRepository.findByUserId(
                userId,
                0,
                2
        );

        assertEquals(
                List.of(higherIdOrder.getId(), lowerIdOrder.getId()),
                orders.stream().map(Order::getId).toList()
        );

        assertTrue(
                orders.stream()
                        .allMatch(order -> order.getCreatedAt().equals(createdAt))
        );
    }


    private Order createOrderAt(UUID userId, Instant createdAt) {
        OrderItem item = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Canela",
                100,
                "G",
                1,
                new BigDecimal("12.50")
        );

        return Order.restore(
                UUID.randomUUID(),
                userId,
                List.of(item),
                OrderStatus.PENDING_PAYMENT,
                createdAt,
                createdAt
        );
    }
}
