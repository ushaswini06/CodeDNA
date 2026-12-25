import { Code2 } from 'lucide-react'
import { Link } from 'react-router-dom'

function Logo({ to = '/', size = 'md', showTag = false }) {
  const iconBox = size === 'sm' ? 'h-8 w-8 rounded-lg' : 'h-9 w-9 rounded-xl'
  const iconSize = size === 'sm' ? 'h-4 w-4' : 'h-5 w-5'
  const textSize = size === 'sm' ? 'text-base' : 'text-lg'

  return (
    <Link
      to={to}
      className="inline-flex items-center gap-2.5 rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent-purple/60"
    >
      <span
        className={`flex shrink-0 items-center justify-center border border-accent-purple/30 bg-gradient-to-br from-accent-purple/20 to-accent-blue/20 text-purple-300 ${iconBox}`}
      >
        <Code2 className={iconSize} />
      </span>
      <span className="flex flex-col leading-none">
        <span className={`font-bold tracking-tight ${textSize}`}>
          <span className="codedna-gradient-text">CodeDNA</span>
        </span>
        {showTag && (
          <span className="mt-0.5 text-[10px] font-medium uppercase tracking-widest text-text-muted">
            Adaptive Prep
          </span>
        )}
      </span>
    </Link>
  )
}

export default Logo

