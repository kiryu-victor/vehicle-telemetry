package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.LapEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LapRepository extends JpaRepository<LapEntity, Long> {
    // JPA QUERIES
    LapEntity findByLapNumber(int lapNumber);

    LapEntity findFirstByOrderByLapNumberDesc();
}