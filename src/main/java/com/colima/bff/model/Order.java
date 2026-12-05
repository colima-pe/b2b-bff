package com.colima.bff.model;

import com.colima.bff.model.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Order(
        String orderId,
        long storeId,
        String countryCode,
        OrderStatus status,
        String currency,
        BigDecimal total,
        List<Line> lines,
        Instant createdAt,
        Instant expiresAt,
        Instant confirmedAt,
        Instant cancelledAt,
        String cancellationReason,
        String rejectionReason,
        Confirmation confirmation) {

    public record Line(long productId, String sku, String name, int quantity, BigDecimal unitPrice,
                       BigDecimal lineTotal) {
    }

    public record Confirmation(String confirmationId, String result, String reason) {
    }
}
