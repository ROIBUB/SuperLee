import { CalendarClock, PackageCheck, Route, TriangleAlert, Truck, type LucideIcon } from 'lucide-react';

/** How each kind of notification is shown. The urgency follows from what the notification reports. */
export const pendingKinds: Record<string, { icon: LucideIcon; urgency: string; tone: 'danger' | 'warn' | 'info' | 'neutral'; style: string }> = {
  DELIVERY_OVERDUE: { icon: Truck, urgency: 'Overdue', tone: 'danger', style: 'bg-danger-bg text-danger' },
  LOW_STOCK: { icon: TriangleAlert, urgency: 'Attention', tone: 'warn', style: 'bg-warn-bg text-warn' },
  UNASSIGNED_DELIVERY: { icon: Route, urgency: 'To plan', tone: 'warn', style: 'bg-warn-bg text-warn' },
  ORDER_ARRIVED: { icon: PackageCheck, urgency: 'Ready', tone: 'info', style: 'bg-info-bg text-info' },
  SCHEDULE_UNPUBLISHED: { icon: CalendarClock, urgency: 'Draft', tone: 'neutral', style: 'bg-surface-2 text-muted' },
};
