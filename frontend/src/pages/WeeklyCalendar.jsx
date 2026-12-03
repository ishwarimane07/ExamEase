import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  ArrowRight,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  Coffee,
  Sparkles
} from 'lucide-react'
import api, { apiError } from '../api/client'
import { useToast } from '../context/ToastContext'
import { Badge, Card, EmptyState, PageHeader, ProgressBar, Spinner } from '../components/ui'
import {
  addDays,
  formatMonth,
  hoursFromMinutes,
  monthMatrix,
  startOfWeek,
  timeLabel,
  todayISO
} from '../utils/date'

const weekdayLabels = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

export default function WeeklyCalendar() {
  const { push } = useToast()
  const [weekStart, setWeekStart] = useState(startOfWeek(todayISO()))
  const [days, setDays] = useState([])
  const [loading, setLoading] = useState(true)
  const [exams, setExams] = useState([])
  const [monthDate, setMonthDate] = useState(() => {
    const now = new Date()
    return new Date(now.getFullYear(), now.getMonth(), 1)
  })

  const loadWeek = useCallback(async (start) => {
    setLoading(true)
    try {
      const dates = Array.from({ length: 7 }, (_, index) => addDays(start, index))
      const responses = await Promise.all(
        dates.map((date) => api.get('/timetable/daily', { params: { date } }))
      )
      setDays(responses.map((response) => response.data))
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setLoading(false)
    }
  }, [push])

  useEffect(() => {
    loadWeek(weekStart)
  }, [weekStart, loadWeek])

  useEffect(() => {
    api.get('/exams').then(({ data }) => setExams(data)).catch(() => {})
  }, [])

  const examsByDate = useMemo(() => {
    return exams.reduce((map, exam) => {
      if (!map[exam.examDate]) map[exam.examDate] = []
      map[exam.examDate].push(exam)
      return map
    }, {})
  }, [exams])

  const totals = days.reduce(
    (sum, day) => ({
      planned: sum.planned + day.totalPlannedMinutes,
      completed: sum.completed + day.completedMinutes,
      sessions: sum.sessions + day.sessionCount
    }),
    { planned: 0, completed: 0, sessions: 0 }
  )

  const cells = monthMatrix(monthDate.getFullYear(), monthDate.getMonth())
  const completion = totals.planned ? Math.round((totals.completed / totals.planned) * 100) : 0

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Weekly study calendar"
        title="Your week, planned"
        subtitle="See every study block, exam and free day. Click a day to manage its sessions."
        actions={
          <>
            <Link to="/timetable/daily" className="btn btn-ghost">
              <Clock3 size={16} /> Daily view
            </Link>
            <Link to="/timetable/generate" className="btn btn-primary">
              <Sparkles size={16} /> Generate plan
            </Link>
          </>
        }
      />

      <Card className="week-toolbar">
        <button type="button" className="icon-btn" onClick={() => setWeekStart(addDays(weekStart, -7))}>
          <ChevronLeft size={18} />
        </button>
        <div>
          <h2>{formatMonth(weekStart)}</h2>
          <p>{weekdayLabels[0]} {weekStart} → {weekdayLabels[6]} {addDays(weekStart, 6)}</p>
        </div>
        <button type="button" className="icon-btn" onClick={() => setWeekStart(addDays(weekStart, 7))}>
          <ChevronRight size={18} />
        </button>
        <div className="date-nav-spacer" />
        <Badge tone="brand">{totals.sessions} sessions</Badge>
        <Badge tone="success">{hoursFromMinutes(totals.completed)}h completed</Badge>
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => setWeekStart(startOfWeek(todayISO()))}>
          This week
        </button>
      </Card>

      {loading ? (
        <Spinner label="Building your week..." />
      ) : (
        <div className="week-grid">
          {days.map((day) => {
            const isToday = day.date === todayISO()
            const dayExams = examsByDate[day.date] || []
            return (
              <div key={day.date} className={`week-column ${isToday ? 'week-today' : ''}`}>
                <div className="week-column-head">
                  <span>{weekdayLabels[(new Date(`${day.date}T00:00:00`).getDay() + 6) % 7]}</span>
                  <strong>{new Date(`${day.date}T00:00:00`).getDate()}</strong>
                  <em>{hoursFromMinutes(day.totalPlannedMinutes)}h</em>
                </div>

                {dayExams.map((exam) => (
                  <div className="week-exam" key={`exam-${exam.id}`}>
                    <CalendarDays size={13} />
                    <strong>{exam.subjectName}</strong>
                    <small>{timeLabel(exam.startTime)}</small>
                  </div>
                ))}

                <div className="week-sessions">
                  {day.sessions.length === 0 && <p className="week-empty">No sessions</p>}
                  {day.sessions.map((session) => (
                    <Link
                      to={`/timetable/daily?date=${day.date}`}
                      key={session.id}
                      className={`week-chip ${session.status === 'COMPLETED' ? 'week-chip-done' : ''}`}
                      style={{ '--chip-color': session.color || '#6366f1' }}
                      title={`${session.subjectName} · ${session.sessionType}`}
                    >
                      <span>{timeLabel(session.startTime)}</span>
                      <strong>{session.subjectName}</strong>
                      <em>{session.sessionType === 'REVISION' ? 'Revision' : session.sessionType === 'PERSONAL' ? 'Personal' : `${session.durationMinutes}m`}</em>
                    </Link>
                  ))}
                </div>

                <div className="week-column-foot">
                  <ProgressBar
                    value={day.totalPlannedMinutes ? (day.completedMinutes / day.totalPlannedMinutes) * 100 : 0}
                    height={5}
                  />
                  <span>{hoursFromMinutes(day.completedMinutes)} / {hoursFromMinutes(day.totalPlannedMinutes)}h</span>
                </div>
              </div>
            )
          })}
        </div>
      )}

      <Card>
        <div className="week-summary">
          <div>
            <h2>Week summary</h2>
            <p>Consistency matters more than one long session.</p>
          </div>
          <div className="week-summary-stats">
            <div><span>Planned</span><strong>{hoursFromMinutes(totals.planned)}h</strong></div>
            <div><span>Completed</span><strong>{hoursFromMinutes(totals.completed)}h</strong></div>
            <div><span>Completion</span><strong>{completion}%</strong></div>
          </div>
          <div className="week-summary-bar">
            <ProgressBar value={completion} height={10} />
          </div>
        </div>
      </Card>

      <div className="week-legend">
        <span><i className="legend-dot legend-study" /> Study</span>
        <span><i className="legend-dot legend-revision" /> Revision</span>
        <span><i className="legend-dot legend-personal" /> Personal</span>
        <span><Coffee size={14} /> Breaks are built into the gaps</span>
      </div>

      <Card>
        <div className="calendar-head">
          <button type="button" className="icon-btn" onClick={() => setMonthDate(new Date(monthDate.getFullYear(), monthDate.getMonth() - 1, 1))}>
            <ChevronLeft size={18} />
          </button>
          <div>
            <h2>Examination calendar</h2>
            <p>{formatMonth(monthDate)}</p>
          </div>
          <button type="button" className="icon-btn" onClick={() => setMonthDate(new Date(monthDate.getFullYear(), monthDate.getMonth() + 1, 1))}>
            <ChevronRight size={18} />
          </button>
          <div className="date-nav-spacer" />
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={() => {
              const now = new Date()
              setMonthDate(new Date(now.getFullYear(), now.getMonth(), 1))
            }}
          >
            This month
          </button>
        </div>

        <div className="month-grid">
          {weekdayLabels.map((label) => (
            <div className="month-weekday" key={label}>{label}</div>
          ))}
          {cells.flat().map((cell) => {
            const dayExams = examsByDate[cell.iso] || []
            const isToday = cell.iso === todayISO()
            return (
              <Link
                to={`/timetable/daily?date=${cell.iso}`}
                key={cell.iso}
                className={`month-cell ${cell.inMonth ? '' : 'month-out'} ${isToday ? 'month-today' : ''} ${dayExams.length ? 'month-has-exam' : ''}`}
              >
                <span>{cell.day}</span>
                {dayExams.map((exam) => (
                  <em key={exam.id} style={{ background: `${exam.color}1a`, color: exam.color }}>
                    {exam.subjectCode}
                  </em>
                ))}
              </Link>
            )
          })}
        </div>

        {exams.length === 0 && (
          <EmptyState
            icon={CalendarDays}
            title="No exams to show"
            message="Add examination dates to populate the calendar."
            action={<Link to="/exams" className="btn btn-primary">Add exam <ArrowRight size={15} /></Link>}
          />
        )}
      </Card>
    </div>
  )
}
