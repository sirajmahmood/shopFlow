package com.shopflow.order.security;

import java.util.UUID;

/**
 * Principal built purely from JWT claims — order-service never calls
 * user-service to authenticate a request.
 */
public record AuthenticatedUser(UUID userId, String email, Role role) {
}
