# weather-metrics-dashboard

A weather sensor metrics service that ingests real-time readings from multiple sensors and provides flexible statistical querying via a REST API and React dashboard.

---

## Features

- **Record metrics** — accept readings (temperature, humidity, wind speed, pressure, etc.) from any sensor via REST API
- **Query with aggregation** — min, max, sum, or average across one or more sensors and metrics
- **Flexible date range** — query between 1 day and 1 month; defaults to latest 24 hours if unspecified
- **Interactive UI** — React + TypeScript dashboard with bar charts and results table
- **Pre-seeded data** — 30 days of realistic readings across 3 sensors and 4 metrics loaded on startup
- **Input validation** — all fields validated with descriptive error responses
- **Unit tested** — 6 service-layer unit tests covering core aggregation logic and edge cases

---

## Tech Stack

| Layer      | Technology                              | Reason                                                    |
|------------|-----------------------------------------|-----------------------------------------------------------|
| Backend    | Java 17, Spring Boot 3, Spring Data JPA | Production-grade, type-safe, matches sensor requirements  |
| Database   | H2 (in-memory)                          | Zero setup for challenge; swap to PostgreSQL for production|
| Frontend   | React 18, TypeScript, Recharts          | Fast, type-safe, excellent charting library               |
| Build      | Maven, Vite                             | Standard tooling for Java and React                       |
| Container  | Docker, docker-compose                  | One-command startup, consistent across machines           |

### Why H2?
H2 is an in-memory database that requires zero configuration — ideal for a proof-of-concept challenge. It auto-creates the schema on startup and pre-populates with realistic seed data. For production, the only change needed is swapping the `spring.datasource.*` properties to point at PostgreSQL or MySQL — the JPA layer is database-agnostic.

---

## Prerequisites

- Java 17+
- Maven 3.8+
- Node.js 20+
- Docker Desktop (optional — for one-command startup)

---

## Running the Application

### Option 1 — Docker (Recommended, one command)

```bash
docker-compose up --build
```

- Frontend: http://localhost:5173
- Backend API: http://localhost:8080
- H2 Console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:weatherdb`, username: `sa`, no password)

---

### Option 2 — Run locally (two terminals)

**Terminal 1 — Backend:**
```bash
cd backend
mvn spring-boot:run
```

**Terminal 2 — Frontend:**
```bash
cd frontend
npm install
npm run dev
```

- Frontend: http://localhost:5173
- Backend: http://localhost:8080

---

## API Reference

### Record a metric reading
```
POST /api/v1/metrics
Content-Type: application/json

{
  "sensorId": "sensor-1",
  "metricName": "temperature",
  "value": 22.5,
  "timestamp": "2026-04-28T14:00:00"   // optional, defaults to now
}
```

### Query metrics with aggregation
```
POST /api/v1/metrics/query
Content-Type: application/json

{
  "sensorIds": ["sensor-1", "sensor-2"],  // empty array = all sensors
  "metricNames": ["temperature", "humidity"],
  "statistic": "average",                 // min | max | sum | average
  "from": "2026-04-21T00:00:00",         // optional
  "to": "2026-04-28T23:59:59"            // optional — defaults to latest 24h
}
```

**Example response:**
```json
{
  "sensorIds": ["sensor-1", "sensor-2"],
  "metricNames": ["temperature", "humidity"],
  "statistic": "average",
  "from": "2026-04-21T00:00:00",
  "to": "2026-04-28T23:59:59",
  "results": {
    "sensor-1": { "temperature": 18.43, "humidity": 64.87 },
    "sensor-2": { "temperature": 21.12, "humidity": 55.34 }
  }
}
```

### Other endpoints
```
GET /api/v1/sensors          — list all known sensor IDs
GET /api/v1/metrics/names    — list all known metric names
GET /api/v1/health           — health check
GET /h2-console              — H2 database browser
```

---

## Validation & Error Handling

All inputs are validated. Example error response:
```json
{
  "timestamp": "2026-04-28T14:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": {
    "sensorId": "Sensor ID is required",
    "value": "Value must not be null"
  }
}
```

Constraints enforced:
- `sensorId` and `metricName` — required, max 100 characters
- `value` — required, numeric
- `statistic` — must be one of: `min`, `max`, `sum`, `average`
- Date range — cannot exceed 31 days

---

## Running Tests

```bash
cd backend
mvn test
```

6 unit tests covering:
- Average, min, max, sum statistic computation
- Date range validation (exceeds 31 days, from after to)
- All-sensor query when sensorIds is empty
- Metric name normalisation to lowercase
- Default timestamp on record

---

## Project Structure

```
weather-metrics-dashboard/
├── backend/
│   ├── src/main/java/com/weathermetrics/
│   │   ├── WeatherMetricsApplication.java
│   │   ├── DataSeeder.java
│   │   ├── model/SensorMetric.java
│   │   ├── repository/SensorMetricRepository.java
│   │   ├── service/WeatherMetricService.java
│   │   ├── controller/WeatherMetricController.java
│   │   ├── dto/MetricRequest.java
│   │   ├── dto/QueryRequest.java
│   │   ├── dto/QueryResponse.java
│   │   └── exception/
│   │       ├── GlobalExceptionHandler.java
│   │       └── InvalidQueryException.java
│   ├── src/test/java/com/weathermetrics/
│   │   └── WeatherMetricServiceTest.java
│   ├── pom.xml
│   └── Dockerfile
├── frontend/
│   ├── src/
│   │   ├── App.tsx
│   │   ├── main.tsx
│   │   ├── api/client.ts
│   │   └── types/index.ts
│   ├── index.html
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   └── Dockerfile
├── docker-compose.yml
├── .gitignore
└── README.md
```

---

## Possible Enhancements (given more time)

- **Persistent database** — swap H2 for PostgreSQL with Docker volume
- **Pagination** — for large result sets
- **Authentication** — JWT-based API security
- **Time-series chart** — show readings over time per sensor, not just aggregated bar chart
- **WebSocket** — live sensor feed with real-time dashboard updates
- **Kubernetes** — horizontal scaling for high-throughput sensor ingestion
