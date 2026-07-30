package com.shopflow.user.security;

import com.shopflow.user.entity.Role;
import com.shopflow.user.entity.User;
import com.shopflow.user.exception.InvalidTokenException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-must-be-at-least-32-bytes-long";

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, "shopflow-user-service", 60, 30);
        user = User.builder()
                .id(UUID.randomUUID())
                .email("jane.doe@example.com")
                .fullName("Jane Doe")
                .role(Role.ADMIN)
                .passwordHash("irrelevant-for-this-test")
                .enabled(true)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void generatesTokenWithExpectedClaims() {
        String token = jwtService.generateAccessToken(user);

        Claims claims = jwtService.parseAndValidate(token);

        assertThat(jwtService.getUserId(claims)).isEqualTo(user.getId());
        assertThat(jwtService.getEmail(claims)).isEqualTo(user.getEmail());
        assertThat(jwtService.getRole(claims)).isEqualTo(Role.ADMIN);
        assertThat(claims.getExpiration()).isAfter(new java.util.Date());
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService otherService = new JwtService(
                "a-completely-different-secret-key-that-is-also-32-bytes-plus", "issuer", 60, 30);
        String token = otherService.generateAccessToken(user);

        assertThatThrownBy(() -> jwtService.parseAndValidate(token))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejectsMalformedToken() {
        assertThatThrownBy(() -> jwtService.parseAndValidate("not-a-real-jwt"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService shortLivedService = new JwtService(SECRET, "issuer", 0, 30);
        String token = shortLivedService.generateAccessToken(user);

        // A 0-minute TTL means expiration == issued-at; sleep a moment to guarantee expiry.
        await(50);

        assertThatThrownBy(() -> shortLivedService.parseAndValidate(token))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refreshTokenValuesAreUniqueAndHashConsistently() {
        String rawA = jwtService.generateRefreshTokenValue();
        String rawB = jwtService.generateRefreshTokenValue();

        assertThat(rawA).isNotEqualTo(rawB);
        assertThat(jwtService.hashRefreshToken(rawA)).isEqualTo(jwtService.hashRefreshToken(rawA));
        assertThat(jwtService.hashRefreshToken(rawA)).isNotEqualTo(jwtService.hashRefreshToken(rawB));
    }

    @Test
    void rejectsSecretShorterThan32Bytes() {
        assertThatThrownBy(() -> new JwtService("too-short-secret", "issuer", 60, 30))
                .isInstanceOf(IllegalStateException.class);
    }

    private static void await(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
