package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.identity.application.model.AuthenticatedUser;
import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.orders.application.exception.OrderNotFoundException;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderItem;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GetOrderUseCaseTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AuthenticatedUser authenticatedUser;

    private GetOrderUseCase useCase;

    private UUID userId;

    @BeforeEach
    void setUp() {
        useCase = new GetOrderUseCase(
                orderRepository,
                currentUserProvider
        );

        userId = UUID.randomUUID();

        when(authenticatedUser.id()).thenReturn(userId);

        when(currentUserProvider.getCurrentUser())
                .thenReturn(authenticatedUser);
    }

    @Test
    void shouldReturnOrderBelongingToAuthenticatedUser() {
        Order order = createOrder(userId);

        when(orderRepository.findByIdAndUserId(order.getId(), userId))
                .thenReturn(Optional.of(order));

        Order result = useCase.execute(order.getId());

        assertSame(order, result);
        assertEquals(userId, result.getUserId());

        verify(orderRepository)
                .findByIdAndUserId(order.getId(), userId);

        verifyNoMoreInteractions(orderRepository);
    }

    @Test
    void shouldRejectNonexistentOrder() {
        UUID orderId = UUID.randomUUID();

        when(orderRepository.findByIdAndUserId(orderId, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> useCase.execute(orderId)
        );

        verify(orderRepository)
                .findByIdAndUserId(orderId, userId);

        verifyNoMoreInteractions(orderRepository);
    }

    @Test
    void shouldRejectOrderBelongingToAnotherUser() {
        Order anotherUserOrder = createOrder(UUID.randomUUID());

        when(orderRepository.findByIdAndUserId(
                anotherUserOrder.getId(), userId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> useCase.execute(anotherUserOrder.getId())
        );

        verify(orderRepository)
                .findByIdAndUserId(anotherUserOrder.getId(), userId);

        verifyNoMoreInteractions(orderRepository);
    }

    private Order createOrder(UUID ownerId) {
        OrderItem item = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Canela",
                100,
                "G",
                2,
                new BigDecimal("12.50")
        );

        return Order.create(ownerId, List.of(item));
    }
}