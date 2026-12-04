import { useEffect, useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { GraduationCap, Loader2, ShieldCheck } from 'lucide-react'
import { api, API_URL } from '../api'
import { useAuth } from '../auth'
import { Notice } from '../components'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Separator } from '@/components/ui/separator'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'

const MicrosoftLogo = () => (
  <svg width="16" height="16" viewBox="0 0 21 21" aria-hidden="true"><path fill="#f25022" d="M1 1h9v9H1z"/><path fill="#7fba00" d="M11 1h9v9h-9z"/><path fill="#00a4ef" d="M1 11h9v9H1z"/><path fill="#ffb900" d="M11 11h9v9h-9z"/></svg>
)

/** One sign-in form; role decides the labels and which accounts the backend accepts. */
function SignInForm({ role, providers, onDone }) {
  const { login } = useAuth()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const student = role === 'STUDENT'
  const domain = providers?.emailDomain || 'iiitb.ac.in'

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true); setError(null)
    try { await login(username.trim(), password, role); onDone() } catch (err) { setError(err.message) } finally { setBusy(false) }
  }

  return (
    <form onSubmit={submit} className="grid gap-4">
      <Notice>{error}</Notice>
      <div className="grid gap-2">
        <Label htmlFor={`${role}-user`}>{student ? 'Roll number or college email' : 'Admin username'}</Label>
        <Input id={`${role}-user`} value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username"
               placeholder={student ? `MT2026XXX or name@${domain}` : 'admin'} required />
      </div>
      <div className="grid gap-2">
        <Label htmlFor={`${role}-pass`}>Password</Label>
        <Input id={`${role}-pass`} type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
      </div>
      <Button type="submit" size="lg" disabled={busy}>
        {busy && <Loader2 className="animate-spin" />}{busy ? 'Signing in…' : student ? 'Sign in as student' : 'Sign in as admin'}
      </Button>
      {student && providers?.microsoft && <>
        <div className="flex items-center gap-3 text-xs text-muted-foreground"><Separator className="flex-1" />or<Separator className="flex-1" /></div>
        <Button variant="outline" size="lg" asChild>
          <a href={API_URL + providers.microsoftLoginUrl}><MicrosoftLogo /> Sign in with Microsoft</a>
        </Button>
      </>}
      <p className="text-xs text-muted-foreground">
        {student
          ? 'First time? Use your roll number and the password emailed to you by the hostel office. You will be asked to choose your own.'
          : 'For the hostel office: set the swap end date, close requests and upload the allocation sheet.'}
      </p>
    </form>
  )
}

export default function Login() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [providers, setProviders] = useState(null)

  useEffect(() => { api('/api/auth/providers').then(setProviders).catch(() => setProviders({ microsoft: false })) }, [])
  if (user) return <Navigate to="/" replace />

  return (
    <div className="grid min-h-svh bg-card lg:grid-cols-[1.15fr_1fr]">
      {/* public/homepage.jpg: the IIITB campus; positioned to keep the iiit-b sign in view */}
      <div className="relative h-52 overflow-hidden bg-[url('/homepage.jpg')] bg-cover bg-[position:70%_45%] lg:h-auto lg:bg-[position:78%_40%]"
           role="img" aria-label="IIIT Bangalore campus">
        <div className="absolute inset-0 bg-gradient-to-b from-transparent from-40% to-slate-950/75" />
        <div className="absolute inset-x-4 bottom-4 text-white lg:inset-x-9 lg:bottom-9">
          <h2 className="text-xl font-bold drop-shadow lg:text-3xl">Find a room that fits you</h2>
          <p className="mt-1 hidden max-w-md text-white/90 lg:block">M.Tech 2026 hostel allocation · swap rooms in Lilavati and Bhaskara with fellow students.</p>
        </div>
      </div>

      <div className="flex items-start justify-center px-4 py-8 lg:items-center">
        <div className="grid w-full max-w-sm gap-6">
          <div className="flex items-center gap-2 font-semibold">
            <span className="rounded-md bg-primary px-2 py-1 text-[11px] font-extrabold tracking-wider text-primary-foreground">IIITB</span>
            Hostel Room Swap
          </div>
          <div>
            <h1 className="text-2xl font-semibold tracking-tight">Welcome back</h1>
            <p className="text-sm text-muted-foreground">Choose how you want to sign in.</p>
          </div>
          <Tabs defaultValue="STUDENT" className="gap-5">
            <TabsList className="grid h-10 w-full grid-cols-2">
              <TabsTrigger value="STUDENT"><GraduationCap /> Student</TabsTrigger>
              <TabsTrigger value="ADMIN"><ShieldCheck /> Admin</TabsTrigger>
            </TabsList>
            <TabsContent value="STUDENT"><SignInForm role="STUDENT" providers={providers} onDone={() => navigate('/')} /></TabsContent>
            <TabsContent value="ADMIN"><SignInForm role="ADMIN" providers={providers} onDone={() => navigate('/admin')} /></TabsContent>
          </Tabs>
        </div>
      </div>
    </div>
  )
}
