package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.ProduceListingDTO;
import com.kisanunnati.api.dto.CreateProduceListingRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for ProduceListing operations.
 */
public interface ProduceListingService {

    /**
     * Create a new produce listing.
     */
    ProduceListingDTO createListing(Long farmerId, CreateProduceListingRequest request);

    /**
     * Get produce listing by ID.
     */
    Optional<ProduceListingDTO> getListingById(Long id);

    /**
     * Get all listings for a farmer.
     */
    Page<ProduceListingDTO> getListingsByFarmer(Long farmerId, Pageable pageable);

    /**
     * Get all available listings.
     */
    Page<ProduceListingDTO> getAllAvailableListings(Pageable pageable);

    /**
     * Get listings by category.
     */
    Page<ProduceListingDTO> getListingsByCategory(String category, Pageable pageable);

    /**
     * Search listings by crop name.
     */
    Page<ProduceListingDTO> searchListingsByCrop(String crop, Pageable pageable);

    /**
     * Update produce listing.
     */
    ProduceListingDTO updateListing(Long id, Long farmerId, CreateProduceListingRequest request);

    /**
     * Delete listing.
     */
    void deleteListing(Long id, Long farmerId);

    /**
     * Update listing status.
     */
    void updateListingStatus(Long id, String status);

    /**
     * Expire old listings.
     */
    void expireOldListings();
}
