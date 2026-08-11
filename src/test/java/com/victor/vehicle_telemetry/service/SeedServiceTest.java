package com.victor.vehicle_telemetry.service;

import com.victor.vehicle_telemetry.repository.DataPointRepository;
import com.victor.vehicle_telemetry.repository.LapRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SeedServiceTest {
    private SeedService seedService;

    @BeforeEach
    void setUp() {
        LapRepository lapRepository = mock(LapRepository.class);
        DataPointRepository dataPointRepository = mock(DataPointRepository.class);
        seedService = new SeedService(lapRepository, dataPointRepository);
    }

    @Test
    void getZoneType_positionAtStart_returnsFirstZone() {
        // TODO
    }

    @Test
    void generateLap_lapTimeEqualsSum() {
        var lap = seedService.generateLap(1, Instant.now());
        assertEquals(
                lap.getSector1Ms() + lap.getSector2Ms() + lap.getSector3Ms(),
                lap.getLapTimeMs(),
                "Lap time should be equal to the sum of every sector time"
        );
    }

    @Test
    void generateLap_lapNumberCorrect() {
        var lap = seedService.generateLap(5, Instant.now());
        assertEquals(5, lap.getLapNumber());
    }

    @Test
    void generateLap_sector1WithinExpectedRange() {
        var lap = seedService.generateLap(1, Instant.now());
        assertTrue(lap.getSector1Ms() >= 35000 && lap.getSector1Ms() <= 35499,
                "Sector 1 has to be between 35000 and 35499 ms"
        );
    }

    @Test
    void generateLap_sector2WithinExpectedRange() {
        var lap = seedService.generateLap(1, Instant.now());
        assertTrue(lap.getSector2Ms() >= 25000 && lap.getSector2Ms() <= 25499,
                "Sector 2 has to be between 25499 and 25499 ms"
        );
    }

    @Test
    void generateLap_sector3WithinExpectedRange() {
        var lap = seedService.generateLap(1, Instant.now());
        assertTrue(lap.getSector3Ms() >= 30000 && lap.getSector3Ms() <= 30499,
                "Sector 3 has to be between 30000 and 30499 ms"
        );
    }

    @Test
    void generateLap_timeStartMatchesPreviousLapEnd() {
        var now = java.time.Instant.now();
        var lap = seedService.generateLap(1, now);
        assertEquals(now, lap.getTimeStart());
    }

    @Test
    void valueForTag_engineRpm_inValidRange() {
        // Test across several track positions
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float rpm = seedService.valueForTag("engine_rpm", position, 5);
            assertTrue(rpm >= 4000 && rpm <= 8500,
                    "RPM should be between 4000 and 8500 at position " + position + ", got: " + rpm);
        }
    }

    @Test
    void valueForTag_throttlePos_inValidRange() {
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float throttle = seedService.valueForTag("throttle_pos", position, 1);
            assertTrue(throttle >= 0 && throttle <= 100,
                    "Throttle should be between 0% and 100% at position " + position + ", got: " + throttle);
        }
    }

    @Test
    void valueForTag_fuelFlow_inValidRange() {
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float flow = seedService.valueForTag("fuel_flow", position, 1);
            assertTrue(flow >= 40 && flow <= 110,
                    "Fuel flow should be between 40 and 110 L/h at position " + position + ", got: " + flow);
        }
    }

    @Test
    void valueForTag_tyreTemp_lap1_belowOperatingWindow() {
        // Lap 1 is warming: should be below 70°C
        float temp = seedService.valueForTag("tyre_temp_fl", 0.0, 1);
        assertTrue(temp < 70,
                "Tyre temp at the start of lap 1 should be below 70°C, got: " + temp);
    }

    @Test
    void valueForTag_tyreTemp_lap10_inOperatingWindow() {
        // Lap 10 should be in operating window
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float temp = seedService.valueForTag("tyre_temp_fl", position, 10);
            assertTrue(temp >= 70 && temp <= 102,
                    "Tyre temp on lap 10 should be in operating window, got: " + temp);
        }
    }

    @Test
    void valueForTag_tyreTemp_lap17_aboveOperatingWindow() {
        // Lap 17 is cliff: should be above 100°C
        float temp = seedService.valueForTag("tyre_temp_fl", 0.5, 17);
        assertTrue(temp > 100,
                "Tyre temp on lap 17 should be above 100°C (cliff), got: " + temp);
    }

    @Test
    void valueForTag_tyrePressure_inValidRange() {
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float pressure = seedService.valueForTag("tyre_pressure_fl", position, 5);
            assertTrue(pressure >= 26 && pressure <= 38,
                    "Tyre pressure should be between 26-38 PSI, got: " + pressure);
        }
    }

    @Test
    void valueForTag_brakeTemp_inValidRange() {
        for (int i = 0; i <= 10; i++) {
            double position = i / 10.0;
            float brakeTemp = seedService.valueForTag("brake_temp_fl", position, 1);
            assertTrue(brakeTemp >= 200 && brakeTemp <= 700,
                    "Brake temp should be between 200 and 700°C, got: " + brakeTemp);
        }
    }

    @Test
    void valueForTag_unknownTag_returnsPlaceholder() {
        float result = seedService.valueForTag("unknown_tag", 0.5, 1);
        assertEquals(1000, result, 0.01f);
    }
}