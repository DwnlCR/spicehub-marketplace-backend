package br.com.dwnl.spicehub.orders.presentation.http.dto;

import br.com.dwnl.spicehub.orders.domain.model.OrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID cartItemId,
        UUID productId,
        UUID variantId,
        String productName,
        int variantQuantity,
        String measurementUnit,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {

    public static OrderItemResponse from(OrderItem item){
        return new OrderItemResponse(
                item.getId(),
                item.getCartItemId(),
                item.getProductId(),
                item.getVariantId(),
                item.getProductName(),
                item.getVariantQuantity(),
                item.getMeasurementUnit(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }
}
