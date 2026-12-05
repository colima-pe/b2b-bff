package com.colima.bff.model;

import java.util.List;

public record NotificationPage(List<Notification> items, int page, int size, long totalItems, int totalPages,
                               long unread) {
}
