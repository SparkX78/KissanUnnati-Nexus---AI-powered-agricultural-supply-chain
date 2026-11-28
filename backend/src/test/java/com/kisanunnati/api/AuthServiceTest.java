package com.kisanunnati.api;

import com.kisanunnati.api.dto.AuthResponse;
import com.kisanunnati.api.dto.LoginRequest;
import com.kisanunnati.api.dto.RegisterRequest;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.UnauthorizedException;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.security.JwtTokenProvider;
import com.kisanunnati.api.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private ObjectProvider<com.kisanunnati.api.service.EmailVerificationSender> emailSender;

    @InjectMocks
    private AuthServiceImpl authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .email("farmer@kisanunnati.local")
                .phone("9876543210")
                .passwordHash("$2a$10$hashedpassword")
                .firstName("Ramesh")
                .lastName("Kumar")
                .role(User.UserRole.FARMER)
                .isActive(true)
                .isVerified(true)
                .build();
    }

    @Test
    @DisplayName("Login with valid credentials should succeed and return JWT tokens")
    void testLoginSuccess() {
        LoginRequest req = new LoginRequest();
        req.setEmail("farmer@kisanunnati.local");
        req.setPassword("Demo@12345");

        when(userRepository.findByEmail("farmer@kisanunnati.local")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("Demo@12345", sampleUser.getPasswordHash())).thenReturn(true);
        when(jwtTokenProvider.generateToken(1L, "FARMER")).thenReturn("mock-access-token");
        when(jwtTokenProvider.generateRefreshToken(1L)).thenReturn("mock-refresh-token");

        AuthResponse resp = authService.login(req);

        assertNotNull(resp);
        assertEquals("mock-access-token", resp.getToken());
        assertEquals("mock-refresh-token", resp.getRefreshToken());
        assertEquals("farmer@kisanunnati.local", resp.getUser().getEmail());
        verify(userRepository).save(sampleUser);
    }

    @Test
    @DisplayName("Login with invalid password should throw UnauthorizedException")
    void testLoginInvalidPassword() {
        LoginRequest req = new LoginRequest();
        req.setEmail("farmer@kisanunnati.local");
        req.setPassword("WrongPassword");

        when(userRepository.findByEmail("farmer@kisanunnati.local")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", sampleUser.getPasswordHash())).thenReturn(false);

        assertThrows(UnauthorizedException.class, () -> authService.login(req));
    }

    @Test
    @DisplayName("Register with duplicate email should throw BusinessException")
    void testRegisterDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("farmer@kisanunnati.local");
        req.setPhone("9999999999");
        req.setPassword("Password123!");

        when(userRepository.existsByEmail("farmer@kisanunnati.local")).thenReturn(true);

        assertThrows(BusinessException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }
}
