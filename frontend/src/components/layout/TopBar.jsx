import { Menu } from 'lucide-react'
import { useLocation } from 'react-router-dom'
import Badge from '../ui/Badge'
import UserProfileArea from './UserProfileArea'

function getPageLabel(pathname) {
  if (pathname.startsWith('/dashboard')) return 'Student Dashboard'
  if (pathname.startsWith('/practice')) return 'DSA Practice'
  if (pathname.startsWith('/workspace/')) return 'Coding Workspace'
  return 'CodeDNA'
}

function TopBar({ onOpenMenu }) {
  const { pathname } = useLocation()
  const pageLabel = getPageLabel(pathname)

  return (
    <header className="sticky top-0 z-20 flex h-16 shrink-0 items-center justify-between gap-4 border-b border-border bg-bg-base/85 px-4 backdrop-blur-md sm:px-6 lg:px-8">
      <div className="flex min-w-0 items-center gap-3">
        <button
          type="button"
          onClick={onOpenMenu}
          className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-border bg-surface text-text-secondary transition-colors hover:border-border-strong hover:text-text-primary lg:hidden"
          aria-label="Open navigation menu"
        >
          <Menu className="h-4 w-4" />
        </button>

        <div className="flex min-w-0 items-center gap-2.5">
          <span className="truncate text-sm font-semibold text-text-primary">
            {pageLabel}
          </span>
          <Badge tone="purple" className="hidden sm:inline-flex">
            UI Shell
          </Badge>
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-3">
        <span className="hidden rounded-md border border-border bg-surface px-2.5 py-1 font-mono text-[11px] text-text-muted md:inline-flex">
          Backend disconnected
        </span>
        <UserProfileArea compact />
      </div>
    </header>
  )
}

export default TopBar

