import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import usePolling from '../usePolling'
import { relativeTime } from '../format'
import StatusPill from '../components/StatusPill'
import { SkeletonAgentGrid } from '../components/Skeleton'
import EmptyState from '../components/EmptyState'
import ConfirmDialog from '../components/ConfirmDialog'
import { useToast } from '../components/Toast'

const SORTS = {
  name: (a, b) => (a.deviceName || a.agentId).localeCompare(b.deviceName || b.agentId),
  status: (a, b) => (a.status ?? '').localeCompare(b.status ?? ''),
  heartbeat: (a, b) => new Date(b.lastHeartBeat ?? 0) - new Date(a.lastHeartBeat ?? 0),
  registered: (a, b) => new Date(b.registeredAt ?? 0) - new Date(a.registeredAt ?? 0),
}

export default function Agents() {
  const toast = useToast()
  const { data, loading, error, refresh, setData } = usePolling(() => api.agents(), 5000)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [sortKey, setSortKey] = useState('status')
  const [pendingDelete, setPendingDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const agents = data ?? []

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    return agents
      .filter((a) => (statusFilter === 'ALL' ? true : (a.status ?? 'OFFLINE') === statusFilter))
      .filter((a) =>
        q === '' ||
        (a.deviceName ?? '').toLowerCase().includes(q) ||
        (a.agentId ?? '').toLowerCase().includes(q) ||
        (a.operatingSystem ?? '').toLowerCase().includes(q)
      )
      .sort(SORTS[sortKey])
  }, [agents, query, statusFilter, sortKey])

  async function confirmDelete() {
    if (!pendingDelete) return
    setDeleting(true)
    try {
      await api.deleteAgent(pendingDelete.agentId)
      setData((list) => (list ?? []).filter((a) => a.agentId !== pendingDelete.agentId))
      toast.success(`Removed ${pendingDelete.deviceName || pendingDelete.agentId}.`)
      setPendingDelete(null)
      refresh()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Agents</h1>
          <p className="muted">Machines registered to your account.</p>
        </div>
        <Link to="/tokens" className="btn btn-ghost btn-sm">Add an agent →</Link>
      </div>

      <div className="toolbar">
        <input
          className="search"
          type="search"
          placeholder="Search by name, id or OS…"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          aria-label="Search agents"
        />
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} aria-label="Filter by status">
          <option value="ALL">All statuses</option>
          <option value="ONLINE">Online</option>
          <option value="OFFLINE">Offline</option>
        </select>
        <select value={sortKey} onChange={(e) => setSortKey(e.target.value)} aria-label="Sort agents">
          <option value="status">Sort: status</option>
          <option value="name">Sort: name</option>
          <option value="heartbeat">Sort: last heartbeat</option>
          <option value="registered">Sort: newest</option>
        </select>
        <span className="muted small toolbar-count">{filtered.length} of {agents.length}</span>
      </div>

      {error && <div className="alert alert-error">{error.message}</div>}

      {loading ? (
        <SkeletonAgentGrid count={3} />
      ) : agents.length === 0 ? (
        <EmptyState
          icon="◍"
          title="No agents registered"
          description="Create a Personal Access Token, then run the agent's login command on your machine."
          action={<Link to="/tokens" className="btn btn-primary btn-sm">Get started</Link>}
        />
      ) : filtered.length === 0 ? (
        <EmptyState icon="⌕" title="No matches" description="No agents match the current search or filter." />
      ) : (
        <div className="agent-grid">
          {filtered.map((a) => (
            <article key={a.agentId} className="card agent-card">
              <div className="agent-card-head">
                <span className="agent-name">{a.deviceName || a.agentId}</span>
                <StatusPill status={a.status} />
              </div>
              <div className="mono small muted">{a.agentId}</div>
              <dl className="agent-meta">
                <div><dt>OS</dt><dd>{a.operatingSystem || '—'}</dd></div>
                <div><dt>Arch</dt><dd>{a.architecture || '—'}</dd></div>
                <div><dt>Last heartbeat</dt><dd>{relativeTime(a.lastHeartBeat)}</dd></div>
                <div><dt>Collectors</dt><dd>{(a.collectors ?? []).filter((c) => c.enabled).length || '—'}</dd></div>
              </dl>
              <div className="agent-card-actions">
                <Link to={`/agents/${a.agentId}`} className="btn btn-primary btn-sm">Open</Link>
                <button className="btn btn-ghost btn-sm" onClick={() => setPendingDelete(a)}>Remove</button>
              </div>
            </article>
          ))}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title="Remove agent?"
        description={
          pendingDelete
            ? `${pendingDelete.deviceName || pendingDelete.agentId} will stop reporting and its telemetry will no longer be reachable. The agent must be registered again to reconnect.`
            : ''
        }
        confirmLabel="Remove agent"
        busy={deleting}
        onConfirm={confirmDelete}
        onCancel={() => setPendingDelete(null)}
      />
    </>
  )
}
