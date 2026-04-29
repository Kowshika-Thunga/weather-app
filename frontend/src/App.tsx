import { useState, useEffect, useCallback } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid,
  Tooltip, Legend, ResponsiveContainer, Cell
} from 'recharts';
import { recordMetric, queryMetrics, getSensors, getMetricNames } from './api/client';
import { QueryRequest, QueryResponse, Statistic } from './types';

// ── Colour palette ─────────────────────────────────────────────
const COLORS = ['#2A6496', '#00b37a', '#d4820a', '#c0392b', '#7b4fa6', '#1a7a4a'];

const METRIC_UNITS: Record<string, string> = {
  temperature: '°C',
  humidity: '%',
  wind_speed: 'km/h',
  pressure: 'hPa',
};

function fmt(v: number | null | undefined): string {
  if (v === null || v === undefined) return 'N/A';
  return v.toFixed(2);
}

// ── Sub-components ─────────────────────────────────────────────

function StatCard({ label, value, unit, color }: {
  label: string; value: string; unit: string; color: string;
}) {
  return (
    <div style={{
      background: '#fff', border: '1px solid #e0e8f0',
      borderRadius: 12, padding: '16px 20px',
      borderTop: `3px solid ${color}`,
    }}>
      <div style={{ fontSize: 11, fontWeight: 600, color: '#8892a4',
        textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 8 }}>
        {label}
      </div>
      <div style={{ fontSize: 26, fontWeight: 600, color: '#1A3C5E' }}>
        {value} <span style={{ fontSize: 14, color: '#8892a4' }}>{unit}</span>
      </div>
    </div>
  );
}

function Badge({ text, color }: { text: string; color: string }) {
  return (
    <span style={{
      display: 'inline-block', padding: '3px 10px',
      background: `${color}18`, color,
      borderRadius: 99, fontSize: 12, fontWeight: 500,
      border: `1px solid ${color}40`, marginRight: 6,
    }}>{text}</span>
  );
}

// ── Main App ───────────────────────────────────────────────────
export default function App() {
  // Available options (loaded from API)
  const [allSensors, setAllSensors]   = useState<string[]>([]);
  const [allMetrics, setAllMetrics]   = useState<string[]>([]);

  // Query form state
  const [selSensors,  setSelSensors]  = useState<string[]>([]);
  const [selMetrics,  setSelMetrics]  = useState<string[]>([]);
  const [statistic,   setStatistic]   = useState<Statistic>('average');
  const [datePreset,  setDatePreset]  = useState<string>('7d');
  const [customFrom,  setCustomFrom]  = useState('');
  const [customTo,    setCustomTo]    = useState('');

  // Record metric form state
  const [recSensor,   setRecSensor]   = useState('');
  const [recMetric,   setRecMetric]   = useState('');
  const [recValue,    setRecValue]    = useState('');
  const [recMsg,      setRecMsg]      = useState<{text:string,ok:boolean}|null>(null);

  // Query results
  const [result,      setResult]      = useState<QueryResponse | null>(null);
  const [loading,     setLoading]     = useState(false);
  const [error,       setError]       = useState<string | null>(null);

  // Active tab
  const [tab, setTab] = useState<'query' | 'record'>('query');

  // Load sensor & metric lists on mount
  useEffect(() => {
    getSensors().then(s => { setAllSensors(s); setSelSensors(s); });
    getMetricNames().then(m => { setAllMetrics(m); setSelMetrics([m[0]] || []); });
  }, []);

  // Toggle a sensor in the selection
  const toggleSensor = (s: string) =>
    setSelSensors(prev => prev.includes(s) ? prev.filter(x => x !== s) : [...prev, s]);

  // Toggle a metric in the selection
  const toggleMetric = (m: string) =>
    setSelMetrics(prev => prev.includes(m) ? prev.filter(x => x !== m) : [...prev, m]);

  // Build date range from preset
  const buildDateRange = () => {
    if (datePreset === 'custom') {
      return { from: customFrom || undefined, to: customTo || undefined };
    }
    const to = new Date();
    const from = new Date();
    if (datePreset === '1d')  from.setDate(from.getDate() - 1);
    if (datePreset === '7d')  from.setDate(from.getDate() - 7);
    if (datePreset === '30d') from.setDate(from.getDate() - 30);
    return {
      from: from.toISOString().slice(0, 19),
      to:   to.toISOString().slice(0, 19),
    };
  };

  // Run query
  const handleQuery = useCallback(async () => {
    if (selMetrics.length === 0) {
      setError('Please select at least one metric.');
      return;
    }
    setLoading(true);
    setError(null);
    setResult(null);
    const { from, to } = buildDateRange();
    const req: QueryRequest = {
      sensorIds:   selSensors,
      metricNames: selMetrics,
      statistic,
      from, to,
    };
    try {
      const res = await queryMetrics(req);
      setResult(res);
    } catch (e: any) {
      setError(e.response?.data?.message || 'Query failed. Is the backend running?');
    } finally {
      setLoading(false);
    }
  }, [selSensors, selMetrics, statistic, datePreset, customFrom, customTo]);

  // Record a metric
  const handleRecord = async () => {
    if (!recSensor || !recMetric || !recValue) {
      setRecMsg({ text: 'All fields are required.', ok: false });
      return;
    }
    try {
      await recordMetric({
        sensorId: recSensor,
        metricName: recMetric,
        value: parseFloat(recValue),
      });
      setRecMsg({ text: `Recorded ${recMetric} = ${recValue} for ${recSensor}`, ok: true });
      setRecValue('');
      // Refresh sensor/metric lists
      getSensors().then(setAllSensors);
      getMetricNames().then(setAllMetrics);
    } catch (e: any) {
      setRecMsg({ text: e.response?.data?.message || 'Failed to record metric.', ok: false });
    }
  };

  // Build chart data from results
  const chartData = result
    ? result.sensorIds.map(sensorId => {
        const row: Record<string, any> = { name: sensorId };
        result.metricNames.forEach(m => {
          row[m] = result.results[sensorId]?.[m] ?? null;
        });
        return row;
      })
    : [];

  // ── Render ────────────────────────────────────────────────────
  return (
    <div style={{ fontFamily: "'Segoe UI', system-ui, sans-serif",
      minHeight: '100vh', background: '#f0f4f8' }}>

      {/* Header */}
      <div style={{ background: '#1A3C5E', color: '#fff',
        padding: '0 32px', display: 'flex', alignItems: 'center',
        justifyContent: 'space-between', height: 60 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <span style={{ fontSize: 22 }}>🌤</span>
          <div>
            <span style={{ fontSize: 18, fontWeight: 700, letterSpacing: '-0.02em' }}>
              Weather Metrics
            </span>
            <span style={{ fontSize: 12, color: '#7ab3d8', marginLeft: 12 }}>
              Sensor Dashboard
            </span>
          </div>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          {allSensors.map((s, i) => (
            <Badge key={s} text={s} color={COLORS[i % COLORS.length]} />
          ))}
        </div>
      </div>

      <div style={{ maxWidth: 1100, margin: '0 auto', padding: '24px 20px' }}>

        {/* Tabs */}
        <div style={{ display: 'flex', gap: 4, marginBottom: 24,
          background: '#fff', borderRadius: 10, padding: 4,
          border: '1px solid #e0e8f0', width: 'fit-content' }}>
          {(['query', 'record'] as const).map(t => (
            <button key={t} onClick={() => setTab(t)} style={{
              padding: '8px 24px', borderRadius: 8, border: 'none',
              background: tab === t ? '#1A3C5E' : 'transparent',
              color: tab === t ? '#fff' : '#5a6a7a',
              fontWeight: tab === t ? 600 : 400,
              fontSize: 14, cursor: 'pointer', textTransform: 'capitalize',
            }}>
              {t === 'query' ? '🔍 Query Metrics' : '➕ Record Metric'}
            </button>
          ))}
        </div>

        {/* ── QUERY TAB ─────────────────────────────────────── */}
        {tab === 'query' && (
          <div style={{ display: 'grid', gridTemplateColumns: '300px 1fr', gap: 20 }}>

            {/* Query form */}
            <div style={{ background: '#fff', borderRadius: 12,
              border: '1px solid #e0e8f0', padding: 20 }}>

              <div style={{ fontSize: 13, fontWeight: 600, color: '#1A3C5E',
                marginBottom: 16, paddingBottom: 8, borderBottom: '1px solid #f0f4f8' }}>
                Query Options
              </div>

              {/* Sensors */}
              <div style={{ marginBottom: 16 }}>
                <label style={labelStyle}>Sensors</label>
                <div style={{ fontSize: 11, color: '#8892a4', marginBottom: 6 }}>
                  Leave all selected = all sensors
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  {allSensors.map((s, i) => (
                    <button key={s} onClick={() => toggleSensor(s)} style={{
                      padding: '4px 12px', borderRadius: 99,
                      border: `1px solid ${selSensors.includes(s) ? COLORS[i % COLORS.length] : '#d0d8e4'}`,
                      background: selSensors.includes(s) ? `${COLORS[i % COLORS.length]}18` : '#fff',
                      color: selSensors.includes(s) ? COLORS[i % COLORS.length] : '#8892a4',
                      fontSize: 12, cursor: 'pointer', fontWeight: 500,
                    }}>{s}</button>
                  ))}
                </div>
              </div>

              {/* Metrics */}
              <div style={{ marginBottom: 16 }}>
                <label style={labelStyle}>Metrics</label>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  {allMetrics.map(m => (
                    <button key={m} onClick={() => toggleMetric(m)} style={{
                      padding: '4px 12px', borderRadius: 99,
                      border: `1px solid ${selMetrics.includes(m) ? '#2A6496' : '#d0d8e4'}`,
                      background: selMetrics.includes(m) ? '#2A649618' : '#fff',
                      color: selMetrics.includes(m) ? '#2A6496' : '#8892a4',
                      fontSize: 12, cursor: 'pointer', fontWeight: 500,
                      textTransform: 'capitalize',
                    }}>{m}</button>
                  ))}
                </div>
              </div>

              {/* Statistic */}
              <div style={{ marginBottom: 16 }}>
                <label style={labelStyle}>Statistic</label>
                <select value={statistic} onChange={e => setStatistic(e.target.value as Statistic)}
                  style={selectStyle}>
                  {(['average', 'min', 'max', 'sum'] as Statistic[]).map(s => (
                    <option key={s} value={s}>{s.charAt(0).toUpperCase() + s.slice(1)}</option>
                  ))}
                </select>
              </div>

              {/* Date range */}
              <div style={{ marginBottom: 20 }}>
                <label style={labelStyle}>Date Range</label>
                <select value={datePreset} onChange={e => setDatePreset(e.target.value)}
                  style={selectStyle}>
                  <option value="1d">Last 24 hours</option>
                  <option value="7d">Last 7 days</option>
                  <option value="30d">Last 30 days</option>
                  <option value="custom">Custom range</option>
                </select>
                {datePreset === 'custom' && (
                  <div style={{ marginTop: 8, display: 'flex', flexDirection: 'column', gap: 6 }}>
                    <input type="datetime-local" value={customFrom}
                      onChange={e => setCustomFrom(e.target.value)} style={inputStyle} />
                    <input type="datetime-local" value={customTo}
                      onChange={e => setCustomTo(e.target.value)} style={inputStyle} />
                  </div>
                )}
              </div>

              <button onClick={handleQuery} disabled={loading} style={{
                width: '100%', padding: '11px', borderRadius: 10, border: 'none',
                background: loading ? '#8892a4' : '#1A3C5E',
                color: '#fff', fontSize: 14, fontWeight: 600, cursor: loading ? 'not-allowed' : 'pointer',
              }}>
                {loading ? 'Querying...' : '🔍 Run Query'}
              </button>

              {error && (
                <div style={{ marginTop: 12, padding: '10px 12px', background: '#fff0f0',
                  border: '1px solid #ffcccc', borderRadius: 8, fontSize: 12, color: '#c0392b' }}>
                  {error}
                </div>
              )}
            </div>

            {/* Results panel */}
            <div>
              {!result && !loading && (
                <div style={{ background: '#fff', borderRadius: 12, border: '1px solid #e0e8f0',
                  padding: 40, textAlign: 'center', color: '#8892a4' }}>
                  <div style={{ fontSize: 40, marginBottom: 12 }}>🌡️</div>
                  <div style={{ fontSize: 14 }}>
                    Configure your query and click Run Query to see results.
                  </div>
                </div>
              )}

              {result && (
                <>
                  {/* Stat cards */}
                  <div style={{ display: 'grid',
                    gridTemplateColumns: `repeat(${Math.min(result.metricNames.length * result.sensorIds.length, 4)}, 1fr)`,
                    gap: 12, marginBottom: 20 }}>
                    {result.sensorIds.map((sensorId, si) =>
                      result.metricNames.map((metric, mi) => {
                        const val = result.results[sensorId]?.[metric];
                        const unit = METRIC_UNITS[metric] || '';
                        return (
                          <StatCard
                            key={`${sensorId}-${metric}`}
                            label={`${sensorId} · ${metric}`}
                            value={fmt(val)}
                            unit={unit}
                            color={COLORS[(si * result.metricNames.length + mi) % COLORS.length]}
                          />
                        );
                      })
                    )}
                  </div>

                  {/* Bar chart */}
                  <div style={{ background: '#fff', borderRadius: 12,
                    border: '1px solid #e0e8f0', padding: 20 }}>
                    <div style={{ fontSize: 13, fontWeight: 600, color: '#1A3C5E',
                      marginBottom: 16, display: 'flex', justifyContent: 'space-between' }}>
                      <span>
                        {result.statistic.charAt(0).toUpperCase() + result.statistic.slice(1)} values by sensor
                      </span>
                      <span style={{ fontSize: 11, color: '#8892a4', fontWeight: 400 }}>
                        {new Date(result.from).toLocaleDateString()} – {new Date(result.to).toLocaleDateString()}
                      </span>
                    </div>
                    <ResponsiveContainer width="100%" height={280}>
                      <BarChart data={chartData} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
                        <CartesianGrid strokeDasharray="3 3" stroke="#f0f4f8" />
                        <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#8892a4' }} />
                        <YAxis tick={{ fontSize: 11, fill: '#8892a4' }} />
                        <Tooltip
                          contentStyle={{ borderRadius: 8, border: '1px solid #e0e8f0', fontSize: 12 }}
                          formatter={(value: any, name: string) =>
                            [value !== null ? `${Number(value).toFixed(2)} ${METRIC_UNITS[name] || ''}` : 'N/A', name]}
                        />
                        <Legend wrapperStyle={{ fontSize: 12 }} />
                        {result.metricNames.map((metric, i) => (
                          <Bar key={metric} dataKey={metric} fill={COLORS[i % COLORS.length]}
                            radius={[4, 4, 0, 0]} />
                        ))}
                      </BarChart>
                    </ResponsiveContainer>
                  </div>

                  {/* Raw results table */}
                  <div style={{ background: '#fff', borderRadius: 12,
                    border: '1px solid #e0e8f0', padding: 20, marginTop: 16 }}>
                    <div style={{ fontSize: 13, fontWeight: 600, color: '#1A3C5E', marginBottom: 12 }}>
                      Results Table
                    </div>
                    <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
                      <thead>
                        <tr style={{ background: '#f0f4f8' }}>
                          <th style={thStyle}>Sensor</th>
                          {result.metricNames.map(m => (
                            <th key={m} style={thStyle}>
                              {m} {METRIC_UNITS[m] ? `(${METRIC_UNITS[m]})` : ''}
                            </th>
                          ))}
                        </tr>
                      </thead>
                      <tbody>
                        {result.sensorIds.map((sensorId, si) => (
                          <tr key={sensorId}
                            style={{ background: si % 2 === 0 ? '#fff' : '#fafbfc' }}>
                            <td style={{ ...tdStyle, fontWeight: 600, color: COLORS[si % COLORS.length] }}>
                              {sensorId}
                            </td>
                            {result.metricNames.map(m => (
                              <td key={m} style={{ ...tdStyle, fontFamily: 'monospace' }}>
                                {fmt(result.results[sensorId]?.[m])}
                              </td>
                            ))}
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </div>
          </div>
        )}

        {/* ── RECORD TAB ────────────────────────────────────── */}
        {tab === 'record' && (
          <div style={{ maxWidth: 480 }}>
            <div style={{ background: '#fff', borderRadius: 12,
              border: '1px solid #e0e8f0', padding: 24 }}>
              <div style={{ fontSize: 14, fontWeight: 600, color: '#1A3C5E',
                marginBottom: 20, paddingBottom: 10, borderBottom: '1px solid #f0f4f8' }}>
                Record a New Metric Reading
              </div>

              <div style={{ marginBottom: 14 }}>
                <label style={labelStyle}>Sensor ID</label>
                <input value={recSensor} onChange={e => setRecSensor(e.target.value)}
                  placeholder="e.g. sensor-1" style={inputStyle} list="sensor-list" />
                <datalist id="sensor-list">
                  {allSensors.map(s => <option key={s} value={s} />)}
                </datalist>
              </div>

              <div style={{ marginBottom: 14 }}>
                <label style={labelStyle}>Metric Name</label>
                <input value={recMetric} onChange={e => setRecMetric(e.target.value)}
                  placeholder="e.g. temperature" style={inputStyle} list="metric-list" />
                <datalist id="metric-list">
                  {allMetrics.map(m => <option key={m} value={m} />)}
                </datalist>
              </div>

              <div style={{ marginBottom: 20 }}>
                <label style={labelStyle}>Value</label>
                <input type="number" value={recValue}
                  onChange={e => setRecValue(e.target.value)}
                  placeholder="e.g. 22.5" style={inputStyle} step="0.01" />
              </div>

              <button onClick={handleRecord} style={{
                width: '100%', padding: '11px', borderRadius: 10, border: 'none',
                background: '#1A3C5E', color: '#fff',
                fontSize: 14, fontWeight: 600, cursor: 'pointer',
              }}>
                ➕ Record Metric
              </button>

              {recMsg && (
                <div style={{
                  marginTop: 12, padding: '10px 12px', borderRadius: 8, fontSize: 12,
                  background: recMsg.ok ? '#f0fff8' : '#fff0f0',
                  border: `1px solid ${recMsg.ok ? '#00b37a40' : '#ffcccc'}`,
                  color: recMsg.ok ? '#00804d' : '#c0392b',
                }}>
                  {recMsg.ok ? '✓ ' : '✗ '}{recMsg.text}
                </div>
              )}
            </div>

            {/* API reference card */}
            <div style={{ background: '#fff', borderRadius: 12,
              border: '1px solid #e0e8f0', padding: 20, marginTop: 16 }}>
              <div style={{ fontSize: 13, fontWeight: 600, color: '#1A3C5E', marginBottom: 12 }}>
                API Reference
              </div>
              {[
                { method: 'POST', path: '/api/v1/metrics', desc: 'Record a new metric reading' },
                { method: 'POST', path: '/api/v1/metrics/query', desc: 'Query with aggregation' },
                { method: 'GET',  path: '/api/v1/sensors', desc: 'List all sensor IDs' },
                { method: 'GET',  path: '/api/v1/metrics/names', desc: 'List all metric names' },
                { method: 'GET',  path: '/api/v1/health', desc: 'Health check' },
              ].map(e => (
                <div key={e.path} style={{ display: 'flex', gap: 10, alignItems: 'center',
                  padding: '6px 0', borderBottom: '1px solid #f0f4f8', fontSize: 12 }}>
                  <span style={{
                    padding: '2px 8px', borderRadius: 4, fontSize: 10, fontWeight: 700,
                    background: e.method === 'GET' ? '#00b37a18' : '#2A649618',
                    color: e.method === 'GET' ? '#00804d' : '#2A6496',
                  }}>{e.method}</span>
                  <code style={{ color: '#1A3C5E', fontFamily: 'monospace', flex: 1 }}>{e.path}</code>
                  <span style={{ color: '#8892a4' }}>{e.desc}</span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

// ── Shared styles ──────────────────────────────────────────────
const labelStyle: React.CSSProperties = {
  display: 'block', fontSize: 11, fontWeight: 600,
  color: '#5a6a7a', textTransform: 'uppercase',
  letterSpacing: '0.08em', marginBottom: 6,
};
const selectStyle: React.CSSProperties = {
  width: '100%', padding: '8px 10px', borderRadius: 8,
  border: '1px solid #d0d8e4', fontSize: 13, color: '#1A3C5E',
  background: '#fff', outline: 'none',
};
const inputStyle: React.CSSProperties = {
  width: '100%', padding: '8px 10px', borderRadius: 8,
  border: '1px solid #d0d8e4', fontSize: 13, color: '#1A3C5E',
  background: '#fff', outline: 'none', boxSizing: 'border-box',
};
const thStyle: React.CSSProperties = {
  padding: '8px 12px', textAlign: 'left', fontWeight: 600,
  color: '#5a6a7a', fontSize: 11, textTransform: 'uppercase',
  letterSpacing: '0.06em',
};
const tdStyle: React.CSSProperties = {
  padding: '8px 12px', color: '#2c3e50',
  borderBottom: '1px solid #f0f4f8',
};
