package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.ShipmentDTO;
import com.kisanunnati.api.entity.Shipment;
import com.kisanunnati.api.entity.ShipmentEvent;
import com.kisanunnati.api.entity.TransportJob;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.repository.ShipmentRepository;
import com.kisanunnati.api.repository.TransportJobRepository;
import com.kisanunnati.api.service.ShipmentService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation of ShipmentService managing full shipment lifecycle,
 * milestone events, GPS telemetry updates, and transparent tracking.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final TransportJobRepository transportJobRepository;

    @Override
    @Transactional
    public ShipmentDTO createShipment(Long transportJobId, ShipmentDTO shipmentDTO) {
        log.info("Creating shipment for transport job ID: {}", transportJobId);
        TransportJob job = transportJobRepository.findById(transportJobId)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + transportJobId));

        if (shipmentRepository.findByTransportJobId(transportJobId).isPresent()) {
            throw new BusinessException("A shipment already exists for transport job ID: " + transportJobId);
        }

        String ref = shipmentDTO.getReferenceNumber() != null ? shipmentDTO.getReferenceNumber() :
                "SHP-" + LocalDate.now().getYear() + "-" + String.format("%04d", job.getId());

        Shipment shipment = Shipment.builder()
                .transportJob(job)
                .referenceNumber(ref)
                .crop(shipmentDTO.getCrop() != null ? shipmentDTO.getCrop() : (job.getListing() != null ? job.getListing().getCrop() : "Produce"))
                .quantity(shipmentDTO.getQuantity() != null ? shipmentDTO.getQuantity() : job.getQuantity())
                .unit(shipmentDTO.getUnit() != null ? shipmentDTO.getUnit() : "quintal")
                .origin(shipmentDTO.getOrigin() != null ? shipmentDTO.getOrigin() : job.getPickupLocation())
                .destination(shipmentDTO.getDestination() != null ? shipmentDTO.getDestination() : job.getDropLocation())
                .status(Shipment.ShipmentStatus.CONFIRMED)
                .logisticsPartner(shipmentDTO.getLogisticsPartner() != null ? shipmentDTO.getLogisticsPartner() : "Standard AgriLogistics")
                .vehicleNumber(shipmentDTO.getVehicleNumber())
                .dispatchDate(shipmentDTO.getDispatchDate() != null ? shipmentDTO.getDispatchDate() : job.getScheduledDate())
                .expectedDelivery(shipmentDTO.getExpectedDelivery() != null ? shipmentDTO.getExpectedDelivery() : job.getScheduledDate().plusDays(2))
                .buyerName(shipmentDTO.getBuyerName() != null ? shipmentDTO.getBuyerName() : "Buyer")
                .amount(shipmentDTO.getAmount() != null ? shipmentDTO.getAmount() : job.getPaymentAmount())
                .currentLat(shipmentDTO.getCurrentLat())
                .currentLng(shipmentDTO.getCurrentLng())
                .estimatedHoursRemaining(shipmentDTO.getEstimatedHoursRemaining())
                .routeSummary(shipmentDTO.getRouteSummary())
                .build();

        // Add initial event
        ShipmentEvent createdEvent = ShipmentEvent.builder()
                .shipment(shipment)
                .status(Shipment.ShipmentStatus.CONFIRMED.name())
                .location(shipment.getOrigin())
                .description("Shipment created and confirmed for dispatch.")
                .eventTime(LocalDateTime.now())
                .build();
        shipment.getEvents().add(createdEvent);

        Shipment saved = shipmentRepository.save(shipment);
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ShipmentDTO> getShipmentById(Long id) {
        return shipmentRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ShipmentDTO> getShipmentByReference(String referenceNumber) {
        return shipmentRepository.findByReferenceNumber(referenceNumber.trim()).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentDTO> getAllShipments() {
        return shipmentRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ShipmentDTO> searchShipments(String reference, Pageable pageable) {
        return shipmentRepository.searchByReferenceNumber(reference.trim(), pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ShipmentDTO> getActiveShipments(Pageable pageable) {
        return shipmentRepository.findActiveShipments(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ShipmentDTO> getShipmentsByStatus(String statusStr, Pageable pageable) {
        try {
            Shipment.ShipmentStatus status = Shipment.ShipmentStatus.valueOf(statusStr.toUpperCase().trim());
            return shipmentRepository.findByStatus(status, pageable).map(this::mapToDTO);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid shipment status: " + statusStr);
        }
    }

    @Override
    @Transactional
    public ShipmentDTO markDelivered(Long id) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + id));

        shipment.setStatus(Shipment.ShipmentStatus.DELIVERED);
        shipment.setActualDelivery(LocalDate.now());

        ShipmentEvent deliveredEvent = ShipmentEvent.builder()
                .shipment(shipment)
                .status(Shipment.ShipmentStatus.DELIVERED.name())
                .location(shipment.getDestination())
                .description("Cargo delivered successfully. Buyer confirmed receipt.")
                .eventTime(LocalDateTime.now())
                .build();
        shipment.getEvents().add(deliveredEvent);

        Shipment saved = shipmentRepository.save(shipment);

        if (shipment.getTransportJob() != null) {
            TransportJob job = shipment.getTransportJob();
            job.setStatus(TransportJob.JobStatus.DELIVERED);
            transportJobRepository.save(job);
        }

        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ShipmentDTO updateShipmentStatus(Long id, String statusStr) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + id));

        try {
            Shipment.ShipmentStatus status = Shipment.ShipmentStatus.valueOf(statusStr.toUpperCase().trim());
            shipment.setStatus(status);
            if (status == Shipment.ShipmentStatus.DELIVERED) {
                shipment.setActualDelivery(LocalDate.now());
            }

            ShipmentEvent event = ShipmentEvent.builder()
                    .shipment(shipment)
                    .status(status.name())
                    .location(status == Shipment.ShipmentStatus.DELIVERED ? shipment.getDestination() : shipment.getOrigin())
                    .description("Shipment status updated to " + status.name())
                    .eventTime(LocalDateTime.now())
                    .build();
            shipment.getEvents().add(event);

            Shipment saved = shipmentRepository.save(shipment);
            return mapToDTO(saved);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid shipment status: " + statusStr);
        }
    }

    @Override
    @Transactional
    public ShipmentDTO updateGpsTelemetry(Long shipmentId, BigDecimal lat, BigDecimal lng, BigDecimal hoursRemaining) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));

        shipment.setCurrentLat(lat);
        shipment.setCurrentLng(lng);
        if (hoursRemaining != null) shipment.setEstimatedHoursRemaining(hoursRemaining);

        ShipmentEvent gpsEvent = ShipmentEvent.builder()
                .shipment(shipment)
                .status("GPS_TELEMETRY_UPDATE")
                .location("Transit Coordinates: " + lat + ", " + lng)
                .latitude(lat)
                .longitude(lng)
                .description("Automated GPS waypoint position logged.")
                .eventTime(LocalDateTime.now())
                .build();
        shipment.getEvents().add(gpsEvent);

        Shipment saved = shipmentRepository.save(shipment);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ShipmentDTO addMilestoneEvent(Long shipmentId, String status, String location, BigDecimal lat, BigDecimal lng, String description) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + shipmentId));

        ShipmentEvent event = ShipmentEvent.builder()
                .shipment(shipment)
                .status(status)
                .location(location)
                .latitude(lat)
                .longitude(lng)
                .description(description)
                .eventTime(LocalDateTime.now())
                .build();
        shipment.getEvents().add(event);

        Shipment saved = shipmentRepository.save(shipment);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public ShipmentDTO updateShipment(Long id, ShipmentDTO dto) {
        Shipment shipment = shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found with id: " + id));

        if (dto.getQuantity() != null) shipment.setQuantity(dto.getQuantity());
        if (dto.getOrigin() != null) shipment.setOrigin(dto.getOrigin());
        if (dto.getDestination() != null) shipment.setDestination(dto.getDestination());
        if (dto.getLogisticsPartner() != null) shipment.setLogisticsPartner(dto.getLogisticsPartner());
        if (dto.getVehicleNumber() != null) shipment.setVehicleNumber(dto.getVehicleNumber());
        if (dto.getDispatchDate() != null) shipment.setDispatchDate(dto.getDispatchDate());
        if (dto.getExpectedDelivery() != null) shipment.setExpectedDelivery(dto.getExpectedDelivery());
        if (dto.getBuyerName() != null) shipment.setBuyerName(dto.getBuyerName());
        if (dto.getAmount() != null) shipment.setAmount(dto.getAmount());
        if (dto.getCurrentLat() != null) shipment.setCurrentLat(dto.getCurrentLat());
        if (dto.getCurrentLng() != null) shipment.setCurrentLng(dto.getCurrentLng());

        Shipment saved = shipmentRepository.save(shipment);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public void deleteShipment(Long id) {
        if (!shipmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Shipment not found with id: " + id);
        }
        shipmentRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShipmentDTO> getShipmentsByRoute(String origin, String destination) {
        return shipmentRepository.findByOriginAndDestination(origin, destination).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private ShipmentDTO mapToDTO(Shipment s) {
        List<ShipmentDTO.ShipmentEventDTO> eventDTOs = s.getEvents() != null ?
                s.getEvents().stream().map(e -> ShipmentDTO.ShipmentEventDTO.builder()
                        .id(e.getId())
                        .status(e.getStatus())
                        .location(e.getLocation())
                        .latitude(e.getLatitude())
                        .longitude(e.getLongitude())
                        .description(e.getDescription())
                        .eventTime(e.getEventTime())
                        .build()).collect(Collectors.toList()) : new ArrayList<>();

        return ShipmentDTO.builder()
                .id(s.getId())
                .transportJobId(s.getTransportJob() != null ? s.getTransportJob().getId() : null)
                .referenceNumber(s.getReferenceNumber())
                .crop(s.getCrop())
                .quantity(s.getQuantity())
                .unit(s.getUnit())
                .origin(s.getOrigin())
                .destination(s.getDestination())
                .status(s.getStatus() != null ? s.getStatus().name() : null)
                .logisticsPartner(s.getLogisticsPartner())
                .vehicleNumber(s.getVehicleNumber())
                .dispatchDate(s.getDispatchDate())
                .expectedDelivery(s.getExpectedDelivery())
                .actualDelivery(s.getActualDelivery())
                .buyerName(s.getBuyerName())
                .amount(s.getAmount())
                .currentLat(s.getCurrentLat())
                .currentLng(s.getCurrentLng())
                .estimatedHoursRemaining(s.getEstimatedHoursRemaining())
                .routeSummary(s.getRouteSummary())
                .events(eventDTOs)
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
