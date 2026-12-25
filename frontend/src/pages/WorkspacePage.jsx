import Editor from '@monaco-editor/react'
import {
  AlertCircle,
  ArrowLeft,
  Bookmark,
  CheckCircle2,
  Code2,
  Loader2,
  Play,
  RefreshCw,
  Sparkles,
  Terminal,
} from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useParams } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'
import { useAuth } from '../context/AuthContext'
import {
  bookmarkQuestion,
  getQuestionBySlug,
  removeBookmark,
} from '../services/questionService'

const DIFFICULTY_TONE = {
  EASY: 'success',
  MEDIUM: 'warning',
  HARD: 'danger',
}

const STATUS_TONE = {
  SOLVED: 'success',
  ATTEMPTED: 'warning',
  UNSOLVED: 'neutral',
}

const MONACO_LANGUAGE_MAP = {
  java: 'java',
  python: 'python',
  python3: 'python',
  javascript: 'javascript',
  js: 'javascript',
  cpp: 'cpp',
  c: 'c',
}

function getMonacoLanguage(lang) {
  if (!lang) return 'java'
  return MONACO_LANGUAGE_MAP[lang.toLowerCase()] || lang.toLowerCase()
}

function parseExamples(examples) {
  if (!examples) return []
  if (Array.isArray(examples)) return examples
  if (typeof examples === 'string') {
    try {
      const parsed = JSON.parse(examples)
      return Array.isArray(parsed) ? parsed : []
    } catch {
      return []
    }
  }
  return []
}

function WorkspacePage() {
  const { questionId: slug } = useParams()
  const { user } = useAuth()

  const [question, setQuestion] = useState(null)
  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [isTogglingBookmark, setIsTogglingBookmark] = useState(false)
  const [bookmarkError, setBookmarkError] = useState('')

  const [selectedLang, setSelectedLang] = useState('java')
  const [codeByLang, setCodeByLang] = useState({})
  const [reloadKey, setReloadKey] = useState(0)

  const preferredLanguage = user?.preferredLanguage

  const handleRetry = useCallback(() => {
    setIsLoading(true)
    setErrorMessage('')
    setReloadKey((k) => k + 1)
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    let active = true

    getQuestionBySlug(slug, controller.signal)
      .then((data) => {
        if (!active) return
        setQuestion(data)
        setErrorMessage('')

        const starterCodes =
          data?.starterCodes && typeof data.starterCodes === 'object'
            ? data.starterCodes
            : {}
        const availableLangs = Object.keys(starterCodes)
        const preferred = preferredLanguage?.toLowerCase()
        const initialLang =
          availableLangs.find((l) => l.toLowerCase() === preferred) ||
          availableLangs[0] ||
          'java'

        setSelectedLang(initialLang)
        setCodeByLang(starterCodes)
      })
      .catch((err) => {
        if (!active || err?.name === 'AbortError') return
        setErrorMessage(
          err?.message || `Unable to load question "${slug}".`,
        )
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [slug, preferredLanguage, reloadKey])

  async function handleToggleBookmark() {
    if (!question) return
    const nextBookmarked = !question.bookmarked
    setBookmarkError('')
    setIsTogglingBookmark(true)
    setQuestion((prev) =>
      prev ? { ...prev, bookmarked: nextBookmarked } : prev,
    )

    try {
      if (nextBookmarked) {
        await bookmarkQuestion(question.id)
      } else {
        await removeBookmark(question.id)
      }
    } catch (err) {
      setQuestion((prev) =>
        prev ? { ...prev, bookmarked: !nextBookmarked } : prev,
      )
      setBookmarkError(err?.message || 'Unable to update bookmark.')
    } finally {
      setIsTogglingBookmark(false)
    }
  }

  const starterLanguages = useMemo(() => {
    const codes = question?.starterCodes
    if (codes && typeof codes === 'object') {
      const keys = Object.keys(codes)
      if (keys.length > 0) return keys
    }
    return ['java', 'python', 'javascript']
  }, [question])

  const parsedExamples = useMemo(
    () => parseExamples(question?.examples),
    [question?.examples],
  )

  const sampleTestCases = Array.isArray(question?.sampleTestCases)
    ? question.sampleTestCases
    : []

  const currentCode = codeByLang[selectedLang] ?? ''

  return (
    <PageContainer
      wide
      badge={
        question ? (
          <Badge tone={DIFFICULTY_TONE[question.difficulty] || 'neutral'}>
            {question.difficulty}
          </Badge>
        ) : (
          <Badge tone="purple">Coding Workspace</Badge>
        )
      }
      title={question ? question.title : 'Coding Workspace'}
      description={
        question ? (
          <span className="flex flex-wrap items-center gap-2 text-xs">
            <Badge tone={STATUS_TONE[question.status] || 'neutral'}>
              {question.status === 'SOLVED' ? (
                <CheckCircle2 className="h-3 w-3" />
              ) : null}
              {question.status}
            </Badge>
            <span>· {question.attemptsCount ?? 0} attempts</span>
            {question.lastVerdict ? (
              <span>· Last verdict: {question.lastVerdict}</span>
            ) : null}
          </span>
        ) : (
          <>
            Loading problem{' '}
            <code className="rounded border border-border bg-surface-elevated px-1.5 py-0.5 text-xs text-purple-300">
              {slug}
            </code>
          </>
        )
      }
      actions={
        <>
          <Button to="/practice" variant="outline" size="sm">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Practice
          </Button>
          {question ? (
            <Button
              variant="outline"
              size="sm"
              onClick={handleToggleBookmark}
              disabled={isTogglingBookmark}
              title={
                question.bookmarked ? 'Remove bookmark' : 'Bookmark question'
              }
            >
              <Bookmark
                className={`h-3.5 w-3.5 ${
                  question.bookmarked ? 'fill-current text-purple-300' : ''
                }`}
              />
              {question.bookmarked ? 'Bookmarked' : 'Bookmark'}
            </Button>
          ) : null}
          <Button
            variant="secondary"
            size="sm"
            disabled
            title="Judge0 execution connects in Phase 3"
          >
            <Play className="h-3.5 w-3.5" />
            Run Code
          </Button>
          <Button
            size="sm"
            disabled
            title="Judge0 submission connects in Phase 3"
          >
            Submit
          </Button>
        </>
      }
    >
      {bookmarkError ? (
        <div
          role="alert"
          className="mb-4 flex items-center gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 px-4 py-2.5 text-xs text-rose-200"
        >
          <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
          <span>{bookmarkError}</span>
        </div>
      ) : null}

      {isLoading ? (
        <Card className="flex min-h-80 items-center justify-center">
          <div className="flex items-center gap-3 text-sm text-text-secondary">
            <Loader2 className="h-5 w-5 animate-spin text-accent-purple" />
            <span>Loading question details...</span>
          </div>
        </Card>
      ) : errorMessage || !question ? (
        <Card className="border-rose-500/30 bg-rose-500/10">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 text-sm text-rose-200">
              <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" />
              <span>{errorMessage || 'Question not found.'}</span>
            </div>
            <div className="flex items-center gap-2">
              <Button to="/practice" variant="outline" size="sm">
                Back to Practice
              </Button>
              <Button
                variant="secondary"
                size="sm"
                onClick={handleRetry}
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Retry
              </Button>
            </div>
          </div>
        </Card>
      ) : (
        <div className="grid gap-4 lg:grid-cols-12">
          {/* Problem description panel */}
          <Card className="flex flex-col lg:col-span-5">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3">
              <h2 className="text-sm font-semibold text-text-primary">
                Problem Statement
              </h2>
              <div className="flex flex-wrap gap-1.5">
                {Array.isArray(question.topics) &&
                  question.topics.map((t) => (
                    <Badge key={t.id} tone="neutral">
                      {t.name}
                    </Badge>
                  ))}
              </div>
            </div>

            <div className="space-y-5 text-sm leading-relaxed text-text-secondary">
              <div className="whitespace-pre-line text-text-primary">
                {question.description}
              </div>

              {parsedExamples.length > 0 ? (
                <div className="space-y-3">
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                    Examples
                  </h3>
                  {parsedExamples.map((ex, index) => (
                    <div
                      key={index}
                      className="rounded-lg border border-border bg-bg-base/70 p-3 font-mono text-xs"
                    >
                      {ex.input !== undefined ? (
                        <p>
                          <span className="text-text-muted">Input: </span>
                          <span className="text-text-primary">
                            {String(ex.input)}
                          </span>
                        </p>
                      ) : null}
                      {ex.output !== undefined ? (
                        <p className="mt-1">
                          <span className="text-text-muted">Output: </span>
                          <span className="text-emerald-300">
                            {String(ex.output)}
                          </span>
                        </p>
                      ) : null}
                      {ex.explanation ? (
                        <p className="mt-1.5 font-sans text-text-secondary">
                          {ex.explanation}
                        </p>
                      ) : null}
                    </div>
                  ))}
                </div>
              ) : null}

              {question.constraintsText ? (
                <div>
                  <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-text-muted">
                    Constraints
                  </h3>
                  <pre className="whitespace-pre-wrap rounded-lg border border-border bg-bg-base/70 p-3 font-mono text-xs text-text-secondary">
                    {question.constraintsText}
                  </pre>
                </div>
              ) : null}

              {sampleTestCases.length > 0 ? (
                <div className="space-y-2">
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                    Sample Test Cases ({sampleTestCases.length})
                  </h3>
                  {sampleTestCases.map((tc, idx) => (
                    <div
                      key={tc.id || idx}
                      className="rounded-lg border border-border bg-bg-base/60 p-3 font-mono text-xs"
                    >
                      <p className="text-[11px] text-text-muted">
                        Case #{idx + 1}
                      </p>
                      <p className="mt-1 text-text-primary">
                        Input: {tc.inputData}
                      </p>
                      <p className="mt-0.5 text-emerald-300">
                        Expected: {tc.expectedOutput}
                      </p>
                    </div>
                  ))}
                </div>
              ) : null}
            </div>

            <div className="mt-5 flex items-center gap-2 rounded-lg border border-border bg-bg-base/60 px-3 py-2 text-xs text-text-muted">
              <Sparkles className="h-3.5 w-3.5 shrink-0 text-purple-300" />
              <span>AI Hint Drawer connects in Phase 3 (no fake hints).</span>
            </div>
          </Card>

          {/* Monaco Editor & Test Output Console */}
          <div className="flex flex-col gap-4 lg:col-span-7">
            <Card className="flex flex-col">
              <div className="mb-3 flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3">
                <div className="flex items-center gap-2">
                  <Code2 className="h-4 w-4 text-blue-300" />
                  <h2 className="text-sm font-semibold text-text-primary">
                    Code Editor
                  </h2>
                </div>

                <div className="flex items-center gap-2">
                  <select
                    value={selectedLang}
                    onChange={(e) => setSelectedLang(e.target.value)}
                    aria-label="Select programming language"
                    className="h-8 rounded-md border border-border bg-bg-base px-2.5 font-mono text-xs text-text-primary focus:border-accent-purple focus:outline-none"
                  >
                    {starterLanguages.map((lang) => (
                      <option key={lang} value={lang}>
                        {lang}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="overflow-hidden rounded-lg border border-border bg-bg-base">
                <Editor
                  height="420px"
                  language={getMonacoLanguage(selectedLang)}
                  theme="vs-dark"
                  value={currentCode}
                  onChange={(value) =>
                    setCodeByLang((prev) => ({
                      ...prev,
                      [selectedLang]: value ?? '',
                    }))
                  }
                  options={{
                    minimap: { enabled: false },
                    fontSize: 13,
                    scrollBeyondLastLine: false,
                    automaticLayout: true,
                    padding: { top: 12, bottom: 12 },
                  }}
                />
              </div>
            </Card>

            <Card>
              <div className="mb-3 flex items-center justify-between border-b border-border pb-3">
                <div className="flex items-center gap-2">
                  <Terminal className="h-4 w-4 text-text-muted" />
                  <h2 className="text-sm font-semibold text-text-primary">
                    Test Output Console
                  </h2>
                </div>
                <Badge tone="neutral">Judge0 Pending</Badge>
              </div>
              <p className="font-mono text-xs text-text-muted">
                &gt; Run Code and Submit remain disabled until Judge0 sandbox
                execution is integrated in Phase 3.
              </p>
            </Card>
          </div>
        </div>
      )}
    </PageContainer>
  )
}

export default WorkspacePage
