package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.ShipmentDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for Shipment operations.
 */
public interface ShipmentService {

    ShipmentDTO createShipment(Long transportJobId, ShipmentDTO shipmentDTO);

    Optional<ShipmentDTO> getShipmentById(Long id);

    Optional<ShipmentDTO> getShipmentByReference(String referenceNumber);

    List<ShipmentDTO> getAllShipments();

    Page<ShipmentDTO> getShipmentsByStatus(String status, Pageable pageable);

    Page<ShipmentDTO> getActiveShipments(Pageable pageable);

    Page<ShipmentDTO> searchShipments(String reference, Pageable pageable);

    ShipmentDTO updateShipmentStatus(Long shipmentId, String status);

    ShipmentDTO markDelivered(Long shipmentId);

    ShipmentDTO updateGpsTelemetry(Long shipmentId, BigDecimal lat, BigDecimal lng, BigDecimal hoursRemaining);

    ShipmentDTO addMilestoneEvent(Long shipmentId, String status, String location, BigDecimal lat, BigDecimal lng, String description);

    ShipmentDTO updateShipment(Long shipmentId, ShipmentDTO shipmentDTO);

    void deleteShipment(Long shipmentId);

    List<ShipmentDTO> getShipmentsByRoute(String origin, String destination);
}
