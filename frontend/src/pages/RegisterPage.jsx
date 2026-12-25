import { Info, UserPlus } from 'lucide-react'
import { Link } from 'react-router-dom'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'

function RegisterPage() {
  return (
    <div className="mx-auto flex min-h-[calc(100vh-10rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full shadow-glow-blue">
        <div className="mb-6 text-center">
          <Badge tone="purple" className="mb-3">
            <UserPlus className="h-3 w-3" />
            Placeholder View
          </Badge>
          <h1 className="text-2xl font-bold tracking-tight text-text-primary">
            Create your account
          </h1>
          <p className="mt-1.5 text-sm text-text-secondary">
            Registration form shell prepared for backend user creation APIs.
          </p>
        </div>

        <div className="mb-5 flex items-start gap-2.5 rounded-lg border border-border-strong bg-bg-base/70 p-3 text-xs leading-relaxed text-text-secondary">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-purple-300" />
          <p>
            No account data is saved yet. This screen connects to{' '}
            <code className="text-text-primary">POST /api/v1/auth/register</code>{' '}
            in a later phase.
          </p>
        </div>

        <form className="space-y-4" onSubmit={(e) => e.preventDefault()}>
          <div>
            <label
              htmlFor="register-name"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Full name
            </label>
            <input
              id="register-name"
              type="text"
              disabled
              placeholder="Your name"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <div>
            <label
              htmlFor="register-username"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Username
            </label>
            <input
              id="register-username"
              type="text"
              disabled
              placeholder="developer_handle"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <div>
            <label
              htmlFor="register-email"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Email address
            </label>
            <input
              id="register-email"
              type="email"
              disabled
              placeholder="you@example.com"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <div>
            <label
              htmlFor="register-password"
              className="mb-1.5 block text-xs font-medium text-text-secondary"
            >
              Password
            </label>
            <input
              id="register-password"
              type="password"
              disabled
              placeholder="••••••••"
              className="h-10 w-full rounded-lg border border-border bg-bg-base px-3 text-sm text-text-primary placeholder:text-text-muted disabled:cursor-not-allowed disabled:opacity-60"
            />
          </div>

          <Button type="button" disabled className="w-full">
            Create Account (Coming Soon)
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-between border-t border-border pt-4 text-xs text-text-muted">
          <span>Already have an account?</span>
          <Link
            to="/login"
            className="font-medium text-blue-300 hover:underline"
          >
            Sign in
          </Link>
        </div>
      </Card>
    </div>
  )
}

export default RegisterPage

