const ACCESS_TOKEN_KEY = 'codedna_access_token'

export function getToken() {
  try {
    return window.localStorage.getItem(ACCESS_TOKEN_KEY)
  } catch {
    return null
  }
}

export function setToken(token) {
  try {
    if (token) {
      window.localStorage.setItem(ACCESS_TOKEN_KEY, token)
    } else {
      window.localStorage.removeItem(ACCESS_TOKEN_KEY)
    }
  } catch {
    // Ignore storage quota or private-mode errors
  }
}

export function clearToken() {
  try {
    window.localStorage.removeItem(ACCESS_TOKEN_KEY)
  } catch {
    // Ignore storage errors
  }
}

