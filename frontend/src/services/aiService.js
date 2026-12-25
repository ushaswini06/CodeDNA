import { apiRequest } from './apiClient'

export function requestHint({
  questionId,
  submissionId = null,
  language,
  currentCode = '',
  hintLevel,
}) {
  return apiRequest('/ai/hints', {
    method: 'POST',
    body: {
      questionId,
      submissionId,
      language,
      currentCode,
      hintLevel,
    },
  })
}

export function getUnlockedHints(questionId, signal) {
  const qs = new URLSearchParams({ questionId: String(questionId) })
  return apiRequest(`/ai/hints?${qs.toString()}`, { signal })
}

export function requestCodeReview({
  questionId,
  submissionId = null,
  language,
  sourceCode,
  approachNotes = null,
}) {
  return apiRequest('/ai/reviews', {
    method: 'POST',
    body: {
      questionId,
      submissionId,
      language,
      sourceCode,
      approachNotes,
    },
  })
}

export function getCodeReviews(questionId, signal) {
  const qs = new URLSearchParams({ questionId: String(questionId) })
  return apiRequest(`/ai/reviews?${qs.toString()}`, { signal })
}

export function analyzeSubmissionMistake(submissionId) {
  return apiRequest(
    `/mistakes/analyze/${encodeURIComponent(submissionId)}`,
    { method: 'POST' },
  )
}

export function getSubmissionMistake(submissionId, signal) {
  return apiRequest(
    `/mistakes/submissions/${encodeURIComponent(submissionId)}`,
    { signal },
  )
}

export function getMistakePatterns(signal) {
  return apiRequest('/mistakes/patterns', { signal })
}

export function getMistakeHistory(
  { topicSlug, mistakeCode, page = 0, size = 5 } = {},
  signal,
) {
  const qs = new URLSearchParams({
    page: String(page),
    size: String(size),
  })
  if (topicSlug) qs.set('topicSlug', topicSlug)
  if (mistakeCode) qs.set('mistakeCode', mistakeCode)
  return apiRequest(`/mistakes?${qs.toString()}`, { signal })
}

export function getPatternTransitions(patternId, signal) {
  return apiRequest(
    `/mistakes/patterns/${encodeURIComponent(patternId)}/transitions`,
    { signal },
  )
}

export function getDnaProfile(signal) {
  return apiRequest('/dna/profile', { signal })
}

export function getDnaHistory(range = '30d', signal) {
  const qs = new URLSearchParams({ range })
  return apiRequest(`/dna/history?${qs.toString()}`, { signal })
}

export function getRecommendations() {
  return apiRequest('/ai/recommendations', {
    method: 'POST',
  })
}

export function simulateRun({
  questionId,
  language,
  sourceCode,
  customInput = null,
}) {
  return apiRequest('/ai/simulate-run', {
    method: 'POST',
    body: {
      questionId,
      language,
      sourceCode,
      customInput,
    },
  })
}

export function evaluateSolution({
  questionId,
  language,
  sourceCode,
  approachNotes = null,
}) {
  return apiRequest('/ai/evaluate', {
    method: 'POST',
    body: {
      questionId,
      language,
      sourceCode,
      approachNotes,
    },
  })
}

