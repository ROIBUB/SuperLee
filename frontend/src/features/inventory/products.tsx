import type { ColumnDef } from '@tanstack/react-table';
import { Boxes, PackageX, Plus, TriangleAlert } from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import { useAuth } from '@/auth/context';
import { BackLink } from '@/components/BackLink';
import { Badge, Card, CardTitle, ErrorState, Facts, PageHeader, Select, Skeleton, StatusBadge } from '@/components/ui/basics';
import { ConfirmButton } from '@/components/ui/dialog';
import { FormButton } from '@/components/ui/form';
import { StatCard } from '@/components/ui/stat';
import { ClearFilters, DataTable, ResultCount, SearchInput, Toolbar } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Category, Page, Product, ProductDetails } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { cn, formatDate, formatMoney, humanize } from '@/lib/utils';

const text = z.string().trim().min(1, 'Required').max(50);
const quantity = z.coerce.number<string>().int('Whole numbers only').min(1, 'At least 1').max(10000);
const minimum = z.coerce.number<string>().int('Whole numbers only').min(0).max(100000);
const price = z.coerce.number<string>().min(0.01, 'More than zero').max(100000);

/** "Dairy / Milk / 1L" for a category and its parents. */
export function categoryPath(categories: Category[], category: Category): string {
  const parent = categories.find((c) => c.id === category.parentId);
  return parent ? `${categoryPath(categories, parent)} / ${category.name}` : category.name;
}

/** How full the stock is compared to the minimum. The mark in the middle of the bar is the minimum. */
export function StockLevel({ total, minimum, status }: { total: number; minimum: number; status: string }) {
  const share = minimum > 0 ? Math.min(1, total / (minimum * 2)) : total > 0 ? 1 : 0;
  return (
    <span className="inline-flex flex-col items-end gap-1">
      <span className={cn('tabular-nums', status !== 'OK' && 'font-bold', status === 'LOW' && 'text-warn', status === 'OUT_OF_STOCK' && 'text-danger')}>
        {total} / {minimum}
      </span>
      <span aria-hidden className="relative block h-1.5 w-20 overflow-hidden rounded-full bg-surface-2">
        <span className={cn('block h-full rounded-full', status === 'OK' ? 'bg-ok' : status === 'LOW' ? 'bg-warn' : 'bg-danger')} style={{ width: `${share * 100}%` }} />
        <span className="absolute inset-y-0 left-1/2 w-px bg-ink/60" />
      </span>
    </span>
  );
}

function StockSummary({ status, onStatus }: { status: string; onStatus: (status: string) => void }) {
  const all = useApi<Page<Product>>('/products?size=1');
  const low = useApi<Page<Product>>('/products?size=1&status=LOW');
  const out = useApi<Page<Product>>('/products?size=1&status=OUT_OF_STOCK');
  return (
    <div className="mb-4 grid gap-3 sm:grid-cols-3">
      <StatCard label="Total products" value={all.data?.total ?? '…'} icon={Boxes} onClick={() => onStatus('')} active={status === ''} />
      <StatCard label="Low stock" value={low.data?.total ?? '…'} icon={TriangleAlert} tone="warn" onClick={() => onStatus('LOW')} active={status === 'LOW'} />
      <StatCard label="Out of stock" value={out.data?.total ?? '…'} icon={PackageX} tone="danger" onClick={() => onStatus('OUT_OF_STOCK')} active={status === 'OUT_OF_STOCK'} />
    </div>
  );
}

export function ProductsPage() {
  const list = useListState('name');
  const navigate = useNavigate();
  const { may } = useAuth();
  const categories = useApi<Category[]>('/categories');
  const products = useApi<Page<Product>>(
    `/products${query({ search: list.get('search'), categoryId: list.get('category'), status: list.get('status'), sort: list.sort, page: list.page })}`);
  const create = useAction((v: object) => api.post('/products', v), 'Product added');

  const columns: ColumnDef<Product>[] = [
    {
      header: 'Product', meta: { sort: 'name' },
      cell: ({ row }) => (
        <Link to={`/inventory/products/${row.original.id}`} className="font-semibold hover:text-brand">
          {row.original.name}
          <span className="block text-xs font-normal text-muted">{row.original.manufacturer}</span>
        </Link>
      ),
    },
    { header: 'Category', meta: { sort: 'category' }, cell: ({ row }) => `${row.original.category} / ${row.original.subCategory}` },
    { header: 'Price', meta: { sort: 'currentPrice', align: 'right' }, cell: ({ row }) => formatMoney(row.original.currentPrice) },
    { header: 'Store', meta: { sort: 'inStore', align: 'right' }, cell: ({ row }) => row.original.inStore },
    { header: 'Warehouse', meta: { sort: 'inWarehouse', align: 'right' }, cell: ({ row }) => row.original.inWarehouse },
    { header: 'Total / min', meta: { sort: 'total', align: 'right' }, cell: ({ row }) => <StockLevel total={row.original.total} minimum={row.original.minQuantity} status={row.original.status} /> },
    { header: 'Status', meta: { sort: 'status' }, cell: ({ row }) => <StatusBadge status={row.original.status} /> },
  ];

  return (
    <>
      <PageHeader title="Products & stock" description="Stock of the main store and its warehouse"
        actions={may('PRODUCTS_MANAGE') && (
          <FormButton label="Add product" icon={<Plus />} drawer submitLabel="Add"
            schema={z.object({
              name: z.string().trim().min(1, 'Required').max(100), manufacturer: z.string().trim().min(1, 'Required').max(100),
              category: text, subCategory: text, productType: text, minQuantity: minimum, price, unitWeight: z.coerce.number<string>().min(0.001).max(1000),
            })}
            defaultValues={{ name: '', manufacturer: '', category: '', subCategory: '', productType: '', minQuantity: '10', price: '', unitWeight: '1' }}
            fields={[
              { name: 'name', label: 'Name', wide: true }, { name: 'manufacturer', label: 'Manufacturer', wide: true },
              { name: 'category', label: 'Category', hint: 'An existing name or a new one' }, { name: 'subCategory', label: 'Sub-category' },
              { name: 'productType', label: 'Size or type' }, { name: 'minQuantity', label: 'Minimum quantity', type: 'number' },
              { name: 'price', label: 'Price (₪)', type: 'number' }, { name: 'unitWeight', label: 'Unit weight (kg)', type: 'number' },
            ]}
            onSubmit={(v) => create.mutateAsync(v)} />
        )}
      />
      <StockSummary status={list.get('status')} onStatus={(v) => list.set('status', v)} />
      <Toolbar>
        <SearchInput label="Search products" value={list.get('search')} onChange={(v) => list.set('search', v)} />
        <Select aria-label="Category" value={list.get('category')} onChange={(e) => list.set('category', e.target.value)}>
          <option value="">All categories</option>
          {categories.data?.map((c) => <option key={c.id} value={c.id}>{categoryPath(categories.data, c)}</option>)}
        </Select>
        <Select aria-label="Stock status" value={list.get('status')} onChange={(e) => list.set('status', e.target.value)}>
          <option value="">Any stock</option>
          <option value="OK">In stock</option>
          <option value="LOW">Low stock</option>
          <option value="OUT_OF_STOCK">Out of stock</option>
          <option value="BELOW_MINIMUM">Below minimum</option>
        </Select>
        <ClearFilters active={list.filtered} onClick={list.clear} />
        <ResultCount total={products.data?.total} />
      </Toolbar>
      <DataTable columns={columns} rows={products.data?.items} loading={products.isLoading} error={products.error} retry={products.refetch}
        empty="No products match these filters" sort={list.sort} onSort={(v) => list.set('sort', v)} page={products.data}
        onPage={(v) => list.set('page', String(v))} onRowClick={(p) => navigate(`/inventory/products/${p.id}`)} />
    </>
  );
}

export function ProductPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { may } = useAuth();
  const path = `/products/${id}`;
  const { data, error, refetch } = useApi<ProductDetails>(path);
  const changePrice = useAction((v: object) => api.put(`${path}/price`, v), 'Price changed');
  const setMinimum = useAction((v: object) => api.put(`${path}/minimum`, v), 'Minimum saved');
  const calculate = useAction((v: object) => api.post(`${path}/minimum/calculation`, v), 'Minimum calculated from the sales');
  const moveToStore = useAction((v: { quantity: number }) => api.post('/inventory/moves', { productId: Number(id), ...v }), 'Moved to the store');
  const defect = useAction((v: { location: string; expiryDate?: string; quantity: number; defectType: string; description: string }) =>
    api.post('/inventory/defects', { productId: Number(id), ...v, expiryDate: v.expiryDate || null }), 'Defective items removed from stock');
  const remove = useAction(() => api.delete(path), 'Product deleted');

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!data) return <Skeleton className="h-64" />;
  const p = data.product;

  return (
    <>
      <BackLink to="/inventory/products" label="Products" />
      <PageHeader title={p.name} description={<>{p.manufacturer} · {p.category} / {p.subCategory} / {p.productType} · <StatusBadge status={p.status} /></>}
        actions={may('PRODUCTS_MANAGE') && (
          <ConfirmButton label="Delete" title={`Delete ${p.name}?`} description="Only a product without stock, orders and sales can be deleted."
            onConfirm={async () => { await remove.mutateAsync(); navigate('/inventory/products'); }} />
        )}
      />
      <Card className="mb-4">
        <Facts items={[
          ['Current price', formatMoney(p.currentPrice)], ['Base price', formatMoney(p.basePrice)], ['In store', p.inStore], ['In warehouse', p.inWarehouse],
          ['Total', p.total], ['Minimum', p.minQuantity], ['Unit weight', `${p.unitWeight} kg`],
        ]} />
        <div className="mt-4 flex flex-wrap gap-2">
          {may('STOCK_MANAGE') && (
            <>
              <FormButton label="Move to store" variant="secondary" size="sm" submitLabel="Move" schema={z.object({ quantity })}
                defaultValues={{ quantity: '1' }} fields={[{ name: 'quantity', label: `Units from the warehouse (${p.inWarehouse} there)`, type: 'number', wide: true }]}
                onSubmit={(v) => moveToStore.mutateAsync(v)} />
              <FormButton label="Report defect" variant="secondary" size="sm" submitLabel="Report"
                schema={z.object({
                  location: z.enum(['STORE', 'WAREHOUSE']), expiryDate: z.string(), quantity: z.coerce.number<string>().int().min(1).max(1000),
                  defectType: z.string().trim().min(1, 'Required').max(100), description: z.string().trim().min(1, 'Required').max(500),
                })}
                defaultValues={{ location: 'STORE', expiryDate: '', quantity: '1', defectType: '', description: '' }}
                fields={[
                  { name: 'location', label: 'Where', type: 'select', options: [{ value: 'STORE', label: 'Store' }, { value: 'WAREHOUSE', label: 'Warehouse' }] },
                  { name: 'expiryDate', label: 'Expiry date of the batch', type: 'date', hint: 'Optional' },
                  { name: 'quantity', label: 'Units', type: 'number' }, { name: 'defectType', label: 'Type of defect' },
                  { name: 'description', label: 'Description', wide: true },
                ]}
                onSubmit={(v) => defect.mutateAsync(v)} />
            </>
          )}
          {may('PRODUCTS_MANAGE') && (
            <>
              <FormButton label="Change price" variant="secondary" size="sm" schema={z.object({ price })}
                defaultValues={{ price: String(p.basePrice) }} fields={[{ name: 'price', label: 'Base price (₪)', type: 'number', wide: true }]}
                onSubmit={(v) => changePrice.mutateAsync(v)} />
              <FormButton label="Set minimum" variant="secondary" size="sm" schema={z.object({ minQuantity: minimum })}
                defaultValues={{ minQuantity: String(p.minQuantity) }} fields={[{ name: 'minQuantity', label: 'Minimum quantity', type: 'number', wide: true }]}
                onSubmit={(v) => setMinimum.mutateAsync(v)} />
              <FormButton label="Calculate minimum" variant="secondary" size="sm" submitLabel="Calculate" schema={z.object({ reserve: minimum })}
                defaultValues={{ reserve: '5' }} fields={[{ name: 'reserve', label: 'Reserve on top of the expected sales', type: 'number', wide: true }]}
                onSubmit={(v) => calculate.mutateAsync(v)} />
            </>
          )}
        </div>
      </Card>

      <div className="grid items-start gap-4 lg:grid-cols-2">
        <Card>
          <CardTitle>Batches</CardTitle>
          <Table head={['Location', 'Expires', 'Units']} empty="No stock"
            rows={data.batches.map((b) => [humanize(b.location), formatDate(b.expiryDate), b.quantity])} />
        </Card>
        <Card>
          <CardTitle>Suppliers</CardTitle>
          <Table head={['Supplier', 'Price', 'Quantity discounts']} empty="No supplier sells this product"
            rows={data.offers.map((o) => [
              may('SUPPLIERS_MANAGE') ? <Link className="font-semibold hover:text-brand" to={`/suppliers/${o.supplierId}`}>{o.supplierName}</Link> : o.supplierName,
              formatMoney(o.price), o.discounts ?? '—',
            ])} />
        </Card>
        <Card>
          <CardTitle>Discounts</CardTitle>
          <Table head={['On', 'Percent', 'Period', 'Status']} empty="No discounts"
            rows={data.discounts.map((d) => [d.targetName, `${d.percent}%`, `${formatDate(d.startDate)} – ${formatDate(d.endDate)}`, <Badge key="s">{humanize(d.status)}</Badge>])} />
        </Card>
        <Card>
          <CardTitle>Price history</CardTitle>
          <Table head={['Since', 'Price']} empty="No changes"
            rows={data.priceHistory.map((h) => [formatDate(h.startDate), formatMoney(h.price)])} />
        </Card>
      </div>
    </>
  );
}

export function Table({ head, rows, empty }: { head: string[]; rows: React.ReactNode[][]; empty: string }) {
  if (!rows.length) return <p className="text-sm text-muted">{empty}</p>;
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-left text-sm">
        <thead className="text-xs text-muted uppercase"><tr>{head.map((h) => <th key={h} scope="col" className="py-1 pr-3">{h}</th>)}</tr></thead>
        <tbody>
          {rows.map((row, i) => (
            <tr key={i} className="border-t border-line">{row.map((cell, j) => <td key={j} className="py-1.5 pr-3">{cell}</td>)}</tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
