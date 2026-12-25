import { Info } from 'lucide-react'
import Badge from '../ui/Badge'
import { ConfidenceIndicator } from '../ui/ConfidenceBadge'
import ProgressBar from '../ui/ProgressBar'

function DnaTopicChart({ topics }) {
  return (
    <div className="space-y-4">
      {topics.map((item) => {
        const isLowData = item.confidence === 'LOW'

        return (
          <div
            key={item.topic}
            className="rounded-xl border border-border bg-bg-base/60 p-3.5 transition-colors hover:border-border-strong"
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex min-w-0 items-center gap-2">
                <span className="truncate text-sm font-semibold text-text-primary">
                  {item.topic}
                </span>
                <Badge
                  tone={
                    isLowData
                      ? 'neutral'
                      : item.score >= 75
                        ? 'blue'
                        : item.score >= 55
                          ? 'purple'
                          : 'warning'
                  }
                >
                  {item.status}
                </Badge>
              </div>
              <div className="flex items-center gap-3">
                <ConfidenceIndicator level={item.confidence} />
                <span className="w-10 text-right font-mono text-sm font-bold text-text-primary">
                  {isLowData ? '—' : `${item.score}%`}
                </span>
              </div>
            </div>

            <ProgressBar
              value={isLowData ? 0 : item.score}
              tone={item.color}
              className="mt-2.5"
            />

            <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px] text-text-muted">
              <span>
                {item.solved} solved · {item.attempts} sample attempts
              </span>
              {isLowData && (
                <span>Confidence gate: needs 3+ attempts to score</span>
              )}
            </div>
          </div>
        )
      })}

      <div className="flex items-start gap-2 rounded-lg border border-border bg-surface-elevated/50 px-3 py-2.5 text-[11px] leading-relaxed text-text-muted">
        <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-blue-300" />
        <p>
          Illustrative DNA preview: topics with fewer than{' '}
          <strong className="text-text-secondary">3 attempts</strong> stay
          unscored (<code className="text-text-secondary">LOW</code> confidence)
          so one attempt never mislabels your skill.
        </p>
      </div>
    </div>
  )
}

export default DnaTopicChart

