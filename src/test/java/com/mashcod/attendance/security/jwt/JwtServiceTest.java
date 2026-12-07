package com.mashcod.attendance.security.jwt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class JwtServiceTest {

    @Autowired
    private JwtService jwtService;

    @Test
    void generateAndValidateToken() {
        String token = jwtService.generateToken("admin@example.com", "ADMIN", "company-123");

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("admin@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");
        assertThat(jwtService.extractCompanyId(token)).isEqualTo("company-123");
        assertThat(jwtService.isTokenValid(token, "admin@example.com")).isTrue();
        assertThat(jwtService.isTokenValid(token, "other@example.com")).isFalse();
    }

    @Test
    void isExpiredReturnsFalseForValidToken() {
        String token = jwtService.generateToken("user@example.com", "EMPLOYEE", null);
        assertThat(jwtService.isExpired(token)).isFalse();
    }

    @Test
    void isMalformedReturnsTrueForNull() {
        assertThat(jwtService.isMalformed(null)).isTrue();
        assertThat(jwtService.isMalformed("")).isTrue();
        assertThat(jwtService.isMalformed("   ")).isTrue();
    }

    @Test
    void isMalformedReturnsTrueForInvalidToken() {
        assertThat(jwtService.isMalformed("invalid.token.string")).isTrue();
    }
}
