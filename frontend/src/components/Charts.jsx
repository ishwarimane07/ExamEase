import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts'

const tooltipStyle = {
  borderRadius: 12,
  border: '1px solid #e5e9f2',
  boxShadow: '0 12px 30px rgba(15, 23, 42, 0.12)',
  fontSize: 12
}

function LegendName(value) {
  if (value === 'completedHours') return 'Completed'
  if (value === 'plannedHours') return 'Planned'
  return value
}

export function ProductivityArea({ data = [] }) {
  return (
    <ResponsiveContainer width="100%" height={260}>
      <AreaChart data={data} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
        <defs>
          <linearGradient id="completedFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#6366f1" stopOpacity={0.35} />
            <stop offset="100%" stopColor="#6366f1" stopOpacity={0.02} />
          </linearGradient>
          <linearGradient id="plannedFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#22d3ee" stopOpacity={0.28} />
            <stop offset="100%" stopColor="#22d3ee" stopOpacity={0.02} />
          </linearGradient>
        </defs>
        <CartesianGrid strokeDasharray="4 6" stroke="#e9eef6" vertical={false} />
        <XAxis dataKey="day" tickLine={false} axisLine={false} tick={{ fill: '#94a3b8', fontSize: 12 }} />
        <YAxis tickLine={false} axisLine={false} tick={{ fill: '#94a3b8', fontSize: 12 }} unit="h" />
        <Tooltip contentStyle={tooltipStyle} formatter={(value, name) => [`${value}h`, LegendName(name)]} />
        <Area
          type="monotone"
          dataKey="plannedHours"
          stroke="#22d3ee"
          strokeWidth={2}
          fill="url(#plannedFill)"
          name="plannedHours"
        />
        <Area
          type="monotone"
          dataKey="completedHours"
          stroke="#6366f1"
          strokeWidth={2.4}
          fill="url(#completedFill)"
          name="completedHours"
        />
      </AreaChart>
    </ResponsiveContainer>
  )
}

export function ProductivityBars({ data = [] }) {
  return (
    <ResponsiveContainer width="100%" height={280}>
      <BarChart data={data} margin={{ top: 8, right: 8, left: -18, bottom: 0 }} barGap={6}>
        <CartesianGrid strokeDasharray="4 6" stroke="#e9eef6" vertical={false} />
        <XAxis dataKey="day" tickLine={false} axisLine={false} tick={{ fill: '#94a3b8', fontSize: 12 }} />
        <YAxis tickLine={false} axisLine={false} tick={{ fill: '#94a3b8', fontSize: 12 }} unit="h" />
        <Tooltip contentStyle={tooltipStyle} formatter={(value, name) => [`${value}h`, LegendName(name)]} />
        <Legend formatter={LegendName} iconType="circle" iconSize={8} />
        <Bar dataKey="plannedHours" fill="#c7d2fe" radius={[6, 6, 0, 0]} name="plannedHours" />
        <Bar dataKey="completedHours" fill="#6366f1" radius={[6, 6, 0, 0]} name="completedHours">
          {data.map((entry) => (
            <Cell key={`${entry.date}-bar`} fill={entry.completedHours >= entry.plannedHours && entry.plannedHours > 0 ? '#10b981' : '#6366f1'} />
          ))}
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  )
}
