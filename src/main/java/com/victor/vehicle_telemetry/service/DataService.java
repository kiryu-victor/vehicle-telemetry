package com.victor.vehicle_telemetry.service;

import com.victor.vehicle_telemetry.dto.DataPointResponse;
import com.victor.vehicle_telemetry.entity.DataPointEntity;
import com.victor.vehicle_telemetry.exception.ResourceNotFoundException;
import com.victor.vehicle_telemetry.repository.DataPointRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class DataService {
    private final DataPointRepository dpr;

    public DataService(DataPointRepository dpr) {
        this.dpr = dpr;
    }

    private DataPointResponse toResponse(DataPointEntity entity) {
        return new DataPointResponse(
                entity.getTagName(),
                entity.getValue(),
                entity.getQuality(),
                entity.getTimeStamp()
        );
    }

    public Page<DataPointResponse> getDataByTagAndLap(
            String tagName, long lapNumber, int page, int size) {
        if (tagName == null || tagName.isEmpty()) {
            throw new IllegalArgumentException("Tag name cannot be null or empty");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("timeStamp").ascending());
        Page<DataPointEntity> entityPage =
                dpr.findByTagNameAndLap_LapNumber(tagName, lapNumber, pageable);
        if (entityPage.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No data found for tag: " + tagName + " on lap " + lapNumber);
        }
        return entityPage.map(this::toResponse);
    }

    public Page<DataPointResponse> getDataByTagAndTimeRange(
            String tagName, Instant start, Instant end, int page, int size) {
        if (tagName == null || tagName.isEmpty()) {
            throw new IllegalArgumentException("Tag name cannot be null or empty");
        }
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start time cannot be after end time");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("timeStamp").ascending());
        Page<DataPointEntity> entityPage =
                dpr.findByTagNameAndTimeStampBetween(tagName, start, end, pageable);
        if (entityPage.isEmpty()) {
            throw new ResourceNotFoundException("No data found for tag: " + tagName);
        }
        return entityPage.map(this::toResponse);
    }

    public DataPointResponse getLatestByTag(String tagName) {
        DataPointEntity entity = dpr.findFirstByTagNameOrderByTimeStampDesc(tagName);
        if (entity == null) {
            throw new ResourceNotFoundException("No data found for tag: " + tagName);
        }
        return toResponse(entity);
    }
}