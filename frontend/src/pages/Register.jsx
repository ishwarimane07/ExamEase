import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  ArrowRight,
  BookOpenCheck,
  Eye,
  EyeOff,
  GraduationCap,
  Lock,
  Mail,
  ShieldCheck,
  Sparkles,
  User
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../context/ToastContext'
import { apiError } from '../api/client'
import { ErrorNote } from '../components/ui'

const initial = {
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
  phone: '',
  college: '',
  course: ''
}

export default function Register() {
  const { register } = useAuth()
  const { push } = useToast()
  const navigate = useNavigate()
  const [form, setForm] = useState(initial)
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const update = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    if (form.password.length < 6) {
      setError('Password must be at least 6 characters long.')
      return
    }
    if (form.password !== form.confirmPassword) {
      setError('Passwords do not match.')
      return
    }
    setLoading(true)
    try {
      await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        phone: form.phone || null,
        college: form.college || null,
        course: form.course || null
      })
      push('Account created. Add your first subject to begin.')
      navigate('/subjects')
    } catch (err) {
      setError(apiError(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page auth-page-register">
      <aside className="auth-aside">
        <Link to="/" className="brand brand-light">
          <span className="brand-mark"><GraduationCap size={22} /></span>
          <div><strong>ExamEase</strong><small>Study smarter</small></div>
        </Link>
        <div className="auth-aside-copy">
          <h1>Your exams deserve a real plan.</h1>
          <p>
            Create your student account and let ExamEase turn exam dates and syllabus into a clear
            day-by-day routine.
          </p>
          <ul>
            <li><Sparkles size={18} /> Intelligent priority-based timetable</li>
            <li><BookOpenCheck size={18} /> Chapter-level progress tracking</li>
            <li><ShieldCheck size={18} /> Private, individual student accounts</li>
          </ul>
        </div>
        <div className="auth-quote">
          <p>&ldquo;The best timetable is the one you can actually follow tomorrow morning.&rdquo;</p>
          <span>Built for real student schedules</span>
        </div>
      </aside>

      <main className="auth-main">
        <div className="auth-card auth-card-wide">
          <p className="eyebrow">Create account</p>
          <h2>Start preparing smarter</h2>
          <p className="auth-sub">Free for students. Your data stays in your own account.</p>

          <form onSubmit={submit} className="auth-form">
            <div className="form-grid">
              <label className="field form-span-2">
                <span className="field-label">Full name <em>*</em></span>
                <span className="input-icon">
                  <User size={17} />
                  <input
                    type="text"
                    name="fullName"
                    value={form.fullName}
                    onChange={update}
                    placeholder="Ishwari Vijay Mane"
                    autoComplete="name"
                    required
                  />
                </span>
              </label>

              <label className="field form-span-2">
                <span className="field-label">Email address <em>*</em></span>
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
                <span className="field-label">Password <em>*</em></span>
                <span className="input-icon">
                  <Lock size={17} />
                  <input
                    type={showPassword ? 'text' : 'password'}
                    name="password"
                    value={form.password}
                    onChange={update}
                    placeholder="Min. 6 characters"
                    autoComplete="new-password"
                    minLength={6}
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

              <label className="field">
                <span className="field-label">Confirm password <em>*</em></span>
                <span className="input-icon">
                  <Lock size={17} />
                  <input
                    type={showPassword ? 'text' : 'password'}
                    name="confirmPassword"
                    value={form.confirmPassword}
                    onChange={update}
                    placeholder="Repeat password"
                    autoComplete="new-password"
                    required
                  />
                </span>
              </label>

              <label className="field">
                <span className="field-label">Phone (optional)</span>
                <input
                  type="tel"
                  name="phone"
                  value={form.phone}
                  onChange={update}
                  placeholder="+91 98765 43210"
                />
              </label>

              <label className="field">
                <span className="field-label">Course (optional)</span>
                <input
                  type="text"
                  name="course"
                  value={form.course}
                  onChange={update}
                  placeholder="B.E. Computer Engineering"
                />
              </label>

              <label className="field form-span-2">
                <span className="field-label">College (optional)</span>
                <input
                  type="text"
                  name="college"
                  value={form.college}
                  onChange={update}
                  placeholder="Your college name"
                />
              </label>
            </div>

            <ErrorNote>{error}</ErrorNote>

            <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
              {loading ? 'Creating account...' : 'Create my account'} <ArrowRight size={17} />
            </button>
          </form>

          <p className="auth-switch">
            Already have an account? <Link to="/login">Sign in</Link>
          </p>
        </div>
      </main>
    </div>
  )
}
