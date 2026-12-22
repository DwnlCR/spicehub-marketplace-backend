package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.cart.domain.model.Cart;
import br.com.dwnl.spicehub.cart.domain.model.CartItem;
import br.com.dwnl.spicehub.cart.domain.repository.CartRepository;
import br.com.dwnl.spicehub.identity.application.model.AuthenticatedUser;
import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.identity.domain.model.RoleName;
import br.com.dwnl.spicehub.orders.application.dto.CreateOrderCommand;
import br.com.dwnl.spicehub.orders.application.dto.OrderProductSnapshot;
import br.com.dwnl.spicehub.orders.application.exception.EmptyCartException;
import br.com.dwnl.spicehub.orders.application.exception.InvalidOrderSelectionException;
import br.com.dwnl.spicehub.orders.application.exception.OrderVariantNotFoundException;
import br.com.dwnl.spicehub.orders.application.exception.OrderVariantUnavailableException;
import br.com.dwnl.spicehub.orders.application.port.OrderProductQueryPort;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderStatus;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateOrderUseCaseTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private OrderProductQueryPort orderProductQueryPort;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private CreateOrderUseCase useCase;

    private UUID userId;
    private UUID productId;
    private UUID variantId;

    @BeforeEach
    void setUp() {
        useCase = new CreateOrderUseCase(
                orderRepository,
                cartRepository,
                orderProductQueryPort,
                currentUserProvider
        );

        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();
    }

    @Test
    void shouldCreateOrderWithSelectedItemsOnly() {
        mockAuthenticatedUser();

        UUID unselectedVariantId = UUID.randomUUID();

        Cart cart = Cart.create(userId);
        cart.addItem(variantId, 2);
        cart.addItem(unselectedVariantId, 3);

        CartItem selectedItem = cart.getItems().stream()
                .filter(item -> item.getVariantId().equals(variantId))
                .findFirst()
                .orElseThrow();

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        when(orderProductQueryPort.findByVariantId(variantId))
                .thenReturn(Optional.of(snapshot(true)));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0, Order.class));

        Order order = useCase.execute(
                new CreateOrderCommand(List.of(selectedItem.getId()))
        );

        assertEquals(userId, order.getUserId());
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus());
        assertEquals(1, order.getItems().size());
        assertEquals(selectedItem.getId(), order.getItems().getFirst().getCartItemId());
        assertEquals(variantId, order.getItems().getFirst().getVariantId());
        assertEquals(productId, order.getItems().getFirst().getProductId());
        assertEquals(2, order.getItems().getFirst().getQuantity());
        assertEquals(new BigDecimal("25.00"), order.getTotalAmount());

        verify(orderRepository).save(order);

        verify(orderProductQueryPort, never())
                .findByVariantId(unselectedVariantId);

        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void shouldPreserveCartAfterOrderCreation() {
        mockAuthenticatedUser();

        Cart cart = Cart.create(userId);
        cart.addItem(variantId, 2);

        UUID cartItemId = cart.getItems().getFirst().getId();
        Instant updatedAt = cart.getUpdatedAt();

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        when(orderProductQueryPort.findByVariantId(variantId))
                .thenReturn(Optional.of(snapshot(true)));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0, Order.class));

        useCase.execute(
                new CreateOrderCommand(List.of(cartItemId))
        );

        assertEquals(1, cart.getItems().size());
        assertEquals(cartItemId, cart.getItems().getFirst().getId());
        assertEquals(2, cart.getItems().getFirst().getQuantity());
        assertEquals(updatedAt, cart.getUpdatedAt());

        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void shouldRejectNullCommand() {
        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(null)
        );

        verifyNoInteractions(
                orderRepository,
                cartRepository,
                orderProductQueryPort,
                currentUserProvider
        );
    }

    @Test
    void shouldRejectNullSelection() {
        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(new CreateOrderCommand(null))
        );

        verifyNoInteractions(
                orderRepository,
                cartRepository,
                orderProductQueryPort
        );
    }

    @Test
    void shouldRejectEmptySelection() {
        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(List.of())
                )
        );

        verifyNoInteractions(
                orderRepository,
                cartRepository,
                orderProductQueryPort
        );
    }

    @Test
    void shouldRejectNullCartItemId() {
        List<UUID> selectedIds = Arrays.asList(
                UUID.randomUUID(),
                null
        );

        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(selectedIds)
                )
        );

        verifyNoInteractions(
                orderRepository,
                cartRepository,
                orderProductQueryPort
        );
    }

    @Test
    void shouldRejectDuplicateCartItemIds() {
        UUID cartItemId = UUID.randomUUID();

        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(
                                List.of(cartItemId, cartItemId)
                        )
                )
        );

        verifyNoInteractions(
                orderRepository,
                cartRepository,
                orderProductQueryPort
        );
    }

    @Test
    void shouldRejectNonexistentCart() {
        mockAuthenticatedUser();

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                EmptyCartException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(List.of(UUID.randomUUID()))
                )
        );

        verifyNoInteractions(orderRepository, orderProductQueryPort);
    }

    @Test
    void shouldRejectEmptyCart() {
        mockAuthenticatedUser();

        Cart cart = Cart.create(userId);

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        assertThrows(
                EmptyCartException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(List.of(UUID.randomUUID()))
                )
        );

        verifyNoInteractions(orderRepository, orderProductQueryPort);
    }

    @Test
    void shouldRejectItemsFromAnotherCart() {
        mockAuthenticatedUser();

        Cart cart = Cart.create(userId);
        cart.addItem(variantId, 2);

        Cart anotherCart = Cart.create(UUID.randomUUID());
        anotherCart.addItem(variantId, 1);

        UUID anotherCartItemId = anotherCart.getItems().getFirst().getId();

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        assertThrows(
                InvalidOrderSelectionException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(List.of(anotherCartItemId))
                )
        );

        verifyNoInteractions(orderRepository, orderProductQueryPort);
    }

    @Test
    void shouldRejectNonexistentVariant() {
        mockAuthenticatedUser();

        Cart cart = Cart.create(userId);
        cart.addItem(variantId, 2);

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        when(orderProductQueryPort.findByVariantId(variantId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderVariantNotFoundException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(
                                List.of(cart.getItems().getFirst().getId())
                        )
                )
        );

        verifyNoInteractions(orderRepository);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void shouldRejectUnavailableVariant() {
        mockAuthenticatedUser();

        Cart cart = Cart.create(userId);
        cart.addItem(variantId, 2);

        when(cartRepository.findByUserId(userId))
                .thenReturn(Optional.of(cart));

        when(orderProductQueryPort.findByVariantId(variantId))
                .thenReturn(Optional.of(snapshot(false)));

        assertThrows(
                OrderVariantUnavailableException.class,
                () -> useCase.execute(
                        new CreateOrderCommand(
                                List.of(cart.getItems().getFirst().getId())
                        )
                )
        );

        verifyNoInteractions(orderRepository);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    private void mockAuthenticatedUser() {
        when(currentUserProvider.getCurrentUser())
                .thenReturn(new AuthenticatedUser(
                        userId,
                        "user@example.com",
                        Set.of(RoleName.USER)
                ));
    }

    private OrderProductSnapshot snapshot(boolean available) {
        return new OrderProductSnapshot(
                productId,
                variantId,
                "Canela",
                100,
                "G",
                new BigDecimal("12.50"),
                available
        );
    }
}