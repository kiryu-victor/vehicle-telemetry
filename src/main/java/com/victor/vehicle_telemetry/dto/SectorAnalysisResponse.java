package com.victor.vehicle_telemetry.dto;

public record SectorAnalysisResponse (
        long lapNumber,
        int sector1Ms,
        int sector2Ms,
        int sector3Ms,
        int lapTimeMs,
        int fastestSectorIndex
) {}