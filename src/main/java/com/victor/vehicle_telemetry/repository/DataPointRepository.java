package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.DataPointEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface DataPointRepository extends JpaRepository<DataPointEntity, Long> {
    // QUERIES
    List<DataPointEntity> findByTagName(String tagName);

    List<DataPointEntity> findByTagNameAndLap_LapNumber(String tagName, long lapNumber);
    Page<DataPointEntity> findByTagNameAndLap_LapNumber(String tagName, long lapNumber, Pageable pageable);
    Page<DataPointEntity> findByTagNameAndTimeStampBetween(
            String tagName, Instant start, Instant end, Pageable pageable);

    // Latest point by tag (for DataService)
    DataPointEntity findFirstByTagNameOrderByTimeStampDesc(String tagName);

    // Delete helpers (for SeedService.deleteData)
    List<DataPointEntity> findByLap_LapNumber(long lapNumber);

    // AGGREGATION QUERIES
    // NOTE: dp."value" instead of dp.value because value is a reserved word
    @Query(value = """
            SELECT AVG(dp."value")
            FROM data_points dp
            JOIN laps l ON dp.lap_id = l.id
            WHERE dp.tag_name = :tagName
            AND l.lap_number = :lapNumber
            """, nativeQuery = true)
    Double avgByTagAndLap(
            @Param("tagName") String tagName,
            @Param("lapNumber") long lapNumber
    );

    @Query(value = """
            SELECT MIN(dp."value")
            FROM data_points dp
            JOIN laps l ON dp.lap_id = l.id
            WHERE dp.tag_name = :tagName
            AND l.lap_number = :lapNumber
            """, nativeQuery = true)
    Double minByTagAndLap(
            @Param("tagName") String tagName,
            @Param("lapNumber") long lapNumber
    );

    @Query(value = """
            SELECT MAX(dp."value")
            FROM data_points dp
            JOIN laps l ON dp.lap_id = l.id
            WHERE dp.tag_name = :tagName
            AND l.lap_number = :lapNumber
            """, nativeQuery = true)
    Double maxByTagAndLap(
            @Param("tagName") String tagName,
            @Param("lapNumber") long lapNumber
    );

    @Query(value = """
            SELECT COUNT(*)
            FROM data_points dp
            JOIN laps l ON dp.lap_id = l.id
            WHERE dp.tag_name = :tagName
            AND l.lap_number = :lapNumber
            """, nativeQuery = true)
    Long countByTagAndLap(
            @Param("tagName") String tagName,
            @Param("lapNumber") long lapNumber
    );

    @Query(value = """
            SELECT COUNT(*)
            FROM data_points dp
            JOIN laps l ON dp.lap_id = l.id
            WHERE dp.tag_name = 'tyre_temp_fl'
            AND l.lap_number = :lapNumber
            AND dp."value" >= :minTemp
            AND dp."value" <= :maxTemp
            """, nativeQuery = true)
    Long countTyrePointsInWindow(
            @Param("lapNumber") long lapNumber,
            @Param("minTemp") float minTemp,
            @Param("maxTemp") float maxTemp
    );
}
