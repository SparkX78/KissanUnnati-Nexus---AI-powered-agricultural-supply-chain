package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.CreateProduceListingRequest;
import com.kisanunnati.api.dto.ProduceListingDTO;
import com.kisanunnati.api.security.SecurityUtils;
import com.kisanunnati.api.service.ProduceListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for produce listing endpoints with user authentication & ownership verification.
 */
@RestController
@RequestMapping("/api/v1/produce-listings")
@Tag(name = "Produce Listings", description = "Produce listing management endpoints")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class ProduceListingController {

    private final ProduceListingService produceListingService;

    /**
     * Create a new produce listing (farmers only).
     */
    @PostMapping
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Create a new produce listing (farmers only)")
    public ResponseEntity<ProduceListingDTO> createListing(@Valid @RequestBody CreateProduceListingRequest request) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        ProduceListingDTO listing = produceListingService.createListing(currentFarmerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(listing);
    }

    /**
     * Get produce listing by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get produce listing by ID")
    public ResponseEntity<ProduceListingDTO> getListingById(@PathVariable Long id) {
        return produceListingService.getListingById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get all available listings with pagination.
     */
    @GetMapping
    @Operation(summary = "Get all available listings with pagination")
    public ResponseEntity<Page<ProduceListingDTO>> getAllAvailableListings(Pageable pageable) {
        Page<ProduceListingDTO> listings = produceListingService.getAllAvailableListings(pageable);
        return ResponseEntity.ok(listings);
    }

    /**
     * Get listings by category.
     */
    @GetMapping("/category/{category}")
    @Operation(summary = "Get listings by category")
    public ResponseEntity<Page<ProduceListingDTO>> getListingsByCategory(
            @PathVariable String category,
            Pageable pageable) {
        Page<ProduceListingDTO> listings = produceListingService.getListingsByCategory(category, pageable);
        return ResponseEntity.ok(listings);
    }

    /**
     * Search listings by crop name.
     */
    @GetMapping("/search")
    @Operation(summary = "Search listings by crop name")
    public ResponseEntity<Page<ProduceListingDTO>> searchListings(
            @RequestParam String crop,
            Pageable pageable) {
        Page<ProduceListingDTO> listings = produceListingService.searchListingsByCrop(crop, pageable);
        return ResponseEntity.ok(listings);
    }

    /**
     * Get my listings (farmers only).
     */
    @GetMapping("/my-listings")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Get my listings (farmers only)")
    public ResponseEntity<Page<ProduceListingDTO>> getMyListings(Pageable pageable) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        Page<ProduceListingDTO> listings = produceListingService.getListingsByFarmer(currentFarmerId, pageable);
        return ResponseEntity.ok(listings);
    }

    /**
     * Update a produce listing.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Update a produce listing")
    public ResponseEntity<ProduceListingDTO> updateListing(
            @PathVariable Long id,
            @Valid @RequestBody CreateProduceListingRequest request) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        ProduceListingDTO listing = produceListingService.updateListing(id, currentFarmerId, request);
        return ResponseEntity.ok(listing);
    }

    /**
     * Delete a produce listing.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Delete a produce listing")
    public ResponseEntity<Void> deleteListing(@PathVariable Long id) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        produceListingService.deleteListing(id, currentFarmerId);
        return ResponseEntity.ok().build();
    }

    /**
     * Update listing status.
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Update listing status")
    public ResponseEntity<Void> updateListingStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        produceListingService.updateListingStatus(id, status);
        return ResponseEntity.ok().build();
    }
}
