package com.yuvan.interviewscheduler.security;

import com.yuvan.interviewscheduler.entity.User;
import com.yuvan.interviewscheduler.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("test_secret_key_for_junit_do_not_use_in_prod_minimum_256_bits_long");
        props.setAccessTokenExpiryMs(900_000);
        props.setRefreshTokenExpiryMs(604_800_000);
        jwtService = new JwtService(props);
    }

    private CustomUserDetails userDetails(String email, Role role) {
        User user = User.builder()
                .id(1L)
                .fullName("Test User")
                .email(email)
                .passwordHash("hashed")
                .role(role)
                .enabled(true)
                .accountLocked(false)
                .build();
        return new CustomUserDetails(user);
    }

    @Test
    void generatedAccessToken_containsCorrectEmailAndRole() {
        String token = jwtService.generateAccessToken("hr@company.com", "HR", 1L);

        assertThat(jwtService.extractEmail(token)).isEqualTo("hr@company.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("HR");
        assertThat(jwtService.extractTokenType(token)).isEqualTo("ACCESS");
    }

    @Test
    void generatedRefreshToken_isMarkedAsRefreshType() {
        String token = jwtService.generateRefreshToken("hr@company.com");

        assertThat(jwtService.isRefreshToken(token)).isTrue();
        assertThat(jwtService.extractEmail(token)).isEqualTo("hr@company.com");
    }

    @Test
    void isTokenValid_returnsTrue_forMatchingUser() {
        String token = jwtService.generateAccessToken("hr@company.com", "HR", 1L);
        CustomUserDetails details = userDetails("hr@company.com", Role.HR);

        assertThat(jwtService.isTokenValid(token, details)).isTrue();
    }

    @Test
    void isTokenValid_returnsFalse_whenEmailDoesNotMatch() {
        String token = jwtService.generateAccessToken("hr@company.com", "HR", 1L);
        CustomUserDetails otherUser = userDetails("someoneelse@company.com", Role.HR);

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalse_forGarbageToken() {
        CustomUserDetails details = userDetails("hr@company.com", Role.HR);

        assertThat(jwtService.isTokenValid("not.a.valid.jwt", details)).isFalse();
    }
}
