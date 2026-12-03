import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  ArrowRight,
  BrainCircuit,
  CalendarCheck2,
  Clock3,
  Coffee,
  Gauge,
  Layers,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Target,
  TrendingUp
} from 'lucide-react'
import api, { apiError } from '../api/client'
import { useToast } from '../context/ToastContext'
import { Badge, Card, EmptyState, ErrorNote, Field, PageHeader, ProgressBar, Spinner } from '../components/ui'
import { formatDate, hoursFromMinutes, todayISO } from '../utils/date'

const factorCards = [
  { icon: Gauge, title: 'Urgency', text: 'Grows exponentially as the exam date gets closer.', weight: '×1 – ×11' },
  { icon: Target, title: 'Importance', text: 'High, medium or low importance changes the weight.', weight: '0.7 – 1.5' },
  { icon: Layers, title: 'Difficulty', text: 'Difficult subjects receive more focus time.', weight: '0.9 – 1.4' },
  { icon: TrendingUp, title: 'Preparation gap', text: 'Less syllabus completed means a larger gap and higher priority.', weight: '1.0 – 2.0' },
  { icon: BrainCircuit, title: 'Confidence', text: 'Low confidence quietly increases the priority score.', weight: '1.0 – 1.4' },
  { icon: Coffee, title: 'Real life', text: 'Daily hours, free time window, breaks and weekend rules are respected.', weight: 'Your settings' }
]

export default function Generator() {
  const { push } = useToast()
  const [preferences, setPreferences] = useState(null)
  const [subjects, setSubjects] = useState([])
  const [exams, setExams] = useState([])
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [result, setResult] = useState(null)
  const [week, setWeek] = useState(null)
  const [error, setError] = useState('')
  const [form, setForm] = useState({ fromDate: todayISO(), includeToday: true })

  const load = useCallback(async () => {
    try {
      const [prefResponse, subjectResponse, examResponse] = await Promise.all([
        api.get('/preferences'),
        api.get('/subjects'),
        api.get('/exams/upcoming')
      ])
      setPreferences(prefResponse.data)
      setSubjects(subjectResponse.data)
      setExams(examResponse.data)
    } catch (err) {
      setError(apiError(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const upcomingSubjects = useMemo(
    () => subjects.filter((subject) => subject.examDate),
    [subjects]
  )

  const generate = async (event) => {
    event.preventDefault()
    setError('')
    setGenerating(true)
    try {
      const { data } = await api.post('/timetable/generate', {
        fromDate: form.fromDate,
        includeToday: form.includeToday
      })
      setResult(data)
      push(`Timetable generated: ${data.sessionsCreated} sessions`)
      const weekly = await api.get('/timetable/weekly', { params: { startDate: data.fromDate } })
      setWeek(weekly.data)
    } catch (err) {
      setError(apiError(err))
      setResult(null)
    } finally {
      setGenerating(false)
    }
  }

  if (loading) return <Spinner label="Loading your study preferences..." />

  const maxScore = result?.priorities?.length
    ? Math.max(...result.priorities.map((priority) => priority.score))
    : 1

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Intelligent timetable generator"
        title="Build a plan around your real exams"
        subtitle="A Java scheduling algorithm scores every subject, allocates hours fairly and protects revision time."
      />

      <div className="generator-layout">
        <Card className="generator-form-card">
          <div className="generator-card-head">
            <span className="feature-icon"><Sparkles size={20} /></span>
            <div>
              <h2>Generate study plan</h2>
              <p>Existing future planned sessions are replaced. Completed sessions are always kept.</p>
            </div>
          </div>

          <form onSubmit={generate} className="stack-sm">
            <Field label="Plan starts from">
              <input
                type="date"
                value={form.fromDate}
                min={todayISO()}
                onChange={(event) => setForm((current) => ({ ...current, fromDate: event.target.value }))}
                required
              />
            </Field>

            <label className="check-row">
              <input
                type="checkbox"
                checked={form.includeToday}
                onChange={(event) => setForm((current) => ({ ...current, includeToday: event.target.checked }))}
              />
              <span>Include today in the plan</span>
            </label>

            <div className="pref-summary">
              <div className="pref-summary-head">
                <span><Clock3 size={15} /> Study preferences</span>
                <Link to="/profile" className="text-btn">Edit</Link>
              </div>
              {preferences ? (
                <div className="pref-grid">
                  <div><span>Daily hours</span><strong>{preferences.dailyStudyHours}h</strong></div>
                  <div><span>Weekend</span><strong>{preferences.weekendStudyHours}h</strong></div>
                  <div><span>Window</span><strong>{preferences.preferredStartTime}–{preferences.preferredEndTime}</strong></div>
                  <div><span>Session</span><strong>{preferences.sessionLengthMinutes} min</strong></div>
                  <div><span>Break</span><strong>{preferences.breakDurationMinutes} min</strong></div>
                  <div><span>Revision</span><strong>{preferences.revisionDaysBeforeExam} days</strong></div>
                </div>
              ) : (
                <p className="muted">Preferences not loaded.</p>
              )}
            </div>

            {exams.length === 0 && (
              <div className="inline-note">
                Add at least one upcoming exam before generating a timetable.{' '}
                <Link to="/exams">Add an exam</Link>
              </div>
            )}

            <ErrorNote>{error}</ErrorNote>

            <button type="submit" className="btn btn-primary btn-block" disabled={generating || exams.length === 0}>
              {generating ? <><RefreshCw size={16} className="spin" /> Calculating priorities...</> : <><Sparkles size={16} /> Generate my timetable</>}
            </button>
            <p className="field-hint center">
              Using {upcomingSubjects.length} subject(s) and {exams.length} exam date(s)
            </p>
          </form>
        </Card>

        <div className="generator-side">
          <Card>
            <h3 className="tight-title">The algorithm at a glance</h3>
            <p className="muted small">
              score = 100 × urgency × importance × difficulty × preparation gap × confidence gap
            </p>
            <div className="formula-steps">
              <div><span>1</span><p><strong>Score each subject daily.</strong> The nearest exam becomes urgent, but later papers keep a fairness boost.</p></div>
              <div><span>2</span><p><strong>Allocate block by block.</strong> Each session goes to the subject with the best score-to-allocated-hours ratio.</p></div>
              <div><span>3</span><p><strong>Respect the day.</strong> Breaks, time windows, weekend rules and daily hour limits are enforced.</p></div>
              <div><span>4</span><p><strong>Protect the exam.</strong> Revision starts in the final days. Nothing is scheduled after an exam.</p></div>
            </div>
          </Card>
        </div>
      </div>

      <div className="factor-grid">
        {factorCards.map((factor) => (
          <div className="factor-card" key={factor.title}>
            <span className="feature-icon"><factor.icon size={18} /></span>
            <h4>{factor.title}</h4>
            <p>{factor.text}</p>
            <em>{factor.weight}</em>
          </div>
        ))}
      </div>

      {result && (
        <Card>
          <div className="result-banner">
            <div className="result-icon"><CalendarCheck2 size={24} /></div>
            <div>
              <h3>{result.message}</h3>
              <p>
                Plan period: {formatDate(result.fromDate)} to {formatDate(result.toDate)} ·{' '}
                {result.sessionsCreated} sessions created
              </p>
            </div>
            <Link to="/timetable/daily" className="btn btn-primary">
              Open daily plan <ArrowRight size={15} />
            </Link>
          </div>

          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Subject</th>
                  <th>Days left</th>
                  <th>Priority score</th>
                  <th>Suggested / day</th>
                  <th>Prepared</th>
                  <th>Why</th>
                </tr>
              </thead>
              <tbody>
                {result.priorities.map((priority) => (
                  <tr key={priority.subjectId}>
                    <td>
                      <div className="table-subject">
                        <span className="dot" style={{ background: priority.color }} />
                        <div>
                          <strong>{priority.subjectName}</strong>
                          <small>{priority.subjectCode}</small>
                        </div>
                      </div>
                    </td>
                    <td>{priority.daysUntilExam}</td>
                    <td>
                      <div className="score-cell">
                        <ProgressBar value={(priority.score / maxScore) * 100} color={priority.color} height={6} />
                        <span>{priority.score}</span>
                      </div>
                    </td>
                    <td>{priority.recommendedDailyHours}h</td>
                    <td>{Math.round(priority.preparationPercent)}%</td>
                    <td>
                      <div className="chip-row">
                        {priority.reasons.map((reason) => (
                          <span className="chip chip-ghost" key={reason}>{reason}</span>
                        ))}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {week && (
        <Card>
          <div className="section-title">
            <div>
              <h2>First week preview</h2>
              <p>Planned versus completed hours in the generated plan.</p>
            </div>
            <Link to="/timetable/weekly" className="text-btn">Open calendar <ArrowRight size={14} /></Link>
          </div>
          <div className="week-preview">
            {week.days.map((day) => (
              <div className="week-preview-day" key={day.date}>
                <span>{day.dayOfWeek.slice(0, 3)}</span>
                <strong>{new Date(`${day.date}T00:00:00`).getDate()}</strong>
                <em>{hoursFromMinutes(day.plannedMinutes)}h</em>
                <ProgressBar value={day.plannedMinutes ? (day.completedMinutes / day.plannedMinutes) * 100 : 0} height={5} />
                <Link to={`/timetable/daily?date=${day.date}`} className="text-btn">Open</Link>
              </div>
            ))}
          </div>
        </Card>
      )}

      {!result && exams.length === 0 && (
        <EmptyState
          icon={ShieldCheck}
          title="Exams come first"
          message="The generator needs exam dates to calculate urgency. Add your papers, then return here."
          action={<Link to="/exams" className="btn btn-primary">Add examinations</Link>}
        />
      )}

      <div className="inline-note">
        <Badge tone="brand">Tip</Badge> Regenerate whenever your syllabus changes. ExamEase keeps completed
        sessions and replaces only the future planned blocks.
      </div>
    </div>
  )
}
