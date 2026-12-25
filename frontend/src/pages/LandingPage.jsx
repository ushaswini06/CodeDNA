import {
  ArrowRight,
  Brain,
  CheckCircle2,
  Code2,
  GitBranch,
  LineChart,
  MessageSquareCode,
  MinusCircle,
  ScanSearch,
  ShieldCheck,
  Sparkles,
  Target,
} from 'lucide-react'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import {
  ConfidenceIndicator,
  PatternStatusBadge,
} from '../components/ui/ConfidenceBadge'
import DemoBanner from '../components/ui/DemoBanner'
import { PLATFORM_COMPARISON } from '../data/demoPreviewData'

const LEARNING_LOOP = [
  {
    step: '01',
    icon: Code2,
    title: 'Attempt & Evaluate',
    description:
      'Write code in Monaco Editor and evaluate safely inside Judge0 with full attempt history.',
    accent: 'text-blue-300 border-accent-blue/30 bg-accent-blue/10',
  },
  {
    step: '02',
    icon: ScanSearch,
    title: 'Detect Recurring Bugs',
    description:
      'Mistake Detective classifies failures and checks whether the bug repeats across distinct questions.',
    accent: 'text-purple-300 border-accent-purple/30 bg-accent-purple/10',
  },
  {
    step: '03',
    icon: Target,
    title: 'Counterexample Challenge',
    description:
      'Debug minimal failing inputs verified against real execution to fix the root mental model.',
    accent: 'text-amber-300 border-warning/30 bg-warning/10',
  },
  {
    step: '04',
    icon: CheckCircle2,
    title: 'Verified Mastery',
    description:
      'Only relevant, distinct clean solves move a confirmed pattern toward Improving and Mastered.',
    accent: 'text-green-300 border-success/30 bg-success/10',
  },
]

const SAMPLE_CROSS_QUESTION_BUGS = [
  {
    question: 'Valid Palindrome II',
    topic: 'Two Pointers',
    verdict: 'WRONG_ANSWER',
    snippet: 'while (left <= right)',
  },
  {
    question: 'Container With Most Water',
    topic: 'Two Pointers',
    verdict: 'RUNTIME_ERROR',
    snippet: 'if (right - left >= 0) right--',
  },
  {
    question: '3Sum',
    topic: 'Two Pointers',
    verdict: 'WRONG_ANSWER',
    snippet: 'while (nums[l] === nums[l - 1]) l++',
  },
]

const HIGHLIGHTS = [
  {
    icon: Brain,
    title: 'Adaptive Mistake-to-Mastery',
    description:
      'Connects coding attempts, mistake patterns, and targeted practice into one measurable loop.',
  },
  {
    icon: Code2,
    title: 'Isolated Coding Workspace',
    description:
      'Monaco-powered editor built for sandboxed Judge0 execution and progressive hints.',
  },
  {
    icon: GitBranch,
    title: 'Counterexample Challenges',
    description:
      'Small failing test inputs designed to sharpen your edge-case debugging intuition.',
  },
  {
    icon: MessageSquareCode,
    title: 'Reverse AI Interviewer',
    description:
      'Interactive mock interviews focused on explaining trade-offs, complexity, and reasoning.',
  },
  {
    icon: LineChart,
    title: 'Problem-Solving DNA',
    description:
      'Evidence-backed view of topic accuracy, debugging habits, and improvement over time.',
  },
  {
    icon: ShieldCheck,
    title: 'Honest Confidence Gates',
    description:
      'One slip never defines your ability — patterns confirm only with multi-attempt evidence.',
  },
]

function LandingPage() {
  return (
    <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 sm:py-20 lg:px-8">
      {/* 1. Hero Section (headline preserved) */}
      <section className="relative mx-auto max-w-3xl text-center">
        <div
          className="pointer-events-none absolute -top-20 left-1/2 -z-10 h-72 w-72 -translate-x-1/2 rounded-full bg-accent-purple/20 blur-3xl"
          aria-hidden="true"
        />
        <div
          className="pointer-events-none absolute top-10 right-1/4 -z-10 h-48 w-48 rounded-full bg-accent-blue/15 blur-3xl"
          aria-hidden="true"
        />
        <Badge tone="purple" className="mb-5">
          <Sparkles className="h-3 w-3" />
          AI-Powered Adaptive Coding Intelligence
        </Badge>
        <h1 className="text-4xl font-bold tracking-tight text-text-primary sm:text-5xl lg:text-6xl">
          Understand <span className="codedna-gradient-text">how</span> you
          solve coding problems
        </h1>
        <p className="mx-auto mt-5 max-w-2xl text-base leading-relaxed text-text-secondary sm:text-lg">
          Most platforms stop at &ldquo;Wrong Answer.&rdquo; CodeDNA tracks
          recurring misconceptions across multiple attempts, builds your
          Problem-Solving DNA, and guides targeted mastery.
        </p>

        <div className="mt-8 flex flex-col items-center justify-center gap-3 sm:flex-row">
          <Button to="/dashboard" size="lg">
            Open Student Dashboard
            <ArrowRight className="h-4 w-4" />
          </Button>
          <Button to="/practice" variant="secondary" size="lg">
            Explore DSA Practice
          </Button>
          <Button to="/workspace/two-sum" variant="outline" size="lg">
            Preview Workspace
          </Button>
        </div>
      </section>

      {/* 2. Prominent AI Blind-Spot Detector Showcase */}
      <section className="mt-20 sm:mt-24">
        <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <Badge tone="purple" className="mb-2.5">
              <ScanSearch className="h-3 w-3" />
              Signature Feature · AI Blind-Spot Detector
            </Badge>
            <h2 className="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
              Spot recurring misconceptions across different questions
            </h2>
            <p className="mt-2 max-w-2xl text-sm leading-relaxed text-text-secondary">
              Instead of guessing from a single submission, CodeDNA connects
              similar bugs across distinct problems before calling something a
              weakness.
            </p>
          </div>
          <Button to="/dashboard" variant="outline" size="sm">
            See full panel
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
        </div>

        <DemoBanner
          className="mb-4"
          message="The detector card below is an illustrative UI preview showing how multi-attempt evidence will appear once connected to the backend and Gemini AI service."
        />

        <div className="codedna-card overflow-hidden border-accent-purple/30 bg-gradient-to-br from-surface via-surface to-accent-purple/[0.07] p-5 shadow-glow-purple sm:p-7">
          <div className="grid gap-6 lg:grid-cols-12 lg:items-center">
            {/* Left: Cross-question evidence */}
            <div className="space-y-3 lg:col-span-7">
              <div className="flex flex-wrap items-center justify-between gap-2 pb-1">
                <span className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                  Sample Evidence Across 3 Distinct Questions
                </span>
                <span className="rounded-md border border-border bg-bg-base px-2 py-0.5 font-mono text-[10px] text-purple-300">
                  OFF_BY_ONE
                </span>
              </div>

              {SAMPLE_CROSS_QUESTION_BUGS.map((item, idx) => (
                <div
                  key={item.question}
                  className="flex flex-col gap-2 rounded-xl border border-border bg-bg-base/80 p-3.5 transition-colors hover:border-border-strong sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex items-start gap-3">
                    <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full border border-accent-purple/30 bg-accent-purple/10 font-mono text-[11px] font-semibold text-purple-300">
                      {idx + 1}
                    </span>
                    <div>
                      <p className="text-sm font-semibold text-text-primary">
                        {item.question}
                      </p>
                      <p className="text-xs text-text-muted">{item.topic}</p>
                    </div>
                  </div>
                  <div className="flex flex-wrap items-center gap-2 sm:flex-col sm:items-end sm:gap-1">
                    <code className="rounded border border-border-strong bg-surface px-2 py-0.5 font-mono text-[11px] text-blue-300">
                      {item.snippet}
                    </code>
                    <span className="font-mono text-[10px] text-text-muted">
                      {item.verdict}
                    </span>
                  </div>
                </div>
              ))}
            </div>

            {/* Right: Synthesized pattern readout */}
            <div className="rounded-xl border border-accent-purple/30 bg-bg-base/80 p-5 lg:col-span-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <PatternStatusBadge status="CONFIRMED_PATTERN" />
                <ConfidenceIndicator level="HIGH" />
              </div>

              <h3 className="mt-3 text-lg font-bold text-text-primary">
                Loop Boundary Off-by-One
              </h3>
              <p className="mt-1.5 text-xs leading-relaxed text-text-secondary">
                Repeated across <strong className="text-text-primary">3 distinct Two Pointers</strong>{' '}
                questions. One isolated slip would stay{' '}
                <code className="text-text-primary">OBSERVED</code> — repeated
                evidence unlocks a targeted counterexample and practice drill.
              </p>

              <div className="mt-4 grid grid-cols-2 gap-2.5 text-center">
                <div className="rounded-lg border border-border bg-surface p-2.5">
                  <p className="font-mono text-lg font-bold text-purple-300">
                    3 / 3
                  </p>
                  <p className="text-[11px] text-text-muted">
                    Distinct questions
                  </p>
                </div>
                <div className="rounded-lg border border-border bg-surface p-2.5">
                  <p className="font-mono text-lg font-bold text-blue-300">
                    Verified
                  </p>
                  <p className="text-[11px] text-text-muted">
                    Judge0 counterexample
                  </p>
                </div>
              </div>

              <Button to="/dashboard" className="mt-5 w-full">
                Inspect Sample Blind-Spot Panel
                <ArrowRight className="h-4 w-4" />
              </Button>
            </div>
          </div>
        </div>
      </section>

      {/* 3. Visual Mistake Detection → Mastery Process */}
      <section className="mt-20 sm:mt-24">
        <div className="mb-8 text-center">
          <Badge tone="blue" className="mb-3">
            Adaptive Mistake-to-Mastery Engine
          </Badge>
          <h2 className="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
            From failed attempt to verified mastery
          </h2>
          <p className="mx-auto mt-2 max-w-xl text-sm text-text-secondary">
            Every step builds concrete evidence so recommendations stay fair,
            explainable, and focused on your real weak spots.
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {LEARNING_LOOP.map(({ step, icon: Icon, title, description, accent }) => (
            <Card key={step} hover className="flex flex-col">
              <div className="mb-4 flex items-center justify-between">
                <span
                  className={`flex h-10 w-10 items-center justify-center rounded-lg border ${accent}`}
                >
                  <Icon className="h-5 w-5" />
                </span>
                <span className="font-mono text-xs font-semibold text-text-muted">
                  STEP {step}
                </span>
              </div>
              <h3 className="text-base font-semibold text-text-primary">
                {title}
              </h3>
              <p className="mt-2 text-xs leading-relaxed text-text-secondary">
                {description}
              </p>
            </Card>
          ))}
        </div>
      </section>

      {/* 4. CodeDNA vs. Conventional Platforms */}
      <section className="mt-20 sm:mt-24">
        <div className="mb-8 text-center">
          <Badge tone="neutral" className="mb-3">
            Why CodeDNA
          </Badge>
          <h2 className="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
            How CodeDNA differs from conventional practice platforms
          </h2>
        </div>

        <div className="codedna-card overflow-hidden p-0">
          <div className="hidden grid-cols-12 border-b border-border bg-surface-elevated/70 px-6 py-3.5 text-xs font-semibold uppercase tracking-wider text-text-muted md:grid">
            <div className="col-span-3">Dimension</div>
            <div className="col-span-4">Conventional Platforms</div>
            <div className="col-span-5 text-purple-300">CodeDNA Approach</div>
          </div>

          <div className="divide-y divide-border">
            {PLATFORM_COMPARISON.map((row) => (
              <div
                key={row.aspect}
                className="grid gap-3 px-5 py-4 transition-colors hover:bg-surface-elevated/40 md:grid-cols-12 md:items-center md:gap-4 md:px-6"
              >
                <div className="text-sm font-semibold text-text-primary md:col-span-3">
                  {row.aspect}
                </div>
                <div className="flex items-start gap-2 text-xs leading-relaxed text-text-muted md:col-span-4">
                  <MinusCircle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-text-muted/70" />
                  <span>{row.conventional}</span>
                </div>
                <div className="flex items-start gap-2 text-xs leading-relaxed text-text-primary md:col-span-5">
                  <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-purple-300" />
                  <span>{row.codedna}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* 5. Compact Core Platform Modules Grid */}
      <section className="mt-20 sm:mt-24">
        <div className="mb-8 text-center">
          <h2 className="text-xl font-semibold text-text-primary sm:text-2xl">
            Built for complete interview preparation
          </h2>
          <p className="mt-1.5 text-sm text-text-secondary">
            Frontend shell preview ready — Spring Boot, PostgreSQL, Judge0, and
            Gemini connect next.
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {HIGHLIGHTS.map(({ icon: Icon, title, description }) => (
            <Card key={title} hover>
              <div className="mb-3.5 flex h-9 w-9 items-center justify-center rounded-lg border border-accent-blue/30 bg-gradient-to-br from-accent-purple/15 to-accent-blue/15 text-blue-300">
                <Icon className="h-4 w-4" />
              </div>
              <h3 className="text-sm font-semibold text-text-primary">
                {title}
              </h3>
              <p className="mt-1.5 text-xs leading-relaxed text-text-secondary">
                {description}
              </p>
            </Card>
          ))}
        </div>
      </section>
    </div>
  )
}

export default LandingPage
