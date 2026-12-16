import { useState } from 'react';
import { z } from 'zod';
import { Card, CardTitle, EmptyState, ErrorState, PageHeader, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { FormButton } from '@/components/ui/form';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Availability, MyShift } from '@/lib/types';
import { addDays, formatDate, formatDay, formatTime, humanize, roleName, today } from '@/lib/utils';

export function MySchedulePage() {
  const shifts = useApi<MyShift[]>(`/shifts/mine?from=${today()}&to=${addDays(today(), 13)}`);
  const availability = useApi<Availability>('/shifts/mine/availability');
  const hours = useAction(({ shift, values }: { shift: MyShift; values: object }) =>
    api.put(`/shifts/mine/${shift.weekStart}/${shift.shiftId}/hours`, values), 'Hours reported');

  return (
    <>
      <PageHeader title="My schedule" description="Your published shifts of the next two weeks, and the shifts you can work next week." />
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <Card>
          <CardTitle>My shifts</CardTitle>
          {shifts.error ? <ErrorState error={shifts.error} retry={shifts.refetch} /> : !shifts.data ? <Skeleton className="h-32" /> :
            shifts.data.length === 0 ? <EmptyState title="No published shifts in the next two weeks" /> : (
              <ul className="divide-y divide-line text-sm">
                {shifts.data.map((s) => (
                  <li key={`${s.date}-${s.shiftId}-${s.role}`} className="flex items-center justify-between gap-3 py-2">
                    <span>
                      <span className="block font-semibold">{formatDay(s.date)} · {humanize(s.shiftType)}</span>
                      <span className="text-muted">{roleName(s.role)}, {formatTime(s.startTime)}–{formatTime(s.endTime)}</span>
                    </span>
                    {s.canReportHours && (
                      <FormButton label="Report hours" variant="secondary" size="sm"
                        schema={z.object({ startTime: z.string().min(1, 'Required'), endTime: z.string().min(1, 'Required') })}
                        defaultValues={{ startTime: formatTime(s.startTime), endTime: formatTime(s.endTime) }}
                        fields={[{ name: 'startTime', label: 'Started at', type: 'time' }, { name: 'endTime', label: 'Finished at', type: 'time' }]}
                        onSubmit={(values) => hours.mutateAsync({ shift: s, values })} />
                    )}
                  </li>
                ))}
              </ul>
            )}
        </Card>
        {availability.error ? <ErrorState error={availability.error} retry={availability.refetch} /> :
          !availability.data ? <Skeleton className="h-64" /> :
            <AvailabilityCard key={availability.data.weekStart + availability.data.shifts.join()} data={availability.data} />}
      </div>
    </>
  );
}

function AvailabilityCard({ data }: { data: Availability }) {
  const [chosen, setChosen] = useState(() => new Set(data.shifts));
  const save = useAction(() => api.put('/shifts/mine/availability', { shifts: [...chosen] }), 'Availability saved');
  const toggle = (id: number) => {
    const next = new Set(chosen);
    if (!next.delete(id)) next.add(id);
    setChosen(next);
  };

  return (
    <Card>
      <CardTitle>Availability, week of {formatDate(data.weekStart)}</CardTitle>
      {!data.open && <p className="mb-3 rounded-lg bg-warn-bg px-3 py-2 text-sm text-warn">The manager has closed availability for this week.</p>}
      <table className="w-full text-sm">
        <thead><tr className="text-left text-muted"><th>Day</th><th>Morning</th><th>Evening</th></tr></thead>
        <tbody>
          {Array.from({ length: 7 }, (_, day) => (
            <tr key={day} className="border-t border-line">
              <th scope="row" className="py-2 text-left font-normal">{formatDay(addDays(data.weekStart, day))}</th>
              {[0, 1].map((half) => (
                <td key={half}>
                  <input type="checkbox" className="size-5 accent-brand" disabled={!data.open} checked={chosen.has(day * 2 + half)}
                    aria-label={`${formatDay(addDays(data.weekStart, day))} ${half ? 'evening' : 'morning'}`} onChange={() => toggle(day * 2 + half)} />
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      <Button className="mt-3" disabled={!data.open} loading={save.isPending} onClick={() => save.mutate()}>Save availability</Button>
    </Card>
  );
}
