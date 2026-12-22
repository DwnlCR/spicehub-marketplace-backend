package br.com.dwnl.spicehub.orders.presentation.http.dto;

import br.com.dwnl.spicehub.orders.application.dto.OrderPage;

import java.util.List;

public record OrderPageResponse(
        List<OrderResponse> content,
        int page,
        int size,
        long totalElements,
        long totalPages
) {

    public static OrderPageResponse from(OrderPage orderPage){
        return new OrderPageResponse(
                orderPage.content().stream()
                        .map(OrderResponse::from)
                        .toList(),
                orderPage.page(),
                orderPage.size(),
                orderPage.totalElements(),
                orderPage.totalPages()
        );
    }
}
