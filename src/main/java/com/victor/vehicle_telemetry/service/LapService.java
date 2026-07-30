package com.victor.vehicle_telemetry.service;

import com.victor.vehicle_telemetry.dto.LapResponse;
import com.victor.vehicle_telemetry.entity.LapEntity;
import com.victor.vehicle_telemetry.exception.ResourceNotFoundException;
import com.victor.vehicle_telemetry.repository.LapRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;


@Service
public class LapService {
    private final LapRepository lapRepository;

    public LapService(LapRepository lapRepository) {
        this.lapRepository = lapRepository;
    }

    public LapResponse toResponse(LapEntity entity) {
        return new LapResponse(
                entity.getLapNumber(),
                entity.getTimeStart(),
                entity.getSector1Ms(),
                entity.getSector2Ms(),
                entity.getSector3Ms(),
                entity.getLapTimeMs()
        );
    }

    public Page<LapResponse> getAllLaps(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("lapNumber").ascending());
        Page<LapEntity> entityPage = lapRepository.findAll(pageable);

        return entityPage.map(this::toResponse);
    }

    public LapResponse getLatestLap() {
        LapEntity entity = lapRepository.findFirstByOrderByLapNumberDesc();
        if (entity == null) throw new ResourceNotFoundException("No laps found");

        return toResponse(entity);
    }

    public LapResponse getLapByNumber(long lapNumber) {
        LapEntity entity = lapRepository.findByLapNumber(lapNumber);
        if (entity == null) throw new ResourceNotFoundException("Lap not found: " + lapNumber);

        return toResponse(entity);
    }
}
