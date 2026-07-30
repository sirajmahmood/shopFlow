package com.shopflow.user.dto;

import jakarta.validation.constraints.Size;

/**
 * Fields a user may self-update via PATCH /api/v1/users/me. Nulls are
 * treated as "leave unchanged" so callers may send a partial payload.
 */
public record UpdateUserRequest(

        @Size(max = 255, message = "fullName must be at most 255 characters")
        String fullName,

        @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
        String password
) {
}
