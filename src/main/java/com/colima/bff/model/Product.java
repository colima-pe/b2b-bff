package com.colima.bff.model;

import java.math.BigDecimal;

public record Product(
        long id,
        String sku,
        String name,
        String description,
        Brand brand,
        String category,
        String unit,
        BigDecimal price,
        int minQuantity,
        int availableStock,
        String imageUrl) {
}
