package com.colima.bff.exception;

public class NotificationsUnavailableException extends RuntimeException {

    public NotificationsUnavailableException(Throwable cause) {
        super("Notifications are not available", cause);
    }
}
