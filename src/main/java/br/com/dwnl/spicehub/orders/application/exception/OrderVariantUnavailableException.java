package br.com.dwnl.spicehub.orders.application.exception;

import java.util.UUID;

public class OrderVariantUnavailableException extends RuntimeException {
    public OrderVariantUnavailableException(UUID variantId) {
        super("Product variant is unavailable: " + variantId);
    }
}
