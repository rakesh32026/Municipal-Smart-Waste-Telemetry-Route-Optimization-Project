package com.ecoclean.auth.service;

import com.ecoclean.auth.dto.AuthResponse;
import com.ecoclean.auth.dto.LoginRequest;
import com.ecoclean.auth.dto.RegisterRequest;
import com.ecoclean.auth.entity.User;
import com.ecoclean.auth.repository.UserRepository;
import com.ecoclean.auth.security.JwtService;

import jakarta.annotation.PostConstruct;

import com.ecoclean.auth.exception.BadRequestException;
import com.ecoclean.auth.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtService jwtService;

        public AuthService(UserRepository userRepository,
                        PasswordEncoder passwordEncoder,
                        JwtService jwtService) {
                this.userRepository = userRepository;
                this.passwordEncoder = passwordEncoder;
                this.jwtService = jwtService;
        }

        @PostConstruct
        public void initSeedUsers() {

                // ADMIN USER
                if (!userRepository.existsByUsername("admin")) {

                        User admin = new User();

                        admin.setUsername("admin");
                        admin.setPassword(passwordEncoder.encode("admin123"));
                        admin.setEmail("admin@ecoclean.org");
                        admin.setRole("ADMIN");
                        admin.setFullName("Municipal Waste Operator");

                        userRepository.save(admin);
                }

                // DRIVER 1
                if (!userRepository.existsByUsername("driver1")) {

                        User driver1 = new User();

                        driver1.setUsername("driver1");
                        driver1.setPassword(passwordEncoder.encode("driver123"));
                        driver1.setEmail("driver1@ecoclean.org");
                        driver1.setRole("DRIVER");
                        driver1.setFullName("John EcoDriver");

                        userRepository.save(driver1);
                }

                // DRIVER 2
                if (!userRepository.existsByUsername("driver2")) {

                        User driver2 = new User();

                        driver2.setUsername("driver2");
                        driver2.setPassword(passwordEncoder.encode("driver123"));
                        driver2.setEmail("driver2@ecoclean.org");
                        driver2.setRole("DRIVER");
                        driver2.setFullName("Sarah CleanRoute");

                        userRepository.save(driver2);
                }
        }

        // REGISTER
        @Transactional
        public AuthResponse register(RegisterRequest request) {
                String username = request.getUsername().trim();

                if (userRepository.existsByUsername(username)) {
                        throw new BadRequestException("Username is already taken!");
                }

                String role = (request.getRole() != null
                                && !request.getRole().isBlank())
                                                ? request.getRole().trim().toUpperCase()
                                                : "DRIVER";

                if (!"DRIVER".equals(role) && !"ADMIN".equals(role)) {
                        throw new BadRequestException(
                                        "Invalid role '" + role + "'. Allowed roles are DRIVER or ADMIN.");
                }

                if ("ADMIN".equals(role)) {
                        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                        boolean isAdmin = auth != null && auth.isAuthenticated()
                                        && auth.getAuthorities().stream()
                                                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
                        if (!isAdmin) {
                                throw new AccessDeniedException(
                                                "Only authenticated ADMIN operators can register ADMIN accounts.");
                        }
                }

                User user = new User();

                user.setUsername(username);
                user.setPassword(passwordEncoder.encode(request.getPassword()));
                String email = (request.getEmail() != null && !request.getEmail().isBlank())
                                ? request.getEmail().trim()
                                : username + "@ecoclean.org";
                user.setEmail(email);
                user.setRole(role);
                user.setFullName(
                                request.getFullName() != null && !request.getFullName().isBlank()
                                                ? request.getFullName().trim()
                                                : username);

                User savedUser = userRepository.save(user);

                String token = jwtService.generateToken(
                                savedUser.getUsername(),
                                savedUser.getRole(),
                                savedUser.getId());

                return AuthResponse.builder()
                                .token(token)
                                .id(savedUser.getId())
                                .username(savedUser.getUsername())
                                .email(savedUser.getEmail())
                                .role(savedUser.getRole())
                                .fullName(savedUser.getFullName())
                                .build();
        }

        // LOGIN
        public AuthResponse login(LoginRequest request) {

                User user = userRepository.findByUsername(request.getUsername())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found with username: "
                                                                + request.getUsername()));

                if (!passwordEncoder.matches(
                                request.getPassword(),
                                user.getPassword())) {
                        throw new BadRequestException("Invalid credentials!");
                }

                String token = jwtService.generateToken(
                                user.getUsername(),
                                user.getRole(),
                                user.getId());

                return AuthResponse.builder()
                                .token(token)
                                .id(user.getId())
                                .username(user.getUsername())
                                .email(user.getEmail())
                                .role(user.getRole())
                                .fullName(user.getFullName())
                                .build();
        }

        // GET ALL DRIVERS
        public List<User> getAllDrivers() {

                return userRepository.findByRole("DRIVER");
        }

        // GET USER BY USERNAME
        public User getUserByUsername(String username) {

                return userRepository.findByUsername(username)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found: " + username));
        }
}