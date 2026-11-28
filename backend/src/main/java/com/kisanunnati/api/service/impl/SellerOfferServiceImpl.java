package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.dto.CreateSellerOfferRequest;
import com.kisanunnati.api.dto.SellerOfferDTO;
import com.kisanunnati.api.entity.ProduceListing;
import com.kisanunnati.api.entity.SellerOffer;
import com.kisanunnati.api.entity.TransportJob;
import com.kisanunnati.api.entity.User;
import com.kisanunnati.api.exception.BusinessException;
import com.kisanunnati.api.exception.ResourceNotFoundException;
import com.kisanunnati.api.exception.UnauthorizedException;
import com.kisanunnati.api.repository.ProduceListingRepository;
import com.kisanunnati.api.repository.SellerOfferRepository;
import com.kisanunnati.api.repository.TransportJobRepository;
import com.kisanunnati.api.repository.UserRepository;
import com.kisanunnati.api.service.SellerOfferService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Implementation of SellerOfferService managing buyer offers, negotiations, and inventory transitions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SellerOfferServiceImpl implements SellerOfferService {

    private final SellerOfferRepository sellerOfferRepository;
    private final ProduceListingRepository produceListingRepository;
    private final UserRepository userRepository;
    private final TransportJobRepository transportJobRepository;
    private final com.kisanunnati.api.event.PlatformEventPublisher platformEventPublisher;

    @Override
    @Transactional
    public SellerOfferDTO createOffer(Long sellerId, CreateSellerOfferRequest request) {
        log.info("Creating seller offer for listing ID: {} by buyer ID: {}", request.getListingId(), sellerId);

        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Buyer/Owner user not found with id: " + sellerId));

        ProduceListing listing = produceListingRepository.findById(request.getListingId())
                .orElseThrow(() -> new ResourceNotFoundException("Produce listing not found with id: " + request.getListingId()));

        if (listing.getStatus() == ProduceListing.ListingStatus.SOLD || listing.getStatus() == ProduceListing.ListingStatus.EXPIRED) {
            throw new BusinessException("Cannot submit offer for a listing that is " + listing.getStatus());
        }

        if (request.getQuantity().compareTo(listing.getQuantityAvailable()) > 0) {
            throw new BusinessException("Requested quantity (" + request.getQuantity() + ") exceeds available listing quantity (" + listing.getQuantityAvailable() + ")");
        }

        BigDecimal totalAmount = request.getOfferedPrice().multiply(request.getQuantity());

        SellerOffer offer = SellerOffer.builder()
                .listing(listing)
                .seller(seller)
                .quantity(request.getQuantity())
                .offeredPrice(request.getOfferedPrice())
                .totalAmount(totalAmount)
                .message(request.getMessage())
                .deliveryLocation(request.getDeliveryLocation() != null ? request.getDeliveryLocation() : seller.getLocation())
                .status(SellerOffer.OfferStatus.PENDING)
                .build();

        SellerOffer saved = sellerOfferRepository.save(offer);

        // Update listing offers count & status
        listing.setOffersCount(listing.getOffersCount() + 1);
        if (listing.getStatus() == ProduceListing.ListingStatus.AVAILABLE) {
            listing.setStatus(ProduceListing.ListingStatus.OFFER_RECEIVED);
        }
        produceListingRepository.save(listing);

        platformEventPublisher.publishEvent(com.kisanunnati.api.event.KisanPlatformEvent.builder()
                .eventType("PROCUREMENT_REQUEST_CREATED")
                .entityId(saved.getId())
                .entityType("SELLER_OFFER")
                .actorUserId(sellerId)
                .targetUserId(listing.getFarmer().getId())
                .message("Buyer " + seller.getFirstName() + " placed a procurement offer for " + saved.getQuantity() + " " + listing.getUnit() + " of " + listing.getCrop() + " at ₹" + saved.getOfferedPrice())
                .build());

        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SellerOfferDTO> getOfferById(Long id) {
        return sellerOfferRepository.findById(id).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerOfferDTO> getOffersByListing(Long listingId, Pageable pageable) {
        return sellerOfferRepository.findByListingId(listingId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerOfferDTO> getOffersBySeller(Long sellerId, Pageable pageable) {
        return sellerOfferRepository.findBySellerId(sellerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerOfferDTO> getPendingOffersBySeller(Long sellerId, Pageable pageable) {
        return sellerOfferRepository.findPendingOffersBySeller(sellerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerOfferDTO> getIncomingOffersForFarmer(Long farmerId, Pageable pageable) {
        return sellerOfferRepository.findIncomingOffersByFarmerId(farmerId, pageable).map(this::mapToDTO);
    }

    @Override
    @Transactional
    public SellerOfferDTO acceptOffer(Long id, Long farmerId) {
        SellerOffer offer = sellerOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller offer not found with id: " + id));

        ProduceListing listing = offer.getListing();

        // Ownership verification: Only the farmer who owns the listing can accept
        if (!listing.getFarmer().getId().equals(farmerId)) {
            throw new UnauthorizedException("You are not authorized to accept offers for another farmer's produce");
        }

        if (offer.getStatus() != SellerOffer.OfferStatus.PENDING) {
            throw new BusinessException("Offer is already " + offer.getStatus());
        }

        offer.setStatus(SellerOffer.OfferStatus.ACCEPTED);
        offer.setAcceptedAt(LocalDateTime.now());
        SellerOffer savedOffer = sellerOfferRepository.save(offer);

        // Atomically update listing inventory to prevent overselling
        BigDecimal remaining = listing.getQuantityAvailable().subtract(offer.getQuantity());
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Cannot accept offer: insufficient stock remaining");
        }
        listing.setQuantityAvailable(remaining);
        if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            listing.setStatus(ProduceListing.ListingStatus.SOLD);
        }
        produceListingRepository.save(listing);

        // Automatically create a transport job for this confirmed order
        BigDecimal transportFee = offer.getQuantity().multiply(BigDecimal.valueOf(150.00)); // Estimated freight
        TransportJob job = TransportJob.builder()
                .listing(listing)
                .quantity(offer.getQuantity())
                .pickupLocation(listing.getLocation())
                .dropLocation(offer.getDeliveryLocation())
                .scheduledDate(LocalDate.now().plusDays(1))
                .paymentAmount(transportFee)
                .status(TransportJob.JobStatus.OPEN)
                .vehicleType("Light Commercial Vehicle")
                .distance("180 km")
                .build();
        transportJobRepository.save(job);
        log.info("Created transport job ID: {} for accepted offer ID: {}", job.getId(), offer.getId());

        platformEventPublisher.publishEvent(com.kisanunnati.api.event.KisanPlatformEvent.builder()
                .eventType("OFFER_ACCEPTED")
                .entityId(savedOffer.getId())
                .entityType("SELLER_OFFER")
                .actorUserId(farmerId)
                .targetUserId(offer.getSeller().getId())
                .message("Farmer accepted your procurement offer for " + savedOffer.getQuantity() + " " + listing.getUnit() + " of " + listing.getCrop() + ". Logistics scheduled.")
                .build());

        return mapToDTO(savedOffer);
    }

    @Override
    @Transactional
    public SellerOfferDTO rejectOffer(Long id, Long farmerId) {
        SellerOffer offer = sellerOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller offer not found with id: " + id));

        ProduceListing listing = offer.getListing();
        if (!listing.getFarmer().getId().equals(farmerId)) {
            throw new UnauthorizedException("You are not authorized to reject offers for another farmer's produce");
        }

        if (offer.getStatus() != SellerOffer.OfferStatus.PENDING) {
            throw new BusinessException("Offer is already " + offer.getStatus());
        }

        offer.setStatus(SellerOffer.OfferStatus.REJECTED);
        offer.setRejectedAt(LocalDateTime.now());
        SellerOffer saved = sellerOfferRepository.save(offer);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public SellerOfferDTO updateOffer(Long id, Long sellerId, CreateSellerOfferRequest request) {
        SellerOffer offer = sellerOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller offer not found with id: " + id));

        if (!offer.getSeller().getId().equals(sellerId)) {
            throw new UnauthorizedException("You are not authorized to update another buyer's offer");
        }

        if (offer.getStatus() != SellerOffer.OfferStatus.PENDING) {
            throw new BusinessException("Cannot modify an offer that has been " + offer.getStatus());
        }

        offer.setQuantity(request.getQuantity());
        offer.setOfferedPrice(request.getOfferedPrice());
        offer.setTotalAmount(request.getOfferedPrice().multiply(request.getQuantity()));
        offer.setMessage(request.getMessage());
        if (request.getDeliveryLocation() != null) {
            offer.setDeliveryLocation(request.getDeliveryLocation());
        }

        SellerOffer saved = sellerOfferRepository.save(offer);
        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public void deleteOffer(Long id, Long sellerId) {
        SellerOffer offer = sellerOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller offer not found with id: " + id));

        if (!offer.getSeller().getId().equals(sellerId)) {
            throw new UnauthorizedException("You are not authorized to delete another buyer's offer");
        }

        sellerOfferRepository.delete(offer);
    }

    private SellerOfferDTO mapToDTO(SellerOffer o) {
        String farmerName = "";
        String farmerLocation = "";
        String crop = "";
        if (o.getListing() != null) {
            crop = o.getListing().getCrop();
            if (o.getListing().getFarmer() != null) {
                farmerName = (o.getListing().getFarmer().getFirstName() != null ? o.getListing().getFarmer().getFirstName() : "") + " " +
                             (o.getListing().getFarmer().getLastName() != null ? o.getListing().getFarmer().getLastName() : "");
                farmerLocation = o.getListing().getFarmer().getLocation();
            }
        }

        String sellerName = "";
        String sellerCompany = "";
        if (o.getSeller() != null) {
            sellerName = (o.getSeller().getFirstName() != null ? o.getSeller().getFirstName() : "") + " " +
                         (o.getSeller().getLastName() != null ? o.getSeller().getLastName() : "");
            sellerCompany = o.getSeller().getCompanyName();
        }

        return SellerOfferDTO.builder()
                .id(o.getId())
                .listingId(o.getListing() != null ? o.getListing().getId() : null)
                .crop(crop)
                .farmerName(farmerName.trim().isEmpty() ? "Farmer" : farmerName.trim())
                .farmerLocation(farmerLocation)
                .sellerId(o.getSeller() != null ? o.getSeller().getId() : null)
                .sellerName(sellerName.trim().isEmpty() ? "Buyer" : sellerName.trim())
                .sellerCompany(sellerCompany)
                .quantity(o.getQuantity())
                .offeredPrice(o.getOfferedPrice())
                .totalAmount(o.getTotalAmount())
                .message(o.getMessage())
                .deliveryLocation(o.getDeliveryLocation())
                .status(o.getStatus() != null ? o.getStatus().name() : null)
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .acceptedAt(o.getAcceptedAt())
                .rejectedAt(o.getRejectedAt())
                .build();
    }
}
