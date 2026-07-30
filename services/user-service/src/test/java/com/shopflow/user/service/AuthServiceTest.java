package com.shopflow.user.service;

import com.shopflow.user.dto.AuthResponse;
import com.shopflow.user.dto.LoginRequest;
import com.shopflow.user.dto.RegisterRequest;
import com.shopflow.user.entity.RefreshToken;
import com.shopflow.user.entity.Role;
import com.shopflow.user.entity.User;
import com.shopflow.user.exception.EmailAlreadyExistsException;
import com.shopflow.user.exception.InvalidCredentialsException;
import com.shopflow.user.exception.InvalidTokenException;
import com.shopflow.user.mapper.UserMapper;
import com.shopflow.user.repository.RefreshTokenRepository;
import com.shopflow.user.repository.UserRepository;
import com.shopflow.user.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @Captor
    private ArgumentCaptor<User> userCaptor;
    @Captor
    private ArgumentCaptor<RefreshToken> refreshTokenCaptor;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService, new UserMapper());
    }

    @Test
    void registerCreatesUserAndReturnsTokens() {
        RegisterRequest request = new RegisterRequest("New.User@Example.com", "Password123!", "New User");

        when(userRepository.existsByEmailIgnoreCase("new.user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(UUID.randomUUID());
            u.setCreatedAt(Instant.now());
            return u;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(jwtService.generateRefreshTokenValue()).thenReturn("raw-refresh-token");
        when(jwtService.hashRefreshToken("raw-refresh-token")).thenReturn("hashed-refresh-token");
        when(jwtService.accessTokenTtlSeconds()).thenReturn(3600L);
        when(jwtService.refreshTokenTtl()).thenReturn(java.time.Duration.ofDays(30));

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("raw-refresh-token");
        assertThat(response.user().email()).isEqualTo("new.user@example.com");
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);

        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("hashed-password");

        verify(refreshTokenRepository).save(refreshTokenCaptor.capture());
        assertThat(refreshTokenCaptor.getValue().getTokenHash()).isEqualTo("hashed-refresh-token");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("existing@example.com", "Password123!", "Existing User");
        when(userRepository.existsByEmailIgnoreCase("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginRejectsUnknownEmail() {
        LoginRequest request = new LoginRequest("unknown@example.com", "Password123!");
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("jane@example.com")
                .passwordHash("hashed")
                .fullName("Jane")
                .role(Role.CUSTOMER)
                .enabled(true)
                .createdAt(Instant.now())
                .build();

        LoginRequest request = new LoginRequest("jane@example.com", "wrong-password");
        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginSucceedsAndIssuesTokens() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("jane@example.com")
                .passwordHash("hashed")
                .fullName("Jane")
                .role(Role.CUSTOMER)
                .enabled(true)
                .createdAt(Instant.now())
                .build();

        LoginRequest request = new LoginRequest("jane@example.com", "correct-password");
        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "hashed")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.generateRefreshTokenValue()).thenReturn("raw-refresh-token");
        when(jwtService.hashRefreshToken(anyString())).thenReturn("hashed-refresh-token");
        when(jwtService.accessTokenTtlSeconds()).thenReturn(3600L);
        when(jwtService.refreshTokenTtl()).thenReturn(java.time.Duration.ofDays(30));

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("raw-refresh-token");
    }

    @Test
    void loginRejectsDisabledUser() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("disabled@example.com")
                .passwordHash("hashed")
                .fullName("Disabled")
                .role(Role.CUSTOMER)
                .enabled(false)
                .createdAt(Instant.now())
                .build();

        LoginRequest request = new LoginRequest("disabled@example.com", "any-password");
        when(userRepository.findByEmailIgnoreCase("disabled@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void refreshRejectsUnknownToken() {
        when(jwtService.hashRefreshToken("bad-token")).thenReturn("bad-hash");
        when(refreshTokenRepository.findByTokenHash("bad-hash")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("bad-token"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refreshRejectsRevokedToken() {
        RefreshToken stored = RefreshToken.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();

        when(jwtService.hashRefreshToken("token")).thenReturn("hash");
        when(refreshTokenRepository.findByTokenHash("hash")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh("token"))
                .isInstanceOf(InvalidTokenException.class);
    }
}
