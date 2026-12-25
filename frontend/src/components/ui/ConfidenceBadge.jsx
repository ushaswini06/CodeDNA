import Badge from './Badge'

const STATUS_META = {
  OBSERVED: { label: 'Observed', tone: 'neutral' },
  EMERGING: { label: 'Emerging', tone: 'warning' },
  CONFIRMED_PATTERN: { label: 'Confirmed Pattern', tone: 'purple' },
  IMPROVING: { label: 'Improving', tone: 'blue' },
  MASTERED: { label: 'Mastered', tone: 'success' },
}

const CONFIDENCE_DOTS = {
  HIGH: { label: 'High confidence', color: 'text-purple-300', dot: 'bg-purple-400' },
  MEDIUM: { label: 'Medium confidence', color: 'text-blue-300', dot: 'bg-blue-400' },
  LOW: { label: 'Low confidence', color: 'text-text-muted', dot: 'bg-text-muted' },
}

export function PatternStatusBadge({ status }) {
  const meta = STATUS_META[status] ?? STATUS_META.OBSERVED
  return <Badge tone={meta.tone}>{meta.label}</Badge>
}

export function ConfidenceIndicator({ level = 'LOW' }) {
  const meta = CONFIDENCE_DOTS[level] ?? CONFIDENCE_DOTS.LOW
  return (
    <span className={`inline-flex items-center gap-1.5 text-[11px] font-medium ${meta.color}`}>
      <span className={`h-1.5 w-1.5 rounded-full ${meta.dot}`} aria-hidden="true" />
      {meta.label}
    </span>
  )
}

