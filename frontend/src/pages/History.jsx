import { ArrowRight } from 'lucide-react'
import { fmtDate } from '../api'
import { useApi } from '../hooks'
import { useAuth } from '../auth'
import { Empty, Loading, Notice, PageHeader, RoomTag } from '../components'
import { Card } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'

/** Accepted requests where I was either side. */
export default function History() {
  const { user } = useAuth()
  const { data, error, loading } = useApi('/api/history/me')
  return (
    <div className="grid gap-5">
      <PageHeader title="Room history" description="Every swap you were part of." />
      {loading && !data ? <Loading /> : error ? <Notice>{error}</Notice> : data.length === 0
        ? <Empty>No swaps yet. Your current room is from the initial allocation.</Empty>
        : (
          <Card className="py-0">
            <Table>
              <TableHeader>
                <TableRow><TableHead className="pl-5">When</TableHead><TableHead>Room change</TableHead><TableHead>Swapped with</TableHead></TableRow>
              </TableHeader>
              <TableBody>
                {data.map((r) => {
                  const iAsked = r.createdBy.rollNo === user.rollNo
                  const other = iAsked ? r.acceptedBy : r.createdBy
                  return (
                    <TableRow key={r.id}>
                      <TableCell className="pl-5 text-muted-foreground">{fmtDate(r.resolvedAt)}</TableCell>
                      <TableCell>
                        <div className="flex items-center gap-2">
                          <RoomTag room={iAsked ? r.fromRoom : r.receivedRoom} /><ArrowRight className="size-3.5 text-muted-foreground" /><RoomTag room={iAsked ? r.receivedRoom : r.fromRoom} />
                        </div>
                      </TableCell>
                      <TableCell>{other?.name} <span className="text-muted-foreground">{other?.rollNo}</span></TableCell>
                    </TableRow>
                  )
                })}
              </TableBody>
            </Table>
          </Card>
        )}
    </div>
  )
}
