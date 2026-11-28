package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.LoginRequest;
import com.kisanunnati.api.dto.AuthResponse;
import com.kisanunnati.api.dto.RegisterRequest;
import com.kisanunnati.api.dto.OtpVerificationRequest;
import com.kisanunnati.api.dto.EmailVerificationRequest;

/**
 * Service interface for authentication operations.
 */
public interface AuthService {

    /**
     * Register a new user.
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Login user with email and password.
     */
    AuthResponse login(LoginRequest request);

    /**
     * Generate JWT token for user.
     */
    String generateToken(Long userId);

    /**
     * Validate JWT token.
     */
    boolean validateToken(String token);

    /**
     * Get user ID from token.
     */
    Long getUserIdFromToken(String token);

    /**
     * Get user role from token.
     */
    String getRoleFromToken(String token);

    /**
     * Refresh authentication token.
     */
    AuthResponse refreshToken(String refreshToken);

    /**
     * Verify OTP for login.
     */
    AuthResponse verifyOtp(OtpVerificationRequest request);

    void verifyEmail(EmailVerificationRequest request);

    AuthResponse resendEmailVerification(String email);

    /**
     * Send OTP to phone.
     */
    void sendOtp(String phone);

    /**
     * Logout user (invalidate token).
     */
    void logout(String token);
}
