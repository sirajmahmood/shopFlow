package com.shopflow.user.controller;

import com.shopflow.user.dto.UpdateUserRequest;
import com.shopflow.user.dto.UserResponse;
import com.shopflow.user.entity.User;
import com.shopflow.user.mapper.UserMapper;
import com.shopflow.user.security.AuthenticatedUser;
import com.shopflow.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Authenticated user profile management")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user's profile")
    public UserResponse getCurrentUser(@AuthenticationPrincipal AuthenticatedUser principal) {
        User user = userService.getById(principal.userId());
        return userMapper.toResponse(user);
    }

    @PatchMapping("/me")
    @Operation(summary = "Update the currently authenticated user's profile")
    public UserResponse updateCurrentUser(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        User user = userService.updateSelf(principal.userId(), request);
        return userMapper.toResponse(user);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get any user's profile by id (admin only)")
    public UserResponse getUserById(@PathVariable UUID id) {
        User user = userService.getById(id);
        return userMapper.toResponse(user);
    }
}
