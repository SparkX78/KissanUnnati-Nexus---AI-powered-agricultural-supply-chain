package com.kisanunnati.api.service;

import com.kisanunnati.api.dto.ProcurementMatchRequest;
import com.kisanunnati.api.dto.SupplierMatchResult;

import java.util.List;

/**
 * Service for intelligent supplier matching and procurement recommendation ranking.
 */
public interface SupplierMatchingService {

    /**
     * Finds and ranks eligible supplier listings according to procurement constraints.
     */
    List<SupplierMatchResult> matchSuppliers(ProcurementMatchRequest request);
}
