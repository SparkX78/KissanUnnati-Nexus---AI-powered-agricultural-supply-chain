package com.kisanunnati.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrafficShortestPathRequest {
    private Integer source;
    private Integer destination;
    private String sourceName;
    private String destinationName;
    private Integer totalVertices;
    private List<RoadEdgeDTO> customRoads;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoadEdgeDTO {
        private int from;
        private int to;
        private int travelTimeMinutes;
    }
}
