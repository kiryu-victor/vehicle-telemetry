package com.victor.vehicle_telemetry.entity;

import jakarta.persistence.*;
import java.time.Instant;


@Entity
@Table(
        name = "laps",
        indexes = {
                @Index(name = "idx_lap_number", columnList = "lap_number")
        }
)
public class LapEntity {
    // --- TABLE STRUCTURE ---
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private long lapNumber;

    @Column(nullable = false)
    private Instant timeStart;

    @Column
    private int sector1Ms;

    @Column
    private int sector2Ms;

    @Column
    private int sector3Ms;

    @Column
    private int lapTimeMs;


    // --- CONSTRUCTOR ---
    public LapEntity() {
    }

    public LapEntity(long lapNumber, Instant timeStart, int sector1Ms, int sector2Ms, int sector3Ms, int lapTimeMs) {
        this.lapNumber = lapNumber;
        this.timeStart = timeStart;
        this.sector1Ms = sector1Ms;
        this.sector2Ms = sector2Ms;
        this.sector3Ms = sector3Ms;
        this.lapTimeMs = lapTimeMs;
    }

    // --- GETTER ---
    public long getLapNumber() {
        return lapNumber;
    }
    public void setLapNumber(long lapNumber) {
        this.lapNumber = lapNumber;
    }

    public Instant getTimeStart() {
        return timeStart;
    }

    public int getSector1Ms() {
        return sector1Ms;
    }

    public int getSector2Ms() {
        return sector2Ms;
    }

    public int getSector3Ms() {
        return sector3Ms;
    }

    public int getLapTimeMs() {
        return lapTimeMs;
    }
}