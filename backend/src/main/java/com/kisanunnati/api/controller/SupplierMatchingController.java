package com.kisanunnati.api.controller;

import com.kisanunnati.api.dto.ProcurementMatchRequest;
import com.kisanunnati.api.dto.SupplierMatchResult;
import com.kisanunnati.api.service.AiAssistantService;
import com.kisanunnati.api.service.SupplierMatchingService;
import com.kisanunnati.api.semantic.SemanticProcurementService;
import com.kisanunnati.api.dto.SemanticProcurementRequest;
import com.kisanunnati.api.dto.SemanticProcurementResponse;
import com.kisanunnati.api.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for AI-powered supplier procurement matching and Agricultural AI Assistant.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "AI Supplier Matching & Assistant", description = "Intelligent procurement matching, Sentence-Transformers discovery, and Agricultural Assistant endpoints")
@RequiredArgsConstructor
public class SupplierMatchingController {

    private final SupplierMatchingService supplierMatchingService;
    private final SemanticProcurementService semanticProcurementService;
    private final AiAssistantService aiAssistantService;

    @PostMapping("/procurement/semantic-search")
    @Operation(summary = "Interpret a natural-language procurement query and retrieve ranked suppliers")
    public ResponseEntity<SemanticProcurementResponse> semanticSearch(@Valid @RequestBody SemanticProcurementRequest request) {
        return ResponseEntity.ok(semanticProcurementService.search(request));
    }

    @PostMapping("/procurement/matching")
    @Operation(summary = "Match and rank eligible produce suppliers for procurement requirements")
    public ResponseEntity<List<SupplierMatchResult>> matchSuppliers(
            @Valid @RequestBody ProcurementMatchRequest request) {
        List<SupplierMatchResult> results = supplierMatchingService.matchSuppliers(request);
        return ResponseEntity.ok(results);
    }

    @PostMapping("/ai/supplier-matching")
    @Operation(summary = "AI Supplier Matching endpoint alias")
    public ResponseEntity<List<SupplierMatchResult>> aiSupplierMatching(
            @Valid @RequestBody ProcurementMatchRequest request) {
        List<SupplierMatchResult> results = supplierMatchingService.matchSuppliers(request);
        return ResponseEntity.ok(results);
    }

    @PostMapping("/ai/assistant")
    @Operation(summary = "Agricultural AI Assistant grounded with real platform prices, orders, and logistics data")
    public ResponseEntity<Map<String, Object>> askAssistant(@RequestBody Map<String, String> body) {
        String query = body.getOrDefault("query", "");
        String email = SecurityUtils.getCurrentUserEmail();
        Map<String, Object> response = aiAssistantService.askAssistant(query, email);
        return ResponseEntity.ok(response);
    }
}
