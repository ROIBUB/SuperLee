import { DndContext, KeyboardSensor, MouseSensor, TouchSensor, useDraggable, useDroppable, useSensor, useSensors, type DragEndEvent } from '@dnd-kit/core';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight, EllipsisVertical, GripVertical, Moon, Plus, Settings2, Sun, TriangleAlert, UserRound } from 'lucide-react';
import { useState } from 'react';
import { toast } from 'sonner';
import { useUser } from '@/auth/context';
import { Badge, Card, ErrorState, PageHeader, Select, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { ConfirmButton, Dialog } from '@/components/ui/dialog';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Assignment, Branch, Candidate, RoleRow, Shift, Week } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { addDays, cn, formatDate, formatDay, formatTime, roleName, today, weekStartOf } from '@/lib/utils';

interface Move { from: number; to: number; username: string }

export default function SchedulePage() {
  const user = useUser();
  const params = useListState('');
  const branchId = Number(params.get('branch')) || user.branchId;
  const weekStart = weekStartOf(params.get('week') || addDays(today(), 7));
  const base = `/shifts/branches/${branchId}/weeks/${weekStart}`;
  const client = useQueryClient();
  const branches = useApi<Branch[]>('/employees/branches');
  const week = useApi<Week>(base);
  // A finger has to rest on the handle, so that swiping over the schedule still scrolls the page
  const sensors = useSensors(
    useSensor(MouseSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 200, tolerance: 8 } }),
    useSensor(KeyboardSensor),
  );
  const [compact, setCompact] = useState(() => localStorage.getItem('superlee-schedule-compact') === 'true');
  const [dragging, setDragging] = useState(false);

  // The employee moves on the screen at once and moves back if the server refuses
  const move = useMutation({
    mutationFn: ({ from, to, username }: Move) =>
      api.post<Week>(`${base}/${from}/employees/${encodeURIComponent(username)}/move`, { toShift: to }),
    onMutate: async ({ from, to, username }) => {
      await client.cancelQueries({ queryKey: [base] });
      const before = client.getQueryData<Week>([base]);
      const moved = before?.shifts.find((s) => s.shiftId === from)?.employees.find((e) => e.username === username);
      if (before && moved) {
        client.setQueryData<Week>([base], {
          ...before,
          shifts: before.shifts.map((s) =>
            s.shiftId === from ? { ...s, employees: s.employees.filter((e) => e.username !== username) }
              : s.shiftId === to ? { ...s, employees: [...s.employees, { ...moved, shiftId: to }] } : s),
        });
      }
      return { before };
    },
    onSuccess: () => toast.success('Employee moved'),
    onError: (error, _, context) => {
      client.setQueryData([base], context?.before);
      toast.error(error.message);
    },
    onSettled: () => client.invalidateQueries(),
  });
  const publish = useAction(() => api.post(`${base}/publication`), 'Schedule published');
  const toggleAvailability = useAction((open: boolean) => api.put(`/shifts/branches/${branchId}/availability-open`, { open }), 'Saved');

  const data = week.data;
  const editable = !!data?.editable && !move.isPending;

  const dragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || !editable) return;
    const { from, username } = active.data.current as { from: number; username: string };
    const to = Number(over.id);
    if (from !== to) move.mutate({ from, to, username });
  };

  return (
    <>
      <PageHeader title="Weekly schedule" description={`Week of ${formatDate(weekStart)}. Drag an employee to another shift, or use the menu on the name.`}
        actions={data && (
          <>
            {data.editable && (
              <Button variant="secondary" loading={toggleAvailability.isPending} onClick={() => toggleAvailability.mutate(!data.availabilityOpen)}>
                {data.availabilityOpen ? 'Close availability' : 'Open availability'}
              </Button>
            )}
            {data.editable && !data.published && (
              <ConfirmButton label="Publish" variant="primary" title="Publish this schedule?" description="The employees of the branch can see it afterwards."
                onConfirm={() => publish.mutateAsync()} />
            )}
          </>
        )}
      />
      <div className="mb-4 flex flex-wrap items-center gap-2">
        <Select aria-label="Branch" className="w-auto" value={branchId} onChange={(e) => params.set('branch', e.target.value)}>
          {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.city}</option>)}
        </Select>
        <Button variant="secondary" size="icon" aria-label="Previous week" onClick={() => params.set('week', addDays(weekStart, -7))}><ChevronLeft /></Button>
        <Button variant="secondary" size="sm" onClick={() => params.set('week', today())}>This week</Button>
        <Button variant="secondary" size="icon" aria-label="Next week" onClick={() => params.set('week', addDays(weekStart, 7))}><ChevronRight /></Button>
        {data && <Badge tone={data.published ? 'ok' : 'warn'}>{data.published ? 'Published' : 'Not published'}</Badge>}
        {data && !data.editable && <Badge>Read only</Badge>}
        {move.isPending && <span className="text-sm text-muted" role="status">Saving the move…</span>}
        <label className="ml-auto flex items-center gap-2 text-sm">
          <input type="checkbox" className="size-4 accent-brand" checked={compact}
            onChange={(e) => { localStorage.setItem('superlee-schedule-compact', String(e.target.checked)); setCompact(e.target.checked); }} />
          Compact view
        </label>
      </div>

      {week.error ? (
        <ErrorState error={week.error} retry={week.refetch} />
      ) : !data ? (
        <Skeleton className="h-96" />
      ) : data.shifts.length === 0 ? (
        <Card><p className="text-sm text-muted">There is no schedule for this week yet.</p></Card>
      ) : (
        <DndContext sensors={sensors} onDragStart={() => setDragging(true)} onDragCancel={() => setDragging(false)}
          onDragEnd={(event) => { setDragging(false); dragEnd(event); }}>
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4 2xl:grid-cols-7">
            {Array.from({ length: 7 }, (_, day) => (
              // The shared row lines keep all mornings at one height and all evenings at one height
              <section key={day} aria-label={formatDay(addDays(weekStart, day))} className="row-span-3 grid grid-rows-subgrid gap-2">
                <h2 className="font-display font-semibold">{formatDay(addDays(weekStart, day))}</h2>
                {data.shifts.filter((s) => Math.floor(s.shiftId / 2) === day).map((shift) => (
                  <ShiftCard key={shift.shiftId} shift={shift} week={data} base={base} editable={editable} compact={compact} dragging={dragging} onMove={(m) => move.mutate(m)} />
                ))}
              </section>
            ))}
          </div>
        </DndContext>
      )}
    </>
  );
}

function ShiftCard({ shift, week, base, editable, compact, dragging, onMove }: {
  shift: Shift; week: Week; base: string; editable: boolean; compact: boolean; dragging: boolean; onMove: (m: Move) => void;
}) {
  const { setNodeRef, isOver } = useDroppable({ id: shift.shiftId, disabled: !editable || shift.closed });
  const [adding, setAdding] = useState(false);
  const [settings, setSettings] = useState(false);
  const morning = shift.shiftId % 2 === 0;
  const missing = shift.requirements.reduce((sum, r) => sum + Math.max(0, r.required - r.assigned), 0);
  const Icon = morning ? Sun : Moon;
  const required = shift.requirements.reduce((sum, r) => sum + r.required, 0);
  const staffed = required - missing;
  const unavailable = shift.employees.filter((e) => !e.available).length;

  return (
    <div ref={setNodeRef} data-testid={`shift-${shift.shiftId}`}
      className={cn('flex flex-col rounded-xl border border-t-4 border-line bg-surface p-2.5', morning ? 'border-t-warn/60' : 'border-t-info/60',
        dragging && editable && !shift.closed && 'border-dashed border-brand', isOver && 'border-solid bg-sage/60 ring-2 ring-brand', shift.closed && 'bg-surface-2')}>
      <div className="flex items-center justify-between gap-1">
        <h3 className="flex items-center gap-1.5 text-sm font-semibold"><Icon className={cn('size-4', morning ? 'text-warn' : 'text-info')} aria-hidden /> {morning ? 'Morning' : 'Evening'}</h3>
        {editable && (
          <Button variant="ghost" size="icon" className="size-7" aria-label="Shift settings" onClick={() => setSettings(true)}><Settings2 /></Button>
        )}
      </div>
      <p className="text-xs text-muted">{shift.closed ? 'Closed' : `${formatTime(shift.startTime)}–${formatTime(shift.endTime)}`}</p>
      {!shift.closed && (
        <>
          {required > 0 && (
            <div className="my-1.5">
              <div role="progressbar" aria-label="Staffing" aria-valuemin={0} aria-valuemax={required} aria-valuenow={staffed} className="h-1.5 overflow-hidden rounded-full bg-surface-2">
                <div className={cn('h-full transition-all', missing ? 'bg-warn' : 'bg-ok')} style={{ width: `${(staffed / required) * 100}%` }} />
              </div>
              <p className="mt-1 flex flex-wrap justify-between gap-x-2 text-xs">
                <span className="text-muted">{staffed}/{required} staffed</span>
                {missing > 0 ? <strong className="text-warn">{missing} missing</strong> : <span className="text-ok">Complete</span>}
              </p>
            </div>
          )}
          {!compact && (
            <ul className="space-y-0.5 text-xs">
              {shift.requirements.filter((r) => r.required > 0 || r.assigned > 0).map((r) => (
                <li key={r.role} className="flex justify-between gap-2">
                  <span className="truncate">{roleName(r.role)}</span>
                  <span className={cn('tabular-nums', r.assigned < r.required && 'font-semibold text-warn')}>{r.assigned}/{r.required}</span>
                </li>
              ))}
            </ul>
          )}
          {unavailable > 0 && (
            <p className="mt-1.5 flex items-center gap-1 text-xs font-semibold text-danger">
              <TriangleAlert className="size-3.5 shrink-0" aria-hidden /> {unavailable} not available
            </p>
          )}
          <ul className="mt-2 space-y-1">
            {shift.employees.map((a) => (
              <Chip key={a.username} assignment={a} shift={shift} week={week} base={base} editable={editable} compact={compact} onMove={onMove} />
            ))}
          </ul>
          {editable && (
            <Button variant="ghost" size="sm" className="mt-auto w-full" onClick={() => setAdding(true)}><Plus /> Assign</Button>
          )}
        </>
      )}
      <Dialog title={`Assign to ${formatDay(shift.date)} ${morning ? 'morning' : 'evening'}`} open={adding} onOpenChange={setAdding} drawer>
        {adding && <AssignList shift={shift} base={base} />}
      </Dialog>
      <Dialog title="Shift settings" description={`${formatDay(shift.date)}, ${morning ? 'morning' : 'evening'}`} open={settings} onOpenChange={setSettings}>
        {settings && <ShiftSettings shift={shift} base={base} onDone={() => setSettings(false)} />}
      </Dialog>
    </div>
  );
}

function Chip({ assignment: a, shift, week, base, editable, compact, onMove }: {
  assignment: Assignment; shift: Shift; week: Week; base: string; editable: boolean; compact: boolean; onMove: (m: Move) => void;
}) {
  const [open, setOpen] = useState(false);
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({
    id: `${shift.shiftId}:${a.username}`, data: { from: shift.shiftId, username: a.username }, disabled: !editable,
  });
  const remove = useAction(() => api.delete(`${base}/${shift.shiftId}/employees/${encodeURIComponent(a.username)}`), 'Removed from the shift');

  return (
    <li ref={setNodeRef} style={transform ? { transform: `translate(${transform.x}px, ${transform.y}px)` } : undefined}
      className={cn('flex items-center gap-1 rounded-lg border border-transparent bg-surface-2 py-1 pr-1 text-xs', !a.available && 'border-danger/60',
        isDragging && 'relative z-20 rotate-1 border-brand shadow-lg')}>
      {editable ? (
        <button type="button" className="cursor-grab touch-none rounded p-1.5 text-muted hover:text-ink active:cursor-grabbing" aria-label={`Drag ${a.fullName}`} {...attributes} {...listeners}>
          <GripVertical className="size-3.5" />
        </button>
      ) : (
        <UserRound className="mx-1 size-3.5 text-muted" aria-hidden />
      )}
      <button type="button" disabled={!editable} onClick={() => setOpen(true)} className="min-w-0 flex-1 text-left">
        <span className="block font-semibold break-words">{a.fullName}</span>
        <span className={cn('block text-muted', compact && 'sr-only')}>{roleName(a.role)}{a.drivesDelivery && ' · delivery'}</span>
        {!a.available && <span className={cn('block font-semibold text-danger', compact && 'sr-only')}>Not available</span>}
      </button>
      {editable && <EllipsisVertical className="size-3.5 shrink-0 text-muted" aria-hidden />}
      <Dialog title={a.fullName} description={`${roleName(a.role)} on ${formatDay(shift.date)}`} open={open} onOpenChange={setOpen}>
        <label className="mb-1 block text-sm font-semibold" htmlFor={`move-${shift.shiftId}-${a.username}`}>Move to another shift</label>
        <Select id={`move-${shift.shiftId}-${a.username}`} value="" onChange={(e) => {
          if (!e.target.value) return;
          setOpen(false);
          onMove({ from: shift.shiftId, to: Number(e.target.value), username: a.username });
        }}>
          <option value="">Choose a shift…</option>
          {week.shifts.filter((s) => s.shiftId !== shift.shiftId && !s.closed).map((s) => (
            <option key={s.shiftId} value={s.shiftId}>{formatDay(s.date)}, {s.shiftId % 2 === 0 ? 'morning' : 'evening'}</option>
          ))}
        </Select>
        <div className="mt-4 flex justify-end">
          <Button variant="danger" loading={remove.isPending} onClick={() => remove.mutate(undefined, { onSuccess: () => setOpen(false) })}>
            Remove from shift
          </Button>
        </div>
      </Dialog>
    </li>
  );
}

function AssignList({ shift, base }: { shift: Shift; base: string }) {
  const [role, setRole] = useState(shift.requirements.find((r) => r.assigned < r.required)?.role ?? shift.requirements[0]?.role ?? '');
  const candidates = useApi<Candidate[]>(`${base}/${shift.shiftId}/candidates?role=${encodeURIComponent(role)}`, !!role);
  const assign = useAction((username: string) => api.post(`${base}/${shift.shiftId}/employees`, { username, role }), 'Assigned');

  return (
    <>
      <Select aria-label="Role in the shift" value={role} onChange={(e) => setRole(e.target.value)}>
        {shift.requirements.map((r) => <option key={r.role} value={r.role}>{roleName(r.role)} ({r.assigned}/{r.required})</option>)}
      </Select>
      {candidates.error ? (
        <ErrorState error={candidates.error} retry={candidates.refetch} />
      ) : !candidates.data ? (
        <Skeleton className="mt-3 h-32" />
      ) : candidates.data.length === 0 ? (
        <p className="mt-3 text-sm text-muted">No employee of this branch holds this role.</p>
      ) : (
        <ul className="mt-3 divide-y divide-line">
          {candidates.data.map((c) => (
            <li key={c.username} className="flex items-center justify-between gap-3 py-2 text-sm">
              <span>
                <span className="block font-semibold">{c.fullName}</span>
                <span className="flex flex-wrap items-center gap-1 text-xs text-muted">
                  <Badge tone={c.available ? 'ok' : 'warn'}>{c.available ? 'Available' : 'Did not offer this shift'}</Badge>
                  {c.weeklyShifts} shifts this week
                </span>
              </span>
              <Button size="sm" variant="secondary" disabled={c.assigned || assign.isPending} onClick={() => assign.mutate(c.username)}>
                {c.assigned ? 'Assigned' : 'Assign'}
              </Button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

function ShiftSettings({ shift, base, onDone }: { shift: Shift; base: string; onDone: () => void }) {
  const roles = useApi<RoleRow[]>('/employees/roles');
  const [start, setStart] = useState(formatTime(shift.startTime));
  const [end, setEnd] = useState(formatTime(shift.endTime));
  const [closed, setClosed] = useState(shift.closed);
  const [role, setRole] = useState('');
  const [amount, setAmount] = useState('1');
  const save = useAction(() => api.put(`${base}/${shift.shiftId}`, { startTime: start, endTime: end, closed }), 'Shift saved');
  const require = useAction(() => api.put(`${base}/${shift.shiftId}/requirements/${encodeURIComponent(role)}`, { amount: Number(amount) }), 'Requirement saved');

  return (
    <div className="space-y-5">
      <form className="grid grid-cols-2 gap-3" onSubmit={(e) => { e.preventDefault(); save.mutate(undefined, { onSuccess: onDone }); }}>
        <label className="text-sm font-semibold">Start<input type="time" required value={start} onChange={(e) => setStart(e.target.value)} className="mt-1 h-10 w-full rounded-lg border border-line bg-surface px-3 font-normal" /></label>
        <label className="text-sm font-semibold">End<input type="time" required value={end} onChange={(e) => setEnd(e.target.value)} className="mt-1 h-10 w-full rounded-lg border border-line bg-surface px-3 font-normal" /></label>
        <label className="flex items-center gap-2 text-sm"><input type="checkbox" className="size-4 accent-brand" checked={closed} onChange={(e) => setClosed(e.target.checked)} /> The branch is closed</label>
        <Button type="submit" loading={save.isPending}>Save shift</Button>
      </form>
      <form className="flex items-end gap-2 border-t border-line pt-4" onSubmit={(e) => { e.preventDefault(); if (role) require.mutate(); }}>
        <label className="flex-1 text-sm font-semibold">Required role
          <Select className="mt-1 font-normal" value={role} onChange={(e) => {
            setRole(e.target.value);
            setAmount(String(shift.requirements.find((r) => r.role === e.target.value)?.required ?? 1));
          }}>
            <option value="">Choose…</option>
            {roles.data?.map((r) => <option key={r.name} value={r.name}>{roleName(r.name)}</option>)}
          </Select>
        </label>
        <label className="w-20 text-sm font-semibold">Amount
          <input type="number" min={0} max={50} value={amount} onChange={(e) => setAmount(e.target.value)} className="mt-1 h-10 w-full rounded-lg border border-line bg-surface px-3 font-normal" />
        </label>
        <Button type="submit" variant="secondary" disabled={!role} loading={require.isPending}>Set</Button>
      </form>
    </div>
  );
}
