import { ArrowRight, Filter, ListChecks, Search } from 'lucide-react'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'

function PracticePage() {
  return (
    <PageContainer
      badge={<Badge tone="blue">Placeholder Page</Badge>}
      title="DSA Practice"
      description="Question bank layout ready to load curated and AI-generated problems from PostgreSQL via Spring Boot."
      actions={
        <Button to="/workspace/two-sum" size="sm">
          Test Workspace Route
          <ArrowRight className="h-3.5 w-3.5" />
        </Button>
      }
    >
      {/* Filter toolbar shell (disabled until backend connects) */}
      <Card className="mb-6">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-text-muted" />
            <input
              type="text"
              disabled
              placeholder="Search questions (connects to /api/v1/questions later)"
              className="h-10 w-full rounded-lg border border-border bg-bg-base pr-3 pl-9 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-70"
            />
          </div>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="md" disabled>
              <Filter className="h-4 w-4" />
              Topic
            </Button>
            <Button variant="outline" size="md" disabled>
              Difficulty
            </Button>
          </div>
        </div>
      </Card>

      {/* Honest empty state */}
      <Card>
        <div className="flex min-h-64 flex-col items-center justify-center rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-8 text-center">
          <ListChecks className="mb-3 h-8 w-8 text-blue-300/80" />
          <h2 className="text-base font-semibold text-text-primary">
            Question bank not connected yet
          </h2>
          <p className="mt-1.5 max-w-lg text-sm leading-relaxed text-text-muted">
            Once the backend exposes{' '}
            <code className="text-text-secondary">GET /api/v1/questions</code>,
            filterable DSA problems with topic tags, difficulty badges, and
            status indicators will appear here.
          </p>
          <Button to="/workspace/two-sum" variant="secondary" className="mt-5">
            Preview /workspace/two-sum
            <ArrowRight className="h-4 w-4" />
          </Button>
        </div>
      </Card>
    </PageContainer>
  )
}

export default PracticePage

