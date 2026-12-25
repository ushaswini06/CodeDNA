import { ArrowRight, ChevronDown, ChevronUp, FileWarning } from 'lucide-react'
import { useState } from 'react'
import Button from '../ui/Button'
import Card from '../ui/Card'
import {
  ConfidenceIndicator,
  PatternStatusBadge,
} from '../ui/ConfidenceBadge'

const REPEAT_MAX = 4

function RepeatMeter({ count, status }) {
  const filledColor =
    status === 'CONFIRMED_PATTERN'
      ? 'bg-accent-purple'
      : status === 'EMERGING'
        ? 'bg-warning'
        : 'bg-text-muted'

  return (
    <div
      className="flex items-center gap-1"
      aria-label={`${count} recorded occurrences`}
      title={`${count} occurrences`}
    >
      {Array.from({ length: REPEAT_MAX }).map((_, idx) => (
        <span
          key={idx}
          className={`h-2 w-4 rounded-xs transition-colors ${
            idx < Math.min(count, REPEAT_MAX) ? filledColor : 'bg-border'
          }`}
        />
      ))}
    </div>
  )
}

function BlindSpotCard({ spot, defaultExpanded = false }) {
  const [expanded, setExpanded] = useState(defaultExpanded)

  return (
    <Card
      className={`transition-all duration-200 hover:border-border-strong ${
        spot.status === 'CONFIRMED_PATTERN'
          ? 'border-accent-purple/30 bg-gradient-to-br from-surface via-surface to-accent-purple/[0.06]'
          : ''
      }`}
    >
      {/* Header row */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <PatternStatusBadge status={spot.status} />
            <span className="rounded-md border border-border bg-bg-base px-2 py-0.5 font-mono text-[10px] text-text-muted">
              {spot.code}
            </span>
            <span className="text-xs text-text-muted">· {spot.topic}</span>
          </div>
          <h3 className="mt-2.5 text-base font-semibold text-text-primary">
            {spot.name}
          </h3>
          <p className="mt-1 text-xs leading-relaxed text-text-secondary">
            {spot.summary}
          </p>
        </div>

        <div className="flex shrink-0 flex-row items-center justify-between gap-3 sm:flex-col sm:items-end sm:gap-1.5">
          <RepeatMeter count={spot.occurrences} status={spot.status} />
          <ConfidenceIndicator level={spot.confidence} />
        </div>
      </div>

      {/* Multi-attempt metrics strip */}
      <div className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-1.5 border-y border-border/80 py-2.5 text-xs text-text-secondary">
        <span>
          <strong className="font-semibold text-text-primary">
            {spot.occurrences}
          </strong>{' '}
          {spot.occurrences === 1 ? 'occurrence' : 'occurrences'}
        </span>
        <span className="text-border-strong">•</span>
        <span>
          <strong className="font-semibold text-text-primary">
            {spot.distinctQuestions}
          </strong>{' '}
          distinct {spot.distinctQuestions === 1 ? 'question' : 'questions'}
        </span>
        <span className="text-border-strong">•</span>
        <span>Category: {spot.category}</span>
      </div>

      {/* Expandable evidence list */}
      <div className="mt-3">
        <button
          type="button"
          onClick={() => setExpanded((prev) => !prev)}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-blue-300 transition-colors hover:text-blue-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-blue/50"
        >
          {expanded ? (
            <ChevronUp className="h-3.5 w-3.5" />
          ) : (
            <ChevronDown className="h-3.5 w-3.5" />
          )}
          {expanded ? 'Hide' : 'View'} evidence from {spot.evidence.length}{' '}
          sample {spot.evidence.length === 1 ? 'attempt' : 'attempts'}
        </button>

        {expanded && (
          <ul className="mt-3 space-y-2">
            {spot.evidence.map((item) => (
              <li
                key={`${spot.id}-${item.question}`}
                className="flex items-start justify-between gap-3 rounded-lg border border-border bg-bg-base/70 px-3 py-2.5 text-xs"
              >
                <div className="flex min-w-0 items-start gap-2">
                  <FileWarning className="mt-0.5 h-3.5 w-3.5 shrink-0 text-text-muted" />
                  <div className="min-w-0">
                    <p className="font-medium text-text-primary">
                      {item.question}
                    </p>
                    <p className="mt-0.5 text-text-muted">{item.detail}</p>
                  </div>
                </div>
                <span className="shrink-0 rounded border border-border-strong bg-surface px-1.5 py-0.5 font-mono text-[10px] text-text-secondary">
                  {item.verdict}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>

      {/* Recommended practice action */}
      <div className="mt-4 flex flex-col gap-3 rounded-lg border border-border bg-surface-elevated/60 p-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-purple-300">
            Recommended Practice
          </p>
          <p className="mt-0.5 text-xs font-medium text-text-primary">
            {spot.recommendation.title}
          </p>
          <p className="mt-0.5 text-[11px] text-text-muted">
            {spot.recommendation.reason}
          </p>
        </div>
        <Button
          to={`/workspace/${spot.recommendation.questionSlug}`}
          variant={spot.status === 'CONFIRMED_PATTERN' ? 'primary' : 'outline'}
          size="sm"
          className="shrink-0"
        >
          Preview
          <ArrowRight className="h-3.5 w-3.5" />
        </Button>
      </div>
    </Card>
  )
}

export default BlindSpotCard

