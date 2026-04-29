package com.weathermetrics.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Entity
@Table(name = "sensor_metrics", indexes = {
    @Index(name = "idx_sensor_id", columnList = "sensorId"),
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_metric_name", columnList = "metricName")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SensorMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Sensor ID must not be blank")
    @Size(max = 100, message = "Sensor ID must not exceed 100 characters")
    @Column(nullable = false)
    private String sensorId;

    @NotBlank(message = "Metric name must not be blank")
    @Size(max = 100, message = "Metric name must not exceed 100 characters")
    @Column(nullable = false)
    private String metricName;

    @NotNull(message = "Value must not be null")
    @Column(nullable = false)
    private Double value;

    @NotNull(message = "Timestamp must not be null")
    @Column(nullable = false)
    private LocalDateTime timestamp;
}
