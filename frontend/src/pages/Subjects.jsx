import { useCallback, useEffect, useState } from 'react'
import {
  BookOpen,
  Brain,
  Check,
  Clock3,
  GraduationCap,
  ListChecks,
  Pencil,
  Plus,
  Target,
  Trash2
} from 'lucide-react'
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
  Ring,
  Spinner
} from '../components/ui'
import { formatDate } from '../utils/date'

const emptyForm = {
  subjectName: '',
  subjectCode: '',
  importance: 'MEDIUM',
  difficulty: 'MODERATE',
  totalChapters: 10,
  completedChapters: 0,
  confidenceLevel: 3,
  expectedStudyHours: 20
}

const stars = [1, 2, 3, 4, 5]

export default function Subjects() {
  const { push } = useToast()
  const [subjects, setSubjects] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const [chapterSubject, setChapterSubject] = useState(null)
  const [chapters, setChapters] = useState([])
  const [chapterLoading, setChapterLoading] = useState(false)
  const [chapterTitle, setChapterTitle] = useState('')
  const [chapterError, setChapterError] = useState('')

  const load = useCallback(async () => {
    try {
      const { data } = await api.get('/subjects')
      setSubjects(data)
    } catch (err) {
      push(apiError(err), 'error')
    } finally {
      setLoading(false)
    }
  }, [push])

  useEffect(() => {
    load()
  }, [load])

  const openCreate = () => {
    setEditing(null)
    setForm(emptyForm)
    setError('')
    setModalOpen(true)
  }

  const openEdit = (subject) => {
    setEditing(subject)
    setForm({
      subjectName: subject.subjectName,
      subjectCode: subject.subjectCode,
      importance: subject.importance,
      difficulty: subject.difficulty,
      totalChapters: subject.totalChapters,
      completedChapters: subject.completedChapters,
      confidenceLevel: subject.confidenceLevel,
      expectedStudyHours: subject.expectedStudyHours
    })
    setError('')
    setModalOpen(true)
  }

  const update = (event) => {
    const { name, value } = event.target
    setForm((current) => ({
      ...current,
      [name]: ['totalChapters', 'completedChapters', 'confidenceLevel', 'expectedStudyHours'].includes(name)
        ? Number(value)
        : value
    }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    if (form.completedChapters > form.totalChapters) {
      setError('Completed chapters cannot be more than total chapters.')
      return
    }
    setSaving(true)
    try {
      if (editing) {
        await api.put(`/subjects/${editing.id}`, form)
        push('Subject updated')
      } else {
        await api.post('/subjects', form)
        push('Subject added with its chapter checklist')
      }
      setModalOpen(false)
      load()
    } catch (err) {
      setError(apiError(err))
    } finally {
      setSaving(false)
    }
  }

  const remove = async (subject) => {
    if (!window.confirm(`Delete ${subject.subjectName}? Its exam, chapters, sessions and logs will also be removed.`)) return
    try {
      await api.delete(`/subjects/${subject.id}`)
      push('Subject deleted')
      load()
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const openChapters = async (subject) => {
    setChapterSubject(subject)
    setChapterError('')
    setChapterTitle('')
    setChapterLoading(true)
    try {
      const { data } = await api.get(`/subjects/${subject.id}/chapters`)
      setChapters(data)
    } catch (err) {
      setChapterError(apiError(err))
    } finally {
      setChapterLoading(false)
    }
  }

  const refreshChapters = async (subjectId) => {
    const { data } = await api.get(`/subjects/${subjectId}/chapters`)
    setChapters(data)
    load()
  }

  const toggleChapter = async (chapter) => {
    try {
      await api.patch(`/chapters/${chapter.id}/toggle`)
      refreshChapters(chapterSubject.id)
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  const addChapter = async (event) => {
    event.preventDefault()
    if (!chapterTitle.trim()) return
    try {
      const nextNumber = chapters.length === 0 ? 1 : Math.max(...chapters.map((c) => c.chapterNumber)) + 1
      await api.post(`/subjects/${chapterSubject.id}/chapters`, {
        chapterNumber: nextNumber,
        title: chapterTitle.trim(),
        completed: false
      })
      setChapterTitle('')
      refreshChapters(chapterSubject.id)
      push('Chapter added')
    } catch (err) {
      setChapterError(apiError(err))
    }
  }

  const removeChapter = async (chapter) => {
    if (!window.confirm(`Delete chapter "${chapter.title}"?`)) return
    try {
      await api.delete(`/chapters/${chapter.id}`)
      refreshChapters(chapterSubject.id)
    } catch (err) {
      push(apiError(err), 'error')
    }
  }

  if (loading) return <Spinner label="Loading subjects and syllabus..." />

  const totalChapters = subjects.reduce((sum, subject) => sum + subject.totalChapters, 0)
  const completedChapters = subjects.reduce((sum, subject) => sum + subject.completedChapters, 0)
  const overall = totalChapters === 0 ? 0 : Math.round((completedChapters / totalChapters) * 100)

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Subject preparation"
        title="Your subjects"
        subtitle="Track importance, difficulty, confidence and chapter completion for every paper."
        actions={
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            <Plus size={16} /> Add subject
          </button>
        }
      />

      <div className="mini-stats">
        <div><span>Subjects</span><strong>{subjects.length}</strong></div>
        <div><span>Chapters completed</span><strong>{completedChapters}/{totalChapters}</strong></div>
        <div><span>Overall preparation</span><strong>{overall}%</strong></div>
        <div><span>Exams scheduled</span><strong>{subjects.filter((s) => s.examDate).length}</strong></div>
      </div>

      {subjects.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="Add your first subject"
          message="Enter the syllabus size, how important and difficult it feels, and your confidence level. ExamEase turns that into priorities."
          action={
            <button type="button" className="btn btn-primary" onClick={openCreate}>
              <Plus size={16} /> Add subject
            </button>
          }
        />
      ) : (
        <div className="subject-grid">
          {subjects.map((subject) => (
            <Card key={subject.id} className="subject-card" style={{ '--subject-color': subject.color }}>
              <div className="subject-head">
                <div className="subject-icon" style={{ background: `${subject.color}18`, color: subject.color }}>
                  <GraduationCap size={20} />
                </div>
                <div>
                  <h3>{subject.subjectName}</h3>
                  <p>{subject.subjectCode}</p>
                </div>
                <div className="subject-actions">
                  <button type="button" className="icon-action" onClick={() => openEdit(subject)} title="Edit subject">
                    <Pencil size={15} />
                  </button>
                  <button type="button" className="icon-action danger" onClick={() => remove(subject)} title="Delete subject">
                    <Trash2 size={15} />
                  </button>
                </div>
              </div>

              <div className="subject-badges">
                <Badge tone={subject.importance === 'HIGH' ? 'danger' : subject.importance === 'MEDIUM' ? 'warning' : 'neutral'}>
                  {subject.importance.toLowerCase()} importance
                </Badge>
                <Badge tone={subject.difficulty === 'DIFFICULT' ? 'danger' : subject.difficulty === 'MODERATE' ? 'warning' : 'success'}>
                  {subject.difficulty.toLowerCase()}
                </Badge>
                {subject.examDate ? (
                  <Badge tone={subject.daysUntilExam <= 3 ? 'danger' : 'brand'}>
                    exam in {Math.max(subject.daysUntilExam, 0)}d
                  </Badge>
                ) : (
                  <Badge tone="neutral">no exam date</Badge>
                )}
              </div>

              <div className="subject-progress">
                <Ring value={subject.preparationPercent} size={86} stroke={8} color={subject.color} />
                <div className="subject-progress-info">
                  <div><span>Chapters</span><strong>{subject.completedChapters}/{subject.totalChapters}</strong></div>
                  <div><span>Remaining</span><strong>{subject.remainingChapters}</strong></div>
                  <div><span>Expected hours</span><strong>{subject.expectedStudyHours}h</strong></div>
                </div>
              </div>

              <div className="prep-row">
                <div className="prep-row-head">
                  <span>Preparation</span>
                  <em>{Math.round(subject.preparationPercent)}%</em>
                </div>
                <ProgressBar value={subject.preparationPercent} color={subject.color} />
              </div>

              <div className="confidence-row">
                <span><Target size={14} /> Confidence</span>
                <div className="confidence-dots">
                  {stars.map((value) => (
                    <i key={value} className={value <= subject.confidenceLevel ? 'on' : ''} />
                  ))}
                </div>
              </div>

              <div className="subject-footer">
                <span>
                  {subject.examDate
                    ? <><Clock3 size={14} /> {formatDate(subject.examDate)} · {subject.examStartTime}</>
                    : <><Brain size={14} /> Add an exam date for scheduling</>}
                </span>
                <button type="button" className="btn btn-soft btn-sm" onClick={() => openChapters(subject)}>
                  <ListChecks size={15} /> Chapters
                </button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Edit subject' : 'Add subject'}
        subtitle="These values directly influence your timetable priorities."
        footer={
          <>
            <button type="button" className="btn btn-ghost" onClick={() => setModalOpen(false)}>Cancel</button>
            <button type="submit" form="subject-form" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : editing ? 'Save changes' : 'Add subject'}
            </button>
          </>
        }
      >
        <form id="subject-form" onSubmit={submit} className="form-grid">
          <Field label="Subject name" required>
            <input
              type="text"
              name="subjectName"
              value={form.subjectName}
              onChange={update}
              placeholder="Artificial Intelligence"
              required
            />
          </Field>
          <Field label="Subject code" required>
            <input
              type="text"
              name="subjectCode"
              value={form.subjectCode}
              onChange={update}
              placeholder="AI-401"
              required
            />
          </Field>

          <Field label="Importance">
            <select name="importance" value={form.importance} onChange={update}>
              <option value="HIGH">High</option>
              <option value="MEDIUM">Medium</option>
              <option value="LOW">Low</option>
            </select>
          </Field>
          <Field label="Difficulty">
            <select name="difficulty" value={form.difficulty} onChange={update}>
              <option value="EASY">Easy</option>
              <option value="MODERATE">Moderate</option>
              <option value="DIFFICULT">Difficult</option>
            </select>
          </Field>

          <Field label="Total chapters" required>
            <input type="number" name="totalChapters" min="1" max="200" value={form.totalChapters} onChange={update} required />
          </Field>
          <Field label="Completed chapters">
            <input
              type="number"
              name="completedChapters"
              min="0"
              max={form.totalChapters}
              value={form.completedChapters}
              onChange={update}
            />
          </Field>

          <Field label={`Confidence level: ${form.confidenceLevel}/5`}>
            <input
              type="range"
              name="confidenceLevel"
              min="1"
              max="5"
              value={form.confidenceLevel}
              onChange={update}
              className="range"
            />
          </Field>
          <Field label="Expected study hours" hint="Total focused hours you think this subject needs.">
            <input
              type="number"
              name="expectedStudyHours"
              min="0"
              step="0.5"
              value={form.expectedStudyHours}
              onChange={update}
            />
          </Field>

          <div className="form-span-2">
            <ErrorNote>{error}</ErrorNote>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(chapterSubject)}
        onClose={() => setChapterSubject(null)}
        title={chapterSubject ? `${chapterSubject.subjectName} chapters` : 'Chapters'}
        subtitle="Tick a chapter to update the subject preparation percentage instantly."
        size="lg"
      >
        {chapterLoading ? (
          <Spinner label="Loading chapters..." />
        ) : (
          <>
            <form className="chapter-add" onSubmit={addChapter}>
              <input
                type="text"
                value={chapterTitle}
                onChange={(event) => setChapterTitle(event.target.value)}
                placeholder="Add a chapter title"
              />
              <button type="submit" className="btn btn-primary btn-sm"><Plus size={15} /> Add</button>
            </form>
            <ErrorNote>{chapterError}</ErrorNote>
            <div className="chapter-list">
              {chapters.length === 0 && <p className="muted">No chapters yet. Add one above.</p>}
              {chapters.map((chapter) => (
                <div key={chapter.id} className={`chapter-row ${chapter.completed ? 'chapter-done' : ''}`}>
                  <button type="button" className="chapter-check" onClick={() => toggleChapter(chapter)}>
                    {chapter.completed ? <Check size={14} /> : <span />}
                  </button>
                  <span className="chapter-number">{chapter.chapterNumber}</span>
                  <div className="chapter-title">
                    <strong>{chapter.title}</strong>
                    <small>{chapter.completed ? 'Completed' : 'Pending'}</small>
                  </div>
                  <button type="button" className="icon-action danger" onClick={() => removeChapter(chapter)}>
                    <Trash2 size={15} />
                  </button>
                </div>
              ))}
            </div>
          </>
        )}
      </Modal>
    </div>
  )
}
