package com.weathermetrics.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class QueryResponse {
    private List<String> sensorIds;       // sensors included
    private List<String> metricNames;     // metrics queried
    private String statistic;             // min/max/sum/average
    private LocalDateTime from;
    private LocalDateTime to;
    // sensorId -> metricName -> computed value
    private Map<String, Map<String, Double>> results;
}
