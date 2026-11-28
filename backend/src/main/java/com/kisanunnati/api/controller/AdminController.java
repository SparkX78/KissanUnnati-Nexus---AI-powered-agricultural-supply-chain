package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.AdminStatsDTO;
import com.kisanunnati.api.dto.UserDTO;
import com.kisanunnati.api.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Administrator monitoring, platform analytics, and user management.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin Operations", description = "Platform management, user oversight, and business analytics")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/stats")
    @Operation(summary = "Get overall platform analytics, user counts, GMV, and logistics statistics")
    public ResponseEntity<AdminStatsDTO> getPlatformStats() {
        return ResponseEntity.ok(adminService.getPlatformStats());
    }

    @GetMapping("/users")
    @Operation(summary = "Get all registered users with role and verification state")
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<Void> toggleUserStatus(@PathVariable Long id, @RequestParam boolean active) {
        adminService.toggleUserStatus(id, active);
        return ResponseEntity.ok().build();
    }
}
