import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  BookOpenCheck,
  CalendarClock,
  CheckCircle2,
  Download,
  KeyRound,
  LogOut,
  Mail,
  Save,
  Settings2,
  ShieldCheck,
  UserRound
} from 'lucide-react'
import api, { apiError, downloadPdf } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import {
  Badge,
  Card,
  ErrorNote,
  Field,
  PageHeader,
  Spinner
} from '../components/ui'
import { formatDate } from '../utils/date'

const initialPreferences = {
  dailyStudyHours: 5,
  weekendStudyHours: 6,
  preferredStartTime: '08:00',
  preferredEndTime: '22:00',
  sessionLengthMinutes: 60,
  breakDurationMinutes: 15,
  revisionDaysBeforeExam: 2,
  includeWeekends: true,
  reminderMinutesBefore: 30,
  notificationsEnabled: true,
  preferredStudyPeriod: 'MORNING'
}

export default function Profile() {
  const { user, updateUser, logout } = useAuth()
  const { push } = useToast()
  const navigate = useNavigate()

  const [profile, setProfile] = useState(null)
  const [preferences, setPreferences] = useState(initialPreferences)
  const [loading, setLoading] = useState(true)
  const [profileError, setProfileError] = useState('')
  const [passwordError, setPasswordError] = useState('')
  const [prefError, setPrefError] = useState('')
  const [savingProfile, setSavingProfile] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)
  const [savingPrefs, setSavingPrefs] = useState(false)
  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
  })

  const load = useCallback(async () => {
    try {
      const [profileResponse, prefResponse] = await Promise.all([
        api.get('/users/profile'),
        api.get('/preferences')
      ])
      setProfile(profileResponse.data)
      setPreferences({ ...initialPreferences, ...prefResponse.data })
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setLoading(false)
    }
  }, [push])

  useEffect(() => {
    load()
  }, [load])

  const updateProfileField = (event) => {
    setProfile((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  const updatePreferenceField = (event) => {
    const { name, value, type, checked } = event.target
    setPreferences((current) => ({
      ...current,
      [name]: type === 'checkbox'
        ? checked
        : ['dailyStudyHours', 'weekendStudyHours', 'sessionLengthMinutes', 'breakDurationMinutes',
          'revisionDaysBeforeExam', 'reminderMinutesBefore'].includes(name)
          ? Number(value)
          : value
    }))
  }

  const saveProfile = async (event) => {
    event.preventDefault()
    setProfileError('')
    setSavingProfile(true)
    try {
      const { data } = await api.put('/users/profile', {
        fullName: profile.fullName,
        phone: profile.phone || null,
        college: profile.college || null,
        course: profile.course || null
      })
      setProfile(data)
      updateUser(data)
      push('Profile updated')
    } catch (err) {
      setProfileError(apiError(err))
    } finally {
      setSavingProfile(false)
    }
  }

  const changePassword = async (event) => {
    event.preventDefault()
    setPasswordError('')
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setPasswordError('New passwords do not match.')
      return
    }
    setSavingPassword(true)
    try {
      await api.put('/users/password', {
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword
      })
      push('Password changed successfully')
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
    } catch (err) {
      setPasswordError(apiError(err))
    } finally {
      setSavingPassword(false)
    }
  }

  const savePreferences = async (event) => {
    event.preventDefault()
    setPrefError('')
    setSavingPrefs(true)
    try {
      const { data } = await api.put('/preferences', preferences)
      setPreferences({ ...initialPreferences, ...data })
      push('Study preferences saved. Regenerate your timetable to apply them.')
    } catch (err) {
      setPrefError(apiError(err))
    } finally {
      setSavingPrefs(false)
    }
  }

  const download = async () => {
    try {
      await downloadPdf('/pdf/full', 'examease-full-timetable.pdf')
      push('Full timetable downloaded')
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  if (loading) return <Spinner label="Loading your account..." />
  if (!profile) return null

  const initials = profile.fullName
    ?.split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('') || 'S'

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Profile and settings"
        title="Your account, your study rules"
        subtitle="Preferences here directly change how the timetable algorithm behaves."
        actions={
          <button type="button" className="btn btn-ghost" onClick={download}>
            <Download size={16} /> Download full plan
          </button>
        }
      />

      <div className="profile-layout">
        <div className="profile-side">
          <Card className="account-card">
            <span className="avatar avatar-lg">{initials}</span>
            <h2>{profile.fullName}</h2>
            <p className="muted"><Mail size={14} /> {profile.email}</p>
            {profile.course && <Badge tone="brand">{profile.course}</Badge>}
            {profile.college && <p className="muted small">{profile.college}</p>}
            <div className="account-meta">
              <div><span>Member since</span><strong>{formatDate(profile.createdAt?.slice(0, 10))}</strong></div>
              <div><span>Account</span><strong><ShieldCheck size={13} /> Student</strong></div>
            </div>
            <button type="button" className="btn btn-ghost btn-block" onClick={handleLogout}>
              <LogOut size={16} /> Log out
            </button>
          </Card>

          <Card className="profile-tips">
            <h3><Settings2 size={17} /> How preferences are used</h3>
            <ul>
              <li>Daily hours set the total study budget for weekdays.</li>
              <li>Session length and breaks shape each study block.</li>
              <li>Revision days protect the final days before an exam.</li>
              <li>Study period shifts the plan to morning, afternoon or evening.</li>
            </ul>
          </Card>
        </div>

        <div className="profile-main">
          <Card>
            <div className="section-title">
              <div>
                <h2><UserRound size={19} /> Personal information</h2>
                <p>Used on your PDF plans and dashboard greeting.</p>
              </div>
            </div>
            <form onSubmit={saveProfile} className="form-grid">
              <Field label="Full name" required>
                <input type="text" name="fullName" value={profile.fullName} onChange={updateProfileField} required />
              </Field>
              <Field label="Email" hint="Email is your login id and cannot be changed.">
                <input type="email" value={profile.email} disabled />
              </Field>
              <Field label="Phone">
                <input type="tel" name="phone" value={profile.phone || ''} onChange={updateProfileField} />
              </Field>
              <Field label="Course">
                <input type="text" name="course" value={profile.course || ''} onChange={updateProfileField} />
              </Field>
              <Field label="College" hint="Optional, but useful on exported documents.">
                <input type="text" name="college" value={profile.college || ''} onChange={updateProfileField} />
              </Field>
              <div className="form-span-2">
                <ErrorNote>{profileError}</ErrorNote>
                <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                  <Save size={16} /> {savingProfile ? 'Saving...' : 'Save profile'}
                </button>
              </div>
            </form>
          </Card>

          <Card>
            <div className="section-title">
              <div>
                <h2><BookOpenCheck size={19} /> Study preferences</h2>
                <p>These values control the Java scheduler directly.</p>
              </div>
            </div>
            <form onSubmit={savePreferences} className="form-grid">
              <Field label="Daily study hours (weekday)">
                <input type="number" name="dailyStudyHours" min="0" max="16" step="0.5" value={preferences.dailyStudyHours} onChange={updatePreferenceField} />
              </Field>
              <Field label="Weekend study hours">
                <input type="number" name="weekendStudyHours" min="0" max="16" step="0.5" value={preferences.weekendStudyHours} onChange={updatePreferenceField} />
              </Field>
              <Field label="Earliest start time">
                <input type="time" name="preferredStartTime" value={preferences.preferredStartTime} onChange={updatePreferenceField} />
              </Field>
              <Field label="Latest end time">
                <input type="time" name="preferredEndTime" value={preferences.preferredEndTime} onChange={updatePreferenceField} />
              </Field>
              <Field label="Session length (minutes)">
                <input type="number" name="sessionLengthMinutes" min="30" max="180" step="5" value={preferences.sessionLengthMinutes} onChange={updatePreferenceField} />
              </Field>
              <Field label="Break between sessions (minutes)">
                <input type="number" name="breakDurationMinutes" min="5" max="60" step="5" value={preferences.breakDurationMinutes} onChange={updatePreferenceField} />
              </Field>
              <Field label="Revision days before exam">
                <input type="number" name="revisionDaysBeforeExam" min="0" max="7" value={preferences.revisionDaysBeforeExam} onChange={updatePreferenceField} />
              </Field>
              <Field label="Study period">
                <select name="preferredStudyPeriod" value={preferences.preferredStudyPeriod} onChange={updatePreferenceField}>
                  <option value="MORNING">Morning</option>
                  <option value="AFTERNOON">Afternoon</option>
                  <option value="EVENING">Evening</option>
                </select>
              </Field>
              <Field label="Reminder minutes before session">
                <input type="number" name="reminderMinutesBefore" min="0" max="180" step="5" value={preferences.reminderMinutesBefore} onChange={updatePreferenceField} />
              </Field>
              <div className="check-stack">
                <label className="check-row">
                  <input type="checkbox" name="includeWeekends" checked={preferences.includeWeekends} onChange={updatePreferenceField} />
                  <span>Include weekends in the study plan</span>
                </label>
                <label className="check-row">
                  <input type="checkbox" name="notificationsEnabled" checked={preferences.notificationsEnabled} onChange={updatePreferenceField} />
                  <span>Enable in-app reminders</span>
                </label>
              </div>
              <div className="form-span-2">
                <ErrorNote>{prefError}</ErrorNote>
                <button type="submit" className="btn btn-primary" disabled={savingPrefs}>
                  <CalendarClock size={16} /> {savingPrefs ? 'Saving...' : 'Save preferences'}
                </button>
              </div>
            </form>
          </Card>

          <Card>
            <div className="section-title">
              <div>
                <h2><KeyRound size={19} /> Security</h2>
                <p>Passwords are stored as BCrypt hashes, never plain text.</p>
              </div>
              <Badge tone="success"><CheckCircle2 size={13} /> BCrypt enabled</Badge>
            </div>
            <form onSubmit={changePassword} className="form-grid">
              <Field label="Current password" required>
                <input
                  type="password"
                  value={passwordForm.currentPassword}
                  onChange={(event) => setPasswordForm((current) => ({ ...current, currentPassword: event.target.value }))}
                  autoComplete="current-password"
                  required
                />
              </Field>
              <Field label="New password" required>
                <input
                  type="password"
                  value={passwordForm.newPassword}
                  onChange={(event) => setPasswordForm((current) => ({ ...current, newPassword: event.target.value }))}
                  autoComplete="new-password"
                  minLength={6}
                  required
                />
              </Field>
              <Field label="Confirm new password" required>
                <input
                  type="password"
                  value={passwordForm.confirmPassword}
                  onChange={(event) => setPasswordForm((current) => ({ ...current, confirmPassword: event.target.value }))}
                  autoComplete="new-password"
                  required
                />
              </Field>
              <div className="form-span-2">
                <ErrorNote>{passwordError}</ErrorNote>
                <button type="submit" className="btn btn-soft" disabled={savingPassword}>
                  <ShieldCheck size={16} /> {savingPassword ? 'Updating...' : 'Change password'}
                </button>
              </div>
            </form>
          </Card>
        </div>
      </div>
    </div>
  )
}
