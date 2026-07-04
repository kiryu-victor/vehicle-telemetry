## Steps followed
1. Create GitHub repository with:
   - README.md
   - Licence
   - .gitignore template: Java
2. IntelliJ IDEA:
   - New -> Project from version control -> GitHub -> Select repository to clone -> Select local path
3. Spring Initializr for creating the project with the dependencies:
   - Spring Web
   - Spring Data JPA
   - PostgreSQL Driver
4. Extract the project files in the local folder selected before.
5. Create docker-compose.yml on root, setting a PostgreSQL container.
6. Setup application.properties, connecting with the PostgreSQL DB.
7. Add application.properties to .gitignore
---
8. entity/LapEntity
   - id (Long, PK, autoincrement)
   - lapNumber (long, not null)
   - timeStart (Instant, not null)
   - sector1Ms, sector2Ms, sector3Ms (int, nullable - car may not complete a sector)
   - lapTimeMs (int - sum of sector times, computed before saving)
   - Composite index on lap_number
   - No id in constructor - database generates it
9. entity/DataPointEntity
   - id (Long, PK, autoincrement)
   - tagName (String, not null)
   - value (float, @Column(name = "\"value\"") - reserved word in H2)
   - quality (Quality enum, stored as STRING)
   - timeStamp (Instant, not null)
   - lap (ManyToOne -> LapEntity, FetchType.LAZY, foreign key fk_datapoint_lap)
   - Indexes on lap_id and time_stamp
   - No id in constructor - database generates it
10. repository/LapRepository:
    - extends JpaRepository<LapEntity, Long>
    - findByLapNumber(long lapNumber)
    - findFirstByOrderByLapNumberDesc() - used to get last lap number before seeding
11. repository/DataPointRepository:
    - extends JpaRepository<DataPointEntity, Long>
    - findByTagNameAndLap_LapNumber(String tagName, long lapNumber)
12. model/DataPoint record:
    - Instant timestamp, float value, Quality quality
    - Used as API response shape (not exposed as entity)
13. model/Quality enum:
    - GOOD, BAD, UNCERTAIN
---
14. service/SeedService created:
    - TrackZone record: defines circuit zones by normalised track position (0.0–1.0)
    - ZONES: 28 zones (straight, braking, corner) covering full lap
    - TagDefinition record: associates tag name with sample rate in Hz
    - TAGS: 6 tags with some different sample rates
    - getZoneType(trackPosition): returns zone type for a given track position
     Edge case: returns last zone type when position is in final zone
    - getPositionInZone(trackPosition): returns 0.0–1.0 progress within the current zone
      - Edge case: falls back to last zone when position exceeds all zone starts
    - linearInterpolation(start, end, t): maps t (0.0–1.0) to value range
    - getRpm(trackPosition, lapNumber): interpolates RPM by zone type:
      - straight 6500 -> 8500
      - braking 8500 -> 4000
      - corner 4000 -> 6500
    - getFuelFlow(rpm): derives fuel flow from RPM (40–110 L/h range)
    - valueForQuality(): 95% GOOD, 3% UNCERTAIN, 2% BAD
    - generateRandomTime(): random ms added to base sector times (0–500ms)
    - generateLap(lapNumber, previousLapEnd): creates LapEntity with randomised
     sector times around base values (35000/25000/30000 ms)
    - generateDataPoints(lap): generates DataPointEntity list for all tags
     Track position is time-normalised (i * intervalMs / lapTimeMs)
       - Known limitation: real systems use GPS/wheel speed for distance-normalised position
    - seedSession(lapCount): orchestrates full session seed
     Handles empty DB (null lastLap check before calling getLapNumber)
      - Saves all laps first (saveAll returns entities with IDs), then generates
      data points referencing saved lap entities, then bulk saves data points
    - valueForTag(tagName, trackPosition, lapNumber): dispatches to tag-specific
     methods
      - engine_rpm implemented, others return placeholder 1000
15. controller/AdminController created:
    - POST /api/admin/seed?laps=N - calls seedSession, returns summary string