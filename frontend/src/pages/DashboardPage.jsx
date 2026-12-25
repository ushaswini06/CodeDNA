import {
  Activity,
  AlertCircle,
  ArrowRight,
  Bookmark,
  Brain,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Code2,
  Compass,
  GitCommitHorizontal,
  Layers,
  ListChecks,
  Loader2,
  RefreshCw,
  ScanSearch,
  Sparkles,
  Target,
} from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import { ConfidenceIndicator } from '../components/ui/ConfidenceBadge'
import PageContainer from '../components/ui/PageContainer'
import ProgressBar from '../components/ui/ProgressBar'
import { useAuth } from '../context/AuthContext'
import {
  getDnaProfile,
  getMistakeHistory,
  getMistakePatterns,
  getPatternTransitions,
  getRecommendations,
} from '../services/aiService'
import {
  getBookmarks,
  getProgressSummary,
  getTopics,
} from '../services/questionService'

const DIFFICULTY_TONE = {
  EASY: 'success',
  MEDIUM: 'warning',
  HARD: 'danger',
}

const PATTERN_STATUS_TONE = {
  CONFIRMED_PATTERN: 'danger',
  EMERGING: 'warning',
  OBSERVED: 'neutral',
  IMPROVING: 'blue',
  MASTERED: 'success',
}

const CONFIDENCE_TONE = {
  HIGH: 'danger',
  MEDIUM: 'warning',
  LOW: 'neutral',
}

const DIMENSION_META = [
  { key: 'edgeCaseAwareness', label: 'Edge-Case Awareness', tone: 'purple' },
  { key: 'timeComplexity', label: 'Time Complexity', tone: 'blue' },
  {
    key: 'debuggingConsistency',
    label: 'Debugging Consistency',
    tone: 'purple',
  },
  { key: 'hintIndependence', label: 'Hint Independence', tone: 'blue' },
]

function DashboardPage() {
  const { user } = useAuth()
  const [summary, setSummary] = useState(null)
  const [topics, setTopics] = useState([])
  const [bookmarks, setBookmarks] = useState([])
  const [patterns, setPatterns] = useState([])
  const [dnaProfile, setDnaProfile] = useState(null)
  const [mistakeHistory, setMistakeHistory] = useState([])

  const [transitionsByPattern, setTransitionsByPattern] = useState({})
  const [expandedPatternId, setExpandedPatternId] = useState(null)

  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const [recommendationsData, setRecommendationsData] = useState(null)
  const [isLoadingRecs, setIsLoadingRecs] = useState(false)
  const [recsError, setRecsError] = useState('')

  const handleRetry = useCallback(() => {
    setIsLoading(true)
    setErrorMessage('')
    setReloadKey((k) => k + 1)
  }, [])

  const loadRecommendations = useCallback(async () => {
    setIsLoadingRecs(true)
    setRecsError('')
    try {
      const data = await getRecommendations()
      setRecommendationsData(data)
    } catch (err) {
      setRecsError(
        err?.message ||
          'AI recommendations are temporarily unavailable. Please retry.',
      )
    } finally {
      setIsLoadingRecs(false)
    }
  }, [])

  async function handleToggleTransitions(patternId) {
    if (expandedPatternId === patternId) {
      setExpandedPatternId(null)
      return
    }
    setExpandedPatternId(patternId)
    if (!transitionsByPattern[patternId]) {
      try {
        const list = await getPatternTransitions(patternId)
        setTransitionsByPattern((prev) => ({
          ...prev,
          [patternId]: Array.isArray(list) ? list : [],
        }))
      } catch {
        setTransitionsByPattern((prev) => ({ ...prev, [patternId]: [] }))
      }
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    let active = true

    Promise.all([
      getProgressSummary(controller.signal),
      getTopics(controller.signal),
      getBookmarks({ page: 0, size: 5 }, controller.signal),
      getMistakePatterns(controller.signal),
      getDnaProfile(controller.signal),
      getMistakeHistory({ page: 0, size: 5 }, controller.signal),
    ])
      .then(
        ([
          summaryData,
          topicsData,
          bookmarksData,
          patternsData,
          dnaData,
          historyData,
        ]) => {
          if (!active) return
          setSummary(summaryData)
          setTopics(Array.isArray(topicsData) ? topicsData : [])
          setBookmarks(
            Array.isArray(bookmarksData?.content) ? bookmarksData.content : [],
          )
          setPatterns(Array.isArray(patternsData) ? patternsData : [])
          setDnaProfile(dnaData)
          setMistakeHistory(
            Array.isArray(historyData?.content) ? historyData.content : [],
          )
        },
      )
      .catch((err) => {
        if (!active || err?.name === 'AbortError') return
        setErrorMessage(
          err?.message || 'Unable to load dashboard data from the API.',
        )
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [reloadKey])

  const totalQuestions = summary?.totalQuestions ?? 0
  const solvedCount = summary?.solved ?? 0
  const completionRate =
    totalQuestions > 0 ? Math.round((solvedCount / totalQuestions) * 100) : 0
  const topicsStarted = topics.filter((t) => (t.solvedCount ?? 0) > 0).length

  const kpiCards = [
    {
      label: 'Problems Solved',
      value: isLoading ? '—' : `${solvedCount} / ${totalQuestions}`,
      helper: `${completionRate}% of question bank`,
      trend: summary
        ? `${summary.easy?.solved ?? 0}E · ${summary.medium?.solved ?? 0}M · ${summary.hard?.solved ?? 0}H`
        : 'Live progress',
      accent: 'border-success/30 bg-success/10 text-green-300',
      Icon: CheckCircle2,
    },
    {
      label: 'In Progress',
      value: isLoading ? '—' : String(summary?.attempted ?? 0),
      helper: 'Attempted problems',
      trend: summary ? `${summary.unsolved ?? 0} unsolved` : 'Live',
      accent: 'border-accent-blue/30 bg-accent-blue/10 text-blue-300',
      Icon: Activity,
    },
    {
      label: 'Bookmarked',
      value: isLoading ? '—' : String(summary?.bookmarked ?? 0),
      helper: 'Saved for focused review',
      trend: 'Personal list',
      accent: 'border-accent-purple/30 bg-accent-purple/10 text-purple-300',
      Icon: Bookmark,
    },
    {
      label: 'Topics Active',
      value: isLoading ? '—' : `${topicsStarted} / ${topics.length}`,
      helper: 'Topics with solved problems',
      trend: 'PostgreSQL',
      accent: 'border-accent-blue/30 bg-accent-blue/10 text-blue-300',
      Icon: Target,
    },
  ]

  const recommendations = Array.isArray(recommendationsData?.recommendations)
    ? recommendationsData.recommendations
    : []

  const dimensions = dnaProfile?.dimensions || {}

  return (
    <PageContainer
      wide
      badge={<Badge tone="blue">Adaptive Mistake-to-Mastery Engine</Badge>}
      title={
        user?.fullName ? `Welcome back, ${user.fullName}` : 'Student Dashboard'
      }
      description="Evidence-gated Problem-Solving DNA, recurring blind-spot mastery tracking, and personalized Gemini recommendations."
      actions={
        <>
          <Button to="/practice" variant="secondary" size="sm">
            <ListChecks className="h-3.5 w-3.5" />
            DSA Practice
          </Button>
          <Button to="/workspace/two-sum" size="sm">
            <Code2 className="h-3.5 w-3.5" />
            Open Workspace
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </>
      }
    >
      {errorMessage ? (
        <Card className="mb-6 border-rose-500/30 bg-rose-500/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-sm text-rose-200">
              <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
              <span>{errorMessage}</span>
            </div>
            <Button variant="outline" size="sm" onClick={handleRetry}>
              <RefreshCw className="h-3.5 w-3.5" />
              Retry
            </Button>
          </div>
        </Card>
      ) : null}

      {/* Summary KPI Row */}
      <section
        aria-label="Summary metrics"
        className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"
      >
        {kpiCards.map(({ label, value, helper, trend, accent, Icon }) => (
          <Card key={label} hover className="p-5">
            <div className="flex items-start justify-between gap-2">
              <span className="text-xs font-medium text-text-secondary">
                {label}
              </span>
              <span
                className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border ${accent}`}
              >
                <Icon className="h-4 w-4" />
              </span>
            </div>
            <p className="mt-3 font-mono text-2xl font-bold text-text-primary">
              {value}
            </p>
            <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px]">
              <span className="text-text-muted">{helper}</span>
              <span className="rounded border border-border bg-bg-base px-1.5 py-0.5 font-mono text-[10px] text-text-secondary">
                {trend}
              </span>
            </div>
          </Card>
        ))}
      </section>

      {/* Problem-Solving DNA Dimensions & Topic Mastery */}
      <div className="mt-6 grid gap-6 xl:grid-cols-12">
        <Card className="xl:col-span-5">
          <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                <Brain className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  Problem-Solving DNA
                </h2>
                <p className="text-xs text-text-muted">
                  Deterministic scores gated by sample confidence
                </p>
              </div>
            </div>
            <span className="font-mono text-sm font-bold text-text-primary">
              {dnaProfile?.overallScore != null
                ? `${dnaProfile.overallScore}%`
                : 'Provisional'}
            </span>
          </div>

          {isLoading ? (
            <div className="space-y-3">
              {[1, 2, 3, 4].map((i) => (
                <div
                  key={i}
                  className="h-16 animate-pulse rounded-xl border border-border bg-bg-base/50"
                />
              ))}
            </div>
          ) : (
            <div className="space-y-3">
              {DIMENSION_META.map(({ key, label, tone }) => {
                const dim = dimensions[key]
                const score = dim?.score
                const confidence = dim?.confidence || 'LOW'
                const sampleSize = dim?.sampleSize ?? 0
                const isLow = confidence === 'LOW'

                return (
                  <div
                    key={key}
                    className="rounded-xl border border-border bg-bg-base/60 p-3"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-text-primary">
                        {label}
                      </span>
                      <div className="flex items-center gap-2">
                        <ConfidenceIndicator level={confidence} />
                        <span className="w-10 text-right font-mono text-xs font-bold text-text-primary">
                          {score != null ? `${score}%` : '—'}
                        </span>
                      </div>
                    </div>
                    <ProgressBar
                      value={score ?? 0}
                      tone={tone}
                      className="mt-2"
                    />
                    <p className="mt-1.5 text-[11px] text-text-muted">
                      Evidence: {sampleSize}{' '}
                      {key.includes('edge') || key.includes('time')
                        ? 'submissions'
                        : 'questions'}
                      {isLow ? ' · Needs 3+ for MEDIUM confidence' : ''}
                    </p>
                  </div>
                )
              })}

              {dnaProfile?.evidenceNotice ? (
                <p className="pt-1 text-[11px] text-text-muted">
                  {dnaProfile.evidenceNotice}
                </p>
              ) : null}
            </div>
          )}
        </Card>

        {/* Topic Mastery & Bookmarks */}
        <Card className="xl:col-span-7">
          <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-blue/30 bg-accent-blue/10 text-blue-300">
                <Layers className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  Topic Mastery Progress
                </h2>
                <p className="text-xs text-text-muted">
                  Live solved counts across all DSA topics
                </p>
              </div>
            </div>
            <Badge tone="blue">Live API</Badge>
          </div>

          {isLoading ? (
            <div className="space-y-3">
              {[1, 2, 3, 4].map((item) => (
                <div
                  key={item}
                  className="h-16 animate-pulse rounded-xl border border-border bg-bg-base/50"
                />
              ))}
            </div>
          ) : topics.length === 0 ? (
            <p className="py-6 text-center text-sm text-text-muted">
              No topics available yet.
            </p>
          ) : (
            <div className="grid gap-3 sm:grid-cols-2">
              {topics.map((topic) => {
                const total = topic.questionCount ?? 0
                const solved = topic.solvedCount ?? 0
                const pct = total > 0 ? Math.round((solved / total) * 100) : 0

                return (
                  <Link
                    key={topic.id}
                    to={`/practice?topic=${encodeURIComponent(topic.slug)}`}
                    className="block rounded-xl border border-border bg-bg-base/60 p-3.5 transition-colors hover:border-border-strong hover:bg-surface-hover/50"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate text-sm font-semibold text-text-primary">
                        {topic.name}
                      </span>
                      <span className="font-mono text-xs text-text-secondary">
                        {solved}/{total}
                      </span>
                    </div>
                    <ProgressBar
                      value={pct}
                      tone={pct >= 75 ? 'blue' : 'purple'}
                      className="mt-2.5"
                    />
                  </Link>
                )
              })}
            </div>
          )}

          {/* Bookmarks quick list */}
          <div className="mt-6 border-t border-border pt-4">
            <div className="mb-3 flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                Bookmarked Questions
              </span>
              <Link
                to="/practice?bookmarked=true"
                className="text-xs font-medium text-purple-300 hover:underline"
              >
                View all
              </Link>
            </div>
            {bookmarks.length === 0 ? (
              <p className="text-xs text-text-muted">
                No bookmarked questions yet.
              </p>
            ) : (
              <div className="grid gap-2 sm:grid-cols-2">
                {bookmarks.slice(0, 4).map((q) => (
                  <Link
                    key={q.id}
                    to={`/workspace/${q.slug}`}
                    className="flex items-center justify-between gap-2 rounded-lg border border-border bg-bg-base/60 px-3 py-2 text-xs transition-colors hover:border-border-strong"
                  >
                    <span className="truncate font-medium text-text-primary">
                      {q.title}
                    </span>
                    <Badge tone={DIFFICULTY_TONE[q.difficulty] || 'neutral'}>
                      {q.difficulty}
                    </Badge>
                  </Link>
                ))}
              </div>
            )}
          </div>
        </Card>
      </div>

      {/* Live AI Blind-Spot Detector & Personalized Recommendations */}
      <div className="mt-8 grid gap-6 xl:grid-cols-12">
        <Card className="xl:col-span-7">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                <ScanSearch className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  AI Blind-Spot Detector &amp; Mastery Tracker
                </h2>
                <p className="text-xs text-text-muted">
                  3 distinct relevant clean solves after last occurrence = MASTERED
                </p>
              </div>
            </div>
            <Badge tone="purple">Live Evidence</Badge>
          </div>

          {isLoading ? (
            <div className="space-y-3">
              {[1, 2].map((i) => (
                <div
                  key={i}
                  className="h-24 animate-pulse rounded-xl border border-border bg-bg-base/50"
                />
              ))}
            </div>
          ) : patterns.length === 0 ? (
            <div className="rounded-xl border border-dashed border-border-strong bg-bg-base/40 p-6 text-center">
              <Brain className="mx-auto mb-2 h-6 w-6 text-purple-300/80" />
              <p className="text-sm font-medium text-text-primary">
                No mistake patterns recorded yet
              </p>
              <p className="mt-1 text-xs text-text-muted">
                Completed submissions automatically feed the adaptive outbox to
                detect patterns and track clean-streak mastery.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {patterns.map((pattern) => {
                const isConfirmed = pattern.status === 'CONFIRMED_PATTERN'
                const streakTarget = pattern.cleanStreakTarget || 3
                const streakPct = Math.min(
                  100,
                  Math.round(
                    ((pattern.consecutiveCleanAttempts ?? 0) / streakTarget) *
                      100,
                  ),
                )
                const isExpanded = expandedPatternId === pattern.id
                const transitions = transitionsByPattern[pattern.id] || []

                return (
                  <div
                    key={pattern.id}
                    className="rounded-xl border border-border bg-bg-base/60 p-4"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-sm font-semibold text-text-primary">
                          {pattern.mistakeName}
                        </span>
                        <Badge tone="neutral">{pattern.mistakeCode}</Badge>
                        <Badge tone="blue">{pattern.topicName}</Badge>
                      </div>
                      <div className="flex items-center gap-2">
                        <Badge
                          tone={
                            CONFIDENCE_TONE[pattern.confidenceLevel] || 'neutral'
                          }
                        >
                          {pattern.confidenceLevel} confidence
                        </Badge>
                        <Badge
                          tone={PATTERN_STATUS_TONE[pattern.status] || 'neutral'}
                        >
                          {pattern.status}
                        </Badge>
                      </div>
                    </div>

                    <div className="mt-2.5 flex flex-wrap items-center gap-4 font-mono text-[11px] text-text-secondary">
                      <span>Occurrences: {pattern.occurrenceCount}</span>
                      <span>
                        Distinct questions: {pattern.distinctQuestionsCount}
                      </span>
                      <span>
                        Clean streak: {pattern.consecutiveCleanAttempts}/
                        {streakTarget}
                      </span>
                    </div>

                    <ProgressBar
                      value={streakPct}
                      tone={pattern.status === 'MASTERED' ? 'blue' : 'purple'}
                      className="mt-2.5"
                    />

                    {!isConfirmed &&
                    pattern.status !== 'IMPROVING' &&
                    pattern.status !== 'MASTERED' ? (
                      <p className="mt-2 text-[11px] text-text-muted">
                        Provisional observation — requires 3+ occurrences across
                        2+ distinct questions to confirm a recurring blind spot.
                      </p>
                    ) : null}

                    {Array.isArray(pattern.recommendedQuestions) &&
                    pattern.recommendedQuestions.length > 0 ? (
                      <div className="mt-3 flex flex-wrap items-center gap-2">
                        <span className="text-[11px] text-text-muted">
                          Practice next:
                        </span>
                        {pattern.recommendedQuestions.map((rq) => (
                          <Link
                            key={rq.id}
                            to={`/workspace/${rq.slug}`}
                            className="rounded-md border border-border bg-surface px-2.5 py-1 text-[11px] font-medium text-purple-200 hover:border-accent-purple"
                          >
                            {rq.title}
                          </Link>
                        ))}
                      </div>
                    ) : null}

                    <button
                      type="button"
                      onClick={() => handleToggleTransitions(pattern.id)}
                      className="mt-3 inline-flex items-center gap-1 text-[11px] font-medium text-blue-300 hover:underline"
                    >
                      {isExpanded ? (
                        <ChevronUp className="h-3.5 w-3.5" />
                      ) : (
                        <ChevronDown className="h-3.5 w-3.5" />
                      )}
                      {isExpanded
                        ? 'Hide evidence transitions'
                        : 'View evidence transitions'}
                    </button>

                    {isExpanded ? (
                      <div className="mt-2 space-y-1.5 border-t border-border pt-2.5 text-[11px]">
                        {transitions.length === 0 ? (
                          <p className="text-text-muted">
                            No transition records yet.
                          </p>
                        ) : (
                          transitions.map((tr) => (
                            <div
                              key={tr.id}
                              className="rounded border border-border bg-surface-elevated/50 px-2.5 py-1.5"
                            >
                              <span className="font-mono text-purple-200">
                                {tr.fromStatus} → {tr.toStatus}
                              </span>
                              <p className="mt-0.5 text-text-secondary">
                                {tr.reason}
                              </p>
                            </div>
                          ))
                        )}
                      </div>
                    ) : null}
                  </div>
                )
              })}
            </div>
          )}
        </Card>

        {/* Right Column: Personalized Recommendations + Recent Mistake Evolution */}
        <div className="space-y-6 xl:col-span-5">
          <Card>
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-blue/30 bg-accent-blue/10 text-blue-300">
                  <Compass className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-semibold text-text-primary">
                    Personalized Recommendations
                  </h2>
                  <p className="text-xs text-text-muted">
                    Gemini-guided practice roadmap
                  </p>
                </div>
              </div>
              <Button
                size="sm"
                variant="secondary"
                onClick={loadRecommendations}
                disabled={isLoadingRecs}
              >
                {isLoadingRecs ? (
                  <Loader2 className="h-3.5 w-3.5 animate-spin" />
                ) : (
                  <Sparkles className="h-3.5 w-3.5 text-purple-300" />
                )}
                {isLoadingRecs ? 'Generating...' : 'Generate Plan'}
              </Button>
            </div>

            {recsError ? (
              <div
                role="alert"
                className="flex items-start gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 p-3 text-xs text-rose-200"
              >
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                <span>{recsError}</span>
              </div>
            ) : isLoadingRecs ? (
              <div className="space-y-3">
                {[1, 2].map((i) => (
                  <div
                    key={i}
                    className="h-20 animate-pulse rounded-xl border border-border bg-bg-base/50"
                  />
                ))}
              </div>
            ) : !recommendationsData ? (
              <div className="rounded-xl border border-dashed border-border-strong bg-bg-base/40 p-5 text-center">
                <p className="text-xs text-text-muted">
                  Click &quot;Generate Plan&quot; to ask Gemini for prioritized
                  practice recommendations from your live mastery state.
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {recommendationsData.summary ? (
                  <p className="rounded-lg border border-border bg-surface-elevated/50 p-3 text-xs leading-relaxed text-text-secondary">
                    {recommendationsData.summary}
                  </p>
                ) : null}

                {recommendations.map((rec, idx) => (
                  <Link
                    key={`${rec.topic_slug}-${idx}`}
                    to={`/practice?topic=${encodeURIComponent(rec.topic_slug)}`}
                    className="block rounded-xl border border-border bg-bg-base/60 p-3.5 transition-colors hover:border-border-strong hover:bg-surface-hover/50"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-text-primary">
                        #{rec.priority} · {rec.topic_slug}
                      </span>
                      <Badge
                        tone={
                          DIFFICULTY_TONE[rec.target_difficulty] || 'neutral'
                        }
                      >
                        {rec.target_difficulty}
                      </Badge>
                    </div>
                    <p className="mt-1.5 text-xs text-text-secondary">
                      {rec.reason}
                    </p>
                    <p className="mt-1 text-[11px] text-blue-200">
                      Focus: {rec.suggested_focus}
                    </p>
                  </Link>
                ))}
              </div>
            )}
          </Card>

          {/* Solution Evolution / Recent Mistake Events */}
          <Card>
            <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                  <GitCommitHorizontal className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-semibold text-text-primary">
                    Solution &amp; Mistake Evolution
                  </h2>
                  <p className="text-xs text-text-muted">
                    Recent analyzed submission events
                  </p>
                </div>
              </div>
              <Badge tone="neutral">Live History</Badge>
            </div>

            {mistakeHistory.length === 0 ? (
              <p className="py-4 text-center text-xs text-text-muted">
                No analyzed mistake events yet.
              </p>
            ) : (
              <div className="space-y-2.5">
                {mistakeHistory.map((item) => (
                  <div
                    key={item.id}
                    className="rounded-xl border border-border bg-bg-base/60 p-3 text-xs"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <Link
                        to={`/workspace/${item.questionSlug}`}
                        className="truncate font-semibold text-text-primary hover:text-purple-300"
                      >
                        {item.questionTitle}
                      </Link>
                      <Badge tone="purple">{item.mistakeCode}</Badge>
                    </div>
                    <p className="mt-1 text-text-secondary">
                      {item.explanation}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </div>
      </div>
    </PageContainer>
  )
}

export default DashboardPage
