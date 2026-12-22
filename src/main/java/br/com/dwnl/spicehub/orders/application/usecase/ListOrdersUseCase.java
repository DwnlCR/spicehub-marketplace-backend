package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.orders.application.dto.OrderPage;
import br.com.dwnl.spicehub.orders.application.exception.InvalidOrderPaginationException;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ListOrdersUseCase {

    private static final int MAX_PAGE_SIZE = 100;

    private final OrderRepository orderRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public OrderPage execute(int page, int size){
        if (page < 0){
            throw new InvalidOrderPaginationException("Page must be greater than or equal to zero");
        }

        if (size <= 0 || size > MAX_PAGE_SIZE){
            throw new InvalidOrderPaginationException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }

        UUID userId = currentUserProvider.getCurrentUser().id();

        List<Order> orders = orderRepository.findByUserId(userId, page, size);

        long totalElements = orderRepository.countByUserId(userId);
        long totalPages = Math.ceilDiv(totalElements, size);

        return new OrderPage(orders, page, size, totalElements, totalPages);
    }
}
