import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Building2, DoorOpen, Layers, UserRound } from 'lucide-react'
import { api } from './api'
import { useAuth } from './auth'
import { useApi, useAction } from './hooks'
import { Notice } from './components'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { cn } from '@/lib/utils'

const TYPES = [
  { value: 'HOSTEL', label: 'Cross block', help: 'Any room in a hostel', icon: Building2 },
  { value: 'FLOOR', label: 'Specific floor', help: 'Any room on one floor', icon: Layers },
  { value: 'ROOM', label: 'Specific room', help: 'One room; its occupant decides', icon: DoorOpen },
  { value: 'STUDENT', label: 'Specific student', help: 'Ask by roll number', icon: UserRound },
]

const NewRequestContext = createContext({ open: () => {} })

/** useNewRequest().open({ type, hostel, floor, room }) opens the "New request" dialog, optionally pre-filled. */
export const useNewRequest = () => useContext(NewRequestContext)

export function NewRequestProvider({ children }) {
  const [prefill, setPrefill] = useState(null) // null = closed
  const open = useCallback((p = {}) => setPrefill({ ...p, key: Date.now() }), [])
  const value = useMemo(() => ({ open }), [open])
  return (
    <NewRequestContext.Provider value={value}>
      {children}
      <Dialog open={!!prefill} onOpenChange={(o) => !o && setPrefill(null)}>
        <DialogContent className="sm:max-w-lg">
          {prefill && <NewRequestForm key={prefill.key} prefill={prefill} onDone={() => setPrefill(null)} />}
        </DialogContent>
      </Dialog>
    </NewRequestContext.Provider>
  )
}

function NewRequestForm({ prefill, onDone }) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const hostels = useApi('/api/hostels')
  const action = useAction()
  const [type, setType] = useState(prefill.type || 'HOSTEL')
  const [hostel, setHostel] = useState(prefill.hostel || '')
  const [floor, setFloor] = useState(prefill.floor != null ? String(prefill.floor) : '')
  const [room, setRoom] = useState(prefill.room || '')
  const [rollNo, setRollNo] = useState('')
  const rooms = useApi(type === 'ROOM' && hostel && floor !== '' ? `/api/hostels/${hostel}/floors/${floor}` : null)
  const h = hostels.data?.find((x) => x.hostel === hostel)

  const ready = type === 'STUDENT' ? rollNo.trim() !== ''
    : hostel && (type === 'HOSTEL' || floor !== '') && (type !== 'ROOM' || room)

  const submit = async (e) => {
    e.preventDefault()
    const body = type === 'STUDENT'
      ? { targetRollNo: rollNo.trim() }
      : { toHostel: hostel, toFloor: type === 'HOSTEL' ? null : Number(floor), toRoom: type === 'ROOM' ? room : null }
    const r = await action.run(() => api('/api/requests', { method: 'POST', body }))
    if (r) { onDone(); navigate('/requests', { state: { created: r } }) }
  }

  return (
    <form onSubmit={submit} className="grid gap-5">
      <DialogHeader>
        <DialogTitle>New swap request</DialogTitle>
        <DialogDescription>
          You are in <span className="font-semibold text-foreground">{user.room?.label}</span> ({user.room?.hostelName}, floor {user.room?.floor}).
          Students in a matching room can accept, and the rooms swap at once.
        </DialogDescription>
      </DialogHeader>

      <RadioGroup value={type} onValueChange={(v) => { setType(v); setRoom('') }} className="grid grid-cols-2 gap-2">
        {TYPES.map(({ value, label, help, icon: Icon }) => (
          <Label key={value} htmlFor={`type-${value}`}
                 className={cn('flex cursor-pointer flex-col items-start gap-1 rounded-lg border p-3 font-normal transition-colors hover:bg-muted/60',
                   type === value && 'border-primary bg-accent ring-1 ring-primary')}>
            <RadioGroupItem id={`type-${value}`} value={value} className="sr-only" />
            <span className="flex items-center gap-2 font-medium"><Icon className="size-4 text-primary" />{label}</span>
            <span className="text-xs text-muted-foreground">{help}</span>
          </Label>
        ))}
      </RadioGroup>

      {type === 'STUDENT' ? (
        <div className="grid gap-2">
          <Label htmlFor="roll">Student roll number</Label>
          <Input id="roll" value={rollNo} onChange={(e) => setRollNo(e.target.value)} placeholder="MT2026XXX" autoFocus />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="grid gap-2">
            <Label>Hostel</Label>
            <Select value={hostel} onValueChange={(v) => { setHostel(v); setFloor(''); setRoom('') }}>
              <SelectTrigger className="w-full"><SelectValue placeholder={hostels.loading ? 'Loading…' : 'Choose hostel'} /></SelectTrigger>
              <SelectContent>
                {hostels.data?.map((x) => <SelectItem key={x.hostel} value={x.hostel}>{x.name}</SelectItem>)}
              </SelectContent>
            </Select>
          </div>
          {type !== 'HOSTEL' && (
            <div className="grid gap-2">
              <Label>Floor</Label>
              <Select value={floor} onValueChange={(v) => { setFloor(v); setRoom('') }} disabled={!h}>
                <SelectTrigger className="w-full"><SelectValue placeholder="Choose floor" /></SelectTrigger>
                <SelectContent>
                  {h?.floors.map((f) => <SelectItem key={f.floor} value={String(f.floor)}>{f.floor === 0 ? 'Ground floor' : `Floor ${f.floor}`}</SelectItem>)}
                </SelectContent>
              </Select>
            </div>
          )}
          {type === 'ROOM' && (
            <div className="grid gap-2 sm:col-span-2">
              <Label>Room</Label>
              <Select value={room} onValueChange={setRoom} disabled={floor === '' || !rooms.data}>
                <SelectTrigger className="w-full"><SelectValue placeholder={floor === '' ? 'Choose a floor first' : 'Choose room'} /></SelectTrigger>
                <SelectContent>
                  {rooms.data?.map((r) => (
                    <SelectItem key={r.room} value={r.room} disabled={r.student.rollNo === user.rollNo}>
                      <span className="font-mono font-semibold">{r.label}</span> <span className="text-muted-foreground">{r.student.name}</span>
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          )}
        </div>
      )}

      <Notice>{action.error}</Notice>
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onDone}>Cancel</Button>
        <Button type="submit" disabled={!ready || action.busy}>{action.busy ? 'Sending…' : 'Send request'}</Button>
      </DialogFooter>
    </form>
  )
}
