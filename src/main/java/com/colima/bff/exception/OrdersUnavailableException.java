package com.colima.bff.exception;

public class OrdersUnavailableException extends RuntimeException {

    public OrdersUnavailableException(Throwable cause) {
        super("Orders are not available; retry with the same Idempotency-Key", cause);
    }
}
