import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { api } from '../api'
import { useApi, useAction } from '../hooks'
import { Empty, Loading, Notice, PageHeader, RequestCard } from '../components'
import { useNewRequest } from '../new-request'
import { Button } from '@/components/ui/button'

export default function MyRequests() {
  const location = useLocation()
  const newRequest = useNewRequest()
  const mine = useApi('/api/requests/mine')
  const responded = useApi('/api/requests/responded')
  const action = useAction()
  const created = location.state?.created

  // the dialog navigates here after sending; reload when that happens while this page is open
  useEffect(() => { if (created) mine.reload() }, [location.key]) // eslint-disable-line react-hooks/exhaustive-deps

  const cancel = (r) => confirm('Cancel this request?') &&
    action.run(() => api(`/api/requests/${r.id}/cancel`, { method: 'POST' }), 'Request cancelled.').then(mine.reload)

  const open = mine.data?.filter((r) => r.status === 'PENDING') || []
  const closed = mine.data?.filter((r) => r.status !== 'PENDING') || []

  return (
    <div className="grid gap-5">
      <PageHeader title="My requests" description="You can have one open request at a time.">
        {mine.data && open.length === 0 && <Button onClick={() => newRequest.open()}><Plus /> New request</Button>}
      </PageHeader>
      {created && !action.notice && <Notice kind="success">Request sent: {created.targetLabel}. Matching students will see it in Available swaps.</Notice>}
      <Notice>{action.error}</Notice>
      <Notice kind="success">{action.notice}</Notice>
      {mine.loading && !mine.data ? <Loading /> : mine.error ? <Notice>{mine.error}</Notice> : <>
        {open.length === 0 && <Empty>No open request.</Empty>}
        {open.map((r) => (
          <RequestCard key={r.id} r={r}>
            <Button variant="outline" disabled={action.busy} onClick={() => cancel(r)}>Cancel request</Button>
          </RequestCard>
        ))}
        {closed.length > 0 && <><h3 className="mt-2 font-semibold">Earlier requests</h3>{closed.map((r) => <RequestCard key={r.id} r={r} />)}</>}
      </>}
      {responded.data?.length > 0 && <>
        <h3 className="mt-2 font-semibold">Requests I answered</h3>
        {responded.data.map((r) => <RequestCard key={r.id} r={r} perspective="incoming" />)}
      </>}
    </div>
  )
}
