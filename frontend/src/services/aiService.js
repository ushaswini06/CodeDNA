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

export function getDnaProfile(signal) {
  return apiRequest('/dna/profile', { signal })
}

export function getRecommendations() {
  return apiRequest('/ai/recommendations', {
    method: 'POST',
  })
}

