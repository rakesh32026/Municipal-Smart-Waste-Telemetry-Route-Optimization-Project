package com.ecoclean.collection.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * Authenticates requests via JWT Bearer token, trusted gateway headers, or internal service secret.
 */
@Component
public class ServiceJwtAuthFilter extends OncePerRequestFilter {

    @Value("${jwt.secret:EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256}")
    private String secretKey;

    @Value("${internal.gateway.secret:EcoCleanGatewaySecret2026InternalTrustKey}")
    private String gatewaySecret;

    @Value("${internal.service.secret:EcoCleanServiceSecret2026InternalTrustKey}")
    private String serviceSecret;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String internalSecret = request.getHeader("X-Internal-Service-Secret");
            String gwSecretHeader = request.getHeader("X-Gateway-Secret");
            String authHeader = request.getHeader("Authorization");

            if (serviceSecret.equals(internalSecret)) {
                setAuth(request, "internal-service", "SYSTEM");
            } else if (authHeader != null && authHeader.startsWith("Bearer ")) {
                authenticateJwt(request, authHeader.substring(7).trim());
            } else if (gatewaySecret.equals(gwSecretHeader)) {
                String user = request.getHeader("X-Auth-User");
                String role = request.getHeader("X-Auth-Role");
                if (user != null && !user.isBlank() && role != null && !role.isBlank()) {
                    setAuth(request, user, role.trim().toUpperCase());
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private void authenticateJwt(HttpServletRequest request, String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String username = claims.getSubject();
            String role = claims.get("role", String.class);
            if (username != null && !username.isBlank()) {
                setAuth(request, username, role != null ? role.trim().toUpperCase() : "DRIVER");
            }
        } catch (Exception ignored) {
            // Leave unauthenticated so SecurityConfig returns 401
        }
    }

    private void setAuth(HttpServletRequest request, String principal, String role) {
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                principal, null, Collections.singletonList(authority));
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}

