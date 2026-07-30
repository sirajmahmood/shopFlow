package com.shopflow.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Mirrors the cart-item shape expected from cart-service's
 * GET /api/v1/carts/{userId} response. If cart-service's actual DTO differs,
 * update this record (and CartResponse) to match — see README for the
 * assumed contract.
 */
public record CartItemResponse(
        UUID productId,
        String productName,
        BigDecimal unitPrice,
        int quantity
) {
}
