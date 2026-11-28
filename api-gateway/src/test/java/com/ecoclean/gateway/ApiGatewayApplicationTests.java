package com.ecoclean.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class ApiGatewayApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Value("${jwt.secret:EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256}")
    private String jwtSecret;

    private String createToken(String username, String role) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 600_000))
                .signWith(key)
                .compact();
    }

    @Test
    void contextLoads() {
        assertThat(webTestClient).isNotNull();
    }

    @Test
    void testFallbackBins() {
        webTestClient.get()
                .uri("/fallback/bins")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.error").isEqualTo("Service Unavailable");
    }

    @Test
    void testFallbackCollections() {
        webTestClient.get()
                .uri("/fallback/collections")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.error").isEqualTo("Service Unavailable");
    }

    @Test
    void testFallbackRoutes() {
        webTestClient.get()
                .uri("/fallback/routes")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.error").isEqualTo("Service Unavailable");
    }

    @Test
    void testFallbackBins_PostMethodSupported() {
        webTestClient.post()
                .uri("/fallback/bins")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(503);
    }

    @Test
    void testProtectedRoute_MissingAuthHeader_Returns401() {
        webTestClient.get()
                .uri("/bins")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized");
    }

    @Test
    void testProtectedRoute_InvalidToken_Returns401() {
        webTestClient.get()
                .uri("/routes")
                .header("Authorization", "Bearer invalid.jwt.token")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.error").isEqualTo("Unauthorized");
    }

    @Test
    void testProtectedRoute_DriverOnAdminRoute_Returns403() {
        String driverToken = createToken("driver1", "DRIVER");

        webTestClient.post()
                .uri("/routes/generate")
                .header("Authorization", "Bearer " + driverToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"driverId\":2,\"binIds\":[2,4]}")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden");
    }

    @Test
    void testAuthenticatedRoute_WhenDownstreamUnavailable_ReturnsFallback503() {
        String adminToken = createToken("admin", "ADMIN");

        webTestClient.get()
                .uri("/bins")
                .header("Authorization", "Bearer " + adminToken)
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.error").isEqualTo("Service Unavailable")
                .jsonPath("$.message").value(msg ->
                        assertThat((String) msg).contains("Bin Monitoring Service is temporarily unavailable"));
    }

    @Test
    void testActuatorHealth_AllowsCorsOrigin() {
        webTestClient.get()
                .uri("http://localhost/actuator/health")
                .header("Origin", "http://localhost:5500")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5500")
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void testFallbackBins_AllowsCorsOrigin() {
        webTestClient.get()
                .uri("http://localhost/fallback/bins")
                .header("Origin", "http://localhost:5500")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5500");
    }

    @Test
    void testActuatorHealth_AllowsFileNullOrigin() {
        webTestClient.get()
                .uri("http://localhost/actuator/health")
                .header("Origin", "null")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "null")
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }
}
