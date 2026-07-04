package com.victor.vehicle_telemetry.service;

import com.victor.vehicle_telemetry.entity.DataPointEntity;
import com.victor.vehicle_telemetry.entity.LapEntity;
import com.victor.vehicle_telemetry.model.Quality;
import com.victor.vehicle_telemetry.repository.DataPointRepository;
import com.victor.vehicle_telemetry.repository.LapRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class SeedService {
    // --- REPOSITORIES INJECTION ---
    private final LapRepository lapRepository;
    private final DataPointRepository dataPointRepository;

    public SeedService(LapRepository lapRepository, DataPointRepository dataPointRepository) {
        this.lapRepository = lapRepository;
        this.dataPointRepository = dataPointRepository;
    }


    // --- TRACK ZONE ---
    private record TrackZone(double start, double end, String type) {}

    // Oversimplified -> Layout of the circuit divided in zones
    // Each start and end value represent a percentage of the lap (by length)
    private static final List<TrackZone> ZONES = List.of(
            new TrackZone(0.00,0.05, "straight"),
            new TrackZone(0.05,0.08, "braking"),
            new TrackZone(0.08,0.10, "corner"),
            new TrackZone(0.10,0.17, "straight"),
            new TrackZone(0.17,0.20, "braking"),
            new TrackZone(0.20,0.22, "corner"),
            new TrackZone(0.22,0.26, "straight"),
            new TrackZone(0.26,0.28, "braking"),
            new TrackZone(0.28,0.30, "corner"),
            new TrackZone(0.30,0.38, "straight"),
            new TrackZone(0.38,0.41, "braking"),
            new TrackZone(0.41,0.43, "corner"),
            new TrackZone(0.43,0.46, "straight"),
            new TrackZone(0.46,0.48, "braking"),
            new TrackZone(0.48,0.50, "corner"),
            new TrackZone(0.50,0.56, "straight"),
            new TrackZone(0.56,0.59, "braking"),
            new TrackZone(0.59,0.61, "corner"),
            new TrackZone(0.61,0.66, "straight"),
            new TrackZone(0.66,0.68, "braking"),
            new TrackZone(0.68,0.70, "corner"),
            new TrackZone(0.70,0.79, "straight"),
            new TrackZone(0.79,0.82, "braking"),
            new TrackZone(0.82,0.84, "corner"),
            new TrackZone(0.84,0.90, "straight"),
            new TrackZone(0.90,0.93, "braking"),
            new TrackZone(0.93,0.95, "corner"),
            new TrackZone(0.95,1.00, "straight")
    );


    // --- TAG DEFINITION ---
    // Associates tag name with its sample rate  (in Hz)
    private record TagDefinition(String name, int sampleRateHz) {}

    private static final List<TagDefinition> TAGS = List.of(
            new TagDefinition("engine_rpm", 100),
            new TagDefinition("throttle_pos", 100),
            new TagDefinition("fuel_flow", 50),
            new TagDefinition("tyre_pressure_fl", 20),
            new TagDefinition("tyre_temp_fl", 20),
            new TagDefinition("brake_temp_fl", 20)
    );


    // --- RPM ---
    private float getRpm(double trackPosition, long lapNumber) {
        String zoneType = getZoneType(trackPosition);
        double positionInZone = getPositionInZone(trackPosition);

        return switch (zoneType) {
            case "straight" -> linearInterpolation(6500, 8500, positionInZone);
            case "braking" -> linearInterpolation(8500, 4000, positionInZone);
            case "corner" -> linearInterpolation(4000, 6500, positionInZone);
            default -> 6000;
        };
    }

    private String getZoneType(double trackPosition) {
        // All track position are going to be greater than the start of the first zone
        // So loop start in int = 1
        for (int i = 1; i < ZONES.size(); i++) {
            if (ZONES.get(i).start > trackPosition) {
                return ZONES.get(i - 1).type;
            }
        }
        return ZONES.getLast().type;
    }

    private double getPositionInZone(double trackPosition) {
        double start = 0;
        double end = 0;

        // NOTE: Turn into a binary search in case the ZONES list is getting bigger
        // NOTE: Instead, select one method or the other depending on the size and performance
        for (int i = 1 ; i < ZONES.size(); i++) {
            if (trackPosition <= ZONES.get(i).start) {
                start = ZONES.get(i - 1).start;
                end = ZONES.get(i - 1).end;
                break;
            }
        }

        if (end == 0) {
            start = ZONES.getLast().start;
            end = ZONES.getLast().end;
        }

        double zoneLength = end - start;
        double positionInTheZone = trackPosition - start;

        return positionInTheZone / zoneLength;
    }

    private float linearInterpolation(float start, float end, double t) {
        return (float)(start + (end - start) * t);
    }


    // --- FUEL ---
    // Oversimplified -> Higher RPM = More fuel
    private float getFuelFlow(float rpm) {
        float minFlow = 40f;
        float maxFlow = 110f;
        float minRpm = 4000f;
        float maxRpm = 9000f;
        float t = (rpm - minRpm) / (maxRpm - minRpm);
        return linearInterpolation(minFlow, maxFlow, Math.clamp(t, 0, 1));
    }







    // Simulated session of lapCount amount of laps
    // Oversimplified with no errors nor traffic
    @Transactional
    public String seedSession(int lapCount) {
        // TODO: get the number of the lap after the new laps will be added
        // LAPS
        LapEntity lastLap = lapRepository.findFirstByOrderByLapNumberDesc();
        // If DB is empty, make sure that the index is 0
        long lastLapIndex = (lastLap != null) ? lastLap.getLapNumber() : 0;

        List<LapEntity> laps = new ArrayList<>();

        int counter = 1;
        Instant previousLapEnd = Instant.now();

        while (counter <= lapCount) {
            LapEntity newLap = generateLap((int)(lastLapIndex + counter), previousLapEnd);
            previousLapEnd = previousLapEnd.plusMillis(newLap.getLapTimeMs());
            laps.add(newLap);
            counter++;
        }

        List<LapEntity> savedLaps = lapRepository.saveAll(laps);

        // DATA POINTS
        List<DataPointEntity> dataPoints = new ArrayList<>();

        // Reset counter for creating the data points
        counter = 1;

        // Generate dataPoints for every lap created
        while (counter <= lapCount) {
            List<DataPointEntity> newLapDataPoints = generateDataPoints(savedLaps.get(counter - 1));
            dataPoints.addAll(newLapDataPoints);
            counter++;
        }

        dataPointRepository.saveAll(dataPoints);

        return "Laps created: " + laps.size() + "\nData points created: " + dataPoints.size();
    }


    public LapEntity generateLap(int lapNumber, Instant previousLapEnd) {
        // Needs to have mockup sector times that are somewhat consistent
        // Thinking of marking a base time and adding some randomized time
        // within a second to make it not the same all laps
        int BASE_SECTOR_1 = 35000;  // All times in "ms"
        int BASE_SECTOR_2 = 25000;
        int BASE_SECTOR_3 = 30000;

        int addedRandomSector1 = generateRandomTime();
        int addedRandomSector2 = generateRandomTime();
        int addedRandomSector3 = generateRandomTime();

        int lapTime = (BASE_SECTOR_1 + addedRandomSector1)
                + (BASE_SECTOR_2 + addedRandomSector2)
                + (BASE_SECTOR_3 + addedRandomSector3);

        return new LapEntity(
                lapNumber,
                previousLapEnd,
                BASE_SECTOR_1 + addedRandomSector1,
                BASE_SECTOR_2 + addedRandomSector2,
                BASE_SECTOR_3 + addedRandomSector3,
                lapTime
        );
    }

    public int generateRandomTime() {
        return (int) (Math.random() * 500);
    }


    public List<DataPointEntity> generateDataPoints(LapEntity lap) {
        // TODO: keep in mind that the rate is the same and it shouldn't start at the 0ms of the lap
        // Because sampling is the same and it cannot be less than n Hz
        long lapNumber = lap.getLapNumber();
        Instant lapStart = lap.getTimeStart();
        double lapTimeSeconds = lap.getLapTimeMs() / 1000.0;

        List<DataPointEntity> dataPoints = new ArrayList<>();

        // Use the start of the lap as first point
        // Otherwise it will be more difficult to plot the data and compare if needed on future applications
        for (TagDefinition tag : TAGS) {
            String tagName = tag.name;

            // Only do engine_rpm DataPoints for now
            if (tagName.equals("engine_rpm")) {
                long amountDataPoints = (long) (lapTimeSeconds * tag.sampleRateHz);
                double intervalMs = 1000.0 / tag.sampleRateHz;
                double lapTime = lap.getLapTimeMs();


                // NOTE: track position is time normalized to avoid complexity.
                // In a real system a GPS should be used for this purpose, changing from time to distance normalized.
                for (int i = 0; i < amountDataPoints; i++) {
                    double trackPosition = (double) i * intervalMs / lapTime;
                    Instant timeStamp = lapStart.plusMillis((long) (i * intervalMs));
                    float value = valueForTag(tagName, trackPosition, lapNumber);

                    DataPointEntity dataPoint = new DataPointEntity(tagName, value, valueForQuality(), timeStamp, lap);

                    dataPoints.add(dataPoint);
                }
            }
        }

        return dataPoints;
    }




    public float valueForTag(String tagName, double trackPosition, long lapNumber) {
        return switch (tagName) {
            case "engine_rpm" -> getRpm(trackPosition, lapNumber);
            default -> 1000;    // placeholder
        };
    }


    public Quality valueForQuality() {
        int generateRandom = (int) (Math.random() * 100);
        if (generateRandom < 95) {
            return Quality.GOOD;
        } else if (generateRandom < 98) {
            return Quality.UNCERTAIN;
        }
        return Quality.BAD;
    }
}
