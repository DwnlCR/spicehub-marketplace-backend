package br.com.dwnl.spicehub.orders.domain.model;

import br.com.dwnl.spicehub.orders.domain.exception.InvalidOrderException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    private final UUID userId = UUID.randomUUID();

    private OrderItem createItem(int quantity, String price) {
        return OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Canela",
                100,
                "G",
                quantity,
                new BigDecimal(price)
        );
    }

    @Test
    void shouldCreateOrder() {
        OrderItem firstItem = createItem(2, "12.50");
        OrderItem secondItem = createItem(3, "10.00");

        Order order = Order.create(
                userId,
                List.of(firstItem, secondItem)
        );

        assertNotNull(order.getId());
        assertEquals(userId, order.getUserId());
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus());
        assertEquals(2, order.getItems().size());
        assertEquals(new BigDecimal("55.00"), order.getTotalAmount());
        assertNotNull(order.getCreatedAt());
        assertEquals(order.getCreatedAt(), order.getUpdatedAt());
    }

    @Test
    void shouldRestoreOrder() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.now().minusSeconds(60);
        Instant updatedAt = Instant.now();

        Order order = Order.restore(
                id,
                userId,
                List.of(createItem(2, "12.50")),
                OrderStatus.PAID,
                createdAt,
                updatedAt
        );

        assertEquals(id, order.getId());
        assertEquals(userId, order.getUserId());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(createdAt, order.getCreatedAt());
        assertEquals(updatedAt, order.getUpdatedAt());
        assertEquals(new BigDecimal("25.00"), order.getTotalAmount());
    }

    @Test
    void shouldRejectEmptyOrder() {
        assertThrows(InvalidOrderException.class, () ->
                Order.create(userId, List.of())
        );
    }

    @Test
    void shouldRejectNullItems() {
        assertThrows(InvalidOrderException.class, () ->
                Order.create(userId, null)
        );
    }

    @Test
    void shouldRejectNullOrderItem() {
        List<OrderItem> items = Arrays.asList(
                createItem(1, "10.00"),
                null
        );

        assertThrows(InvalidOrderException.class, () ->
                Order.create(userId, items)
        );
    }

    @Test
    void shouldRejectDuplicateVariants() {
        OrderItem firstItem = createItem(1, "10.00");

        OrderItem secondItem = OrderItem.create(
                UUID.randomUUID(),
                firstItem.getProductId(),
                firstItem.getVariantId(),
                firstItem.getProductName(),
                firstItem.getVariantQuantity(),
                firstItem.getMeasurementUnit(),
                2,
                firstItem.getUnitPrice()
        );

        assertThrows(InvalidOrderException.class, () ->
                Order.create(userId, List.of(firstItem, secondItem))
        );
    }

    @Test
    void shouldRejectInvalidTimestamps() {
        Instant createdAt = Instant.now();
        Instant updatedAt = createdAt.minusSeconds(60);

        assertThrows(InvalidOrderException.class, () ->
                Order.restore(
                        UUID.randomUUID(),
                        userId,
                        List.of(createItem(1, "10.00")),
                        OrderStatus.PENDING_PAYMENT,
                        createdAt,
                        updatedAt
                )
        );
    }

    @Test
    void shouldPreventItemsModification() {
        Order order = Order.create(
                userId,
                List.of(createItem(1, "10.00"))
        );

        assertThrows(UnsupportedOperationException.class, () ->
                order.getItems().add(createItem(2, "15.00"))
        );
    }

    @Test
    void shouldProtectOrderFromExternalListModification() {
        List<OrderItem> items = new ArrayList<>();
        items.add(createItem(1, "10.00"));

        Order order = Order.create(userId, items);

        items.clear();

        assertEquals(1, order.getItems().size());
        assertEquals(new BigDecimal("10.00"), order.getTotalAmount());
    }
}