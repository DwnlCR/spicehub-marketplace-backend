package br.com.dwnl.spicehub.orders.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderProductSnapshot(
        UUID productId,
        UUID variantId,
        String productName,
        int variantQuantity,
        String measurementUnit,
        BigDecimal unitPrice,
        boolean available
        ){
}
