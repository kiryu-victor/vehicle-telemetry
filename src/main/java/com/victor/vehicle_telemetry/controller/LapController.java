package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.dto.LapResponse;
import com.victor.vehicle_telemetry.service.LapService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/laps")
public class LapController {
    private final LapService ls;

    public LapController(LapService ls) {
        this.ls = ls;
    }

    @GetMapping("")
    public Page<LapResponse> listLaps(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ls.getAllLaps(page, size);
    }

    @GetMapping("/latest")
    public LapResponse latestLap() {
        return ls.getLatestLap();
    }

    @GetMapping("/{lapNumber}")
    public LapResponse getLapByNumber(@PathVariable long lapNumber) {
        return ls.getLapByNumber(lapNumber);
    }
}