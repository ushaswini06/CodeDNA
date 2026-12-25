import { AlertCircle, Lightbulb, Loader2, Sparkles } from 'lucide-react'
import { useEffect, useState } from 'react'
import Badge from '../ui/Badge'
import Button from '../ui/Button'
import { getUnlockedHints, requestHint } from '../../services/aiService'

const LEVEL_LABELS = {
  1: 'Level 1 · Conceptual Nudge',
  2: 'Level 2 · Approach Guidance',
  3: 'Level 3 · Targeted Pseudocode / Edge Cases',
}

function AiHintDrawer({ questionId, language, currentCode, latestSubmissionId }) {
  const [hints, setHints] = useState([])
  const [isLoading, setIsLoading] = useState(true)
  const [isGenerating, setIsGenerating] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  useEffect(() => {
    if (!questionId) return
    const controller = new AbortController()
    let active = true

    getUnlockedHints(questionId, controller.signal)
      .then((data) => {
        if (active) {
          setHints(Array.isArray(data) ? data : [])
          setErrorMessage('')
        }
      })
      .catch((err) => {
        if (active && err?.name !== 'AbortError') {
          setErrorMessage(err?.message || 'Unable to load unlocked hints.')
        }
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [questionId])

  const maxUnlocked = hints.reduce(
    (max, h) => Math.max(max, h.hintLevel || 0),
    0,
  )
  const nextLevel = maxUnlocked < 3 ? maxUnlocked + 1 : null

  async function handleRequestNextHint() {
    if (!nextLevel || isGenerating) return
    setErrorMessage('')
    setIsGenerating(true)
    try {
      const created = await requestHint({
        questionId,
        submissionId: latestSubmissionId || null,
        language,
        currentCode,
        hintLevel: nextLevel,
      })
      setHints((prev) => {
        if (prev.some((h) => h.hintLevel === created.hintLevel)) {
          return prev
        }
        return [...prev, created].sort((a, b) => a.hintLevel - b.hintLevel)
      })
    } catch (err) {
      setErrorMessage(
        err?.message ||
          'AI hint service is temporarily unavailable. Please try again.',
      )
    } finally {
      setIsGenerating(false)
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-semibold text-text-primary">
            Progressive AI Hints
          </h3>
          <p className="text-xs text-text-muted">
            Unlock up to 3 guided levels without spoiling the full solution.
          </p>
        </div>

        {nextLevel ? (
          <Button
            size="sm"
            variant="secondary"
            onClick={handleRequestNextHint}
            disabled={isGenerating || isLoading}
          >
            {isGenerating ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Sparkles className="h-3.5 w-3.5 text-purple-300" />
            )}
            {isGenerating
              ? `Generating Level ${nextLevel}...`
              : `Get Level ${nextLevel} Hint`}
          </Button>
        ) : (
          <Badge tone="purple">All 3 Levels Unlocked</Badge>
        )}
      </div>

      {errorMessage ? (
        <div
          role="alert"
          className="flex items-start gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 p-3 text-xs text-rose-200"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
          <span>{errorMessage}</span>
        </div>
      ) : null}

      {isLoading ? (
        <div className="space-y-2.5">
          {[1, 2].map((i) => (
            <div
              key={i}
              className="h-20 animate-pulse rounded-lg border border-border bg-bg-base/50"
            />
          ))}
        </div>
      ) : hints.length === 0 ? (
        <div className="rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-6 text-center">
          <Lightbulb className="mx-auto mb-2 h-6 w-6 text-purple-300/80" />
          <p className="text-xs font-medium text-text-primary">
            No hints unlocked yet
          </p>
          <p className="mt-1 text-xs text-text-muted">
            Start with Level 1 for a conceptual nudge based on your current code.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {hints.map((hint) => (
            <div
              key={hint.id || hint.hintLevel}
              className="rounded-lg border border-border bg-bg-base/70 p-3.5"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <Badge tone="purple">
                  {LEVEL_LABELS[hint.hintLevel] || `Level ${hint.hintLevel}`}
                </Badge>
                <Badge tone="blue">{hint.focusArea}</Badge>
              </div>
              <p className="mt-2 text-sm font-semibold text-text-primary">
                {hint.title}
              </p>
              <p className="mt-1.5 whitespace-pre-line text-xs leading-relaxed text-text-secondary">
                {hint.hint}
              </p>
              {hint.nextStepQuestion ? (
                <p className="mt-2.5 rounded border border-border bg-surface-elevated/60 px-2.5 py-1.5 text-[11px] text-blue-200">
                  Reflect: {hint.nextStepQuestion}
                </p>
              ) : null}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export default AiHintDrawer
