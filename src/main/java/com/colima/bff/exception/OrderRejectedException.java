package com.colima.bff.exception;

public class OrderRejectedException extends RuntimeException {

    private final String reason;
    private final String orderId;

    public OrderRejectedException(String reason, String orderId) {
        super("The order operation was rejected");
        this.reason = reason;
        this.orderId = orderId;
    }

    public String reason() {
        return reason;
    }

    public String orderId() {
        return orderId;
    }
}
