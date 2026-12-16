import type { LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { cn } from '@/lib/utils';

const tones = { brand: 'bg-sage text-brand', warn: 'bg-warn-bg text-warn', danger: 'bg-danger-bg text-danger', info: 'bg-info-bg text-info' };

/** A summary card. It leads to the matching screen when a link or an action is given. */
export function StatCard({ label, value, icon: Icon, tone = 'brand', hint, to, onClick, active }: {
  label: string;
  value: ReactNode;
  icon: LucideIcon;
  tone?: keyof typeof tones;
  hint?: ReactNode;
  to?: string;
  onClick?: () => void;
  active?: boolean;
}) {
  const style = cn('flex w-full items-start justify-between gap-3 rounded-xl border border-line bg-surface p-4 text-left',
    (to || onClick) && 'transition-colors hover:border-brand', active && 'border-brand ring-1 ring-brand');
  const content = (
    <>
      <span className="min-w-0">
        <span className="block text-sm text-muted">{label}</span>
        <span className="mt-1 block font-display text-3xl font-semibold">{value}</span>
        {hint && <span className="block text-xs text-muted">{hint}</span>}
      </span>
      <span className={cn('flex size-11 shrink-0 items-center justify-center rounded-lg', tones[tone])}>
        <Icon className="size-6" aria-hidden />
      </span>
    </>
  );
  if (to) return <Link to={to} className={style}>{content}</Link>;
  if (onClick) return <button type="button" onClick={onClick} aria-pressed={active} className={style}>{content}</button>;
  return <div className={style}>{content}</div>;
}
