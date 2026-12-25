const TONE_CLASSES = {
  purple: 'border-accent-purple/30 bg-accent-purple/10 text-purple-300',
  blue: 'border-accent-blue/30 bg-accent-blue/10 text-blue-300',
  neutral: 'border-border bg-surface-elevated text-text-secondary',
  success: 'border-success/30 bg-success/10 text-green-300',
  warning: 'border-warning/30 bg-warning/10 text-amber-300',
}

function Badge({ children, tone = 'neutral', className = '' }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-medium ${TONE_CLASSES[tone] ?? TONE_CLASSES.neutral} ${className}`}
    >
      {children}
    </span>
  )
}

export default Badge

