package com.shopflow.order.security;

/**
 * Mirrors com.shopflow.user.entity.Role. Duplicated here because order-service
 * only ever reads the "role" claim off an already-issued JWT — it does not
 * depend on user-service's codebase. See README for the shared-secret JWT
 * validation pattern this supports.
 */
public enum Role {
    CUSTOMER,
    ADMIN
}
