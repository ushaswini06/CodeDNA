import { AlertCircle, Loader2, UserPlus } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import { useAuth } from '../context/AuthContext'

function getUtf8ByteLength(value) {
  return new TextEncoder().encode(value).length
}

function RegisterPage() {
  const { register, isAuthenticated, isInitializing } = useAuth()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState('')
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})

  if (!isInitializing && isAuthenticated) {
    return <Navigate to="/dashboard" replace />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setErrorMessage('')
    setFieldErrors({})

    const trimmedFullName = fullName.trim()
    const trimmedUsername = username.trim()
    const trimmedEmail = email.trim()

    const nextFieldErrors = {}
    if (!trimmedFullName) {
      nextFieldErrors.fullName = 'Full name is required.'
    }
    if (!trimmedUsername) {
      nextFieldErrors.username = 'Username is required.'
    } else if (!/^[a-zA-Z0-9_-]{3,30}$/.test(trimmedUsername)) {
      nextFieldErrors.username =
        'Username must be 3–30 characters (letters, numbers, _ or -).'
    }
    if (!trimmedEmail) {
      nextFieldErrors.email = 'Email address is required.'
    }
    if (!password) {
      nextFieldErrors.password = 'Password is required.'
    } else if (password.length < 8) {
      nextFieldErrors.password = 'Password must be at least 8 characters.'
    } else if (getUtf8ByteLength(password) > 72) {
      nextFieldErrors.password =
        'Password must not exceed 72 UTF-8 bytes.'
    }

    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors)
      return
    }

    setIsSubmitting(true)
    try {
      await register({
        fullName: trimmedFullName,
        username: trimmedUsername,
        email: trimmedEmail,
        password,
      })
      navigate('/dashboard', { replace: true })
    } catch (err) {
      setErrorMessage(
        err?.message || 'Unable to create your account. Please try again.',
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
      <Card className="w-full shadow-glow-blue">
        <div className="mb-6 text-center">
          <Badge tone="purple" className="mb-3">
            <UserPlus className="h-3 w-3" />
            Create Account
          </Badge>
          <h1 className="text-2xl font-bold tracking-tight text-text-primary">
            Create your account
          </h1>
          <p className="mt-1.5 text-sm text-text-secondary">
            Start tracking your DSA mastery and coding interview readiness.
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
              htmlFor="register-name"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Full name
            </label>
            <input
              id="register-name"
              type="text"
              autoComplete="name"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              disabled={isSubmitting}
              placeholder="Your name"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30 disabled:cursor-not-allowed disabled:opacity-60"
            />
            {fieldErrors.fullName ? (
              <p className="mt-1 text-xs text-rose-400">
                {fieldErrors.fullName}
              </p>
            ) : null}
          </div>

          <div>
            <label
              htmlFor="register-username"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Username
            </label>
            <input
              id="register-username"
              type="text"
              autoComplete="username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              disabled={isSubmitting}
              placeholder="developer_handle"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted focus:border-accent-purple focus:outline-none focus:ring-2 focus:ring-accent-purple/30 disabled:cursor-not-allowed disabled:opacity-60"
            />
            {fieldErrors.username ? (
              <p className="mt-1 text-xs text-rose-400">
                {fieldErrors.username}
              </p>
            ) : null}
          </div>

          <div>
            <label
              htmlFor="register-email"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Email address
            </label>
            <input
              id="register-email"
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
              htmlFor="register-password"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Password
            </label>
            <input
              id="register-password"
              type="password"
              autoComplete="new-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              disabled={isSubmitting}
              placeholder="Minimum 8 characters"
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
                Creating Account...
              </>
            ) : (
              'Create Account'
            )}
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-between border-t border-border pt-4 text-xs text-text-muted">
          <span>Already have an account?</span>
          <Link
            to="/login"
            className="font-medium text-blue-300 hover:underline"
          >
            Sign in
          </Link>
        </div>
      </Card>
    </div>
  )
}

export default RegisterPage
