package com.victor.vehicle_telemetry.dto;

public record TyreWindowResponse(
        long lapNumber,
        float optimalWindowMin,
        float optimalWindowMax,
        long totalPoints,
        long pointsInWindow,
        double percentageInWindow
) {}