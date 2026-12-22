package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.orders.application.exception.OrderNotFoundException;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetOrderUseCase {

    private final OrderRepository orderRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional(readOnly = true)
    public Order execute(UUID orderId){
        UUID userId = currentUserProvider.getCurrentUser().id();

        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
