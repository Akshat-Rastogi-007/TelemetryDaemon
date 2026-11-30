import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import usePolling from '../usePolling'
import { relativeTime } from '../format'
import StatusPill from '../components/StatusPill'
import { SkeletonAgentGrid } from '../components/Skeleton'
import EmptyState from '../components/EmptyState'

function StatCard({ label, value, hint, tone = 'default' }) {
  return (
    <div className={`card stat-card stat-${tone}`}>
      <span className="stat-label">{label}</span>
      <span className="stat-value">{value}</span>
      {hint && <span className="stat-hint muted small">{hint}</span>}
    </div>
  )
}

export default function Overview() {
  const summary = usePolling(() => api.summary(), 5000)
  const agents = usePolling(() => api.agents(), 5000)

  const s = summary.data
  const list = agents.data ?? []

  const recent = [...list]
    .sort((a, b) => new Date(b.lastHeartBeat ?? 0) - new Date(a.lastHeartBeat ?? 0))
    .slice(0, 5)

  const onlinePct = s && s.totalAgents > 0 ? Math.round((s.onlineAgents / s.totalAgents) * 100) : 0

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Overview</h1>
          <p className="muted">Live state of your registered infrastructure.</p>
        </div>
        <Link to="/agents" className="btn btn-ghost btn-sm">View all agents →</Link>
      </div>

      {summary.error && <div className="alert alert-error">{summary.error.message}</div>}

      <section className="stat-grid">
        <StatCard
          label="Total agents"
          value={summary.loading ? '—' : s?.totalAgents ?? 0}
          hint="registered machines"
        />
        <StatCard
          label="Online"
          value={summary.loading ? '—' : s?.onlineAgents ?? 0}
          hint={`${onlinePct}% of fleet reporting`}
          tone="ok"
        />
        <StatCard
          label="Offline"
          value={summary.loading ? '—' : s?.offlineAgents ?? 0}
          hint="missed heartbeat window"
          tone={s?.offlineAgents > 0 ? 'warn' : 'default'}
        />
        <StatCard
          label="Availability"
          value={summary.loading ? '—' : `${onlinePct}%`}
          hint="agents currently reachable"
          tone={onlinePct >= 100 ? 'ok' : onlinePct >= 50 ? 'default' : 'warn'}
        />
      </section>

      <section>
        <div className="section-head">
          <h2>Recent activity</h2>
          <span className="muted small">most recent heartbeat per agent</span>
        </div>

        {agents.loading ? (
          <SkeletonAgentGrid count={2} />
        ) : recent.length === 0 ? (
          <EmptyState
            icon="◍"
            title="No agents yet"
            description="Register a machine with a Personal Access Token to start collecting telemetry."
            action={<Link to="/tokens" className="btn btn-primary btn-sm">Create an access token</Link>}
          />
        ) : (
          <div className="card table-card">
            <table>
              <thead>
                <tr>
                  <th>Agent</th>
                  <th>Status</th>
                  <th>Operating system</th>
                  <th>Last heartbeat</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {recent.map((a) => (
                  <tr key={a.agentId}>
                    <td>
                      <div className="cell-primary">{a.deviceName || a.agentId}</div>
                      <div className="mono small muted">{a.agentId}</div>
                    </td>
                    <td><StatusPill status={a.status} /></td>
                    <td className="muted">{a.operatingSystem || '—'}</td>
                    <td className="muted">{relativeTime(a.lastHeartBeat)}</td>
                    <td className="cell-right">
                      <Link to={`/agents/${a.agentId}`} className="btn btn-ghost btn-xs">Open</Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  )
}
