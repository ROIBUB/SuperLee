import { Check } from 'lucide-react';
import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { useUser } from '@/auth/context';
import { Badge, Card, EmptyState, ErrorState, Facts, PageHeader, Select, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Branch, DriverOption, TruckOption, WaitingOrder } from '@/lib/types';
import { cn, formatDay, formatKg } from '@/lib/utils';

const STEPS = ['Orders', 'Date & shift', 'Truck', 'Driver', 'Review'];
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
  const drivers = useApi<DriverOption[]>(`/deliveries/planning/drivers?${at}&truck=${encodeURIComponent(truck)}`, step >= 3 && !!truck);
  const chosenTruck = trucks.data?.find((t) => t.licensePlate === truck);
  const chosenDriver = drivers.data?.find((d) => d.username === driver);

  // Leaves the page before the lists are loaded again: the planned orders are no longer waiting
  const plan = useAction(async () => {
    const { id } = await api.post<{ id: number }>('/deliveries', {
      sourceBranchId: source, date: chosenDate, shift, truck, driver,
      orders: orders.map((o) => ({ branchId: o.branchId, orderId: o.orderId })),
    });
    navigate(`/logistics/deliveries/${id}`);
  }, 'Delivery planned');

  const sourceHasOrder = orders.some((o) => o.branchId === source);
  const ready = [orders.length > 0 && sourceHasOrder, !!chosenDate, !!chosenTruck, !!chosenDriver, true][step];

  if (waiting.error) return <ErrorState error={waiting.error} retry={waiting.refetch} />;

  return (
    <>
      <PageHeader title="Plan a delivery" />
      <ol className="mb-4 flex flex-wrap gap-2 text-sm" aria-label="Steps">
        {STEPS.map((label, i) => (
          <li key={label} aria-current={i === step ? 'step' : undefined}
            className={cn('flex items-center gap-2 rounded-full border border-line px-3 py-1', i === step && 'border-brand bg-brand text-on-brand', i < step && 'bg-sage')}>
            {i < step ? <Check className="size-4" aria-hidden /> : <span>{i + 1}.</span>} {label}
          </li>
        ))}
      </ol>

      <Card>
        {orders.length > 0 && (
          <p className="mb-3 text-sm" role="status">
            <strong>{orders.length}</strong> orders selected · total weight <strong>{formatKg(weight)}</strong>
            {chosenTruck && step >= 2 && <> of {formatKg(chosenTruck.capacity)} allowed</>}
          </p>
        )}

        {step === 0 && (!waiting.data ? <Skeleton className="h-48" /> : waiting.data.length === 0 ? (
          <EmptyState title="No order is waiting for a delivery">Orders of suppliers without their own transport appear here.</EmptyState>
        ) : (
          <>
            <label className="mb-3 block max-w-xs text-sm font-semibold">Departure branch
              <Select className="mt-1 font-normal" value={source} onChange={(e) => { setSource(Number(e.target.value)); setTruck(''); setDriver(''); }}>
                {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.city}</option>)}
              </Select>
            </label>
            <ul className="divide-y divide-line">
              {waiting.data.map((o) => (
                <li key={keyOf(o)}>
                  <label className="flex items-center gap-3 py-2 text-sm">
                    <input type="checkbox" className="size-4 accent-brand" disabled={!o.possibleDates.length} checked={selected.includes(keyOf(o))}
                      onChange={(e) => { setSelected(e.target.checked ? [...selected, keyOf(o)] : selected.filter((k) => k !== keyOf(o))); setTruck(''); setDriver(''); }} />
                    <span className="flex-1">
                      <span className="font-semibold">Order #{o.orderId}</span> · {o.supplierName} to {o.branchCity}
                      <span className="block text-xs text-muted">Area {o.shipmentArea} · {o.possibleDates.length ? `possible: ${o.possibleDates.map(formatDay).join(', ')}` : 'no supply day in the coming two weeks'}</span>
                    </span>
                    {o.overdue && <Badge tone="danger">Overdue</Badge>}
                    <span className="tabular-nums">{formatKg(o.weight)}</span>
                  </label>
                </li>
              ))}
            </ul>
            {orders.length > 0 && !sourceHasOrder && <p role="alert" className="mt-2 text-sm text-warn">Select at least one order of the departure branch.</p>}
          </>
        ))}

        {step === 1 && (dates.length === 0 ? (
          <EmptyState title="The selected suppliers have no common supply day">Go back and select orders that can be supplied together.</EmptyState>
        ) : (
          <div className="grid max-w-md gap-3 sm:grid-cols-2">
            <label className="text-sm font-semibold">Date
              <Select className="mt-1 font-normal" value={chosenDate} onChange={(e) => { setDate(e.target.value); setTruck(''); setDriver(''); }}>
                <option value="">Choose…</option>
                {dates.map((d) => <option key={d} value={d}>{formatDay(d)}</option>)}
              </Select>
            </label>
            <label className="text-sm font-semibold">Shift
              <Select className="mt-1 font-normal" value={shift} onChange={(e) => { setShift(e.target.value); setTruck(''); setDriver(''); }}>
                <option value="MORNING">Morning</option>
                <option value="EVENING">Evening</option>
              </Select>
            </label>
          </div>
        ))}

        {step === 2 && (trucks.error ? <ErrorState error={trucks.error} retry={trucks.refetch} /> : !trucks.data ? <Skeleton className="h-48" /> : (
          <Choices name="Truck" value={truck} onChange={(v) => { setTruck(v); setDriver(''); }}
            empty="There are no trucks"
            options={trucks.data.map((t) => {
              const problem = t.bookedBy !== null ? `Booked by delivery #${t.bookedBy}` : t.capacity < weight ? 'Too small for this load'
                : t.matchingDrivers === 0 ? `No free driver with licence ${t.requiredLicense} in this shift` : null;
              return {
                value: t.licensePlate, title: `${t.licensePlate} · ${t.model}`,
                detail: `Carries ${formatKg(t.capacity)} · licence ${t.requiredLicense} · ${t.matchingDrivers} matching drivers`, problem,
              };
            })} />
        ))}

        {step === 3 && (drivers.error ? <ErrorState error={drivers.error} retry={drivers.refetch} /> : !drivers.data ? <Skeleton className="h-48" /> : (
          <Choices name="Driver" value={driver} onChange={setDriver} empty="No driver with this licence works in the shift"
            options={drivers.data.map((d) => ({ value: d.username, title: d.fullName, detail: `Licences ${d.licenses}`, problem: d.booked ? 'Already drives in this shift' : null }))} />
        ))}

        {step === 4 && (
          <Facts items={[
            ['Departure', branches.data?.find((b) => b.id === source)?.city],
            ['Date', `${formatDay(chosenDate)}, ${shift === 'MORNING' ? 'morning' : 'evening'}`],
            ['Truck', chosenTruck?.licensePlate], ['Driver', chosenDriver?.fullName],
            ['Weight', `${formatKg(weight)} of ${formatKg(chosenTruck?.capacity)}`],
            ['Orders', orders.map((o) => `#${o.orderId} ${o.branchCity}`).join(', ')],
          ]} />
        )}

        <div className="mt-5 flex justify-between">
          <Button variant="secondary" disabled={step === 0} onClick={() => setStep(step - 1)}>Back</Button>
          {step < 4 ? (
            <Button disabled={!ready} onClick={() => setStep(step + 1)}>Continue</Button>
          ) : (
            <Button loading={plan.isPending} onClick={() => plan.mutate()}>
              Confirm delivery
            </Button>
          )}
        </div>
      </Card>
    </>
  );
}

function Choices({ name, value, onChange, options, empty }: {
  name: string;
  value: string;
  onChange: (value: string) => void;
  options: { value: string; title: string; detail: string; problem: string | null }[];
  empty: string;
}) {
  if (!options.length) return <EmptyState title={empty} />;
  return (
    <fieldset className="grid gap-2 sm:grid-cols-2">
      <legend className="sr-only">{name}</legend>
      {options.map((o) => (
        <label key={o.value} className={cn('flex gap-3 rounded-lg border border-line p-3 text-sm', value === o.value && 'border-brand bg-surface-2', o.problem && 'opacity-60')}>
          <input type="radio" name={name} className="mt-0.5 accent-brand" checked={value === o.value} disabled={!!o.problem} onChange={() => onChange(o.value)} />
          <span>
            <span className="block font-semibold">{o.title}</span>
            <span className="block text-xs text-muted">{o.detail}</span>
            {o.problem && <span className="block text-xs font-semibold text-warn">{o.problem}</span>}
          </span>
        </label>
      ))}
    </fieldset>
  );
}
