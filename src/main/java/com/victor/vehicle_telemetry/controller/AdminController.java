package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.service.SeedService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final SeedService ss;

    public AdminController(SeedService ss) {
        this.ss = ss;
    }

    // --- CREATE ---
    @PostMapping("/seed")
    public String seedData(
            @RequestParam(defaultValue = "1") int laps) {
        String result = ss.seedSession(laps);

        return String.format("Seeded %s points for %d laps", result, laps);
    }
}
