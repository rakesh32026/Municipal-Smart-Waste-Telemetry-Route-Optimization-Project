package com.ecoclean.auth.controller;

import com.ecoclean.auth.dto.AuthResponse;
import com.ecoclean.auth.dto.LoginRequest;
import com.ecoclean.auth.dto.RegisterRequest;
import com.ecoclean.auth.entity.User;
import com.ecoclean.auth.security.JwtService;
import com.ecoclean.auth.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @jakarta.validation.Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @jakarta.validation.Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                authService.login(request)
        );
    }

    @GetMapping({"/drivers", "/driver"})
    public ResponseEntity<List<User>> getDrivers() {

        return ResponseEntity.ok(
                authService.getAllDrivers()
        );
    }

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(
            @RequestParam("token") String token) {

        Map<String, Object> response = new HashMap<>();

        try {

            String username = jwtService.extractUsername(token);

            boolean isValid =
                    jwtService.isTokenValid(token, username);

            String role =
                    jwtService.extractRole(token);

            response.put("valid", isValid);
            response.put("username", username);
            response.put("role", role);

            return ResponseEntity.ok(response);

        } catch (Exception e) {

            response.put("valid", false);
            response.put("error", e.getMessage());

            return ResponseEntity.badRequest()
                    .body(response);
        }
    }
}