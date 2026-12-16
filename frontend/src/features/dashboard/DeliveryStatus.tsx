import type { Dashboard } from '@/lib/types';
import { humanize } from '@/lib/utils';

/** Counts by status. Every bar is named and labelled with its number, so no colour code is needed. */
export function DeliveryStatus({ data }: { data: NonNullable<Dashboard['deliveryStatus']> }) {
  const max = Math.max(1, ...data.map((d) => d.count));
  return (
    <ul className="space-y-3">
      {data.map((d) => (
        <li key={d.status} className="grid grid-cols-[6.5rem_1fr_2.5rem] items-center gap-2 text-sm">
          <span>{humanize(d.status)}</span>
          <span className="h-3 rounded-r bg-surface-2">
            <span className="block h-full rounded-r bg-(--chart-1)" style={{ width: `${(d.count / max) * 100}%` }} />
          </span>
          <span className="text-right font-semibold tabular-nums">{d.count}</span>
        </li>
      ))}
    </ul>
  );
}
