package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.CreateSellerOfferRequest;
import com.kisanunnati.api.dto.SellerOfferDTO;
import com.kisanunnati.api.security.SecurityUtils;
import com.kisanunnati.api.service.SellerOfferService;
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
 * REST Controller for seller offer / procurement bid endpoints.
 */
@RestController
@RequestMapping("/api/v1/seller-offers")
@Tag(name = "Seller Offers", description = "Seller offer and procurement bid management endpoints")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class SellerOfferController {

    private final SellerOfferService sellerOfferService;

    /**
     * Create a new seller offer (buyers/owners only).
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'BUYER')")
    @Operation(summary = "Create a new seller offer (buyers/owners only)")
    public ResponseEntity<SellerOfferDTO> createOffer(@Valid @RequestBody CreateSellerOfferRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        SellerOfferDTO offer = sellerOfferService.createOffer(currentUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(offer);
    }

    /**
     * Get seller offer by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get seller offer by ID")
    public ResponseEntity<SellerOfferDTO> getOfferById(@PathVariable Long id) {
        return sellerOfferService.getOfferById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get offers for a listing.
     */
    @GetMapping("/listing/{listingId}")
    @Operation(summary = "Get offers for a listing")
    public ResponseEntity<Page<SellerOfferDTO>> getOffersByListing(
            @PathVariable Long listingId,
            Pageable pageable) {
        Page<SellerOfferDTO> offers = sellerOfferService.getOffersByListing(listingId, pageable);
        return ResponseEntity.ok(offers);
    }

    /**
     * Get my offers (buyers/owners only).
     */
    @GetMapping("/my-offers")
    @PreAuthorize("hasAnyRole('OWNER', 'BUYER')")
    @Operation(summary = "Get my offers (buyers/owners only)")
    public ResponseEntity<Page<SellerOfferDTO>> getMyOffers(Pageable pageable) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Page<SellerOfferDTO> offers = sellerOfferService.getOffersBySeller(currentUserId, pageable);
        return ResponseEntity.ok(offers);
    }

    /**
     * Get pending offers for owner.
     */
    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('OWNER', 'BUYER')")
    @Operation(summary = "Get pending offers for owner")
    public ResponseEntity<Page<SellerOfferDTO>> getPendingOffers(Pageable pageable) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Page<SellerOfferDTO> offers = sellerOfferService.getPendingOffersBySeller(currentUserId, pageable);
        return ResponseEntity.ok(offers);
    }

    /**
     * Get incoming offers for farmer across all their produce listings.
     */
    @GetMapping("/incoming")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Get incoming offers for farmer across all their listings")
    public ResponseEntity<Page<SellerOfferDTO>> getIncomingOffers(Pageable pageable) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        Page<SellerOfferDTO> offers = sellerOfferService.getIncomingOffersForFarmer(currentFarmerId, pageable);
        return ResponseEntity.ok(offers);
    }

    /**
     * Accept an offer (farmers only).
     */
    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Accept an offer (farmers only)")
    public ResponseEntity<SellerOfferDTO> acceptOffer(@PathVariable Long id) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        SellerOfferDTO offer = sellerOfferService.acceptOffer(id, currentFarmerId);
        return ResponseEntity.ok(offer);
    }

    /**
     * Reject an offer (farmers only).
     */
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('FARMER')")
    @Operation(summary = "Reject an offer (farmers only)")
    public ResponseEntity<SellerOfferDTO> rejectOffer(@PathVariable Long id) {
        Long currentFarmerId = SecurityUtils.getCurrentUserId();
        SellerOfferDTO offer = sellerOfferService.rejectOffer(id, currentFarmerId);
        return ResponseEntity.ok(offer);
    }

    /**
     * Update an offer.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'BUYER')")
    @Operation(summary = "Update an offer")
    public ResponseEntity<SellerOfferDTO> updateOffer(
            @PathVariable Long id,
            @Valid @RequestBody CreateSellerOfferRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        SellerOfferDTO offer = sellerOfferService.updateOffer(id, currentUserId, request);
        return ResponseEntity.ok(offer);
    }

    /**
     * Delete an offer.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'BUYER')")
    @Operation(summary = "Delete an offer")
    public ResponseEntity<Void> deleteOffer(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        sellerOfferService.deleteOffer(id, currentUserId);
        return ResponseEntity.ok().build();
    }
}
