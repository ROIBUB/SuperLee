import { LogOut, Menu, Moon, PanelLeftClose, PanelLeftOpen, Sun } from 'lucide-react';
import { Dialog } from 'radix-ui';
import { useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router';
import { useAuth, useUser } from '@/auth/context';
import { Logo, LogoMark } from '@/components/Logo';
import { Tooltip } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { cn, roleName } from '@/lib/utils';
import { useTheme } from '@/theme/theme';
import { visibleNavigation } from './navigation';
import { Notifications } from './Notifications';
import { PageBoundary } from './PageBoundary';

function Sidebar({ collapsed, onNavigate }: { collapsed: boolean; onNavigate?: () => void }) {
  const { may, signOut } = useAuth();
  const user = useUser();
  const { pathname } = useLocation();
  return (
    <div className="flex h-full flex-col bg-nav text-nav-ink">
      <div className={cn('flex h-16 shrink-0 items-center px-4', collapsed && 'justify-center px-0')}>
        {collapsed ? <LogoMark /> : <Logo />}
      </div>
      <nav aria-label="Main" className="flex-1 space-y-4 overflow-y-auto px-2 pb-4">
        {visibleNavigation(may).map((group) => {
          const Icon = group.icon;
          if (collapsed) {
            const active = group.items.some((item) => (item.to === '/' ? pathname === '/' : pathname.startsWith(item.to)));
            return (
              <Tooltip key={group.label} label={group.label}>
                <NavLink to={group.items[0].to} aria-label={group.label}
                  className={cn('flex justify-center rounded-lg py-2.5 hover:bg-nav-active', active && 'bg-nav-active')}>
                  <Icon className="size-5" />
                </NavLink>
              </Tooltip>
            );
          }
          return (
            <div key={group.label}>
              <p className="flex items-center gap-2 px-2 pb-1 text-xs font-bold tracking-wider text-nav-muted uppercase">
                <Icon className="size-4" aria-hidden /> {group.label}
              </p>
              {group.items.map((item) => (
                <NavLink key={item.to} to={item.to} end={item.to === '/' || item.to === '/orders'} onClick={onNavigate}
                  className={({ isActive }) => cn('block rounded-lg py-1.5 pr-2 pl-8 text-sm hover:bg-nav-active', isActive && 'bg-nav-active font-semibold')}>
                  {item.label}
                </NavLink>
              ))}
            </div>
          );
        })}
      </nav>
      <div className={cn('flex items-center gap-2 border-t border-nav-active p-3', collapsed && 'flex-col')}>
        {!collapsed && (
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold">{user.fullName}</p>
            <p className="truncate text-xs text-nav-muted">
              {user.roles.map(roleName).join(', ')} · {user.branchCity}
            </p>
          </div>
        )}
        <Tooltip label="Sign out">
          <button type="button" onClick={signOut} aria-label="Sign out" className="rounded-lg p-2 hover:bg-nav-active">
            <LogOut className="size-4" />
          </button>
        </Tooltip>
      </div>
    </div>
  );
}

export function AppShell() {
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem('superlee-sidebar') === 'collapsed');
  const [mobileOpen, setMobileOpen] = useState(false);
  const { dark, setTheme } = useTheme();
  const user = useUser();
  const { pathname } = useLocation();

  const toggle = () => {
    localStorage.setItem('superlee-sidebar', collapsed ? 'open' : 'collapsed');
    setCollapsed(!collapsed);
  };

  return (
    <div className="flex min-h-screen">
      <a href="#content" className="sr-only focus:not-sr-only focus:absolute focus:z-60 focus:bg-surface focus:p-2">
        Skip to content
      </a>
      <aside className={cn('sticky top-0 hidden h-screen shrink-0 lg:block', collapsed ? 'w-16' : 'w-60')}>
        <Sidebar collapsed={collapsed} />
      </aside>

      <Dialog.Root open={mobileOpen} onOpenChange={setMobileOpen}>
        <Dialog.Portal>
          <Dialog.Overlay className="fixed inset-0 z-40 bg-black/45 lg:hidden" />
          <Dialog.Content aria-describedby={undefined} className="fixed inset-y-0 left-0 z-50 w-64 lg:hidden">
            <Dialog.Title className="sr-only">Navigation</Dialog.Title>
            <Sidebar collapsed={false} onNavigate={() => setMobileOpen(false)} />
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-14 items-center gap-2 border-b border-line bg-bg/95 px-3 backdrop-blur sm:px-6">
          <Button variant="ghost" size="icon" className="lg:hidden" aria-label="Open navigation" onClick={() => setMobileOpen(true)}>
            <Menu />
          </Button>
          <Button variant="ghost" size="icon" className="hidden lg:inline-flex" aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'} onClick={toggle}>
            {collapsed ? <PanelLeftOpen /> : <PanelLeftClose />}
          </Button>
          {user.demo && <span className="rounded-full bg-sage px-2 py-0.5 text-xs font-semibold">Demo</span>}
          <span className="flex-1" />
          <Button variant="ghost" size="icon" aria-label={dark ? 'Use light theme' : 'Use dark theme'} onClick={() => setTheme(dark ? 'light' : 'dark')}>
            {dark ? <Sun /> : <Moon />}
          </Button>
          <Notifications />
        </header>
        <main id="content" className="mx-auto w-full max-w-7xl flex-1 p-3 sm:p-6">
          <PageBoundary key={pathname}>
            <Outlet />
          </PageBoundary>
        </main>
      </div>
    </div>
  );
}
