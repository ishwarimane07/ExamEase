import { Link } from 'react-router-dom'
import {
  ArrowRight,
  BarChart3,
  BrainCircuit,
  CalendarCheck2,
  CheckCircle2,
  Clock3,
  Download,
  GraduationCap,
  LayoutDashboard,
  ShieldCheck,
  Sparkles,
  Target
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'

const features = [
  {
    icon: BrainCircuit,
    title: 'Priority engine',
    text: 'Every subject gets a live priority score from exam dates, difficulty, importance and how much syllabus is left.'
  },
  {
    icon: CalendarCheck2,
    title: 'Day-by-day plans',
    text: 'Study blocks, revision windows and real breaks placed inside the hours you actually have.'
  },
  {
    icon: BarChart3,
    title: 'Progress you can see',
    text: 'Chapter checklists, preparation percentages and weekly productivity charts backed by MySQL.'
  },
  {
    icon: Target,
    title: 'Exam-aware scheduling',
    text: 'After each paper the plan shifts focus to the next exam. Nothing is ever scheduled after an exam.'
  },
  {
    icon: Sparkles,
    title: 'Smart recommendations',
    text: 'Missed a session? Exam in two days? ExamEase tells you what matters next, in plain language.'
  },
  {
    icon: Download,
    title: 'PDF timetables',
    text: 'Download your daily routine or the complete preparation plan and study offline.'
  }
]

const steps = [
  { number: '01', title: 'Add your exams', text: 'Subjects, codes, dates, timings and syllabus size.' },
  { number: '02', title: 'Set your study style', text: 'Daily hours, start time, session length, breaks and revision days.' },
  { number: '03', title: 'Generate and follow', text: 'Get a prioritised timetable, tick sessions and watch progress build.' }
]

export default function Landing() {
  const { token } = useAuth()
  const startLink = token ? '/dashboard' : '/register'

  return (
    <div className="landing">
      <nav className="landing-nav">
        <Link to="/" className="brand brand-light">
          <span className="brand-mark"><GraduationCap size={22} /></span>
          <div>
            <strong>ExamEase</strong>
            <small>Study smarter</small>
          </div>
        </Link>
        <div className="landing-links">
          <a href="#features">Features</a>
          <a href="#how">How it works</a>
          <a href="#preview">Preview</a>
        </div>
        <div className="landing-actions">
          {token ? (
            <Link to="/dashboard" className="btn btn-primary">Go to dashboard <ArrowRight size={16} /></Link>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost-light">Sign in</Link>
              <Link to="/register" className="btn btn-primary">Get started free</Link>
            </>
          )}
        </div>
      </nav>

      <header className="hero">
        <div className="hero-glow hero-glow-one" />
        <div className="hero-glow hero-glow-two" />
        <div className="hero-copy">
          <span className="hero-pill"><Sparkles size={14} /> Built for real exam pressure</span>
          <h1>Turn exam panic into a plan you can actually follow.</h1>
          <p>
            ExamEase studies your exam dates, syllabus, difficulty and daily routine, then builds a
            realistic study timetable with priorities, revision and breaks &mdash; not equal hours for
            every subject.
          </p>
          <div className="hero-actions">
            <Link to={startLink} className="btn btn-primary btn-lg">
              Start planning free <ArrowRight size={18} />
            </Link>
            <a href="#preview" className="btn btn-outline-light btn-lg">See the planner</a>
          </div>
          <div className="hero-trust">
            <span><CheckCircle2 size={15} /> Individual accounts</span>
            <span><ShieldCheck size={15} /> BCrypt passwords</span>
            <span><Clock3 size={15} /> Ready in 2 minutes</span>
          </div>
        </div>

        <div className="hero-visual" id="preview">
          <div className="preview-window">
            <div className="preview-bar">
              <span /><span /><span />
              <em>examease / dashboard</em>
            </div>
            <div className="preview-body">
              <div className="preview-head">
                <div>
                  <small>Good evening, Student</small>
                  <strong>4 exams. 23 days. One clear plan.</strong>
                </div>
                <span className="preview-pill">On track</span>
              </div>
              <div className="preview-stats">
                <div><small>Preparation</small><strong>68%</strong></div>
                <div><small>Today</small><strong>3 sessions</strong></div>
                <div><small>Next exam</small><strong>5 days</strong></div>
              </div>
              <div className="preview-grid">
                <div className="preview-chart">
                  <div className="preview-chart-head">
                    <span>Weekly productivity</span>
                    <em>+18%</em>
                  </div>
                  <div className="preview-bars">
                    {[45, 68, 52, 84, 61, 92, 73].map((value, index) => (
                      <div key={index} className="preview-bar-col">
                        <span style={{ height: `${value}%` }} />
                        <small>{['M', 'T', 'W', 'T', 'F', 'S', 'S'][index]}</small>
                      </div>
                    ))}
                  </div>
                </div>
                <div className="preview-next">
                  <small>Up next</small>
                  <strong>Statistics</strong>
                  <span>Revision &middot; 18:00</span>
                  <div className="preview-progress"><span style={{ width: '72%' }} /></div>
                  <em>72% prepared</em>
                </div>
              </div>
              <div className="preview-sessions">
                {[
                  { time: '08:00', name: 'Artificial Intelligence', tone: '#6366f1', tag: 'Study' },
                  { time: '13:30', name: 'Statistics', tone: '#f59e0b', tag: 'Revision' },
                  { time: '18:00', name: 'Java', tone: '#10b981', tag: 'Practice' }
                ].map((row) => (
                  <div key={row.time} className="preview-session">
                    <span>{row.time}</span>
                    <i style={{ background: row.tone }} />
                    <strong>{row.name}</strong>
                    <em>{row.tag}</em>
                  </div>
                ))}
              </div>
            </div>
          </div>
          <div className="floating-card floating-score">
            <BrainCircuit size={18} />
            <div><small>Priority score</small><strong>AI &middot; 1,240</strong></div>
          </div>
          <div className="floating-card floating-streak">
            <Target size={18} />
            <div><small>Study streak</small><strong>6 days</strong></div>
          </div>
        </div>
      </header>

      <section className="landing-section" id="features">
        <div className="section-intro">
          <p className="eyebrow">Everything in one place</p>
          <h2>A study planner that understands exams, not just to-do lists.</h2>
          <p>
            Six connected modules keep your syllabus, timetable, progress and reminders in sync.
          </p>
        </div>
        <div className="feature-grid">
          {features.map((feature) => (
            <article className="feature-card" key={feature.title}>
              <span className="feature-icon"><feature.icon size={21} /></span>
              <h3>{feature.title}</h3>
              <p>{feature.text}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="landing-section landing-how" id="how">
        <div className="section-intro">
          <p className="eyebrow">How it works</p>
          <h2>Three steps from chaos to a daily routine.</h2>
        </div>
        <div className="steps">
          {steps.map((step) => (
            <div className="step" key={step.number}>
              <span>{step.number}</span>
              <h3>{step.title}</h3>
              <p>{step.text}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="landing-cta">
        <div>
          <p className="eyebrow">Your next exam is already on the calendar</p>
          <h2>Make the days before it count.</h2>
          <p>Create your free account and generate your first personalised timetable today.</p>
        </div>
        <Link to={startLink} className="btn btn-light btn-lg">
          <LayoutDashboard size={18} /> Build my study plan
        </Link>
      </section>

      <footer className="landing-footer">
        <Link to="/" className="brand brand-light">
          <span className="brand-mark"><GraduationCap size={20} /></span>
          <div><strong>ExamEase</strong><small>Smart exam preparation</small></div>
        </Link>
        <p>Java 17 &middot; Spring Boot &middot; React &middot; MySQL</p>
        <p>&copy; {new Date().getFullYear()} ExamEase. Built as a full-stack engineering project.</p>
      </footer>
    </div>
  )
}
