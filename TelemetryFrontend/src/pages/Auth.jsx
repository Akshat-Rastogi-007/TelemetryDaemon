import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, session } from '../api'
import { useToast } from '../components/Toast'

const PASSWORD_RULE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,64}$/

export default function Auth() {
  const navigate = useNavigate()
  const toast = useToast()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const update = (key) => (e) => setForm({ ...form, [key]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    setError('')
    setBusy(true)

    try {
      if (mode === 'register') {
        if (!PASSWORD_RULE.test(form.password)) {
          throw new Error('Password needs 8–64 characters with upper, lower, digit and a special character.')
        }
        await api.register(form)
        toast.success('Account created. Sign in to continue.')
        setMode('login')
      } else {
        const res = await api.login(form.email, form.password)
        session.start(res.token)
        navigate('/')
      }
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-hero">
        <div className="brand-lg">
          <span className="brand-dot" />
          <span className="brand-text">telemetry</span>
        </div>
        <h1>Infrastructure monitoring,<br />under your control.</h1>
        <p className="auth-sub">
          Collect CPU, memory, disk and network metrics from your Linux machines and
          watch them live from one self-hosted dashboard.
        </p>
        <ul className="auth-points">
          <li>Self-hosted — your metrics never leave your infrastructure</li>
          <li>Lightweight Java agent, one command to register</li>
          <li>Real historical charts with 1h, 24h and 7d ranges</li>
        </ul>
      </section>

      <form className="card auth-card" onSubmit={submit}>
        <div className="segmented">
          <button type="button" className={mode === 'login' ? 'seg active' : 'seg'} onClick={() => { setMode('login'); setError('') }}>
            Sign in
          </button>
          <button type="button" className={mode === 'register' ? 'seg active' : 'seg'} onClick={() => { setMode('register'); setError('') }}>
            Create account
          </button>
        </div>

        {mode === 'register' && (
          <div className="form-row">
            <label>First name<input required value={form.firstName} onChange={update('firstName')} autoComplete="given-name" /></label>
            <label>Last name<input required value={form.lastName} onChange={update('lastName')} autoComplete="family-name" /></label>
          </div>
        )}

        <label>Email
          <input type="email" required value={form.email} onChange={update('email')} autoComplete="email" />
        </label>

        <label>Password
          <input
            type="password"
            required
            value={form.password}
            onChange={update('password')}
            autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
          />
        </label>

        {error && <div className="alert alert-error">{error}</div>}

        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
        </button>
      </form>
    </div>
  )
}
