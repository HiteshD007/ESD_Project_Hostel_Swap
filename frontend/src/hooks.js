import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

/** Loads a GET endpoint; returns { data, error, loading, reload }. */
export function useApi(path) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const load = useCallback(async () => {
    if (!path) return
    setState((s) => ({ ...s, loading: true }))
    try { setState({ data: await api(path), error: null, loading: false }) }
    catch (e) { setState({ data: null, error: e.message, loading: false }) }
  }, [path])
  useEffect(() => { load() }, [load])
  return { ...state, reload: load }
}

/** Wraps an async action with busy flag and message/error toasts. */
export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const run = async (fn, success) => {
    setBusy(true); setError(null); setNotice(null)
    try { const r = await fn(); if (success) setNotice(typeof success === 'function' ? success(r) : success); return r }
    catch (e) { setError(e.message); return undefined }
    finally { setBusy(false) }
  }
  return { busy, error, notice, run, setError, setNotice }
}
