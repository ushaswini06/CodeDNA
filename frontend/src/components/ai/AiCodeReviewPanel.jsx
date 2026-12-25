import { AlertCircle, CheckCircle2, Loader2, Sparkles } from 'lucide-react'
import { useEffect, useState } from 'react'
import Badge from '../ui/Badge'
import Button from '../ui/Button'
import { getCodeReviews, requestCodeReview } from '../../services/aiService'

function AiCodeReviewPanel({
  questionId,
  language,
  sourceCode,
  latestSubmissionId,
}) {
  const [reviews, setReviews] = useState([])
  const [isLoading, setIsLoading] = useState(true)
  const [isReviewing, setIsReviewing] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [approachNotes, setApproachNotes] = useState('')

  useEffect(() => {
    if (!questionId) return
    const controller = new AbortController()
    let active = true

    getCodeReviews(questionId, controller.signal)
      .then((data) => {
        if (active) {
          setReviews(Array.isArray(data) ? data : [])
          setErrorMessage('')
        }
      })
      .catch((err) => {
        if (active && err?.name !== 'AbortError') {
          setErrorMessage(err?.message || 'Unable to load code reviews.')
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

  async function handleRequestReview() {
    if (!sourceCode?.trim() || isReviewing) return
    setErrorMessage('')
    setIsReviewing(true)
    try {
      const created = await requestCodeReview({
        questionId,
        submissionId: latestSubmissionId || null,
        language,
        sourceCode,
        approachNotes: approachNotes.trim() || null,
      })
      setReviews((prev) => [created, ...prev])
    } catch (err) {
      setErrorMessage(
        err?.message ||
          'AI code review is temporarily unavailable. Please try again.',
      )
    } finally {
      setIsReviewing(false)
    }
  }

  return (
    <div className="space-y-4">
      <div className="space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-text-primary">
              AI Code Review &amp; Approach Analysis
            </h3>
            <p className="text-xs text-text-muted">
              Analyze complexity, readability, edge cases, and improvements.
            </p>
          </div>
          <Button
            size="sm"
            variant="secondary"
            onClick={handleRequestReview}
            disabled={isReviewing || !sourceCode?.trim()}
          >
            {isReviewing ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Sparkles className="h-3.5 w-3.5 text-purple-300" />
            )}
            {isReviewing ? 'Reviewing...' : 'Review My Code'}
          </Button>
        </div>

        <input
          type="text"
          value={approachNotes}
          onChange={(e) => setApproachNotes(e.target.value)}
          placeholder="Optional: describe your approach (e.g., two pointers in O(n))"
          className="h-9 w-full rounded-lg border border-border bg-bg-base px-3 text-xs text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none"
        />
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
        <div className="h-28 animate-pulse rounded-lg border border-border bg-bg-base/50" />
      ) : reviews.length === 0 ? (
        <div className="rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-6 text-center text-xs text-text-muted">
          No AI code reviews yet. Click &quot;Review My Code&quot; to get
          structured complexity and edge-case feedback.
        </div>
      ) : (
        <div className="space-y-3">
          {reviews.map((rev) => (
            <div
              key={rev.id}
              className="space-y-3 rounded-lg border border-border bg-bg-base/70 p-3.5 text-xs"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2">
                  <Badge tone="blue">Time: {rev.timeComplexity}</Badge>
                  <Badge tone="purple">Space: {rev.spaceComplexity}</Badge>
                </div>
                <Badge tone="success">
                  Readability: {rev.readabilityScore}/10
                </Badge>
              </div>

              <p className="leading-relaxed text-text-primary">
                {rev.correctnessAssessment}
              </p>

              {Array.isArray(rev.strengths) && rev.strengths.length > 0 ? (
                <div>
                  <p className="mb-1 font-semibold text-emerald-300">
                    Strengths
                  </p>
                  <ul className="space-y-1 text-text-secondary">
                    {rev.strengths.map((s, idx) => (
                      <li key={idx} className="flex items-start gap-1.5">
                        <CheckCircle2 className="mt-0.5 h-3 w-3 shrink-0 text-emerald-400" />
                        <span>{s}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              ) : null}

              {Array.isArray(rev.edgeCaseGaps) &&
              rev.edgeCaseGaps.length > 0 ? (
                <div>
                  <p className="mb-1 font-semibold text-amber-300">
                    Edge-Case Gaps
                  </p>
                  <ul className="list-disc space-y-1 pl-4 text-text-secondary">
                    {rev.edgeCaseGaps.map((g, idx) => (
                      <li key={idx}>{g}</li>
                    ))}
                  </ul>
                </div>
              ) : null}

              {Array.isArray(rev.improvementSuggestions) &&
              rev.improvementSuggestions.length > 0 ? (
                <div>
                  <p className="mb-1 font-semibold text-blue-300">
                    Improvements
                  </p>
                  <ul className="list-disc space-y-1 pl-4 text-text-secondary">
                    {rev.improvementSuggestions.map((imp, idx) => (
                      <li key={idx}>{imp}</li>
                    ))}
                  </ul>
                </div>
              ) : null}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export default AiCodeReviewPanel
