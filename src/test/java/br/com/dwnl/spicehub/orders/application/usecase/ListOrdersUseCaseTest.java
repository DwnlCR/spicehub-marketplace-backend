package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.identity.application.model.AuthenticatedUser;
import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.orders.application.dto.OrderPage;
import br.com.dwnl.spicehub.orders.application.exception.InvalidOrderPaginationException;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ListOrdersUseCaseTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AuthenticatedUser authenticatedUser;

    private ListOrdersUseCase useCase;

    private UUID userId;

    @BeforeEach
    void setUp() {
        useCase = new ListOrdersUseCase(
                orderRepository,
                currentUserProvider
        );

        userId = UUID.randomUUID();
    }

    @Test
    void shouldReturnPaginatedOrders() {
        mockAuthenticatedUser();

        List<Order> orders = List.of(
                createOrder(),
                createOrder()
        );

        when(orderRepository.findByUserId(userId, 0, 2))
                .thenReturn(orders);

        when(orderRepository.countByUserId(userId))
                .thenReturn(5L);

        OrderPage result = useCase.execute(0, 2);

        assertEquals(orders, result.content());
        assertEquals(0, result.page());
        assertEquals(2, result.size());
        assertEquals(5L, result.totalElements());
        assertEquals(3L, result.totalPages());

        verify(orderRepository).findByUserId(userId, 0, 2);
        verify(orderRepository).countByUserId(userId);
    }

    @Test
    void shouldReturnEmptyPageWhenUserHasNoOrders() {
        mockAuthenticatedUser();

        when(orderRepository.findByUserId(userId, 0, 10))
                .thenReturn(List.of());

        when(orderRepository.countByUserId(userId))
                .thenReturn(0L);

        OrderPage result = useCase.execute(0, 10);

        assertTrue(result.content().isEmpty());
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        assertEquals(0L, result.totalElements());
        assertEquals(0L, result.totalPages());
    }

    @Test
    void shouldReturnEmptyPageWhenPageExceedsTotalPages() {
        mockAuthenticatedUser();

        when(orderRepository.findByUserId(userId, 5, 10))
                .thenReturn(List.of());

        when(orderRepository.countByUserId(userId))
                .thenReturn(15L);

        OrderPage result = useCase.execute(5, 10);

        assertTrue(result.content().isEmpty());
        assertEquals(5, result.page());
        assertEquals(15L, result.totalElements());
        assertEquals(2L, result.totalPages());
    }

    @Test
    void shouldCalculateTotalPagesWithoutRemainder() {
        mockAuthenticatedUser();

        when(orderRepository.findByUserId(userId, 0, 2))
                .thenReturn(List.of(createOrder(), createOrder()));

        when(orderRepository.countByUserId(userId))
                .thenReturn(10L);

        OrderPage result = useCase.execute(0, 2);

        assertEquals(5L, result.totalPages());
    }

    @Test
    void shouldRejectNegativePage() {
        assertThrows(
                InvalidOrderPaginationException.class,
                () -> useCase.execute(-1, 10)
        );

        verifyNoInteractions(orderRepository, currentUserProvider);
    }

    @Test
    void shouldRejectZeroPageSize() {
        assertThrows(
                InvalidOrderPaginationException.class,
                () -> useCase.execute(0, 0)
        );

        verifyNoInteractions(orderRepository, currentUserProvider);
    }

    @Test
    void shouldRejectNegativePageSize() {
        assertThrows(
                InvalidOrderPaginationException.class,
                () -> useCase.execute(0, -1)
        );

        verifyNoInteractions(orderRepository, currentUserProvider);
    }

    @Test
    void shouldRejectPageSizeAboveMaximum() {
        assertThrows(
                InvalidOrderPaginationException.class,
                () -> useCase.execute(0, 101)
        );

        verifyNoInteractions(orderRepository, currentUserProvider);
    }

    @Test
    void shouldAcceptMaximumPageSize() {
        mockAuthenticatedUser();

        when(orderRepository.findByUserId(userId, 0, 100))
                .thenReturn(List.of());

        when(orderRepository.countByUserId(userId))
                .thenReturn(0L);

        OrderPage result = useCase.execute(0, 100);

        assertEquals(100, result.size());

        verify(orderRepository).findByUserId(userId, 0, 100);
    }

    private void mockAuthenticatedUser() {
        when(authenticatedUser.id()).thenReturn(userId);

        when(currentUserProvider.getCurrentUser())
                .thenReturn(authenticatedUser);
    }

    private Order createOrder() {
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

        return Order.create(userId, List.of(item));
    }
}