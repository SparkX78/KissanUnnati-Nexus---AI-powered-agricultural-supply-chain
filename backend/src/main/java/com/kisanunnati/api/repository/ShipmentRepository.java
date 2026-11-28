package com.kisanunnati.api.repository;

import com.kisanunnati.api.entity.Shipment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Shipment entity operations.
 */
@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    Optional<Shipment> findByReferenceNumber(String referenceNumber);

    Optional<Shipment> findByTransportJobId(Long transportJobId);

    List<Shipment> findByStatus(Shipment.ShipmentStatus status);

    Page<Shipment> findByStatus(Shipment.ShipmentStatus status, Pageable pageable);

    @Query("SELECT s FROM Shipment s WHERE LOWER(s.referenceNumber) LIKE LOWER(CONCAT('%', :reference, '%'))")
    Page<Shipment> searchByReferenceNumber(@Param("reference") String reference, Pageable pageable);

    @Query("SELECT s FROM Shipment s WHERE s.status NOT IN ('DELIVERED', 'CANCELLED', 'REJECTED') ORDER BY s.createdAt DESC")
    Page<Shipment> findActiveShipments(Pageable pageable);

    @Query("SELECT s FROM Shipment s WHERE s.buyerName = :buyerName ORDER BY s.createdAt DESC")
    List<Shipment> findByBuyerName(@Param("buyerName") String buyerName);

    List<Shipment> findByOriginAndDestination(String origin, String destination);
}
