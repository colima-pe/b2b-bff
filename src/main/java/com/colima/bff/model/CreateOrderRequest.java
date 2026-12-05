package com.colima.bff.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @Positive long storeId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Line> lines) {

    public record Line(@Positive long productId, @Positive int quantity) {
    }
}
