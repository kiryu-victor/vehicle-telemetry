package com.victor.vehicle_telemetry.dto;

public record AggregateResponse(
        String tagName,
        long lapNumber,
        Double avg,
        Double min,
        Double max,
        Long count
) {}
