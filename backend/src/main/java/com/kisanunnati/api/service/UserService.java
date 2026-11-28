package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.UserDTO;
import com.kisanunnati.api.entity.User;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for User operations.
 */
public interface UserService {

    /**
     * Get user by ID.
     */
    Optional<UserDTO> getUserById(Long id);

    /**
     * Get user by email.
     */
    Optional<UserDTO> getUserByEmail(String email);

    /**
     * Get all users with a specific role.
     */
    List<UserDTO> getUsersByRole(String role);

    /**
     * Get all active users.
     */
    List<UserDTO> getAllActiveUsers();

    /**
     * Update user profile.
     */
    UserDTO updateUser(Long id, UserDTO userDTO);

    /**
     * Activate/deactivate user.
     */
    void setUserActive(Long id, boolean active);

    /**
     * Generate OTP for phone verification.
     */
    void generateOtp(String phone);

    /**
     * Verify OTP.
     */
    boolean verifyOtp(String phone, String otp);

    /**
     * Delete user account.
     */
    void deleteUser(Long id);
}
