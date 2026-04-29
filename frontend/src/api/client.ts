import axios from 'axios';
import { MetricRequest, QueryRequest, QueryResponse, SensorMetric } from '../types';

const api = axios.create({
  baseURL: '/api/v1',
  headers: { 'Content-Type': 'application/json' },
});

export const recordMetric = (data: MetricRequest): Promise<SensorMetric> =>
  api.post('/metrics', data).then(r => r.data);

export const queryMetrics = (data: QueryRequest): Promise<QueryResponse> =>
  api.post('/metrics/query', data).then(r => r.data);

export const getSensors = (): Promise<string[]> =>
  api.get('/sensors').then(r => r.data);

export const getMetricNames = (): Promise<string[]> =>
  api.get('/metrics/names').then(r => r.data);
