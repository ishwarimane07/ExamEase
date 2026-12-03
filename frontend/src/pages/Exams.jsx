import { useCallback, useEffect, useMemo, useState } from 'react'
import { CalendarDays, CalendarPlus, Clock3, MapPin, Pencil, Plus, Trash2 } from 'lucide-react'
import api, { apiError } from '../api/client'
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
import { addDays, formatDate, todayISO } from '../utils/date'

const emptyForm = {
  subjectId: '',
  examDate: addDays(todayISO(), 7),
  startTime: '10:00',
  endTime: '13:00',
  venue: '',
  notes: ''
}

export default function Exams() {
  const { push } = useToast()
  const [exams, setExams] = useState([])
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    try {
      const [examResponse, subjectResponse] = await Promise.all([
        api.get('/exams'),
        api.get('/subjects')
      ])
      setExams(examResponse.data)
      setSubjects(subjectResponse.data)
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setLoading(false)
    }
  }, [push])

  useEffect(() => {
    load()
  }, [load])

  const availableSubjects = useMemo(() => {
    if (editing) return subjects
    return subjects.filter((subject) => !subject.examDate)
  }, [subjects, editing])

  const openCreate = () => {
    setEditing(null)
    setForm({ ...emptyForm, subjectId: availableSubjects[0]?.id || '' })
    setError('')
    setModalOpen(true)
  }

  const openEdit = (exam) => {
    setEditing(exam)
    setForm({
      subjectId: exam.subjectId,
      examDate: exam.examDate,
      startTime: exam.startTime,
      endTime: exam.endTime,
      venue: exam.venue || '',
      notes: exam.notes || ''
    })
    setError('')
    setModalOpen(true)
  }

  const update = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    if (!form.subjectId) {
      setError('Select a subject for this examination.')
      return
    }
    setSaving(true)
    try {
      const payload = {
        subjectId: Number(form.subjectId),
        examDate: form.examDate,
        startTime: form.startTime,
        endTime: form.endTime,
        venue: form.venue || null,
        notes: form.notes || null
      }
      if (editing) {
        await api.put(`/exams/${editing.id}`, payload)
        push('Examination updated')
      } else {
        await api.post('/exams', payload)
        push('Examination added')
      }
      setModalOpen(false)
      load()
    } catch (err) {
      setError(apiError(err))
    } finally {
      setSaving(false)
    }
  }

  const remove = async (exam) => {
    if (!window.confirm(`Delete the ${exam.subjectName} exam on ${formatDate(exam.examDate)}?`)) return
    try {
      await api.delete(`/exams/${exam.id}`)
      push('Examination deleted')
      load()
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const upcoming = exams.filter((exam) => exam.daysUntilExam >= 0)
  const next = upcoming[0]

  if (loading) return <Spinner label="Loading your examination schedule..." />

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Examination management"
        title="Your exam schedule"
        subtitle="Every countdown, venue and preparation status in one place."
        actions={
          <button type="button" className="btn btn-primary" onClick={openCreate} disabled={subjects.length === 0}>
            <CalendarPlus size={16} /> Add examination
          </button>
        }
      />

      <div className="mini-stats">
        <div><span>Total exams</span><strong>{exams.length}</strong></div>
        <div><span>Upcoming</span><strong>{upcoming.length}</strong></div>
        <div>
          <span>Next paper</span>
          <strong>{next ? `${next.daysUntilExam} days` : '—'}</strong>
        </div>
        <div><span>Subjects without exam</span><strong>{subjects.filter((s) => !s.examDate).length}</strong></div>
      </div>

      {next && (
        <Card className="next-banner">
          <div className="next-banner-icon"><CalendarDays size={26} /></div>
          <div>
            <p className="eyebrow">Next examination</p>
            <h2>{next.subjectName} <span>{next.subjectCode}</span></h2>
            <p>
              {formatDate(next.examDate, { weekday: 'long', year: 'numeric' })} · {next.startTime} – {next.endTime}
              {next.venue ? ` · ${next.venue}` : ''}
            </p>
          </div>
          <div className="next-banner-meta">
            <Badge tone={next.daysUntilExam <= 2 ? 'danger' : next.daysUntilExam <= 7 ? 'warning' : 'brand'}>
              {next.daysUntilExam === 0 ? 'Exam today' : `${next.daysUntilExam} days remaining`}
            </Badge>
            <div className="mini-progress">
              <ProgressBar value={next.preparationPercent} />
              <span>{Math.round(next.preparationPercent)}% prepared</span>
            </div>
          </div>
        </Card>
      )}

      {subjects.length === 0 && (
        <EmptyState
          icon={CalendarPlus}
          title="Add a subject first"
          message="Examinations belong to subjects. Create a subject, then attach its exam date and timing."
          action={<a href="/subjects" className="btn btn-primary"><Plus size={16} /> Go to subjects</a>}
        />
      )}

      {subjects.length > 0 && availableSubjects.length === 0 && !editing && (
        <div className="inline-note">
          All your subjects already have an exam date. Edit an existing exam to change its schedule.
        </div>
      )}

      {exams.length === 0 ? (
        <EmptyState
          icon={CalendarPlus}
          title="No examinations scheduled"
          message="Add exam dates so ExamEase can prioritise subjects and never schedule preparation after a paper."
          action={
            <button type="button" className="btn btn-primary" onClick={openCreate} disabled={subjects.length === 0}>
              <CalendarPlus size={16} /> Add examination
            </button>
          }
        />
      ) : (
        <div className="exam-list">
          {exams.map((exam) => {
            const date = new Date(`${exam.examDate}T00:00:00`)
            const past = exam.daysUntilExam < 0
            return (
              <Card key={exam.id} className={`exam-row ${past ? 'exam-past' : ''}`}>
                <div className="exam-date-block" style={{ '--exam-color': exam.color }}>
                  <span>{date.toLocaleDateString('en-IN', { month: 'short' })}</span>
                  <strong>{date.getDate()}</strong>
                  <em>{date.toLocaleDateString('en-IN', { weekday: 'short' })}</em>
                </div>
                <div className="exam-info">
                  <div className="exam-info-head">
                    <h3>{exam.subjectName}</h3>
                    <Badge tone="neutral">{exam.subjectCode}</Badge>
                    {past ? (
                      <Badge tone="neutral">Completed</Badge>
                    ) : (
                      <Badge tone={exam.daysUntilExam <= 2 ? 'danger' : exam.daysUntilExam <= 7 ? 'warning' : 'brand'}>
                        {exam.daysUntilExam === 0 ? 'Today' : `${exam.daysUntilExam} days left`}
                      </Badge>
                    )}
                  </div>
                  <div className="exam-meta">
                    <span><Clock3 size={14} /> {exam.startTime} – {exam.endTime}</span>
                    {exam.venue && <span><MapPin size={14} /> {exam.venue}</span>}
                    <span>Preparation {Math.round(exam.preparationPercent)}%</span>
                  </div>
                  {exam.notes && <p className="session-note">{exam.notes}</p>}
                  <ProgressBar value={exam.preparationPercent} color={exam.color} height={6} />
                </div>
                <div className="exam-actions">
                  <button type="button" className="icon-action" onClick={() => openEdit(exam)} title="Edit exam">
                    <Pencil size={16} />
                  </button>
                  <button type="button" className="icon-action danger" onClick={() => remove(exam)} title="Delete exam">
                    <Trash2 size={16} />
                  </button>
                </div>
              </Card>
            )
          })}
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Edit examination' : 'Add examination'}
        subtitle="ExamEase uses this date to build and rebalance your study plan."
        footer={
          <>
            <button type="button" className="btn btn-ghost" onClick={() => setModalOpen(false)}>Cancel</button>
            <button type="submit" form="exam-form" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : editing ? 'Save changes' : 'Add examination'}
            </button>
          </>
        }
      >
        <form id="exam-form" onSubmit={submit} className="form-grid">
          <Field label="Subject" required>
            <select name="subjectId" value={form.subjectId} onChange={update} required>
              <option value="">Select a subject</option>
              {availableSubjects.map((subject) => (
                <option key={subject.id} value={subject.id}>
                  {subject.subjectName} ({subject.subjectCode})
                </option>
              ))}
            </select>
          </Field>

          <Field label="Exam date" required>
            <input type="date" name="examDate" value={form.examDate} onChange={update} required />
          </Field>

          <Field label="Start time" required>
            <input type="time" name="startTime" value={form.startTime} onChange={update} required />
          </Field>

          <Field label="End time" required>
            <input type="time" name="endTime" value={form.endTime} onChange={update} required />
          </Field>

          <Field label="Venue (optional)">
            <input type="text" name="venue" value={form.venue} onChange={update} placeholder="Block A, Room 204" />
          </Field>

          <Field label="Notes (optional)">
            <input type="text" name="notes" value={form.notes} onChange={update} placeholder="Bring calculator, seat number..." />
          </Field>

          <div className="form-span-2">
            <ErrorNote>{error}</ErrorNote>
          </div>
        </form>
      </Modal>
    </div>
  )
}
