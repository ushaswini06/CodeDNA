import Editor from '@monaco-editor/react'
import {
  AlertCircle,
  ArrowLeft,
  Bookmark,
  CheckCircle2,
  Clock,
  Code2,
  Cpu,
  History,
  Lightbulb,
  Loader2,
  Play,
  RefreshCw,
  ScanSearch,
  Send,
  Sparkles,
  Terminal,
  XCircle,
} from 'lucide-react'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import AiCodeReviewPanel from '../components/ai/AiCodeReviewPanel'
import AiHintDrawer from '../components/ai/AiHintDrawer'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'
import { useAuth } from '../context/AuthContext'
import { analyzeSubmissionMistake } from '../services/aiService'
import {
  bookmarkQuestion,
  getQuestionBySlug,
  removeBookmark,
} from '../services/questionService'
import {
  getQuestionSubmissions,
  getSubmission,
  runCode,
  submitCode,
} from '../services/submissionService'

const SUPPORTED_LANGUAGES = [
  { key: 'java', label: 'Java', monaco: 'java', fallback: 'class Solution {\n    // Write your solution here\n}\n' },
  { key: 'python', label: 'Python', monaco: 'python', fallback: 'class Solution:\n    pass\n' },
  { key: 'cpp', label: 'C++', monaco: 'cpp', fallback: '#include <bits/stdc++.h>\nusing namespace std;\n\nclass Solution {\npublic:\n};\n' },
  { key: 'javascript', label: 'JavaScript', monaco: 'javascript', fallback: '/**\n * Write your solution here\n */\n' },
]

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

const VERDICT_TONE = {
  ACCEPTED: 'success',
  PASSED: 'success',
  WRONG_ANSWER: 'danger',
  FAILED: 'danger',
  COMPILATION_ERROR: 'danger',
  RUNTIME_ERROR: 'danger',
  TIME_LIMIT_EXCEEDED: 'warning',
  EXECUTION_UNAVAILABLE: 'warning',
  RUNNING: 'blue',
  PENDING: 'neutral',
}

function getLanguageMeta(key) {
  const normalized = (key || 'java').toLowerCase()
  return (
    SUPPORTED_LANGUAGES.find((l) => l.key === normalized) ||
    SUPPORTED_LANGUAGES[0]
  )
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
  const [reloadKey, setReloadKey] = useState(0)

  const [isTogglingBookmark, setIsTogglingBookmark] = useState(false)
  const [bookmarkError, setBookmarkError] = useState('')

  const [selectedLang, setSelectedLang] = useState('java')
  const [codeByLang, setCodeByLang] = useState({})

  const [leftTab, setLeftTab] = useState('problem') // 'problem' | 'hints' | 'review' | 'submissions'
  const [submissions, setSubmissions] = useState([])
  const [isLoadingHistory, setIsLoadingHistory] = useState(false)
  const [mistakeBySubId, setMistakeBySubId] = useState({})
  const [analyzingSubId, setAnalyzingSubId] = useState(null)
  const [mistakeError, setMistakeError] = useState('')

  const [customInput, setCustomInput] = useState('')
  const [useCustomInput, setUseCustomInput] = useState(false)

  const [isRunning, setIsRunning] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [executionResult, setExecutionResult] = useState(null)
  const [executionError, setExecutionError] = useState('')

  const pollTimerRef = useRef(null)
  const pollAbortRef = useRef(null)

  const preferredLanguage = user?.preferredLanguage

  const clearPolling = useCallback(() => {
    if (pollTimerRef.current) {
      window.clearTimeout(pollTimerRef.current)
      pollTimerRef.current = null
    }
    if (pollAbortRef.current) {
      pollAbortRef.current.abort()
      pollAbortRef.current = null
    }
  }, [])

  useEffect(() => {
    return () => clearPolling()
  }, [clearPolling])

  const handleRetry = useCallback(() => {
    setIsLoading(true)
    setErrorMessage('')
    setReloadKey((k) => k + 1)
  }, [])

  const loadSubmissionHistory = useCallback(async (qId, signal) => {
    if (!qId) return
    setIsLoadingHistory(true)
    try {
      const page = await getQuestionSubmissions(qId, { page: 0, size: 10 }, signal)
      setSubmissions(Array.isArray(page?.content) ? page.content : [])
    } catch {
      // Non-fatal
    } finally {
      setIsLoadingHistory(false)
    }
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

        const initialBuffers = {}
        for (const lang of SUPPORTED_LANGUAGES) {
          const matchedKey = Object.keys(starterCodes).find(
            (k) => k.toLowerCase() === lang.key,
          )
          initialBuffers[lang.key] = matchedKey
            ? starterCodes[matchedKey]
            : lang.fallback
        }

        const preferred = preferredLanguage?.toLowerCase()
        const initialLang = SUPPORTED_LANGUAGES.some((l) => l.key === preferred)
          ? preferred
          : 'java'

        setSelectedLang(initialLang)
        setCodeByLang(initialBuffers)
        setExecutionResult(null)
        setExecutionError('')

        if (data?.id) {
          loadSubmissionHistory(data.id, controller.signal)
        }
      })
      .catch((err) => {
        if (!active || err?.name === 'AbortError') return
        setErrorMessage(err?.message || `Unable to load question "${slug}".`)
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [slug, preferredLanguage, reloadKey, loadSubmissionHistory])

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

  async function handleRunCode() {
    if (!question || isRunning || isSubmitting) return
    const sourceCode = codeByLang[selectedLang] ?? ''
    if (!sourceCode.trim()) return

    setExecutionError('')
    setIsRunning(true)
    try {
      const result = await runCode({
        questionId: question.id,
        language: selectedLang,
        sourceCode,
        customInput: useCustomInput ? customInput : null,
      })
      setExecutionResult({ kind: 'RUN', ...result })
    } catch (err) {
      setExecutionError(err?.message || 'Failed to run code.')
    } finally {
      setIsRunning(false)
    }
  }

  async function handleSubmitCode() {
    if (!question || isRunning || isSubmitting) return
    const sourceCode = codeByLang[selectedLang] ?? ''
    if (!sourceCode.trim()) return

    clearPolling()
    setExecutionError('')
    setIsSubmitting(true)

    try {
      const initial = await submitCode({
        questionId: question.id,
        language: selectedLang,
        sourceCode,
      })
      setExecutionResult({ kind: 'SUBMIT', ...initial })

      if (initial.status !== 'PENDING' && initial.status !== 'RUNNING') {
        setIsSubmitting(false)
        loadSubmissionHistory(question.id)
        return
      }

      let attempts = 0
      const maxAttempts = 20

      const pollOnce = async () => {
        attempts += 1
        const controller = new AbortController()
        pollAbortRef.current = controller

        try {
          const updated = await getSubmission(initial.id, controller.signal)
          setExecutionResult({ kind: 'SUBMIT', ...updated })

          const isStillRunning =
            updated.status === 'PENDING' || updated.status === 'RUNNING'

          if (!isStillRunning || attempts >= maxAttempts) {
            setIsSubmitting(false)
            loadSubmissionHistory(question.id)

            if (updated.status && updated.status !== 'EXECUTION_UNAVAILABLE') {
              setQuestion((prev) => {
                if (!prev) return prev
                const nextStatus =
                  updated.status === 'ACCEPTED'
                    ? 'SOLVED'
                    : prev.status === 'SOLVED'
                      ? 'SOLVED'
                      : 'ATTEMPTED'
                return {
                  ...prev,
                  status: nextStatus,
                  attemptsCount: (prev.attemptsCount ?? 0) + 1,
                  lastVerdict: updated.status,
                }
              })
            }
            return
          }

          pollTimerRef.current = window.setTimeout(
            pollOnce,
            updated.pollAfterMs || 1500,
          )
        } catch (err) {
          if (err?.name !== 'AbortError') {
            setExecutionError(
              err?.message || 'Lost connection while polling submission.',
            )
            setIsSubmitting(false)
          }
        }
      }

      pollTimerRef.current = window.setTimeout(
        pollOnce,
        initial.pollAfterMs || 1500,
      )
    } catch (err) {
      setExecutionError(err?.message || 'Failed to submit code.')
      setIsSubmitting(false)
    }
  }

  async function handleAnalyzeMistake(submissionId) {
    if (!submissionId || analyzingSubId) return
    setMistakeError('')
    setAnalyzingSubId(submissionId)
    try {
      const result = await analyzeSubmissionMistake(submissionId)
      setMistakeBySubId((prev) => ({ ...prev, [submissionId]: result }))
    } catch (err) {
      setMistakeError(err?.message || 'Unable to analyze submission mistake.')
    } finally {
      setAnalyzingSubId(null)
    }
  }

  const parsedExamples = useMemo(
    () => parseExamples(question?.examples),
    [question],
  )

  const sampleTestCases = Array.isArray(question?.sampleTestCases)
    ? question.sampleTestCases
    : []

  const currentCode = codeByLang[selectedLang] ?? ''
  const currentLangMeta = getLanguageMeta(selectedLang)
  const isBusy = isRunning || isSubmitting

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
            onClick={handleRunCode}
            disabled={!question || isBusy || !currentCode.trim()}
          >
            {isRunning ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Play className="h-3.5 w-3.5" />
            )}
            {isRunning ? 'Running...' : 'Run Code'}
          </Button>
          <Button
            size="sm"
            onClick={handleSubmitCode}
            disabled={!question || isBusy || !currentCode.trim()}
          >
            {isSubmitting ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Send className="h-3.5 w-3.5" />
            )}
            {isSubmitting ? 'Submitting...' : 'Submit'}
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
              <Button variant="secondary" size="sm" onClick={handleRetry}>
                <RefreshCw className="h-3.5 w-3.5" />
                Retry
              </Button>
            </div>
          </div>
        </Card>
      ) : (
        <div className="grid gap-4 lg:grid-cols-12">
          {/* Left Panel: Problem Statement, AI Hints, Code Review & Submissions */}
          <Card className="flex flex-col lg:col-span-5">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3">
              <div className="flex flex-wrap items-center gap-1">
                <button
                  type="button"
                  onClick={() => setLeftTab('problem')}
                  className={`rounded-md px-2.5 py-1 text-xs font-semibold transition-colors ${
                    leftTab === 'problem'
                      ? 'bg-accent-purple/20 text-purple-200'
                      : 'text-text-secondary hover:text-text-primary'
                  }`}
                >
                  Problem
                </button>
                <button
                  type="button"
                  onClick={() => setLeftTab('hints')}
                  className={`inline-flex items-center gap-1 rounded-md px-2.5 py-1 text-xs font-semibold transition-colors ${
                    leftTab === 'hints'
                      ? 'bg-accent-purple/20 text-purple-200'
                      : 'text-text-secondary hover:text-text-primary'
                  }`}
                >
                  <Lightbulb className="h-3.5 w-3.5" />
                  AI Hints
                </button>
                <button
                  type="button"
                  onClick={() => setLeftTab('review')}
                  className={`inline-flex items-center gap-1 rounded-md px-2.5 py-1 text-xs font-semibold transition-colors ${
                    leftTab === 'review'
                      ? 'bg-accent-purple/20 text-purple-200'
                      : 'text-text-secondary hover:text-text-primary'
                  }`}
                >
                  <Sparkles className="h-3.5 w-3.5" />
                  Review
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setLeftTab('submissions')
                    loadSubmissionHistory(question.id)
                  }}
                  className={`inline-flex items-center gap-1 rounded-md px-2.5 py-1 text-xs font-semibold transition-colors ${
                    leftTab === 'submissions'
                      ? 'bg-accent-purple/20 text-purple-200'
                      : 'text-text-secondary hover:text-text-primary'
                  }`}
                >
                  <History className="h-3.5 w-3.5" />
                  Submissions ({submissions.length})
                </button>
              </div>
            </div>

            {leftTab === 'problem' ? (
              <div className="space-y-5 text-sm leading-relaxed text-text-secondary">
                {Array.isArray(question.topics) && question.topics.length > 0 ? (
                  <div className="flex flex-wrap gap-1.5">
                    {question.topics.map((t) => (
                      <Badge key={t.id} tone="neutral">
                        {t.name}
                      </Badge>
                    ))}
                  </div>
                ) : null}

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
            ) : leftTab === 'hints' ? (
              <AiHintDrawer
                questionId={question.id}
                language={selectedLang}
                currentCode={currentCode}
                latestSubmissionId={submissions[0]?.id || null}
              />
            ) : leftTab === 'review' ? (
              <AiCodeReviewPanel
                questionId={question.id}
                language={selectedLang}
                sourceCode={currentCode}
                latestSubmissionId={submissions[0]?.id || null}
              />
            ) : (
              <div className="space-y-2.5">
                {mistakeError ? (
                  <div
                    role="alert"
                    className="flex items-start gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 p-2.5 text-xs text-rose-200"
                  >
                    <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                    <span>{mistakeError}</span>
                  </div>
                ) : null}

                {isLoadingHistory ? (
                  <div className="flex items-center justify-center py-8 text-xs text-text-muted">
                    <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    Loading submissions...
                  </div>
                ) : submissions.length === 0 ? (
                  <div className="rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-6 text-center text-xs text-text-muted">
                    No formal submissions yet for this problem.
                  </div>
                ) : (
                  submissions.map((sub) => {
                    const mistake = mistakeBySubId[sub.id]
                    const isAnalyzing = analyzingSubId === sub.id

                    return (
                      <div
                        key={sub.id}
                        className="rounded-lg border border-border bg-bg-base/60 p-3 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <Badge tone={VERDICT_TONE[sub.status] || 'neutral'}>
                            {sub.status}
                          </Badge>
                          <span className="font-mono text-[11px] text-text-muted">
                            {sub.language}
                          </span>
                        </div>
                        <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
                          <div className="flex flex-wrap items-center gap-3 font-mono text-[11px] text-text-secondary">
                            <span>
                              Tests: {sub.passedTests}/{sub.totalTests}
                            </span>
                            {sub.runtimeMs != null ? (
                              <span>{sub.runtimeMs} ms</span>
                            ) : null}
                            {sub.memoryKb != null ? (
                              <span>{sub.memoryKb} KB</span>
                            ) : null}
                          </div>

                          {!mistake &&
                          sub.status !== 'EXECUTION_UNAVAILABLE' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={Boolean(analyzingSubId)}
                              onClick={() => handleAnalyzeMistake(sub.id)}
                            >
                              {isAnalyzing ? (
                                <Loader2 className="h-3 w-3 animate-spin" />
                              ) : (
                                <ScanSearch className="h-3 w-3" />
                              )}
                              {isAnalyzing ? 'Analyzing...' : 'Analyze Mistake'}
                            </Button>
                          ) : null}
                        </div>

                        {mistake ? (
                          <div className="mt-2.5 space-y-1.5 rounded border border-border bg-surface-elevated/60 p-2.5">
                            <div className="flex items-center justify-between gap-2">
                              <Badge tone="purple">
                                {mistake.mistakeCode}
                              </Badge>
                              <span className="font-mono text-[10px] text-text-muted">
                                Confidence:{' '}
                                {Math.round((mistake.confidenceScore ?? 0) * 100)}
                                %
                              </span>
                            </div>
                            <p className="font-medium text-text-primary">
                              {mistake.mistakeName}
                            </p>
                            <p className="text-text-secondary">
                              {mistake.explanation}
                            </p>
                            <p className="text-[11px] text-blue-200">
                              Tip: {mistake.remediationTip}
                            </p>
                            <p className="text-[10px] text-text-muted">
                              {mistake.singleAttemptDisclaimer}
                            </p>
                          </div>
                        ) : null}
                      </div>
                    )
                  })
                )}
              </div>
            )}
          </Card>

          {/* Right Panel: Monaco Editor & Judge0 Output Console */}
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
                    disabled={isBusy}
                    aria-label="Select programming language"
                    className="h-8 rounded-md border border-border bg-bg-base px-2.5 font-mono text-xs text-text-primary focus:border-accent-purple focus:outline-none disabled:opacity-60"
                  >
                    {SUPPORTED_LANGUAGES.map((lang) => (
                      <option key={lang.key} value={lang.key}>
                        {lang.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="overflow-hidden rounded-lg border border-border bg-bg-base">
                <Editor
                  height="400px"
                  language={currentLangMeta.monaco}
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

            {/* Execution Console */}
            <Card>
              <div className="mb-3 flex flex-wrap items-center justify-between gap-2 border-b border-border pb-3">
                <div className="flex items-center gap-2">
                  <Terminal className="h-4 w-4 text-text-muted" />
                  <h2 className="text-sm font-semibold text-text-primary">
                    Execution Console
                  </h2>
                </div>

                <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-text-secondary">
                  <input
                    type="checkbox"
                    checked={useCustomInput}
                    onChange={(e) => setUseCustomInput(e.target.checked)}
                    className="rounded border-border bg-bg-base"
                  />
                  Custom Stdin (Run Code)
                </label>
              </div>

              {useCustomInput ? (
                <div className="mb-4">
                  <textarea
                    rows={3}
                    value={customInput}
                    onChange={(e) => setCustomInput(e.target.value)}
                    placeholder="Enter custom stdin for Run Code..."
                    className="w-full rounded-lg border border-border bg-bg-base p-2.5 font-mono text-xs text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none"
                  />
                </div>
              ) : null}

              {executionError ? (
                <div
                  role="alert"
                  className="flex items-start gap-2 rounded-lg border border-rose-500/30 bg-rose-500/10 p-3 text-xs text-rose-200"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                  <span>{executionError}</span>
                </div>
              ) : !executionResult ? (
                <p className="font-mono text-xs text-text-muted">
                  &gt; Click &quot;Run Code&quot; to test against sample cases,
                  or &quot;Submit&quot; to evaluate all test cases via Judge0.
                </p>
              ) : (
                <div className="space-y-4">
                  <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-border bg-bg-base/70 p-3">
                    <div className="flex items-center gap-2.5">
                      <Badge
                        tone={VERDICT_TONE[executionResult.status] || 'neutral'}
                      >
                        {executionResult.status === 'ACCEPTED' ? (
                          <CheckCircle2 className="h-3 w-3" />
                        ) : executionResult.status === 'RUNNING' ||
                          executionResult.status === 'PENDING' ? (
                          <Loader2 className="h-3 w-3 animate-spin" />
                        ) : (
                          <XCircle className="h-3 w-3" />
                        )}
                        {executionResult.status}
                      </Badge>
                      <span className="font-mono text-xs text-text-primary">
                        {executionResult.passedTests}/
                        {executionResult.totalTests} passed
                      </span>
                    </div>

                    <div className="flex items-center gap-4 font-mono text-xs text-text-secondary">
                      {executionResult.runtimeMs != null ? (
                        <span className="inline-flex items-center gap-1">
                          <Clock className="h-3.5 w-3.5 text-text-muted" />
                          {executionResult.runtimeMs} ms
                        </span>
                      ) : null}
                      {executionResult.memoryKb != null ? (
                        <span className="inline-flex items-center gap-1">
                          <Cpu className="h-3.5 w-3.5 text-text-muted" />
                          {executionResult.memoryKb} KB
                        </span>
                      ) : null}
                    </div>
                  </div>

                  {executionResult.message ? (
                    <p className="text-xs text-text-secondary">
                      {executionResult.message}
                    </p>
                  ) : null}

                  {executionResult.compileOutput ? (
                    <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 p-3">
                      <p className="mb-1 text-[11px] font-semibold uppercase tracking-wider text-rose-300">
                        Compiler Output
                      </p>
                      <pre className="overflow-x-auto whitespace-pre-wrap font-mono text-xs text-rose-100">
                        {executionResult.compileOutput}
                      </pre>
                    </div>
                  ) : null}

                  {Array.isArray(executionResult.sampleResults) &&
                  executionResult.sampleResults.length > 0 ? (
                    <div className="space-y-2">
                      <p className="text-[11px] font-semibold uppercase tracking-wider text-text-muted">
                        Sample Test Results
                      </p>
                      {executionResult.sampleResults.map((res) => (
                        <div
                          key={res.testOrder}
                          className="rounded-lg border border-border bg-bg-base/60 p-3 font-mono text-xs"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-text-secondary">
                              Sample #{res.testOrder}
                            </span>
                            <Badge tone={VERDICT_TONE[res.status] || 'neutral'}>
                              {res.status}
                            </Badge>
                          </div>
                          {res.input != null ? (
                            <p className="mt-1.5 text-text-muted">
                              Input: <span className="text-text-primary">{res.input}</span>
                            </p>
                          ) : null}
                          {res.expectedOutput != null ? (
                            <p className="mt-0.5 text-text-muted">
                              Expected: <span className="text-emerald-300">{res.expectedOutput}</span>
                            </p>
                          ) : null}
                          {res.actualOutput != null ? (
                            <p className="mt-0.5 text-text-muted">
                              Actual: <span className="text-text-primary">{res.actualOutput}</span>
                            </p>
                          ) : null}
                          {res.stderr ? (
                            <pre className="mt-1.5 whitespace-pre-wrap text-rose-300">
                              {res.stderr}
                            </pre>
                          ) : null}
                        </div>
                      ))}
                    </div>
                  ) : null}
                </div>
              )}
            </Card>
          </div>
        </div>
      )}
    </PageContainer>
  )
}

export default WorkspacePage
