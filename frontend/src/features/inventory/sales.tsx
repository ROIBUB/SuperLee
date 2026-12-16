import { Plus } from 'lucide-react';
import { useState } from 'react';
import { useAuth } from '@/auth/context';
import { LinesEditor, type LineValue } from '@/components/LinesEditor';
import { Card, CardTitle, PageHeader, Select, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { Dialog } from '@/components/ui/dialog';
import { DataTable } from '@/components/ui/table';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Page, Product, ProductSales, Sale, SaleDetails } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { formatDate, formatMoney } from '@/lib/utils';
import { Table } from './products';

export function SalesPage() {
  const { may } = useAuth();
  const list = useListState('id,desc');
  const [creating, setCreating] = useState(false);
  const [shown, setShown] = useState<number>();
  const sales = useApi<Page<Sale>>(`/inventory/sales?page=${list.page}`);
  const products = useApi<Page<Product>>('/products?size=200', creating);
  const sell = useAction((lines: LineValue[]) => api.post('/inventory/sales', { lines }), 'Sale recorded');

  return (
    <>
      <PageHeader title="Sales" actions={<Button onClick={() => setCreating(true)}><Plus /> New sale</Button>} />
      <div className="grid items-start gap-4 xl:grid-cols-[3fr_2fr]">
        <DataTable rows={sales.data?.items} loading={sales.isLoading} error={sales.error} retry={sales.refetch} empty="No sales yet"
          page={sales.data} onPage={(v) => list.set('page', String(v))} onRowClick={(s) => setShown(s.id)}
          columns={[
            { header: 'Sale', cell: ({ row }) => <button type="button" className="font-semibold hover:text-brand">#{row.original.id}</button> },
            { header: 'Date', cell: ({ row }) => formatDate(row.original.saleDate) },
            { header: 'Units', meta: { align: 'right' }, cell: ({ row }) => row.original.units },
            { header: 'Revenue', meta: { align: 'right' }, cell: ({ row }) => formatMoney(row.original.revenue) },
          ]} />
        {may('SALES_REPORTS') && <Statistics />}
      </div>
      <Dialog title="New sale" description="The oldest units of the store are sold first." open={creating} onOpenChange={setCreating} drawer>
        {products.data ? (
          <LinesEditor submitLabel="Record sale" busy={sell.isPending}
            options={products.data.items.filter((p) => p.inStore > 0).map((p) => ({ id: p.id, label: `${p.name} · ${formatMoney(p.currentPrice)} · ${p.inStore} in store` }))}
            onSubmit={(lines) => sell.mutate(lines, { onSuccess: () => setCreating(false) })} />
        ) : <Skeleton className="h-32" />}
      </Dialog>
      <Dialog title={`Sale #${shown ?? ''}`} open={shown !== undefined} onOpenChange={(open) => !open && setShown(undefined)}>
        {shown !== undefined && <SaleLines id={shown} />}
      </Dialog>
    </>
  );
}

function SaleLines({ id }: { id: number }) {
  const { data } = useApi<SaleDetails>(`/inventory/sales/${id}`);
  if (!data) return <Skeleton className="h-24" />;
  return (
    <>
      <Table head={['Product', 'Units', 'Unit price']} empty="No lines" rows={data.lines.map((l) => [l.productName, l.quantity, formatMoney(l.unitPrice)])} />
      <p className="mt-3 text-right text-sm font-semibold">Total {formatMoney(data.sale.revenue)}</p>
    </>
  );
}

function Statistics() {
  const [days, setDays] = useState(30);
  const { data } = useApi<ProductSales[]>(`/inventory/sales/statistics?days=${days}`);
  return (
    <Card>
      <CardTitle action={
        <Select aria-label="Period" className="w-auto" value={days} onChange={(e) => setDays(Number(e.target.value))}>
          <option value={7}>7 days</option><option value={30}>30 days</option><option value={90}>90 days</option>
        </Select>
      }>Best sellers</CardTitle>
      {!data ? <Skeleton className="h-32" /> : (
        <Table head={['Product', 'Units', 'Revenue']} empty="No sales in this period"
          rows={data.slice(0, 10).map((s) => [s.productName, s.units, formatMoney(s.revenue)])} />
      )}
    </Card>
  );
}
