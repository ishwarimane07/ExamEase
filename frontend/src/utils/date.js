export function toISO(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function todayISO() {
  return toISO(new Date())
}

export function parseISO(value) {
  if (!value) return new Date()
  return new Date(`${value}T00:00:00`)
}

export function addDays(value, days) {
  const date = typeof value === 'string' ? parseISO(value) : new Date(value)
  date.setDate(date.getDate() + days)
  return toISO(date)
}

export function formatDate(value, options = {}) {
  if (!value) return '—'
  const date = typeof value === 'string' ? parseISO(value) : value
  return date.toLocaleDateString('en-IN', {
    weekday: options.weekday,
    day: 'numeric',
    month: 'short',
    year: options.year
  })
}

export function formatLongDate(value) {
  return formatDate(value, { weekday: 'long', year: 'numeric' })
}

export function formatMonth(value) {
  const date = typeof value === 'string' ? parseISO(value) : value
  return date.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' })
}

export function monthKey(value) {
  const date = typeof value === 'string' ? parseISO(value) : value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`
}

export function startOfWeek(value) {
  const date = typeof value === 'string' ? parseISO(value) : new Date(value)
  const day = date.getDay()
  const diff = day === 0 ? -6 : 1 - day
  date.setDate(date.getDate() + diff)
  return toISO(date)
}

export function monthMatrix(year, monthIndex) {
  const first = new Date(year, monthIndex, 1)
  const startDay = first.getDay() === 0 ? 6 : first.getDay() - 1
  const start = new Date(year, monthIndex, 1 - startDay)
  const weeks = []
  for (let w = 0; w < 6; w += 1) {
    const week = []
    for (let d = 0; d < 7; d += 1) {
      const date = new Date(start)
      date.setDate(start.getDate() + w * 7 + d)
      week.push({ iso: toISO(date), day: date.getDate(), inMonth: date.getMonth() === monthIndex })
    }
    weeks.push(week)
  }
  return weeks
}

export function daysUntil(value) {
  if (!value) return null
  const today = parseISO(todayISO())
  const target = parseISO(value)
  return Math.round((target - today) / 86400000)
}

export function hoursFromMinutes(minutes) {
  const value = (minutes || 0) / 60
  return Math.round(value * 10) / 10
}

export function timeLabel(value) {
  if (!value) return ''
  if (/^\d{2}:\d{2}$/.test(value)) {
    const [h, m] = value.split(':').map(Number)
    const suffix = h >= 12 ? 'PM' : 'AM'
    const hour = h % 12 === 0 ? 12 : h % 12
    return `${hour}:${String(m).padStart(2, '0')} ${suffix}`
  }
  return value
}

export function greeting() {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 17) return 'Good afternoon'
  return 'Good evening'
}
