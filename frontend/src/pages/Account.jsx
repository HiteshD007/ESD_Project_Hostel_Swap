import { useState } from 'react'
import { api } from '../api'
import { useAuth } from '../auth'
import { useAction } from '../hooks'
import { floorName, Notice, RoomTag } from '../components'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

/** Logged-in user's details plus change / set password. */
export default function Account() {
  const { user, updateSession } = useAuth()
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const action = useAction()
  const admin = user.role === 'ADMIN'
  const initials = user.name.split(/\s+/).map((w) => w[0]).slice(0, 2).join('').toUpperCase()

  const submit = (e) => {
    e.preventDefault()
    // the backend signs out every other session and returns a fresh token pair for this one
    action.run(() => api('/api/me/password', { method: 'PUT', body: { currentPassword: current || null, newPassword: next } })
      .then((res) => { updateSession(res); return res }), 'Password saved. Other devices were signed out.')
      .then(() => { setCurrent(''); setNext('') })
  }

  const Row = ({ label, children }) => (
    <div className="grid gap-1 py-3 sm:grid-cols-[160px_1fr] sm:items-center">
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="flex flex-wrap items-center gap-2">{children}</dd>
    </div>
  )

  return (
    <div className="grid max-w-3xl gap-6">
      {user.mustChangePassword && (
        <Notice kind="warning">You are using the password from the hostel office email. Choose your own password below to continue.</Notice>
      )}
      <div className="flex items-center gap-4">
        <div className="grid size-16 place-items-center rounded-full bg-gradient-to-br from-primary to-blue-400 text-xl font-bold text-white">{initials}</div>
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">{user.name}</h1>
          <p className="text-muted-foreground">{admin ? 'Hostel office' : 'Student'}</p>
        </div>
      </div>

      <Card>
        <CardHeader><CardTitle>Your details</CardTitle></CardHeader>
        <CardContent>
          <dl className="divide-y">
            <Row label="Roll number">{user.rollNo}</Row>
            <Row label="Email">
              {user.email ?? <span className="text-muted-foreground">Not set</span>}
              {user.emailVerified ? <Badge variant="success">Verified via Microsoft</Badge> : <Badge variant="muted">Not verified</Badge>}
            </Row>
            <Row label="Role">{admin ? 'Admin (hostel office)' : 'Student'}</Row>
            {!admin && <Row label="Current room">
              {user.room
                ? <><RoomTag room={user.room} /> <span className="text-muted-foreground">{user.room.hostelName} · {floorName(user.room.floor)}</span></>
                : <span className="text-muted-foreground">Not allocated yet</span>}
            </Row>}
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Change password</CardTitle>
          <CardDescription>Signed in with Microsoft only? Leave the current password empty to set one.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={submit} className="grid max-w-md gap-4">
            <Notice>{action.error}</Notice>
            <Notice kind="success">{action.notice}</Notice>
            <div className="grid gap-2">
              <Label htmlFor="current">{user.mustChangePassword ? 'Password from the email' : 'Current password'}</Label>
              <Input id="current" type="password" value={current} onChange={(e) => setCurrent(e.target.value)} autoComplete="current-password" />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="next">New password <span className="font-normal text-muted-foreground">(min 8 characters)</span></Label>
              <Input id="next" type="password" value={next} onChange={(e) => setNext(e.target.value)} minLength={8} autoComplete="new-password" required />
            </div>
            <Button className="justify-self-start" disabled={action.busy}>Save password</Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
