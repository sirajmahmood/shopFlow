package com.shopflow.catalog.dto;

import java.io.Serializable;
import java.time.OffsetDateTime;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) implements Serializable {
}
