package br.com.dwnl.spicehub.orders.application.exception;

public class InvalidOrderSelectionException extends RuntimeException {
    public InvalidOrderSelectionException(String message) {
        super(message);
    }
}
