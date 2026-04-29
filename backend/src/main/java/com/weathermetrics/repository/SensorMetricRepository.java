package com.weathermetrics.repository;

import com.weathermetrics.model.SensorMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SensorMetricRepository extends JpaRepository<SensorMetric, Long> {

    // Find all metrics for given sensors, metric names, and date range
    @Query("""
        SELECT m FROM SensorMetric m
        WHERE m.sensorId IN :sensorIds
          AND m.metricName IN :metricNames
          AND m.timestamp BETWEEN :from AND :to
        ORDER BY m.timestamp DESC
        """)
    List<SensorMetric> findBySensorsAndMetricsAndDateRange(
        @Param("sensorIds")   List<String> sensorIds,
        @Param("metricNames") List<String> metricNames,
        @Param("from")        LocalDateTime from,
        @Param("to")          LocalDateTime to
    );

    // Find all metrics (all sensors) for given metric names and date range
    @Query("""
        SELECT m FROM SensorMetric m
        WHERE m.metricName IN :metricNames
          AND m.timestamp BETWEEN :from AND :to
        ORDER BY m.timestamp DESC
        """)
    List<SensorMetric> findByMetricsAndDateRange(
        @Param("metricNames") List<String> metricNames,
        @Param("from")        LocalDateTime from,
        @Param("to")          LocalDateTime to
    );

    // Get all distinct sensor IDs
    @Query("SELECT DISTINCT m.sensorId FROM SensorMetric m ORDER BY m.sensorId")
    List<String> findAllSensorIds();

    // Get all distinct metric names
    @Query("SELECT DISTINCT m.metricName FROM SensorMetric m ORDER BY m.metricName")
    List<String> findAllMetricNames();

    // Get latest timestamp in the database
    @Query("SELECT MAX(m.timestamp) FROM SensorMetric m")
    LocalDateTime findLatestTimestamp();
}
