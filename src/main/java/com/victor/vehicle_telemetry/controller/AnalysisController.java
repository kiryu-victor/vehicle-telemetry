package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.dto.AggregateResponse;
import com.victor.vehicle_telemetry.dto.SectorAnalysisResponse;
import com.victor.vehicle_telemetry.dto.TyreWindowResponse;
import com.victor.vehicle_telemetry.service.AnalysisService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {
    private final AnalysisService as;

    public AnalysisController(AnalysisService as) {
        this.as = as;
    }

    @GetMapping("/sectors")
    public SectorAnalysisResponse sectors(@RequestParam long lap) {
        return as.getSectors(lap);
    }

    @GetMapping("/aggregate")
    public AggregateResponse aggregate(@RequestParam String tag, @RequestParam long lap) {
        return as.getAggregate(tag, lap);
    }

    @GetMapping("/tyre-window")
    public TyreWindowResponse tyreWindow(@RequestParam long lap) {
        return as.getTyreWindow(lap);
    }
}