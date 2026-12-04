import { AlertCircle, ArrowRight, CheckCircle2, Info, Loader2, Megaphone, TriangleAlert } from 'lucide-react'
import { fmtDate } from './api'
import { Alert as UiAlert, AlertDescription } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

const STATUS = {
  PENDING: ['info', 'Pending'],
  ACCEPTED: ['success', 'Accepted · swapped'],
  REJECTED: ['destructive', 'Rejected'],
  CANCELLED: ['muted', 'Cancelled'],
  CLOSED: ['muted', 'Closed'],
}
export const STATUS_LABEL = Object.fromEntries(Object.entries(STATUS).map(([k, [, v]]) => [k, v]))

export const StatusBadge = ({ status }) => {
  const [variant, text] = STATUS[status] || ['muted', status]
  return <Badge variant={variant}>{text}</Badge>
}

const ALERT_ICON = { destructive: AlertCircle, success: CheckCircle2, warning: TriangleAlert, info: Info }
/** Shows nothing when there is no message. kind: destructive | success | warning | info */
export const Notice = ({ kind = 'destructive', icon, children }) => {
  if (!children) return null
  const Icon = icon || ALERT_ICON[kind] || Info
  return (
    <UiAlert variant={kind}>
      <Icon />
      <AlertDescription>{children}</AlertDescription>
    </UiAlert>
  )
}

export const Loading = ({ className }) => (
  <div className={cn('flex items-center gap-2 py-8 text-sm text-muted-foreground', className)}>
    <Loader2 className="size-4 animate-spin" /> Loading…
  </div>
)

/** Prominent "working on it" panel with an indeterminate progress bar. Renders nothing when not busy. */
export const Busy = ({ show, title, children }) => !show ? null : (
  <div role="status" aria-live="polite" className="overflow-hidden rounded-lg border border-primary/25 bg-accent">
    <div className="flex items-start gap-3 p-4">
      <Loader2 className="mt-0.5 size-5 shrink-0 animate-spin text-primary" />
      <div className="text-sm">
        <div className="font-medium text-accent-foreground">{title}</div>
        {children && <div className="mt-0.5 text-muted-foreground">{children}</div>}
      </div>
    </div>
    <div className="h-1 w-full bg-primary/15">
      <div className="h-full w-1/3 animate-[busy_1.2s_ease-in-out_infinite] rounded-full bg-primary" />
    </div>
  </div>
)

export const PageHeader = ({ title, description, children }) => (
  <div className="flex flex-wrap items-end justify-between gap-3">
    <div>
      <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
      {description && <p className="mt-1 text-sm text-muted-foreground">{description}</p>}
    </div>
    {children && <div className="flex flex-wrap gap-2">{children}</div>}
  </div>
)

export const Empty = ({ children }) => (
  <Card className="border-dashed shadow-none">
    <CardContent className="py-10 text-center text-sm text-muted-foreground">{children}</CardContent>
  </Card>
)

export const RoomTag = ({ room }) => room
  ? <span className="rounded-md bg-accent px-1.5 py-0.5 font-mono text-[0.85em] font-semibold text-accent-foreground"
          title={`${room.hostelName}, floor ${room.floor}`}>{room.label}</span>
  : <span className="text-muted-foreground">—</span>

export const Person = ({ s }) => s
  ? <span><span className="font-medium">{s.name}</span> <span className="text-muted-foreground">{s.rollNo}</span></span>
  : null

export const floorName = (f) => (f === 0 ? 'Ground floor' : `Floor ${f}`)

/** Raised -> accepted by a student (rooms swap at that moment). */
export function Steps({ status }) {
  if (status !== 'PENDING' && status !== 'ACCEPTED') return null
  const done = status === 'ACCEPTED'
  const step = (label, state) => (
    <div className="flex items-center gap-2">
      <span className={cn('grid size-5 place-items-center rounded-full border text-[10px] font-semibold',
        state === 'done' && 'border-success bg-success text-white',
        state === 'current' && 'border-primary text-primary',
        state === 'todo' && 'border-input text-muted-foreground')}>
        {state === 'done' ? '✓' : '2'}
      </span>
      <span className={cn('text-xs', state === 'done' ? 'text-success' : state === 'current' ? 'font-medium text-primary' : 'text-muted-foreground')}>{label}</span>
    </div>
  )
  return (
    <div className="mt-4 flex items-center gap-3">
      {step('Request raised', 'done')}
      <div className={cn('h-px flex-1', done ? 'bg-success' : 'bg-border')} />
      {step('Accepted · rooms swapped', done ? 'done' : 'current')}
    </div>
  )
}

/**
 * perspective: 'mine' (I raised it), 'incoming' (someone else raised it, I may answer it)
 * or 'admin' (hostel office view of both sides).
 */
export function RequestCard({ r, children, perspective = 'mine' }) {
  const open = r.status === 'PENDING'
  const verb = r.status === 'REJECTED' ? 'Rejected' : 'Accepted'
  return (
    <Card className="gap-0 py-5">
      <CardContent className="space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="text-[0.95rem]">
            {perspective === 'mine'
              ? <span className="font-semibold">{r.targetLabel}</span>
              : <><Person s={r.createdBy} /> wants <span className="font-semibold">{r.targetLabel}</span></>}
            {r.targetOccupant && <span className="text-muted-foreground"> ({r.targetOccupant.name})</span>}
          </div>
          <StatusBadge status={r.status} />
        </div>
        <div className="space-y-1 text-sm">
          {perspective === 'admin' ? (
            r.status === 'ACCEPTED' ? (
              <div className="flex flex-wrap items-center gap-2">
                <Person s={r.createdBy} /> <ArrowRight className="size-3.5 text-muted-foreground" /> <RoomTag room={r.receivedRoom} />
                <span className="text-muted-foreground">·</span>
                <Person s={r.acceptedBy} /> <ArrowRight className="size-3.5 text-muted-foreground" /> <RoomTag room={r.fromRoom} />
              </div>
            ) : (
              <div>
                {open ? 'Currently in' : 'From'} <RoomTag room={open ? r.requesterCurrentRoom : r.fromRoom} />
                {r.status === 'REJECTED' && r.acceptedBy && <span className="text-muted-foreground"> · rejected by {r.acceptedBy.name} ({r.acceptedBy.rollNo})</span>}
              </div>
            )
          ) : perspective === 'incoming' && open ? (
            <div>You would move to <RoomTag room={r.requesterCurrentRoom} /> <span className="text-muted-foreground">({r.requesterCurrentRoom?.hostelName}, {floorName(r.requesterCurrentRoom?.floor)})</span></div>
          ) : (
            <div className="flex flex-wrap items-center gap-2">From <RoomTag room={r.fromRoom} />{r.receivedRoom && <><ArrowRight className="size-3.5 text-muted-foreground" /><RoomTag room={r.receivedRoom} /></>}</div>
          )}
          {r.acceptedBy && perspective === 'mine' && <div className="text-muted-foreground">{verb} by {r.acceptedBy.name} ({r.acceptedBy.rollNo})</div>}
          <div className="text-xs text-muted-foreground">Raised {fmtDate(r.createdAt)}{r.resolvedAt && ` · closed ${fmtDate(r.resolvedAt)}`}</div>
        </div>
        <Steps status={r.status} />
        {children && <div className="flex flex-wrap items-center gap-2 pt-1">{children}</div>}
      </CardContent>
    </Card>
  )
}

export function DeadlineBanner({ settings }) {
  if (!settings) return null
  const { requestDeadline, windowOpen, announcement } = settings
  return (
    <>
      {announcement && <Notice kind="info" icon={Megaphone}>{announcement}</Notice>}
      {requestDeadline && (windowOpen
        ? <Notice kind="info">Swap window closes on <strong>{fmtDate(requestDeadline)}</strong>.</Notice>
        : <Notice kind="warning">The swap window closed on <strong>{fmtDate(requestDeadline)}</strong>. Requests can no longer be raised or accepted. Contact the hostel office.</Notice>)}
    </>
  )
}
