package com.example.teleportcodingassessment.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record Order(
    @NotBlank(message = "Order ID is required")
    String id,

    @PositiveOrZero(message = "Payout must be non-negative")
    long payoutCents,

    @PositiveOrZero(message = "Weight must be non-negative")
    int weightLbs,

    @PositiveOrZero(message = "Volume must be non-negative")
    int volumeCuft,

    @NotBlank(message = "Origin is required")
    String origin,

    @NotBlank(message = "Destination is required")
    String destination,

    @NotNull(message = "Pickup date is required")
    LocalDate pickupDate,

    @NotNull(message = "Delivery date is required")
    LocalDate deliveryDate,

    @NotNull(message = "Hazmat flag is required")
    Boolean isHazmat
) {
    public boolean isCompatibleWith(Order other) {
        if (!this.origin.equalsIgnoreCase(other.origin) ||
            !this.destination.equalsIgnoreCase(other.destination)) {
            return false;
        }

        if (this.isHazmat && other.isHazmat) {
            return false;
        }

        return !this.pickupDate.isAfter(this.deliveryDate) &&
               !other.pickupDate.isAfter(other.deliveryDate);
    }
}
