package com.kisanunnati.api.service.traffic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/*
KISANUNNATI NEXUS — TRAFFIC-AWARE LOGISTICS ROUTE OPTIMISATION

A logistics network connects multiple collection centres, markets and
warehouses through roads with different estimated travel times. Given a
starting location and a destination, determine the route that minimises
the total estimated journey time.

The road network is modelled as a weighted, undirected graph. The weight
of each road represents its estimated travel time, including any traffic
delay already reflected in the supplied data.

The program calculates the best route using Dijkstra's shortest-path
algorithm and prints both the route and its total estimated travel time.
*/
public class TrafficShortestPath {
    private final int vertices;
    private final ArrayList<ArrayList<int[]>> graph;

    public TrafficShortestPath(int vertices) {
        this.vertices = vertices;
        graph = new ArrayList<>();
        for (int i = 0; i <= vertices; i++) {
            graph.add(new ArrayList<>());
        }
    }

    // Each road is stored as {neighbour, estimated travel time in minutes}.
    public void addRoad(int from, int to, int travelTime) {
        if (from < 1 || from > vertices || to < 1 || to > vertices) {
            throw new IllegalArgumentException("Invalid location number: " + from + " or " + to + " (vertices: " + vertices + ")");
        }
        if (travelTime < 0) {
            throw new IllegalArgumentException(
                "Dijkstra requires non-negative edge weights."
            );
        }

        graph.get(from).add(new int[]{to, travelTime});
        graph.get(to).add(new int[]{from, travelTime});
    }

    public void findShortestRoute(int source, int destination) {
        ShortestRouteResult result = calculateShortestRoute(source, destination);
        if (!result.isReachable()) {
            System.out.println("No route is available.");
            return;
        }

        System.out.print("Fastest route: ");
        for (int i = 0; i < result.getPath().size(); i++) {
            System.out.print(result.getPath().get(i));
            if (i < result.getPath().size() - 1) {
                System.out.print(" -> ");
            }
        }
        System.out.println();
        System.out.println("Estimated travel time: " + result.getTotalTimeMinutes() + " minutes");
    }

    public static class ShortestRouteResult {
        private final boolean reachable;
        private final List<Integer> path;
        private final int totalTimeMinutes;
        private final String routeFormatted;

        public ShortestRouteResult(boolean reachable, List<Integer> path, int totalTimeMinutes, String routeFormatted) {
            this.reachable = reachable;
            this.path = path;
            this.totalTimeMinutes = totalTimeMinutes;
            this.routeFormatted = routeFormatted;
        }

        public boolean isReachable() { return reachable; }
        public List<Integer> getPath() { return path; }
        public int getTotalTimeMinutes() { return totalTimeMinutes; }
        public String getRouteFormatted() { return routeFormatted; }
    }

    public ShortestRouteResult calculateShortestRoute(int source, int destination) {
        if (source < 1 || source > vertices || destination < 1 || destination > vertices) {
            return new ShortestRouteResult(false, List.of(), 0, "Invalid source or destination index");
        }

        int[] distance = new int[vertices + 1];
        int[] parent = new int[vertices + 1];
        Arrays.fill(distance, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);

        // Queue entry: {location, total travel time from source}.
        PriorityQueue<int[]> pq = new PriorityQueue<>(
            (a, b) -> Integer.compare(a[1], b[1])
        );

        distance[source] = 0;
        pq.offer(new int[]{source, 0});

        while (!pq.isEmpty()) {
            int[] current = pq.poll();
            int location = current[0];
            int currentTime = current[1];

            // Ignore stale entries when a better distance was found later.
            if (currentTime != distance[location]) {
                continue;
            }

            if (location == destination) {
                break;
            }

            for (int[] road : graph.get(location)) {
                int neighbour = road[0];
                int roadTime = road[1];

                // Guard against integer overflow before adding travel times.
                if (currentTime > Integer.MAX_VALUE - roadTime) {
                    continue;
                }

                int newTime = currentTime + roadTime;

                // Relaxation: keep the route only if its total time is lower.
                if (newTime < distance[neighbour]) {
                    distance[neighbour] = newTime;
                    parent[neighbour] = location;
                    pq.offer(new int[]{neighbour, newTime});
                }
            }
        }

        if (distance[destination] == Integer.MAX_VALUE) {
            return new ShortestRouteResult(false, List.of(), 0, "No route available");
        }

        // Reconstruct path
        ArrayList<Integer> reversedPath = new ArrayList<>();
        int current = destination;
        while (current != -1) {
            reversedPath.add(current);
            if (current == source) {
                break;
            }
            current = parent[current];
        }

        if (reversedPath.isEmpty() || reversedPath.get(reversedPath.size() - 1) != source) {
            return new ShortestRouteResult(false, List.of(), 0, "No route available");
        }

        List<Integer> forwardPath = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = reversedPath.size() - 1; i >= 0; i--) {
            int loc = reversedPath.get(i);
            forwardPath.add(loc);
            sb.append(loc);
            if (i > 0) {
                sb.append(" -> ");
            }
        }

        return new ShortestRouteResult(true, forwardPath, distance[destination], sb.toString());
    }

    public static TrafficShortestPath createDefaultAgriNetwork() {
        TrafficShortestPath routes = new TrafficShortestPath(6);
        // Sample travel-time weights (minutes), including assumed traffic delay.
        routes.addRoad(1, 2, 8);
        routes.addRoad(1, 3, 3);
        routes.addRoad(2, 3, 2);
        routes.addRoad(2, 4, 5);
        routes.addRoad(3, 4, 7);
        routes.addRoad(3, 5, 6);
        routes.addRoad(4, 5, 2);
        routes.addRoad(4, 6, 4);
        routes.addRoad(5, 6, 3);
        return routes;
    }

    public static void main(String[] args) {
        TrafficShortestPath routes = createDefaultAgriNetwork();
        routes.findShortestRoute(1, 6);
    }
}
