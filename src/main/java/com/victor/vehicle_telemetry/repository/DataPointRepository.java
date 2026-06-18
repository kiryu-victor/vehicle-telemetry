package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.DataPointEntity;


public interface DataPointRepository {
    // QUERIES
    DataPointEntity findByTagNameAndLap_LapNumber(String tagName, int lapNumber);
}
