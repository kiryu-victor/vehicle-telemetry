package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.dto.LapResponse;
import com.victor.vehicle_telemetry.service.LapService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class LapController {
    private final LapService ls;

    public LapController(LapService ls) {
        this.ls = ls;
    }

    @GetMapping("/api/laps")
    public Page<LapResponse> listLaps(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ls.getAllLaps(page, size);
    }


    @GetMapping("/api/laps/latest")
    public LapResponse latestLap() {
        return ls.getLatestLap();
    }


    @GetMapping("/api/laps/{lapNumber}")
    public LapResponse getLapByNumber(@PathVariable long lapNumber) {
        return ls.getLapByNumber(lapNumber);
    }
}