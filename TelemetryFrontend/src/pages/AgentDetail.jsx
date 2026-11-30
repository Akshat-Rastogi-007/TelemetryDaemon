import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api'
import usePolling from '../usePolling'
import {
  formatBytes,
  formatDateTime,
  formatNumber,
  formatPercent,
  formatRate,
  metricValue,
  pickMetric,
  relativeTime,
} from '../format'
import StatusPill from '../components/StatusPill'
import Gauge from '../components/Gauge'
import MetricChart from '../components/MetricChart'
import PaginatedTable from '../components/PaginatedTable'
import CollectorConfigEditor from '../components/CollectorConfigEditor'
import { Skeleton, SkeletonCard } from '../components/Skeleton'
import ConfirmDialog from '../components/ConfirmDialog'
import { useToast } from '../components/Toast'

const RANGES = [
  { key: '1h', label: '1 hour' },
  { key: '24h', label: '24 hours' },
  { key: '7d', label: '7 days' },
]

const METRIC_POLL_MS = 5000

/** Fetches one history series and keeps it in sync with the selected range. */
function useHistory(agentId, metric, range) {
  const [state, setState] = useState({ data: [], loading: true, error: null })

  useEffect(() => {
    let alive = true
    setState((s) => ({ ...s, loading: true }))

    const load = () =>
      api.history(agentId, metric, range)
        .then((points) => alive && setState({ data: points ?? [], loading: false, error: null }))
        .catch((err) => alive && setState({ data: [], loading: false, error: err }))

    load()
    const timer = setInterval(load, 30000) // history refreshes slower than live metrics
    return () => { alive = false; clearInterval(timer) }
  }, [agentId, metric, range])

  return state
}

function InfoRow({ label, value }) {
  return (
    <div className="info-row">
      <dt>{label}</dt>
      <dd>{value || '—'}</dd>
    </div>
  )
}

function ChartPanel({ title, subtitle, range, onRange, children }) {
  return (
    <section className="card chart-panel">
      <div className="chart-panel-head">
        <div>
          <h2>{title}</h2>
          {subtitle && <span className="muted small">{subtitle}</span>}
        </div>
        <div className="segmented segmented-sm">
          {RANGES.map((r) => (
            <button
              key={r.key}
              className={range === r.key ? 'seg active' : 'seg'}
              onClick={() => onRange(r.key)}
            >
              {r.key}
            </button>
          ))}
        </div>
      </div>
      {children}
    </section>
  )
}

export default function AgentDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const toast = useToast()

  const agent = usePolling(() => api.agent(id), METRIC_POLL_MS, [id])
  const telemetry = usePolling(() => api.latest(id), METRIC_POLL_MS, [id])

  const [range, setRange] = useState('1h')
  const [pendingDelete, setPendingDelete] = useState(false)
  const [deleting, setDeleting] = useState(false)

  const cpu = useHistory(id, 'cpu.usage', range)
  const mem = useHistory(id, 'used.memory.percentage', range)
  const netRx = useHistory(id, 'network.receive.throughput', range)
  const netTx = useHistory(id, 'network.transmit.throughput', range)

  const a = agent.data
  const t = telemetry.data
  const mv = (name) => metricValue(t, name)

  const cpuUsage = mv('cpu.usage')
  const memPct = mv('used.memory.percentage')
  const memUsed = mv('used.memory')
  const memTotal = mv('total.memory')
  const diskTotal = pickMetric(t, 'disk', 'disk.total')
  const diskUsed = pickMetric(t, 'disk', 'disk.used')
  const diskPct = diskTotal ? (diskUsed / diskTotal) * 100 : null
  const netRecv = mv('network.receive.throughput')
  const netSent = mv('network.transmit.throughput')
  const hasNetwork = netRecv != null || netSent != null

  const noTelemetry = telemetry.error && !telemetry.loading
  const hasMetrics = t != null

  // Flattened rows for the paginated metrics table.
  const metricRows = useMemo(() => {
    if (!t?.collectors) return []
    return t.collectors.flatMap((c) =>
      c.metrics.map((m) => ({
        key: `${c.collectorId}-${m.name}-${m.timestamp}`,
        collectorId: c.collectorId,
        name: m.name,
        value: m.value,
        unit: m.unit,
        timestamp: m.timestamp,
      }))
    )
  }, [t])

  // One row per mounted filesystem, matched by the "disk" attribute the agent emits.
  const diskCollector = t?.collectors?.find((c) => c.collectorId === 'disk')
  const diskFilesystems = (() => {
    if (!diskCollector) return []
    const byMount = {}
    for (const m of diskCollector.metrics) {
      const mount = m.attributes?.disk
      if (!mount) continue
      byMount[mount] = byMount[mount] ?? {}
      if (m.name === 'disk.total') byMount[mount].total = m.value
      if (m.name === 'disk.used') byMount[mount].used = m.value
    }
    return Object.entries(byMount)
      .filter(([, v]) => v.total > 0)
      .map(([mount, v]) => ({ mount, total: v.total, used: v.used ?? 0, pct: ((v.used ?? 0) / v.total) * 100 }))
      .sort((a, b) => a.mount.localeCompare(b.mount))
  })()

  async function remove() {
    setDeleting(true)
    try {
      await api.deleteAgent(id)
      toast.success('Agent removed.')
      navigate('/agents')
    } catch (err) {
      toast.error(err.message)
      setDeleting(false)
    }
  }

  if (agent.loading) {
    return (
      <>
        <Skeleton width={140} height={12} />
        <div style={{ height: 20 }} />
        <div className="kpi-grid">
          <SkeletonCard /><SkeletonCard /><SkeletonCard /><SkeletonCard />
        </div>
      </>
    )
  }

  if (agent.error) {
    return (
      <>
        <Link to="/agents" className="back-link">← Agents</Link>
        <div className="alert alert-error">
          {agent.error.status === 404 ? 'This agent does not exist or is not yours.' : agent.error.message}
        </div>
      </>
    )
  }

  return (
    <>
      <Link to="/agents" className="back-link">← Agents</Link>

      <div className="page-head detail-head">
        <div>
          <div className="detail-title">
            <h1>{a?.deviceName || id}</h1>
            <StatusPill status={a?.status} />
          </div>
          <div className="mono small muted">{id}</div>
        </div>
        <div className="detail-actions">
          <span className="muted small">Updated {relativeTime(t?.timestamp)}</span>
          <button className="btn btn-ghost btn-sm" onClick={() => setPendingDelete(true)}>Remove agent</button>
        </div>
      </div>

      {noTelemetry ? (
        <div className="alert alert-warn">
          No telemetry yet. Make sure the agent is running and able to reach this server.
        </div>
      ) : null}

      {/* Live KPIs */}
      <section className="kpi-grid">
        <div className="card kpi-card">
          <span className="kpi-label">CPU utilisation</span>
          <span className="kpi-value">{cpuUsage == null ? '—' : formatPercent(cpuUsage)}</span>
          <Gauge label="Load" value={cpuUsage} detail={`${formatNumber(mv('load.average'))} load · ${formatNumber(mv('logical.processors'))} cores`} />
        </div>

        <div className="card kpi-card">
          <span className="kpi-label">Memory</span>
          <span className="kpi-value">{memPct == null ? '—' : formatPercent(memPct)}</span>
          <Gauge
            label="Used"
            value={memPct}
            detail={memTotal ? `${formatBytes(memUsed)} of ${formatBytes(memTotal)}` : '—'}
          />
        </div>

        <div className="card kpi-card">
          <span className="kpi-label">Disk</span>
          <span className="kpi-value">{diskPct == null ? '—' : formatPercent(diskPct)}</span>
          <Gauge
            label="Used"
            value={diskPct}
            detail={diskTotal ? `${formatBytes(diskUsed)} of ${formatBytes(diskTotal)}` : '—'}
          />
        </div>

        <div className="card kpi-card">
          <span className="kpi-label">Network</span>
          <span className="kpi-value net-value">
            {hasNetwork ? formatRate(netRecv) : '—'}
          </span>
          <div className="net-split">
            <span className="net-pill"><span className="dot dot-rx" /> RX {hasNetwork ? formatRate(netRecv) : '—'}</span>
            <span className="net-pill"><span className="dot dot-tx" /> TX {hasNetwork ? formatRate(netSent) : '—'}</span>
          </div>
        </div>
      </section>

      {/* Charts */}
      <section className="charts-grid">
        <ChartPanel title="CPU utilisation" subtitle="Percent over time" range={range} onRange={setRange}>
          {cpu.loading && cpu.data.length === 0 ? (
            <Skeleton width="100%" height={220} />
          ) : (
            <MetricChart data={cpu.data} unit="%" domain={[0, 100]} color="var(--accent)" />
          )}
        </ChartPanel>

        <ChartPanel title="Memory utilisation" subtitle="Percent over time" range={range} onRange={setRange}>
          {mem.loading && mem.data.length === 0 ? (
            <Skeleton width="100%" height={220} />
          ) : (
            <MetricChart data={mem.data} unit="%" domain={[0, 100]} color="var(--chart-blue)" />
          )}
        </ChartPanel>

        {hasNetwork || netRx.data.length > 0 || netTx.data.length > 0 ? (
          <ChartPanel title="Network throughput" subtitle="Received and transmitted" range={range} onRange={setRange}>
            <MetricChart
              data={netRx.data}
              unit="/s"
              color="var(--chart-teal)"
              valueFormatter={(v) => formatRate(v)}
              emptyLabel="No network samples"
            />
            <MetricChart
              data={netTx.data}
              unit="/s"
              color="var(--chart-violet)"
              valueFormatter={(v) => formatRate(v)}
              emptyLabel="No network samples"
            />
          </ChartPanel>
        ) : null}
      </section>

      {/* Configuration + system info side by side */}
      <section className="detail-grid">
        <CollectorConfigEditor agent={a} onSaved={agent.refresh} />

        <div className="card">
          <h2>System information</h2>
          <dl className="info-list">
            <InfoRow label="Hostname" value={a?.deviceName} />
            <InfoRow label="Operating system" value={a?.operatingSystem} />
            <InfoRow label="Architecture" value={a?.architecture} />
            <InfoRow label="Java" value={a?.javaVersion} />
            <InfoRow label="Agent version" value={a?.version} />
            <InfoRow label="Installation ID" value={<span className="mono small">{a?.installationId}</span>} />
            <InfoRow label="Agent ID" value={<span className="mono small">{a?.agentId}</span>} />
          </dl>

          <h2 style={{ marginTop: 20 }}>Connectivity</h2>
          <dl className="info-list">
            <InfoRow label="Status" value={<StatusPill status={a?.status} />} />
            <InfoRow label="Last heartbeat" value={`${relativeTime(a?.lastHeartBeat)} · ${formatDateTime(a?.lastHeartBeat)}`} />
            <InfoRow label="Last telemetry" value={`${relativeTime(a?.lastSeenAt)} · ${formatDateTime(a?.lastSeenAt)}`} />
            <InfoRow label="Registered" value={formatDateTime(a?.registeredAt)} />
          </dl>
        </div>
      </section>

      {/* Filesystems */}
      {diskFilesystems.length > 0 && (
        <section className="card table-card">
          <div className="section-head">
            <h2>Filesystems</h2>
            <span className="muted small">{diskFilesystems.length} mounted</span>
          </div>
          <PaginatedTable
            rows={diskFilesystems}
            rowsPerPage={5}
            pageSizeOptions={[5, 10, 25]}
            columns={[
              { key: 'mount', label: 'Mount', className: 'mono', render: (fs) => fs.mount },
              { key: 'used', label: 'Used', render: (fs) => formatBytes(fs.used) },
              { key: 'total', label: 'Total', className: 'muted', render: (fs) => formatBytes(fs.total) },
              {
                key: 'pct',
                label: 'Utilisation',
                render: (fs) => (
                  <div className="inline-gauge">
                    <div className="gauge-track">
                      <div
                        className={`gauge-fill ${fs.pct >= 85 ? 'gauge-fill-critical' : fs.pct >= 65 ? 'gauge-fill-warn' : 'gauge-fill-ok'}`}
                        style={{ width: `${Math.min(100, fs.pct)}%` }}
                      />
                    </div>
                    <span className="mono small">{fs.pct.toFixed(0)}%</span>
                  </div>
                ),
              },
            ]}
          />
        </section>
      )}

      {/* Raw metrics */}
      {hasMetrics && (
        <section className="card table-card">
          <div className="section-head">
            <h2>Latest metrics</h2>
            <span className="muted small">{metricRows.length} metrics from {t.collectors.length} collector(s)</span>
          </div>
          <PaginatedTable
            rows={metricRows}
            rowsPerPage={8}
            columns={[
              { key: 'collector', label: 'Collector', className: 'muted', render: (r) => r.collectorId },
              { key: 'name', label: 'Metric', className: 'mono', render: (r) => r.name },
              { key: 'value', label: 'Value', render: (r) => renderMetric(r) },
              { key: 'ts', label: 'Timestamp', className: 'muted small', render: (r) => formatDateTime(r.timestamp) },
            ]}
          />
        </section>
      )}

      <ConfirmDialog
        open={pendingDelete}
        title="Remove agent?"
        description={`${a?.deviceName || id} will stop reporting and its telemetry will no longer be reachable. The agent must be registered again to reconnect.`}
        confirmLabel="Remove agent"
        busy={deleting}
        onConfirm={remove}
        onCancel={() => setPendingDelete(false)}
      />
    </>
  )
}

function renderMetric(m) {
  if (m.unit === 'PERCENT') return formatPercent(m.value)
  if (m.unit === 'BYTES_PER_SECOND') return formatRate(m.value)
  if (m.unit === 'BYTE') return formatBytes(m.value)
  return formatNumber(m.value)
}
