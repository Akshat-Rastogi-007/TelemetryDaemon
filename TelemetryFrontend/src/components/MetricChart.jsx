import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'

function formatClock(value) {
  const d = new Date(value)
  return Number.isNaN(d.getTime())
    ? ''
    : d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}

/**
 * Time-series area chart. `data` is [{ timestamp, value }] from the history API.
 * The y-axis domain is configurable so percentages pin to 0-100 while byte
 * rates auto-scale.
 */
export default function MetricChart({
  data = [],
  color = 'var(--accent)',
  unit = '',
  domain,
  height = 220,
  valueFormatter,
  emptyLabel = 'No samples in this range',
}) {
  const safe = (data ?? []).filter((p) => p && Number.isFinite(p.value))

  if (safe.length === 0) {
    return (
      <div className="chart-empty" style={{ height }}>
        <span className="muted small">{emptyLabel}</span>
      </div>
    )
  }

  const gradientId = `grad-${color.replace(/[^a-z0-9]/gi, '')}`
  const format = valueFormatter ?? ((v) => `${v.toFixed(1)}${unit}`)

  return (
    <ResponsiveContainer width="100%" height={height}>
      <AreaChart data={safe} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
        <defs>
          <linearGradient id={gradientId} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity={0.35} />
            <stop offset="100%" stopColor={color} stopOpacity={0} />
          </linearGradient>
        </defs>
        <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" vertical={false} />
        <XAxis
          dataKey="timestamp"
          tickFormatter={formatClock}
          stroke="var(--muted)"
          tick={{ fontSize: 11 }}
          minTickGap={36}
          tickLine={false}
          axisLine={false}
        />
        <YAxis
          domain={domain ?? ['auto', 'auto']}
          stroke="var(--muted)"
          tick={{ fontSize: 11 }}
          width={52}
          tickLine={false}
          axisLine={false}
          tickFormatter={(v) => (valueFormatter ? valueFormatter(v) : `${v.toFixed(0)}${unit}`)}
        />
        <Tooltip
          contentStyle={{
            background: 'var(--surface-2)',
            border: '1px solid var(--border)',
            borderRadius: 8,
            fontSize: 12,
          }}
          labelFormatter={(v) => new Date(v).toLocaleString()}
          formatter={(v) => [format(v), 'value']}
        />
        <Area
          type="monotone"
          dataKey="value"
          stroke={color}
          strokeWidth={2}
          fill={`url(#${gradientId})`}
          isAnimationActive={false}
          dot={false}
        />
      </AreaChart>
    </ResponsiveContainer>
  )
}
