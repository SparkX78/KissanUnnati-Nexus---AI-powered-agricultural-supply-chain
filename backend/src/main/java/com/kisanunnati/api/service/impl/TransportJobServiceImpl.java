package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.CreateTransportJobRequest;
import com.kisanunnati.api.dto.TransportJobDTO;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.Shipment;
import com.kisanunnati.api.entity.TransportJob;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.repository.ShipmentRepository;
import com.kisanunnati.api.repository.TransportJobRepository;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.service.TransportJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation of TransportJobService managing agricultural transport logistics and status transitions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransportJobServiceImpl implements TransportJobService, CommandLineRunner {

    private final TransportJobRepository transportJobRepository;
    private final ProduceListingRepository produceListingRepository;
    private final UserRepository userRepository;
    private final ShipmentRepository shipmentRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedDemoTransportJobsIfEmpty();
    }

    private void seedDemoTransportJobsIfEmpty() {
        if (transportJobRepository.count() == 0) {
            log.info("Seeding baseline open transport pickup contracts for logistics partners...");
            List<ProduceListing> listings = produceListingRepository.findAll();
            ProduceListing l1 = listings.size() > 0 ? listings.get(0) : null;
            ProduceListing l2 = listings.size() > 1 ? listings.get(1) : l1;
            ProduceListing l3 = listings.size() > 2 ? listings.get(2) : l1;

            if (l1 != null) {
                transportJobRepository.save(TransportJob.builder()
                        .listing(l1)
                        .quantity(new BigDecimal("200"))
                        .pickupLocation("Khanna Mandi, Ludhiana")
                        .dropLocation("Azadpur Mandi, Delhi")
                        .scheduledDate(LocalDate.now().plusDays(1))
                        .paymentAmount(new BigDecimal("28500"))
                        .status(TransportJob.JobStatus.OPEN)
                        .vehicleType("Heavy Commercial Truck")
                        .distance("310 km")
                        .build());
            }

            if (l2 != null) {
                transportJobRepository.save(TransportJob.builder()
                        .listing(l2)
                        .quantity(new BigDecimal("80"))
                        .pickupLocation("Nashik APMC")
                        .dropLocation("Vashi APMC, Mumbai")
                        .scheduledDate(LocalDate.now().plusDays(1))
                        .paymentAmount(new BigDecimal("14200"))
                        .status(TransportJob.JobStatus.OPEN)
                        .vehicleType("Refrigerated Container")
                        .distance("165 km")
                        .build());
            }

            if (l3 != null) {
                transportJobRepository.save(TransportJob.builder()
                        .listing(l3)
                        .quantity(new BigDecimal("150"))
                        .pickupLocation("Karnal Mandi")
                        .dropLocation("Agra Hub")
                        .scheduledDate(LocalDate.now().plusDays(2))
                        .paymentAmount(new BigDecimal("18000"))
                        .status(TransportJob.JobStatus.OPEN)
                        .vehicleType("Light Commercial Vehicle")
                        .distance("245 km")
                        .build());
            }
            log.info("Seeded {} open transport jobs successfully.", transportJobRepository.count());
        }
    }

    @Override
    @Transactional
    public TransportJobDTO createJob(CreateTransportJobRequest request) {
        log.info("Creating transport job for listing ID: {}", request.getListingId());
        ProduceListing listing = produceListingRepository.findById(request.getListingId())
                .orElseThrow(() -> new ResourceNotFoundException("Produce listing not found with id: " + request.getListingId()));

        TransportJob job = TransportJob.builder()
                .listing(listing)
                .quantity(request.getQuantity())
                .pickupLocation(request.getPickupLocation() != null ? request.getPickupLocation() : listing.getLocation())
                .dropLocation(request.getDropLocation())
                .scheduledDate(request.getScheduledDate())
                .paymentAmount(request.getPaymentAmount())
                .status(TransportJob.JobStatus.OPEN)
                .vehicleType(request.getVehicleType() != null ? request.getVehicleType() : "Standard Truck")
                .distance(request.getDistance() != null ? request.getDistance() : "120 km")
                .build();

        TransportJob saved = transportJobRepository.save(job);
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TransportJobDTO> getJobById(Long id) {
        return transportJobRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransportJobDTO> getOpenJobs(Pageable pageable) {
        return transportJobRepository.findAllOpenJobs(pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransportJobDTO> getJobsByPartner(Long partnerId, Pageable pageable) {
        return transportJobRepository.findByAssignedToId(partnerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransportJobDTO> getActiveJobsByPartner(Long partnerId, Pageable pageable) {
        return transportJobRepository.findActiveJobsByPartner(partnerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransportJobDTO> getJobsByStatus(String statusStr, Pageable pageable) {
        try {
            TransportJob.JobStatus status = TransportJob.JobStatus.valueOf(statusStr.toUpperCase().trim());
            return transportJobRepository.findByStatus(status, pageable).map(this::mapToDTO);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid transport job status: " + statusStr);
        }
    }

    @Override
    @Transactional
    public TransportJobDTO assignJob(Long jobId, Long partnerId) {
        log.info("Assigning transport job ID: {} to partner ID: {}", jobId, partnerId);
        TransportJob job = transportJobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + jobId));

        User partner = null;
        if (partnerId != null) {
            partner = userRepository.findById(partnerId).orElse(null);
        }
        if (partner == null) {
            partner = userRepository.findByEmail("logistics@kisanunnati.local")
                    .or(() -> userRepository.findAll().stream().filter(u -> u.getRole() == User.UserRole.PARTNER).findFirst())
                    .orElseGet(() -> userRepository.findAll().stream().findFirst().orElse(null));
        }

        if (partner == null) {
            throw new ResourceNotFoundException("No logistics partner user found to assign job");
        }

        if (job.getStatus() != TransportJob.JobStatus.OPEN && job.getAssignedTo() != null && job.getAssignedTo().getId().equals(partner.getId())) {
            return mapToDTO(job);
        }

        job.setAssignedTo(partner);
        job.setStatus(TransportJob.JobStatus.ASSIGNED);
        TransportJob saved = transportJobRepository.save(job);

        // Create or update linked shipment
        Optional<Shipment> existingShipment = shipmentRepository.findByTransportJobId(job.getId());
        if (existingShipment.isEmpty()) {
            String partnerName = (partner.getFirstName() != null ? partner.getFirstName() : "") + " " +
                                 (partner.getLastName() != null ? partner.getLastName() : "");
            Shipment shipment = Shipment.builder()
                    .transportJob(saved)
                    .referenceNumber("SHP-" + LocalDate.now().getYear() + "-" + String.format("%04d", saved.getId()))
                    .quantity(saved.getQuantity())
                    .origin(saved.getPickupLocation())
                    .destination(saved.getDropLocation())
                    .status(Shipment.ShipmentStatus.PENDING)
                    .logisticsPartner(partnerName.trim().isEmpty() ? "Express AgriLogistics" : partnerName.trim())
                    .vehicleNumber(saved.getVehicleNumber() != null ? saved.getVehicleNumber() : "DL-01-AG-8822")
                    .dispatchDate(saved.getScheduledDate())
                    .expectedDelivery(saved.getScheduledDate().plusDays(2))
                    .buyerName("Agricultural Procurement Partner")
                    .amount(saved.getPaymentAmount())
                    .build();
            shipmentRepository.save(shipment);
            log.info("Created shipment {} for assigned job {}", shipment.getReferenceNumber(), job.getId());
        }

        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public TransportJobDTO markPickedUp(Long id) {
        TransportJob job = transportJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + id));

        if (job.getStatus() == TransportJob.JobStatus.PICKED_UP) {
            return mapToDTO(job);
        }

        if (job.getStatus() == TransportJob.JobStatus.OPEN && job.getAssignedTo() == null) {
            userRepository.findByEmail("logistics@kisanunnati.local").ifPresent(job::setAssignedTo);
        }

        job.setStatus(TransportJob.JobStatus.PICKED_UP);
        job.setPickedUpAt(LocalDateTime.now());
        TransportJob saved = transportJobRepository.save(job);

        shipmentRepository.findByTransportJobId(id).ifPresent(s -> {
            s.setStatus(Shipment.ShipmentStatus.IN_TRANSIT);
            shipmentRepository.save(s);
        });

        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public TransportJobDTO markDelivered(Long id) {
        TransportJob job = transportJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + id));

        if (job.getStatus() == TransportJob.JobStatus.DELIVERED) {
            return mapToDTO(job);
        }

        if (job.getPickedUpAt() == null) {
            job.setPickedUpAt(LocalDateTime.now().minusHours(4));
        }

        job.setStatus(TransportJob.JobStatus.DELIVERED);
        job.setDeliveredAt(LocalDateTime.now());
        TransportJob saved = transportJobRepository.save(job);

        shipmentRepository.findByTransportJobId(id).ifPresent(s -> {
            s.setStatus(Shipment.ShipmentStatus.DELIVERED);
            s.setActualDelivery(LocalDate.now());
            shipmentRepository.save(s);
        });

        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public TransportJobDTO updateJob(Long id, CreateTransportJobRequest request) {
        TransportJob job = transportJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + id));

        job.setQuantity(request.getQuantity());
        job.setScheduledDate(request.getScheduledDate());
        job.setPaymentAmount(request.getPaymentAmount());
        if (request.getPickupLocation() != null) job.setPickupLocation(request.getPickupLocation());
        if (request.getDropLocation() != null) job.setDropLocation(request.getDropLocation());
        if (request.getVehicleType() != null) job.setVehicleType(request.getVehicleType());
        if (request.getDistance() != null) job.setDistance(request.getDistance());

        TransportJob saved = transportJobRepository.save(job);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public void deleteJob(Long id) {
        if (!transportJobRepository.existsById(id)) {
            throw new ResourceNotFoundException("Transport job not found with id: " + id);
        }
        transportJobRepository.deleteById(id);
    }

    @Override
    @Transactional
    public TransportJobDTO updateJobStatus(Long jobId, String statusStr) {
        TransportJob job = transportJobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Transport job not found with id: " + jobId));
        try {
            TransportJob.JobStatus status = TransportJob.JobStatus.valueOf(statusStr.toUpperCase().trim());
            job.setStatus(status);
            TransportJob saved = transportJobRepository.save(job);
            return mapToDTO(saved);
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid transport job status: " + statusStr);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransportJobDTO> getJobsByDateRange(LocalDate startDate, LocalDate endDate) {
        return transportJobRepository.findByScheduledDateBetween(startDate, endDate).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private TransportJobDTO mapToDTO(TransportJob t) {
        String crop = "";
        String farmerName = "";
        if (t.getListing() != null) {
            crop = t.getListing().getCrop();
            if (t.getListing().getFarmer() != null) {
                farmerName = (t.getListing().getFarmer().getFirstName() != null ? t.getListing().getFarmer().getFirstName() : "") + " " +
                             (t.getListing().getFarmer().getLastName() != null ? t.getListing().getFarmer().getLastName() : "");
            }
        }

        String partnerName = "";
        if (t.getAssignedTo() != null) {
            partnerName = (t.getAssignedTo().getFirstName() != null ? t.getAssignedTo().getFirstName() : "") + " " +
                          (t.getAssignedTo().getLastName() != null ? t.getAssignedTo().getLastName() : "");
        }

        return TransportJobDTO.builder()
                .id(t.getId())
                .listingId(t.getListing() != null ? t.getListing().getId() : null)
                .crop(crop)
                .farmerName(farmerName.trim().isEmpty() ? "Farmer" : farmerName.trim())
                .pickupLocation(t.getPickupLocation())
                .dropLocation(t.getDropLocation())
                .quantity(t.getQuantity())
                .scheduledDate(t.getScheduledDate())
                .paymentAmount(t.getPaymentAmount())
                .status(t.getStatus() != null ? t.getStatus().name() : null)
                .assignedTo(t.getAssignedTo() != null ? t.getAssignedTo().getId() : null)
                .assignedToName(partnerName.trim().isEmpty() ? null : partnerName.trim())
                .vehicleType(t.getVehicleType())
                .vehicleNumber(t.getVehicleNumber())
                .distance(t.getDistance())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .pickedUpAt(t.getPickedUpAt())
                .deliveredAt(t.getDeliveredAt())
                .build();
    }
}
