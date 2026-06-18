package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.LapEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LapRepository extends JpaRepository<LapEntity, Long> {
    // QUERIES
    LapEntity findFirstByOrderByLapNumberDesc();


    // NATIVE QUERIES
    @Query(value = """
            SELECT COUNT(*)
            FROM laps
            WHERE lap_number = :lapNumber
            """, nativeQuery = true)
    List<Object[]> findByLapNumber(@Param("lapNumber") long lapNumber);
}