import { ChevronDown, Info, LogOut, MapPin, Menu, Moon, PanelLeftClose, PanelLeftOpen, Sun, X } from 'lucide-react';
import { Dialog } from 'radix-ui';
import { useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router';
import { useAuth, useUser } from '@/auth/context';
import { Logo, LogoMark } from '@/components/Logo';
import { Avatar } from '@/components/ui/avatar';
import { Tooltip } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { cn, roleName } from '@/lib/utils';
import { useTheme } from '@/theme/theme';
import { visibleNavigation, type NavGroup } from './navigation';
import { Notifications } from './Notifications';
import { PageBoundary } from './PageBoundary';

const isActive = (to: string, pathname: string) => (to === '/' ? pathname === '/' : pathname === to || pathname.startsWith(`${to}/`));

const readClosed = (): string[] => {
  try {
    return JSON.parse(localStorage.getItem('superlee-nav') ?? '[]') as string[];
  } catch {
    return [];
  }
};

/** The groups the user has closed stay closed. The group of the current screen is always shown. */
function Groups({ groups, onNavigate }: { groups: NavGroup[]; onNavigate?: () => void }) {
  const { pathname } = useLocation();
  const [closed, setClosed] = useState(readClosed);
  const toggle = (label: string) => {
    const next = closed.includes(label) ? closed.filter((l) => l !== label) : [...closed, label];
    localStorage.setItem('superlee-nav', JSON.stringify(next));
    setClosed(next);
  };
  return groups.map((group) => {
    const Icon = group.icon;
    const current = group.items.some((item) => isActive(item.to, pathname));
    const open = current || !closed.includes(group.label);
    return (
      <div key={group.label}>
        <button type="button" aria-expanded={open} disabled={current} onClick={() => toggle(group.label)}
          className="flex w-full items-center gap-2.5 rounded-lg px-2 py-1.5 text-xs font-bold tracking-wider text-nav-muted uppercase enabled:hover:text-nav-ink disabled:cursor-default">
          <Icon className="size-4 shrink-0" aria-hidden />
          <span className="flex-1 text-left">{group.label}</span>
          <ChevronDown className={cn('size-3.5 transition-transform', !open && '-rotate-90')} aria-hidden />
        </button>
        {open && group.items.map((item) => (
          <NavLink key={item.to} to={item.to} end={item.to === '/' || item.to === '/orders'} onClick={onNavigate}
            className={({ isActive: active }) => cn('block rounded-lg py-1.5 pr-2 pl-8.5 text-sm transition-colors hover:bg-nav-active', active && 'bg-nav-active font-semibold')}>
            {item.label}
          </NavLink>
        ))}
      </div>
    );
  });
}

function Sidebar({ collapsed, onNavigate }: { collapsed: boolean; onNavigate?: () => void }) {
  const { may, signOut } = useAuth();
  const user = useUser();
  const { pathname } = useLocation();
  const groups = visibleNavigation(may);
  const roles = user.roles.map(roleName).join(', ');
  return (
    <div className="flex h-full flex-col bg-nav text-nav-ink">
      <div className={cn('flex h-16 shrink-0 items-center px-4', collapsed && 'justify-center px-0')}>
        {collapsed ? <LogoMark /> : <Logo />}
      </div>
      <nav aria-label="Main" className="flex-1 space-y-2 overflow-y-auto px-2 pb-4">
        {!collapsed ? <Groups groups={groups} onNavigate={onNavigate} /> : groups.map((group) => {
          const Icon = group.icon;
          return (
            <Tooltip key={group.label} label={group.label}>
              <NavLink to={group.items[0].to} aria-label={group.label}
                className={cn('flex justify-center rounded-lg py-2.5 hover:bg-nav-active', group.items.some((i) => isActive(i.to, pathname)) && 'bg-nav-active')}>
                <Icon className="size-5" />
              </NavLink>
            </Tooltip>
          );
        })}
      </nav>
      <div className={cn('flex items-center gap-2.5 border-t border-nav-active p-3', collapsed && 'flex-col')}>
        <Tooltip label={`${user.fullName} · ${roles}`}>
          <Link to="/settings" onClick={onNavigate} aria-label="My profile" className="rounded-full"><Avatar name={user.fullName} /></Link>
        </Tooltip>
        {!collapsed && (
          <div className="min-w-0 flex-1">
            <p className="text-sm leading-tight font-semibold break-words">{user.fullName}</p>
            <p className="line-clamp-2 text-xs text-nav-muted" title={roles}>{roles}</p>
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

function DemoNotice() {
  const [hidden, setHidden] = useState(() => sessionStorage.getItem('superlee-demo-notice') === 'hidden');
  if (hidden) return null;
  return (
    <div role="note" className="flex items-start gap-2 border-b border-line bg-info-bg px-3 py-2 text-sm text-info sm:px-6">
      <Info className="mt-0.5 size-4 shrink-0" aria-hidden />
      <p className="flex-1">Shared demo: other visitors see what you change. Do not enter personal information. The data is restored every night.</p>
      <button type="button" aria-label="Dismiss notice" onClick={() => { sessionStorage.setItem('superlee-demo-notice', 'hidden'); setHidden(true); }}>
        <X className="size-4" />
      </button>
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
          <Dialog.Content aria-describedby={undefined} className="pop fixed inset-y-0 left-0 z-50 w-64 lg:hidden">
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
          <span className="flex min-w-0 items-center gap-1.5 text-sm font-semibold">
            <MapPin className="size-4 shrink-0 text-brand" aria-hidden />
            <span className="truncate"><span className="sr-only">Your branch: </span>{user.branchCity}</span>
          </span>
          {user.demo && <span className="rounded-full bg-sage px-2 py-0.5 text-xs font-semibold">Demo</span>}
          <span className="flex-1" />
          <Button variant="ghost" size="icon" aria-label={dark ? 'Use light theme' : 'Use dark theme'} onClick={() => setTheme(dark ? 'light' : 'dark')}>
            {dark ? <Sun /> : <Moon />}
          </Button>
          <Notifications />
          <Link to="/settings" className="ml-1 hidden items-center gap-2 rounded-lg p-1 hover:bg-surface-2 md:flex">
            <Avatar name={user.fullName} className="size-8" />
            <span className="max-w-44 truncate text-sm font-semibold">{user.fullName}</span>
          </Link>
        </header>
        {user.demo && <DemoNotice />}
        <main id="content" className="mx-auto w-full max-w-[96rem] flex-1 p-3 sm:p-6">
          <PageBoundary key={pathname}>
            <Outlet />
          </PageBoundary>
        </main>
      </div>
    </div>
  );
}
