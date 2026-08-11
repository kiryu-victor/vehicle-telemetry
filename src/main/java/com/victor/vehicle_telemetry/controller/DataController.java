package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.dto.DataPointResponse;
import com.victor.vehicle_telemetry.service.DataService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/data")
public class DataController {
    private final DataService ds;

    public DataController(DataService ds) {
        this.ds = ds;
    }

    @GetMapping("")
    public Page<DataPointResponse> getData(
            @RequestParam String tag,
            @RequestParam(required = false) Long lap,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {

        if (lap != null) {
            return ds.getDataByTagAndLap(tag, lap, page, size);
        }
        if (start != null && end != null) {
            return ds.getDataByTagAndTimeRange(
                    tag, Instant.parse(start), Instant.parse(end), page, size);
        }
        throw new IllegalArgumentException(
                "Provide either 'lap' or both 'start' and 'end' parameters.");
    }

    @GetMapping("/latest")
    public DataPointResponse latestData(@RequestParam String tag) {
        return ds.getLatestByTag(tag);
    }
}