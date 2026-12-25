function Card({ children, className = '', hover = false, ...props }) {
  const classes = [
    'codedna-card p-5 sm:p-6',
    hover
      ? 'transition-colors hover:border-border-strong hover:bg-surface-elevated'
      : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <div className={classes} {...props}>
      {children}
    </div>
  )
}

export default Card

