import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth'
import Layout from './Layout'
import Login from './pages/Login'
import OAuthCallback from './pages/OAuthCallback'
import Dashboard from './pages/Dashboard'
import Browse from './pages/Browse'
import Inbox from './pages/Inbox'
import MyRequests from './pages/MyRequests'
import { Loading } from './components'

function Protected({ children }) {
  const { user, loading } = useAuth()
  if (loading) return <main className="mx-auto max-w-6xl px-4"><Loading /></main>
  if (!user) return <Navigate to="/login" replace />
  return children
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/oauth/callback" element={<OAuthCallback />} />
      <Route element={<Protected><Layout /></Protected>}>
        <Route index element={<Dashboard />} />
        <Route path="browse" element={<Browse />} />
        <Route path="inbox" element={<Inbox />} />
        <Route path="requests" element={<MyRequests />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
