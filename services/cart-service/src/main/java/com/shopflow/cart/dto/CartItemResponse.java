package com.shopflow.cart.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        Long productId,
        String productName,
        Integer quantity,
        BigDecimal unitPriceSnapshot,
        String currency,
        BigDecimal lineTotal
) {
}
