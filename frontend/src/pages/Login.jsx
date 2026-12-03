import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, Eye, EyeOff, GraduationCap, Lock, Mail, ShieldCheck } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import { apiError } from '../api/client'
import { ErrorNote } from '../components/ui'

export default function Login() {
  const { login } = useAuth()
  const { push } = useToast()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '' })
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const update = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await login(form.email.trim(), form.password)
      push('Welcome back!')
      navigate('/dashboard')
    } catch (err) {
      setError(apiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <aside className="auth-aside">
        <Link to="/" className="brand brand-light">
          <span className="brand-mark"><GraduationCap size={22} /></span>
          <div><strong>ExamEase</strong><small>Study smarter</small></div>
        </Link>
        <div className="auth-aside-copy">
          <h1>Walk into every exam prepared.</h1>
          <p>
            Your subjects, priorities, revision windows and daily routine &mdash; planned around the
            time you actually have.
          </p>
          <ul>
            <li><ShieldCheck size={18} /> Passwords hashed with BCrypt</li>
            <li><ArrowRight size={18} /> A timetable that adapts to missed sessions</li>
            <li><ArrowRight size={18} /> Progress and PDF exports included</li>
          </ul>
        </div>
        <div className="auth-quote">
          <p>&ldquo;Consistency beats cramming. The plan just makes consistency easier.&rdquo;</p>
          <span>ExamEase study philosophy</span>
        </div>
      </aside>

      <main className="auth-main">
        <div className="auth-card">
          <p className="eyebrow">Student login</p>
          <h2>Welcome back</h2>
          <p className="auth-sub">Sign in to continue your preparation.</p>

          <form onSubmit={submit} className="auth-form">
            <label className="field">
              <span className="field-label">Email address</span>
              <span className="input-icon">
                <Mail size={17} />
                <input
                  type="email"
                  name="email"
                  value={form.email}
                  onChange={update}
                  placeholder="you@example.com"
                  autoComplete="email"
                  required
                />
              </span>
            </label>

            <label className="field">
              <span className="field-label">Password</span>
              <span className="input-icon">
                <Lock size={17} />
                <input
                  type={showPassword ? 'text' : 'password'}
                  name="password"
                  value={form.password}
                  onChange={update}
                  placeholder="Your password"
                  autoComplete="current-password"
                  required
                />
                <button
                  type="button"
                  className="input-action"
                  onClick={() => setShowPassword((value) => !value)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </span>
            </label>

            <ErrorNote>{error}</ErrorNote>

            <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
              {loading ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          <p className="auth-switch">
            New to ExamEase? <Link to="/register">Create a free account</Link>
          </p>
        </div>
      </main>
    </div>
  )
}
