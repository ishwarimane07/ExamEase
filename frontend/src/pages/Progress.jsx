import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  BookOpen,
  CheckCircle2,
  Clock3,
  Download,
  ListChecks,
  Plus,
  TrendingUp
} from 'lucide-react'
import api, { apiError, downloadPdf } from '../api/client'
import { useToast } from '../context/ToastContext'
import {
  Badge,
  Card,
  EmptyState,
  ErrorNote,
  Field,
  PageHeader,
  ProgressBar,
  Ring,
  Spinner
} from '../components/ui'
import { ProductivityBars } from '../components/Charts'
import { formatDate, todayISO } from '../utils/date'

export default function Progress() {
  const { push } = useToast()
  const [progress, setProgress] = useState(null)
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [logging, setLogging] = useState(false)
  const [form, setForm] = useState({
    subjectId: '',
    progressDate: todayISO(),
    hoursStudied: 1,
    chaptersCompleted: 0,
    notes: ''
  })

  const load = useCallback(async () => {
    try {
      const [progressResponse, subjectResponse] = await Promise.all([
        api.get('/progress'),
        api.get('/subjects')
      ])
      setProgress(progressResponse.data)
      setSubjects(subjectResponse.data)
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

  const update = (event) => {
    const { name, value } = event.target
    setForm((current) => ({
      ...current,
      [name]: ['hoursStudied', 'chaptersCompleted'].includes(name) ? Number(value) : value
    }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setLogging(true)
    try {
      await api.post('/progress/log', {
        subjectId: form.subjectId ? Number(form.subjectId) : null,
        progressDate: form.progressDate,
        hoursStudied: Number(form.hoursStudied),
        chaptersCompleted: Number(form.chaptersCompleted),
        notes: form.notes || null
      })
      push('Study progress logged')
      setForm((current) => ({ ...current, hoursStudied: 1, chaptersCompleted: 0, notes: '' }))
      load()
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setLogging(false)
    }
  }

  const download = async () => {
    try {
      await downloadPdf('/pdf/full', 'examease-full-timetable.pdf')
      push('Full preparation PDF downloaded')
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  if (loading) return <Spinner label="Calculating progress from your study logs..." />

  if (error) return <Card><ErrorNote>{error}</ErrorNote></Card>
  if (!progress) return null

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Progress tracking"
        title="Preparation, measured honestly"
        subtitle="Chapter completion, study hours and revision status for every subject."
        actions={
          <>
            <button type="button" className="btn btn-ghost" onClick={download}>
              <Download size={16} /> Full PDF
            </button>
            <Link to="/subjects" className="btn btn-primary">
              <ListChecks size={16} /> Update chapters
            </Link>
          </>
        }
      />

      <div className="progress-hero">
        <Card className="progress-ring-card">
          <Ring value={progress.overallPreparation} size={148} stroke={14} color="#6366f1" label="overall" />
          <div>
            <p className="eyebrow">Overall preparation</p>
            <h2>{progress.completedChapters} of {progress.totalChapters} chapters</h2>
            <p className="muted">{progress.remainingChapters} chapters still remaining across all subjects.</p>
          </div>
        </Card>
        <div className="progress-stat-grid">
          <Card className="progress-mini">
            <span className="feature-icon"><Clock3 size={18} /></span>
            <p>Total study hours</p>
            <h3>{progress.totalStudyHours}h</h3>
            <small>Logged from completed sessions</small>
          </Card>
          <Card className="progress-mini">
            <span className="feature-icon"><TrendingUp size={18} /></span>
            <p>Last 7 days</p>
            <h3>{progress.weeklyStudyHours}h</h3>
            <small>Keep the weekly rhythm</small>
          </Card>
          <Card className="progress-mini">
            <span className="feature-icon"><BookOpen size={18} /></span>
            <p>Subjects tracked</p>
            <h3>{progress.subjects.length}</h3>
            <small>{progress.subjects.filter((s) => s.daysUntilExam !== null && s.daysUntilExam >= 0).length} with upcoming exams</small>
          </Card>
          <Card className="progress-mini">
            <span className="feature-icon"><CheckCircle2 size={18} /></span>
            <p>Revision ready</p>
            <h3>{progress.subjects.filter((s) => s.preparationPercent >= 75).length}</h3>
            <small>Subjects at 75% or more</small>
          </Card>
        </div>
      </div>

      <Card>
        <div className="section-title">
          <div>
            <h2>Weekly productivity</h2>
            <p>Planned sessions compared with what you actually completed.</p>
          </div>
          <Badge tone="brand">This week</Badge>
        </div>
        <ProductivityBars data={progress.weekly} />
      </Card>

      <div className="progress-layout">
        <Card>
          <div className="section-title">
            <div>
              <h2>Subject-wise progress</h2>
              <p>Nearest exam first. Revision status comes from your exam dates.</p>
            </div>
          </div>
          {progress.subjects.length === 0 ? (
            <EmptyState
              icon={BookOpen}
              title="No subjects to track"
              message="Add a subject to start measuring preparation."
              action={<Link to="/subjects" className="btn btn-primary"><Plus size={16} /> Add subject</Link>}
            />
          ) : (
            <div className="progress-list">
              {progress.subjects.map((subject) => (
                <div className="progress-subject" key={subject.subjectId}>
                  <div className="progress-subject-head">
                    <span className="dot" style={{ background: subject.color }} />
                    <div>
                      <strong>{subject.subjectName}</strong>
                      <small>{subject.subjectCode} · {subject.difficulty.toLowerCase()}</small>
                    </div>
                    <Badge tone={subject.revisionStatus === 'Final revision' ? 'danger' : subject.revisionStatus === 'Well prepared' ? 'success' : 'neutral'}>
                      {subject.revisionStatus}
                    </Badge>
                  </div>
                  <div className="progress-subject-body">
                    <div>
                      <ProgressBar value={subject.preparationPercent} color={subject.color} />
                      <small>{subject.completedChapters}/{subject.totalChapters} chapters · {subject.remainingChapters} left</small>
                    </div>
                    <div className="progress-subject-meta">
                      <span>{subject.studyHours}h studied</span>
                      <span>Confidence {subject.confidenceLevel}/5</span>
                      {subject.examDate && <span>Exam {formatDate(subject.examDate)}</span>}
                    </div>
                  </div>
                  <div className="confidence-dots">
                    {[1, 2, 3, 4, 5].map((value) => (
                      <i key={value} className={value <= subject.confidenceLevel ? 'on' : ''} />
                    ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card className="log-card">
          <div className="section-title">
            <div>
              <h2>Log extra study time</h2>
              <p>Outside the generated plan? Record it here.</p>
            </div>
          </div>
          <form onSubmit={submit} className="stack-sm">
            <Field label="Subject (optional)">
              <select name="subjectId" value={form.subjectId} onChange={update}>
                <option value="">General / no subject</option>
                {subjects.map((subject) => (
                  <option key={subject.id} value={subject.id}>{subject.subjectName}</option>
                ))}
              </select>
            </Field>
            <Field label="Date" required>
              <input type="date" name="progressDate" value={form.progressDate} onChange={update} required />
            </Field>
            <Field label="Hours studied" required>
              <input type="number" name="hoursStudied" min="0.25" step="0.25" value={form.hoursStudied} onChange={update} required />
            </Field>
            <Field label="Chapters completed">
              <input type="number" name="chaptersCompleted" min="0" value={form.chaptersCompleted} onChange={update} />
            </Field>
            <Field label="Notes (optional)">
              <input type="text" name="notes" value={form.notes} onChange={update} placeholder="Solved previous year papers" />
            </Field>
            <button type="submit" className="btn btn-primary btn-block" disabled={logging}>
              <Plus size={16} /> {logging ? 'Saving...' : 'Log study time'}
            </button>
            <p className="field-hint">
              Tip: complete sessions from the daily timetable to log progress automatically.
            </p>
          </form>
        </Card>
      </div>
    </div>
  )
}
