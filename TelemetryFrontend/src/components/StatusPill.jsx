export default function StatusPill({ status }) {
  const normalized = (status ?? 'OFFLINE').toUpperCase()
  const tone = normalized === 'ONLINE' ? 'online' : normalized === 'PENDING' ? 'pending' : 'offline'

  return (
    <span className={`status-pill status-pill-${tone}`}>
      <span className={`status status-${tone}`} />
      {normalized.charAt(0) + normalized.slice(1).toLowerCase()}
    </span>
  )
}
