package com.victor.vehicle_telemetry.dto;

import java.time.Instant;

public record LapResponse (
        long lapNumber,
        Instant timeStart,
        int sector1Ms,
        int sector2Ms,
        int sector3Ms,
        int lapTimeMs
) {}
