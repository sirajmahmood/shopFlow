package com.shopflow.cart.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
        String cartId,
        List<CartItemResponse> items,
        BigDecimal subtotal,
        String currency,
        Instant createdAt,
        Instant updatedAt
) {
}
