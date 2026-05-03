package com.example.teleportcodingassessment.service;

import com.example.teleportcodingassessment.model.OptimizationRequest;
import com.example.teleportcodingassessment.model.OptimizationResponse;
import com.example.teleportcodingassessment.model.Order;
import com.example.teleportcodingassessment.model.Truck;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class LoadOptimizerService {

    private final Cache<String, OptimizationResponse> cache;

    public LoadOptimizerService() {
        this.cache = Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .build();
    }

    public OptimizationResponse optimize(OptimizationRequest request) {
        // Filter compatible orders first
        List<Order> validOrders = filterCompatibleOrders(request.orders());

        // Generate cache key from FILTERED orders, not input
        // This ensures cache hits when the same compatible subset is used
        String cacheKey = generateCacheKey(request.truck(), validOrders);
        OptimizationResponse cached = cache.getIfPresent(cacheKey);
        if (cached != null) {
            return cached;
        }

        if (validOrders.isEmpty()) {
            OptimizationResponse response = OptimizationResponse.from(
                request.truck().id(),
                Collections.emptyList(),
                0L,
                0,
                0,
                request.truck().maxWeightLbs(),
                request.truck().maxVolumeCuft()
            );
            cache.put(cacheKey, response);
            return response;
        }

        OptimizationResult result = optimizeWithBitmask(validOrders, request.truck());

        OptimizationResponse response = OptimizationResponse.from(
            request.truck().id(),
            result.selectedOrderIds,
            result.totalPayout,
            result.totalWeight,
            result.totalVolume,
            request.truck().maxWeightLbs(),
            request.truck().maxVolumeCuft()
        );

        cache.put(cacheKey, response);
        return response;
    }

    private List<Order> filterCompatibleOrders(List<Order> orders) {
        if (orders.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, List<Order>> routeGroups = orders.stream()
                .filter(order -> order.pickupDate().isBefore(order.deliveryDate()) ||
                                order.pickupDate().isEqual(order.deliveryDate()))
                .collect(Collectors.groupingBy(
                    order -> order.origin() + "->" + order.destination()
                ));

        return routeGroups.values().stream()
                .max(Comparator.comparingInt(List::size))
                .orElse(Collections.emptyList());
    }

    private OptimizationResult optimizeWithBitmask(List<Order> orders, Truck truck) {
        int n = orders.size();
        long maxMask = 1L << n;

        long bestPayout = 0;
        long bestMask = 0;

        for (long mask = 1; mask < maxMask; mask++) {
            if (!isValidCombination(mask, orders, truck)) {
                continue;
            }

            long payout = calculatePayout(mask, orders);
            if (payout > bestPayout) {
                bestPayout = payout;
                bestMask = mask;
            }
        }

        return extractResult(bestMask, orders);
    }

    private boolean isValidCombination(long mask, List<Order> orders, Truck truck) {
        int totalWeight = 0;
        int totalVolume = 0;
        boolean hasHazmat = false;
        int orderCount = 0;

        for (int i = 0; i < orders.size(); i++) {
            if ((mask & (1L << i)) != 0) {
                Order order = orders.get(i);
                totalWeight += order.weightLbs();
                totalVolume += order.volumeCuft();
                orderCount++;

                if (order.isHazmat()) {
                    hasHazmat = true;
                }
            }
        }

        if (totalWeight > truck.maxWeightLbs() || totalVolume > truck.maxVolumeCuft()) {
            return false;
        }

        if (hasHazmat && orderCount > 1) {
            return false;
        }

        return true;
    }

    private long calculatePayout(long mask, List<Order> orders) {
        long total = 0;
        for (int i = 0; i < orders.size(); i++) {
            if ((mask & (1L << i)) != 0) {
                total += orders.get(i).payoutCents();
            }
        }
        return total;
    }

    private OptimizationResult extractResult(long mask, List<Order> orders) {
        List<String> selectedIds = new ArrayList<>();
        long totalPayout = 0;
        int totalWeight = 0;
        int totalVolume = 0;

        for (int i = 0; i < orders.size(); i++) {
            if ((mask & (1L << i)) != 0) {
                Order order = orders.get(i);
                selectedIds.add(order.id());
                totalPayout += order.payoutCents();
                totalWeight += order.weightLbs();
                totalVolume += order.volumeCuft();
            }
        }

        return new OptimizationResult(selectedIds, totalPayout, totalWeight, totalVolume);
    }

    /**
     * Generates cache key from truck and FILTERED orders.
     * This ensures:
     * 1. Cache hits when same compatible orders are processed
     * 2. Different input orders that result in same compatible subset share cache
     */
    private String generateCacheKey(Truck truck, List<Order> orders) {
        StringBuilder key = new StringBuilder();
        key.append(truck.id())
           .append("|")
           .append(truck.maxWeightLbs())
           .append("|")
           .append(truck.maxVolumeCuft())
           .append("|");

        // Include all order details in cache key, not just IDs
        // Sort by ID for consistent cache keys regardless of order
        orders.stream()
               .sorted(Comparator.comparing(Order::id))
               .forEach(order -> {
                   key.append(order.id()).append(":")
                      .append(order.payoutCents()).append(":")
                      .append(order.weightLbs()).append(":")
                      .append(order.volumeCuft()).append(":")
                      .append(order.origin()).append("->")
                      .append(order.destination()).append(":")
                      .append(order.pickupDate()).append(":")
                      .append(order.deliveryDate()).append(":")
                      .append(order.isHazmat()).append(";");
               });

        return key.toString();
    }

    private record OptimizationResult(
        List<String> selectedOrderIds,
        long totalPayout,
        int totalWeight,
        int totalVolume
    ) {}
}
