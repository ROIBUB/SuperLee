import { Plus } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import { useUser } from '@/auth/context';
import { BackLink } from '@/components/BackLink';
import { Badge, Card, CardTitle, EmptyState, ErrorState, Facts, PageHeader, Select, Skeleton, StatusBadge } from '@/components/ui/basics';
import { Button, buttonStyles } from '@/components/ui/button';
import { ConfirmButton, Dialog } from '@/components/ui/dialog';
import { FormButton } from '@/components/ui/form';
import { DatePicker } from '@/components/ui/date-picker';
import { ClearFilters, DataTable, LocalTable, ResultCount, SearchInput, Toolbar } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Delivery, DeliveryDetails, Driver, DriverOption, Page, Truck, TruckOption, WaitingOrder } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { formatDate, formatKg, formatTime, humanize } from '@/lib/utils';
import { Table } from '../inventory/products';

const STATUSES = ['DRAFT', 'PLANNED', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED'];
const shiftName = (shiftId: number | null) => (shiftId == null ? '—' : shiftId % 2 === 0 ? 'Morning' : 'Evening');

export function DeliveriesPage() {
  const list = useListState('id,desc');
  const navigate = useNavigate();
  const deliveries = useApi<Page<Delivery>>(`/deliveries${query({
    search: list.get('search'), status: list.get('status'), from: list.get('from'), to: list.get('to'), sort: list.sort, page: list.page,
  })}`);

  return (
    <>
      <PageHeader title="Deliveries" actions={<Link className={buttonStyles()} to="/logistics/plan"><Plus /> Plan a delivery</Link>} />
      <Toolbar>
        <SearchInput label="Search driver, truck or city" value={list.get('search')} onChange={(v) => list.set('search', v)} />
        <Select aria-label="Status" value={list.get('status')} onChange={(e) => list.set('status', e.target.value)}>
          <option value="">All statuses</option>
          {STATUSES.map((s) => <option key={s} value={s}>{humanize(s)}</option>)}
        </Select>
        {(['from', 'to'] as const).map((key) => (
          <label key={key} className="text-sm font-semibold">{humanize(key)}
            <DatePicker aria-label={humanize(key)} value={list.get(key)} onChange={(v) => list.set(key, v)} className="ml-2 w-44 font-normal" />
          </label>
        ))}
        <ClearFilters active={list.filtered} onClick={list.clear} />
        <ResultCount total={deliveries.data?.total} />
      </Toolbar>
      <DataTable rows={deliveries.data?.items} loading={deliveries.isLoading} error={deliveries.error} retry={deliveries.refetch} empty="No deliveries match these filters"
        sort={list.sort} onSort={(v) => list.set('sort', v)} page={deliveries.data} onPage={(v) => list.set('page', String(v))}
        onRowClick={(d) => navigate(`/logistics/deliveries/${d.id}`)}
        columns={[
          { header: 'Delivery', meta: { sort: 'id' }, cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/logistics/deliveries/${row.original.id}`}>#{row.original.id}</Link> },
          { header: 'Date', meta: { sort: 'deliveryDate' }, cell: ({ row }) => `${formatDate(row.original.deliveryDate)} · ${shiftName(row.original.shiftId)}` },
          { header: 'From', meta: { sort: 'sourceCity' }, cell: ({ row }) => row.original.sourceCity },
          { header: 'Truck', meta: { sort: 'truck' }, cell: ({ row }) => row.original.truck ?? '—' },
          { header: 'Driver', meta: { sort: 'driverName' }, cell: ({ row }) => row.original.driverName ?? '—' },
          { header: 'Arrived', meta: { align: 'right' }, cell: ({ row }) => `${row.original.arrivedCount} / ${row.original.orderCount}` },
          { header: 'Status', meta: { sort: 'status' }, cell: ({ row }) => <StatusBadge status={row.original.status} /> },
        ]} />
    </>
  );
}

export function DeliveryPage() {
  const { id } = useParams();
  const user = useUser();
  const path = `/deliveries/${id}`;
  const { data, error, refetch } = useApi<DeliveryDetails>(path);
  const [adding, setAdding] = useState(false);
  const [changing, setChanging] = useState(false);
  const dispatch = useAction(() => api.post(`${path}/dispatch`), 'The truck has left');
  const arrive = useAction((branchId: number) => api.post(`${path}/arrivals`, { branchId }), 'Arrival recorded');
  const complete = useAction(() => api.post(`${path}/completion`), 'Delivery completed');
  const cancel = useAction(() => api.post(`${path}/cancellation`), 'Delivery cancelled');
  const removeOrder = useAction((o: { branchId: number; orderId: number }) => api.delete(`${path}/orders/${o.branchId}/${o.orderId}`), 'Order removed from the delivery');

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!data) return <Skeleton className="h-64" />;
  const d = data.delivery;
  const open = d.status === 'DRAFT' || d.status === 'PLANNED';
  const moving = d.status === 'IN_TRANSIT';
  const branches = [...new Map(data.orders.map((o) => [o.branchId, o])).values()];

  return (
    <>
      <BackLink to="/logistics/deliveries" label="Deliveries" />
      <PageHeader title={`Delivery #${d.id}`} description={<>{formatDate(d.deliveryDate)}, {shiftName(d.shiftId)} · <StatusBadge status={d.status} /></>}
        actions={
          <>
            {d.status === 'PLANNED' && (
              <ConfirmButton label="Dispatch" variant="primary" title="The truck leaves now?" description="Orders cannot be changed afterwards." onConfirm={() => dispatch.mutateAsync()} />
            )}
            {moving && (
              <ConfirmButton label="Complete delivery" variant="primary" title="Complete the delivery?" description="The truck and the driver are released." onConfirm={() => complete.mutateAsync()} />
            )}
            {open && (
              <ConfirmButton label="Cancel delivery" title="Cancel this delivery?" description="Its orders wait for a new delivery." confirmLabel="Cancel delivery" onConfirm={() => cancel.mutateAsync()} />
            )}
          </>
        }
      />
      <Card className="mb-4">
        <Facts items={[
          ['From', d.sourceCity], ['Truck', d.truck ?? 'Not assigned'], ['Driver', d.driverName ?? 'Not assigned'],
          ['Load', `${formatKg(d.ordersWeight)}${d.truckCapacity ? ` of ${formatKg(d.truckCapacity)}` : ''}`],
          ['Departed', formatTime(d.departureTime)], ['Arrived', formatTime(d.arrivalTime)],
        ]} />
        {open && <Button className="mt-4" variant="secondary" size="sm" onClick={() => setChanging(true)}>{d.driver ? 'Change truck or driver' : 'Assign truck and driver'}</Button>}
      </Card>

      {moving && (
        <Card className="mb-4">
          <CardTitle>Arrivals</CardTitle>
          <ul className="divide-y divide-line">
            {branches.map((b) => {
              const arrived = data.orders.filter((o) => o.branchId === b.branchId).every((o) => o.status === 'ARRIVED');
              return (
                <li key={b.branchId} className="flex items-center justify-between gap-3 py-2 text-sm">
                  {b.branchCity}
                  {arrived ? <Badge tone="ok">Arrived</Badge> : (
                    <Button size="sm" variant="secondary" disabled={arrive.isPending} onClick={() => arrive.mutate(b.branchId)}>Report arrival</Button>
                  )}
                </li>
              );
            })}
          </ul>
        </Card>
      )}

      <Card>
        <CardTitle action={open && <Button variant="secondary" size="sm" onClick={() => setAdding(true)}><Plus /> Add order</Button>}>Orders</CardTitle>
        <Table head={['Order', 'Branch', 'Supplier', 'Weight', 'Status', '']} empty="No orders"
          rows={data.orders.map((o) => [
            o.branchId === user.branchId
              ? <Link key="o" className="font-semibold text-brand underline" to={`/orders/${o.orderId}`}>#{o.orderId}</Link>
              : <span key="o" className="font-semibold">#{o.orderId}</span>,
            o.branchCity, o.supplierName, formatKg(o.weight), <StatusBadge key="s" status={o.status} />,
            open && data.orders.length > 1 && (
              <ConfirmButton key="r" label="Remove" size="sm" variant="ghost" title={`Remove order #${o.orderId}?`} description="It waits for a new delivery."
                onConfirm={() => removeOrder.mutateAsync(o)} />
            ),
          ])} />
      </Card>

      <Dialog title="Add an order" open={adding} onOpenChange={setAdding} drawer>
        {adding && <AddOrder delivery={d} />}
      </Dialog>
      <Dialog title="Truck and driver" open={changing} onOpenChange={setChanging}>
        {changing && <ChangeDriver delivery={d} onDone={() => setChanging(false)} />}
      </Dialog>
    </>
  );
}

function AddOrder({ delivery }: { delivery: Delivery }) {
  const waiting = useApi<WaitingOrder[]>('/deliveries/waiting-orders');
  const add = useAction((o: { branchId: number; orderId: number }) => api.post(`/deliveries/${delivery.id}/orders`, o), 'Order added');
  const possible = waiting.data?.filter((o) => o.possibleDates.includes(delivery.deliveryDate));
  if (!possible) return <Skeleton className="h-32" />;
  if (!possible.length) return <EmptyState title="No waiting order can be supplied on this day" />;
  return (
    <ul className="divide-y divide-line">
      {possible.map((o) => (
        <li key={`${o.branchId}-${o.orderId}`} className="flex items-center justify-between gap-3 py-2 text-sm">
          <span>#{o.orderId} · {o.supplierName} to {o.branchCity} · {formatKg(o.weight)}</span>
          <Button size="sm" variant="secondary" disabled={add.isPending} onClick={() => add.mutate({ branchId: o.branchId, orderId: o.orderId })}>Add</Button>
        </li>
      ))}
    </ul>
  );
}

function ChangeDriver({ delivery, onDone }: { delivery: Delivery; onDone: () => void }) {
  const [truck, setTruck] = useState(delivery.truck ?? '');
  const [driver, setDriver] = useState(delivery.driver ?? '');
  const at = `branchId=${delivery.sourceBranchId}&date=${delivery.deliveryDate}&shift=${(delivery.shiftId ?? 0) % 2 === 0 ? 'MORNING' : 'EVENING'}`;
  const trucks = useApi<TruckOption[]>(`/deliveries/planning/trucks?${at}`);
  const drivers = useApi<DriverOption[]>(`/deliveries/planning/drivers?${at}&truck=${encodeURIComponent(truck)}`, !!truck);
  const save = useAction(() => api.put(`/deliveries/${delivery.id}/driver`, { truck, driver }), 'Saved');

  return (
    <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); save.mutate(undefined, { onSuccess: onDone }); }}>
      <label className="block text-sm font-semibold">Truck
        <Select className="mt-1 font-normal" value={truck} onChange={(e) => { setTruck(e.target.value); setDriver(''); }}>
          <option value="">Choose…</option>
          {trucks.data?.map((t) => (
            <option key={t.licensePlate} value={t.licensePlate}
              disabled={(t.bookedBy !== null && t.bookedBy !== delivery.id) || t.capacity < delivery.ordersWeight}>
              {t.licensePlate} · {t.model} · {formatKg(t.capacity)}
            </option>
          ))}
        </Select>
      </label>
      <label className="block text-sm font-semibold">Driver
        <Select className="mt-1 font-normal" value={driver} onChange={(e) => setDriver(e.target.value)}>
          <option value="">Choose…</option>
          {drivers.data?.map((d) => (
            <option key={d.username} value={d.username} disabled={d.booked && d.username !== delivery.driver}>{d.fullName} ({d.licenses})</option>
          ))}
        </Select>
      </label>
      <div className="flex justify-end"><Button type="submit" disabled={!truck || !driver} loading={save.isPending}>Save</Button></div>
    </form>
  );
}

export function TrucksPage() {
  const trucks = useApi<Truck[]>('/trucks');
  const add = useAction((v: object) => api.post('/trucks', v), 'Truck added');
  const remove = useAction((plate: string) => api.delete(`/trucks/${encodeURIComponent(plate)}`), 'Truck removed');
  const weight = z.coerce.number<string>().min(1, 'At least 1').max(100000);

  return (
    <>
      <PageHeader title="Trucks"
        actions={
          <FormButton label="Add truck" icon={<Plus />} submitLabel="Add"
            schema={z.object({
              licensePlate: z.string().regex(/^[A-Za-z0-9-]{3,15}$/, '3 to 15 letters, digits or dashes'), model: z.string().trim().min(1, 'Required').max(100),
              requiredLicense: z.string().min(1, 'Required'), truckWeight: weight, maxWeight: weight,
            }).refine((v) => v.maxWeight > v.truckWeight, { path: ['maxWeight'], message: 'More than the empty truck' })}
            defaultValues={{ licensePlate: '', model: '', requiredLicense: '', truckWeight: '', maxWeight: '' }}
            fields={[
              { name: 'licensePlate', label: 'Licence plate' }, { name: 'model', label: 'Model' },
              { name: 'requiredLicense', label: 'Required licence', type: 'select', options: ['A', 'B', 'C', 'C1', 'D'].map((v) => ({ value: v, label: v })), wide: true },
              { name: 'truckWeight', label: 'Empty weight (kg)', type: 'number' }, { name: 'maxWeight', label: 'Maximum weight (kg)', type: 'number' },
            ]}
            onSubmit={(v) => add.mutateAsync(v)} />
        }
      />
      <LocalTable rows={trucks.data} loading={trucks.isLoading} error={trucks.error} retry={trucks.refetch} empty="No trucks"
        search={(t) => `${t.licensePlate} ${t.model}`} searchLabel="Search plate or model"
        filters={[
          { label: 'Licence', options: [...new Set(trucks.data?.map((t) => t.requiredLicense))].sort().map((l) => ({ value: l, label: l })), match: (t, v) => t.requiredLicense === v },
          { label: 'Use', options: [{ value: 'busy', label: 'Has open deliveries' }, { value: 'free', label: 'No open delivery' }], match: (t, v) => (v === 'busy') === t.openDeliveries > 0 },
        ]}
        columns={[
          { header: 'Plate', meta: { sort: 'plate', value: (t: Truck) => t.licensePlate }, cell: ({ row }) => <span className="font-semibold">{row.original.licensePlate}</span> },
          { header: 'Model', accessorKey: 'model', meta: { sort: 'model', value: (t: Truck) => t.model } },
          { header: 'Licence', accessorKey: 'requiredLicense' },
          { header: 'Load capacity', meta: { align: 'right', sort: 'capacity', value: (t: Truck) => t.capacity }, cell: ({ row }) => formatKg(row.original.capacity) },
          { header: 'Open deliveries', meta: { align: 'right', sort: 'open', value: (t: Truck) => t.openDeliveries }, cell: ({ row }) => row.original.openDeliveries },
          { header: 'Next', cell: ({ row }) => formatDate(row.original.nextDelivery) },
          {
            id: 'actions', header: '',
            cell: ({ row }) => (
              <ConfirmButton label="Remove" size="sm" variant="ghost" title={`Remove truck ${row.original.licensePlate}?`} description="A truck with open deliveries cannot be removed."
                onConfirm={() => remove.mutateAsync(row.original.licensePlate)} />
            ),
          },
        ]} />
    </>
  );
}

export function DriversPage() {
  const drivers = useApi<Driver[]>('/drivers');
  const request = useAction(() => api.post('/drivers/requests'), 'The HR manager was told how many drivers next week needs');
  return (
    <>
      <PageHeader title="Drivers" actions={<Button loading={request.isPending} onClick={() => request.mutate()}>Request drivers for next week</Button>} />
      <LocalTable rows={drivers.data} loading={drivers.isLoading} error={drivers.error} retry={drivers.refetch} empty="No drivers"
        search={(d) => d.fullName} searchLabel="Search drivers"
        filters={[
          { label: 'Branch', options: [...new Set(drivers.data?.map((d) => d.branchCity))].sort().map((c) => ({ value: c, label: c })), match: (d, v) => d.branchCity === v },
          { label: 'Licence', options: ['A', 'B', 'C', 'C1', 'D'].map((l) => ({ value: l, label: l })), match: (d, v) => !!d.licenses?.split(',').includes(v) },
        ]}
        columns={[
          { header: 'Driver', meta: { sort: 'name', value: (d: Driver) => d.fullName }, cell: ({ row }) => <span className="font-semibold">{row.original.fullName}</span> },
          { header: 'Branch', accessorKey: 'branchCity', meta: { sort: 'branch', value: (d: Driver) => d.branchCity } },
          { header: 'Licences', cell: ({ row }) => row.original.licenses ?? '—' },
          { header: 'Shifts this week', meta: { align: 'right' }, cell: ({ row }) => row.original.shiftsThisWeek },
          { header: 'Next week', meta: { align: 'right', sort: 'next', value: (d: Driver) => d.shiftsNextWeek }, cell: ({ row }) => row.original.shiftsNextWeek },
          { header: 'Open deliveries', meta: { align: 'right' }, cell: ({ row }) => row.original.openDeliveries },
        ]} />
    </>
  );
}
