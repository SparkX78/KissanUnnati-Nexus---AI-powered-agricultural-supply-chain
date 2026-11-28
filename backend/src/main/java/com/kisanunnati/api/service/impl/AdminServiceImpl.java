package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.AdminStatsDTO;
import com.kisanunnati.api.dto.UserDTO;
import com.kisanunnati.api.entity.Shipment;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.repository.SellerOfferRepository;
import com.kisanunnati.api.repository.ShipmentRepository;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ProduceListingRepository produceListingRepository;
    private final SellerOfferRepository sellerOfferRepository;
    private final ShipmentRepository shipmentRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminStatsDTO getPlatformStats() {
        long totalUsers = userRepository.count();
        long farmers = userRepository.countByRole(User.UserRole.FARMER);
        long buyers = userRepository.countByRole(User.UserRole.OWNER) + userRepository.countByRole(User.UserRole.BUYER);
        long logistics = userRepository.countByRole(User.UserRole.PARTNER) + userRepository.countByRole(User.UserRole.TRANSPORTER);

        long listings = produceListingRepository.count();
        long offers = sellerOfferRepository.count();
        long shipments = shipmentRepository.count();

        long delivered = shipmentRepository.findByStatus(Shipment.ShipmentStatus.DELIVERED).size();
        long active = shipments - delivered;

        // Calculate Gross Merchandise Value (GMV)
        BigDecimal gmv = sellerOfferRepository.findAll().stream()
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // State breakdown
        Map<String, Long> stateMap = new LinkedHashMap<>();
        for (Object[] row : userRepository.countUsersByState()) {
            String state = row[0] != null ? row[0].toString() : "Unspecified";
            Long count = ((Number) row[1]).longValue();
            stateMap.put(state, count);
        }

        // Recent users
        List<UserDTO> recentUsers = userRepository.findAll(PageRequest.of(0, 8, Sort.by("createdAt").descending()))
                .stream().map(this::mapUserToDTO).collect(Collectors.toList());

        return AdminStatsDTO.builder()
                .totalUsers(totalUsers)
                .totalFarmers(farmers)
                .totalBuyers(buyers)
                .totalLogisticsPartners(logistics)
                .totalListings(listings)
                .totalOffers(offers)
                .totalShipments(shipments)
                .activeShipments(Math.max(0, active))
                .deliveredShipments(delivered)
                .totalGrossMerchandiseValue(gmv)
                .usersByState(stateMap)
                .recentUsers(recentUsers)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll(Sort.by("createdAt").descending()).stream()
                .map(this::mapUserToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void toggleUserStatus(Long userId, boolean isActive) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        user.setIsActive(isActive);
        userRepository.save(user);
    }

    private UserDTO mapUserToDTO(User u) {
        return UserDTO.builder()
                .id(u.getId())
                .email(u.getEmail())
                .phone(u.getPhone())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .companyName(u.getCompanyName())
                .location(u.getLocation())
                .state(u.getState())
                .role(u.getRole().name())
                .isActive(u.getIsActive())
                .isVerified(u.getIsVerified())
                .createdAt(u.getCreatedAt())
                .build();
    }
}
