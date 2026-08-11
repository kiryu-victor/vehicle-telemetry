package com.victor.vehicle_telemetry.service;

import com.victor.vehicle_telemetry.dto.AggregateResponse;
import com.victor.vehicle_telemetry.dto.SectorAnalysisResponse;
import com.victor.vehicle_telemetry.dto.TyreWindowResponse;
import com.victor.vehicle_telemetry.entity.LapEntity;
import com.victor.vehicle_telemetry.exception.ResourceNotFoundException;
import com.victor.vehicle_telemetry.repository.DataPointRepository;
import com.victor.vehicle_telemetry.repository.LapRepository;
import org.springframework.stereotype.Service;

@Service
public class AnalysisService {
    private final LapRepository lapRepository;
    private final DataPointRepository dataPointRepository;
    public AnalysisService(LapRepository lapRepository, DataPointRepository dataPointRepository) {
        this.lapRepository = lapRepository;
        this.dataPointRepository = dataPointRepository;
    }

    public SectorAnalysisResponse getSectors(long lapNumber) {
        LapEntity lap = lapRepository.findByLapNumber(lapNumber);
        if (lap == null) {
            throw new ResourceNotFoundException("Lap not found: " + lapNumber);
        }

        int fastest = lap.getSector1Ms();
        int fastestIndex = 1;
        if (lap.getSector2Ms() < fastest) {
            fastest = lap.getSector2Ms();
            fastestIndex = 2;
        }
        if (lap.getSector3Ms() < fastest) {
            fastestIndex = 3;
        }

        return new SectorAnalysisResponse(
                lap.getLapNumber(),
                lap.getSector1Ms(),
                lap.getSector2Ms(),
                lap.getSector3Ms(),
                lap.getLapTimeMs(),
                fastestIndex
        );
    }

    public AggregateResponse getAggregate(String tagName, long lapNumber) {
        if (tagName == null || tagName.isEmpty()) {
            throw new IllegalArgumentException("Tag name can't be null nor empty");
        }

        LapEntity lap = lapRepository.findByLapNumber(lapNumber);

        if (lap == null) throw new ResourceNotFoundException("Lap not found: " + lapNumber);

        Double avg = dataPointRepository.avgByTagAndLap(tagName, lapNumber);
        Double min = dataPointRepository.minByTagAndLap(tagName, lapNumber);
        Double max = dataPointRepository.maxByTagAndLap(tagName, lapNumber);
        Long count = dataPointRepository.countByTagAndLap(tagName, lapNumber);

        if (count == null || count == 0) {
            throw new ResourceNotFoundException("No data for tag: " + tagName + " on lap " + lapNumber);
        }

        return new AggregateResponse(tagName, lapNumber, avg, min, max, count);
    }

    public TyreWindowResponse getTyreWindow(long lapNumber) {
        LapEntity lap = lapRepository.findByLapNumber(lapNumber);
        if (lap == null) throw new ResourceNotFoundException("Lap not found: " + lapNumber);

        float minTemp = 70.0f;
        float maxTemp = 100.0f;

        Long totalPoints = dataPointRepository.countByTagAndLap("tyre_temp_fl", lapNumber);
        long total = (totalPoints == null) ? 0L : totalPoints;

        if (total == 0) {
            throw new ResourceNotFoundException("No tyre temperature data for lap: " + lapNumber);
        }

        Long pointsInWindow = dataPointRepository.countTyrePointsInWindow(lapNumber, minTemp, maxTemp);
        long inWindow = (pointsInWindow == null) ? 0L : pointsInWindow;

        double percentage = (double) inWindow / total * 100.0;

        return new TyreWindowResponse(
                lapNumber,
                minTemp,
                maxTemp,
                total,
                inWindow,
                Math.round(percentage * 100.0) / 100.0
        );
    }
}