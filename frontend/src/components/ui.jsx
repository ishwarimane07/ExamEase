import { AlertCircle, Loader2, X } from 'lucide-react'

export function PageHeader({ eyebrow, title, subtitle, actions }) {
  return (
    <header className="page-header">
      <div>
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
        {subtitle && <p className="page-subtitle">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </header>
  )
}

export function Card({ className = '', children, ...rest }) {
  return (
    <section className={`card ${className}`} {...rest}>
      {children}
    </section>
  )
}

export function StatCard({ icon: Icon, label, value, suffix, hint, tone = 'brand' }) {
  return (
    <div className={`stat-card stat-${tone}`}>
      <div className="stat-icon">{Icon && <Icon size={22} />}</div>
      <div className="stat-body">
        <p>{label}</p>
        <h3>
          {value}
          {suffix && <span className="stat-suffix">{suffix}</span>}
        </h3>
        {hint && <span className="stat-hint">{hint}</span>}
      </div>
    </div>
  )
}

export function Badge({ children, tone = 'neutral' }) {
  return <span className={`badge badge-${tone}`}>{children}</span>
}

export function ProgressBar({ value = 0, color, height = 8, className = '' }) {
  const safe = Math.max(0, Math.min(100, Number(value) || 0))
  return (
    <div className={`progress ${className}`} style={{ height }}>
      <span style={{ width: `${safe}%`, background: color }} />
    </div>
  )
}

export function Ring({ value = 0, size = 110, stroke = 11, color = '#6366f1', label }) {
  const safe = Math.max(0, Math.min(100, Number(value) || 0))
  const radius = (size - stroke) / 2
  const circumference = 2 * Math.PI * radius
  const offset = circumference - (safe / 100) * circumference
  return (
    <div className="ring" style={{ width: size, height: size }}>
      <svg width={size} height={size}>
        <circle
          className="ring-track"
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          strokeWidth={stroke}
        />
        <circle
          className="ring-value"
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke={color}
          strokeWidth={stroke}
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          strokeLinecap="round"
          transform={`rotate(-90 ${size / 2} ${size / 2})`}
        />
      </svg>
      <div className="ring-label">
        <strong>{Math.round(safe)}%</strong>
        {label && <span>{label}</span>}
      </div>
    </div>
  )
}

export function EmptyState({ icon: Icon = AlertCircle, title, message, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon">{Icon && <Icon size={26} />}</div>
      <h3>{title}</h3>
      {message && <p>{message}</p>}
      {action}
    </div>
  )
}

export function Spinner({ label = 'Loading...' }) {
  return (
    <div className="loading-block">
      <Loader2 className="spin" size={24} />
      <span>{label}</span>
    </div>
  )
}

export function Modal({ open, onClose, title, subtitle, children, footer, size = 'md' }) {
  if (!open) return null
  return (
    <div className="modal-overlay" role="dialog" aria-modal="true" onMouseDown={onClose}>
      <div className={`modal modal-${size}`} onMouseDown={(event) => event.stopPropagation()}>
        <header className="modal-header">
          <div>
            <h2>{title}</h2>
            {subtitle && <p>{subtitle}</p>}
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </header>
        <div className="modal-body">{children}</div>
        {footer && <footer className="modal-footer">{footer}</footer>}
      </div>
    </div>
  )
}

export function Field({ label, hint, children, required }) {
  return (
    <label className="field">
      <span className="field-label">
        {label}
        {required && <em>*</em>}
      </span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  )
}

export function ErrorNote({ children }) {
  if (!children) return null
  return (
    <p className="error-note">
      <AlertCircle size={15} /> {children}
    </p>
  )
}

export function SectionTitle({ title, subtitle, action }) {
  return (
    <div className="section-title">
      <div>
        <h2>{title}</h2>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {action}
    </div>
  )
}
