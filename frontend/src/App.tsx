import { lazy, Suspense, type ReactNode } from 'react';
import { Link, Route, Routes } from 'react-router';
import { useAuth } from './auth/context';
import { LoginPage } from './auth/LoginPage';
import { LogoMark } from './components/Logo';
import { EmptyState, Skeleton } from './components/ui/basics';
import { DashboardPage } from './features/dashboard/DashboardPage';
import { EmployeePage, EmployeesPage, RolesPage } from './features/employees/pages';
import { MySchedulePage } from './features/shifts/MySchedulePage';
import { CategoriesPage, DefectsPage, DiscountsPage, ShortagesPage } from './features/inventory/pages';
import { ProductPage, ProductsPage } from './features/inventory/products';
import { SalesPage } from './features/inventory/sales';
import { DeliveriesPage, DeliveryPage, DriversPage, TrucksPage } from './features/logistics/pages';
import { PlanDeliveryPage } from './features/logistics/PlanDeliveryPage';
import { OrderPage, OrdersPage, PeriodicOrdersPage } from './features/orders/pages';
import { SettingsPage } from './features/settings/SettingsPage';
import { SupplierPage, SuppliersPage } from './features/suppliers/pages';
import { AppShell } from './layout/AppShell';
import type { Permission } from './lib/types';

// Drag and drop is only needed here
const SchedulePage = lazy(() => import('./features/shifts/SchedulePage'));

/** The server checks every request. This only keeps users away from pages they cannot use. */
function Allowed({ permission, children }: { permission: Permission; children: ReactNode }) {
  const { may } = useAuth();
  return may(permission) ? (
    <>{children}</>
  ) : (
    <EmptyState title="You do not have access to this page">
      <Link to="/" className="font-semibold text-brand underline">Back to the dashboard</Link>
    </EmptyState>
  );
}

const page = (path: string, element: ReactNode, permission?: Permission) => (
  <Route path={path} element={permission ? <Allowed permission={permission}>{element}</Allowed> : element} />
);

export function App() {
  const { user } = useAuth();

  if (user === undefined) {
    return (
      <div className="flex min-h-screen items-center justify-center text-brand" role="status" aria-label="Loading">
        <LogoMark className="size-12 animate-pulse" />
      </div>
    );
  }
  if (!user) return <LoginPage />;

  return (
    <Suspense fallback={<Skeleton className="m-6 h-64" />}>
      <Routes>
        <Route element={<AppShell />}>
          {page('/', <DashboardPage />)}
          {page('/employees', <EmployeesPage />, 'EMPLOYEES_MANAGE')}
          {page('/employees/:username', <EmployeePage />, 'EMPLOYEES_MANAGE')}
          {page('/roles', <RolesPage />, 'EMPLOYEES_MANAGE')}
          {page('/shifts', <SchedulePage />, 'SHIFTS_MANAGE')}
          {page('/my-schedule', <MySchedulePage />)}
          {page('/inventory/products', <ProductsPage />, 'PRODUCTS_VIEW')}
          {page('/inventory/products/:id', <ProductPage />, 'PRODUCTS_VIEW')}
          {page('/inventory/categories', <CategoriesPage />, 'PRODUCTS_VIEW')}
          {page('/inventory/shortages', <ShortagesPage />, 'SHORTAGES_MANAGE')}
          {page('/inventory/defects', <DefectsPage />, 'STOCK_MANAGE')}
          {page('/inventory/discounts', <DiscountsPage />, 'PRODUCTS_VIEW')}
          {page('/inventory/sales', <SalesPage />, 'SALES_MANAGE')}
          {page('/suppliers', <SuppliersPage />, 'SUPPLIERS_MANAGE')}
          {page('/suppliers/:id', <SupplierPage />, 'SUPPLIERS_MANAGE')}
          {page('/orders', <OrdersPage />, 'ORDERS_RECEIVE')}
          {page('/orders/periodic', <PeriodicOrdersPage />, 'ORDERS_MANAGE')}
          {page('/orders/:id', <OrderPage />, 'ORDERS_RECEIVE')}
          {page('/logistics/deliveries', <DeliveriesPage />, 'DELIVERIES_MANAGE')}
          {page('/logistics/deliveries/:id', <DeliveryPage />, 'DELIVERIES_MANAGE')}
          {page('/logistics/plan', <PlanDeliveryPage />, 'DELIVERIES_MANAGE')}
          {page('/logistics/trucks', <TrucksPage />, 'DELIVERIES_MANAGE')}
          {page('/logistics/drivers', <DriversPage />, 'DELIVERIES_MANAGE')}
          {page('/settings', <SettingsPage />)}
          <Route path="*" element={<EmptyState title="Page not found"><Link to="/" className="font-semibold text-brand underline">Back to the dashboard</Link></EmptyState>} />
        </Route>
      </Routes>
    </Suspense>
  );
}
