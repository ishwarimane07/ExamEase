import { Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import Layout from './components/Layout'
import Landing from './pages/Landing'
import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Exams from './pages/Exams'
import Subjects from './pages/Subjects'
import Generator from './pages/Generator'
import DailyTimetable from './pages/DailyTimetable'
import WeeklyCalendar from './pages/WeeklyCalendar'
import Progress from './pages/Progress'
import Recommendations from './pages/Recommendations'
import Profile from './pages/Profile'
import NotFound from './pages/NotFound'

function ProtectedRoute() {
  const { token, loading } = useAuth()
  if (loading) {
    return (
      <div className="screen-loader">
        <div className="loader-ring" />
        <p>Preparing your study space...</p>
      </div>
    )
  }
  return token ? <Outlet /> : <Navigate to="/login" replace />
}

function PublicOnly({ children }) {
  const { token, loading } = useAuth()
  if (loading) return <div className="screen-loader"><div className="loader-ring" /></div>
  return token ? <Navigate to="/dashboard" replace /> : children
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<PublicOnly><Login /></PublicOnly>} />
      <Route path="/register" element={<PublicOnly><Register /></PublicOnly>} />

      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/exams" element={<Exams />} />
          <Route path="/subjects" element={<Subjects />} />
          <Route path="/timetable/generate" element={<Generator />} />
          <Route path="/timetable/daily" element={<DailyTimetable />} />
          <Route path="/timetable/weekly" element={<WeeklyCalendar />} />
          <Route path="/progress" element={<Progress />} />
          <Route path="/recommendations" element={<Recommendations />} />
          <Route path="/profile" element={<Profile />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}
