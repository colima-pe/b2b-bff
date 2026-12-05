package com.colima.bff.exception;

public class LoginUnavailableException extends RuntimeException {

    public LoginUnavailableException(Throwable cause) {
        super("Login service is unavailable", cause);
    }
}
