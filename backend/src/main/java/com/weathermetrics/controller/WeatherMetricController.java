package com.weathermetrics.controller;

import com.weathermetrics.dto.MetricRequest;
import com.weathermetrics.dto.QueryRequest;
import com.weathermetrics.dto.QueryResponse;
import com.weathermetrics.model.SensorMetric;
import com.weathermetrics.service.WeatherMetricService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
@RequiredArgsConstructor
@Slf4j
public class WeatherMetricController {

    private final WeatherMetricService service;

    // ── POST /api/v1/metrics ──────────────────────────────────
    // Record a new sensor metric reading
    @PostMapping("/metrics")
    public ResponseEntity<SensorMetric> recordMetric(
            @Valid @RequestBody MetricRequest request) {
        log.info("POST /metrics - sensor={} metric={} value={}",
            request.getSensorId(), request.getMetricName(), request.getValue());
        SensorMetric saved = service.recordMetric(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // ── POST /api/v1/metrics/query ────────────────────────────
    // Query sensor data with aggregation
    @PostMapping("/metrics/query")
    public ResponseEntity<QueryResponse> queryMetrics(
            @Valid @RequestBody QueryRequest request) {
        log.info("POST /metrics/query - sensors={} metrics={} stat={}",
            request.getSensorIds(), request.getMetricNames(), request.getStatistic());
        QueryResponse response = service.queryMetrics(request);
        return ResponseEntity.ok(response);
    }

    // ── GET /api/v1/sensors ───────────────────────────────────
    // Get all known sensor IDs (for dropdown population in UI)
    @GetMapping("/sensors")
    public ResponseEntity<List<String>> getAllSensors() {
        return ResponseEntity.ok(service.getAllSensorIds());
    }

    // ── GET /api/v1/metrics/names ─────────────────────────────
    // Get all known metric names (for dropdown population in UI)
    @GetMapping("/metrics/names")
    public ResponseEntity<List<String>> getAllMetricNames() {
        return ResponseEntity.ok(service.getAllMetricNames());
    }

    // ── GET /api/v1/health ────────────────────────────────────
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "weather-metrics"));
    }
}
