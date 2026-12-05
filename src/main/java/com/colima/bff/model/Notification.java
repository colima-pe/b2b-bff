package com.colima.bff.model;

import java.time.Instant;

public record Notification(
        long id, String type, String orderId, String title, String message, Instant createdAt, boolean read) {
}
