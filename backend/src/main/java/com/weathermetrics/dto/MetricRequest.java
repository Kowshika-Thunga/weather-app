package com.weathermetrics.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ── Inbound: record a new metric reading ─────────────────────
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricRequest {

    @NotBlank(message = "Sensor ID is required")
    private String sensorId;

    @NotBlank(message = "Metric name is required")
    private String metricName;

    @NotNull(message = "Value is required")
    private Double value;

    // If not provided, defaults to now (set in service layer)
    private LocalDateTime timestamp;
}
