import {
  Code2,
  Home,
  LayoutDashboard,
  ListChecks,
  UserPlus,
  X,
} from 'lucide-react'
import Logo from '../ui/Logo'
import SidebarNavItem from './SidebarNavItem'
import UserProfileArea from './UserProfileArea'

const MAIN_NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/practice', label: 'DSA Practice', icon: ListChecks },
  {
    to: '/workspace/two-sum',
    label: 'Coding Workspace',
    icon: Code2,
  },
]

const SECONDARY_NAV_ITEMS = [
  { to: '/', label: 'Landing Page', icon: Home, end: true },
  { to: '/register', label: 'Create Account', icon: UserPlus },
]

function SidebarContent({ onNavigate, onClose }) {
  return (
    <div className="flex h-full flex-col bg-surface">
      {/* Brand header */}
      <div className="flex h-16 shrink-0 items-center justify-between border-b border-border px-4">
        <Logo to="/" size="sm" showTag />
        {onClose && (
          <button
            type="button"
            onClick={onClose}
            className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-text-secondary hover:bg-surface-elevated hover:text-text-primary lg:hidden"
            aria-label="Close navigation menu"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Navigation groups */}
      <nav
        aria-label="Main navigation"
        className="flex-1 space-y-6 overflow-y-auto px-3 py-4"
      >
        <div>
          <p className="mb-2 px-3 text-[11px] font-semibold uppercase tracking-wider text-text-muted">
            Platform
          </p>
          <div className="space-y-1">
            {MAIN_NAV_ITEMS.map((item) => (
              <SidebarNavItem
                key={item.to}
                {...item}
                onClick={onNavigate}
              />
            ))}
          </div>
        </div>

        <div>
          <p className="mb-2 px-3 text-[11px] font-semibold uppercase tracking-wider text-text-muted">
            Navigation
          </p>
          <div className="space-y-1">
            {SECONDARY_NAV_ITEMS.map((item) => (
              <SidebarNavItem
                key={item.to}
                {...item}
                onClick={onNavigate}
              />
            ))}
          </div>
        </div>

        <div className="rounded-xl border border-dashed border-border-strong bg-bg-base/50 p-3">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-purple-300">
            Coming Next
          </p>
          <p className="mt-1 text-xs leading-relaxed text-text-muted">
            Problem-Solving DNA, Counterexamples, Reverse Interviewer, Roadmap,
            and Analytics connect in later phases.
          </p>
        </div>
      </nav>

      {/* Bottom user profile area */}
      <div className="shrink-0 border-t border-border p-3">
        <UserProfileArea onNavigate={onNavigate} />
      </div>
    </div>
  )
}

function Sidebar({ isOpen, onClose }) {
  return (
    <>
      {/* Desktop fixed sidebar */}
      <aside className="hidden lg:fixed lg:inset-y-0 lg:left-0 lg:z-30 lg:flex lg:w-64 lg:flex-col lg:border-r lg:border-border">
        <SidebarContent />
      </aside>

      {/* Mobile slide-over drawer */}
      {isOpen && (
        <div
          className="fixed inset-0 z-40 lg:hidden"
          role="dialog"
          aria-modal="true"
          aria-label="Mobile navigation"
        >
          <div
            className="fixed inset-0 bg-black/70 backdrop-blur-xs"
            onClick={onClose}
            aria-hidden="true"
          />
          <aside className="fixed inset-y-0 left-0 z-50 flex w-72 max-w-[85vw] flex-col border-r border-border shadow-2xl">
            <SidebarContent onNavigate={onClose} onClose={onClose} />
          </aside>
        </div>
      )}
    </>
  )
}

export default Sidebar

