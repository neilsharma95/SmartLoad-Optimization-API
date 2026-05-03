package com.example.teleportcodingassessment.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record OptimizationResponse(
    String truckId,
    List<String> selectedOrderIds,
    long totalPayoutCents,
    int totalWeightLbs,
    int totalVolumeCuft,
    double utilizationWeightPercent,
    double utilizationVolumePercent
) {
    public static OptimizationResponse from(
            String truckId,
            List<String> selectedOrderIds,
            long totalPayoutCents,
            int totalWeightLbs,
            int totalVolumeCuft,
            int maxWeightLbs,
            int maxVolumeCuft) {

        double weightUtilization = BigDecimal.valueOf(totalWeightLbs)
                .divide(BigDecimal.valueOf(maxWeightLbs), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();

        double volumeUtilization = BigDecimal.valueOf(totalVolumeCuft)
                .divide(BigDecimal.valueOf(maxVolumeCuft), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();

        return new OptimizationResponse(
            truckId,
            selectedOrderIds,
            totalPayoutCents,
            totalWeightLbs,
            totalVolumeCuft,
            Math.round(weightUtilization * 100.0) / 100.0,
            Math.round(volumeUtilization * 100.0) / 100.0
        );
    }
}
