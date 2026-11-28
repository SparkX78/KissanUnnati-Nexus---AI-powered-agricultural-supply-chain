package com.kisanunnati.api.repository;

import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for ProduceListing entity operations.
 */
@Repository
public interface ProduceListingRepository extends JpaRepository<ProduceListing, Long> {

    List<ProduceListing> findByFarmerId(Long farmerId);

    Page<ProduceListing> findByFarmerId(Long farmerId, Pageable pageable);

    Page<ProduceListing> findByCategory(ProduceListing.ProduceCategory category, Pageable pageable);

    Page<ProduceListing> findByStatus(ProduceListing.ListingStatus status, Pageable pageable);

    List<ProduceListing> findByStatusAndExpiresAtBefore(ProduceListing.ListingStatus status, LocalDateTime dateTime);

    @Query("SELECT p FROM ProduceListing p WHERE p.status = 'AVAILABLE' ORDER BY p.createdAt DESC")
    Page<ProduceListing> findAllAvailable(Pageable pageable);

    @Query("SELECT p FROM ProduceListing p WHERE p.category = :category AND p.status = 'AVAILABLE' ORDER BY p.createdAt DESC")
    Page<ProduceListing> findByCategoryAndAvailable(@Param("category") ProduceListing.ProduceCategory category, Pageable pageable);

    @Query("SELECT p FROM ProduceListing p WHERE LOWER(p.crop) LIKE LOWER(CONCAT('%', :crop, '%')) AND p.status = 'AVAILABLE'")
    Page<ProduceListing> searchByCrop(@Param("crop") String crop, Pageable pageable);
}
