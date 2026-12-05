package com.colima.bff.model;

import jakarta.validation.constraints.Positive;

public record CancelOrderRequest(@Positive long storeId) {
}
