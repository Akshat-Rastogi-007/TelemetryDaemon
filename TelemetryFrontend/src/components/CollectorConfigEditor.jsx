import { useEffect, useState } from 'react'
import { api } from '../api'
import { useToast } from './Toast'

const MIN_INTERVAL = 1
const MAX_INTERVAL = 3600
const MIN_HEARTBEAT = 5
const MAX_HEARTBEAT = 600

/**
 * Inline editor for an agent's remotely managed configuration. Changes are saved
 * on the server and the agent applies them on its next heartbeat, no restart.
 */
export default function CollectorConfigEditor({ agent, onSaved }) {
  const toast = useToast()
  const [draft, setDraft] = useState({ heartbeat: 30, collectors: [] })
  const [saving, setSaving] = useState(false)
  const [dirty, setDirty] = useState(false)

  useEffect(() => {
    if (!agent) return
    setDraft({
      heartbeat: agent.heartbeatIntervalSeconds ?? 30,
      collectors: (agent.collectors ?? []).map((c) => ({
        collectorId: c.collectorId,
        enabled: c.enabled,
        intervalSeconds: c.intervalSeconds || 15,
      })),
    })
    setDirty(false)
  }, [agent?.agentId, agent?.configVersion])

  const updateHeartbeat = (value) => {
    setDraft((d) => ({ ...d, heartbeat: value }))
    setDirty(true)
  }

  const updateCollector = (id, patch) => {
    setDraft((d) => ({
      ...d,
      collectors: d.collectors.map((c) => (c.collectorId === id ? { ...c, ...patch } : c)),
    }))
    setDirty(true)
  }

  async function save() {
    setSaving(true)
    try {
      await api.updateAgentConfig(agent.agentId, {
        heartbeatIntervalSeconds: draft.heartbeat,
        collectors: draft.collectors,
      })
      toast.success('Configuration saved. The agent applies it on its next heartbeat.')
      setDirty(false)
      onSaved?.()
    } catch (err) {
      toast.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  if (!agent) return null

  const noCollectors = draft.collectors.length === 0

  return (
    <div className="card">
      <div className="section-head">
        <h2>Configuration</h2>
        <span className="muted small">
          pushed to the agent on its next heartbeat · rev {agent.configVersion ?? 0}
        </span>
      </div>

      <label className="config-heartbeat">
        Heartbeat interval
        <div className="inline-input">
          <input
            type="number"
            min={MIN_HEARTBEAT}
            max={MAX_HEARTBEAT}
            value={draft.heartbeat}
            onChange={(e) => updateHeartbeat(Number(e.target.value))}
          />
          <span className="muted small">seconds</span>
        </div>
      </label>

      {noCollectors ? (
        <p className="muted small" style={{ marginTop: 14 }}>
          This agent did not report any collectors at registration, so there is nothing to configure.
        </p>
      ) : (
        <div className="collector-editor">
          {draft.collectors.map((c) => (
            <div key={c.collectorId} className="collector-row">
              <label className="switch">
                <input
                  type="checkbox"
                  checked={c.enabled}
                  onChange={(e) => updateCollector(c.collectorId, { enabled: e.target.checked })}
                />
                <span className="switch-track" />
              </label>
              <span className="collector-name mono">{c.collectorId}</span>
              <div className="inline-input">
                <label className="muted small">every</label>
                <input
                  type="number"
                  min={MIN_INTERVAL}
                  max={MAX_INTERVAL}
                  value={c.intervalSeconds}
                  disabled={!c.enabled}
                  onChange={(e) => updateCollector(c.collectorId, { intervalSeconds: Number(e.target.value) })}
                  aria-label={`${c.collectorId} interval in seconds`}
                />
                <span className="muted small">s</span>
              </div>
            </div>
          ))}
        </div>
      )}

      <div className="config-actions">
        <button className="btn btn-primary btn-sm" onClick={save} disabled={saving || !dirty}>
          {saving ? 'Saving…' : 'Save configuration'}
        </button>
        {dirty && <span className="muted small">Unsaved changes</span>}
      </div>
    </div>
  )
}
