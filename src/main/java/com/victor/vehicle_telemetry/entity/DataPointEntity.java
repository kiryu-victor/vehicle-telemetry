package com.victor.vehicle_telemetry.entity;

import com.victor.vehicle_telemetry.model.Quality;
import jakarta.persistence.*;

import java.time.Instant;


@Entity
@Table(
        name = "data_points",
        indexes = {
                @Index(name = "idx_datapoint_lap", columnList = "lap_id"),
                @Index(name = "idx_datapoint_time", columnList = "time_stamp")
        }
)
public class DataPointEntity {
    // --- TABLE STRUCTURE ---
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String tagName;

    // NOTE: named "value" because value is a reserved word.
    @Column(name = "\"value\"", nullable = false)
    private float value;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Quality quality;

    @Column(nullable = false)
    private Instant timeStamp;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "lap_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_datapoint_lap"))
    private LapEntity lap;


    // --- CONSTRUCTOR ---
    public DataPointEntity() {}

    public DataPointEntity(String tagName, float value, Quality quality, Instant timeStamp, LapEntity lap) {
        this.tagName = tagName;
        this.value = value;
        this.quality = quality;
        this.timeStamp = timeStamp;
        this.lap = lap;
    }


    // --- GETTERS & SETTERS ---
    public long getId() {
        return id;
    }
    public void setId(long id) {
        this.id = id;
    }

    public String getTagName() {
        return tagName;
    }
    public void setTagName(String tagName) {
        this.tagName = tagName;
    }

    public float getValue() {
        return value;
    }
    public void setValue(float value) {
        this.value = value;
    }

    public Quality getQuality() {
        return quality;
    }
    public void setQuality(Quality quality) {
        this.quality = quality;
    }

    public Instant getTimeStamp() {
        return timeStamp;
    }
    public void setTimeStamp(Instant timeStamp) {
        this.timeStamp = timeStamp;
    }

    public LapEntity getLap() {
        return lap;
    }
    public void setLap(LapEntity lap) {
        this.lap = lap;
    }
}
