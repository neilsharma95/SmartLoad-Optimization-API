package com.example.teleportcodingassessment.service;

import com.example.teleportcodingassessment.model.OptimizationRequest;
import com.example.teleportcodingassessment.model.OptimizationResponse;
import com.example.teleportcodingassessment.model.Order;
import com.example.teleportcodingassessment.model.Truck;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoadOptimizerServiceTest {

    private LoadOptimizerService service;

    @BeforeEach
    void setUp() {
        service = new LoadOptimizerService();
    }

    @Test
    void testOptimize_BasicScenario() {
        Truck truck = new Truck("truck-123", 44000, 3000);

        List<Order> orders = Arrays.asList(
            new Order("ord-001", 250000L, 18000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false),
            new Order("ord-002", 180000L, 12000, 900,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false),
            new Order("ord-003", 320000L, 30000, 1800,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 6), LocalDate.of(2025, 12, 8), true)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals("truck-123", response.truckId());
        assertEquals(2, response.selectedOrderIds().size());
        assertTrue(response.selectedOrderIds().contains("ord-001"));
        assertTrue(response.selectedOrderIds().contains("ord-002"));
        assertEquals(430000L, response.totalPayoutCents());
        assertEquals(30000, response.totalWeightLbs());
        assertEquals(2100, response.totalVolumeCuft());
    }

    @Test
    void testOptimize_EmptyOrders() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        OptimizationRequest request = new OptimizationRequest(truck, Collections.emptyList());

        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals("truck-123", response.truckId());
        assertTrue(response.selectedOrderIds().isEmpty());
        assertEquals(0L, response.totalPayoutCents());
        assertEquals(0, response.totalWeightLbs());
        assertEquals(0, response.totalVolumeCuft());
    }

    @Test
    void testOptimize_SingleOrder() {
        Truck truck = new Truck("truck-123", 44000, 3000);

        List<Order> orders = List.of(
            new Order("ord-001", 250000L, 18000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(1, response.selectedOrderIds().size());
        assertEquals("ord-001", response.selectedOrderIds().get(0));
        assertEquals(250000L, response.totalPayoutCents());
    }

    @Test
    void testOptimize_WeightConstraint() {
        Truck truck = new Truck("truck-123", 30000, 5000);

        List<Order> orders = Arrays.asList(
            new Order("ord-001", 250000L, 18000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false),
            new Order("ord-002", 180000L, 15000, 900,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(1, response.selectedOrderIds().size());
        assertEquals("ord-001", response.selectedOrderIds().get(0));
        assertTrue(response.totalWeightLbs() <= 30000);
    }

    @Test
    void testOptimize_VolumeConstraint() {
        Truck truck = new Truck("truck-123", 50000, 2000);

        List<Order> orders = Arrays.asList(
            new Order("ord-001", 250000L, 10000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false),
            new Order("ord-002", 180000L, 8000, 1100,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(1, response.selectedOrderIds().size());
        assertTrue(response.totalVolumeCuft() <= 2000);
    }

    @Test
    void testOptimize_HazmatIsolation() {
        Truck truck = new Truck("truck-123", 50000, 5000);

        List<Order> orders = Arrays.asList(
            new Order("ord-001", 250000L, 10000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), true),
            new Order("ord-002", 180000L, 8000, 900,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), true)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(1, response.selectedOrderIds().size());
    }

    @Test
    void testOptimize_MaximizesRevenue() {
        Truck truck = new Truck("truck-123", 50000, 5000);

        List<Order> orders = Arrays.asList(
            new Order("ord-001", 100000L, 10000, 1000,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false),
            new Order("ord-002", 150000L, 12000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false),
            new Order("ord-003", 200000L, 15000, 1500,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 6), LocalDate.of(2025, 12, 8), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(3, response.selectedOrderIds().size());
        assertEquals(450000L, response.totalPayoutCents());
    }

    @Test
    void testOptimize_UtilizationCalculation() {
        Truck truck = new Truck("truck-123", 40000, 2000);

        List<Order> orders = List.of(
            new Order("ord-001", 250000L, 20000, 1000,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);
        OptimizationResponse response = service.optimize(request);

        assertNotNull(response);
        assertEquals(50.0, response.utilizationWeightPercent());
        assertEquals(50.0, response.utilizationVolumePercent());
    }

    @Test
    void testOptimize_CachingWorks() {
        Truck truck = new Truck("truck-123", 44000, 3000);

        List<Order> orders = List.of(
            new Order("ord-001", 250000L, 18000, 1200,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false),
            new Order("ord-002", 180000L, 12000, 900,
                "Los Angeles, CA", "Dallas, TX",
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false)
        );

        OptimizationRequest request = new OptimizationRequest(truck, orders);

        OptimizationResponse response1 = service.optimize(request);
        OptimizationResponse response2 = service.optimize(request);

        // Verify responses are identical (indicating cache hit)
        assertEquals(response1, response2);
        assertNotNull(response1);
        assertEquals(2, response1.selectedOrderIds().size());
    }
}
