package com.example.teleportcodingassessment.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record Truck(
    @NotBlank(message = "Truck ID is required")
    String id,

    @Positive(message = "Max weight must be positive")
    int maxWeightLbs,

    @Positive(message = "Max volume must be positive")
    int maxVolumeCuft
) {}
