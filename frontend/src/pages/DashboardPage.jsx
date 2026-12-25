import {
  Activity,
  AlertCircle,
  ArrowRight,
  Bookmark,
  Brain,
  CheckCircle2,
  Code2,
  GitCommitHorizontal,
  Layers,
  ListChecks,
  RefreshCw,
  ScanSearch,
  Target,
} from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import BlindSpotCard from '../components/blindspot/BlindSpotCard'
import SolutionTimeline from '../components/blindspot/SolutionTimeline'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'
import ProgressBar from '../components/ui/ProgressBar'
import { useAuth } from '../context/AuthContext'
import { DEMO_BLIND_SPOTS, DEMO_TIMELINE } from '../data/demoPreviewData'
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

function DashboardPage() {
  const { user } = useAuth()
  const [summary, setSummary] = useState(null)
  const [topics, setTopics] = useState([])
  const [bookmarks, setBookmarks] = useState([])
  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const handleRetry = useCallback(() => {
    setIsLoading(true)
    setErrorMessage('')
    setReloadKey((k) => k + 1)
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    let active = true

    Promise.all([
      getProgressSummary(controller.signal),
      getTopics(controller.signal),
      getBookmarks({ page: 0, size: 5 }, controller.signal),
    ])
      .then(([summaryData, topicsData, bookmarksData]) => {
        if (!active) return
        setSummary(summaryData)
        setTopics(Array.isArray(topicsData) ? topicsData : [])
        setBookmarks(
          Array.isArray(bookmarksData?.content) ? bookmarksData.content : [],
        )
      })
      .catch((err) => {
        if (!active || err?.name === 'AbortError') return
        setErrorMessage(
          err?.message || 'Unable to load dashboard progress from the API.',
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

  return (
    <PageContainer
      wide
      badge={<Badge tone="blue">Live Progress · Phase 2</Badge>}
      title={
        user?.fullName
          ? `Welcome back, ${user.fullName}`
          : 'Student Dashboard'
      }
      description="Track your real DSA question progress, topic mastery, and saved bookmarks. AI Blind-Spot Detector & Timeline remain preview sample data until Phase 3–4."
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
            <Button
              variant="outline"
              size="sm"
              onClick={handleRetry}
            >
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

      {/* Live Topic Progress & Bookmarks */}
      <div className="mt-6 grid gap-6 xl:grid-cols-12">
        {/* Real Topic Progress (from GET /api/v1/topics) */}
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
            <div className="space-y-3">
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
                      <span className="text-sm font-semibold text-text-primary">
                        {topic.name}
                      </span>
                      <span className="font-mono text-xs text-text-secondary">
                        {solved} / {total} solved ({pct}%)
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
        </Card>

        {/* Live Bookmarked Questions (from GET /api/v1/bookmarks) */}
        <Card className="xl:col-span-5">
          <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                <Bookmark className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  Bookmarked Questions
                </h2>
                <p className="text-xs text-text-muted">
                  Quick jump to saved problems
                </p>
              </div>
            </div>
            <Link
              to="/practice?bookmarked=true"
              className="text-xs font-medium text-purple-300 hover:underline"
            >
              View all
            </Link>
          </div>

          {isLoading ? (
            <div className="space-y-3">
              {[1, 2, 3].map((item) => (
                <div
                  key={item}
                  className="h-14 animate-pulse rounded-xl border border-border bg-bg-base/50"
                />
              ))}
            </div>
          ) : bookmarks.length === 0 ? (
            <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-border-strong bg-bg-base/40 p-6 text-center">
              <Bookmark className="mb-2 h-6 w-6 text-text-muted" />
              <p className="text-sm font-medium text-text-primary">
                No bookmarked questions yet
              </p>
              <p className="mt-1 text-xs text-text-muted">
                Save problems in DSA Practice to revisit them here.
              </p>
              <Button to="/practice" variant="outline" size="sm" className="mt-4">
                Browse Questions
              </Button>
            </div>
          ) : (
            <div className="space-y-2.5">
              {bookmarks.map((q) => (
                <Link
                  key={q.id}
                  to={`/workspace/${q.slug}`}
                  className="flex items-center justify-between gap-3 rounded-xl border border-border bg-bg-base/60 px-3.5 py-2.5 transition-colors hover:border-border-strong hover:bg-surface-hover/50"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-text-primary">
                      {q.title}
                    </p>
                    <p className="mt-0.5 text-[11px] text-text-muted">
                      {q.status} · {q.attemptsCount ?? 0} attempts
                    </p>
                  </div>
                  <Badge tone={DIFFICULTY_TONE[q.difficulty] || 'neutral'}>
                    {q.difficulty}
                  </Badge>
                </Link>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* Preview Section: AI Blind-Spot Detector + Solution Evolution Timeline */}
      <div className="mt-8 grid gap-6 xl:grid-cols-12">
        <section
          aria-label="AI Blind-Spot Detector Preview"
          className="space-y-4 xl:col-span-7"
        >
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                <ScanSearch className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  AI Blind-Spot Detector
                </h2>
                <p className="text-xs text-text-muted">
                  Sample preview — activates after Judge0 & Gemini AI integration
                </p>
              </div>
            </div>
            <Badge tone="neutral">Sample Preview</Badge>
          </div>

          <div className="space-y-4">
            {DEMO_BLIND_SPOTS.map((spot, idx) => (
              <BlindSpotCard
                key={spot.id}
                spot={spot}
                defaultExpanded={idx === 0}
              />
            ))}
          </div>
        </section>

        <div className="space-y-6 xl:col-span-5">
          <Card>
            <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                  <GitCommitHorizontal className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-semibold text-text-primary">
                    Solution Evolution Timeline
                  </h2>
                  <p className="text-xs text-text-muted">
                    Sample preview — tracks mistake-to-mastery evidence
                  </p>
                </div>
              </div>
              <Badge tone="purple">Sample Preview</Badge>
            </div>

            <SolutionTimeline steps={DEMO_TIMELINE} />
          </Card>

          <Card className="border-border-strong bg-surface-elevated/40">
            <div className="flex items-start gap-3">
              <Brain className="mt-0.5 h-5 w-5 shrink-0 text-blue-300" />
              <div className="text-xs leading-relaxed text-text-secondary">
                <p className="font-semibold text-text-primary">
                  What is live vs. preview
                </p>
                <p className="mt-1">
                  Summary metrics, topic progress, and bookmarks are fetched
                  live from Spring Boot & PostgreSQL. AI Blind-Spot Detector and
                  Solution Evolution Timeline use sample data until Judge0 and
                  Gemini AI are connected.
                </p>
              </div>
            </div>
          </Card>
        </div>
      </div>
    </PageContainer>
  )
}

export default DashboardPage
