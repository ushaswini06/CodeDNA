import { apiRequest } from './apiClient'

export function registerUser({ username, email, password, fullName }) {
  return apiRequest('/auth/register', {
    method: 'POST',
    body: { username, email, password, fullName },
    skipAuth: true,
  })
}

export function loginUser({ email, password }) {
  return apiRequest('/auth/login', {
    method: 'POST',
    body: { email, password },
    skipAuth: true,
  })
}

export function logoutUser() {
  return apiRequest('/auth/logout', {
    method: 'POST',
  })
}

export function getCurrentUser() {
  return apiRequest('/auth/me')
}

export function updateCurrentUser(payload) {
  return apiRequest('/auth/me', {
    method: 'PATCH',
    body: payload,
  })
}

export function getHealthStatus(signal) {
  return apiRequest('/health', {
    skipAuth: true,
    signal,
  })
}

