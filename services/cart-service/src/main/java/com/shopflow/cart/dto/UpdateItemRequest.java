package com.shopflow.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateItemRequest(

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1 (use DELETE to remove an item)")
        Integer quantity
) {
}
