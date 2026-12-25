import { ArrowLeft, Code2, Play, Sparkles, Terminal } from 'lucide-react'
import { useParams } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import PageContainer from '../components/ui/PageContainer'

function WorkspacePage() {
  const { questionId } = useParams()

  return (
    <PageContainer
      wide
      badge={<Badge tone="purple">Placeholder Page</Badge>}
      title={`Coding Workspace`}
      description={
        <>
          Route parameter{' '}
          <code className="rounded border border-border bg-surface-elevated px-1.5 py-0.5 text-xs text-purple-300">
            questionId: {questionId}
          </code>{' '}
          is wired up. Problem data, Monaco Editor, Judge0 execution, and AI
          hints connect in upcoming phases.
        </>
      }
      actions={
        <>
          <Button to="/practice" variant="outline" size="sm">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Practice
          </Button>
          <Button variant="secondary" size="sm" disabled>
            <Play className="h-3.5 w-3.5" />
            Run Code
          </Button>
          <Button size="sm" disabled>
            Submit
          </Button>
        </>
      }
    >
      <div className="grid gap-4 lg:grid-cols-12">
        {/* Problem description panel placeholder */}
        <Card className="flex flex-col lg:col-span-5">
          <div className="mb-3 flex items-center justify-between border-b border-border pb-3">
            <h2 className="text-sm font-semibold text-text-primary">
              Problem Statement
            </h2>
            <Badge tone="neutral">Not loaded</Badge>
          </div>
          <div className="flex flex-1 flex-col items-center justify-center rounded-lg border border-dashed border-border-strong bg-bg-base/50 p-6 text-center">
            <p className="text-sm font-medium text-text-primary">
              Ready for problem details
            </p>
            <p className="mt-1.5 max-w-sm text-xs leading-relaxed text-text-muted">
              Description, constraints, and sample test cases for{' '}
              <code className="text-text-secondary">{questionId}</code> will
              load from{' '}
              <code className="text-text-secondary">
                GET /api/v1/questions/{'{slug}'}
              </code>
              .
            </p>
          </div>
          <div className="mt-4 flex items-center gap-2 rounded-lg border border-border bg-bg-base/60 px-3 py-2 text-xs text-text-muted">
            <Sparkles className="h-3.5 w-3.5 shrink-0 text-purple-300" />
            <span>AI Hint Drawer connects in Phase 3 (no fake hints).</span>
          </div>
        </Card>

        {/* Editor & output panel placeholders */}
        <div className="flex flex-col gap-4 lg:col-span-7">
          <Card className="flex min-h-80 flex-col">
            <div className="mb-3 flex items-center justify-between border-b border-border pb-3">
              <div className="flex items-center gap-2">
                <Code2 className="h-4 w-4 text-blue-300" />
                <h2 className="text-sm font-semibold text-text-primary">
                  Editor Area
                </h2>
              </div>
              <span className="rounded-md border border-border bg-bg-base px-2 py-0.5 font-mono text-[11px] text-text-muted">
                Monaco Editor installed
              </span>
            </div>
            <div className="flex flex-1 flex-col items-center justify-center rounded-lg border border-dashed border-border-strong bg-bg-base/60 p-6 text-center">
              <p className="text-sm font-medium text-text-primary">
                Monaco Editor mounts here next
              </p>
              <p className="mt-1.5 max-w-md text-xs leading-relaxed text-text-muted">
                <code className="text-text-secondary">
                  @monaco-editor/react
                </code>{' '}
                is already installed and audited cleanly.
              </p>
            </div>
          </Card>

          <Card>
            <div className="mb-3 flex items-center gap-2 border-b border-border pb-3">
              <Terminal className="h-4 w-4 text-text-muted" />
              <h2 className="text-sm font-semibold text-text-primary">
                Test Output Console
              </h2>
            </div>
            <p className="font-mono text-xs text-text-muted">
              &gt; Judge0 sandbox execution not connected yet.
            </p>
          </Card>
        </div>
      </div>
    </PageContainer>
  )
}

export default WorkspacePage

