import { Boxes, CalendarDays, LayoutDashboard, Settings, ShoppingCart, Truck, Users, Warehouse, type LucideIcon } from 'lucide-react';
import type { Permission } from '@/lib/types';

export interface NavItem { to: string; label: string; permission?: Permission }
export interface NavGroup { label: string; icon: LucideIcon; items: NavItem[] }

export const navigation: NavGroup[] = [
  { label: 'Overview', icon: LayoutDashboard, items: [{ to: '/', label: 'Dashboard' }] },
  {
    label: 'People', icon: Users,
    items: [
      { to: '/employees', label: 'Employees', permission: 'EMPLOYEES_MANAGE' },
      { to: '/roles', label: 'Roles & branches', permission: 'EMPLOYEES_MANAGE' },
    ],
  },
  {
    label: 'Shifts', icon: CalendarDays,
    items: [
      { to: '/shifts', label: 'Weekly schedule', permission: 'SHIFTS_MANAGE' },
      { to: '/my-schedule', label: 'My schedule' },
    ],
  },
  {
    label: 'Inventory', icon: Boxes,
    items: [
      { to: '/inventory/products', label: 'Products & stock', permission: 'PRODUCTS_VIEW' },
      { to: '/inventory/categories', label: 'Categories', permission: 'PRODUCTS_VIEW' },
      { to: '/inventory/shortages', label: 'Shortages', permission: 'SHORTAGES_MANAGE' },
      { to: '/inventory/defects', label: 'Defective items', permission: 'STOCK_MANAGE' },
      { to: '/inventory/discounts', label: 'Discounts', permission: 'PRODUCTS_VIEW' },
      { to: '/inventory/sales', label: 'Sales', permission: 'SALES_MANAGE' },
    ],
  },
  { label: 'Suppliers', icon: Warehouse, items: [{ to: '/suppliers', label: 'Suppliers', permission: 'SUPPLIERS_MANAGE' }] },
  {
    label: 'Orders', icon: ShoppingCart,
    items: [
      { to: '/orders', label: 'Purchase orders', permission: 'ORDERS_RECEIVE' },
      { to: '/orders/periodic', label: 'Periodic orders', permission: 'ORDERS_MANAGE' },
    ],
  },
  {
    label: 'Logistics', icon: Truck,
    items: [
      { to: '/logistics/deliveries', label: 'Deliveries', permission: 'DELIVERIES_MANAGE' },
      { to: '/logistics/plan', label: 'Plan a delivery', permission: 'DELIVERIES_MANAGE' },
      { to: '/logistics/trucks', label: 'Trucks', permission: 'DELIVERIES_MANAGE' },
      { to: '/logistics/drivers', label: 'Drivers', permission: 'DELIVERIES_MANAGE' },
    ],
  },
  { label: 'Settings', icon: Settings, items: [{ to: '/settings', label: 'Settings' }] },
];

/** Only what the user may open, without empty groups. */
export const visibleNavigation = (may: (permission: Permission) => boolean): NavGroup[] =>
  navigation
    .map((group) => ({ ...group, items: group.items.filter((item) => !item.permission || may(item.permission)) }))
    .filter((group) => group.items.length > 0);
