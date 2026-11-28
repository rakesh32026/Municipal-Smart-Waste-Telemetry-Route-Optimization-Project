package com.ecoclean.auth.security;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 3600000L); // 1 hour
    }

    @Test
    void testGenerateTokenAndExtractUsername() {
        String token = jwtService.generateToken("testuser", "DRIVER", 10L);
        Assertions.assertNotNull(token);

        String username = jwtService.extractUsername(token);
        Assertions.assertEquals("testuser", username);
        assertThat(username).isEqualTo("testuser");
    }

    @Test
    void testExtractRole() {
        String token = jwtService.generateToken("adminuser", "ADMIN", 1L);
        String role = jwtService.extractRole(token);
        Assertions.assertEquals("ADMIN", role);
    }

    @Test
    void testTokenValidation_Valid() {
        String token = jwtService.generateToken("driver1", "DRIVER", 2L);
        boolean isValid = jwtService.isTokenValid(token, "driver1");
        Assertions.assertTrue(isValid);
    }

    @Test
    void testTokenValidation_MismatchedUsername_ReturnsFalse() {
        String token = jwtService.generateToken("driver1", "DRIVER", 2L);
        boolean isValid = jwtService.isTokenValid(token, "driver2");
        Assertions.assertFalse(isValid);
    }

    @Test
    void testTokenExpiration() {
        String token = jwtService.generateToken("driver1", "DRIVER", 2L);
        boolean isExpired = jwtService.isTokenExpired(token);
        Assertions.assertFalse(isExpired);
    }
}
