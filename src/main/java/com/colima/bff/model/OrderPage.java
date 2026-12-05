package com.colima.bff.model;

import java.util.List;

public record OrderPage(List<Order> items, int page, int size, long totalItems, int totalPages) {
}
