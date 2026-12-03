import { Link } from 'react-router-dom'
import { Compass, GraduationCap } from 'lucide-react'

export default function NotFound() {
  return (
    <div className="screen-loader notfound">
      <span className="brand-mark"><GraduationCap size={30} /></span>
      <h1>404</h1>
      <p>This page is not on the timetable.</p>
      <Link to="/dashboard" className="btn btn-primary">
        <Compass size={17} /> Back to dashboard
      </Link>
    </div>
  )
}
