import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { session, setUnauthorizedHandler } from './api'
import { ToastProvider } from './components/Toast'
import Auth from './pages/Auth'
import Overview from './pages/Overview'
import Agents from './pages/Agents'
import AgentDetail from './pages/AgentDetail'
import Tokens from './pages/Tokens'
import Layout from './components/Layout'
import './styles.css'

setUnauthorizedHandler(() => {
  if (window.location.pathname !== '/auth') {
    window.location.assign('/auth')
  }
})

function Protected({ children }) {
  return session.token() ? children : <Navigate to="/auth" replace />
}

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <ToastProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/auth" element={<Auth />} />
          <Route element={<Protected><Layout /></Protected>}>
            <Route path="/" element={<Overview />} />
            <Route path="/agents" element={<Agents />} />
            <Route path="/agents/:id" element={<AgentDetail />} />
            <Route path="/tokens" element={<Tokens />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </ToastProvider>
  </React.StrictMode>,
)
