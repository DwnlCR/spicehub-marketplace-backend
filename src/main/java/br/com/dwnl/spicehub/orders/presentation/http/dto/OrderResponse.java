package br.com.dwnl.spicehub.orders.presentation.http.dto;

import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID userId,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        OrderStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    public static OrderResponse from(Order order){
        return new OrderResponse(order.getId(),
        order.getUserId(),
        order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList(),
        order.getTotalAmount(),
        order.getStatus(),
        order.getCreatedAt(),
        order.getUpdatedAt());
    }
}
