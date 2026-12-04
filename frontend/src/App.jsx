import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { useAuth } from './auth'
import Layout from './Layout'
import Login from './pages/Login'
import OAuthCallback from './pages/OAuthCallback'
import Dashboard from './pages/Dashboard'
import Browse from './pages/Browse'
import Inbox from './pages/Inbox'
import MyRequests from './pages/MyRequests'
import History from './pages/History'
import Account from './pages/Account'
import { AdminOverview, AdminRequests, AdminAllocation } from './pages/Admin'
import { Loading } from './components'

function Protected({ admin, children }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <main className="mx-auto max-w-6xl px-4"><Loading /></main>
  if (!user) return <Navigate to="/login" replace />
  // still on the emailed password: only the Account page (change password) is usable
  if (user.mustChangePassword && location.pathname !== '/account') return <Navigate to="/account" replace />
  if (admin && user.role !== 'ADMIN') return <Navigate to="/" replace />
  return children
}

function Home() {
  const { user } = useAuth()
  return user?.role === 'ADMIN' ? <Navigate to="/admin" replace /> : <Dashboard />
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/oauth/callback" element={<OAuthCallback />} />
      <Route element={<Protected><Layout /></Protected>}>
        <Route index element={<Home />} />
        <Route path="browse" element={<Browse />} />
        <Route path="inbox" element={<Inbox />} />
        <Route path="requests" element={<MyRequests />} />
        <Route path="history" element={<History />} />
        <Route path="account" element={<Account />} />
        <Route path="admin" element={<Protected admin><AdminOverview /></Protected>} />
        <Route path="admin/requests" element={<Protected admin><AdminRequests /></Protected>} />
        <Route path="admin/allocation" element={<Protected admin><AdminAllocation /></Protected>} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
