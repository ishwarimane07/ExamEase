import { useCallback, useEffect, useRef, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  Bell,
  BookOpen,
  CalendarDays,
  CalendarRange,
  CheckCheck,
  Clock3,
  GraduationCap,
  LayoutDashboard,
  Lightbulb,
  LogOut,
  Menu,
  Sparkles,
  TrendingUp,
  UserCog,
  X
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import api from '../api/client'
import { timeLabel } from '../utils/date'

const navigation = [
  {
    section: 'Overview',
    items: [
      { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/exams', label: 'Examinations', icon: CalendarDays }
    ]
  },
  {
    section: 'Preparation',
    items: [
      { to: '/subjects', label: 'Subjects', icon: BookOpen },
      { to: '/progress', label: 'Progress', icon: TrendingUp },
      { to: '/recommendations', label: 'Recommendations', icon: Lightbulb }
    ]
  },
  {
    section: 'Study plan',
    items: [
      { to: '/timetable/generate', label: 'Plan Generator', icon: Sparkles },
      { to: '/timetable/daily', label: 'Daily Timetable', icon: Clock3 },
      { to: '/timetable/weekly', label: 'Weekly Calendar', icon: CalendarRange }
    ]
  }
]

const titles = {
  '/dashboard': 'Dashboard',
  '/exams': 'Examination Management',
  '/subjects': 'Subject Preparation',
  '/progress': 'Progress Tracking',
  '/recommendations': 'Smart Recommendations',
  '/timetable/generate': 'Study Plan Generator',
  '/timetable/daily': 'Daily Timetable',
  '/timetable/weekly': 'Weekly Calendar',
  '/profile': 'Profile & Settings'
}

function initials(name = '') {
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('') || 'S'
}

export default function Layout() {
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [bellOpen, setBellOpen] = useState(false)
  const [notifications, setNotifications] = useState({ items: [], unreadCount: 0 })
  const bellRef = useRef(null)

  const loadNotifications = useCallback(async () => {
    try {
      const { data } = await api.get('/notifications')
      setNotifications(data)
    } catch {
      // silently ignore: the page still works without notifications
    }
  }, [])

  useEffect(() => {
    loadNotifications()
  }, [loadNotifications, location.pathname])

  useEffect(() => {
    setSidebarOpen(false)
    setBellOpen(false)
  }, [location.pathname])

  useEffect(() => {
    const onClick = (event) => {
      if (bellRef.current && !bellRef.current.contains(event.target)) setBellOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  const markAllRead = async () => {
    await api.post('/notifications/read-all')
    setNotifications((current) => ({
      items: current.items.map((item) => ({ ...item, isRead: true })),
      unreadCount: 0
    }))
  }

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`)
    loadNotifications()
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  const title = titles[location.pathname] || 'ExamEase'

  return (
    <div className="app-shell">
      {sidebarOpen && <div className="sidebar-scrim" onClick={() => setSidebarOpen(false)} />}
      <aside className={`sidebar ${sidebarOpen ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <span className="brand-mark"><GraduationCap size={22} /></span>
          <div>
            <strong>ExamEase</strong>
            <small>Study smarter</small>
          </div>
          <button type="button" className="sidebar-close" onClick={() => setSidebarOpen(false)}>
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav">
          {navigation.map((group) => (
            <div className="nav-group" key={group.section}>
              <p className="nav-label">{group.section}</p>
              {group.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) => `nav-item ${isActive ? 'nav-active' : ''}`}
                >
                  <item.icon size={18} />
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <NavLink to="/profile" className="sidebar-user">
            <span className="avatar">{initials(user?.fullName)}</span>
            <span>
              <strong>{user?.fullName || 'Student'}</strong>
              <small>{user?.email}</small>
            </span>
          </NavLink>
          <button type="button" className="nav-item logout" onClick={handleLogout}>
            <LogOut size={18} /> <span>Log out</span>
          </button>
        </div>
      </aside>

      <div className="app-main">
        <header className="topbar">
          <button type="button" className="icon-btn menu-btn" onClick={() => setSidebarOpen(true)}>
            <Menu size={20} />
          </button>
          <div className="topbar-title">
            <h1>{title}</h1>
            <span>{new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}</span>
          </div>

          <div className="topbar-actions">
            <div className="bell-wrap" ref={bellRef}>
              <button
                type="button"
                className="icon-btn bell-btn"
                onClick={() => { setBellOpen((open) => !open); loadNotifications() }}
                aria-label="Notifications"
              >
                <Bell size={19} />
                {notifications.unreadCount > 0 && (
                  <span className="bell-dot">{notifications.unreadCount > 9 ? '9+' : notifications.unreadCount}</span>
                )}
              </button>

              {bellOpen && (
                <div className="notification-panel">
                  <div className="notification-head">
                    <div>
                      <h3>Notifications</h3>
                      <p>{notifications.unreadCount} unread</p>
                    </div>
                    <button type="button" onClick={markAllRead} className="text-btn">
                      <CheckCheck size={14} /> Mark all read
                    </button>
                  </div>
                  <div className="notification-list">
                    {notifications.items.length === 0 && (
                      <p className="notification-empty">No notifications yet.</p>
                    )}
                    {notifications.items.slice(0, 8).map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        className={`notification-item ${item.isRead ? '' : 'unread'}`}
                        onClick={() => markRead(item.id)}
                      >
                        <span className="notif-dot" />
                        <span>
                          <strong>{item.title}</strong>
                          <small>{item.message}</small>
                          <em>{item.type?.replaceAll('_', ' ').toLowerCase()} · {timeLabel(item.createdAt?.slice(11, 16))}</em>
                        </span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <NavLink to="/profile" className="topbar-user" title="Profile and settings">
              <span className="avatar avatar-sm">{initials(user?.fullName)}</span>
              <span className="topbar-user-name">{user?.fullName?.split(' ')[0]}</span>
            </NavLink>
          </div>
        </header>

        <main className="page">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
