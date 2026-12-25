function PageContainer({
  title,
  description,
  actions,
  badge,
  children,
  wide = false,
  className = '',
}) {
  return (
    <div
      className={`mx-auto w-full px-4 py-6 sm:px-6 lg:px-8 ${wide ? 'max-w-[1600px]' : 'max-w-6xl'} ${className}`}
    >
      {(title || description || actions || badge) && (
        <div className="mb-6 flex flex-col gap-4 border-b border-border pb-5 sm:flex-row sm:items-end sm:justify-between">
          <div className="min-w-0">
            {badge && <div className="mb-2">{badge}</div>}
            {title && (
              <h1 className="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
                {title}
              </h1>
            )}
            {description && (
              <p className="mt-1.5 max-w-2xl text-sm leading-relaxed text-text-secondary">
                {description}
              </p>
            )}
          </div>
          {actions && (
            <div className="flex shrink-0 flex-wrap items-center gap-2.5">
              {actions}
            </div>
          )}
        </div>
      )}
      {children}
    </div>
  )
}

export default PageContainer

