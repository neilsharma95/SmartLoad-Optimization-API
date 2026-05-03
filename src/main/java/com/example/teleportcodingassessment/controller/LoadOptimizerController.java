package com.example.teleportcodingassessment.controller;

import com.example.teleportcodingassessment.model.OptimizationRequest;
import com.example.teleportcodingassessment.model.OptimizationResponse;
import com.example.teleportcodingassessment.service.LoadOptimizerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    private final LoadOptimizerService optimizerService;

    public LoadOptimizerController(LoadOptimizerService optimizerService) {
        this.optimizerService = optimizerService;
    }

    @PostMapping("/optimize")
    public ResponseEntity<OptimizationResponse> optimize(
            @Valid @RequestBody OptimizationRequest request) {
        OptimizationResponse response = optimizerService.optimize(request);
        return ResponseEntity.ok(response);
    }
}
