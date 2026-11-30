// Thin client for the Telemetry Server REST API.
// Every response is wrapped by the server in ApiResponseDto { data, statusCode, message }.

const BASE_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')

const storage = {
  get: (k) => { try { return localStorage.getItem(k) } catch { return null } },
  set: (k, v) => { try { localStorage.setItem(k, v) } catch { /* storage unavailable */ } },
  del: (k) => { try { localStorage.removeItem(k) } catch { /* storage unavailable */ } },
}

export const session = {
  token: () => storage.get('jwt'),
  start: (token) => storage.set('jwt', token),
  end: () => storage.del('jwt'),
}

let onUnauthorized = () => {}
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.status = status
  }
}

async function request(path, { method = 'GET', body, signal } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  const token = session.token()
  if (token) headers.Authorization = `Bearer ${token}`

  let res
  try {
    res = await fetch(BASE_URL + path, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
      signal,
    })
  } catch (err) {
    if (err?.name === 'AbortError') throw err
    throw new ApiError(`Cannot reach the Telemetry server at ${BASE_URL}`, 0)
  }

  if (res.status === 401) {
    session.end()
    onUnauthorized()
    throw new ApiError('Your session has expired. Please log in again.', 401)
  }

  const json = await res.json().catch(() => null)

  if (!res.ok) {
    throw new ApiError(json?.message || `Request failed (${res.status})`, res.status)
  }

  return json && 'data' in json ? json.data : json
}

export const api = {
  login: (email, password) =>
    request('/app/auth/login', { method: 'POST', body: { email, password } }),

  register: (user) =>
    request('/app/user/register-user/', { method: 'POST', body: user }),

  me: () => request('/app/user/me/'),

  createPat: (tokenName, expirationDate) =>
    request('/app/user/pat/register-pat/', {
      method: 'POST',
      body: { tokenName, expirationDate },
    }),

  summary: () => request('/app/dashboard/agent/summary/'),

  agents: () => request('/app/dashboard/agent/all-agents/'),

  agent: (id) => request(`/app/dashboard/agent/${encodeURIComponent(id)}`),

  deleteAgent: (id) =>
    request(`/app/dashboard/agent/${encodeURIComponent(id)}`, { method: 'DELETE' }),

  updateAgentConfig: (id, config) =>
    request(`/app/dashboard/agent/${encodeURIComponent(id)}/config/`, {
      method: 'PUT',
      body: config,
    }),

  latest: (id) => request(`/app/telemetry/dashboard/${encodeURIComponent(id)}`),

  history: (id, metric, range) =>
    request(
      `/app/telemetry/dashboard/${encodeURIComponent(id)}/history` +
        `?metric=${encodeURIComponent(metric)}&range=${encodeURIComponent(range)}`
    ),
}
