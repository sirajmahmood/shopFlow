package com.shopflow.order.entity;

import java.util.Set;

public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    private static final Set<OrderStatus> TERMINAL = Set.of(DELIVERED, CANCELLED);

    /** Whitelist of legal status transitions enforced on PATCH .../status. */
    public boolean canTransitionTo(OrderStatus target) {
        if (this == target) {
            return false;
        }
        if (TERMINAL.contains(this)) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == SHIPPED || target == CANCELLED;
            case SHIPPED -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
