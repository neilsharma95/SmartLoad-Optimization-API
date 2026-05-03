package com.example.teleportcodingassessment.controller;

import com.example.teleportcodingassessment.model.OptimizationRequest;
import com.example.teleportcodingassessment.model.OptimizationResponse;
import com.example.teleportcodingassessment.model.Order;
import com.example.teleportcodingassessment.model.Truck;
import com.example.teleportcodingassessment.service.LoadOptimizerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoadOptimizerControllerTest {

    @Mock
    private LoadOptimizerService optimizerService;

    private LoadOptimizerController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new LoadOptimizerController(optimizerService);
    }

    @Test
    void testOptimize_ValidRequest_ReturnsOk() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order order1 = new Order(
            "ord-001", 250000L, 18000, 1200,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false
        );
        Order order2 = new Order(
            "ord-002", 180000L, 12000, 900,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(order1, order2));
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            List.of("ord-001", "ord-002"),
            430000L,
            30000,
            2100,
            68.18,
            70.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("truck-123", response.getBody().truckId());
        assertEquals(2, response.getBody().selectedOrderIds().size());
        assertEquals("ord-001", response.getBody().selectedOrderIds().get(0));
        assertEquals("ord-002", response.getBody().selectedOrderIds().get(1));
        assertEquals(430000L, response.getBody().totalPayoutCents());
        assertEquals(30000, response.getBody().totalWeightLbs());
        assertEquals(2100, response.getBody().totalVolumeCuft());
        assertEquals(68.18, response.getBody().utilizationWeightPercent());
        assertEquals(70.0, response.getBody().utilizationVolumePercent());

        verify(optimizerService, times(1)).optimize(any(OptimizationRequest.class));
    }

    @Test
    void testOptimize_EmptyOrders_ReturnsEmptySelection() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        OptimizationRequest request = new OptimizationRequest(truck, Collections.emptyList());
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            Collections.emptyList(),
            0L,
            0,
            0,
            0.0,
            0.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("truck-123", response.getBody().truckId());
        assertTrue(response.getBody().selectedOrderIds().isEmpty());
        assertEquals(0L, response.getBody().totalPayoutCents());
        assertEquals(0, response.getBody().totalWeightLbs());
        assertEquals(0, response.getBody().totalVolumeCuft());

        verify(optimizerService, times(1)).optimize(any(OptimizationRequest.class));
    }

    @Test
    void testOptimize_SingleOrder_ReturnsSelection() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order order = new Order(
            "ord-001", 250000L, 18000, 1200,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(order));
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            List.of("ord-001"),
            250000L,
            18000,
            1200,
            40.91,
            40.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("truck-123", response.getBody().truckId());
        assertEquals(1, response.getBody().selectedOrderIds().size());
        assertEquals("ord-001", response.getBody().selectedOrderIds().get(0));
        assertEquals(250000L, response.getBody().totalPayoutCents());

        verify(optimizerService, times(1)).optimize(any(OptimizationRequest.class));
    }

    @Test
    void testOptimize_HazmatOrder_ReturnsSelection() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order hazmatOrder = new Order(
            "ord-hazmat", 300000L, 20000, 1500,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), true
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(hazmatOrder));
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            List.of("ord-hazmat"),
            300000L,
            20000,
            1500,
            45.45,
            50.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("truck-123", response.getBody().truckId());
        assertEquals(1, response.getBody().selectedOrderIds().size());
        assertEquals("ord-hazmat", response.getBody().selectedOrderIds().get(0));
        assertEquals(300000L, response.getBody().totalPayoutCents());

        verify(optimizerService, times(1)).optimize(any(OptimizationRequest.class));
    }

    @Test
    void testOptimize_MultipleOrders_ServiceCalledOnce() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order order1 = new Order(
            "ord-001", 250000L, 18000, 1200,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false
        );
        Order order2 = new Order(
            "ord-002", 180000L, 12000, 900,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false
        );
        Order order3 = new Order(
            "ord-003", 320000L, 30000, 1800,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 6), LocalDate.of(2025, 12, 8), true
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(order1, order2, order3));
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            List.of("ord-001", "ord-002"),
            430000L,
            30000,
            2100,
            68.18,
            70.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        verify(optimizerService, times(1)).optimize(any(OptimizationRequest.class));
    }

    @Test
    void testOptimize_ResponseContainsAllRequiredFields() {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order order = new Order(
            "ord-001", 250000L, 18000, 1200,
            "Los Angeles, CA", "Dallas, TX",
            LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(order));
        OptimizationResponse expectedResponse = new OptimizationResponse(
            "truck-123",
            List.of("ord-001"),
            250000L,
            18000,
            1200,
            40.91,
            40.0
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(expectedResponse);

        ResponseEntity<OptimizationResponse> response = controller.optimize(request);

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().truckId());
        assertNotNull(response.getBody().selectedOrderIds());
        assertNotNull(response.getBody().totalPayoutCents());
        assertNotNull(response.getBody().totalWeightLbs());
        assertNotNull(response.getBody().totalVolumeCuft());
        assertNotNull(response.getBody().utilizationWeightPercent());
        assertNotNull(response.getBody().utilizationVolumePercent());
    }

    @Test
    void testOptimize_ControllerPassesRequestToService() {
        Truck truck = new Truck("truck-999", 50000, 4000);
        Order order = new Order(
            "ord-999", 100000L, 5000, 500,
            "New York, NY", "Boston, MA",
            LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 5), false
        );

        OptimizationRequest request = new OptimizationRequest(truck, List.of(order));
        OptimizationResponse mockResponse = new OptimizationResponse(
            "truck-999", List.of("ord-999"), 100000L, 5000, 500, 10.0, 12.5
        );

        when(optimizerService.optimize(any(OptimizationRequest.class)))
            .thenReturn(mockResponse);

        controller.optimize(request);

        verify(optimizerService).optimize(request);
    }
}
