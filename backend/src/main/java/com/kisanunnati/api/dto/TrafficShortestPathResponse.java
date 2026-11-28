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
public class TrafficShortestPathResponse {
    private boolean reachable;
    private int source;
    private int destination;
    private String sourceName;
    private String destinationName;
    private List<Integer> path;
    private List<String> hubPath;
    private int totalTravelTimeMinutes;
    private double totalTravelTimeHours;
    private String routeDescription;
    private String algorithm;
    private List<List<Double>> geometry;
}
