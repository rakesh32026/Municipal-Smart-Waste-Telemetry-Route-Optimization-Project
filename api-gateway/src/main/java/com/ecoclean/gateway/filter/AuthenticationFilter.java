package com.ecoclean.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    @Value("${jwt.secret:EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256}")
    private String secretKey;

    @Value("${internal.gateway.secret:EcoCleanGatewaySecret2026InternalTrustKey}")
    private String gatewaySecret;

    private static final List<String> OPEN_ENDPOINTS = List.of(
            "/auth/login",
            "/auth/register",
            "/auth/validate",
            "/actuator"
    );

    public AuthenticationFilter() {
        super(Config.class);
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getURI().getPath();
            HttpMethod method = request.getMethod();

            // Allow CORS preflight and public/open endpoints
            if (method == HttpMethod.OPTIONS || OPEN_ENDPOINTS.stream().anyMatch(path::startsWith)) {
                return chain.filter(exchange);
            }

            // Check Authorization Header
            if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange.getResponse(), "Missing Authorization Header", HttpStatus.UNAUTHORIZED);
            }

            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange.getResponse(),
                        "Invalid Authorization Header format. Expected 'Bearer <token>'", HttpStatus.UNAUTHORIZED);
            }

            String token = authHeader.substring(7).trim();

            try {
                Claims claims = Jwts.parser()
                        .verifyWith(getSigningKey())
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String username = claims.getSubject();
                String role = claims.get("role", String.class);
                String normalizedRole = role != null ? role.trim().toUpperCase() : "DRIVER";

                if (requiresAdminRole(method, path) && !"ADMIN".equals(normalizedRole)) {
                    return onError(exchange.getResponse(),
                            "Access denied: ADMIN role required for " + method + " " + path,
                            HttpStatus.FORBIDDEN);
                }

                // Forward authenticated user context & trusted gateway marker downstream
                ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                        .header("X-Auth-User", username != null ? username : "anonymous")
                        .header("X-Auth-Role", normalizedRole)
                        .header("X-Gateway-Secret", gatewaySecret)
                        .build();

                return chain.filter(exchange.mutate().request(mutatedRequest).build());

            } catch (Exception ex) {
                return onError(exchange.getResponse(), "JWT Token validation failed: " + ex.getMessage(),
                        HttpStatus.UNAUTHORIZED);
            }
        };
    }

    private boolean requiresAdminRole(HttpMethod method, String path) {
        if (method == HttpMethod.POST) {
            return "/bins".equals(path) || "/bins/".equals(path)
                    || path.startsWith("/collections/schedule")
                    || path.startsWith("/routes/generate");
        }
        return method == HttpMethod.DELETE;
    }

    private Mono<Void> onError(ServerHttpResponse response, String errMessage, HttpStatus httpStatus) {
        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String errorTitle = httpStatus == HttpStatus.FORBIDDEN ? "Forbidden" : "Unauthorized";
        String safeMessage = (errMessage == null ? "Authentication failed" : errMessage)
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", " ")
                .replace("\n", " ");
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}",
                LocalDateTime.now(), httpStatus.value(), errorTitle, safeMessage);

        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    public static class Config {
        // Configuration properties if needed
    }
}
