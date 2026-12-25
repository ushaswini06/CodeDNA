import { NavLink } from 'react-router-dom'

function SidebarNavItem({ to, label, icon: Icon, badge, onClick, end = false }) {
  return (
    <NavLink
      to={to}
      end={end}
      onClick={onClick}
      className={({ isActive }) =>
        [
          'group flex items-center justify-between gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
          'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-purple/60',
          isActive
            ? 'border border-accent-purple/30 bg-gradient-to-r from-accent-purple/15 to-accent-blue/10 text-text-primary'
            : 'border border-transparent text-text-secondary hover:bg-surface-elevated hover:text-text-primary',
        ].join(' ')
      }
    >
      {({ isActive }) => (
        <>
          <span className="flex min-w-0 items-center gap-2.5">
            {Icon && (
              <Icon
                className={`h-4 w-4 shrink-0 ${
                  isActive
                    ? 'text-purple-300'
                    : 'text-text-muted group-hover:text-text-secondary'
                }`}
              />
            )}
            <span className="truncate">{label}</span>
          </span>
          {badge && (
            <span className="shrink-0 rounded-md border border-border bg-bg-base px-1.5 py-0.5 text-[10px] font-medium uppercase tracking-wide text-text-muted">
              {badge}
            </span>
          )}
        </>
      )}
    </NavLink>
  )
}

export default SidebarNavItem

