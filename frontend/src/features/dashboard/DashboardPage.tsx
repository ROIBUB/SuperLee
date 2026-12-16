import {
  AlertTriangle, ArrowRight, Boxes, CalendarCog, CalendarDays, Clock, PackageCheck, Receipt, Route, ShoppingBasket, ShoppingCart, Truck, UserCog, Users,
  type LucideIcon,
} from 'lucide-react';
import { lazy, Suspense, useState } from 'react';
import { Link } from 'react-router';
import { useAuth, useUser } from '@/auth/context';
import { Badge, Card, CardTitle, EmptyState, ErrorState, PageHeader, Select, Skeleton, type Tone } from '@/components/ui/basics';
import { buttonStyles } from '@/components/ui/button';
import { StatCard } from '@/components/ui/stat';
import { useApi } from '@/lib/query';
import type { Dashboard, Permission } from '@/lib/types';
import { cn, formatDateTime, formatDay, formatTime, humanize, roleName, today } from '@/lib/utils';
import { DeliveryStatus } from './DeliveryStatus';
import { pendingKinds } from './pending';

// The chart library is large and only the dashboard needs it
const InventoryTrend = lazy(() => import('./charts').then((m) => ({ default: m.InventoryTrend })));

const kpis: { key: keyof Dashboard['kpis']; label: string; icon: LucideIcon; to: string; attention?: boolean }[] = [
  { key: 'activeEmployees', label: 'Active employees', icon: Users, to: '/employees?status=ACTIVE' },
  { key: 'lowStockProducts', label: 'Low stock products', icon: Boxes, to: '/inventory/products?status=BELOW_MINIMUM', attention: true },
  { key: 'openPurchaseOrders', label: 'Open purchase orders', icon: ShoppingCart, to: '/orders?stage=OPEN_ORDERS' },
  { key: 'scheduledDeliveries', label: 'Scheduled deliveries', icon: Truck, to: '/logistics/deliveries' },
];

const quickActions: { to: string; label: string; icon: LucideIcon; permission?: Permission }[] = [
  { to: '/logistics/plan', label: 'Plan a delivery', icon: Route, permission: 'DELIVERIES_MANAGE' },
  { to: '/inventory/shortages', label: 'Order missing products', icon: ShoppingBasket, permission: 'ORDERS_MANAGE' },
  { to: '/inventory/sales', label: 'New sale', icon: Receipt, permission: 'SALES_MANAGE' },
  { to: '/shifts', label: 'Staff next week', icon: CalendarCog, permission: 'SHIFTS_MANAGE' },
  { to: '/employees', label: 'Manage employees', icon: UserCog, permission: 'EMPLOYEES_MANAGE' },
  { to: '/my-schedule', label: 'Set my availability', icon: Clock },
];

const greeting = (hour: number) => (hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening');

export function DashboardPage() {
  const user = useUser();
  const { may } = useAuth();
  const [days, setDays] = useState(14);
  const { data, error, refetch } = useApi<Dashboard>(`/dashboard?trendDays=${days}`);

  if (error) return <ErrorState error={error} retry={refetch} />;

  const chainWide = [may('EMPLOYEES_MANAGE') && 'employees', may('SHIFTS_MANAGE') && 'shifts', may('DELIVERIES_MANAGE') && 'deliveries'].filter(Boolean);
  const perBranch = may('PRODUCTS_VIEW');

  return (
    <>
      <PageHeader title={`${greeting(new Date().getHours())}, ${user.fullName}`}
        description={
          <>
            {formatDay(today())} · {user.roles.map(roleName).join(', ')}
            <span className="block">
              {perBranch && `Stock and orders: ${user.branchCity} branch. `}
              {chainWide.length > 0 && `${chainWide.join(', ').replace(/^./, (c) => c.toUpperCase())}: all branches.`}
            </span>
          </>
        } />

      <nav aria-label="Quick actions" className="mb-4 flex flex-wrap gap-2">
        {quickActions.filter((a) => !a.permission || may(a.permission)).map(({ to, label, icon: Icon }, index) => (
          <Link key={to} to={to} className={buttonStyles({ variant: index === 0 ? 'primary' : 'secondary', size: 'sm' })}>
            <Icon aria-hidden /> {label}
          </Link>
        ))}
      </nav>

      {!data ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4" role="status" aria-label="Loading">
          {Array.from({ length: 8 }, (_, i) => <Skeleton key={i} className="h-28" />)}
        </div>
      ) : (
        <>
          <div className="mb-4 grid grid-cols-1 gap-3 min-[420px]:grid-cols-2 xl:grid-cols-4">
            {kpis.filter((kpi) => data.kpis[kpi.key] !== null).map(({ key, label, icon, to, attention }) => (
              <StatCard key={key} label={label} value={data.kpis[key]} icon={icon} to={to} tone={attention && data.kpis[key]! > 0 ? 'warn' : 'brand'} />
            ))}
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            {data.inventoryTrend && (
              <Card>
                <CardTitle action={
                  <Select aria-label="Chart period" className="h-8 w-auto" value={days} onChange={(e) => setDays(Number(e.target.value))}>
                    <option value={7}>Last 7 days</option><option value={14}>Last 14 days</option>
                    <option value={30}>Last 30 days</option><option value={90}>Last 90 days</option>
                  </Select>
                }>Inventory trend</CardTitle>
                {data.inventoryTrend.every((p) => !p.received && !p.sold) ? <EmptyState title="No stock came in or was sold in this period" /> : (
                  <Suspense fallback={<Skeleton className="h-64" />}>
                    <InventoryTrend data={data.inventoryTrend} />
                  </Suspense>
                )}
              </Card>
            )}

            <Card>
              <CardTitle>Pending actions</CardTitle>
              {data.pendingActions.length === 0 ? (
                <EmptyState title="Nothing is waiting for you" />
              ) : (
                <ul className="divide-y divide-line">
                  {data.pendingActions.slice(0, 6).map((n) => {
                    const kind = pendingKinds[n.type];
                    const Icon = kind?.icon ?? PackageCheck;
                    return (
                      <li key={n.id}>
                        <Link to={n.link} className="flex items-center gap-3 rounded-lg py-2.5 transition-colors hover:bg-surface-2/60">
                          <span className={cn('flex size-9 shrink-0 items-center justify-center rounded-lg', kind?.style)}><Icon className="size-4.5" aria-hidden /></span>
                          <span className="min-w-0 flex-1">
                            <span className="flex flex-wrap items-center gap-1.5 text-sm font-semibold">
                              {n.title}
                              {kind && <Badge tone={kind.tone as Tone}>{kind.urgency}</Badge>}
                              {n.branchCity && <Badge>{n.branchCity}</Badge>}
                            </span>
                            <span className="block text-xs text-muted">{n.message}</span>
                          </span>
                          <ArrowRight className="size-4 shrink-0 text-muted" aria-hidden />
                        </Link>
                      </li>
                    );
                  })}
                </ul>
              )}
            </Card>

            {data.deliveryStatus && (
              <Card>
                <CardTitle>Delivery status</CardTitle>
                {data.deliveryStatus.length ? <DeliveryStatus data={data.deliveryStatus} /> : <EmptyState title="No deliveries yet" />}
              </Card>
            )}

            {data.inventoryAlerts && (
              <Card>
                <CardTitle action={<Link to="/inventory/products?status=BELOW_MINIMUM" className="text-sm font-semibold text-brand">All</Link>}>Inventory alerts</CardTitle>
                {data.inventoryAlerts.length === 0 ? (
                  <EmptyState title="All products are above their minimum" />
                ) : (
                  <ul className="divide-y divide-line">
                    {data.inventoryAlerts.map((s) => (
                      <li key={s.id} className="flex items-center justify-between gap-3 py-2 text-sm">
                        <Link to={`/inventory/products/${s.id}`} className="flex items-center gap-2 hover:text-brand">
                          <AlertTriangle className={cn('size-4', s.total === 0 ? 'text-danger' : 'text-warn')} aria-hidden /> {s.name}
                        </Link>
                        <span className="flex items-center gap-2 tabular-nums">
                          {s.total} of {s.minQuantity}
                          {s.pendingOrderId && <Badge tone="info">Ordered</Badge>}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            )}

            {data.upcomingShifts && (
              <Card>
                <CardTitle action={<CalendarDays className="size-4 text-muted" aria-hidden />}>Upcoming shifts</CardTitle>
                {data.upcomingShifts.length === 0 ? (
                  <EmptyState title="No upcoming shifts" />
                ) : (
                  <ul className="divide-y divide-line text-sm">
                    {data.upcomingShifts.map((s) => (
                      <li key={`${s.branchId}-${s.date}-${s.shiftId}`}>
                        <Link to={`/shifts?branch=${s.branchId}&week=${s.weekStart}`} className="flex items-center justify-between gap-3 py-2 hover:text-brand">
                          <span>{formatDay(s.date)} · {humanize(s.shiftType)} · {s.branchCity}</span>
                          <Badge tone={s.assigned < s.required ? 'warn' : 'ok'}>{s.assigned} of {s.required} staff</Badge>
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            )}

            <Card>
              <CardTitle>My next shifts</CardTitle>
              {data.myShifts.length === 0 ? (
                <EmptyState title="No published shifts in the next two weeks" />
              ) : (
                <ul className="divide-y divide-line text-sm">
                  {data.myShifts.slice(0, 5).map((s) => (
                    <li key={`${s.date}-${s.shiftId}-${s.role}`} className="flex justify-between gap-3 py-2">
                      <span>{formatDay(s.date)} · {humanize(s.shiftType)}</span>
                      <span className="text-muted">{roleName(s.role)}, {formatTime(s.startTime)}–{formatTime(s.endTime)}</span>
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            <Card>
              <CardTitle>Recent activity</CardTitle>
              {data.recentActivity.length === 0 ? (
                <EmptyState title="No activity yet" />
              ) : (
                <ul className="divide-y divide-line text-sm">
                  {data.recentActivity.map((a) => (
                    <li key={a.id} className="py-2">
                      <p>{a.summary}</p>
                      <p className="text-xs text-muted">{a.fullName} · {formatDateTime(a.occurredAt)}</p>
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>
        </>
      )}
    </>
  );
}
