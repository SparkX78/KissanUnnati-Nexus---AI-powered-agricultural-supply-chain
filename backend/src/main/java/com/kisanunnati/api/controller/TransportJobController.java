package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.CreateTransportJobRequest;
import com.kisanunnati.api.dto.TransportJobDTO;
import com.kisanunnati.api.security.SecurityUtils;
import com.kisanunnati.api.service.TransportJobService;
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
 * REST Controller for transport job endpoints.
 */
@RestController
@RequestMapping("/api/v1/transport-jobs")
@Tag(name = "Transport Jobs", description = "Transport job management endpoints")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class TransportJobController {

    private final TransportJobService transportJobService;

    /**
     * Create a new transport job.
     */
    @PostMapping
    @Operation(summary = "Create a new transport job")
    public ResponseEntity<TransportJobDTO> createJob(@Valid @RequestBody CreateTransportJobRequest request) {
        TransportJobDTO job = transportJobService.createJob(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(job);
    }

    /**
     * Get transport job by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get transport job by ID")
    public ResponseEntity<TransportJobDTO> getJobById(@PathVariable Long id) {
        return transportJobService.getJobById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Get all open transport jobs.
     */
    @GetMapping({"", "/open"})
    @Operation(summary = "Get all open transport jobs")
    public ResponseEntity<Page<TransportJobDTO>> getOpenJobs(Pageable pageable) {
        Page<TransportJobDTO> jobs = transportJobService.getOpenJobs(pageable);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get jobs assigned to a logistics partner.
     */
    @GetMapping("/partner/{partnerId}")
    @Operation(summary = "Get jobs assigned to a logistics partner")
    public ResponseEntity<Page<TransportJobDTO>> getJobsByPartner(
            @PathVariable Long partnerId,
            Pageable pageable) {
        Page<TransportJobDTO> jobs = transportJobService.getJobsByPartner(partnerId, pageable);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get my active jobs (partners only).
     */
    @GetMapping("/my-jobs")
    @Operation(summary = "Get my active jobs (partners only)")
    public ResponseEntity<Page<TransportJobDTO>> getMyActiveJobs(Pageable pageable) {
        Long currentPartnerId = SecurityUtils.getCurrentUserId();
        Page<TransportJobDTO> jobs = transportJobService.getActiveJobsByPartner(currentPartnerId, pageable);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Get jobs by status.
     */
    @GetMapping("/status/{status}")
    @Operation(summary = "Get jobs by status")
    public ResponseEntity<Page<TransportJobDTO>> getJobsByStatus(
            @PathVariable String status,
            Pageable pageable) {
        Page<TransportJobDTO> jobs = transportJobService.getJobsByStatus(status, pageable);
        return ResponseEntity.ok(jobs);
    }

    /**
     * Partner claims an open transport job.
     */
    @PostMapping({"/{jobId}/claim", "/{jobId}/assign", "/{jobId}/accept"})
    @Operation(summary = "Partner claims an available transport job")
    public ResponseEntity<TransportJobDTO> claimJob(@PathVariable Long jobId) {
        Long currentPartnerId = SecurityUtils.getCurrentUserId();
        TransportJobDTO job = transportJobService.assignJob(jobId, currentPartnerId);
        return ResponseEntity.ok(job);
    }

    /**
     * Assign job to a logistics partner (admin or partner claim).
     */
    @PostMapping("/{jobId}/assign/{partnerId}")
    @Operation(summary = "Assign job to a logistics partner")
    public ResponseEntity<TransportJobDTO> assignJob(
            @PathVariable Long jobId,
            @PathVariable Long partnerId) {
        TransportJobDTO job = transportJobService.assignJob(jobId, partnerId);
        return ResponseEntity.ok(job);
    }

    /**
     * Mark job as picked up (partners only).
     */
    @PostMapping({"/{id}/picked-up", "/{id}/pickup"})
    @Operation(summary = "Mark job as picked up (partners only)")
    public ResponseEntity<TransportJobDTO> markPickedUp(@PathVariable Long id) {
        TransportJobDTO job = transportJobService.markPickedUp(id);
        return ResponseEntity.ok(job);
    }

    /**
     * Mark job as delivered (partners only).
     */
    @PostMapping({"/{id}/delivered", "/{id}/deliver"})
    @Operation(summary = "Mark job as delivered (partners only)")
    public ResponseEntity<TransportJobDTO> markDelivered(@PathVariable Long id) {
        TransportJobDTO job = transportJobService.markDelivered(id);
        return ResponseEntity.ok(job);
    }

    /**
     * Update a transport job.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update a transport job")
    public ResponseEntity<TransportJobDTO> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody CreateTransportJobRequest request) {
        TransportJobDTO job = transportJobService.updateJob(id, request);
        return ResponseEntity.ok(job);
    }

    /**
     * Delete a transport job.
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a transport job")
    public ResponseEntity<Void> deleteJob(@PathVariable Long id) {
        transportJobService.deleteJob(id);
        return ResponseEntity.ok().build();
    }
}
