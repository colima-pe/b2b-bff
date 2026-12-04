package com.colima.bff.exception;

public class StoreAccessDeniedException extends RuntimeException {

    public StoreAccessDeniedException() {
        super("The store does not belong to the user");
    }
}
