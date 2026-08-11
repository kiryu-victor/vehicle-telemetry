package com.victor.vehicle_telemetry.controller;

import com.victor.vehicle_telemetry.entity.LapEntity;
import com.victor.vehicle_telemetry.model.Quality;
import com.victor.vehicle_telemetry.entity.DataPointEntity;
import com.victor.vehicle_telemetry.repository.DataPointRepository;
import com.victor.vehicle_telemetry.repository.LapRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private LapRepository lapRepository;
    @Autowired private DataPointRepository dataPointRepository;

    @BeforeEach
    void setUp() {
        dataPointRepository.deleteAll();
        lapRepository.deleteAll();
    }

    // --- HELPERS ---
    private LapEntity insertLap(long lapNumber) {
        LapEntity lap = new LapEntity(lapNumber, Instant.now(), 35000, 25000, 30000, 90000);
        return lapRepository.save(lap);
    }

    private void insertDataPoint(LapEntity lap, String tagName, float value) {
        dataPointRepository.save(new DataPointEntity(
                tagName, value, Quality.GOOD, Instant.now(), lap));
    }

    // --- LAP ENDPOINTS ---
    @Test
    void getLaps_emptyDatabase_returnsEmptyPage() throws Exception {
        mockMvc.perform(get("/api/laps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void getLaps_withData_returnsLaps() throws Exception {
        insertLap(1);
        insertLap(2);

        mockMvc.perform(get("/api/laps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    void getLapByNumber_exists_returns200() throws Exception {
        insertLap(3);

        mockMvc.perform(get("/api/laps/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lapNumber").value(3))
                .andExpect(jsonPath("$.lapTimeMs").value(90000));
    }

    @Test
    void getLapByNumber_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/laps/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getLatestLap_withData_returnsHighestLapNumber() throws Exception {
        insertLap(1);
        insertLap(5);
        insertLap(3);

        mockMvc.perform(get("/api/laps/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lapNumber").value(5));
    }

    @Test
    void getLatestLap_emptyDatabase_returns404() throws Exception {
        mockMvc.perform(get("/api/laps/latest"))
                .andExpect(status().isNotFound());
    }

    // --- DATA ENDPOINTS ---
    @Test
    void getData_byLap_returnsCorrectPoints() throws Exception {
        LapEntity lap = insertLap(1);
        insertDataPoint(lap, "engine_rpm", 7500f);
        insertDataPoint(lap, "engine_rpm", 8000f);

        mockMvc.perform(get("/api/data")
                        .param("tag", "engine_rpm")
                        .param("lap", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    void getData_noLapOrTimeRange_returns400() throws Exception {
        mockMvc.perform(get("/api/data")
                        .param("tag", "engine_rpm"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getData_lapNotFound_returns404() throws Exception {
        mockMvc.perform(get("/api/data")
                        .param("tag", "engine_rpm")
                        .param("lap", "99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getData_latestByTag_returnsLastPoint() throws Exception {
        LapEntity lap = insertLap(1);
        insertDataPoint(lap, "engine_rpm", 7000f);
        insertDataPoint(lap, "engine_rpm", 8500f);

        mockMvc.perform(get("/api/data/latest")
                        .param("tag", "engine_rpm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagName").value("engine_rpm"))
                .andExpect(jsonPath("$.value").exists());
    }

    // --- ANALYSIS ENDPOINTS ---
    @Test
    void getSectors_validLap_returnsSectorTimes() throws Exception {
        insertLap(1);

        mockMvc.perform(get("/api/analysis/sectors")
                        .param("lap", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lapNumber").value(1))
                .andExpect(jsonPath("$.sector1Ms").value(35000))
                .andExpect(jsonPath("$.lapTimeMs").value(90000))
                .andExpect(jsonPath("$.fastestSectorIndex").exists());
    }

    @Test
    void getSectors_invalidLap_returns404() throws Exception {
        mockMvc.perform(get("/api/analysis/sectors")
                        .param("lap", "99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAggregate_validTagAndLap_returnsAggregates() throws Exception {
        LapEntity lap = insertLap(1);
        insertDataPoint(lap, "engine_rpm", 6000f);
        insertDataPoint(lap, "engine_rpm", 8000f);
        insertDataPoint(lap, "engine_rpm", 7000f);

        mockMvc.perform(get("/api/analysis/aggregate")
                        .param("tag", "engine_rpm")
                        .param("lap", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagName").value("engine_rpm"))
                .andExpect(jsonPath("$.avg").exists())
                .andExpect(jsonPath("$.min").exists())
                .andExpect(jsonPath("$.max").exists())
                .andExpect(jsonPath("$.count").value(3));
    }

    @Test
    void getAggregate_emptyTag_returns400() throws Exception {
        insertLap(1);

        mockMvc.perform(get("/api/analysis/aggregate")
                        .param("tag", "")
                        .param("lap", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTyreWindow_validLap_returnsPercentage() throws Exception {
        LapEntity lap = insertLap(1);
        // 3 points in window (70-100°C), 1 outside
        insertDataPoint(lap, "tyre_temp_fl", 75f);
        insertDataPoint(lap, "tyre_temp_fl", 85f);
        insertDataPoint(lap, "tyre_temp_fl", 95f);
        insertDataPoint(lap, "tyre_temp_fl", 115f);  // outside window

        mockMvc.perform(get("/api/analysis/tyre-window")
                        .param("lap", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").value(4))
                .andExpect(jsonPath("$.pointsInWindow").value(3))
                .andExpect(jsonPath("$.percentageInWindow").value(75.0));
    }

    @Test
    void getTyreWindow_noData_returns404() throws Exception {
        insertLap(1);

        mockMvc.perform(get("/api/analysis/tyre-window")
                        .param("lap", "1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void contextLoads_dataControllerAvailable() throws Exception {
        mockMvc.perform(get("/api/data?tag=engine_rpm&lap=1"))
                .andExpect(result ->
                        System.out.println("Status: " + result.getResponse().getStatus()));
    }
}