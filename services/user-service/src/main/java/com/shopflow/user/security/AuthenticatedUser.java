package com.shopflow.user.security;

import com.shopflow.user.entity.Role;

import java.util.UUID;

/**
 * Lightweight principal built purely from JWT claims — no DB lookup is
 * performed on the request path, which is the whole point of validating
 * tokens locally instead of calling back into user-service.
 */
public record AuthenticatedUser(UUID userId, String email, Role role) {
}
