package com.kisanunnati.api.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStatsDTO {
    private long totalUsers;
    private long totalFarmers;
    private long totalBuyers;
    private long totalLogisticsPartners;
    private long totalListings;
    private long totalOffers;
    private long totalShipments;
    private long activeShipments;
    private long deliveredShipments;
    private BigDecimal totalGrossMerchandiseValue;
    private Map<String, Long> usersByState;
    private List<UserDTO> recentUsers;
}
