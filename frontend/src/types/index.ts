// ── API Types ─────────────────────────────────────────────────

export interface MetricRequest {
  sensorId: string;
  metricName: string;
  value: number;
  timestamp?: string; // ISO string, optional
}

export interface QueryRequest {
  sensorIds: string[];       // empty = all sensors
  metricNames: string[];
  statistic: 'min' | 'max' | 'sum' | 'average';
  from?: string;             // ISO datetime string
  to?: string;
}

export interface QueryResponse {
  sensorIds: string[];
  metricNames: string[];
  statistic: string;
  from: string;
  to: string;
  results: Record<string, Record<string, number | null>>;
}

export interface SensorMetric {
  id: number;
  sensorId: string;
  metricName: string;
  value: number;
  timestamp: string;
}

export type Statistic = 'min' | 'max' | 'sum' | 'average';
