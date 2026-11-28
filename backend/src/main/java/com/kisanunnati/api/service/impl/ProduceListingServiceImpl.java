package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.CreateProduceListingRequest;
import com.kisanunnati.api.dto.ProduceListingDTO;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.exception.UnauthorizedException;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.semantic.ListingEmbeddingService;
import com.kisanunnati.api.service.ProduceListingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of ProduceListingService with ownership verification and transactional consistency.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProduceListingServiceImpl implements ProduceListingService {

    private final ProduceListingRepository produceListingRepository;
    private final UserRepository userRepository;
    private final ListingEmbeddingService listingEmbeddingService;

    @jakarta.annotation.PostConstruct
    public void seedInitialListingsIfEmpty() {
        if (produceListingRepository.count() == 0) {
            userRepository.findByEmail("farmer@kisanunnati.local").ifPresent(farmer -> {
                log.info("Seeding initial produce listings for demonstration...");
                createSeedListing(farmer, "Tomato", "Hybrid Red", ProduceListing.ProduceCategory.VEGETABLE, new java.math.BigDecimal("150.00"), "quintal", new java.math.BigDecimal("1850.00"), "Greater Noida, UP", "Farm-fresh organic hybrid tomatoes harvested this morning. Fully certified organic.", ProduceListing.QualityGrade.GRADE_A, true);
                createSeedListing(farmer, "Wheat", "Sharbati", ProduceListing.ProduceCategory.GRAIN, new java.math.BigDecimal("400.00"), "quintal", new java.math.BigDecimal("2480.00"), "Ludhiana, Punjab", "Premium Sharbati wheat grains, high gluten content, triple-cleaned.", ProduceListing.QualityGrade.GRADE_A, true);
                createSeedListing(farmer, "Rice", "Basmati 1121", ProduceListing.ProduceCategory.GRAIN, new java.math.BigDecimal("250.00"), "quintal", new java.math.BigDecimal("4400.00"), "Karnal, Haryana", "Aromatic long-grain Basmati 1121 ready for wholesale dispatch.", ProduceListing.QualityGrade.GRADE_A, false);
                createSeedListing(farmer, "Onion", "Red Nashik", ProduceListing.ProduceCategory.VEGETABLE, new java.math.BigDecimal("300.00"), "quintal", new java.math.BigDecimal("2100.00"), "Lasalgaon, Maharashtra", "Medium to large size red onions, cured for long storage transit.", ProduceListing.QualityGrade.GRADE_A, false);
                createSeedListing(farmer, "Soybean", "Yellow JS 335", ProduceListing.ProduceCategory.OILSEED, new java.math.BigDecimal("180.00"), "quintal", new java.math.BigDecimal("4600.00"), "Indore, MP", "High oil-content yellow soybean suitable for processing plants.", ProduceListing.QualityGrade.GRADE_A, true);
            });
        }
    }

    private void createSeedListing(User farmer, String crop, String variety, ProduceListing.ProduceCategory cat, java.math.BigDecimal qty, String unit, java.math.BigDecimal price, String loc, String desc, ProduceListing.QualityGrade quality, boolean organic) {
        ProduceListing listing = ProduceListing.builder()
                .farmer(farmer)
                .crop(crop)
                .variety(variety)
                .category(cat)
                .quantityAvailable(qty)
                .unit(unit)
                .askingPrice(price)
                .location(loc)
                .description(desc)
                .quality(quality)
                .certifiedOrganic(organic)
                .harvestDate(java.time.LocalDate.now().minusDays(2))
                .availableFrom(java.time.LocalDate.now())
                .status(ProduceListing.ListingStatus.AVAILABLE)
                .offersCount(0)
                .build();
        produceListingRepository.save(listing);
    }

    @Override
    @Transactional
    public ProduceListingDTO createListing(Long farmerId, CreateProduceListingRequest request) {
        log.info("Creating produce listing for farmer ID: {}", farmerId);
        User farmer = userRepository.findById(farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer user not found with id: " + farmerId));

        ProduceListing.ProduceCategory category;
        try {
            category = ProduceListing.ProduceCategory.valueOf(request.getCategory().toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid category: " + request.getCategory());
        }

        ProduceListing.QualityGrade quality;
        try {
            String q = request.getQuality().toUpperCase().replace(" ", "_").trim();
            quality = ProduceListing.QualityGrade.valueOf(q);
        } catch (IllegalArgumentException e) {
            quality = ProduceListing.QualityGrade.GRADE_A;
        }

        ProduceListing listing = ProduceListing.builder()
                .farmer(farmer)
                .crop(request.getCrop().trim())
                .variety(request.getVariety())
                .category(category)
                .quantityAvailable(request.getQuantityAvailable())
                .unit(request.getUnit().trim())
                .askingPrice(request.getAskingPrice())
                .description(request.getDescription())
                .certifiedOrganic(Boolean.TRUE.equals(request.getCertifiedOrganic()))
                .quality(quality)
                .harvestDate(request.getHarvestDate())
                .availableFrom(request.getAvailableFrom())
                .location(request.getLocation() != null ? request.getLocation() : farmer.getLocation())
                .status(ProduceListing.ListingStatus.AVAILABLE)
                .offersCount(0)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();

        ProduceListing saved = produceListingRepository.save(listing);
        listingEmbeddingService.index(saved);
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProduceListingDTO> getListingById(Long id) {
        return produceListingRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProduceListingDTO> getListingsByFarmer(Long farmerId, Pageable pageable) {
        return produceListingRepository.findByFarmerId(farmerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProduceListingDTO> getAllAvailableListings(Pageable pageable) {
        return produceListingRepository.findAllAvailable(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProduceListingDTO> getListingsByCategory(String categoryStr, Pageable pageable) {
        try {
            ProduceListing.ProduceCategory category = ProduceListing.ProduceCategory.valueOf(categoryStr.toUpperCase().trim());
            return produceListingRepository.findByCategoryAndAvailable(category, pageable).map(this::mapToDTO);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid category filter: " + categoryStr);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProduceListingDTO> searchListingsByCrop(String crop, Pageable pageable) {
        return produceListingRepository.searchByCrop(crop.trim(), pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional
    public ProduceListingDTO updateListing(Long id, Long farmerId, CreateProduceListingRequest request) {
        ProduceListing listing = produceListingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produce listing not found with id: " + id));

        // Ownership verification
        if (!listing.getFarmer().getId().equals(farmerId)) {
            throw new UnauthorizedException("You are not authorized to update another farmer's listing");
        }

        listing.setCrop(request.getCrop().trim());
        listing.setVariety(request.getVariety());
        try {
            listing.setCategory(ProduceListing.ProduceCategory.valueOf(request.getCategory().toUpperCase().trim()));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid category: " + request.getCategory());
        }

        listing.setQuantityAvailable(request.getQuantityAvailable());
        listing.setUnit(request.getUnit().trim());
        listing.setAskingPrice(request.getAskingPrice());
        listing.setDescription(request.getDescription());
        listing.setCertifiedOrganic(Boolean.TRUE.equals(request.getCertifiedOrganic()));
        listing.setHarvestDate(request.getHarvestDate());
        listing.setAvailableFrom(request.getAvailableFrom());
        if (request.getLocation() != null) {
            listing.setLocation(request.getLocation());
        }

        ProduceListing updated = produceListingRepository.save(listing);
        listingEmbeddingService.index(updated);
        return mapToDTO(updated);
    }

    @Override
    @Transactional
    public void deleteListing(Long id, Long farmerId) {
        ProduceListing listing = produceListingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produce listing not found with id: " + id));

        // Ownership verification
        if (!listing.getFarmer().getId().equals(farmerId)) {
            throw new UnauthorizedException("You are not authorized to delete another farmer's listing");
        }

        produceListingRepository.delete(listing);
    }

    @Override
    @Transactional
    public void updateListingStatus(Long id, String statusStr) {
        ProduceListing listing = produceListingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produce listing not found with id: " + id));

        try {
            ProduceListing.ListingStatus status = ProduceListing.ListingStatus.valueOf(statusStr.toUpperCase().trim());
            listing.setStatus(status);
            produceListingRepository.save(listing);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid listing status: " + statusStr);
        }
    }

    @Override
    @Transactional
    public void expireOldListings() {
        List<ProduceListing> expired = produceListingRepository.findByStatusAndExpiresAtBefore(
                ProduceListing.ListingStatus.AVAILABLE, LocalDateTime.now());
        for (ProduceListing listing : expired) {
            listing.setStatus(ProduceListing.ListingStatus.EXPIRED);
        }
        produceListingRepository.saveAll(expired);
    }

    private ProduceListingDTO mapToDTO(ProduceListing p) {
        String farmerName = "";
        String farmerLocation = "";
        if (p.getFarmer() != null) {
            farmerName = (p.getFarmer().getFirstName() != null ? p.getFarmer().getFirstName() : "") + " " +
                         (p.getFarmer().getLastName() != null ? p.getFarmer().getLastName() : "");
            farmerLocation = p.getFarmer().getLocation();
        }

        return ProduceListingDTO.builder()
                .id(p.getId())
                .farmerId(p.getFarmer() != null ? p.getFarmer().getId() : null)
                .farmerName(farmerName.trim().isEmpty() ? "Verified Farmer" : farmerName.trim())
                .farmerLocation(p.getLocation() != null ? p.getLocation() : farmerLocation)
                .crop(p.getCrop())
                .variety(p.getVariety())
                .category(p.getCategory() != null ? p.getCategory().name() : null)
                .quantityAvailable(p.getQuantityAvailable())
                .unit(p.getUnit())
                .askingPrice(p.getAskingPrice())
                .description(p.getDescription())
                .certifiedOrganic(p.isCertifiedOrganic())
                .quality(p.getQuality() != null ? p.getQuality().name() : null)
                .harvestDate(p.getHarvestDate())
                .availableFrom(p.getAvailableFrom())
                .location(p.getLocation())
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .offersCount(p.getOffersCount())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .expiresAt(p.getExpiresAt())
                .build();
    }
}
