import { Link } from 'react-router-dom'

const VARIANT_CLASSES = {
  primary:
    'codedna-gradient-btn shadow-glow-purple focus-visible:ring-accent-purple/60',
  secondary:
    'border border-border-strong bg-surface-elevated text-text-primary hover:bg-surface-hover focus-visible:ring-accent-blue/50',
  outline:
    'border border-border bg-transparent text-text-secondary hover:border-border-strong hover:bg-surface-elevated hover:text-text-primary focus-visible:ring-accent-blue/50',
  ghost:
    'bg-transparent text-text-secondary hover:bg-surface-elevated hover:text-text-primary focus-visible:ring-accent-blue/50',
}

const SIZE_CLASSES = {
  sm: 'h-8 px-3 text-xs gap-1.5',
  md: 'h-10 px-4 text-sm gap-2',
  lg: 'h-11 px-6 text-sm gap-2',
}

function Button({
  children,
  variant = 'primary',
  size = 'md',
  to,
  className = '',
  type = 'button',
  ...props
}) {
  const classes = [
    'inline-flex shrink-0 items-center justify-center rounded-lg font-medium transition-colors',
    'focus-visible:outline-none focus-visible:ring-2 disabled:pointer-events-none disabled:opacity-50',
    VARIANT_CLASSES[variant] ?? VARIANT_CLASSES.primary,
    SIZE_CLASSES[size] ?? SIZE_CLASSES.md,
    className,
  ]
    .filter(Boolean)
    .join(' ')

  if (to) {
    return (
      <Link to={to} className={classes} {...props}>
        {children}
      </Link>
    )
  }

  return (
    <button type={type} className={classes} {...props}>
      {children}
    </button>
  )
}

export default Button

