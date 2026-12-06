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

  /** username: roll number or email. */
  const login = async (username, password) => {
    setSession(null)
    const res = await api('/api/auth/login', { method: 'POST', body: { username, password } })
    setSession(res)
    setUser(res.user)
  }

  /** After Google sign-in the backend passes both tokens in the URL fragment. */
  const loginWithTokens = useCallback(async (accessToken, refreshToken) => {
    setSession({ accessToken, refreshToken }); setLoading(true); await refresh()
  }, [refresh])

  return <AuthContext.Provider value={{ user, loading, login, loginWithTokens, logout, refresh }}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
