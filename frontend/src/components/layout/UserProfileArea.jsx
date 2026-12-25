import { LogIn, User } from 'lucide-react'
import { Link } from 'react-router-dom'

function UserProfileArea({ compact = false, onNavigate }) {
  if (compact) {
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
          Guest
        </span>
        <LogIn className="hidden h-3.5 w-3.5 text-text-muted sm:inline" />
      </Link>
    )
  }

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

export default UserProfileArea

