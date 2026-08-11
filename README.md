# Vehicle Telemetry API

A REST API for storing and querying session data from a racecar.
Designed to give race and development engineers immediate access to aggregated
sensor data after a session, without having to analyse all the raw data
points one by one.

Built with Spring Boot, PostgreSQL and Docker.

---

## Problem

After a test or race session, a data acquisition system logs thousands of sensor
readings per second across multiple channels. Querying that raw data directly to
answer a question like *"was the front-left tyre in its optimal temperature window
during lap 8?"* requires manual filtering or a specific tool designed for the job.

This API provides structured endpoints for aggregation, sector analysis, and
tyre thermal window analysis. This makes the answer to that question accessible in one HTTP request.

> [!NOTE]  
> Keep in mind that this project will be starting as an overly simplified one, so data will differ from real life data.

---

## Quick Start

Requirements: Docker, Java 21, Maven.

```
git clone git@github.com:kiryu-victor/vehicle-telemetry.git
cd vehicle-telemetry

# Copy and fill in database credentials
cp src/main/resources/application.properties.example \
   src/main/resources/application.properties

# Start PostgreSQL
docker-compose up -d

# Run the application

# Seed a session (15 laps)
curl -X POST "http://localhost:8080/api/admin/seed?laps=15"
```

---

## Tracked Tags

Data is recorded for six channels from the Porsche 992 GT3 R:

| Tag | Unit | Sample Rate | Notes |
|-----|------|-------------|-------|
| `engine_rpm` | RPM | 100 Hz | 800–9000 RPM range |
| `throttle_pos` | % | 100 Hz | 0–100% |
| `fuel_flow` | L/h | 50 Hz | Derived from RPM |
| `tyre_temp_fl` | °C | 20 Hz | Includes stint degradation model |
| `tyre_pressure_fl` | PSI | 20 Hz | Derived from tyre temperature |
| `brake_temp_fl` | °C | 20 Hz | Front-left brake disc |

---

## API Reference

### Laps

```
GET /api/laps                          All laps, paginated
GET /api/laps/{lapNumber}              Single lap by number
GET /api/laps/latest                   Most recent lap
```

### Data

```
GET /api/data?tag=X&lap=N             Raw data points for a tag on a lap (paginated)
GET /api/data?tag=X&start=T&end=T     Raw data points for a tag in a time range (paginated)
GET /api/data/latest?tag=X            Most recent data point for a tag
```

Timestamps use ISO-8601 format: `2026-07-25T10:00:00Z`

### Analysis

```
GET /api/analysis/sectors?lap=N         Sector times and fastest sector for a lap
GET /api/analysis/aggregate?tag=X&lap=N AVG, MIN, MAX, COUNT for a tag on a lap
GET /api/analysis/tyre-window?lap=N     % of lap time tyre_temp_fl was in 70–100°C window
```

### Admin

```
POST   /api/admin/seed?laps=N           Generate and insert N laps of session data
DELETE /api/admin/clear                 Delete data points (optional ?tag and ?lapNumber filters)
DELETE /api/admin/clear-all             Delete all data points and all lap records
```

---

## Example Responses

### Sector analysis - `GET /api/analysis/sectors?lap=8`

```
{
  "lapNumber": 8,
  "sector1Ms": 35312,
  "sector2Ms": 25089,
  "sector3Ms": 30201,
  "lapTimeMs": 90602,
  "fastestSectorIndex": 2
}
```

### Tyre window - `GET /api/analysis/tyre-window?lap=8`

```
{
  "lapNumber": 8,
  "optimalWindowMin": 70.0,
  "optimalWindowMax": 100.0,
  "totalPoints": 1812,
  "pointsInWindow": 1547,
  "percentageInWindow": 85.37
}
```

### Aggregate - `GET /api/analysis/aggregate?tag=engine_rpm&lap=8`

```
{
  "tagName": "engine_rpm",
  "lapNumber": 8,
  "avg": 6794.3,
  "min": 4000.2,
  "max": 8499.9,
  "count": 9062
}
```

---

## Architecture

```
Controller -> Service -> Repository -> PostgreSQL
```

- **Controllers** handle HTTP only: they don't control the business logic.
- **Services** contain validation, aggregation logic, and entity-to-DTO conversion.
- **Repositories** use Spring Data JPA for standard queries and `@Query(nativeQuery = true)` for aggregations.
- **Entities** (mutable, JPA-managed) are kept separate from **DTOs/records** (immutable, API-facing).
- **Pagination** via Spring Data `Pageable`: database-level `LIMIT/OFFSET`, not in-memory filtering.

### Database Schema

Two tables with a foreign key relationship:

```
laps
├── id (PK)
├── lap_number
├── time_start
├── sector_1_ms, sector_2_ms, sector_3_ms
└── lap_time_ms

data_points
├── id (PK)
├── tag_name
├── value
├── quality  (GOOD / BAD / UNCERTAIN)
├── time_stamp
└── lap_id  (FK -> laps.id)
```

Indexes on `(lap_id)` and `(time_stamp)` for query performance.

---

## Data Simulation

The seeder generates physically plausible GT3 telemetry using an over-simplified
fictional circuit layout divided into straights, braking zones, and corners.

**Track position** is time-normalised: position 0.0 = lap start, 1.0 = lap end.
In a real system, position would be distance-normalised using GPS or wheel speed
sensor data. Time normalisation is a known simplification documented here because
speed is not constant - a car covers less distance per millisecond in a corner
than on a straight.

**Tyre temperature** models a full stint degradation curve:
- Laps 1–2: warming from cold (25°C -> 70°C)
- Laps 3–15: operating window, gradual heat build (+1°C/lap)
- Laps 16–18: thermal cliff, rapid degradation (100–120°C range)
- Lap 18 represents the practical tyre change window for a GT3 endurance stint

**Tag dependencies** are physically coherent:
- `fuel_flow` is derived from `engine_rpm`
- `tyre_pressure_fl` is derived from `tyre_temp_fl`
- `throttle_pos` and `brake_temp_fl` are driven by circuit zone type

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.4 |
| Database | PostgreSQL 16 |
| ORM | Spring Data JPA / Hibernate |
| Containerisation | Docker / Docker Compose |
| Build | Maven |