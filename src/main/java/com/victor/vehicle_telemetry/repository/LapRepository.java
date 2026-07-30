package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.LapEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LapRepository extends JpaRepository<LapEntity, Long> {
    // JPA QUERIES
    LapEntity findByLapNumber(long lapNumber);
    LapEntity findFirstByOrderByLapNumberDesc();
}