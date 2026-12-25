import { apiRequest } from './apiClient'

export function runCode({ questionId, language, sourceCode, customInput }) {
  return apiRequest('/submissions/run', {
    method: 'POST',
    body: {
      questionId,
      language,
      sourceCode,
      customInput: customInput || null,
    },
  })
}

export function submitCode({ questionId, language, sourceCode, approachNotes }) {
  return apiRequest('/submissions', {
    method: 'POST',
    body: {
      questionId,
      language,
      sourceCode,
      approachNotes: approachNotes || null,
    },
  })
}

export function getSubmission(submissionId, signal) {
  return apiRequest(`/submissions/${encodeURIComponent(submissionId)}`, {
    signal,
  })
}

export function getQuestionSubmissions(
  questionId,
  { page = 0, size = 10 } = {},
  signal,
) {
  const qs = new URLSearchParams({
    page: String(page),
    size: String(size),
  })
  return apiRequest(
    `/questions/${encodeURIComponent(questionId)}/submissions?${qs.toString()}`,
    { signal },
  )
}

