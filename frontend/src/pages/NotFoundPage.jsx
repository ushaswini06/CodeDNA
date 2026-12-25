import { Compass } from 'lucide-react'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'

function NotFoundPage() {
  return (
    <div className="mx-auto flex min-h-screen max-w-md items-center justify-center bg-bg-base px-4 py-12 text-center">
      <Card className="w-full">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl border border-border-strong bg-surface-elevated text-purple-300">
          <Compass className="h-6 w-6" />
        </div>
        <h1 className="text-2xl font-bold text-text-primary">Page not found</h1>
        <p className="mt-2 text-sm text-text-secondary">
          That route does not exist in the CodeDNA app shell.
        </p>
        <div className="mt-6 flex justify-center gap-2.5">
          <Button to="/" variant="outline" size="sm">
            Landing Page
          </Button>
          <Button to="/dashboard" size="sm">
            Dashboard
          </Button>
        </div>
      </Card>
    </div>
  )
}

export default NotFoundPage

