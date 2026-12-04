import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'
import { Loading, Notice } from '../components'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'

/** Backend redirects here after Microsoft login with #accessToken=...&refreshToken=... or #error=... */
export default function OAuthCallback() {
  const { loginWithTokens } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState(null)
  useEffect(() => {
    const params = new URLSearchParams(window.location.hash.slice(1))
    window.history.replaceState(null, '', window.location.pathname)
    const accessToken = params.get('accessToken')
    if (accessToken) loginWithTokens(accessToken, params.get('refreshToken')).then(() => navigate('/', { replace: true }))
    else setError(params.get('error') || 'Sign-in failed')
  }, [loginWithTokens, navigate])
  return (
    <div className="grid min-h-svh place-items-center p-4">
      <Card className="w-full max-w-sm">
        <CardContent className="grid gap-4">
          {error ? <><Notice>{error}</Notice><Button variant="outline" asChild><Link to="/login">Back to sign in</Link></Button></> : <Loading className="justify-center" />}
        </CardContent>
      </Card>
    </div>
  )
}
