package br.com.dwnl.spicehub.orders.application.exception;

import java.util.UUID;

public class OrderVariantNotFoundException extends RuntimeException {
    public OrderVariantNotFoundException(UUID variantId) {
        super("Product variant not found: " + variantId);
    }
}
