import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { CheckCircle2, Clock, Download, KeyRound, Loader2, Upload, Users } from 'lucide-react'
import { api } from '../api'
import { useApi, useAction } from '../hooks'
import { Busy, DeadlineBanner, Empty, Loading, Notice, PageHeader, RequestCard, STATUS_LABEL } from '../components'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'

const toLocalInput = (iso) => {
  if (!iso) return ''
  const d = new Date(iso)
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

const Stat = ({ icon: Icon, value, label, to }) => {
  const body = (
    <Card className="gap-0 py-5 transition-shadow hover:shadow-md">
      <CardContent className="flex items-center gap-4">
        <div className="grid size-11 place-items-center rounded-lg bg-accent text-accent-foreground"><Icon className="size-5" /></div>
        <div><div className="text-2xl font-bold text-primary">{value}</div><div className="text-sm text-muted-foreground">{label}</div></div>
      </CardContent>
    </Card>
  )
  return to ? <Link to={to}>{body}</Link> : body
}

export function AdminOverview() {
  const stats = useApi('/api/admin/stats')
  const [form, setForm] = useState(null)
  const action = useAction()

  useEffect(() => {
    if (stats.data && !form) {
      const s = stats.data.settings
      setForm({ deadline: toLocalInput(s.requestDeadline), announcement: s.announcement || '' })
    }
  }, [stats.data, form])

  if (stats.loading && !stats.data) return <Loading />
  if (stats.error) return <Notice>{stats.error}</Notice>
  const s = stats.data

  const save = (e) => {
    e.preventDefault()
    action.run(() => api('/api/admin/settings', { method: 'PUT', body: {
      requestDeadline: form.deadline ? new Date(form.deadline).toISOString() : null,
      announcement: form.announcement || null,
    } }), 'Settings saved.').then(stats.reload)
  }

  return (
    <div className="grid gap-6">
      <PageHeader title="Overview" description="Hostel office dashboard for the M.Tech room swap." />
      <DeadlineBanner settings={s.settings} />
      <div className="grid gap-4 sm:grid-cols-3">
        <Stat icon={Users} value={`${s.allocated}/${s.students}`} label="students allocated" />
        <Stat icon={Clock} value={s.pending} label="pending requests" to="/admin/requests?status=PENDING" />
        <Stat icon={CheckCircle2} value={s.accepted} label="swaps done" to="/admin/requests?status=ACCEPTED" />
      </div>
      {form && (
        <Card className="max-w-2xl">
          <CardHeader>
            <CardTitle>Swap window</CardTitle>
            <CardDescription>After the end date, students can no longer raise or accept requests. Leave it empty for no end date.</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={save} className="grid gap-4">
              <Notice>{action.error}</Notice>
              <Notice kind="success">{action.notice}</Notice>
              <div className="grid gap-2">
                <Label htmlFor="deadline">End date</Label>
                <Input id="deadline" type="datetime-local" className="max-w-xs" value={form.deadline} onChange={(e) => setForm({ ...form, deadline: e.target.value })} />
              </div>
              <div className="grid gap-2">
                <Label htmlFor="announcement">Announcement shown to students</Label>
                <Textarea id="announcement" rows={3} maxLength={500} value={form.announcement} onChange={(e) => setForm({ ...form, announcement: e.target.value })} />
              </div>
              <Button className="justify-self-start" disabled={action.busy}>Save</Button>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  )
}

const STATUSES = ['PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'CLOSED']

/** All swap requests; the office can close leftover pending ones (status CLOSED). */
export function AdminRequests() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? 'PENDING'
  const reqs = useApi(`/api/admin/requests${status !== 'ALL' ? `?status=${status}` : ''}`)
  const action = useAction()

  const close = (r) => confirm(`Close ${r.createdBy.name}'s request for ${r.targetLabel}?`) &&
    action.run(() => api(`/api/admin/requests/${r.id}/reject`, { method: 'POST' }), 'Request closed.').then(reqs.reload)

  return (
    <div className="grid gap-5">
      <PageHeader title="Swap requests" description="Swaps happen as soon as a student accepts. You can close pending requests, e.g. leftovers after the end date.">
        <Select value={status} onValueChange={(v) => setParams({ status: v })}>
          <SelectTrigger className="w-48" aria-label="Filter by status"><SelectValue /></SelectTrigger>
          <SelectContent>
            {STATUSES.map((s) => <SelectItem key={s} value={s}>{STATUS_LABEL[s]}</SelectItem>)}
            <SelectItem value="ALL">All statuses</SelectItem>
          </SelectContent>
        </Select>
      </PageHeader>
      <Notice>{action.error}</Notice>
      <Notice kind="success">{action.notice}</Notice>
      {reqs.loading && !reqs.data ? <Loading /> : reqs.error ? <Notice>{reqs.error}</Notice>
        : reqs.data?.length === 0 ? <Empty>Nothing here.</Empty>
        : reqs.data?.map((r) => (
          <RequestCard key={r.id} r={r} perspective="admin">
            {r.status === 'PENDING' && <Button variant="outline" className="text-destructive hover:text-destructive" disabled={action.busy} onClick={() => close(r)}>Close request</Button>}
          </RequestCard>
        ))}
    </div>
  )
}

/**
 * Save a Blob as a file. The link must be in the page and the URL kept alive for a moment,
 * otherwise Firefox/Safari (and some Edge setups) silently cancel the download.
 */
const saveFile = (blob, name) => {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url; a.download = name; a.style.display = 'none'
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 60_000)
}

/** Turn credentials into a CSV for a mail merge. BOM so Excel opens it as UTF-8. */
const downloadCredentials = (rows, name) => {
  const esc = (v) => (v == null ? '' : /[",\n]/.test(v) ? `"${String(v).replaceAll('"', '""')}"` : v)
  const csv = ['room,name,roll_no,email,password', ...rows.map((c) => [c.room, c.name, c.rollNo, c.email, c.password].map(esc).join(','))].join('\n')
  saveFile(new Blob(['\ufeff' + csv + '\n'], { type: 'text/csv;charset=utf-8' }), name)
}

const today = () => new Date().toISOString().slice(0, 10)

export function AdminAllocation() {
  const action = useAction()
  const [file, setFile] = useState(null)
  const [result, setResult] = useState(null)
  const doImport = (e) => {
    e.preventDefault()
    const fd = new FormData(); fd.append('file', file)
    action.run(() => api('/api/admin/allocations/import', { method: 'POST', body: fd }),
      (r) => `Imported ${r.rows} rows: ${r.created} new students, ${r.updated} updated, ${r.moved} changed rooms.`)
      .then((r) => { if (r) { setResult(r); if (r.credentials?.length) downloadCredentials(r.credentials, `student-passwords-${today()}.csv`) } })
  }
  const doExport = () => action.run(async () => {
    const res = await api('/api/admin/allocations/export', { raw: true })
    saveFile(await res.blob(), `room-allocation-${today()}.csv`)
  })
  const code = (t) => <code className="rounded bg-accent px-1 py-0.5 font-mono text-xs text-accent-foreground">{t}</code>
  return (
    <div className="grid max-w-3xl gap-5">
      <PageHeader title="Import / export" description="Load the college allocation sheet, send students their passwords, or download the current allocation." />
      <Card>
        <CardHeader>
          <CardTitle>Allocation sheet</CardTitle>
          <CardDescription className="leading-relaxed">
            Upload the college sheet as is: {code('Rooms for MT2026,Name,Roll Number')} (an {code('Email')} column is optional).
            Rooms look like {code('L103A')} (Lilavati, floor 1) or {code('B568A')} (Bhaskara, floor 5).
            Students are matched by roll number. Each <strong>new</strong> student gets their own random password.
            If any row is invalid, nothing is imported.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={doImport} className="grid gap-4">
            <Notice>{action.error}</Notice>
            <Notice kind="success">{action.notice}</Notice>
            {result?.credentials?.length > 0 && (
              <Notice kind="warning">
                <div className="grid gap-2">
                  <span><strong>{result.credentials.length} new passwords</strong> were downloaded as <code>student-passwords-{today()}.csv</code>.
                    This is the only copy: email each student their own row (mail merge), then delete the file.
                    Nothing downloaded? Use the button.</span>
                  <Button type="button" size="sm" className="justify-self-start"
                          onClick={() => downloadCredentials(result.credentials, `student-passwords-${today()}.csv`)}><Download /> Download passwords</Button>
                </div>
              </Notice>
            )}
            {result && result.created === 0 && (
              <Notice kind="info">
                No new students in this file: all {result.updated} already exist, so no passwords were created
                (existing students keep theirs). If the password file from an earlier upload was lost, use
                <strong> New passwords for students who haven't signed in</strong> below.
              </Notice>
            )}
            <Busy show={action.busy} title={`Importing ${file?.name ?? 'the sheet'} and creating passwords…`}>
              Usually a few seconds. If the server was asleep it can take up to a minute. Keep this page open.
            </Busy>
            <Input type="file" accept=".csv,text/csv" disabled={action.busy} onChange={(e) => { setFile(e.target.files[0]); setResult(null); action.setNotice(null); action.setError(null) }} required />
            <div className="flex flex-wrap gap-2">
              <Button disabled={action.busy || !file}>{action.busy ? <Loader2 className="animate-spin" /> : <Upload />} {action.busy ? 'Importing…' : 'Import'}</Button>
              <Button type="button" variant="outline" onClick={doExport} disabled={action.busy}><Download /> Download current allocation</Button>
            </div>
          </form>
        </CardContent>
      </Card>
      <RegeneratePasswords key={result ? JSON.stringify([result.created, result.updated]) + result.rows : 'start'} />
      <ResetPassword />
    </div>
  )
}

/** The password file was lost: new passwords for everyone still on a generated one. */
function RegeneratePasswords() {
  const stats = useApi('/api/admin/stats')
  const action = useAction()
  const [rows, setRows] = useState(null)
  const count = stats.data?.notSignedIn
  const run = () => {
    if (!confirm(`Create NEW passwords for ${count} student(s) who haven't signed in yet?\n\nTheir current passwords stop working, so email them the new file.`)) return
    setRows(null)
    action.run(() => api('/api/admin/students/reset-passwords-not-signed-in', { method: 'POST' }))
      .then((r) => { if (r) { setRows(r); if (r.length) downloadCredentials(r, `student-passwords-${today()}.csv`); stats.reload() } })
  }
  return (
    <Card>
      <CardHeader>
        <CardTitle>New passwords for students who haven't signed in</CardTitle>
        <CardDescription>
          Lost the password file, or it never downloaded? This gives every student who hasn't signed in and chosen their own password
          a new random one and downloads the file again. Students who already signed in are not affected.
        </CardDescription>
      </CardHeader>
      <CardContent className="grid gap-4">
        <Notice>{action.error}</Notice>
        <Busy show={action.busy} title="Creating new passwords…" />
        {rows && (rows.length
          ? <Notice kind="warning">
              <div className="grid gap-2">
                <span><strong>{rows.length} new passwords</strong> downloaded. The previous ones no longer work. Email each student their row.</span>
                <Button type="button" size="sm" className="justify-self-start" onClick={() => downloadCredentials(rows, `student-passwords-${today()}.csv`)}><Download /> Download passwords</Button>
              </div>
            </Notice>
          : <Notice kind="success">Every student has already signed in. Nothing to do.</Notice>)}
        <div className="flex flex-wrap items-center gap-3">
          <Button variant="outline" disabled={action.busy || !count} onClick={run}>
            {action.busy ? <Loader2 className="animate-spin" /> : <KeyRound />} Create new passwords
          </Button>
          <span className="text-sm text-muted-foreground">
            {stats.loading && !stats.data ? 'Counting…' : `${count ?? 0} student(s) haven't signed in yet`}
          </span>
        </div>
      </CardContent>
    </Card>
  )
}

/** A student lost the email: issue a new random password (they must change it again). */
function ResetPassword() {
  const action = useAction()
  const [roll, setRoll] = useState('')
  const [cred, setCred] = useState(null)
  const submit = (e) => {
    e.preventDefault()
    if (!confirm(`Give ${roll.trim()} a new password? Their current password stops working and they are signed out.`)) return
    setCred(null)
    action.run(() => api(`/api/admin/students/${encodeURIComponent(roll.trim())}/reset-password`, { method: 'POST' })).then((c) => c && setCred(c))
  }
  return (
    <Card>
      <CardHeader>
        <CardTitle>Reset a student's password</CardTitle>
        <CardDescription>For a student who lost the email or forgot their password. The new password is shown once.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={submit} className="grid gap-4">
          <Notice>{action.error}</Notice>
          <div className="flex flex-wrap gap-2">
            <Input className="max-w-xs" value={roll} onChange={(e) => setRoll(e.target.value)} placeholder="Roll number, e.g. MT2026XXX" required />
            <Button variant="outline" disabled={action.busy}>{action.busy ? <Loader2 className="animate-spin" /> : <KeyRound />} Reset password</Button>
          </div>
          <Busy show={action.busy} title="Creating a new password…" />
          {cred && (
            <Notice kind="success">
              New password for <strong>{cred.name}</strong> ({cred.rollNo}{cred.room ? `, ${cred.room}` : ''}):{' '}
              <code className="rounded bg-white px-1.5 py-0.5 font-mono font-semibold select-all">{cred.password}</code>
            </Notice>
          )}
        </form>
      </CardContent>
    </Card>
  )
}
