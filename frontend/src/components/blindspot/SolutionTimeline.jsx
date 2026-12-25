import {
  AlertTriangle,
  CheckCircle2,
  Eye,
  GitCommitHorizontal,
  TrendingUp,
} from 'lucide-react'
import { ConfidenceIndicator, PatternStatusBadge } from '../ui/ConfidenceBadge'

const TONE_ICON = {
  neutral: { icon: Eye, ring: 'border-border-strong bg-surface-elevated text-text-secondary' },
  warning: { icon: AlertTriangle, ring: 'border-warning/40 bg-warning/10 text-amber-300' },
  purple: { icon: GitCommitHorizontal, ring: 'border-accent-purple/40 bg-accent-purple/15 text-purple-300' },
  blue: { icon: TrendingUp, ring: 'border-accent-blue/40 bg-accent-blue/15 text-blue-300' },
  success: { icon: CheckCircle2, ring: 'border-success/40 bg-success/10 text-green-300' },
}

function SolutionTimeline({ steps }) {
  return (
    <ol className="relative space-y-5 pl-1">
      {/* Vertical connector line */}
      <span
        className="pointer-events-none absolute top-4 bottom-4 left-[17px] w-px bg-gradient-to-b from-border-strong via-accent-purple/50 to-success/60"
        aria-hidden="true"
      />

      {steps.map((step) => {
        const meta = TONE_ICON[step.tone] ?? TONE_ICON.neutral
        const Icon = meta.icon

        return (
          <li key={step.id} className="relative flex items-start gap-3.5">
            <span
              className={`relative z-10 flex h-8 w-8 shrink-0 items-center justify-center rounded-full border ${meta.ring}`}
            >
              <Icon className="h-3.5 w-3.5" />
            </span>

            <div className="min-w-0 flex-1 rounded-xl border border-border bg-bg-base/60 p-3 transition-colors hover:border-border-strong hover:bg-surface-elevated/60">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2">
                  <PatternStatusBadge status={step.stage} />
                  <ConfidenceIndicator level={step.confidence} />
                </div>
                <span className="font-mono text-[10px] text-text-muted">
                  {step.time}
                </span>
              </div>
              <p className="mt-2 text-xs font-semibold text-text-primary">
                {step.label}
              </p>
              <p className="mt-0.5 text-xs leading-relaxed text-text-secondary">
                {step.note}
              </p>
            </div>
          </li>
        )
      })}
    </ol>
  )
}

export default SolutionTimeline

