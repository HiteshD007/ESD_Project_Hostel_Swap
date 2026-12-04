import { useEffect, useState } from 'react'
import { useApi } from '../hooks'
import { useAuth } from '../auth'
import { Loading, Notice, PageHeader } from '../components'
import { useNewRequest } from '../new-request'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { cn } from '@/lib/utils'

export default function Browse() {
  const { user } = useAuth()
  const newRequest = useNewRequest()
  const hostels = useApi('/api/hostels')
  const [hostel, setHostel] = useState(null)
  const [floor, setFloor] = useState(null)

  useEffect(() => {
    if (hostels.data && hostel == null) {
      const mine = user?.room
      const h = hostels.data.find((x) => x.hostel === mine?.hostel) || hostels.data[0]
      setHostel(h.hostel)
      setFloor(mine?.hostel === h.hostel ? mine.floor : h.floors[0]?.floor ?? null)
    }
  }, [hostels.data, hostel, user])

  const rooms = useApi(hostel && floor != null ? `/api/hostels/${hostel}/floors/${floor}` : null)
  if (hostels.loading && !hostels.data) return <Loading />
  if (hostels.error) return <Notice>{hostels.error}</Notice>
  const h = hostels.data.find((x) => x.hostel === hostel)
  const isStudent = user?.role === 'STUDENT'
  const myRoom = user?.room

  return (
    <div className="grid gap-5">
      <PageHeader title="Hostels" description="Who lives where. Pick a room to ask its occupant for a swap." />
      <Tabs value={hostel ?? ''} onValueChange={(v) => { const x = hostels.data.find((y) => y.hostel === v); setHostel(v); setFloor(x.floors[0]?.floor ?? null) }}>
        <TabsList className="h-10">
          {hostels.data.map((x) => (
            <TabsTrigger key={x.hostel} value={x.hostel} className="px-4">
              {x.name} <span className="text-xs text-muted-foreground">{x.rooms}</span>
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>
      {h && (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap gap-1.5">
            {h.floors.map((f) => (
              <Button key={f.floor} size="sm" variant={f.floor === floor ? 'default' : 'outline'} className="rounded-full" onClick={() => setFloor(f.floor)}>
                {f.floor === 0 ? 'Ground' : `Floor ${f.floor}`}
              </Button>
            ))}
          </div>
          {isStudent && (
            <div className="flex flex-wrap gap-2">
              {myRoom?.hostel !== hostel &&
                <Button variant="outline" size="sm" onClick={() => newRequest.open({ type: 'HOSTEL', hostel })}>Any room in {h.name}</Button>}
              {floor != null && !(myRoom?.hostel === hostel && myRoom?.floor === floor) &&
                <Button variant="outline" size="sm" onClick={() => newRequest.open({ type: 'FLOOR', hostel, floor })}>Any room on this floor</Button>}
            </div>
          )}
        </div>
      )}
      {rooms.loading && !rooms.data ? <Loading /> : rooms.error ? <Notice>{rooms.error}</Notice> : (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          {rooms.data?.map((r) => {
            const mine = myRoom?.hostel === hostel && myRoom?.room === r.room
            return (
              <div key={r.room} className={cn('flex min-h-28 flex-col gap-1 rounded-lg border bg-card p-3 shadow-xs transition-shadow hover:shadow-sm',
                mine && 'border-primary bg-accent ring-1 ring-primary')}>
                <div className="font-mono text-sm font-bold text-primary">{r.label}</div>
                <div className="flex-1 text-sm" title={r.student.rollNo}>{r.student.name}</div>
                {mine ? <Badge variant="success" className="self-start">You</Badge> : isStudent && (
                  <Button variant="link" size="sm" className="h-auto self-start p-0"
                          onClick={() => newRequest.open({ type: 'ROOM', hostel, floor, room: r.room })}>Request swap</Button>
                )}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
