import { getToken } from '../utils/tokenStorage'

export const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api/v1'
).replace(/\/+$/, '')

let unauthorizedHandler = null

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = typeof handler === 'function' ? handler : null
}

export class ApiError extends Error {
  constructor({
    message,
    status = 0,
    error = 'Request Failed',
    details = null,
    path = '',
  }) {
    super(message || error || 'An unexpected error occurred.')
    this.name = 'ApiError'
    this.status = status
    this.error = error
    this.details = details
    this.path = path
  }
}

async function parseResponseBody(response) {
  if (response.status === 204) {
    return null
  }
  const text = await response.text()
  if (!text) {
    return null
  }
  try {
    return JSON.parse(text)
  } catch {
    return { message: text }
  }
}

export async function apiRequest(
  path,
  { method = 'GET', body, headers = {}, signal, skipAuth = false } = {},
) {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  const url = `${API_BASE_URL}${normalizedPath}`

  const requestHeaders = {
    Accept: 'application/json',
    ...headers,
  }

  if (body !== undefined) {
    requestHeaders['Content-Type'] = 'application/json'
  }

  if (!skipAuth) {
    const token = getToken()
    if (token) {
      requestHeaders.Authorization = `Bearer ${token}`
    }
  }

  let response
  try {
    response = await fetch(url, {
      method,
      headers: requestHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal,
    })
  } catch (err) {
    if (err?.name === 'AbortError') {
      throw err
    }
    throw new ApiError({
      status: 0,
      error: 'Network Error',
      message:
        'Unable to reach the CodeDNA backend server. Please check that the API is running.',
      path: normalizedPath,
    })
  }

  const data = await parseResponseBody(response)

  if (!response.ok) {
    if (response.status === 401 && !skipAuth && unauthorizedHandler) {
      unauthorizedHandler()
    }

    throw new ApiError({
      status: response.status,
      error: data?.error || response.statusText || 'Request Failed',
      message:
        data?.message ||
        `Request failed with status ${response.status}.`,
      details: data?.details || null,
      path: data?.path || normalizedPath,
    })
  }

  return data
}

