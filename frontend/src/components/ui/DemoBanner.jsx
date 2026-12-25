import { FlaskConical } from 'lucide-react'

function DemoBanner({ message, className = '' }) {
  return (
    <div
      className={`flex items-start gap-3 rounded-xl border border-amber-500/25 bg-amber-500/8 px-4 py-3 text-xs leading-relaxed text-amber-200/90 sm:items-center ${className}`}
      role="note"
    >
      <FlaskConical className="mt-0.5 h-4 w-4 shrink-0 text-amber-300 sm:mt-0" />
      <p>
        <span className="font-semibold text-amber-200">
          Sample Preview Data:
        </span>{' '}
        {message ??
          'Values shown below are illustrative UI demo data only — not real user performance or live AI analysis. Backend, Judge0, and Gemini connect in upcoming phases.'}
      </p>
    </div>
  )
}

export default DemoBanner

