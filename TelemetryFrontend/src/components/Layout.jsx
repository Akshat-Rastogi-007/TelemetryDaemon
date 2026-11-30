import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { api, session } from '../api'
import { useToast } from './Toast'

function NavIcon({ name }) {
  const paths = {
    overview: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
    agents: 'M12 2a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM5 21v-2a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v2',
    tokens: 'M15 7a4 4 0 1 1 0 8 4 4 0 0 1 0-8zM3 11h8M7 7v8',
  }
  return (
    <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
         strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={paths[name]} />
    </svg>
  )
}

export default function Layout() {
  const navigate = useNavigate()
  const toast = useToast()
  const [user, setUser] = useState(null)
  const [navOpen, setNavOpen] = useState(false)

  useEffect(() => {
    api.me().then(setUser).catch(() => {})
  }, [])

  const logout = () => {
    session.end()
    toast.info('Signed out.')
    navigate('/auth')
  }

  const initials = (user?.firstName?.[0] ?? '') + (user?.lastName?.[0] ?? '')

  return (
    <div className="app">
      <aside className={`sidebar ${navOpen ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand">
          <span className="brand-dot" />
          <span className="brand-text">telemetry</span>
        </div>

        <nav className="sidebar-nav">
          <NavLink to="/" end className="nav-item" onClick={() => setNavOpen(false)}>
            <NavIcon name="overview" /> Overview
          </NavLink>
          <NavLink to="/agents" className="nav-item" onClick={() => setNavOpen(false)}>
            <NavIcon name="agents" /> Agents
          </NavLink>
          <NavLink to="/tokens" className="nav-item" onClick={() => setNavOpen(false)}>
            <NavIcon name="tokens" /> Access tokens
          </NavLink>
        </nav>

        <div className="sidebar-foot">
          <div className="sidebar-user">
            <span className="avatar">{initials || 'T'}</span>
            <div className="sidebar-user-meta">
              <strong>{user ? `${user.firstName} ${user.lastName ?? ''}`.trim() : 'Loading…'}</strong>
              <span className="muted small">{user?.email ?? ''}</span>
            </div>
          </div>
          <button className="btn btn-ghost btn-sm btn-block" onClick={logout}>Sign out</button>
        </div>
      </aside>

      {navOpen && <div className="sidebar-scrim" onClick={() => setNavOpen(false)} />}

      <div className="app-main">
        <header className="mobile-bar">
          <button className="btn btn-ghost btn-sm" onClick={() => setNavOpen((v) => !v)} aria-label="Toggle navigation">
            ☰
          </button>
          <span className="brand-text">telemetry</span>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
