import { AlertCircle, Loader2, Lock } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import { useAuth } from '../context/AuthContext'

function LoginPage() {
  const { login, isAuthenticated, isInitializing } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})

  const redirectTo = location.state?.from?.pathname || '/dashboard'

  if (!isInitializing && isAuthenticated) {
    return <Navigate to={redirectTo} replace />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setErrorMessage('')
    setFieldErrors({})

    const trimmedEmail = email.trim()
    const nextFieldErrors = {}
    if (!trimmedEmail) {
      nextFieldErrors.email = 'Email address is required.'
    }
    if (!password) {
      nextFieldErrors.password = 'Password is required.'
    }

    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors)
      return
    }

    setIsSubmitting(true)
    try {
      await login({ email: trimmedEmail, password })
      navigate(redirectTo, { replace: true })
    } catch (err) {
      setErrorMessage(
        err?.message || 'Unable to sign in. Please verify your credentials.',
      )
      if (err?.details && typeof err.details === 'object') {
        setFieldErrors(err.details)
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-[calc(100vh-10rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full shadow-glow-purple">
        <div className="mb-6 text-center">
          <Badge tone="blue" className="mb-3">
            <Lock className="h-3 w-3" />
            JWT Authentication
          </Badge>
          <h1 className="text-2xl font-bold tracking-tight text-text-primary">
            Sign in to CodeDNA
          </h1>
          <p className="mt-1.5 text-sm text-text-secondary">
            Access your DSA practice workspace, bookmarks, and progress.
          </p>
        </div>

        {errorMessage ? (
          <div
            role="alert"
            className="mb-5 flex items-start gap-2.5 rounded-lg border border-rose-500/30 bg-rose-500/10 p-3 text-xs leading-relaxed text-rose-200"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            <p>{errorMessage}</p>
          </div>
        ) : null}

        <form className="space-y-4" onSubmit={handleSubmit} noValidate>
          <div>
            <label
              htmlFor="login-email"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Email address
            </label>
            <input
              id="login-email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              disabled={isSubmitting}
              placeholder="you@example.com"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30 disabled:cursor-not-allowed disabled:opacity-60"
            />
            {fieldErrors.email ? (
              <p className="mt-1 text-xs text-rose-400">{fieldErrors.email}</p>
            ) : null}
          </div>

          <div>
            <label
              htmlFor="login-password"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Password
            </label>
            <input
              id="login-password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              disabled={isSubmitting}
              placeholder="••••••••"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30 disabled:cursor-not-allowed disabled:opacity-60"
            />
            {fieldErrors.password ? (
              <p className="mt-1 text-xs text-rose-400">
                {fieldErrors.password}
              </p>
            ) : null}
          </div>

          <Button type="submit" disabled={isSubmitting} className="w-full">
            {isSubmitting ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" />
                Signing In...
              </>
            ) : (
              'Sign In'
            )}
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-between border-t border-border pt-4 text-xs text-text-muted">
          <span>New to CodeDNA?</span>
          <Link
            to="/register"
            className="font-medium text-purple-300 hover:underline"
          >
            Create an account
          </Link>
        </div>
      </Card>
    </div>
  )
}

export default LoginPage
