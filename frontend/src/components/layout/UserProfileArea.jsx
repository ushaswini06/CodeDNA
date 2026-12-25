import { LogIn, LogOut, User } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'

function getInitials(user) {
  const source = user?.fullName || user?.username || 'U'
  const parts = source.trim().split(/\s+/)
  if (parts.length >= 2) {
    return `${parts[0][0]}${parts[1][0]}`.toUpperCase()
  }
  return source.slice(0, 2).toUpperCase()
}

function UserProfileArea({ compact = false, onNavigate }) {
  const { user, isAuthenticated, logout } = useAuth()
  const navigate = useNavigate()
  const [isLoggingOut, setIsLoggingOut] = useState(false)

  async function handleLogout() {
    setIsLoggingOut(true)
    try {
      await logout()
      if (onNavigate) onNavigate()
      navigate('/login', { replace: true })
    } finally {
      setIsLoggingOut(false)
    }
  }

  if (compact) {
    if (!isAuthenticated || !user) {
      return (
        <Link
          to="/login"
          onClick={onNavigate}
          className="inline-flex items-center gap-2.5 rounded-lg border border-border bg-surface-elevated px-2.5 py-1.5 text-sm transition-colors hover:border-border-strong hover:bg-surface-hover focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-purple/60"
          aria-label="Go to Sign In page"
        >
          <span className="flex h-6 w-6 items-center justify-center rounded-full border border-accent-blue/30 bg-accent-blue/10 text-blue-300">
            <User className="h-3.5 w-3.5" />
          </span>
          <span className="hidden text-xs font-medium text-text-primary sm:inline">
            Sign In
          </span>
          <LogIn className="hidden h-3.5 w-3.5 text-text-muted sm:inline" />
        </Link>
      )
    }

    return (
      <div className="flex items-center gap-2">
        <div
          className="inline-flex items-center gap-2.5 rounded-lg border border-border bg-surface-elevated px-2.5 py-1.5 text-sm"
          title={`${user.fullName || user.username} (${user.email})`}
        >
          <span className="flex h-6 w-6 items-center justify-center rounded-full border border-accent-purple/40 bg-accent-purple/15 text-[11px] font-semibold text-purple-200">
            {getInitials(user)}
          </span>
          <span className="hidden max-w-[120px] truncate text-xs font-medium text-text-primary sm:inline">
            {user.fullName || user.username}
          </span>
        </div>

        <button
          type="button"
          onClick={handleLogout}
          disabled={isLoggingOut}
          title="Sign out"
          aria-label="Sign out"
          className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-surface text-text-secondary transition-colors hover:border-rose-500/40 hover:bg-rose-500/10 hover:text-rose-300 disabled:opacity-60"
        >
          <LogOut className="h-3.5 w-3.5" />
        </button>
      </div>
    )
  }

  if (!isAuthenticated || !user) {
    return (
      <div className="rounded-xl border border-border bg-bg-base/70 p-3">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-accent-blue/30 bg-gradient-to-br from-accent-purple/20 to-accent-blue/20 text-blue-300">
            <User className="h-4 w-4" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium text-text-primary">
              Guest Preview
            </p>
            <p className="truncate text-xs text-text-muted">Not signed in</p>
          </div>
        </div>
        <Link
          to="/login"
          onClick={onNavigate}
          className="mt-3 flex w-full items-center justify-center gap-1.5 rounded-lg border border-border-strong bg-surface-elevated px-3 py-1.5 text-xs font-medium text-text-primary transition-colors hover:bg-surface-hover focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-purple/60"
        >
          <LogIn className="h-3.5 w-3.5" />
          Sign In
        </Link>
      </div>
    )
  }

  return (
    <div className="rounded-xl border border-border bg-bg-base/70 p-3">
      <div className="flex items-center gap-3">
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-accent-purple/40 bg-gradient-to-br from-accent-purple/25 to-accent-blue/25 text-xs font-semibold text-purple-200">
          {getInitials(user)}
        </div>
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-medium text-text-primary">
            {user.fullName || user.username}
          </p>
          <p className="truncate text-xs text-text-muted">@{user.username}</p>
        </div>
      </div>

      <button
        type="button"
        onClick={handleLogout}
        disabled={isLoggingOut}
        className="mt-3 flex w-full items-center justify-center gap-1.5 rounded-lg border border-border-strong bg-surface-elevated px-3 py-1.5 text-xs font-medium text-text-primary transition-colors hover:border-rose-500/40 hover:bg-rose-500/10 hover:text-rose-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-purple/60 disabled:opacity-60"
      >
        <LogOut className="h-3.5 w-3.5" />
        {isLoggingOut ? 'Signing out...' : 'Sign Out'}
      </button>
    </div>
  )
}

export default UserProfileArea
