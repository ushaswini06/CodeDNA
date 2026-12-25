import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react'
import { setUnauthorizedHandler } from '../services/apiClient'
import {
  getCurrentUser,
  loginUser,
  logoutUser,
  registerUser,
  updateCurrentUser,
} from '../services/authService'
import { clearToken, getToken, setToken } from '../utils/tokenStorage'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setTokenState] = useState(() => getToken())
  const [user, setUser] = useState(null)
  const [isInitializing, setIsInitializing] = useState(() => Boolean(getToken()))

  const clearSession = useCallback(() => {
    clearToken()
    setTokenState(null)
    setUser(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(clearSession)
    return () => setUnauthorizedHandler(null)
  }, [clearSession])

  useEffect(() => {
    let active = true

    async function hydrateUser() {
      const existingToken = getToken()
      if (!existingToken) {
        if (active) {
          setIsInitializing(false)
        }
        return
      }

      try {
        const currentUser = await getCurrentUser()
        if (active) {
          setUser(currentUser)
        }
      } catch {
        if (active) {
          clearSession()
        }
      } finally {
        if (active) {
          setIsInitializing(false)
        }
      }
    }

    hydrateUser()
    return () => {
      active = false
    }
  }, [clearSession])

  const login = useCallback(async (credentials) => {
    const authResponse = await loginUser(credentials)
    setToken(authResponse.accessToken)
    setTokenState(authResponse.accessToken)
    setUser(authResponse.user)
    return authResponse
  }, [])

  const register = useCallback(async (payload) => {
    const authResponse = await registerUser(payload)
    setToken(authResponse.accessToken)
    setTokenState(authResponse.accessToken)
    setUser(authResponse.user)
    return authResponse
  }, [])

  const logout = useCallback(async () => {
    try {
      if (getToken()) {
        await logoutUser()
      }
    } catch {
      // Stateless logout: always clear client session even if token already expired
    } finally {
      clearSession()
    }
  }, [clearSession])

  const refreshUser = useCallback(async () => {
    const currentUser = await getCurrentUser()
    setUser(currentUser)
    return currentUser
  }, [])

  const updateProfile = useCallback(async (payload) => {
    const updated = await updateCurrentUser(payload)
    setUser(updated)
    return updated
  }, [])

  const value = useMemo(
    () => ({
      user,
      token,
      isAuthenticated: Boolean(token && user),
      isInitializing,
      login,
      register,
      logout,
      refreshUser,
      updateProfile,
    }),
    [
      user,
      token,
      isInitializing,
      login,
      register,
      logout,
      refreshUser,
      updateProfile,
    ],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return ctx
}

