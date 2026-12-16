import { cn, roleName } from '@/lib/utils';

const tones = ['bg-sage text-ink', 'bg-info-bg text-info', 'bg-warn-bg text-warn', 'bg-ok-bg text-ok', 'bg-danger-bg text-danger'];

const hash = (text: string) => [...text].reduce((sum, c) => (sum * 31 + c.charCodeAt(0)) >>> 0, 0);

export const initials = (name: string) => {
  const words = name.trim().split(/\s+/);
  return (words[0]?.[0] ?? '').concat(words.length > 1 ? words[words.length - 1][0] : '').toUpperCase();
};

export function Avatar({ name, className }: { name: string; className?: string }) {
  return (
    <span aria-hidden className={cn('inline-flex size-9 shrink-0 items-center justify-center rounded-full text-xs font-bold', tones[hash(name) % tones.length], className)}>
      {initials(name)}
    </span>
  );
}

/** Each role keeps its colour on every screen. */
const roleTones: Record<string, string> = {
  StoreManager: 'bg-ok-bg text-ok', HrManager: 'bg-info-bg text-info', DriverManager: 'bg-warn-bg text-warn', WarehouseManager: 'bg-sage text-ink',
  ShiftManager: 'bg-danger-bg text-danger', Driver: 'bg-warn-bg text-warn', Cashier: 'bg-info-bg text-info', StoreKeeper: 'bg-sage text-ink',
};

export function RoleBadge({ role }: { role: string }) {
  return (
    <span className={cn('inline-flex rounded-full px-2 py-0.5 text-xs font-semibold whitespace-nowrap', roleTones[role] ?? 'bg-surface-2 text-muted')}>
      {roleName(role)}
    </span>
  );
}
