package com.shopflow.cart.dto;

import java.math.BigDecimal;

/**
 * Mirrors the subset of catalog-service's ProductResponse fields that
 * cart-service needs when validating/pricing a cart item. Deserialized from
 * GET {catalog-service}/api/v1/products/{id}.
 */
public record ProductResponse(
        Long id,
        String sku,
        String name,
        BigDecimal price,
        String currency,
        Boolean active,
        Integer stockQuantity
) {
}
