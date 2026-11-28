package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.AdminStatsDTO;
import com.kisanunnati.api.dto.UserDTO;

import java.util.List;

public interface AdminService {
    AdminStatsDTO getPlatformStats();
    List<UserDTO> getAllUsers();
    void toggleUserStatus(Long userId, boolean isActive);
}
