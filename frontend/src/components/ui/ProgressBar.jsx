const FILL_STYLES = {
  purple: 'bg-gradient-to-r from-violet-500 to-purple-400',
  blue: 'bg-gradient-to-r from-blue-500 to-cyan-400',
  gradient: 'bg-gradient-to-r from-accent-purple to-accent-blue',
  warning: 'bg-gradient-to-r from-amber-500 to-yellow-400',
  success: 'bg-gradient-to-r from-emerald-500 to-green-400',
  neutral: 'bg-border-strong',
}

function ProgressBar({ value = 0, tone = 'gradient', className = '' }) {
  const clamped = Math.max(0, Math.min(100, value))

  return (
    <div
      className={`h-2 w-full overflow-hidden rounded-full bg-bg-base ring-1 ring-inset ring-border ${className}`}
      role="progressbar"
      aria-valuenow={clamped}
      aria-valuemin={0}
      aria-valuemax={100}
    >
      <div
        className={`h-full rounded-full transition-all duration-500 ease-out ${FILL_STYLES[tone] ?? FILL_STYLES.gradient}`}
        style={{ width: `${clamped}%` }}
      />
    </div>
  )
}

export default ProgressBar

