import { Link } from 'react-router-dom'
import { ArrowRight, Inbox as InboxIcon, Plus, Send } from 'lucide-react'
import { useApi } from '../hooks'
import { DeadlineBanner, floorName, Loading, Notice, RequestCard } from '../components'
import { useNewRequest } from '../new-request'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

const Stat = ({ to, icon: Icon, value, label }) => (
  <Link to={to} className="group">
    <Card className="gap-2 py-5 transition-shadow group-hover:shadow-md">
      <CardContent className="flex items-center gap-4">
        <div className="grid size-11 place-items-center rounded-lg bg-accent text-accent-foreground"><Icon className="size-5" /></div>
        <div className="flex-1">
          <div className="text-2xl font-bold text-primary">{value}</div>
          <div className="text-sm text-muted-foreground">{label}</div>
        </div>
        <ArrowRight className="size-4 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </CardContent>
    </Card>
  </Link>
)

export default function Dashboard() {
  const { data, error, loading } = useApi('/api/me/dashboard')
  const newRequest = useNewRequest()
  if (loading && !data) return <Loading />
  if (error) return <Notice>{error}</Notice>
  const { me, settings, incoming, openRequest } = data
  const room = me.room
  const canRequest = room && !openRequest && settings.windowOpen
  return (
    <div className="grid gap-6">
      <DeadlineBanner settings={settings} />
      <Card className="overflow-hidden bg-gradient-to-br from-white from-50% to-accent py-0">
        <CardContent className="flex flex-wrap items-center justify-between gap-6 p-6">
          <div>
            <p className="text-sm text-muted-foreground">Hello, {me.name} · {me.rollNo}</p>
            <h2 className="mt-1 text-sm font-medium">Your room</h2>
            {room ? <>
              <div className="font-mono text-5xl font-extrabold tracking-tight text-primary">{room.label}</div>
              <p className="mt-1 text-muted-foreground">{room.hostelName} · {floorName(room.floor)}</p>
            </> : <p className="mt-2">No room allocated yet. Contact the hostel office.</p>}
          </div>
          <div className="flex flex-col gap-2">
            {canRequest && <Button size="lg" onClick={() => newRequest.open()}><Plus /> New swap request</Button>}
            <Button variant="outline" asChild><Link to="/account">View profile</Link></Button>
          </div>
        </CardContent>
      </Card>
      <div className="grid gap-4 sm:grid-cols-2">
        <Stat to="/inbox" icon={InboxIcon} value={incoming} label="available swaps matching your room" />
        <Stat to="/requests" icon={Send} value={openRequest ? 1 : 0} label="open request of yours" />
      </div>
      {openRequest && <div className="grid gap-3">
        <h3 className="font-semibold">Your open request</h3>
        <RequestCard r={openRequest} />
      </div>}
      <Card>
        <CardHeader>
          <CardTitle>How it works</CardTitle>
          <CardDescription>One open request at a time. Every swap is kept in your history.</CardDescription>
        </CardHeader>
        <CardContent>
          <ol className="grid gap-3 text-sm sm:grid-cols-3">
            {[
              ['Ask', <>Open a <strong>new request</strong> for the other hostel, a floor, a room or a student.</>],
              ['Match', <>Students whose room matches see it in <Link className="text-primary underline-offset-4 hover:underline" to="/inbox">Available swaps</Link>. A requested room's occupant can reject it.</>],
              ['Swap', <>When someone <strong>accepts</strong>, the two rooms swap immediately and you can ask again.</>],
            ].map(([title, text], i) => (
              <li key={title} className="flex gap-3">
                <span className="grid size-7 shrink-0 place-items-center rounded-full bg-primary text-xs font-bold text-primary-foreground">{i + 1}</span>
                <div><div className="font-medium">{title}</div><div className="text-muted-foreground">{text}</div></div>
              </li>
            ))}
          </ol>
        </CardContent>
      </Card>
    </div>
  )
}
