// Formatting helpers shared across pages.

export function formatBytes(bytes, decimals = 1) {
  if (bytes == null || Number.isNaN(bytes)) return '—'
  const units = ['B', 'KB', 'MB', 'GB', 'TB', 'PB']
  let value = Math.abs(bytes)
  let i = 0
  while (value >= 1024 && i < units.length - 1) {
    value /= 1024
    i++
  }
  const sign = bytes < 0 ? '-' : ''
  return `${sign}${value.toFixed(value < 10 && i > 0 ? decimals : 0)} ${units[i]}`
}

export function formatRate(bytesPerSecond) {
  if (bytesPerSecond == null || Number.isNaN(bytesPerSecond)) return '—'
  return `${formatBytes(bytesPerSecond)}/s`
}

export function formatPercent(value) {
  if (value == null || Number.isNaN(value)) return '—'
  return `${value.toFixed(1)}%`
}

export function formatNumber(value) {
  if (value == null || Number.isNaN(value)) return '—'
  return Number.isInteger(value) ? String(value) : value.toFixed(2)
}

export function relativeTime(iso) {
  if (!iso) return 'never'
  const then = new Date(iso).getTime()
  if (Number.isNaN(then)) return 'never'

  const seconds = Math.round((Date.now() - then) / 1000)

  if (seconds < 0) return 'just now'
  if (seconds < 10) return 'just now'
  if (seconds < 60) return `${seconds}s ago`
  if (seconds < 3600) return `${Math.floor(seconds / 60)}m ago`
  if (seconds < 86400) return `${Math.floor(seconds / 3600)}h ago`
  return `${Math.floor(seconds / 86400)}d ago`
}

export function formatDateTime(iso) {
  if (!iso) return '—'
  const date = new Date(iso)
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString()
}

// Flattens the merged collector payload into a single metric lookup map.
export function metricsByName(telemetry) {
  const map = {}
  if (!telemetry?.collectors) return map
  for (const collector of telemetry.collectors) {
    for (const metric of collector.metrics ?? []) {
      map[metric.name] = metric
    }
  }
  return map
}

export function metricValue(telemetry, name) {
  return metricsByName(telemetry)[name]?.value
}

/**
 * Picks a single metric from a collector that may emit several (e.g. one
 * disk.total per mounted filesystem). Prefers the filesystem mounted at "/"
 * so the headline number is stable instead of whichever disk happened to be first.
 */
export function pickMetric(telemetry, collectorId, name) {
  const collector = telemetry?.collectors?.find((c) => c.collectorId === collectorId)
  if (!collector) return undefined

  const candidates = collector.metrics.filter((m) => m.name === name)
  if (candidates.length === 0) return undefined

  const root = candidates.find((m) => m.attributes?.disk === '/' || m.attributes?.mount === '/')
  return (root ?? candidates[0]).value
}
