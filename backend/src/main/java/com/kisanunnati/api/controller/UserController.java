package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.UserDTO;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.security.SecurityUtils;
import com.kisanunnati.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for user management and authenticated profile endpoints.
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User profile and administration endpoints")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final UserService userService;

    /**
     * Get current authenticated user profile.
     */
    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile")
    public ResponseEntity<UserDTO> getCurrentUser() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        return userService.getUserById(currentUserId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
    }

    /**
     * Alias for current user profile.
     */
    @GetMapping("/profile")
    @Operation(summary = "Alias for get current user profile")
    public ResponseEntity<UserDTO> getProfile() {
        return getCurrentUser();
    }

    /**
     * Update current authenticated user profile.
     */
    @PatchMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserDTO> updateMyProfile(@RequestBody UserDTO userDTO) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        UserDTO updated = userService.updateUser(currentUserId, userDTO);
        return ResponseEntity.ok(updated);
    }

    /**
     * Get user by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Update user profile by ID.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update user profile")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long id, @RequestBody UserDTO userDTO) {
        UserDTO updated = userService.updateUser(id, userDTO);
        return ResponseEntity.ok(updated);
    }

    /**
     * Get users by role (admin only).
     */
    @GetMapping("/role/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get users by role (admin only)")
    public ResponseEntity<List<UserDTO>> getUsersByRole(@PathVariable String role) {
        List<UserDTO> users = userService.getUsersByRole(role);
        return ResponseEntity.ok(users);
    }

    /**
     * Get all active users (admin only).
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all active users (admin only)")
    public ResponseEntity<List<UserDTO>> getAllActiveUsers() {
        List<UserDTO> users = userService.getAllActiveUsers();
        return ResponseEntity.ok(users);
    }

    /**
     * Deactivate user (admin only).
     */
    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate user (admin only)")
    public ResponseEntity<Void> deactivateUser(@PathVariable Long id) {
        userService.setUserActive(id, false);
        return ResponseEntity.ok().build();
    }

    /**
     * Delete user (admin only).
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete user (admin only)")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok().build();
    }
}
