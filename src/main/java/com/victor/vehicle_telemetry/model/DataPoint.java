package com.victor.vehicle_telemetry.model;

import java.time.Instant;

public record DataPoint (Instant timestamp, float value, Quality quality) {
}
