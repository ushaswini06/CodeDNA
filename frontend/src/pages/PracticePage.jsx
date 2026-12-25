import {
  AlertCircle,
  ArrowRight,
  Bookmark,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Circle,
  Clock,
  ListChecks,
  RefreshCw,
  Search,
  X,
} from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'
import {
  bookmarkQuestion,
  getQuestions,
  getTopics,
  removeBookmark,
} from '../services/questionService'

const DIFFICULTY_TONE = {
  EASY: 'success',
  MEDIUM: 'warning',
  HARD: 'danger',
}

const STATUS_META = {
  SOLVED: {
    label: 'Solved',
    tone: 'success',
    Icon: CheckCircle2,
  },
  ATTEMPTED: {
    label: 'Attempted',
    tone: 'warning',
    Icon: Clock,
  },
  UNSOLVED: {
    label: 'Unsolved',
    tone: 'neutral',
    Icon: Circle,
  },
}

function PracticePage() {
  const [searchParams] = useSearchParams()

  const [topics, setTopics] = useState([])
  const [searchInput, setSearchInput] = useState('')
  const [debouncedSearch, setDebouncedSearch] = useState('')
  const [topicSlug, setTopicSlug] = useState(
    () => searchParams.get('topic') || '',
  )
  const [difficulty, setDifficulty] = useState('')
  const [status, setStatus] = useState('')
  const [bookmarkedOnly, setBookmarkedOnly] = useState(
    () => searchParams.get('bookmarked') === 'true',
  )
  const [sort, setSort] = useState('createdAt,asc')
  const [page, setPage] = useState(0)

  const [pageData, setPageData] = useState(null)
  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [bookmarkError, setBookmarkError] = useState('')
  const [togglingIds, setTogglingIds] = useState({})
  const [reloadKey, setReloadKey] = useState(0)

  const handleRetry = useCallback(() => {
    setIsLoading(true)
    setErrorMessage('')
    setReloadKey((k) => k + 1)
  }, [])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedSearch(searchInput.trim())
      setPage(0)
    }, 300)
    return () => window.clearTimeout(timer)
  }, [searchInput])

  useEffect(() => {
    const controller = new AbortController()
    getTopics(controller.signal)
      .then((data) => setTopics(Array.isArray(data) ? data : []))
      .catch(() => {
        // Non-fatal: topic dropdown stays empty if topics fail
      })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    let active = true

    getQuestions(
      {
        search: debouncedSearch || undefined,
        topicSlug: topicSlug || undefined,
        difficulty: difficulty || undefined,
        status: status || undefined,
        bookmarked: bookmarkedOnly ? true : undefined,
        sort,
        page,
        size: 10,
      },
      controller.signal,
    )
      .then((data) => {
        if (!active) return
        setPageData(data)
        setErrorMessage('')
      })
      .catch((err) => {
        if (!active || err?.name === 'AbortError') return
        setErrorMessage(
          err?.message || 'Unable to load questions from the server.',
        )
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [
    debouncedSearch,
    topicSlug,
    difficulty,
    status,
    bookmarkedOnly,
    sort,
    page,
    reloadKey,
  ])

  async function handleToggleBookmark(question) {
    const nextBookmarked = !question.bookmarked
    setBookmarkError('')
    setTogglingIds((prev) => ({ ...prev, [question.id]: true }))

    // Optimistic update
    setPageData((prev) => {
      if (!prev) return prev
      return {
        ...prev,
        content: prev.content.map((item) =>
          item.id === question.id
            ? { ...item, bookmarked: nextBookmarked }
            : item,
        ),
      }
    })

    try {
      if (nextBookmarked) {
        await bookmarkQuestion(question.id)
      } else {
        await removeBookmark(question.id)
      }
    } catch (err) {
      // Revert on failure
      setPageData((prev) => {
        if (!prev) return prev
        return {
          ...prev,
          content: prev.content.map((item) =>
            item.id === question.id
              ? { ...item, bookmarked: !nextBookmarked }
              : item,
          ),
        }
      })
      setBookmarkError(err?.message || 'Unable to update bookmark.')
    } finally {
      setTogglingIds((prev) => ({ ...prev, [question.id]: false }))
    }
  }

  function handleResetFilters() {
    setSearchInput('')
    setDebouncedSearch('')
    setTopicSlug('')
    setDifficulty('')
    setStatus('')
    setBookmarkedOnly(false)
    setPage(0)
  }

  const questions = Array.isArray(pageData?.content) ? pageData.content : []
  const totalPages = pageData?.totalPages ?? 0
  const totalElements = pageData?.totalElements ?? 0
  const hasActiveFilters = Boolean(
    debouncedSearch || topicSlug || difficulty || status || bookmarkedOnly,
  )

  return (
    <PageContainer
      wide
      badge={<Badge tone="blue">Question Bank · Live API</Badge>}
      title="DSA Practice"
      description="Filter curated DSA problems by topic, difficulty, status, or bookmarks and launch directly into the coding workspace."
      actions={
        <span className="rounded-lg border border-border bg-surface px-3 py-1.5 font-mono text-xs text-text-secondary">
          {totalElements} {totalElements === 1 ? 'problem' : 'problems'}
        </span>
      }
    >
      {/* Filter Toolbar */}
      <Card className="mb-6">
        <div className="grid gap-3 md:grid-cols-12">
          <div className="relative md:col-span-4">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-text-muted" />
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Search by title or keyword..."
              aria-label="Search questions"
              className="h-10 w-full rounded-lg border border-border bg-bg-base pr-3 pl-9 text-sm text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30"
            />
          </div>

          <div className="md:col-span-2">
            <select
              value={topicSlug}
              onChange={(e) => {
                setTopicSlug(e.target.value)
                setPage(0)
              }}
              aria-label="Filter by topic"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30"
            >
              <option value="">All Topics</option>
              {topics.map((topic) => (
                <option key={topic.id} value={topic.slug}>
                  {topic.name}
                </option>
              ))}
            </select>
          </div>

          <div className="md:col-span-2">
            <select
              value={difficulty}
              onChange={(e) => {
                setDifficulty(e.target.value)
                setPage(0)
              }}
              aria-label="Filter by difficulty"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30"
            >
              <option value="">All Difficulties</option>
              <option value="EASY">Easy</option>
              <option value="MEDIUM">Medium</option>
              <option value="HARD">Hard</option>
            </select>
          </div>

          <div className="md:col-span-2">
            <select
              value={status}
              onChange={(e) => {
                setStatus(e.target.value)
                setPage(0)
              }}
              aria-label="Filter by status"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30"
            >
              <option value="">All Statuses</option>
              <option value="UNSOLVED">Unsolved</option>
              <option value="ATTEMPTED">Attempted</option>
              <option value="SOLVED">Solved</option>
            </select>
          </div>

          <div className="flex items-center gap-2 md:col-span-2">
            <button
              type="button"
              onClick={() => {
                setBookmarkedOnly((prev) => !prev)
                setPage(0)
              }}
              className={`inline-flex h-10 flex-1 items-center justify-center gap-1.5 rounded-lg border px-3 text-xs font-medium transition-colors ${
                bookmarkedOnly
                  ? 'border-accent-purple/50 bg-accent-purple/15 text-purple-200'
                  : 'border-border bg-bg-base text-text-secondary hover:border-border-strong hover:text-text-primary'
              }`}
            >
              <Bookmark className="h-3.5 w-3.5" />
              Saved
            </button>

            <select
              value={sort}
              onChange={(e) => {
                setSort(e.target.value)
                setPage(0)
              }}
              aria-label="Sort questions"
              className="h-10 rounded-lg border border-border bg-bg-base px-2.5 text-xs text-text-primary focus:border-accent-purple focus:outline-none"
            >
              <option value="createdAt,asc">Default</option>
              <option value="title,asc">Title A–Z</option>
              <option value="difficulty,asc">Difficulty</option>
            </select>
          </div>
        </div>

        {hasActiveFilters ? (
          <div className="mt-3 flex items-center justify-between border-t border-border pt-3 text-xs text-text-muted">
            <span>Filters active</span>
            <button
              type="button"
              onClick={handleResetFilters}
              className="inline-flex items-center gap-1 font-medium text-purple-300 hover:underline"
            >
              <X className="h-3.5 w-3.5" />
              Clear all filters
            </button>
          </div>
        ) : null}
      </Card>

      {bookmarkError ? (
        <div
          role="alert"
          className="mb-4 flex items-center gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-2.5 text-xs text-rose-200"
        >
          <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
          <span>{bookmarkError}</span>
        </div>
      ) : null}

      {/* Question List */}
      {errorMessage ? (
        <Card className="border-rose-500/30 bg-rose-500/10">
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
      ) : isLoading ? (
        <div className="space-y-3">
          {[1, 2, 3, 4, 5].map((item) => (
            <div
              key={item}
              className="h-20 animate-pulse rounded-xl border border-border bg-surface/60"
            />
          ))}
        </div>
      ) : questions.length === 0 ? (
        <Card>
          <div className="flex min-h-60 flex-col items-center justify-center rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-8 text-center">
            <ListChecks className="mb-3 h-8 w-8 text-blue-300/80" />
            <h2 className="text-base font-semibold text-text-primary">
              No matching questions found
            </h2>
            <p className="mt-1.5 max-w-md text-sm text-text-muted">
              Try adjusting your search keywords, topic filter, difficulty, or
              status selection.
            </p>
            {hasActiveFilters ? (
              <Button
                onClick={handleResetFilters}
                variant="secondary"
                className="mt-4"
              >
                Reset Filters
              </Button>
            ) : null}
          </div>
        </Card>
      ) : (
        <div className="space-y-3">
          {questions.map((q) => {
            const statusMeta = STATUS_META[q.status] || STATUS_META.UNSOLVED
            const StatusIcon = statusMeta.Icon
            const isToggling = Boolean(togglingIds[q.id])

            return (
              <Card
                key={q.id}
                hover
                className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <Badge tone={statusMeta.tone}>
                      <StatusIcon className="h-3 w-3" />
                      {statusMeta.label}
                    </Badge>
                    <Link
                      to={`/workspace/${q.slug}`}
                      className="truncate text-base font-semibold text-text-primary transition-colors hover:text-purple-300"
                    >
                      {q.title}
                    </Link>
                    <Badge tone={DIFFICULTY_TONE[q.difficulty] || 'neutral'}>
                      {q.difficulty}
                    </Badge>
                  </div>

                  <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-text-muted">
                    {Array.isArray(q.topics) &&
                      q.topics.map((topic) => (
                        <span
                          key={topic.id}
                          className="rounded-md border border-border bg-bg-base px-2 py-0.5 text-[11px] text-text-secondary"
                        >
                          {topic.name}
                        </span>
                      ))}
                    <span className="font-mono text-[11px]">
                      · {q.attemptsCount ?? 0} attempts
                    </span>
                  </div>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleToggleBookmark(q)}
                    disabled={isToggling}
                    aria-label={
                      q.bookmarked ? 'Remove bookmark' : 'Bookmark question'
                    }
                    title={
                      q.bookmarked ? 'Remove bookmark' : 'Bookmark question'
                    }
                    className={`inline-flex h-9 w-9 items-center justify-center rounded-lg border transition-colors ${
                      q.bookmarked
                        ? 'border-accent-purple/50 bg-accent-purple/15 text-purple-300'
                        : 'border-border bg-bg-base text-text-muted hover:border-border-strong hover:text-text-primary'
                    } disabled:opacity-50`}
                  >
                    <Bookmark
                      className={`h-4 w-4 ${q.bookmarked ? 'fill-current' : ''}`}
                    />
                  </button>

                  <Button to={`/workspace/${q.slug}`} variant="secondary" size="sm">
                    Solve
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Button>
                </div>
              </Card>
            )
          })}
        </div>
      )}

      {/* Pagination */}
      {totalPages > 1 ? (
        <div className="mt-6 flex items-center justify-between border-t border-border pt-4 text-xs text-text-secondary">
          <span>
            Page <strong className="text-text-primary">{page + 1}</strong> of{' '}
            <strong className="text-text-primary">{totalPages}</strong>
          </span>
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              disabled={page <= 0 || isLoading}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
            >
              <ChevronLeft className="h-3.5 w-3.5" />
              Previous
            </Button>
            <Button
              variant="outline"
              size="sm"
              disabled={page + 1 >= totalPages || isLoading}
              onClick={() => setPage((p) => p + 1)}
            >
              Next
              <ChevronRight className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>
      ) : null}
    </PageContainer>
  )
}

export default PracticePage
