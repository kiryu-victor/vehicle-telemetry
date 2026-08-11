package com.victor.vehicle_telemetry.dto;

import com.victor.vehicle_telemetry.model.Quality;
import java.time.Instant;

public record DataPointResponse(
        String tagName,
        float value,
        Quality quality,
        Instant timeStamp
) {}