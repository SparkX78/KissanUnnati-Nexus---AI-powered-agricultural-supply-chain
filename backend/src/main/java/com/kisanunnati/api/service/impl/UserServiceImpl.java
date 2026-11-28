package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.UserDTO;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation of UserService for profile management and user queries.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDTO> getUserById(Long id) {
        return userRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDTO> getUserByEmail(String email) {
        return userRepository.findByEmail(email).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getUsersByRole(String role) {
        try {
            User.UserRole userRole = User.UserRole.valueOf(role.toUpperCase().trim());
            return userRepository.findByRole(userRole).stream()
                    .map(this::mapToDTO)
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Unknown user role: " + role);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getAllActiveUsers() {
        return userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserDTO updateUser(Long id, UserDTO userDTO) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (userDTO.getFirstName() != null) user.setFirstName(userDTO.getFirstName());
        if (userDTO.getLastName() != null) user.setLastName(userDTO.getLastName());
        if (userDTO.getCompanyName() != null) user.setCompanyName(userDTO.getCompanyName());
        if (userDTO.getLocation() != null) user.setLocation(userDTO.getLocation());
        if (userDTO.getState() != null) user.setState(userDTO.getState());
        if (userDTO.getPhone() != null && !userDTO.getPhone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(userDTO.getPhone())) {
                throw new BusinessException("Phone number is already associated with another account");
            }
            user.setPhone(userDTO.getPhone());
        }

        User updated = userRepository.save(user);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public void setUserActive(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setIsActive(active);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void generateOtp(String phone) {
        User user = userRepository.findByPhone(phone.trim())
                .orElseThrow(() -> new ResourceNotFoundException("No account registered with phone number: " + phone));
        user.setVerificationOtp("123456");
        userRepository.save(user);
    }

    @Override
    @Transactional
    public boolean verifyOtp(String phone, String otp) {
        Optional<User> userOpt = userRepository.findByPhone(phone.trim());
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        if (user.getVerificationOtp() != null && user.getVerificationOtp().equals(otp.trim())) {
            user.setIsVerified(true);
            user.setVerificationOtp(null);
            userRepository.save(user);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }

    private UserDTO mapToDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phone(user.getPhone())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .companyName(user.getCompanyName())
                .location(user.getLocation())
                .state(user.getState())
                .role(user.getRole().name())
                .isActive(user.getIsActive())
                .isVerified(user.getIsVerified())
                .createdAt(user.getCreatedAt())
                .lastLogin(user.getLastLogin())
                .build();
    }
}
