package com.weathermetrics;

import com.weathermetrics.dto.MetricRequest;
import com.weathermetrics.dto.QueryRequest;
import com.weathermetrics.dto.QueryResponse;
import com.weathermetrics.exception.InvalidQueryException;
import com.weathermetrics.model.SensorMetric;
import com.weathermetrics.repository.SensorMetricRepository;
import com.weathermetrics.service.WeatherMetricService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeatherMetricServiceTest {

    @Mock
    private SensorMetricRepository repository;

    @InjectMocks
    private WeatherMetricService service;

    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        now = LocalDateTime.now();
    }

    // ── recordMetric tests ────────────────────────────────────

    @Test
    @DisplayName("recordMetric - saves and returns metric with current timestamp when none provided")
    void recordMetric_noTimestamp_usesNow() {
        MetricRequest req = MetricRequest.builder()
            .sensorId("sensor-1")
            .metricName("temperature")
            .value(22.5)
            .build();

        SensorMetric saved = SensorMetric.builder()
            .id(1L).sensorId("sensor-1")
            .metricName("temperature").value(22.5)
            .timestamp(now).build();

        when(repository.save(any(SensorMetric.class))).thenReturn(saved);

        SensorMetric result = service.recordMetric(req);

        assertThat(result.getSensorId()).isEqualTo("sensor-1");
        assertThat(result.getValue()).isEqualTo(22.5);
        verify(repository, times(1)).save(any(SensorMetric.class));
    }

    @Test
    @DisplayName("recordMetric - normalises metric name to lowercase")
    void recordMetric_normalisesMetricName() {
        MetricRequest req = MetricRequest.builder()
            .sensorId("sensor-1")
            .metricName("TEMPERATURE")
            .value(22.5)
            .timestamp(now)
            .build();

        when(repository.save(any(SensorMetric.class))).thenAnswer(inv -> inv.getArgument(0));

        SensorMetric result = service.recordMetric(req);
        assertThat(result.getMetricName()).isEqualTo("temperature");
    }

    // ── queryMetrics tests ────────────────────────────────────

    @Test
    @DisplayName("queryMetrics - returns average correctly")
    void queryMetrics_average() {
        LocalDateTime from = now.minusDays(1);
        LocalDateTime to   = now;

        List<SensorMetric> data = List.of(
            metric("sensor-1", "temperature", 10.0, from.plusHours(1)),
            metric("sensor-1", "temperature", 20.0, from.plusHours(2)),
            metric("sensor-1", "temperature", 30.0, from.plusHours(3))
        );

        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1"));
        when(repository.findBySensorsAndMetricsAndDateRange(
            anyList(), anyList(), any(), any())).thenReturn(data);

        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of("sensor-1"))
            .metricNames(List.of("temperature"))
            .statistic("average")
            .from(from).to(to)
            .build();

        QueryResponse response = service.queryMetrics(req);

        assertThat(response.getResults().get("sensor-1").get("temperature"))
            .isEqualTo(20.0);
    }

    @Test
    @DisplayName("queryMetrics - returns min correctly")
    void queryMetrics_min() {
        LocalDateTime from = now.minusDays(1);

        List<SensorMetric> data = List.of(
            metric("sensor-1", "humidity", 40.0, from.plusHours(1)),
            metric("sensor-1", "humidity", 60.0, from.plusHours(2)),
            metric("sensor-1", "humidity", 55.0, from.plusHours(3))
        );

        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1"));
        when(repository.findBySensorsAndMetricsAndDateRange(
            anyList(), anyList(), any(), any())).thenReturn(data);

        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of("sensor-1"))
            .metricNames(List.of("humidity"))
            .statistic("min")
            .from(from).to(now)
            .build();

        QueryResponse response = service.queryMetrics(req);
        assertThat(response.getResults().get("sensor-1").get("humidity"))
            .isEqualTo(40.0);
    }

    @Test
    @DisplayName("queryMetrics - returns max correctly")
    void queryMetrics_max() {
        LocalDateTime from = now.minusDays(1);

        List<SensorMetric> data = List.of(
            metric("sensor-1", "wind_speed", 5.0, from.plusHours(1)),
            metric("sensor-1", "wind_speed", 25.0, from.plusHours(2))
        );

        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1"));
        when(repository.findBySensorsAndMetricsAndDateRange(
            anyList(), anyList(), any(), any())).thenReturn(data);

        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of("sensor-1"))
            .metricNames(List.of("wind_speed"))
            .statistic("max")
            .from(from).to(now)
            .build();

        QueryResponse response = service.queryMetrics(req);
        assertThat(response.getResults().get("sensor-1").get("wind_speed"))
            .isEqualTo(25.0);
    }

    @Test
    @DisplayName("queryMetrics - throws when date range exceeds 31 days")
    void queryMetrics_dateRangeTooLarge_throws() {
        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of("sensor-1"))
            .metricNames(List.of("temperature"))
            .statistic("average")
            .from(now.minusDays(45))
            .to(now)
            .build();

        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1"));

        assertThatThrownBy(() -> service.queryMetrics(req))
            .isInstanceOf(InvalidQueryException.class)
            .hasMessageContaining("Date range cannot exceed 31 days");
    }

    @Test
    @DisplayName("queryMetrics - throws when from is after to")
    void queryMetrics_fromAfterTo_throws() {
        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of("sensor-1"))
            .metricNames(List.of("temperature"))
            .statistic("average")
            .from(now)
            .to(now.minusDays(1))
            .build();

        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1"));

        assertThatThrownBy(() -> service.queryMetrics(req))
            .isInstanceOf(InvalidQueryException.class)
            .hasMessageContaining("'from' date must be before 'to' date");
    }

    @Test
    @DisplayName("queryMetrics - queries all sensors when sensorIds is empty")
    void queryMetrics_emptySensorIds_queriesAll() {
        LocalDateTime from = now.minusDays(1);
        when(repository.findAllSensorIds()).thenReturn(List.of("sensor-1", "sensor-2"));
        when(repository.findBySensorsAndMetricsAndDateRange(
            anyList(), anyList(), any(), any())).thenReturn(List.of());

        QueryRequest req = QueryRequest.builder()
            .sensorIds(List.of())
            .metricNames(List.of("temperature"))
            .statistic("average")
            .from(from).to(now)
            .build();

        QueryResponse response = service.queryMetrics(req);
        assertThat(response.getSensorIds()).containsExactly("sensor-1", "sensor-2");
    }

    // ── helper ────────────────────────────────────────────────
    private SensorMetric metric(String sensorId, String metricName,
                                 double value, LocalDateTime ts) {
        return SensorMetric.builder()
            .sensorId(sensorId).metricName(metricName)
            .value(value).timestamp(ts).build();
    }
}
