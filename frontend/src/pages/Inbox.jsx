import { Link } from 'react-router-dom'
import { api } from '../api'
import { useApi, useAction } from '../hooks'
import { useAuth } from '../auth'
import { Empty, Loading, Notice, PageHeader, RequestCard } from '../components'
import { useNewRequest } from '../new-request'
import { Button } from '@/components/ui/button'

/** Available swaps: open requests from other students that match my room. */
export default function Inbox() {
  const { user, refresh } = useAuth()
  const newRequest = useNewRequest()
  const incoming = useApi('/api/requests/incoming')
  const action = useAction()
  const reload = () => Promise.all([incoming.reload(), refresh()])

  const accept = (r) => {
    if (!confirm(`Swap your room ${user.room?.label} with ${r.createdBy.name} (${r.requesterCurrentRoom?.label})?\n\nThe rooms change immediately.`)) return
    action.run(() => api(`/api/requests/${r.id}/accept`, { method: 'POST' }), `Done! You are now in ${r.requesterCurrentRoom?.label}.`).then(reload)
  }
  const decline = (r) => confirm(`Decline ${r.createdBy.name}'s request for your room?`) &&
    action.run(() => api(`/api/requests/${r.id}/reject`, { method: 'POST' }), 'Request declined.').then(reload)

  return (
    <div className="grid gap-5">
      <PageHeader title="Available swaps" description="These students want a room like yours. Accepting one swaps your rooms immediately.">
        <Button variant="outline" asChild><Link to="/requests">Requests I answered</Link></Button>
      </PageHeader>
      <Notice>{action.error}</Notice>
      <Notice kind="success">{action.notice}</Notice>
      {incoming.loading && !incoming.data ? <Loading /> : incoming.error ? <Notice>{incoming.error}</Notice>
        : incoming.data.length === 0
          ? <Empty>No swaps match your room right now. Check back later, or{' '}
              <Button variant="link" className="h-auto p-0" onClick={() => newRequest.open()}>open your own request</Button>.</Empty>
          : incoming.data.map((r) => (
            <RequestCard key={r.id} r={r} perspective="incoming">
              <Button disabled={action.busy} onClick={() => accept(r)}>Accept swap</Button>
              {r.targetType === 'ROOM'
                ? <Button variant="outline" className="text-destructive hover:text-destructive" disabled={action.busy} onClick={() => decline(r)}>Decline</Button>
                : <span className="text-xs text-muted-foreground">Open to everyone who matches, so it can't be declined. Ignore it if you're not interested.</span>}
            </RequestCard>
          ))}
    </div>
  )
}
