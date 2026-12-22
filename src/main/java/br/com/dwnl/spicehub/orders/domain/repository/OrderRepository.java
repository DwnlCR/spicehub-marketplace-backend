package br.com.dwnl.spicehub.orders.domain.repository;

import br.com.dwnl.spicehub.orders.domain.model.Order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(UUID id);

    Optional<Order> findByIdAndUserId(UUID id, UUID userId);

    List<Order> findByUserId(UUID userId, int page, int size);

    long countByUserId(UUID userId);
}
