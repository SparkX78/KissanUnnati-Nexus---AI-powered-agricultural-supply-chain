package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.SellerOfferDTO;
import com.kisanunnati.api.dto.CreateSellerOfferRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for SellerOffer operations.
 */
public interface SellerOfferService {

    /**
     * Create a new seller offer.
     */
    SellerOfferDTO createOffer(Long sellerId, CreateSellerOfferRequest request);

    /**
     * Get offer by ID.
     */
    Optional<SellerOfferDTO> getOfferById(Long id);

    /**
     * Get all offers for a listing.
     */
    Page<SellerOfferDTO> getOffersByListing(Long listingId, Pageable pageable);

    /**
     * Get all offers from a seller.
     */
    Page<SellerOfferDTO> getOffersBySeller(Long sellerId, Pageable pageable);

    /**
     * Get pending offers for a seller.
     */
    Page<SellerOfferDTO> getPendingOffersBySeller(Long sellerId, Pageable pageable);

    /**
     * Get incoming offers for a farmer across all their listings.
     */
    Page<SellerOfferDTO> getIncomingOffersForFarmer(Long farmerId, Pageable pageable);

    /**
     * Accept an offer.
     */
    SellerOfferDTO acceptOffer(Long offerId, Long farmerId);

    /**
     * Reject an offer.
     */
    SellerOfferDTO rejectOffer(Long offerId, Long farmerId);

    /**
     * Update offer.
     */
    SellerOfferDTO updateOffer(Long id, Long sellerId, CreateSellerOfferRequest request);

    /**
     * Delete offer.
     */
    void deleteOffer(Long id, Long sellerId);
}
