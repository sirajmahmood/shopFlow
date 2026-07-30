package com.shopflow.order.exception;

import com.shopflow.order.entity.OrderStatus;

public class InvalidOrderStatusTransitionException extends RuntimeException {
    public InvalidOrderStatusTransitionException(OrderStatus from, OrderStatus to) {
        super("Cannot transition order from status %s to %s".formatted(from, to));
    }
}
