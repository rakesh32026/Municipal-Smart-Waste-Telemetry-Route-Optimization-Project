package com.ecoclean.auth.service;

import com.ecoclean.auth.dto.AuthResponse;
import com.ecoclean.auth.dto.LoginRequest;
import com.ecoclean.auth.dto.RegisterRequest;
import com.ecoclean.auth.entity.User;
import com.ecoclean.auth.exception.BadRequestException;
import com.ecoclean.auth.exception.ResourceNotFoundException;
import com.ecoclean.auth.repository.UserRepository;
import com.ecoclean.auth.security.JwtService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setUsername("testdriver");
        sampleUser.setPassword("encodedPassword123");
        sampleUser.setEmail("testdriver@ecoclean.org");
        sampleUser.setRole("DRIVER");
        sampleUser.setFullName("Test Driver");
    }

    @Test
    void testRegister_Success() {
        RegisterRequest req = new RegisterRequest("newuser", "password123", "new@ecoclean.org", "DRIVER", "New User");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashedPass");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtService.generateToken(anyString(), anyString(), any())).thenReturn("mockJwtToken");

        AuthResponse resp = authService.register(req);

        Assertions.assertNotNull(resp);
        Assertions.assertEquals("mockJwtToken", resp.getToken());
        assertThat(resp.getRole()).isEqualTo("DRIVER");
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void testRegister_DuplicateUsername_ThrowsBadRequestException() {
        RegisterRequest req = new RegisterRequest("testdriver", "password123", "test@ecoclean.org", "DRIVER", "Test");

        when(userRepository.existsByUsername("testdriver")).thenReturn(true);

        Assertions.assertThrows(BadRequestException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testLogin_Success() {
        LoginRequest req = new LoginRequest("testdriver", "password123");

        when(userRepository.findByUsername("testdriver")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("password123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generateToken("testdriver", "DRIVER", 1L)).thenReturn("mockJwtToken");

        AuthResponse resp = authService.login(req);

        Assertions.assertNotNull(resp);
        Assertions.assertEquals("mockJwtToken", resp.getToken());
        assertThat(resp.getRole()).isEqualTo("DRIVER");
        Assertions.assertEquals("testdriver", resp.getUsername());
    }

    @Test
    void testLogin_WrongPassword_ThrowsBadRequestException() {
        LoginRequest req = new LoginRequest("testdriver", "wrongPassword");

        when(userRepository.findByUsername("testdriver")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrongPassword", "encodedPassword123")).thenReturn(false);

        Assertions.assertThrows(BadRequestException.class, () -> authService.login(req));
    }

    @Test
    void testLogin_UserNotFound_ThrowsResourceNotFoundException() {
        LoginRequest req = new LoginRequest("unknownuser", "password123");

        when(userRepository.findByUsername("unknownuser")).thenReturn(Optional.empty());

        Assertions.assertThrows(ResourceNotFoundException.class, () -> authService.login(req));
    }

    @Test
    void testGetAllDrivers() {
        when(userRepository.findByRole("DRIVER")).thenReturn(List.of(sampleUser));

        List<User> drivers = authService.getAllDrivers();

        Assertions.assertEquals(1, drivers.size());
        Assertions.assertEquals("testdriver", drivers.get(0).getUsername());
    }
}
