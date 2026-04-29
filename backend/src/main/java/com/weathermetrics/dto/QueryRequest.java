package com.weathermetrics.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ── Inbound: query request ───────────────────────────────────
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryRequest {

    // null or empty = all sensors
    private List<String> sensorIds;

    @NotEmpty(message = "At least one metric name is required")
    private List<String> metricNames;

    @NotBlank(message = "Statistic is required (min, max, sum, average)")
    @Pattern(regexp = "min|max|sum|average",
             message = "Statistic must be one of: min, max, sum, average")
    private String statistic;

    // Optional date range — if null, latest day is used
    private LocalDateTime from;
    private LocalDateTime to;
}
