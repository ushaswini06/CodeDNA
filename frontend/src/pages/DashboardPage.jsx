import {
  Activity,
  ArrowRight,
  Brain,
  Code2,
  GitCommitHorizontal,
  ListChecks,
  ScanSearch,
  ShieldCheck,
  Target,
} from 'lucide-react'
import BlindSpotCard from '../components/blindspot/BlindSpotCard'
import SolutionTimeline from '../components/blindspot/SolutionTimeline'
import DnaTopicChart from '../components/dna/DnaTopicChart'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import DemoBanner from '../components/ui/DemoBanner'
import PageContainer from '../components/ui/PageContainer'
import {
  DEMO_BLIND_SPOTS,
  DEMO_DNA_TOPICS,
  DEMO_METRICS,
  DEMO_TIMELINE,
} from '../data/demoPreviewData'

const METRIC_ICONS = [Activity, Brain, Target, ShieldCheck]
const METRIC_ACCENTS = {
  blue: 'border-accent-blue/30 bg-accent-blue/10 text-blue-300',
  purple: 'border-accent-purple/30 bg-accent-purple/10 text-purple-300',
  success: 'border-success/30 bg-success/10 text-green-300',
}

function DashboardPage() {
  return (
    <PageContainer
      wide
      badge={<Badge tone="purple">UI Preview · Sample Data</Badge>}
      title="Student Dashboard"
      description="Explore how CodeDNA presents recurring misconceptions, attempt evidence, solution evolution, and topic-wise Problem-Solving DNA."
      actions={
        <>
          <Button to="/practice" variant="secondary" size="sm">
            <ListChecks className="h-3.5 w-3.5" />
            DSA Practice
          </Button>
          <Button to="/workspace/two-sum" size="sm">
            <Code2 className="h-3.5 w-3.5" />
            Open Workspace
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </>
      }
    >
      {/* Prominent honest sample-data notice */}
      <DemoBanner className="mb-6" />

      {/* Summary KPI Row */}
      <section
        aria-label="Summary metrics"
        className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"
      >
        {DEMO_METRICS.map((metric, idx) => {
          const Icon = METRIC_ICONS[idx] ?? Activity
          const iconClass = METRIC_ACCENTS[metric.accent] ?? METRIC_ACCENTS.blue

          return (
            <Card key={metric.label} hover className="p-5">
              <div className="flex items-start justify-between gap-2">
                <span className="text-xs font-medium text-text-secondary">
                  {metric.label}
                </span>
                <span
                  className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border ${iconClass}`}
                >
                  <Icon className="h-4 w-4" />
                </span>
              </div>
              <p className="mt-3 font-mono text-2xl font-bold text-text-primary">
                {metric.value}
              </p>
              <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px]">
                <span className="text-text-muted">{metric.helper}</span>
                <span className="rounded border border-border bg-bg-base px-1.5 py-0.5 font-mono text-[10px] text-text-secondary">
                  {metric.trend}
                </span>
              </div>
            </Card>
          )
        })}
      </section>

      {/* Main Content Grid: AI Blind-Spot Detector + Right Column (DNA & Timeline) */}
      <div className="mt-6 grid gap-6 xl:grid-cols-12">
        {/* Dedicated AI Blind-Spot Detector Panel */}
        <section
          aria-label="AI Blind-Spot Detector"
          className="space-y-4 xl:col-span-7"
        >
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                <ScanSearch className="h-4 w-4" />
              </span>
              <div>
                <h2 className="text-base font-semibold text-text-primary">
                  AI Blind-Spot Detector
                </h2>
                <p className="text-xs text-text-muted">
                  Sample misconception categories ranked by multi-attempt
                  evidence
                </p>
              </div>
            </div>
            <Badge tone="neutral">Demo Preview</Badge>
          </div>

          <div className="space-y-4">
            {DEMO_BLIND_SPOTS.map((spot, idx) => (
              <BlindSpotCard
                key={spot.id}
                spot={spot}
                defaultExpanded={idx === 0}
              />
            ))}
          </div>
        </section>

        {/* Right Column: Problem-Solving DNA + Solution Evolution Timeline */}
        <div className="space-y-6 xl:col-span-5">
          {/* Problem-Solving DNA Visualization */}
          <Card>
            <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-blue/30 bg-accent-blue/10 text-blue-300">
                  <Brain className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-semibold text-text-primary">
                    Problem-Solving DNA
                  </h2>
                  <p className="text-xs text-text-muted">
                    Topic-wise learning progress (sample preview)
                  </p>
                </div>
              </div>
              <Badge tone="blue">Sample</Badge>
            </div>

            <DnaTopicChart topics={DEMO_DNA_TOPICS} />
          </Card>

          {/* Solution Evolution Timeline */}
          <Card>
            <div className="mb-4 flex items-center justify-between gap-3 border-b border-border pb-4">
              <div className="flex items-center gap-2.5">
                <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-accent-purple/30 bg-accent-purple/10 text-purple-300">
                  <GitCommitHorizontal className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-semibold text-text-primary">
                    Solution Evolution Timeline
                  </h2>
                  <p className="text-xs text-text-muted">
                    How an OFF_BY_ONE pattern moves to mastery
                  </p>
                </div>
              </div>
              <Badge tone="purple">Sample</Badge>
            </div>

            <SolutionTimeline steps={DEMO_TIMELINE} />
          </Card>
        </div>
      </div>
    </PageContainer>
  )
}

export default DashboardPage
