export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')

/*
 * Two tokens from the backend:
 *   accessToken  - short-lived JWT (15 min), sent as "Authorization: Bearer ..." on every call
 *   refreshToken - long-lived (7 days), only sent to /api/auth/refresh to get a new pair when the access token expires
 */
const ACCESS_KEY = 'hostelSwapAccessToken'
const REFRESH_KEY = 'hostelSwapRefreshToken'
const read = (k) => { try { return localStorage.getItem(k) } catch { return null } }
const write = (k, v) => { try { v ? localStorage.setItem(k, v) : localStorage.removeItem(k) } catch { /* private mode */ } }

export const getToken = () => read(ACCESS_KEY)
export const getRefreshToken = () => read(REFRESH_KEY)
/** Store the pair from login / refresh / password change. Pass null to clear both. */
export const setSession = (s) => { write(ACCESS_KEY, s?.accessToken); write(REFRESH_KEY, s?.refreshToken) }

let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn }

/**
 * Public endpoints never get the token: Spring's resource server rejects a stale or expired
 * bearer token with 401 even on permitAll paths, which used to break login.
 */
const PUBLIC = ['/api/auth/', '/api/settings']

let refreshing = null
/**
 * Trade the refresh token for a new pair. Concurrent 401s share one call, because each refresh
 * token works only once. Resolves true when a new access token is stored.
 */
export function refreshSession() {
  if (!refreshing) {
    const refreshToken = getRefreshToken()
    refreshing = (refreshToken
      ? fetch(API_URL + '/api/auth/refresh', {
          method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ refreshToken }),
        }).then(async (res) => {
          if (!res.ok) {
            // another tab may have refreshed already and stored a newer pair
            return getRefreshToken() !== refreshToken && !!getToken()
          }
          setSession(await res.json())
          return true
        }).catch(() => false)
      : Promise.resolve(false)
    ).finally(() => { refreshing = null })
  }
  return refreshing
}

/** fetch wrapper: JSON in/out, bearer token (renewed once on 401), readable errors from Spring ProblemDetail. */
export async function api(path, { method = 'GET', body, raw = false } = {}) {
  const isPublic = PUBLIC.some((p) => path.startsWith(p))
  const isForm = body instanceof FormData
  const send = () => {
    const headers = {}
    const token = isPublic ? null : getToken()
    if (token) headers.Authorization = `Bearer ${token}`
    if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'
    return fetch(API_URL + path, {
      method, headers, body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    })
  }
  let res = await send()
  if (res.status === 401 && !isPublic && getRefreshToken()) {
    // access token expired: renew it and try once more
    if (await refreshSession()) res = await send()
    if (res.status === 401) { setSession(null); onUnauthorized() }
  }
  if (!res.ok) {
    let msg = res.status === 401 ? 'Your session has expired. Please sign in again.' : `Request failed (${res.status})`
    try { const p = await res.json(); msg = p.detail || p.message || p.title || msg } catch { /* not json */ }
    throw new Error(msg)
  }
  if (raw) return res
  if (res.status === 204) return null
  const text = await res.text()
  return text ? JSON.parse(text) : null
}

export const fmtDate = (iso) => iso ? new Date(iso).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '—'
