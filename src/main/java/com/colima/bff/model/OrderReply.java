package com.colima.bff.model;

import com.colima.bff.model.enums.Result;

import java.util.UUID;

public record OrderReply(
        UUID sourceId,
        String type,
        String orderId,
        String confirmationId,
        Result result,
        String reason,
        Order order) {
}
