import { formatPercent } from '../format'

/** Horizontal utilisation bar with a colour that reflects load. */
export default function Gauge({ label, value, detail, max = 100 }) {
  const pct = value == null ? null : Math.max(0, Math.min(100, (value / max) * 100))

  const tone = pct == null ? 'idle' : pct >= 85 ? 'critical' : pct >= 65 ? 'warn' : 'ok'

  return (
    <div className="gauge">
      <div className="gauge-head">
        <span className="gauge-label">{label}</span>
        <span className={`gauge-value gauge-${tone}`}>{value == null ? '—' : formatPercent(pct)}</span>
      </div>
      <div className="gauge-track">
        <div className={`gauge-fill gauge-fill-${tone}`} style={{ width: `${pct ?? 0}%` }} />
      </div>
      {detail && <div className="gauge-detail muted small">{detail}</div>}
    </div>
  )
}
