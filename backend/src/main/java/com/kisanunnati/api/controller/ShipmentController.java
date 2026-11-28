package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.ShipmentDTO;
import com.kisanunnati.api.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for shipment lifecycle, GPS milestones, and order tracking endpoints.
 */
@RestController
@RequestMapping("/api/v1/shipments")
@Tag(name = "Shipments", description = "Shipment tracking and logistics lifecycle management endpoints")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class ShipmentController {

    private final ShipmentService shipmentService;

    /**
     * Create a new shipment.
     */
    @PostMapping
    @Operation(summary = "Create a new shipment")
    public ResponseEntity<ShipmentDTO> createShipment(
            @RequestParam Long transportJobId,
            @Valid @RequestBody ShipmentDTO shipmentDTO) {
        ShipmentDTO shipment = shipmentService.createShipment(transportJobId, shipmentDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(shipment);
    }

    /**
     * Get all shipments as a list.
     */
    @GetMapping("/all")
    @Operation(summary = "Get all shipments list")
    public ResponseEntity<List<ShipmentDTO>> getAllShipments() {
        return ResponseEntity.ok(shipmentService.getAllShipments());
    }

    /**
     * Get shipment by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get shipment by ID")
    public ResponseEntity<ShipmentDTO> getShipmentById(@PathVariable Long id) {
        return shipmentService.getShipmentById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get shipment by reference number.
     */
    @GetMapping("/reference/{referenceNumber}")
    @Operation(summary = "Get shipment by reference number")
    public ResponseEntity<ShipmentDTO> getShipmentByReference(@PathVariable String referenceNumber) {
        return shipmentService.getShipmentByReference(referenceNumber)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Search shipments by reference number.
     */
    @GetMapping("/search")
    @Operation(summary = "Search shipments by reference number")
    public ResponseEntity<Page<ShipmentDTO>> searchShipments(
            @RequestParam String reference,
            Pageable pageable) {
        Page<ShipmentDTO> shipments = shipmentService.searchShipments(reference, pageable);
        return ResponseEntity.ok(shipments);
    }

    /**
     * Get active shipments (pending/in transit).
     */
    @GetMapping
    @Operation(summary = "Get active shipments (pending/in transit)")
    public ResponseEntity<Page<ShipmentDTO>> getActiveShipments(Pageable pageable) {
        Page<ShipmentDTO> shipments = shipmentService.getActiveShipments(pageable);
        return ResponseEntity.ok(shipments);
    }

    /**
     * Get shipments by status.
     */
    @GetMapping("/status/{status}")
    @Operation(summary = "Get shipments by status")
    public ResponseEntity<Page<ShipmentDTO>> getShipmentsByStatus(
            @PathVariable String status,
            Pageable pageable) {
        Page<ShipmentDTO> shipments = shipmentService.getShipmentsByStatus(status, pageable);
        return ResponseEntity.ok(shipments);
    }

    /**
     * Mark shipment as delivered.
     */
    @PostMapping("/{id}/delivered")
    @Operation(summary = "Mark shipment as delivered")
    public ResponseEntity<ShipmentDTO> markDelivered(@PathVariable Long id) {
        ShipmentDTO shipment = shipmentService.markDelivered(id);
        return ResponseEntity.ok(shipment);
    }

    /**
     * Update shipment status.
     */
    @PutMapping("/{id}/status")
    @Operation(summary = "Update shipment status")
    public ResponseEntity<ShipmentDTO> updateShipmentStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        ShipmentDTO shipment = shipmentService.updateShipmentStatus(id, status);
        return ResponseEntity.ok(shipment);
    }

    /**
     * Log GPS telemetry update.
     */
    @PostMapping("/{id}/telemetry")
    @Operation(summary = "Log actual or simulated GPS telemetry update")
    public ResponseEntity<ShipmentDTO> updateGpsTelemetry(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        BigDecimal lat = new BigDecimal(payload.get("latitude").toString());
        BigDecimal lng = new BigDecimal(payload.get("longitude").toString());
        BigDecimal hours = payload.containsKey("hoursRemaining") ?
                new BigDecimal(payload.get("hoursRemaining").toString()) : null;
        ShipmentDTO updated = shipmentService.updateGpsTelemetry(id, lat, lng, hours);
        return ResponseEntity.ok(updated);
    }

    /**
     * Add milestone event.
     */
    @PostMapping("/{id}/milestones")
    @Operation(summary = "Add milestone event to tracking timeline")
    public ResponseEntity<ShipmentDTO> addMilestoneEvent(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        String status = (String) payload.getOrDefault("status", "IN_TRANSIT");
        String location = (String) payload.getOrDefault("location", "");
        String description = (String) payload.getOrDefault("description", "Milestone reached.");
        BigDecimal lat = payload.containsKey("latitude") ? new BigDecimal(payload.get("latitude").toString()) : null;
        BigDecimal lng = payload.containsKey("longitude") ? new BigDecimal(payload.get("longitude").toString()) : null;

        ShipmentDTO updated = shipmentService.addMilestoneEvent(id, status, location, lat, lng, description);
        return ResponseEntity.ok(updated);
    }

    /**
     * Update shipment.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update shipment")
    public ResponseEntity<ShipmentDTO> updateShipment(
            @PathVariable Long id,
            @Valid @RequestBody ShipmentDTO shipmentDTO) {
        ShipmentDTO shipment = shipmentService.updateShipment(id, shipmentDTO);
        return ResponseEntity.ok(shipment);
    }

    /**
     * Delete shipment.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete shipment")
    public ResponseEntity<Void> deleteShipment(@PathVariable Long id) {
        shipmentService.deleteShipment(id);
        return ResponseEntity.ok().build();
    }
}
