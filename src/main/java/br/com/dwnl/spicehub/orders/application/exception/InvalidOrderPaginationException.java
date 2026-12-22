package br.com.dwnl.spicehub.orders.application.exception;

public class InvalidOrderPaginationException extends RuntimeException {
    public InvalidOrderPaginationException(String message) {
        super(message);
    }
}
