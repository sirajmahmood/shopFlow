package com.shopflow.user.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/** Covers the BCrypt hashing behavior AuthService relies on for register/login. */
class PasswordHashingTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void encodedHashIsNotEqualToRawPassword() {
        String hash = passwordEncoder.encode("SuperSecret123!");

        assertThat(hash).isNotEqualTo("SuperSecret123!");
        assertThat(hash).startsWith("$2");
    }

    @Test
    void matchesReturnsTrueForCorrectPassword() {
        String hash = passwordEncoder.encode("SuperSecret123!");

        assertThat(passwordEncoder.matches("SuperSecret123!", hash)).isTrue();
    }

    @Test
    void matchesReturnsFalseForIncorrectPassword() {
        String hash = passwordEncoder.encode("SuperSecret123!");

        assertThat(passwordEncoder.matches("WrongPassword!", hash)).isFalse();
    }

    @Test
    void sameRawPasswordProducesDifferentHashesDueToSalting() {
        String hashA = passwordEncoder.encode("SuperSecret123!");
        String hashB = passwordEncoder.encode("SuperSecret123!");

        assertThat(hashA).isNotEqualTo(hashB);
        assertThat(passwordEncoder.matches("SuperSecret123!", hashA)).isTrue();
        assertThat(passwordEncoder.matches("SuperSecret123!", hashB)).isTrue();
    }
}
