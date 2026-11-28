package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.TransportJobDTO;
import com.kisanunnati.api.dto.CreateTransportJobRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for TransportJob operations.
 */
public interface TransportJobService {

    /**
     * Create a new transport job.
     */
    TransportJobDTO createJob(CreateTransportJobRequest request);

    /**
     * Get transport job by ID.
     */
    Optional<TransportJobDTO> getJobById(Long id);

    /**
     * Get all open transport jobs.
     */
    Page<TransportJobDTO> getOpenJobs(Pageable pageable);

    /**
     * Get jobs assigned to a logistics partner.
     */
    Page<TransportJobDTO> getJobsByPartner(Long partnerId, Pageable pageable);

    /**
     * Get active jobs for a partner.
     */
    Page<TransportJobDTO> getActiveJobsByPartner(Long partnerId, Pageable pageable);

    /**
     * Get jobs by status.
     */
    Page<TransportJobDTO> getJobsByStatus(String status, Pageable pageable);

    /**
     * Assign job to a partner.
     */
    TransportJobDTO assignJob(Long jobId, Long partnerId);

    /**
     * Update job status.
     */
    TransportJobDTO updateJobStatus(Long jobId, String status);

    /**
     * Mark as picked up.
     */
    TransportJobDTO markPickedUp(Long jobId);

    /**
     * Mark as delivered.
     */
    TransportJobDTO markDelivered(Long jobId);

    /**
     * Get jobs scheduled for a date range.
     */
    List<TransportJobDTO> getJobsByDateRange(LocalDate startDate, LocalDate endDate);

    /**
     * Update job.
     */
    TransportJobDTO updateJob(Long jobId, CreateTransportJobRequest request);

    /**
     * Delete job.
     */
    void deleteJob(Long jobId);
}
