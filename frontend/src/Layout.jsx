import { NavLink, Outlet } from 'react-router-dom'
import { LogOut, Plus } from 'lucide-react'
import { useAuth } from './auth'
import { useNewRequest } from './new-request'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

const Item = ({ to, end, children }) => (
  <NavLink to={to} end={end}
           className={({ isActive }) => cn('rounded-md px-3 py-1.5 text-sm font-medium text-muted-foreground transition-colors hover:bg-muted hover:text-foreground',
             isActive && 'bg-accent text-accent-foreground hover:bg-accent hover:text-accent-foreground')}>
    {children}
  </NavLink>
)

export default function Layout() {
  const { user, logout } = useAuth()
  const newRequest = useNewRequest()
  const admin = user?.role === 'ADMIN'
  return (
    <div className="min-h-svh">
      <header className="sticky top-0 z-40 border-b bg-white/90 backdrop-blur">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-5 gap-y-2 px-4 py-2.5">
          <NavLink to="/" className="flex items-center gap-2 font-semibold">
            <span className="rounded-md bg-primary px-2 py-1 text-[11px] font-extrabold tracking-wider text-primary-foreground">IIITB</span>
            Hostel Swap
          </NavLink>
          <nav className="order-last flex w-full flex-wrap gap-1 md:order-none md:w-auto md:flex-1">
            {admin ? <>
              <Item to="/admin" end>Overview</Item>
              <Item to="/admin/requests">Requests</Item>
              <Item to="/admin/allocation">Import / export</Item>
              <Item to="/browse">Hostels</Item>
            </> : <>
              <Item to="/" end>Home</Item>
              <Item to="/inbox">Available swaps</Item>
              <Item to="/requests" end>My requests</Item>
              <Item to="/browse">Hostels</Item>
              <Item to="/history">History</Item>
            </>}
          </nav>
          <div className="ml-auto flex items-center gap-3">
            {!admin && <Button size="sm" onClick={() => newRequest.open()}><Plus /> New request</Button>}
            <NavLink to="/account" className="hidden text-right leading-tight sm:block" title="Account">
              <div className="text-sm font-medium">{user?.name}</div>
              <div className="text-xs text-muted-foreground">{user?.rollNo}</div>
            </NavLink>
            <Button variant="ghost" size="icon-sm" onClick={logout} title="Log out" aria-label="Log out"><LogOut /></Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 pt-6 pb-12"><Outlet /></main>
    </div>
  )
}
