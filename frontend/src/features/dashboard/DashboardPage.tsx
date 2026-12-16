import { AlertTriangle, ArrowRight, Boxes, CalendarDays, ShoppingCart, Truck, Users, type LucideIcon } from 'lucide-react';
import { lazy, Suspense } from 'react';
import { Link } from 'react-router';
import { useAuth, useUser } from '@/auth/context';
import { Badge, Card, CardTitle, EmptyState, ErrorState, PageHeader, Skeleton } from '@/components/ui/basics';
import { buttonStyles } from '@/components/ui/button';
import { useApi } from '@/lib/query';
import { DeliveryStatus } from './DeliveryStatus';
import type { Dashboard, Permission } from '@/lib/types';
import { formatDateTime, formatDay, formatTime, humanize, roleName } from '@/lib/utils';
// The chart library is large and only the dashboard needs it
const InventoryTrend = lazy(() => import('./charts').then((m) => ({ default: m.InventoryTrend })));

const kpis: { key: keyof Dashboard['kpis']; label: string; icon: LucideIcon; to: string }[] = [
  { key: 'activeEmployees', label: 'Active employees', icon: Users, to: '/employees' },
  { key: 'lowStockProducts', label: 'Low stock products', icon: Boxes, to: '/inventory/products?status=BELOW_MINIMUM' },
  { key: 'openPurchaseOrders', label: 'Open purchase orders', icon: ShoppingCart, to: '/orders?stage=OPEN_ORDERS' },
  { key: 'scheduledDeliveries', label: 'Scheduled deliveries', icon: Truck, to: '/logistics/deliveries' },
];

const quickActions: { to: string; label: string; permission?: Permission }[] = [
  { to: '/logistics/plan', label: 'Plan a delivery', permission: 'DELIVERIES_MANAGE' },
  { to: '/inventory/shortages', label: 'Order missing products', permission: 'ORDERS_MANAGE' },
  { to: '/inventory/sales', label: 'New sale', permission: 'SALES_MANAGE' },
  { to: '/shifts', label: 'Staff next week', permission: 'SHIFTS_MANAGE' },
  { to: '/employees', label: 'Manage employees', permission: 'EMPLOYEES_MANAGE' },
  { to: '/my-schedule', label: 'Set my availability' },
];

export function DashboardPage() {
  const user = useUser();
  const { may } = useAuth();
  const { data, error, refetch } = useApi<Dashboard>('/dashboard');

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!data) {
    return (
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4" role="status" aria-label="Loading">
        {Array.from({ length: 8 }, (_, i) => <Skeleton key={i} className="h-28" />)}
      </div>
    );
  }
  const shownKpis = kpis.filter((kpi) => data.kpis[kpi.key] !== null);

  return (
    <>
      <PageHeader title={`Hello, ${user.fullName.split(' ')[0]}`} description={`${user.branchCity} branch · ${user.roles.map(roleName).join(', ')}`} />

      <nav aria-label="Quick actions" className="mb-4 flex flex-wrap gap-2">
        {quickActions.filter((a) => !a.permission || may(a.permission)).map((action) => (
          <Link key={action.to} to={action.to} className={buttonStyles({ variant: 'secondary', size: 'sm' })}>
            {action.label} <ArrowRight />
          </Link>
        ))}
      </nav>

      {shownKpis.length > 0 && (
        <div className="mb-4 grid grid-cols-2 gap-3 xl:grid-cols-4">
          {shownKpis.map(({ key, label, icon: Icon, to }) => (
            <Link key={key} to={to} className="rounded-xl border border-line bg-surface p-4 hover:border-brand">
              <span className="flex items-center justify-between gap-2 text-sm text-muted">
                {label} <Icon className="size-4 shrink-0" aria-hidden />
              </span>
              <span className="mt-1 block font-display text-3xl font-semibold">{data.kpis[key]}</span>
            </Link>
          ))}
        </div>
      )}

      <div className="grid items-start gap-4 lg:grid-cols-2">
        {data.inventoryTrend && (
          <Card>
            <CardTitle>Inventory trend</CardTitle>
            <Suspense fallback={<Skeleton className="h-64" />}>
              <InventoryTrend data={data.inventoryTrend} />
            </Suspense>
          </Card>
        )}

        <Card>
          <CardTitle>Pending actions</CardTitle>
          {data.pendingActions.length === 0 ? (
            <EmptyState title="Nothing is waiting for you" />
          ) : (
            <ul className="divide-y divide-line">
              {data.pendingActions.slice(0, 6).map((n) => (
                <li key={n.id}>
                  <Link to={n.link} className="flex items-center justify-between gap-3 py-2 hover:text-brand">
                    <span>
                      <span className="block text-sm font-semibold">{n.title}</span>
                      <span className="block text-xs text-muted">{n.message}</span>
                    </span>
                    <ArrowRight className="size-4 shrink-0" aria-hidden />
                  </Link>
                </li>
              ))}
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
                      <AlertTriangle className="size-4 text-warn" aria-hidden /> {s.name}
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
                  <li key={`${s.branchId}-${s.date}-${s.shiftId}`} className="flex items-center justify-between gap-3 py-2">
                    <span>{formatDay(s.date)} · {humanize(s.shiftType)} · {s.branchCity}</span>
                    <Badge tone={s.assigned < s.required ? 'warn' : 'ok'}>{s.assigned} of {s.required} staff</Badge>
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
  );
}
