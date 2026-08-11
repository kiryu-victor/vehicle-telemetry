# Spring Boot Project - Development Notes

This document serves two purposes:
1. A reusable checklist for starting any Spring Boot + PostgreSQL + Docker project
2. A record of decisions made during `vehicle-telemetry` as a concrete example

Follow the steps in order. Each section builds on the previous.

---

## Phase 1: Project Setup

### 1. GitHub Repository
- Create repository with README, licence, and `.gitignore` (select Java template)
- The Java `.gitignore` covers `target/`, `*.class`, `.idea/`, `*.iml`
- Add `application.properties` to `.gitignore` manually - it contains credentials

### 2. Clone into IntelliJ IDEA
```
File -> New -> Project from Version Control -> GitHub -> Select repo -> Select local path
```

### 3. Generate Project with Spring Initializr
Go to https://start.spring.io and configure:

| Field | Value                                 |
|-------|---------------------------------------|
| Project | Maven                                 |
| Language | Java                                  |
| Spring Boot | 3.4.x (latest stable 3.x - avoid 4.x) |
| Java | 21                                    |
| Packaging | Jar                                   |

Dependencies for a standard backend:
- Spring Web
- Spring Data JPA
- PostgreSQL Driver
- H2 (test scope - for integration tests without real DB)

Download, extract into the cloned folder. IntelliJ detects `pom.xml` and imports Maven automatically.

### 4. Docker + PostgreSQL
Create `docker-compose.yml` in project root:

```yaml
version: '3.8'
services:
  postgres:
    image: postgres:16-alpine
    container_name: <project>_db
    environment:
      POSTGRES_USER: <user>
      POSTGRES_PASSWORD: <password>
      POSTGRES_DB: <dbname>
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
volumes:
  postgres_data:
```

Commands:
```bash
docker-compose up -d    # start in background
docker-compose down     # stop
docker ps               # check running containers
docker logs <name>      # view logs
```

### 5. application.properties
Create `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/<dbname>
spring.datasource.username=<user>
spring.datasource.password=<password>
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

Create `src/main/resources/application.properties.example` - same content with
placeholder values. Commit the example, never commit the real file.

`ddl-auto=update` creates/alters tables from entities automatically.
Use only in development. Production uses migration tools (Flyway, Liquibase).

---

## Phase 2: Data Layer

### 6. Entities

Entities are Java classes mapped to database tables. Key rules:

- Annotate with `@Entity` and `@Table(name = "table_name")`
- Every entity needs an `@Id` field with `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- **Never include `id` in the constructor** - the database generates it
- JPA requires a no-args constructor (add one explicitly)
- Use getters and setters for all fields
- `value` is a reserved word in H2 - use `@Column(name = "\"value\"")`
- camelCase Java fields map to snake_case DB columns automatically:
  `timeStamp` -> `time_stamp`, `lapNumber` -> `lap_number`
- Add indexes on fields used in WHERE clauses:

```java
@Table(name = "table_name", indexes = {
    @Index(name = "idx_name", columnList = "column_name")
})
```

**vehicle-telemetry example - two entities with a relationship:**

`LapEntity` (`laps` table):
- `id` (Long, PK), `lapNumber` (long), `timeStart` (Instant)
- `sector1Ms`, `sector2Ms`, `sector3Ms` (int, nullable - car may DNF a sector)
- `lapTimeMs` (int - computed as sum of sectors before saving)
- Index on `lap_number`

`DataPointEntity` (`data_points` table):
- `id` (Long, PK), `tagName` (String), `value` (float, quoted), `quality` (enum), `timeStamp` (Instant)
- `lap` - foreign key to `LapEntity` using `@ManyToOne`:

```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "lap_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_datapoint_lap"))
private LapEntity lap;
```

`FetchType.LAZY`: do not auto-load the related entity when querying - only load
it if explicitly accessed. Always use LAZY for ManyToOne. EAGER causes N+1 query problems.

Indexes on `lap_id` and `time_stamp`.

### 7. Enums

```java
public enum Quality { GOOD, BAD, UNCERTAIN }
```

On the entity field:
```java
@Enumerated(EnumType.STRING)
private Quality quality;
```

`EnumType.STRING` stores `"GOOD"` not `0`. Safer across schema changes.

### 8. Repositories

Repositories extend `JpaRepository<EntityType, IdType>` and get `save`, `saveAll`,
`findAll`, `deleteAll`, `count` for free.

Spring Data generates SQL from method names:

```java
// Method name conventions:
LapEntity findByLapNumber(long lapNumber);
LapEntity findFirstByOrderByLapNumberDesc();
List<DataPointEntity> findByTagNameAndLap_LapNumber(String tagName, long lapNumber);
Page<DataPointEntity> findByTagNameAndTimeStampBetween(String tag, Instant s, Instant e, Pageable p);
```

**Critical:** method names must match Java field names, not database column names.
`findByLapNumber` -> matches field `lapNumber`, not column `lap_number`.

`Lap_LapNumber` syntax traverses the ManyToOne relationship:
`DataPointEntity.lap` -> `LapEntity.lapNumber`.

For paginated queries, add `Pageable` as the last parameter and return `Page<T>`.
Keep non-paginated `List<T>` versions for internal operations like deletion.

For native SQL (aggregations, window functions):

```java
@Query(value = """
    SELECT AVG(dp."value")
    FROM data_points dp
    JOIN laps l ON dp.lap_id = l.id
    WHERE dp.tag_name = :tagName
    AND l.lap_number = :lapNumber
    """, nativeQuery = true)
Double avgByTagAndLap(@Param("tagName") String tagName, @Param("lapNumber") long lapNumber);
```

Use `Double`/`Long` (boxed), not `double`/`long` - aggregate functions return null
for empty result sets, and primitives cannot be null.

---

## Phase 3: Service Layer

### 9. Services

Services contain business logic. Key rules:

- Annotate with `@Service`
- Inject repositories via constructor (not `@Autowired` on field):

```java
@Service
public class MyService {
    private final MyRepository repository;

    public MyService(MyRepository repository) {
        this.repository = repository;
    }
}
```

- **Stateless** - never store request data in fields. Services are singletons:
  one instance shared by all requests simultaneously. Mutable fields cause
  race conditions and data corruption under concurrent load.
- Validate inputs before hitting the database
- Throw domain-specific exceptions for missing resources
- Convert entities to DTOs/records before returning - never return entities from services

**Pagination pattern:**
```java
Pageable pageable = PageRequest.of(page, size, Sort.by("fieldName").ascending());
Page<Entity> entityPage = repository.findBy...(params, pageable);
return entityPage.map(this::toResponse);
```

`Page.map()` transforms each element without losing pagination metadata.

**vehicle-telemetry example - SeedService:**
Generates simulated GT3 telemetry data using:
- 28 circuit zones (straight / braking / corner) with normalised track position 0.0–1.0
- `linearInterpolation(start, end, t)` to vary values smoothly within each zone
- Tag dependencies: `fuel_flow` derived from `engine_rpm`, `tyre_pressure_fl` derived from `tyre_temp_fl`
- Lap-over-lap tyre degradation: warming (laps 1–2), operating window (3–15), cliff (16–18)
- Track position is time-normalised (`i * intervalMs / lapTimeMs`) - known limitation;
  real systems use GPS or wheel speed sensors for distance-normalised position
- `saveAll(laps)` returns entities with database-assigned IDs - use the returned
  list, not the input list, when creating data points that reference lap IDs

### 10. DTOs and Records

Separate what the database stores from what the API returns:

- **Entity**: mutable, has `id`, has JPA annotations - for database only
- **Record**: immutable, no `id`, clean fields - for API responses
- **DTO**: defines the shape of incoming request bodies

Never expose entities directly from controllers. Create a `toResponse()` method
in the service to convert entity -> record.

---

## Phase 4: HTTP Layer

### 11. Controllers

Controllers handle HTTP only - no business logic, no database calls.

```java
@RestController
@RequestMapping("/api/resource")
public class MyController {
    private final MyService service;

    public MyController(MyService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public ResponseRecord getById(@PathVariable long id) {
        return service.getById(id);
    }
}
```

Annotation reference:

| Annotation | Use                                                      |
|-----------|----------------------------------------------------------|
| `@RestController` | Marks class as controller, serialises returns to JSON    |
| `@RequestMapping("/api/x")` | Base path for all methods in this controller             |
| `@GetMapping("/path")` | HTTP GET                                                 |
| `@PostMapping("/path")` | HTTP POST                                                |
| `@DeleteMapping("/path")` | HTTP DELETE                                              |
| `@PathVariable` | Extracts from URL path: `/api/laps/3` -> `lapNumber = 3` |
| `@RequestParam` | Extracts from query string: `?tag=temperature`           |
| `@RequestBody` | Deserialises JSON request body into Java object          |
| `@RequestParam(required = false)` | Optional parameter - use wrapper type (Long not long)    |
| `@RequestParam(defaultValue = "0")` | Provides default if not supplied                         |

**One endpoint, two query modes pattern:**
```java
@GetMapping("")
public Page<Response> getData(
        @RequestParam String tag,
        @RequestParam(required = false) Long lap,
        @RequestParam(required = false) String start,
        @RequestParam(required = false) String end) {

    if (lap != null) return service.getByLap(tag, lap);
    if (start != null && end != null) return service.getByRange(tag, Instant.parse(start), Instant.parse(end));
    throw new IllegalArgumentException("Provide either 'lap' or both 'start' and 'end'");
}
```

### 12. Exception Handling

**Custom exception:**
```java
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}
```

**Global handler** - catches exceptions from all controllers:
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return new ResponseEntity<>(
            new ErrorResponse(404, ex.getMessage()), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException ex) {
        return new ResponseEntity<>(
            new ErrorResponse(400, ex.getMessage()), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DateTimeParseException.class)
    public ResponseEntity<ErrorResponse> handleBadTimestamp(DateTimeParseException ex) {
        return new ResponseEntity<>(
            new ErrorResponse(400, "Invalid timestamp. Use ISO-8601: 2026-07-25T10:00:00Z"),
            HttpStatus.BAD_REQUEST);
    }
}
```

**Naming conflict warning:** if your `ErrorResponse` is in the same package as
`GlobalExceptionHandler`, do not import it - Java finds it automatically. If you
import `org.springframework.web.ErrorResponse` by mistake, Spring's own interface
takes precedence and the constructor call fails.

**HTTP status codes:**
- 200 OK - success
- 400 Bad Request - invalid input (missing param, bad format, failed validation)
- 404 Not Found - resource doesn't exist
- 500 Internal Server Error - unhandled exception (should not reach production)

---

## Phase 5: Database Indexes

Add indexes to entity `@Table` before writing queries - not after performance problems appear.

```java
@Table(name = "table_name", indexes = {
    @Index(name = "idx_tag_timestamp", columnList = "tag_name, time_stamp"),
    @Index(name = "idx_tag_name", columnList = "tag_name")
})
```

Composite index `(tag_name, time_stamp)` is more efficient than two separate indexes
for queries that filter on both fields simultaneously.

Verify with:
```sql
EXPLAIN ANALYZE
SELECT * FROM table_name WHERE tag_name = 'x' AND time_stamp > NOW() - INTERVAL '1 hour';
```

Look for `Index Scan` (good) not `Seq Scan` (reads every row).

---

## Phase 6: Testing

### Test configuration

Create `src/test/resources/application.properties`:
```properties
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=false
spring.web.resources.add-mappings=false
```

`create-drop` creates schema before tests, drops it after. `add-mappings=false`
prevents Spring's static resource handler from intercepting API requests in tests.

### Unit tests

Test service logic in isolation with mocked repositories:

```java
class MyServiceTest {
    private MyService service;

    @BeforeEach
    void setUp() {
        MyRepository repo = mock(MyRepository.class);
        service = new MyService(repo);
    }

    @Test
    void methodName_condition_expectedResult() {
        assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
    }
}
```

`mock()` creates a fake repository - all methods return null by default. Your
service thinks it has a real database. It doesn't. If a test fails, you know
the problem is in the service, not the database.

### Integration tests

Test the full HTTP stack with H2:

```java
@SpringBootTest
@AutoConfigureMockMvc
class MyControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private MyRepository repository;

    @BeforeEach
    void setUp() { repository.deleteAll(); }

    @Test
    void endpoint_condition_expectedStatus() throws Exception {
        mockMvc.perform(get("/api/resource/1"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }
}
```

`jsonPath("$.field")` navigates JSON responses. `$` is root, `$.field` is a
top-level field, `$[0].field` is a field on the first array element.

### H2 compatibility

H2 does not support `DATE_TRUNC` or `ROW_NUMBER()` in subqueries the same way
PostgreSQL does. Tag PostgreSQL-specific tests:

```java
@Test
@org.junit.jupiter.api.Tag("postgres-only")
void testThatNeedsPostgres() throws Exception { ... }
```

Exclude from standard Maven run in `pom.xml`:
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <excludedGroups>postgres-only</excludedGroups>
    </configuration>
</plugin>
```

---

## Phase 7: Git Workflow

### .gitignore additions beyond Java template
```
application.properties
application-*.properties
*.env
postgres_data/
```

### Commit message format
```
type: short description in sentence case
```

Types: `feat`, `fix`, `refactor`, `docs`, `test`, `chore`

One commit = one logical change. If you changed two unrelated things, make two commits.

### GitHub Flow
```bash
git checkout -b feature/name        # create branch
git add src/path/to/File.java       # stage specific files (not git add .)
git commit -m "feat: description"
git push origin feature/name
# open PR on GitHub -> squash and merge -> delete branch
git checkout main && git pull origin main
git branch -d feature/name
```

`git add .` stages everything including unintended changes. Stage files explicitly.

### SSH authentication
GitHub no longer accepts passwords. Set up SSH:
```bash
ssh-keygen -t ed25519 -C "your@email.com"
cat ~/.ssh/id_ed25519.pub           # add this to GitHub Settings -> SSH keys
git remote set-url origin git@github.com:username/repo.git
ssh -T git@github.com               # verify
```

---

## Quick Reference: Common Errors

| Error | Cause | Fix |
|-------|-------|-----|
| `No property 'timestamp' found` | Repository method name doesn't match Java field name | Check camelCase: `findByTimeStamp` not `findByTimestamp` |
| `column X contains null values` | `ddl-auto=update` tried to add NOT NULL column to existing table | Rename column in psql: `ALTER TABLE t RENAME COLUMN old TO new` |
| `UnsupportedOperationException` on list | Using `Collections.emptyList()` which is immutable | Use `new ArrayList<>()` |
| `No static resource api/x` in tests | Spring's static resource handler intercepting requests | Add `spring.web.resources.add-mappings=false` to test properties |
| `ClassCastException` on `Object[]` results | JDBC driver returned unexpected Java type | Use pattern-matched converters (`instanceof` checks) |
| `value is a reserved word` in H2 | Column named `value` conflicts with H2 SQL keyword | Use `@Column(name = "\"value\"")` |
| `Cannot create query: No property X` at startup | Wrong field name in repository method or missing `Pageable` import | Check method signature against entity field names |
| Docker daemon not running | Docker service stopped | `sudo systemctl start docker` |

---

## vehicle-telemetry - Final Structure

```
src/main/java/com/victor/vehicle_telemetry/
├── controller/
│   ├── AdminController.java      POST /api/admin/seed, DELETE /api/admin/clear-all
│   ├── AnalysisController.java   GET /api/analysis/sectors|aggregate|tyre-window
│   ├── DataController.java       GET /api/data, GET /api/data/latest
│   └── LapController.java        GET /api/laps, /api/laps/latest, /api/laps/{n}
├── service/
│   ├── AnalysisService.java      Sector times, per-tag aggregates, tyre window %
│   ├── DataService.java          Paginated data queries by lap or time range
│   ├── LapService.java           Lap lookup and pagination
│   └── SeedService.java          GT3 telemetry generation and bulk insertion
├── repository/
│   ├── DataPointRepository.java  JPA + native SQL queries on data_points
│   └── LapRepository.java        JPA queries on laps
├── entity/
│   ├── DataPointEntity.java      data_points table (FK to laps)
│   └── LapEntity.java            laps table
├── model/
│   ├── DataPoint.java            API response record
│   └── Quality.java              Enum: GOOD, BAD, UNCERTAIN
├── dto/
│   ├── AggregateResponse.java    AVG/MIN/MAX/COUNT for a tag on a lap
│   ├── DataPointResponse.java    Single data point for API responses
│   ├── LapResponse.java          Lap metadata without database id
│   ├── SectorAnalysisResponse.java  Sector times + fastest sector index
│   └── TyreWindowResponse.java   % time tyre_temp_fl in 70–100°C window
└── exception/
    ├── ErrorResponse.java         record(int status, String message)
    ├── GlobalExceptionHandler.java  @RestControllerAdvice - 400/404/500
    └── ResourceNotFoundException.java  extends RuntimeException

src/test/
├── java/.../controller/IntegrationTest.java   MockMvc + H2 - all endpoints
└── java/.../service/SeedServiceTest.java      Mocked repo - tag values, lap generation
```

## Current status
- All endpoints working and tested
- README written for CV/portfolio
- Known limitations documented in README and code comments

## Known limitations (documented)
- Track position is time-normalised, not distance-normalised (GPS required for real system)
- Brake temperature resets to 300°C at each braking zone entry (no thermal state carry-over)
- No gear changes modelled in RPM
- Tyre temperature does not model right-hand corner heat asymmetry
- Simulation models max 18-lap stint; lap 19+ holds at cliff ceiling values
- No traffic, incidents, safety car, or weather modelled
