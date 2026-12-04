import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, getRefreshToken, getToken, refreshSession, setSession, setUnauthorizedHandler } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(!!(getToken() || getRefreshToken()))

  /** Forget the tokens locally and revoke the refresh token on the server. */
  const logout = useCallback(() => {
    const refreshToken = getRefreshToken()
    setSession(null)
    setUser(null)
    if (refreshToken) api('/api/auth/logout', { method: 'POST', body: { refreshToken } }).catch(() => {})
  }, [])

  /** Load /api/me; on a fresh page with only a refresh token left, renew first. */
  const refresh = useCallback(async () => {
    if (!getToken() && !(getRefreshToken() && await refreshSession())) { setUser(null); setLoading(false); return }
    try { setUser(await api('/api/me')) } catch { logout() } finally { setLoading(false) }
  }, [logout])

  useEffect(() => { setUnauthorizedHandler(logout); refresh() }, [refresh, logout])

  /** role: 'STUDENT' or 'ADMIN', the login option picked; the backend refuses an account of the other kind. */
  const login = async (username, password, role) => {
    setSession(null)
    const res = await api('/api/auth/login', { method: 'POST', body: { username, password, role } })
    setSession(res)
    setUser(res.user)
  }

  /** Store a new pair returned by the backend (e.g. after a password change). */
  const updateSession = (res) => { setSession(res); if (res?.user) setUser(res.user) }

  /** After Microsoft sign-in the backend passes both tokens in the URL fragment. */
  const loginWithTokens = useCallback(async (accessToken, refreshToken) => {
    setSession({ accessToken, refreshToken }); setLoading(true); await refresh()
  }, [refresh])

  return <AuthContext.Provider value={{ user, loading, login, loginWithTokens, updateSession, logout, refresh }}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
