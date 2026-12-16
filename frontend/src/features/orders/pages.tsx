import { Plus, RefreshCw } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { useAuth } from '@/auth/context';
import { BackLink } from '@/components/BackLink';
import { LinesEditor, type LineValue } from '@/components/LinesEditor';
import { Card, CardTitle, ErrorState, Facts, PageHeader, Select, Skeleton, StatusBadge } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { ConfirmButton, Dialog } from '@/components/ui/dialog';
import { DatePicker } from '@/components/ui/date-picker';
import { ClearFilters, DataTable, LocalTable, ResultCount, SearchInput, Toolbar } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { OrderDetails, Order, Page, PeriodicDetails, PeriodicOrder, Supplier, SupplierDetails } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { formatDate, formatKg, formatMoney, humanize, today } from '@/lib/utils';
import { Table } from '../inventory/products';
import { days } from '../suppliers/pages';

const STAGES = ['OPEN_ORDERS', 'AWAITING_DELIVERY', 'PLANNED', 'IN_TRANSIT', 'READY_TO_RECEIVE', 'RECEIVED'];
const DAY_NAMES = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

/** Chooses a supplier and then the products of its catalog. */
function SupplierLines({ submitLabel, busy, onSubmit, children }: {
  submitLabel: string;
  busy: boolean;
  onSubmit: (supplierId: number, lines: LineValue[]) => void;
  children?: React.ReactNode;
}) {
  const [supplierId, setSupplierId] = useState('');
  const suppliers = useApi<Page<Supplier>>('/suppliers?size=200');
  const supplier = useApi<SupplierDetails>(`/suppliers/${supplierId}`, !!supplierId);
  return (
    <div className="space-y-4">
      <label className="block text-sm font-semibold">Supplier
        <Select className="mt-1 font-normal" value={supplierId} onChange={(e) => setSupplierId(e.target.value)}>
          <option value="">Choose…</option>
          {suppliers.data?.items.filter((s) => s.products > 0).map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
        </Select>
      </label>
      {children}
      {supplierId && (supplier.data ? (
        <LinesEditor key={supplierId} submitLabel={submitLabel} busy={busy}
          options={supplier.data.catalog.map((c) => ({ id: c.productId, label: `${c.productName} · ${formatMoney(c.price)}` }))}
          onSubmit={(lines) => onSubmit(Number(supplierId), lines)} />
      ) : <Skeleton className="h-24" />)}
    </div>
  );
}

export function OrdersPage() {
  const { may } = useAuth();
  const list = useListState('id,desc');
  const navigate = useNavigate();
  const [creating, setCreating] = useState(false);
  const orders = useApi<Page<Order>>(`/orders${query({ search: list.get('search'), stage: list.get('stage'), supplierId: list.get('supplier'), sort: list.sort, page: list.page })}`);
  const create = useAction((v: object) => api.post('/orders', v), 'Order created');

  return (
    <>
      <PageHeader title="Purchase orders" actions={may('ORDERS_MANAGE') && <Button onClick={() => setCreating(true)}><Plus /> New order</Button>} />
      <Toolbar>
        <SearchInput label="Search by supplier or number" value={list.get('search')} onChange={(v) => list.set('search', v)} />
        <Select aria-label="Stage" value={list.get('stage')} onChange={(e) => list.set('stage', e.target.value)}>
          <option value="">All stages</option>
          {STAGES.map((s) => <option key={s} value={s}>{humanize(s)}</option>)}
        </Select>
        <ClearFilters active={list.filtered} onClick={list.clear} />
        <ResultCount total={orders.data?.total} />
      </Toolbar>
      <DataTable rows={orders.data?.items} loading={orders.isLoading} error={orders.error} retry={orders.refetch} empty="No orders match these filters"
        sort={list.sort} onSort={(v) => list.set('sort', v)} page={orders.data} onPage={(v) => list.set('page', String(v))}
        onRowClick={(o) => navigate(`/orders/${o.id}`)}
        columns={[
          { header: 'Order', meta: { sort: 'id' }, cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/orders/${row.original.id}`}>#{row.original.id}</Link> },
          { header: 'Supplier', meta: { sort: 'supplierName' }, cell: ({ row }) => row.original.supplierName },
          { header: 'Type', cell: ({ row }) => humanize(row.original.type) },
          { header: 'Ordered', meta: { sort: 'orderDate' }, cell: ({ row }) => formatDate(row.original.orderDate) },
          { header: 'Units', meta: { sort: 'units', align: 'right' }, cell: ({ row }) => row.original.units },
          { header: 'Total', meta: { sort: 'totalPrice', align: 'right' }, cell: ({ row }) => formatMoney(row.original.totalPrice) },
          { header: 'Stage', meta: { sort: 'stage' }, cell: ({ row }) => <StatusBadge status={row.original.stage} /> },
        ]} />
      <Dialog title="New order" open={creating} onOpenChange={setCreating} drawer>
        {creating && <SupplierLines submitLabel="Create order" busy={create.isPending}
          onSubmit={(supplierId, lines) => create.mutate({ supplierId, lines }, { onSuccess: () => setCreating(false) })} />}
      </Dialog>
    </>
  );
}

export function OrderPage() {
  const { id } = useParams();
  const { may } = useAuth();
  const { data, error, refetch } = useApi<OrderDetails>(`/orders/${id}`);

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!data) return <Skeleton className="h-64" />;
  const o = data.order;

  return (
    <>
      <BackLink to="/orders" label="Purchase orders" />
      <PageHeader title={`Order #${o.id}`} description={<>{o.supplierName} · <StatusBadge status={o.stage} /></>} />
      <Card className="mb-4">
        <Facts items={[
          ['Type', humanize(o.type)], ['Ordered', formatDate(o.orderDate)], ['Supply date', formatDate(o.supplyDate)], ['Received', formatDate(o.receivedDate)],
          ['Weight', formatKg(o.weight)], ['Total', formatMoney(o.totalPrice)],
          ['Delivery', o.deliveryId
            ? may('DELIVERIES_MANAGE') ? <Link key="d" className="font-semibold text-brand" to={`/logistics/deliveries/${o.deliveryId}`}>#{o.deliveryId}</Link> : `#${o.deliveryId}`
            : '—'],
        ]} />
        {o.stage === 'AWAITING_DELIVERY' && may('DELIVERIES_MANAGE') && (
          <Link to="/logistics/plan" className="mt-3 inline-block text-sm font-semibold text-brand underline">Plan its delivery</Link>
        )}
      </Card>
      {o.stage === 'READY_TO_RECEIVE' && may('ORDERS_RECEIVE') ? <Receipt details={data} /> : (
        <Card>
          <CardTitle>Lines</CardTitle>
          <Table head={['Product', 'Units', 'Unit price']} empty="No lines" rows={data.lines.map((l) => [l.productName, l.quantity, formatMoney(l.unitPrice)])} />
        </Card>
      )}
    </>
  );
}

function Receipt({ details }: { details: OrderDetails }) {
  const [dates, setDates] = useState<Record<number, string>>({});
  const receive = useAction(() => api.post(`/orders/${details.order.id}/receipt`, {
    lines: details.lines.map((l) => ({ productId: l.productId, expiryDate: dates[l.productId] })),
  }), 'Goods received into the warehouse');
  const complete = details.lines.every((l) => dates[l.productId] >= today());

  return (
    <Card>
      <CardTitle>Receive the goods</CardTitle>
      <p className="mb-3 text-sm text-muted">Enter the expiry date of every product. The units are added to the warehouse.</p>
      <Table head={['Product', 'Units', 'Expiry date']} empty="No lines"
        rows={details.lines.map((l) => [l.productName, l.quantity, (
          <DatePicker key="d" min={today()} aria-label={`Expiry date of ${l.productName}`} value={dates[l.productId] ?? ''}
            onChange={(v) => setDates((current) => ({ ...current, [l.productId]: v }))} className="w-44" />
        )])} />
      <Button className="mt-3" disabled={!complete} loading={receive.isPending} onClick={() => receive.mutate()}>Confirm receipt</Button>
    </Card>
  );
}

export function PeriodicOrdersPage() {
  const orders = useApi<PeriodicOrder[]>('/orders/periodic');
  const [creating, setCreating] = useState(false);
  const [shown, setShown] = useState<number>();
  const [chosen, setChosen] = useState<string[]>([]);
  const create = useAction((v: object) => api.post('/orders/periodic', v), 'Periodic order created');
  const generate = useAction(() => api.post<{ created: number }>('/orders/periodic/generation'));
  const [generated, setGenerated] = useState<number>();

  return (
    <>
      <PageHeader title="Periodic orders" description="Orders that repeat on fixed days"
        actions={
          <>
            <Button variant="secondary" loading={generate.isPending} onClick={() => generate.mutate(undefined, { onSuccess: (r) => setGenerated(r.created) })}>
              <RefreshCw /> Create due orders
            </Button>
            <Button onClick={() => { setChosen([]); setCreating(true); }}><Plus /> New periodic order</Button>
          </>
        }
      />
      {generated !== undefined && <p role="status" className="mb-3 rounded-lg bg-info-bg px-3 py-2 text-sm text-info">{generated === 0 ? 'No periodic order was due.' : `${generated} orders created.`}</p>}
      <LocalTable rows={orders.data} loading={orders.isLoading} error={orders.error} retry={orders.refetch} empty="No periodic orders" onRowClick={(o) => setShown(o.id)}
        search={(o) => `${o.supplierName} ${o.id}`} searchLabel="Search by supplier or number"
        columns={[
          { header: 'Order', cell: ({ row }) => <button type="button" className="font-semibold hover:text-brand">#{row.original.id}</button> },
          { header: 'Supplier', accessorKey: 'supplierName', meta: { sort: 'supplier', value: (o: PeriodicOrder) => o.supplierName } },
          { header: 'Days', cell: ({ row }) => days(row.original.supplyDays) },
          { header: 'Last ordered', cell: ({ row }) => formatDate(row.original.lastOrdered) },
          { header: 'Units', meta: { align: 'right' }, cell: ({ row }) => row.original.units },
          { header: 'Total', meta: { align: 'right', sort: 'total', value: (o: PeriodicOrder) => o.totalPrice }, cell: ({ row }) => formatMoney(row.original.totalPrice) },
        ]} />
      <Dialog title="New periodic order" open={creating} onOpenChange={setCreating} drawer>
        {creating && (
          <SupplierLines submitLabel="Create" busy={create.isPending}
            onSubmit={(supplierId, lines) => create.mutate({ supplierId, lines, days: chosen }, { onSuccess: () => setCreating(false) })}>
            <fieldset>
              <legend className="mb-1 text-sm font-semibold">Days</legend>
              <div className="flex flex-wrap gap-3">
                {DAY_NAMES.map((d) => (
                  <label key={d} className="flex items-center gap-1.5 text-sm">
                    <input type="checkbox" className="size-4 accent-brand" checked={chosen.includes(d)}
                      onChange={(e) => setChosen(e.target.checked ? [...chosen, d] : chosen.filter((x) => x !== d))} />
                    {humanize(d)}
                  </label>
                ))}
              </div>
            </fieldset>
          </SupplierLines>
        )}
      </Dialog>
      <Dialog title={`Periodic order #${shown ?? ''}`} open={shown !== undefined} onOpenChange={(open) => !open && setShown(undefined)} drawer>
        {shown !== undefined && <PeriodicLines id={shown} onDeleted={() => setShown(undefined)} />}
      </Dialog>
    </>
  );
}

function PeriodicLines({ id, onDeleted }: { id: number; onDeleted: () => void }) {
  const path = `/orders/periodic/${id}`;
  const { data, error } = useApi<PeriodicDetails>(path);
  const save = useAction((v: { productId: number; quantity: number }) => api.put(`${path}/products/${v.productId}`, { quantity: v.quantity }), 'Quantity saved');
  const removeLine = useAction((productId: number) => api.delete(`${path}/products/${productId}`), 'Product removed');
  const remove = useAction(() => api.delete(path), 'Periodic order deleted');

  if (error) return <ErrorState error={error} />;
  if (!data) return <Skeleton className="h-32" />;
  const editable = data.order.editable;

  return (
    <div className="space-y-4">
      <p className="text-sm text-muted">
        {data.order.supplierName} · {days(data.order.supplyDays)}.{!editable && ' It cannot be changed on the day before or the day of the order.'}
      </p>
      <Table head={['Product', 'Units', 'Unit price', '']} empty="No lines"
        rows={data.lines.map((l) => [
          l.productName,
          <input key={l.quantity} type="number" min={1} defaultValue={l.quantity} disabled={!editable} aria-label={`Quantity of ${l.productName}`}
            className="h-9 w-20 rounded-lg border border-line bg-surface px-2"
            onBlur={(e) => {
              const quantity = Number(e.target.value);
              if (Number.isInteger(quantity) && quantity > 0 && quantity !== l.quantity) save.mutate({ productId: l.productId, quantity });
            }} />,
          formatMoney(l.unitPrice),
          editable && data.lines.length > 1 && <Button key="r" variant="ghost" size="sm" onClick={() => removeLine.mutate(l.productId)}>Remove</Button>,
        ])} />
      <ConfirmButton label="Delete periodic order" title="Delete this periodic order?" description="Orders that were already created stay."
        disabled={!editable} onConfirm={async () => { await remove.mutateAsync(); onDeleted(); }} />
    </div>
  );
}
