package com.kisanunnati.api.repository;

import com.kisanunnati.api.entity.SellerOffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for SellerOffer entity operations.
 */
@Repository
public interface SellerOfferRepository extends JpaRepository<SellerOffer, Long> {

    List<SellerOffer> findByListingId(Long listingId);

    Page<SellerOffer> findByListingId(Long listingId, Pageable pageable);

    List<SellerOffer> findBySellerId(Long sellerId);

    Page<SellerOffer> findBySellerId(Long sellerId, Pageable pageable);

    List<SellerOffer> findByStatus(SellerOffer.OfferStatus status);

    Page<SellerOffer> findByStatus(SellerOffer.OfferStatus status, Pageable pageable);

    @Query("SELECT s FROM SellerOffer s WHERE s.listing.id = :listingId AND s.status = 'PENDING'")
    List<SellerOffer> findPendingOffersByListing(@Param("listingId") Long listingId);

    @Query("SELECT s FROM SellerOffer s WHERE s.seller.id = :sellerId AND s.status = 'PENDING'")
    Page<SellerOffer> findPendingOffersBySeller(@Param("sellerId") Long sellerId, Pageable pageable);

    @Query("SELECT s FROM SellerOffer s WHERE s.listing.farmer.id = :farmerId ORDER BY s.createdAt DESC")
    Page<SellerOffer> findIncomingOffersByFarmerId(@Param("farmerId") Long farmerId, Pageable pageable);
}
