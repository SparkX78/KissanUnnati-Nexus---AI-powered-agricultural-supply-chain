package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.ProcurementMatchRequest;
import com.kisanunnati.api.dto.SupplierMatchResult;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.service.SupplierMatchingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of two-stage intelligent supplier procurement matching with interpretable explanations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierMatchingServiceImpl implements SupplierMatchingService {

    private final ProduceListingRepository produceListingRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierMatchResult> matchSuppliers(ProcurementMatchRequest request) {
        log.info("Matching suppliers for commodity: {}, qty: {}", request.getCommodity(), request.getRequiredQuantity());

        // Stage 1: Retrieve available listings matching crop commodity name
        List<ProduceListing> candidates = produceListingRepository.searchByCrop(
                request.getCommodity().trim(), PageRequest.of(0, 100)).getContent();

        // If direct search yielded nothing, fall back to all available listings
        if (candidates.isEmpty()) {
            candidates = produceListingRepository.findAllAvailable(PageRequest.of(0, 100)).getContent();
        }

        List<SupplierMatchResult> scoredResults = new ArrayList<>();

        for (ProduceListing listing : candidates) {
            // Stage 1 filter: hard status constraint
            if (listing.getStatus() != ProduceListing.ListingStatus.AVAILABLE &&
                listing.getStatus() != ProduceListing.ListingStatus.OFFER_RECEIVED) {
                continue;
            }

            // Hard constraint: minimum quantity check (listing must offer at least 10% of order or positive)
            if (listing.getQuantityAvailable().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            // Stage 2: Multi-criteria Scoring
            double score = 0.0;
            List<String> reasons = new ArrayList<>();
            Map<String, Boolean> constraints = new LinkedHashMap<>();

            // 1. Commodity Relevance (Base 25 pts)
            boolean cropMatches = listing.getCrop().toLowerCase().contains(request.getCommodity().toLowerCase().trim());
            constraints.put("commodityMatch", cropMatches);
            if (cropMatches) {
                score += 25.0;
                reasons.add("Verified matching commodity: " + listing.getCrop() + " (" + (listing.getVariety() != null ? listing.getVariety() : "Standard") + ")");
            } else {
                score += 5.0; // Partial category overlap
            }

            // 2. Quantity Fulfillment (Up to 25 pts)
            boolean fullQuantityAvailable = listing.getQuantityAvailable().compareTo(request.getRequiredQuantity()) >= 0;
            constraints.put("quantitySatisfied", fullQuantityAvailable);
            if (fullQuantityAvailable) {
                score += 25.0;
                reasons.add("Meets required quantity: " + listing.getQuantityAvailable() + " " + listing.getUnit() + " available");
            } else {
                double fulfillmentRatio = listing.getQuantityAvailable().divide(request.getRequiredQuantity(), 2, RoundingMode.HALF_UP).doubleValue();
                score += Math.max(5.0, fulfillmentRatio * 25.0);
                reasons.add("Offers partial supply of " + listing.getQuantityAvailable() + " " + listing.getUnit());
            }

            // 3. Price Competitiveness (Up to 25 pts)
            if (request.getMaxBudgetPrice() != null && request.getMaxBudgetPrice().compareTo(BigDecimal.ZERO) > 0) {
                boolean withinBudget = listing.getAskingPrice().compareTo(request.getMaxBudgetPrice()) <= 0;
                constraints.put("withinBudget", withinBudget);
                if (withinBudget) {
                    score += 25.0;
                    BigDecimal savings = request.getMaxBudgetPrice().subtract(listing.getAskingPrice());
                    if (savings.compareTo(BigDecimal.ZERO) > 0) {
                        reasons.add("Within budget: ₹" + listing.getAskingPrice() + "/" + listing.getUnit() + " (saves ₹" + savings + " vs max target)");
                    } else {
                        reasons.add("Asking price matches target budget: ₹" + listing.getAskingPrice());
                    }
                } else {
                    double budgetRatio = request.getMaxBudgetPrice().divide(listing.getAskingPrice(), 2, RoundingMode.HALF_UP).doubleValue();
                    score += Math.max(0.0, budgetRatio * 15.0);
                    reasons.add("Asking price ₹" + listing.getAskingPrice() + " is above preferred target ₹" + request.getMaxBudgetPrice());
                }
            } else {
                // If no budget specified, award neutral 20 points
                score += 20.0;
                constraints.put("withinBudget", true);
                reasons.add("Competitive market rate: ₹" + listing.getAskingPrice() + "/" + listing.getUnit());
            }

            // 4. Quality Grade Matching (Up to 15 pts)
            if (request.getQualityGrade() != null && !request.getQualityGrade().isBlank()) {
                boolean qualityMatch = listing.getQuality() != null &&
                        listing.getQuality().name().equalsIgnoreCase(request.getQualityGrade().trim().replace(" ", "_"));
                constraints.put("qualityMatch", qualityMatch);
                if (qualityMatch) {
                    score += 15.0;
                    reasons.add("Matches specified quality grade: " + listing.getQuality().name());
                } else {
                    score += 8.0;
                }
            } else {
                score += (listing.getQuality() == ProduceListing.QualityGrade.GRADE_A ? 15.0 : 10.0);
                constraints.put("qualityMatch", true);
                if (listing.getQuality() != null) {
                    reasons.add("Certified quality: " + listing.getQuality().name());
                }
            }

            // 5. Location / Logistics Proximity (Up to 10 pts)
            if (request.getPreferredLocation() != null && !request.getPreferredLocation().isBlank()) {
                boolean locationMatch = listing.getLocation() != null &&
                        listing.getLocation().toLowerCase().contains(request.getPreferredLocation().toLowerCase().trim());
                constraints.put("locationMatch", locationMatch);
                if (locationMatch) {
                    score += 10.0;
                    reasons.add("Origin matches delivery destination: " + listing.getLocation());
                } else {
                    score += 4.0;
                }
            } else {
                score += 10.0;
                constraints.put("locationMatch", true);
            }

            // Normalize score between 0 and 100
            double finalScore = Math.min(100.0, Math.max(10.0, Math.round(score * 10.0) / 10.0));

            String farmerName = "";
            if (listing.getFarmer() != null) {
                farmerName = (listing.getFarmer().getFirstName() != null ? listing.getFarmer().getFirstName() : "") + " " +
                             (listing.getFarmer().getLastName() != null ? listing.getFarmer().getLastName() : "");
            }

            scoredResults.add(SupplierMatchResult.builder()
                    .listingId(listing.getId())
                    .farmerId(listing.getFarmer() != null ? listing.getFarmer().getId() : null)
                    .farmerName(farmerName.trim().isEmpty() ? "Verified Farmer" : farmerName.trim())
                    .crop(listing.getCrop())
                    .variety(listing.getVariety())
                    .quality(listing.getQuality() != null ? listing.getQuality().name() : null)
                    .askingPrice(listing.getAskingPrice())
                    .quantityAvailable(listing.getQuantityAvailable())
                    .unit(listing.getUnit())
                    .location(listing.getLocation())
                    .matchScore(finalScore)
                    .rankMethod("HYBRID_MULTI_CRITERIA_CONSTRAINT_SCORING")
                    .reasons(reasons)
                    .constraintsSatisfied(constraints)
                    .build());
        }

        // Sort descending by score
        scoredResults.sort(Comparator.comparingDouble(SupplierMatchResult::getMatchScore).reversed());
        return scoredResults;
    }
}
