import { Check, ClipboardList, Package, Truck, UserRound, CalendarDays, X } from 'lucide-react';
import { useState, type ReactNode } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { useUser } from '@/auth/context';
import { Badge, Card, EmptyState, ErrorState, Facts, PageHeader, Select, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { LocalTable } from '@/components/ui/table';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Branch, DriverOption, TruckOption, WaitingOrder } from '@/lib/types';
import { cn, formatDay, formatKg } from '@/lib/utils';

const STEPS = [
  { label: 'Orders', icon: Package },
  { label: 'Date & shift', icon: CalendarDays },
  { label: 'Truck', icon: Truck },
  { label: 'Driver', icon: UserRound },
  { label: 'Review', icon: ClipboardList },
];
const keyOf = (o: { branchId: number; orderId: number }) => `${o.branchId}:${o.orderId}`;

export function PlanDeliveryPage() {
  const user = useUser();
  const navigate = useNavigate();
  const [search] = useSearchParams();
  const waiting = useApi<WaitingOrder[]>('/deliveries/waiting-orders');
  const branches = useApi<Branch[]>('/employees/branches');
  const [step, setStep] = useState(0);
  const [selected, setSelected] = useState<string[]>([]);
  const [source, setSource] = useState(Number(search.get('branch')) || user.branchId);
  const [date, setDate] = useState('');
  const [shift, setShift] = useState('MORNING');
  const [truck, setTruck] = useState('');
  const [driver, setDriver] = useState('');

  const orders = waiting.data?.filter((o) => selected.includes(keyOf(o))) ?? [];
  const weight = orders.reduce((sum, o) => sum + o.weight, 0);
  // Every order must be supplied on the chosen day
  const dates = orders.length ? orders[0].possibleDates.filter((d) => orders.every((o) => o.possibleDates.includes(d))) : [];
  const chosenDate = dates.includes(date) ? date : '';
  const at = `branchId=${source}&date=${chosenDate}&shift=${shift}`;
  const trucks = useApi<TruckOption[]>(`/deliveries/planning/trucks?${at}`, step >= 2 && !!chosenDate);
  // A choice stays when the user goes back, and counts only while it is still possible
  const chosenTruck = trucks.data?.find((t) => t.licensePlate === truck && !truckProblem(t, weight));
  const drivers = useApi<DriverOption[]>(`/deliveries/planning/drivers?${at}&truck=${encodeURIComponent(truck)}`, step >= 3 && !!chosenTruck);
  const chosenDriver = chosenTruck && drivers.data?.find((d) => d.username === driver && !d.booked);

  // Leaves the page before the lists are loaded again: the planned orders are no longer waiting
  const plan = useAction(async () => {
    const { id } = await api.post<{ id: number }>('/deliveries', {
      sourceBranchId: source, date: chosenDate, shift, truck, driver,
      orders: orders.map((o) => ({ branchId: o.branchId, orderId: o.orderId })),
    });
    navigate(`/logistics/deliveries/${id}`);
  }, 'Delivery planned');

  const sourceHasOrder = orders.some((o) => o.branchId === source);
  const done = [orders.length > 0 && sourceHasOrder, !!chosenDate, !!chosenTruck, !!chosenDriver, false];
  // A step opens when all the steps before it are complete
  const reachable = (index: number) => done.slice(0, index).every(Boolean);
  const toggle = (key: string, on: boolean) => setSelected((current) => (on ? [...current, key] : current.filter((k) => k !== key)));
  const sourceCity = branches.data?.find((b) => b.id === source)?.city;

  if (waiting.error) return <ErrorState error={waiting.error} retry={waiting.refetch} />;

  return (
    <>
      <PageHeader title="Plan a delivery" />
      <ol className="relative mb-5 flex overflow-x-clip" aria-label="Steps">
        {STEPS.map(({ label, icon: Icon }, i) => {
          const complete = done[i] && i !== step && reachable(i);
          return (
            <li key={label} aria-current={i === step ? 'step' : undefined} className="relative flex flex-1 flex-col items-center text-center">
              {i > 0 && <span aria-hidden className={cn('absolute top-5 right-1/2 h-0.5 w-full', reachable(i) ? 'bg-brand' : 'bg-line')} />}
              <button type="button" disabled={!reachable(i)} onClick={() => setStep(i)}
                className={cn('relative z-10 flex size-10 items-center justify-center rounded-full border-2 transition-colors',
                  i === step ? 'border-brand bg-brand text-on-brand' : complete ? 'border-brand bg-sage' : reachable(i) ? 'border-brand bg-surface' : 'border-line bg-surface-2 text-muted')}>
                {complete ? <Check className="size-5" aria-hidden /> : <Icon className="size-5" aria-hidden />}
                <span className="sr-only">{label}{complete ? ', completed' : !reachable(i) ? ', not available yet' : ''}</span>
              </button>
              <span aria-hidden className={cn('mt-1.5 text-xs sm:text-sm', i === step ? 'font-semibold' : 'text-muted', i !== step && 'max-sm:sr-only')}>{label}</span>
            </li>
          );
        })}
      </ol>

      <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,1fr)_18rem]">
        <div className="min-w-0">
          {step === 0 && (!waiting.data ? <Skeleton className="h-48" /> : waiting.data.length === 0 ? (
            <Card><EmptyState title="No order is waiting for a delivery">Orders of suppliers without their own transport appear here.</EmptyState></Card>
          ) : (
            <>
              <label className="mb-3 block max-w-xs text-sm font-semibold">Departure branch
                <Select className="mt-1 font-normal" value={source} onChange={(e) => setSource(Number(e.target.value))}>
                  {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.city}</option>)}
                </Select>
              </label>
              <OrderTable orders={waiting.data} selected={selected} onToggle={toggle} />
              {orders.length > 0 && !sourceHasOrder && <p role="alert" className="mt-2 text-sm font-semibold text-warn">Select at least one order of the departure branch ({sourceCity}).</p>}
            </>
          ))}

          {step === 1 && (
            <Card>
              {dates.length === 0 ? (
                <EmptyState title="The selected suppliers have no common supply day">Go back and select orders that can be supplied together.</EmptyState>
              ) : (
                <div className="grid max-w-md gap-3 sm:grid-cols-2">
                  <label className="text-sm font-semibold">Date
                    <Select aria-label="Date" className="mt-1 font-normal" value={chosenDate} onChange={(e) => setDate(e.target.value)}>
                      <option value="">Choose…</option>
                      {dates.map((d) => <option key={d} value={d}>{formatDay(d)}</option>)}
                    </Select>
                  </label>
                  <label className="text-sm font-semibold">Shift
                    <Select aria-label="Shift" className="mt-1 font-normal" value={shift} onChange={(e) => setShift(e.target.value)}>
                      <option value="MORNING">Morning</option>
                      <option value="EVENING">Evening</option>
                    </Select>
                  </label>
                  <p className="text-xs text-muted sm:col-span-2">Only days on which every selected supplier can supply are listed.</p>
                </div>
              )}
            </Card>
          )}

          {step === 2 && (trucks.error ? <ErrorState error={trucks.error} retry={trucks.refetch} /> : !trucks.data ? <Skeleton className="h-48" /> : (
            <Choices name="Truck" value={chosenTruck?.licensePlate ?? ''} onChange={setTruck}
              empty="There are no trucks"
              options={trucks.data.map((t) => ({
                value: t.licensePlate, title: `${t.licensePlate} · ${t.model}`,
                detail: `Carries ${formatKg(t.capacity)} · licence ${t.requiredLicense} · ${t.matchingDrivers} matching drivers`,
                problem: truckProblem(t, weight),
                meter: <LoadMeter weight={weight} capacity={t.capacity} />,
              }))} />
          ))}

          {step === 3 && (drivers.error ? <ErrorState error={drivers.error} retry={drivers.refetch} /> : !drivers.data ? <Skeleton className="h-48" /> : (
            <>
              <p className="mb-2 text-sm text-muted">Listed are the drivers who hold licence {chosenTruck?.requiredLicense} and work in this shift.</p>
              <Choices name="Driver" value={chosenDriver ? chosenDriver.username : ''} onChange={setDriver} empty="No driver with this licence works in the shift"
                options={drivers.data.map((d) => ({ value: d.username, title: d.fullName, detail: `Licences ${d.licenses}`, problem: d.booked ? 'Already drives in this shift' : null }))} />
            </>
          ))}

          {step === 4 && (
            <Card>
              <Facts items={[
                ['Departure', sourceCity],
                ['Date', `${formatDay(chosenDate)}, ${shift === 'MORNING' ? 'morning' : 'evening'}`],
                ['Truck', chosenTruck?.licensePlate], ['Driver', chosenDriver ? chosenDriver.fullName : undefined],
                ['Weight', `${formatKg(weight)} of ${formatKg(chosenTruck?.capacity)}`],
                ['Orders', orders.map((o) => `#${o.orderId} ${o.branchCity}`).join(', ')],
              ]} />
              <p className="mt-3 text-xs text-muted">The server checks the truck, the driver, the weight and the dates again when you confirm.</p>
            </Card>
          )}
        </div>

        <aside aria-label="Selection summary" className="rounded-xl border border-line bg-surface p-4 text-sm xl:sticky xl:top-20">
          <h2 className="font-display font-semibold">Selection</h2>
          <p role="status" className="mt-1">
            <strong>{orders.length}</strong> {orders.length === 1 ? 'order' : 'orders'} selected · total weight <strong>{formatKg(weight)}</strong>
          </p>
          {chosenTruck && <LoadMeter weight={weight} capacity={chosenTruck.capacity} />}
          {orders.length > 0 && (
            <ul className="mt-2 max-h-40 divide-y divide-line overflow-y-auto">
              {orders.map((o) => (
                <li key={keyOf(o)} className="flex items-center gap-2 py-1">
                  <span className="min-w-0 flex-1 truncate">#{o.orderId} · {o.branchCity}</span>
                  <span className="text-xs text-muted tabular-nums">{formatKg(o.weight)}</span>
                  <Button variant="ghost" size="icon" className="size-7" aria-label={`Remove order #${o.orderId} ${o.branchCity}`}
                    onClick={() => { toggle(keyOf(o), false); setStep(0); }}><X /></Button>
                </li>
              ))}
            </ul>
          )}
          <dl className="mt-2 space-y-0.5 text-xs text-muted">
            {chosenDate && <div>{formatDay(chosenDate)}, {shift === 'MORNING' ? 'morning' : 'evening'}</div>}
            {chosenTruck && <div>Truck {chosenTruck.licensePlate}</div>}
            {chosenDriver && <div>Driver {chosenDriver.fullName}</div>}
          </dl>
        </aside>
      </div>

      <div className="sticky bottom-0 z-20 -mx-3 mt-4 flex items-center justify-between gap-3 border-t border-line bg-surface px-4 py-3 sm:mx-0 sm:rounded-xl sm:border">
        <Button variant="secondary" disabled={step === 0} onClick={() => setStep(step - 1)}>Back</Button>
        <span className="text-center text-xs text-muted xl:hidden">{orders.length} selected · {formatKg(weight)}</span>
        {step < 4 ? (
          <Button disabled={!done[step]} onClick={() => setStep(step + 1)}>Continue</Button>
        ) : (
          <Button loading={plan.isPending} disabled={!done.slice(0, 4).every(Boolean)} onClick={() => plan.mutate()}>
            Confirm delivery
          </Button>
        )}
      </div>
    </>
  );
}

const truckProblem = (t: TruckOption, weight: number) =>
  t.bookedBy !== null ? `Booked by delivery #${t.bookedBy}`
    : t.capacity < weight ? 'Too small for this load'
      : t.matchingDrivers === 0 ? `No free driver with licence ${t.requiredLicense} in this shift` : null;

function LoadMeter({ weight, capacity }: { weight: number; capacity: number }) {
  const share = capacity > 0 ? Math.round((weight / capacity) * 100) : 0;
  return (
    <span className="mt-1.5 block">
      <span aria-hidden className="block h-1.5 overflow-hidden rounded-full bg-surface-2">
        <span className={cn('block h-full', share > 100 ? 'bg-danger' : 'bg-ok')} style={{ width: `${Math.min(100, share)}%` }} />
      </span>
      <span className="text-xs text-muted">{share}% of {formatKg(capacity)}</span>
    </span>
  );
}

function OrderTable({ orders, selected, onToggle }: { orders: WaitingOrder[]; selected: string[]; onToggle: (key: string, on: boolean) => void }) {
  const values = <V extends string | number>(of: (o: WaitingOrder) => V) =>
    [...new Set(orders.map(of))].sort().map((v) => ({ value: String(v), label: String(v) }));
  return (
    <LocalTable
      stacked rows={orders} pageSize={15}
      rowClass={(o) => selected.includes(keyOf(o)) && 'bg-sage/50'}
      search={(o) => `${o.supplierName} #${o.orderId}`} searchLabel="Search supplier or order"
      filters={[
        { label: 'Destination', options: values((o) => o.branchCity), match: (o, v) => o.branchCity === v },
        { label: 'Area', options: values((o) => o.shipmentArea), match: (o, v) => String(o.shipmentArea) === v },
        { label: 'Urgency', options: [{ value: 'overdue', label: 'Overdue' }], match: (o) => o.overdue },
      ]}
      columns={[
        { header: 'Select', cell: ({ row: { original: o } }) => (
          <input type="checkbox" className="size-5 accent-brand" aria-label={`Select order #${o.orderId} from ${o.supplierName} to ${o.branchCity}`}
            disabled={!o.possibleDates.length} checked={selected.includes(keyOf(o))} onChange={(e) => onToggle(keyOf(o), e.target.checked)} />
        ) },
        { header: 'Order', meta: { sort: 'order', value: (o: WaitingOrder) => o.orderId }, cell: ({ row: { original: o } }) => (
          <span className="font-semibold whitespace-nowrap">#{o.orderId}{o.overdue && <Badge tone="danger" className="ml-2">Overdue</Badge>}</span>
        ) },
        { header: 'Supplier', meta: { sort: 'supplier', value: (o: WaitingOrder) => o.supplierName }, cell: ({ row }) => row.original.supplierName },
        { header: 'Destination', meta: { sort: 'branch', value: (o: WaitingOrder) => o.branchCity }, cell: ({ row }) => row.original.branchCity },
        { header: 'Area', meta: { sort: 'area', value: (o: WaitingOrder) => o.shipmentArea }, cell: ({ row }) => row.original.shipmentArea },
        { header: 'Available dates', meta: { sort: 'dates', value: (o: WaitingOrder) => o.possibleDates.length }, cell: ({ row: { original: o } }) => (
          o.possibleDates.length ? (
            <details>
              <summary className="cursor-pointer whitespace-nowrap">{o.possibleDates.length} {o.possibleDates.length === 1 ? 'date' : 'dates'}</summary>
              <ul className="mt-1 text-xs text-muted">{o.possibleDates.map((d) => <li key={d}>{formatDay(d)}</li>)}</ul>
            </details>
          ) : <span className="text-xs text-muted">No supply day in two weeks</span>
        ) },
        { header: 'Weight', meta: { align: 'right', sort: 'weight', value: (o: WaitingOrder) => o.weight }, cell: ({ row }) => formatKg(row.original.weight) },
      ]}
    />
  );
}

function Choices({ name, value, onChange, options, empty }: {
  name: string;
  value: string;
  onChange: (value: string) => void;
  options: { value: string; title: string; detail: string; problem: string | null; meter?: ReactNode }[];
  empty: string;
}) {
  if (!options.length) return <Card><EmptyState title={empty} /></Card>;
  return (
    <fieldset className="grid gap-2 sm:grid-cols-2">
      <legend className="sr-only">{name}</legend>
      {options.map((o) => (
        <label key={o.value} className={cn('flex gap-3 rounded-lg border border-line bg-surface p-3 text-sm', value === o.value && 'border-brand bg-surface-2', o.problem ? 'border-dashed' : 'cursor-pointer')}>
          <input type="radio" name={name} className="mt-0.5 accent-brand" checked={value === o.value} disabled={!!o.problem} onChange={() => onChange(o.value)} />
          <span className="flex-1">
            <span className="block font-semibold">{o.title}</span>
            <span className="block text-xs text-muted">{o.detail}</span>
            {o.meter}
            {o.problem && <span className="block text-xs font-semibold text-warn">{o.problem}</span>}
          </span>
        </label>
      ))}
    </fieldset>
  );
}
