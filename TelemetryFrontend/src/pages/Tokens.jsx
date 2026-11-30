import { useState } from 'react'
import { api } from '../api'
import usePolling from '../usePolling'
import { formatDateTime } from '../format'
import CopyButton from '../components/CopyButton'
import { useToast } from '../components/Toast'

function defaultExpiry() {
  const d = new Date()
  d.setMonth(d.getMonth() + 3)
  return d.toISOString().slice(0, 10)
}

export default function Tokens() {
  const toast = useToast()
  const me = usePolling(() => api.me(), 0)
  const [form, setForm] = useState({ name: 'agent-registration', expiry: defaultExpiry() })
  const [token, setToken] = useState('')
  const [busy, setBusy] = useState(false)

  const tokens = me.data?.personalAccessTokenResponseDtoList ?? []

  async function create(e) {
    e.preventDefault()
    setBusy(true)
    try {
      const value = await api.createPat(form.name, `${form.expiry}T00:00:00`)
      setToken(value)
      toast.success('Access token created. Copy it now — it is shown only once.')
      me.refresh()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  const loginCmd = 'TELEMETRY_PAT=<paste-token> java -jar TelemetryAgent-1.0-SNAPSHOT.jar login --server=http://localhost:8080'
  const startCmd = 'java -jar TelemetryAgent-1.0-SNAPSHOT.jar start --server=http://localhost:8080'

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Access tokens</h1>
          <p className="muted">Personal Access Tokens authorise a new agent to register with this server.</p>
        </div>
      </div>

      <section className="two-col">
        <div className="card">
          <h2>Create a token</h2>
          <p className="muted small">
            A token is only used during agent registration and is displayed once. Store it somewhere safe.
          </p>

          <form onSubmit={create} className="stack">
            <div className="form-row">
              <label>Token name
                <input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
              </label>
              <label>Expires
                <input type="date" required value={form.expiry} onChange={(e) => setForm({ ...form, expiry: e.target.value })} />
              </label>
            </div>
            <button className="btn btn-primary" disabled={busy}>{busy ? 'Creating…' : 'Create token'}</button>
          </form>

          {token && (
            <div className="secret-box">
              <span className="secret-label">Your new token — copy it now</span>
              <div className="code-line">
                <code>{token}</code>
                <CopyButton text={token} />
              </div>
            </div>
          )}
        </div>

        <div className="card">
          <h2>Connect a machine</h2>
          <p className="muted small">Run these commands on the Linux host you want to monitor.</p>

          <div className="code-block">
            <span className="code-label">1 · Register the agent</span>
            <div className="code-line">
              <code>{loginCmd}</code>
              <CopyButton text={loginCmd} />
            </div>
          </div>

          <div className="code-block">
            <span className="code-label">2 · Start collecting</span>
            <div className="code-line">
              <code>{startCmd}</code>
              <CopyButton text={startCmd} />
            </div>
          </div>

          <p className="muted small">
            The agent stores its credentials in <code>~/.telemetry/agent.identity</code>.
            On a headless host, set <code>TELEMETRY_PAT</code> to skip the interactive prompt.
          </p>
        </div>
      </section>

      <section className="card table-card">
        <div className="section-head">
          <h2>Existing tokens</h2>
          <span className="muted small">{tokens.length} token(s)</span>
        </div>

        {tokens.length === 0 ? (
          <p className="muted small">No tokens created yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Name</th><th>Created</th><th>Expires</th><th>Status</th></tr>
              </thead>
              <tbody>
                {tokens.map((tok) => (
                  <tr key={tok.publicId ?? tok.tokenId}>
                    <td>{tok.tokenName || '—'}</td>
                    <td className="muted">{formatDateTime(tok.creationDate)}</td>
                    <td className="muted">{formatDateTime(tok.expirationDateAndTime)}</td>
                    <td>
                      <span className={`tag ${tok.revoked ? 'tag-off' : 'tag-ok'}`}>
                        {tok.revoked ? 'revoked' : 'active'}
                      </span>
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
