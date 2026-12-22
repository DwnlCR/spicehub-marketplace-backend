package br.com.dwnl.spicehub.orders.application.exception;

public class EmptyCartException extends RuntimeException {
    public EmptyCartException() {
        super("Cannot create an order from an empty cart");
    }
}
