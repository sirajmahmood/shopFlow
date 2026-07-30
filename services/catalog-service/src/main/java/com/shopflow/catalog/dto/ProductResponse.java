package com.shopflow.catalog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        String currency,
        Long categoryId,
        String categoryName,
        String imageUrl,
        Integer stockQuantity,
        Boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) implements Serializable {
}
