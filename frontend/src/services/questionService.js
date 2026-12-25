import { apiRequest } from './apiClient'

export function getTopics(signal) {
  return apiRequest('/topics', { signal })
}

export function getQuestions(params = {}, signal) {
  const searchParams = new URLSearchParams()

  const allowedKeys = [
    'difficulty',
    'topicSlug',
    'status',
    'source',
    'bookmarked',
    'search',
    'page',
    'size',
    'sort',
  ]

  for (const key of allowedKeys) {
    const value = params[key]
    if (value !== undefined && value !== null && value !== '') {
      searchParams.set(key, String(value))
    }
  }

  const query = searchParams.toString()
  return apiRequest(query ? `/questions?${query}` : '/questions', { signal })
}

export function getProgressSummary(signal) {
  return apiRequest('/questions/progress/summary', { signal })
}

export function getQuestionBySlug(slug, signal) {
  return apiRequest(`/questions/${encodeURIComponent(slug)}`, { signal })
}

export function bookmarkQuestion(questionId) {
  return apiRequest(`/questions/${encodeURIComponent(questionId)}/bookmark`, {
    method: 'POST',
  })
}

export function removeBookmark(questionId) {
  return apiRequest(`/questions/${encodeURIComponent(questionId)}/bookmark`, {
    method: 'DELETE',
  })
}

export function getBookmarks({ page = 0, size = 20, sort } = {}, signal) {
  const searchParams = new URLSearchParams()
  searchParams.set('page', String(page))
  searchParams.set('size', String(size))
  if (sort) {
    searchParams.set('sort', sort)
  }
  return apiRequest(`/bookmarks?${searchParams.toString()}`, { signal })
}

