import { Plus } from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import { BackLink } from '@/components/BackLink';
import { Badge, Card, CardTitle, ErrorState, Facts, PageHeader, Skeleton } from '@/components/ui/basics';
import { FormButton } from '@/components/ui/form';
import { ClearFilters, DataTable, ResultCount, SearchInput, Toolbar } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Page, Product, Supplier, SupplierDetails } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { formatMoney, humanize } from '@/lib/utils';
import { Table } from '../inventory/products';

const DAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'].map((value) => ({ value, label: humanize(value) }));
const money = z.coerce.number<string>().min(0.01, 'More than zero').max(100000);
export const days = (value: string | null) => value?.split(',').map((d) => humanize(d.trim())).join(', ') ?? '—';

export function SuppliersPage() {
  const list = useListState('name');
  const navigate = useNavigate();
  const suppliers = useApi<Page<Supplier>>(`/suppliers${query({ search: list.get('search'), sort: list.sort, page: list.page })}`);
  const create = useAction((v: object) => api.post('/suppliers', v), 'Supplier added');

  return (
    <>
      <PageHeader title="Suppliers"
        actions={
          <FormButton label="Add supplier" icon={<Plus />} submitLabel="Add"
            schema={z.object({
              name: z.string().trim().min(1, 'Required').max(100), hasDelivery: z.boolean(),
              supplyDays: z.preprocess((v) => (Array.isArray(v) ? v : []), z.array(z.string()).min(1, 'Choose at least one day')),
              shipmentArea: z.coerce.number<string>().int().min(0).max(99),
            })}
            defaultValues={{ name: '', hasDelivery: false, supplyDays: [], shipmentArea: '1' }}
            fields={[
              { name: 'name', label: 'Name', wide: true },
              { name: 'supplyDays', label: 'Supply days', type: 'checkboxes', options: DAYS, wide: true },
              { name: 'shipmentArea', label: 'Shipping area', type: 'number' },
              { name: 'hasDelivery', label: 'Delivers by itself', type: 'checkbox' },
            ]}
            onSubmit={(v) => create.mutateAsync(v)} />
        }
      />
      <Toolbar>
        <SearchInput label="Search suppliers" value={list.get('search')} onChange={(v) => list.set('search', v)} />
        <ClearFilters active={list.filtered} onClick={list.clear} />
        <ResultCount total={suppliers.data?.total} />
      </Toolbar>
      <DataTable rows={suppliers.data?.items} loading={suppliers.isLoading} error={suppliers.error} retry={suppliers.refetch} empty="No suppliers"
        sort={list.sort} onSort={(v) => list.set('sort', v)} page={suppliers.data} onPage={(v) => list.set('page', String(v))}
        onRowClick={(s) => navigate(`/suppliers/${s.id}`)}
        columns={[
          { header: 'Supplier', meta: { sort: 'name' }, cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/suppliers/${row.original.id}`}>{row.original.name}</Link> },
          { header: 'Transport', cell: ({ row }) => <Badge tone={row.original.hasDelivery ? 'ok' : 'info'}>{row.original.hasDelivery ? 'Own delivery' : 'Our trucks'}</Badge> },
          { header: 'Supply days', cell: ({ row }) => days(row.original.supplyDays) },
          { header: 'Area', meta: { sort: 'shipmentArea' }, cell: ({ row }) => row.original.shipmentArea },
          { header: 'Products', meta: { sort: 'products', align: 'right' }, cell: ({ row }) => row.original.products },
          { header: 'Open orders', meta: { sort: 'openOrders', align: 'right' }, cell: ({ row }) => row.original.openOrders },
        ]} />
    </>
  );
}

export function SupplierPage() {
  const { id } = useParams();
  const path = `/suppliers/${id}`;
  const { data, error, refetch } = useApi<SupplierDetails>(path);
  const products = useApi<Page<Product>>('/products?size=200');
  const addProduct = useAction((v: object) => api.post(`${path}/products`, v), 'Catalog updated');
  const addDiscount = useAction((v: object) => api.post(`${path}/discounts`, v), 'Agreement saved');

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!data) return <Skeleton className="h-64" />;
  const s = data.supplier;
  const productOptions = products.data?.items.map((p) => ({ value: String(p.id), label: `${p.name} (${p.manufacturer})` }));
  const catalogOptions = data.catalog.map((c) => ({ value: String(c.productId), label: c.productName }));
  const product = z.coerce.number<string>().int().min(1, 'Required');

  return (
    <>
      <BackLink to="/suppliers" label="Suppliers" />
      <PageHeader title={s.name} />
      <Card className="mb-4">
        <Facts items={[
          ['Transport', s.hasDelivery ? 'Own delivery' : 'Our trucks'], ['Supply days', days(s.supplyDays)], ['Shipping area', s.shipmentArea],
          ['Open orders', <Link key="o" className="font-semibold text-brand" to={`/orders?supplier=${s.id}`}>{s.openOrders}</Link>],
        ]} />
      </Card>
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <Card>
          <CardTitle action={
            <FormButton label="Add or price a product" variant="secondary" size="sm" schema={z.object({ productId: product, price: money })}
              defaultValues={{ productId: '', price: '' }}
              fields={[{ name: 'productId', label: 'Product', type: 'select', options: productOptions, wide: true }, { name: 'price', label: 'Price (₪)', type: 'number', wide: true }]}
              onSubmit={(v) => addProduct.mutateAsync(v)} />
          }>Catalog</CardTitle>
          <Table head={['Product', 'Price']} empty="The catalog is empty"
            rows={data.catalog.map((c) => [<Link key="p" className="hover:text-brand" to={`/inventory/products/${c.productId}`}>{c.productName}</Link>, formatMoney(c.price)])} />
        </Card>
        <Card>
          <CardTitle action={data.catalog.length > 0 && (
            <FormButton label="Add agreement" variant="secondary" size="sm"
              schema={z.object({ productId: product, minQuantity: z.coerce.number<string>().int().min(1), discountPercent: z.coerce.number<string>().int().min(1).max(99) })}
              defaultValues={{ productId: '', minQuantity: '10', discountPercent: '5' }}
              fields={[
                { name: 'productId', label: 'Product', type: 'select', options: catalogOptions, wide: true },
                { name: 'minQuantity', label: 'From this quantity', type: 'number' }, { name: 'discountPercent', label: 'Percent off', type: 'number' },
              ]}
              onSubmit={(v) => addDiscount.mutateAsync(v)} />
          )}>Quantity agreements</CardTitle>
          <Table head={['Product', 'From', 'Discount']} empty="No agreements"
            rows={data.agreements.map((a) => [a.productName, `${a.minQuantity} units`, `${a.discountPercent}%`])} />
        </Card>
      </div>
    </>
  );
}
