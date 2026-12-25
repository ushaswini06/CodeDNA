import { Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import Button from '../ui/Button'
import Logo from '../ui/Logo'

function PublicLayout() {
  const { isAuthenticated, logout } = useAuth()
  const navigate = useNavigate()

  async function handleSignOut() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen flex-col bg-bg-base text-text-primary">
      <header className="sticky top-0 z-20 border-b border-border bg-bg-base/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
          <Logo to="/" showTag />

          <nav
            aria-label="Primary"
            className="hidden items-center gap-6 text-sm text-text-secondary md:flex"
          >
            <Button to="/dashboard" variant="ghost" size="sm">
              Dashboard
            </Button>
            <Button to="/practice" variant="ghost" size="sm">
              DSA Practice
            </Button>
            <Button to="/workspace/two-sum" variant="ghost" size="sm">
              Workspace
            </Button>
          </nav>

          <div className="flex items-center gap-2">
            {isAuthenticated ? (
              <>
                <Button to="/dashboard" variant="primary" size="sm">
                  Dashboard
                </Button>
                <Button onClick={handleSignOut} variant="outline" size="sm">
                  Sign Out
                </Button>
              </>
            ) : (
              <>
                <Button to="/login" variant="outline" size="sm">
                  Sign In
                </Button>
                <Button to="/register" variant="primary" size="sm">
                  Get Started
                </Button>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="border-t border-border bg-surface/50">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-2 px-4 py-5 text-xs text-text-muted sm:flex-row sm:px-6 lg:px-8">
          <p>CodeDNA — AI-Powered Adaptive Coding Interview Platform</p>
          <p className="font-mono">Phase 2 · Live API Integration</p>
        </div>
      </footer>
    </div>
  )
}

export default PublicLayout

