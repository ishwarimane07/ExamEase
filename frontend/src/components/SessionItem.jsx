import { Check, Clock3, RotateCw, SkipForward, Trash2, BookOpen, Coffee } from 'lucide-react'
import { timeLabel } from '../utils/date'

const statusTone = {
  COMPLETED: 'success',
  SKIPPED: 'danger',
  MISSED: 'warning',
  PLANNED: 'neutral'
}

const typeLabel = {
  STUDY: 'Study',
  REVISION: 'Revision',
  PERSONAL: 'Personal',
  BREAK: 'Break'
}

export default function SessionItem({
  session,
  onComplete,
  onSkip,
  onDelete,
  onReschedule,
  compact = false
}) {
  const done = session.status === 'COMPLETED'
  const skipped = session.status === 'SKIPPED' || session.status === 'MISSED'
  const TypeIcon = session.sessionType === 'REVISION' ? RotateCw : session.sessionType === 'PERSONAL' ? BookOpen : Coffee

  return (
    <article
      className={`session ${done ? 'session-done' : ''} ${skipped ? 'session-missed' : ''} ${compact ? 'session-compact' : ''}`}
      style={{ '--session-color': session.color || '#6366f1' }}
    >
      <div className="session-time">
        <strong>{timeLabel(session.startTime)}</strong>
        <span>{timeLabel(session.endTime)}</span>
      </div>
      <div className="session-main">
        <div className="session-heading">
          <h4>{session.subjectName || 'Personal session'}</h4>
          <div className="chip-row">
            <span className={`chip chip-${session.sessionType?.toLowerCase()}`}>
              <TypeIcon size={12} /> {typeLabel[session.sessionType] || session.sessionType}
            </span>
            <span className={`chip chip-${statusTone[session.status] || 'neutral'}`}>
              {session.status?.toLowerCase()}
            </span>
            <span className="chip chip-ghost">{session.durationMinutes} min</span>
          </div>
        </div>
        {!compact && session.notes && <p className="session-note">{session.notes}</p>}
      </div>
      {!compact && (
        <div className="session-actions">
          {!done && !skipped && (
            <>
              <button type="button" className="icon-action success" title="Mark complete" onClick={() => onComplete?.(session)}>
                <Check size={16} />
              </button>
              <button type="button" className="icon-action" title="Skip session" onClick={() => onSkip?.(session)}>
                <SkipForward size={16} />
              </button>
              <button type="button" className="icon-action" title="Reschedule" onClick={() => onReschedule?.(session)}>
                <Clock3 size={16} />
              </button>
            </>
          )}
          <button type="button" className="icon-action danger" title="Delete session" onClick={() => onDelete?.(session)}>
            <Trash2 size={16} />
          </button>
        </div>
      )}
    </article>
  )
}
