package com.kisanunnati.api.repository;

import com.kisanunnati.api.entity.TransportJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository for TransportJob entity operations.
 */
@Repository
public interface TransportJobRepository extends JpaRepository<TransportJob, Long> {

    List<TransportJob> findByListingId(Long listingId);

    List<TransportJob> findByAssignedToId(Long partnerId);

    Page<TransportJob> findByAssignedToId(Long partnerId, Pageable pageable);

    List<TransportJob> findByStatus(TransportJob.JobStatus status);

    Page<TransportJob> findByStatus(TransportJob.JobStatus status, Pageable pageable);

    @Query("SELECT t FROM TransportJob t WHERE t.status = 'OPEN'")
    Page<TransportJob> findAllOpenJobs(Pageable pageable);

    @Query("SELECT t FROM TransportJob t WHERE t.assignedTo.id = :partnerId AND t.status IN ('ASSIGNED', 'PICKED_UP')")
    Page<TransportJob> findActiveJobsByPartner(@Param("partnerId") Long partnerId, Pageable pageable);

    @Query("SELECT t FROM TransportJob t WHERE t.scheduledDate BETWEEN :startDate AND :endDate")
    List<TransportJob> findByScheduledDateBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
