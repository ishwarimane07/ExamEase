import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import {
  ArrowLeft,
  ArrowRight,
  CalendarDays,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock3,
  Download,
  Plus,
  RotateCcw,
  Sparkles
} from 'lucide-react'
import api, { apiError, downloadPdf } from '../api/client'
import { useToast } from '../context/ToastContext'
import {
  Badge,
  Card,
  EmptyState,
  ErrorNote,
  Field,
  Modal,
  PageHeader,
  ProgressBar,
  Spinner
} from '../components/ui'
import SessionItem from '../components/SessionItem'
import {
  addDays,
  formatDate,
  hoursFromMinutes,
  timeLabel,
  todayISO
} from '../utils/date'

export default function DailyTimetable() {
  const { push } = useToast()
  const [searchParams, setSearchParams] = useSearchParams()
  const initialDate = searchParams.get('date') || todayISO()
  const [date, setDate] = useState(initialDate)
  const [plan, setPlan] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [rebusy, setRebusy] = useState(false)
  const [downloading, setDownloading] = useState(false)

  const [reschedule, setReschedule] = useState(null)
  const [rescheduleForm, setRescheduleForm] = useState({ newDate: initialDate, newStartTime: '09:00' })
  const [personalOpen, setPersonalOpen] = useState(false)
  const [personalForm, setPersonalForm] = useState({
    subjectId: '',
    sessionDate: initialDate,
    startTime: '19:00',
    durationMinutes: 60,
    notes: ''
  })
  const [deliberate, setDeliberate] = useState('')
  const [subjects, setSubjects] = useState([])
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async (day) => {
    setLoading(true)
    try {
      const { data } = await api.get('/timetable/daily', { params: { date: day } })
      setPlan(data)
      setError('')
    } catch (err) {
      setError(apiError(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load(date)
  }, [date, load])

  useEffect(() => {
    api.get('/subjects').then(({ data }) => setSubjects(data)).catch(() => {})
  }, [])

  const changeDate = (next) => {
    setDate(next)
    setSearchParams({ date: next })
  }

  const action = async (session, verb) => {
    try {
      await api.patch(`/sessions/${session.id}/${verb}`)
      push(verb === 'complete' ? 'Session marked complete' : 'Session skipped')
      load(date)
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const removeSession = async (session) => {
    if (!window.confirm('Delete this session from your timetable?')) return
    try {
      await api.delete(`/sessions/${session.id}`)
      push('Session deleted')
      load(date)
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const openReschedule = (session) => {
    setReschedule(session)
    setRescheduleForm({ newDate: session.sessionDate, newStartTime: session.startTime })
    setFormError('')
  }

  const submitReschedule = async (event) => {
    event.preventDefault()
    setSaving(true)
    setFormError('')
    try {
      await api.put(`/sessions/${reschedule.id}/reschedule`, rescheduleForm)
      push('Session rescheduled')
      setReschedule(null)
      load(date)
    } catch (err) {
      setFormError(apiError(err))
    } finally {
      setSaving(false)
    }
  }

  const submitPersonal = async (event) => {
    event.preventDefault()
    setSaving(true)
    setFormError('')
    try {
      await api.post('/sessions/personal', {
        subjectId: personalForm.subjectId ? Number(personalForm.subjectId) : null,
        sessionDate: personalForm.sessionDate,
        startTime: personalForm.startTime,
        durationMinutes: Number(personalForm.durationMinutes),
        notes: personalForm.notes || null
      })
      push('Personal study session added')
      setPersonalOpen(false)
      if (personalForm.sessionDate !== date) changeDate(personalForm.sessionDate)
      else load(date)
    } catch (err) {
      setFormError(apiError(err))
    } finally {
      setSaving(false)
    }
  }

  const rebalance = async () => {
    setRebusy(true)
    try {
      const { data } = await api.post('/timetable/rebalance')
      push(data.message, data.stillAtRisk > 0 ? 'info' : 'success')
      load(date)
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setRebusy(false)
    }
  }

  const download = async () => {
    setDownloading(true)
    try {
      await downloadPdf(`/pdf/daily?date=${date}`, `examease-daily-${date}.pdf`)
      push('Daily PDF downloaded')
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setDownloading(false)
    }
  }

  if (loading && !plan) return <Spinner label="Loading your daily timetable..." />

  const completion = plan?.completionPercent || 0
  const isToday = date === todayISO()

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Daily study routine"
        title={isToday ? 'Today at a glance' : formatDate(date, { weekday: 'long', year: 'numeric' })}
        subtitle={plan ? `${formatDate(date, { weekday: 'long' })} · ${plan.sessionCount} sessions · ${plan.dailyTargetHours}h target` : ''}
        actions={
          <>
            <button type="button" className="btn btn-ghost" onClick={download} disabled={downloading}>
              <Download size={16} /> {downloading ? 'Preparing...' : 'PDF'}
            </button>
            <button type="button" className="btn btn-soft" onClick={() => setPersonalOpen(true)}>
              <Plus size={16} /> Personal session
            </button>
            <Link to="/timetable/generate" className="btn btn-primary">
              <Sparkles size={16} /> Regenerate
            </Link>
          </>
        }
      />

      <Card className="date-nav">
        <button type="button" className="icon-btn" onClick={() => changeDate(addDays(date, -1))}>
          <ChevronLeft size={18} />
        </button>
        <input type="date" value={date} onChange={(event) => changeDate(event.target.value)} />
        <button type="button" className="icon-btn" onClick={() => changeDate(addDays(date, 1))}>
          <ChevronRight size={18} />
        </button>
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => changeDate(todayISO())}>
          Today
        </button>
        <div className="date-nav-spacer" />
        <button type="button" className="btn btn-ghost btn-sm" onClick={rebalance} disabled={rebusy}>
          <RotateCcw size={15} className={rebusy ? 'spin' : ''} /> Rebalance missed
        </button>
      </Card>

      <ErrorNote>{error}</ErrorNote>

      {plan && (
        <>
          {plan.examsToday.length > 0 && (
            <div className="exam-alert exam-alert-strong">
              <CalendarDays size={20} />
              <div>
                <strong>
                  Exam day: {plan.examsToday.map((exam) => exam.subjectName).join(', ')}
                </strong>
                {plan.examsToday.map((exam) => (
                  <p key={exam.id}>{exam.startTime} – {exam.endTime} · Preparation {Math.round(exam.preparationPercent)}%</p>
                ))}
              </div>
            </div>
          )}

          <div className="daily-stats">
            <div className="daily-stat">
              <span>Planned</span>
              <strong>{hoursFromMinutes(plan.totalPlannedMinutes)}h</strong>
              <small>{plan.sessionCount} sessions</small>
            </div>
            <div className="daily-stat">
              <span>Completed</span>
              <strong>{hoursFromMinutes(plan.completedMinutes)}h</strong>
              <small>{Math.round(completion)}% of today</small>
            </div>
            <div className="daily-stat">
              <span>Daily target</span>
              <strong>{plan.dailyTargetHours}h</strong>
              <small>{isToday ? 'Stay on pace' : 'Past day'}</small>
            </div>
            <div className="daily-stat">
              <span>Next exam</span>
              <strong>{plan.nextExam ? `${plan.nextExam.daysUntilExam}d` : '—'}</strong>
              <small>{plan.nextExam ? plan.nextExam.subjectName : 'No upcoming exam'}</small>
            </div>
          </div>

          <Card>
            <div className="daily-progress-head">
              <div>
                <h2>Progress for {formatDate(date)}</h2>
                <p>{hoursFromMinutes(plan.completedMinutes)}h completed of {hoursFromMinutes(plan.totalPlannedMinutes)}h planned</p>
              </div>
              <Badge tone={completion >= 100 ? 'success' : completion >= 50 ? 'warning' : 'neutral'}>
                {Math.round(completion)}% complete
              </Badge>
            </div>
            <ProgressBar value={completion} height={10} />
          </Card>

          {plan.sessions.length === 0 ? (
            <EmptyState
              icon={Clock3}
              title={plan.examsToday.length > 0 ? 'Exam day - no study blocks' : 'Nothing scheduled'}
              message={
                plan.examsToday.length > 0
                  ? 'Rest, revise lightly and focus on the paper. The planner resumes tomorrow.'
                  : 'Generate a timetable or add a personal session for this day.'
              }
              action={
                <Link to="/timetable/generate" className="btn btn-primary">
                  <Sparkles size={16} /> Generate timetable
                </Link>
              }
            />
          ) : (
            <div className="session-list">
              {plan.sessions.map((session) => (
                <SessionItem
                  key={session.id}
                  session={session}
                  onComplete={(item) => action(item, 'complete')}
                  onSkip={(item) => action(item, 'skip')}
                  onReschedule={openReschedule}
                  onDelete={removeSession}
                />
              ))}
            </div>
          )}

          <div className="day-links">
            <Link to={`/timetable/daily?date=${addDays(date, -1)}`} className="btn btn-ghost">
              <ArrowLeft size={15} /> Previous day
            </Link>
            <Link to={`/timetable/daily?date=${addDays(date, 1)}`} className="btn btn-ghost">
              Next day <ArrowRight size={15} />
            </Link>
          </div>
        </>
      )}

      <Modal
        open={Boolean(reschedule)}
        onClose={() => setReschedule(null)}
        title="Reschedule session"
        subtitle={reschedule ? `${reschedule.subjectName} · ${reschedule.durationMinutes} minutes` : ''}
        footer={
          <>
            <button type="button" className="btn btn-ghost" onClick={() => setReschedule(null)}>Cancel</button>
            <button type="submit" form="reschedule-form" className="btn btn-primary" disabled={saving}>
              {saving ? 'Moving...' : 'Move session'}
            </button>
          </>
        }
      >
        <form id="reschedule-form" onSubmit={submitReschedule} className="form-grid">
          <Field label="New date" required>
            <input
              type="date"
              value={rescheduleForm.newDate}
              onChange={(event) => setRescheduleForm((current) => ({ ...current, newDate: event.target.value }))}
              required
            />
          </Field>
          <Field label="New start time" required>
            <input
              type="time"
              value={rescheduleForm.newStartTime}
              onChange={(event) => setRescheduleForm((current) => ({ ...current, newStartTime: event.target.value }))}
              required
            />
          </Field>
          <div className="form-span-2">
            <ErrorNote>{formError}</ErrorNote>
            <p className="field-hint">Sessions cannot be moved to or after the subject&apos;s exam date.</p>
          </div>
        </form>
      </Modal>

      <Modal
        open={personalOpen}
        onClose={() => setPersonalOpen(false)}
        title="Add personal study session"
        subtitle="Use this for extra practice, assignments or group study."
        footer={
          <>
            <button type="button" className="btn btn-ghost" onClick={() => setPersonalOpen(false)}>Cancel</button>
            <button type="submit" form="personal-form" className="btn btn-primary" disabled={saving}>
              {saving ? 'Adding...' : 'Add session'}
            </button>
          </>
        }
      >
        <form id="personal-form" onSubmit={submitPersonal} className="form-grid">
          <Field label="Subject (optional)">
            <select
              value={personalForm.subjectId}
              onChange={(event) => setPersonalForm((current) => ({ ...current, subjectId: event.target.value }))}
            >
              <option value="">Personal / no subject</option>
              {subjects.map((subject) => (
                <option key={subject.id} value={subject.id}>{subject.subjectName}</option>
              ))}
            </select>
          </Field>
          <Field label="Date" required>
            <input
              type="date"
              value={personalForm.sessionDate}
              onChange={(event) => setPersonalForm((current) => ({ ...current, sessionDate: event.target.value }))}
              required
            />
          </Field>
          <Field label="Start time" required>
            <input
              type="time"
              value={personalForm.startTime}
              onChange={(event) => setPersonalForm((current) => ({ ...current, startTime: event.target.value }))}
              required
            />
          </Field>
          <Field label="Duration (minutes)" required>
            <input
              type="number"
              min="15"
              max="300"
              step="5"
              value={personalForm.durationMinutes}
              onChange={(event) => setPersonalForm((current) => ({ ...current, durationMinutes: event.target.value }))}
              required
            />
          </Field>
          <Field label="Notes (optional)">
            <input
              type="text"
              value={personalForm.notes}
              onChange={(event) => setPersonalForm((current) => ({ ...current, notes: event.target.value }))}
              placeholder="Practice paper, revision group..."
            />
          </Field>
          <div className="form-span-2">
            <ErrorNote>{formError}</ErrorNote>
          </div>
        </form>
      </Modal>

      <p className="muted small center">
        <CheckCircle2 size={13} /> Sessions are saved in MySQL. Completing one updates your progress log automatically.
      </p>
    </div>
  )
}
