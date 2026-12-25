import { Info, Lock } from 'lucide-react'
import { Link } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'

function LoginPage() {
  return (
    <div className="mx-auto flex min-h-[calc(100vh-10rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full shadow-glow-purple">
        <div className="mb-6 text-center">
          <Badge tone="blue" className="mb-3">
            <Lock className="h-3 w-3" />
            Placeholder View
          </Badge>
          <h1 className="text-2xl font-bold tracking-tight text-text-primary">
            Sign in to CodeDNA
          </h1>
          <p className="mt-1.5 text-sm text-text-secondary">
            Authentication UI shell ready for Spring Security + JWT integration.
          </p>
        </div>

        <div className="mb-5 flex items-start gap-2.5 rounded-lg border border-border-strong bg-bg-base/70 p-3 text-xs leading-relaxed text-text-secondary">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-blue-300" />
          <p>
            Authentication is not connected yet. Form submission is disabled so
            no fake login occurs.
          </p>
        </div>

        <form className="space-y-4" onSubmit={(e) => e.preventDefault()}>
          <div>
            <label
              htmlFor="login-email"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Email address
            </label>
            <input
              id="login-email"
              type="email"
              disabled
              placeholder="you@example.com"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <div>
            <label
              htmlFor="login-password"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Password
            </label>
            <input
              id="login-password"
              type="password"
              disabled
              placeholder="••••••••"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <Button type="button" disabled className="w-full">
            Sign In (Coming Soon)
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-between border-t border-border pt-4 text-xs text-text-muted">
          <span>New to CodeDNA?</span>
          <Link
            to="/register"
            className="font-medium text-purple-300 hover:underline"
          >
            Create an account
          </Link>
        </div>
      </Card>
    </div>
  )
}

export default LoginPage

