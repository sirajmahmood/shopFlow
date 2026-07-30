package com.shopflow.order.dto;

import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID userId,
        List<CartItemResponse> items,
        String currency
) {
    public boolean isEmpty() {
        return items == null || items.isEmpty();
    }
}
