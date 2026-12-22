package br.com.dwnl.spicehub.orders.application.dto;

import br.com.dwnl.spicehub.orders.domain.model.Order;

import java.util.List;

public record OrderPage(
        List<Order> content,
        int page,
        int size,
        long totalElements,
        long totalPages
) {
}
