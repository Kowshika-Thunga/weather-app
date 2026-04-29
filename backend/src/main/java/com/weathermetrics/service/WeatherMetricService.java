package com.weathermetrics.service;

import com.weathermetrics.dto.MetricRequest;
import com.weathermetrics.dto.QueryRequest;
import com.weathermetrics.dto.QueryResponse;
import com.weathermetrics.exception.InvalidQueryException;
import com.weathermetrics.model.SensorMetric;
import com.weathermetrics.repository.SensorMetricRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WeatherMetricService {

    private final SensorMetricRepository repository;

    // ── Record a new metric value ─────────────────────────────
    @Transactional
    public SensorMetric recordMetric(MetricRequest request) {
        SensorMetric metric = SensorMetric.builder()
            .sensorId(request.getSensorId().trim())
            .metricName(request.getMetricName().trim().toLowerCase())
            .value(request.getValue())
            .timestamp(request.getTimestamp() != null
                ? request.getTimestamp()
                : LocalDateTime.now())
            .build();

        SensorMetric saved = repository.save(metric);
        log.info("Recorded metric: sensor={} metric={} value={}",
            saved.getSensorId(), saved.getMetricName(), saved.getValue());
        return saved;
    }

    // ── Query metrics with statistic aggregation ──────────────
    @Transactional(readOnly = true)
    public QueryResponse queryMetrics(QueryRequest request) {
        // Resolve date range
        LocalDateTime[] range = resolveDateRange(request.getFrom(), request.getTo());
        LocalDateTime from = range[0];
        LocalDateTime to   = range[1];

        // Validate range is within 1 day to 1 month
        validateDateRange(from, to);

        // Resolve sensor list
        List<String> sensorIds = resolveSensors(request.getSensorIds());

        // Normalise metric names to lowercase
        List<String> metricNames = request.getMetricNames().stream()
            .map(String::toLowerCase)
            .collect(Collectors.toList());

        // Fetch raw data
        List<SensorMetric> data = repository.findBySensorsAndMetricsAndDateRange(
            sensorIds, metricNames, from, to);

        if (data.isEmpty()) {
            log.warn("No data found for sensors={} metrics={} from={} to={}",
                sensorIds, metricNames, from, to);
        }

        // Aggregate: sensorId -> metricName -> list of values
        Map<String, Map<String, List<Double>>> grouped = new HashMap<>();
        for (SensorMetric m : data) {
            grouped
                .computeIfAbsent(m.getSensorId(), k -> new HashMap<>())
                .computeIfAbsent(m.getMetricName(), k -> new ArrayList<>())
                .add(m.getValue());
        }

        // Compute statistic per sensor per metric
        Map<String, Map<String, Double>> results = new LinkedHashMap<>();
        for (String sensorId : sensorIds) {
            Map<String, Double> sensorResults = new LinkedHashMap<>();
            for (String metricName : metricNames) {
                List<Double> values = grouped
                    .getOrDefault(sensorId, Collections.emptyMap())
                    .getOrDefault(metricName, Collections.emptyList());

                if (!values.isEmpty()) {
                    sensorResults.put(metricName,
                        computeStatistic(values, request.getStatistic()));
                } else {
                    sensorResults.put(metricName, null); // no data for this combo
                }
            }
            results.put(sensorId, sensorResults);
        }

        return QueryResponse.builder()
            .sensorIds(sensorIds)
            .metricNames(metricNames)
            .statistic(request.getStatistic())
            .from(from)
            .to(to)
            .results(results)
            .build();
    }

    // ── Get all known sensor IDs ──────────────────────────────
    public List<String> getAllSensorIds() {
        return repository.findAllSensorIds();
    }

    // ── Get all known metric names ────────────────────────────
    public List<String> getAllMetricNames() {
        return repository.findAllMetricNames();
    }

    // ── Private helpers ───────────────────────────────────────

    private double computeStatistic(List<Double> values, String statistic) {
        return switch (statistic.toLowerCase()) {
            case "min"     -> values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            case "max"     -> values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            case "sum"     -> values.stream().mapToDouble(Double::doubleValue).sum();
            case "average" -> values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            default        -> throw new InvalidQueryException(
                "Unknown statistic: " + statistic + ". Use min, max, sum, or average.");
        };
    }

    private LocalDateTime[] resolveDateRange(LocalDateTime from, LocalDateTime to) {
        if (from == null && to == null) {
            // Default: last 24 hours based on latest data point
            LocalDateTime latest = repository.findLatestTimestamp();
            LocalDateTime end    = latest != null ? latest : LocalDateTime.now();
            return new LocalDateTime[]{ end.minusDays(1), end };
        }
        if (from == null) return new LocalDateTime[]{ to.minusDays(1), to };
        if (to   == null) return new LocalDateTime[]{ from, from.plusDays(1) };
        return new LocalDateTime[]{ from, to };
    }

    private void validateDateRange(LocalDateTime from, LocalDateTime to) {
        if (from.isAfter(to)) {
            throw new InvalidQueryException("'from' date must be before 'to' date.");
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(from, to);
        if (days > 31) {
            throw new InvalidQueryException(
                "Date range cannot exceed 31 days. Requested: " + days + " days.");
        }
    }

    private List<String> resolveSensors(List<String> requested) {
        if (requested == null || requested.isEmpty()) {
            // All sensors
            return repository.findAllSensorIds();
        }
        return requested;
    }
}
