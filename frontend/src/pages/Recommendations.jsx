import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  AlarmClock,
  AlertTriangle,
  ArrowRight,
  BookMarked,
  BookOpen,
  CalendarClock,
  CalendarPlus,
  CheckCircle2,
  Lightbulb,
  ListChecks,
  RotateCcw,
  Sparkles,
  Target,
  TrendingUp
} from 'lucide-react'
import api, { apiError } from '../api/client'
import { Badge, Card, EmptyState, ErrorNote, PageHeader, Spinner } from '../components/ui'

const ICONS = {
  'alarm-clock': AlarmClock,
  'calendar-clock': CalendarClock,
  'calendar-plus': CalendarPlus,
  'book-open': BookOpen,
  'check-circle': CheckCircle2,
  'rotate-ccw': RotateCcw,
  'trending-up': TrendingUp,
  'alert-triangle': AlertTriangle,
  'book-marked': BookMarked,
  sparkles: Sparkles,
  'list-checks': ListChecks,
  target: Target
}

const severityMeta = {
  critical: { label: 'Act now', tone: 'danger' },
  high: { label: 'High priority', tone: 'warning' },
  warning: { label: 'Worth attention', tone: 'warning' },
  info: { label: 'Good to know', tone: 'brand' }
}

export default function Recommendations() {
  const [recommendations, setRecommendations] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('all')

  const load = useCallback(async () => {
    try {
      const { data } = await api.get('/recommendations')
      setRecommendations(data)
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

  const filtered = useMemo(() => {
    if (filter === 'all') return recommendations
    if (filter === 'urgent') return recommendations.filter((rec) => ['critical', 'high'].includes(rec.severity))
    return recommendations.filter((rec) => rec.severity === filter)
  }, [recommendations, filter])

  if (loading) return <Spinner label="Reading your preparation data..." />

  const urgentCount = recommendations.filter((rec) => ['critical', 'high'].includes(rec.severity)).length

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Smart recommendations"
        title="What deserves your attention now"
        subtitle="Every insight is generated from your live subjects, exams, sessions and study logs."
        actions={
          <Link to="/timetable/generate" className="btn btn-primary">
            <Sparkles size={16} /> Act on my plan
          </Link>
        }
      />

      {error && <Card><ErrorNote>{error}</ErrorNote></Card>}

      <div className="recommendation-hero">
        <Card className="rec-hero-main">
          <div className="rec-hero-icon"><Lightbulb size={26} /></div>
          <div>
            <p className="eyebrow">Personalised for {recommendations.length ? 'your current plan' : 'a new account'}</p>
            <h2>{urgentCount > 0 ? `${urgentCount} item(s) need attention` : 'You are on track'}</h2>
            <p>
              {urgentCount > 0
                ? 'Start with the urgent items below. Recommendations refresh as soon as you update progress or complete sessions.'
                : 'Keep following your daily timetable. New recommendations appear automatically when something changes.'}
            </p>
          </div>
        </Card>
        <Card className="rec-hero-side">
          <div><strong>{recommendations.length}</strong><span>active insights</span></div>
          <div><strong>{urgentCount}</strong><span>urgent</span></div>
          <Link to="/progress" className="text-btn">Open progress <ArrowRight size={14} /></Link>
        </Card>
      </div>

      <div className="filter-row">
        {[
          { key: 'all', label: 'All' },
          { key: 'urgent', label: 'Urgent' },
          { key: 'info', label: 'Insights' }
        ].map((item) => (
          <button
            key={item.key}
            type="button"
            className={`filter-chip ${filter === item.key ? 'filter-active' : ''}`}
            onClick={() => setFilter(item.key)}
          >
            {item.label}
          </button>
        ))}
        <div className="date-nav-spacer" />
        <span className="muted small">Data source: MySQL · updated just now</span>
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          icon={Lightbulb}
          title="No recommendations in this view"
          message="Add subjects, exam dates and study sessions so ExamEase has something to analyse."
          action={<Link to="/subjects" className="btn btn-primary">Set up subjects</Link>}
        />
      ) : (
        <div className="recommendation-list">
          {filtered.map((rec, index) => {
            const Icon = ICONS[rec.icon] || Lightbulb
            const meta = severityMeta[rec.severity] || severityMeta.info
            return (
              <Card key={`${rec.title}-${index}`} className={`rec-item rec-item-${rec.severity}`}>
                <span className="rec-item-icon"><Icon size={20} /></span>
                <div className="rec-item-body">
                  <div className="rec-item-head">
                    <Badge tone={meta.tone}>{meta.label}</Badge>
                    <Badge tone="neutral">{rec.type.replaceAll('_', ' ').toLowerCase()}</Badge>
                  </div>
                  <h3>{rec.title}</h3>
                  <p>{rec.message}</p>
                </div>
                {rec.actionPath && (
                  <Link to={rec.actionPath} className="btn btn-soft btn-sm rec-action">
                    {rec.actionLabel || 'Open'} <ArrowRight size={14} />
                  </Link>
                )}
              </Card>
            )
          })}
        </div>
      )}

      <Card>
        <div className="section-title">
          <div>
            <h2>How these recommendations are generated</h2>
            <p>Simple, explainable rules &mdash; no random messages.</p>
          </div>
        </div>
        <div className="rules-grid">
          <div><AlarmClock size={18} /><h4>Exam proximity</h4><p>Counts days to each exam and raises urgency inside seven days.</p></div>
          <div><Target size={18} /><h4>Preparation level</h4><p>Compares completed chapters with the total syllabus for each subject.</p></div>
          <div><RotateCcw size={18} /><h4>Missed sessions</h4><p>Detects planned sessions from past days and suggests a rebalance.</p></div>
          <div><TrendingUp size={18} /><h4>Weekly effort</h4><p>Compares completed minutes with planned minutes for the current week.</p></div>
        </div>
      </Card>
    </div>
  )
}
