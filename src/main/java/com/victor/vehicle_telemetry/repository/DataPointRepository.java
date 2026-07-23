package com.victor.vehicle_telemetry.repository;

import com.victor.vehicle_telemetry.entity.DataPointEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DataPointRepository extends JpaRepository<DataPointEntity, Long> {
    // QUERIES
    List<DataPointEntity> findByTagName(String tagName);
    List<DataPointEntity> findByTagNameAndLap_LapNumber(String tagName, int lapNumber);


}
