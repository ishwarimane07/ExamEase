import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  ArrowRight,
  CalendarDays,
  CalendarPlus,
  CheckCircle2,
  Clock3,
  Download,
  FileText,
  Flame,
  Lightbulb,
  Plus,
  Sparkles,
  Target,
  TrendingUp,
  BookOpen
} from 'lucide-react'
import api, { apiError, downloadPdf } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import {
  Badge,
  Card,
  EmptyState,
  ErrorNote,
  PageHeader,
  ProgressBar,
  Ring,
  SectionTitle,
  Spinner,
  StatCard
} from '../components/ui'
import { ProductivityArea } from '../components/Charts'
import SessionItem from '../components/SessionItem'
import { formatDate, greeting, hoursFromMinutes, todayISO } from '../utils/date'

const severityTone = { critical: 'danger', high: 'warning', warning: 'warning', info: 'brand' }

export default function Dashboard() {
  const { user } = useAuth()
  const { push } = useToast()
  const [data, setData] = useState(null)
  const [recommendations, setRecommendations] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    try {
      const [dashboard, recs] = await Promise.all([
        api.get('/dashboard'),
        api.get('/recommendations')
      ])
      setData(dashboard.data)
      setRecommendations(recs.data)
      setError('')
    } catch (err) {
      setError(apiError(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const sessionAction = async (session, action) => {
    try {
      await api.patch(`/sessions/${session.id}/${action}`)
      push(action === 'complete' ? 'Session completed. Well done!' : 'Session skipped.')
      load()
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const download = async () => {
    try {
      await downloadPdf('/pdf/daily', `examease-daily-${todayISO()}.pdf`)
      push('Daily timetable downloaded')
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  if (loading) {
    return <Spinner label="Building your dashboard from MySQL..." />
  }

  if (error) {
    return (
      <Card>
        <ErrorNote>{error}</ErrorNote>
        <p className="muted">Make sure the Spring Boot backend is running and MySQL is connected.</p>
      </Card>
    )
  }

  if (!data) return null

  const firstName = user?.fullName?.split(' ')[0] || 'Student'
  const nextExam = data.nextExam
  const hasSetup = data.totalSubjects > 0

  return (
    <div className="stack">
      <PageHeader
        eyebrow={formatDate(new Date(), { weekday: 'long', year: 'numeric' })}
        title={`${greeting()}, ${firstName}`}
        subtitle="Here is exactly where your preparation stands today."
        actions={
          <>
            <Link to="/timetable/daily" className="btn btn-ghost">
              <Clock3 size={16} /> Today&apos;s plan
            </Link>
            <Link to="/timetable/generate" className="btn btn-primary">
              <Sparkles size={16} /> Generate timetable
            </Link>
          </>
        }
      />

      <div className="stats-grid">
        <StatCard
          icon={BookOpen}
          label="Total subjects"
          value={data.totalSubjects}
          hint={`${data.completedChapters} of ${data.totalChapters} chapters done`}
          tone="brand"
        />
        <StatCard
          icon={CalendarDays}
          label="Upcoming exams"
          value={data.upcomingExams}
          hint={`${data.totalExams} exam${data.totalExams === 1 ? '' : 's'} on record`}
          tone="violet"
        />
        <StatCard
          icon={Target}
          label="Next exam in"
          value={nextExam ? Math.max(nextExam.daysUntilExam, 0) : '—'}
          suffix={nextExam ? ' days' : ''}
          hint={nextExam ? `${nextExam.subjectName} · ${formatDate(nextExam.examDate)}` : 'Add an examination date'}
          tone="amber"
        />
        <StatCard
          icon={TrendingUp}
          label="Overall preparation"
          value={Math.round(data.overallPreparation)}
          suffix="%"
          hint={`${data.studyStreak} day study streak`}
          tone="emerald"
        />
      </div>

      {!hasSetup && (
        <EmptyState
          icon={BookOpen}
          title="Your study space is ready"
          message="Add subjects with syllabus details and exam dates. ExamEase will then build your personalised plan."
          action={
            <Link to="/subjects" className="btn btn-primary">
              <Plus size={16} /> Add your first subject
            </Link>
          }
        />
      )}

      <div className="dashboard-grid">
        <Card className="today-card">
          <SectionTitle
            title="Today's study schedule"
            subtitle={`${data.todayPlan.sessionCount} session(s) · ${hoursFromMinutes(data.todayPlan.totalPlannedMinutes)}h planned`}
            action={
              <Link to="/timetable/daily" className="text-btn">
                Full day <ArrowRight size={14} />
              </Link>
            }
          />
          {data.todayPlan.examsToday.length > 0 && (
            <div className="exam-alert">
              <CalendarDays size={18} />
              <div>
                <strong>Exam today: {data.todayPlan.examsToday.map((exam) => exam.subjectName).join(', ')}</strong>
                <p>Good luck. Keep the day light and trust your revision.</p>
              </div>
            </div>
          )}
          {data.todayPlan.sessions.length === 0 ? (
            <EmptyState
              icon={Clock3}
              title="No sessions today"
              message="Generate a timetable or add a personal study session."
              action={
                <Link to="/timetable/generate" className="btn btn-soft">
                  <Sparkles size={16} /> Generate plan
                </Link>
              }
            />
          ) : (
            <div className="session-list">
              {data.todayPlan.sessions.slice(0, 5).map((session) => (
                <SessionItem
                  key={session.id}
                  session={session}
                  onComplete={(item) => sessionAction(item, 'complete')}
                  onSkip={(item) => sessionAction(item, 'skip')}
                  onDelete={() => {}}
                />
              ))}
            </div>
          )}
        </Card>

        <div className="dashboard-side">
          <Card className="next-exam-card">
            <div className="next-exam-top">
              <span className="pill pill-soft"><Flame size={14} /> Next examination</span>
              {nextExam && (
                <Ring
                  value={Math.min(100, (1 - Math.max(nextExam.daysUntilExam, 0) / 30) * 100)}
                  size={92}
                  stroke={9}
                  color="#6366f1"
                  label="time used"
                />
              )}
            </div>
            {nextExam ? (
              <>
                <h3>{nextExam.subjectName}</h3>
                <p className="muted">
                  {formatDate(nextExam.examDate, { weekday: 'short', year: 'numeric' })} at {nextExam.startTime}
                  {nextExam.venue ? ` · ${nextExam.venue}` : ''}
                </p>
                <div className="next-exam-meta">
                  <Badge tone={nextExam.daysUntilExam <= 2 ? 'danger' : 'brand'}>
                    {nextExam.daysUntilExam === 0 ? 'Today' : `${nextExam.daysUntilExam} days left`}
                  </Badge>
                  <Badge tone="neutral">{nextExam.subjectCode}</Badge>
                </div>
                <div className="prep-line">
                  <span>Preparation</span>
                  <strong>{Math.round(nextExam.preparationPercent)}%</strong>
                </div>
                <ProgressBar value={nextExam.preparationPercent} />
                <Link to="/exams" className="btn btn-soft btn-block">
                  View exam schedule <ArrowRight size={15} />
                </Link>
              </>
            ) : (
              <EmptyState
                icon={CalendarPlus}
                title="No upcoming exam"
                message="Add exam dates to activate countdowns and prioritised planning."
                action={<Link to="/exams" className="btn btn-primary"><Plus size={15} /> Add exam</Link>}
              />
            )}
          </Card>

          <Card>
            <SectionTitle title="Quick actions" />
            <div className="quick-actions">
              <Link to="/timetable/generate"><Sparkles size={17} /> Generate plan</Link>
              <Link to="/subjects"><BookOpen size={17} /> Update syllabus</Link>
              <Link to="/exams"><CalendarPlus size={17} /> Add exam</Link>
              <button type="button" onClick={download}><Download size={17} /> Download PDF</button>
            </div>
          </Card>
        </div>
      </div>

      <div className="dashboard-grid">
        <Card>
          <SectionTitle
            title="Weekly productivity"
            subtitle="Planned versus completed study hours, straight from your sessions"
            action={<Badge tone="brand">{data.studyStreak} day streak</Badge>}
          />
          <ProductivityArea data={data.weeklyProductivity} />
          <div className="chart-legend">
            <span><i style={{ background: '#6366f1' }} /> Completed</span>
            <span><i style={{ background: '#22d3ee' }} /> Planned</span>
          </div>
        </Card>

        <Card>
          <SectionTitle
            title="Subject preparation"
            subtitle={`${data.completedChapters}/${data.totalChapters} chapters completed`}
            action={<Link to="/progress" className="text-btn">Details <ArrowRight size={14} /></Link>}
          />
          {data.subjectProgress.length === 0 ? (
            <EmptyState icon={BookOpen} title="No subjects yet" message="Add your subjects to see preparation levels here." />
          ) : (
            <div className="prep-list">
              {data.subjectProgress.slice(0, 5).map((subject) => (
                <div key={subject.subjectId} className="prep-row">
                  <div className="prep-row-head">
                    <span className="dot" style={{ background: subject.color }} />
                    <strong>{subject.subjectName}</strong>
                    <em>{Math.round(subject.preparationPercent)}%</em>
                  </div>
                  <ProgressBar value={subject.preparationPercent} color={subject.color} />
                  <small>{subject.completedChapters}/{subject.totalChapters} chapters · {subject.studyHours}h studied</small>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      <Card>
        <SectionTitle
          title="Smart recommendations"
          subtitle="Generated from your current data"
          action={<Link to="/recommendations" className="text-btn">All recommendations <ArrowRight size={14} /></Link>}
        />
        <div className="recommendation-grid">
          {recommendations.slice(0, 3).map((rec, index) => (
            <div key={`${rec.title}-${index}`} className={`recommendation-card rec-${rec.severity}`}>
              <Lightbulb size={18} />
              <h4>{rec.title}</h4>
              <p>{rec.message}</p>
              {rec.actionPath && (
                <Link to={rec.actionPath} className="text-btn">{rec.actionLabel} <ArrowRight size={13} /></Link>
              )}
            </div>
          ))}
          {recommendations.length === 0 && (
            <p className="muted">Add subjects and exams to receive personalised recommendations.</p>
          )}
        </div>
      </Card>

      <Card className="dashboard-footer-card">
        <div>
          <FileText size={20} />
          <div>
            <strong>Keep a copy of your plan</strong>
            <p>Download today&apos;s routine or the complete exam preparation timetable as a PDF.</p>
          </div>
        </div>
        <div className="row-gap">
          <button type="button" className="btn btn-ghost" onClick={download}>
            <Download size={16} /> Daily PDF
          </button>
          <button
            type="button"
            className="btn btn-soft"
            onClick={async () => {
              try {
                await downloadPdf('/pdf/full', 'examease-full-timetable.pdf')
                push('Full timetable downloaded')
              } catch (err) {
                push(apiError(err), 'error')
              }
            }}
          >
            <Download size={16} /> Full timetable
          </button>
        </div>
      </Card>

      <div className="motivation-strip">
        <CheckCircle2 size={18} />
        <p>
          Small, finished sessions beat perfect plans. You have completed{' '}
          <strong>{hoursFromMinutes(data.todayPlan.completedMinutes)} hours</strong> today.
        </p>
      </div>
    </div>
  )
}
