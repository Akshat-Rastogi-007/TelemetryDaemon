export function Skeleton({ width = '100%', height = 16, radius = 6, style }) {
  return <span className="skeleton" style={{ width, height, borderRadius: radius, ...style }} />
}

export function SkeletonCard({ lines = 3 }) {
  return (
    <div className="card">
      <Skeleton width="40%" height={12} />
      <div style={{ height: 12 }} />
      <Skeleton width="65%" height={28} />
      <div style={{ height: 16 }} />
      {Array.from({ length: lines }).map((_, i) => (
        <div key={i} style={{ marginBottom: 8 }}>
          <Skeleton width={`${80 - i * 12}%`} height={10} />
        </div>
      ))}
    </div>
  )
}

export function SkeletonAgentGrid({ count = 3 }) {
  return (
    <div className="agent-grid">
      {Array.from({ length: count }).map((_, i) => (
        <SkeletonCard key={i} lines={2} />
      ))}
    </div>
  )
}
