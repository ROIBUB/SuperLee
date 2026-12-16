import { Plus, ShoppingCart } from 'lucide-react';
import { Link, useNavigate } from 'react-router';
import { z } from 'zod';
import { useAuth } from '@/auth/context';
import { Badge, ErrorState, PageHeader, StatusBadge } from '@/components/ui/basics';
import { ConfirmButton } from '@/components/ui/dialog';
import { FormButton } from '@/components/ui/form';
import { DatePicker } from '@/components/ui/date-picker';
import { ClearFilters, DataTable, LocalTable } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Category, Defect, Discount, Page, Product, Shortage } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { formatDate, humanize, today } from '@/lib/utils';
import { categoryPath } from './products';

export function CategoriesPage() {
  const categories = useApi<Category[]>('/categories');
  const rows = categories.data && [...categories.data].sort((a, b) => categoryPath(categories.data, a).localeCompare(categoryPath(categories.data, b)));
  return (
    <>
      <PageHeader title="Categories" description="Categories are created together with their first product." />
      <LocalTable rows={rows} loading={categories.isLoading} error={categories.error} retry={categories.refetch} empty="No categories"
        search={(c) => categoryPath(categories.data!, c)} searchLabel="Search categories" pageSize={50}
        filters={[{ label: 'Level', options: [...new Set(rows?.map((c) => c.type))].map((t) => ({ value: t, label: humanize(t) })), match: (c, v) => c.type === v }]}
        columns={[
          { header: 'Category', cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/inventory/products?category=${row.original.id}`}>{categoryPath(categories.data!, row.original)}</Link> },
          { header: 'Level', cell: ({ row }) => humanize(row.original.type) },
          { header: 'Products', meta: { align: 'right' }, cell: ({ row }) => row.original.products },
          { header: 'Below minimum', meta: { align: 'right' }, cell: ({ row }) => (row.original.lowStock ? <Badge tone="warn">{row.original.lowStock}</Badge> : 0) },
        ]} />
    </>
  );
}

export function ShortagesPage() {
  const { may } = useAuth();
  const navigate = useNavigate();
  const shortages = useApi<Shortage[]>('/inventory/shortages');
  const order = useAction(() => api.post<{ orderIds: number[] }>('/orders/shortages'), 'Orders created');
  const orderable = shortages.data?.filter((s) => !s.pendingOrderId && s.hasSupplier).length ?? 0;

  return (
    <>
      <PageHeader title="Shortages" description="Products below their minimum quantity"
        actions={may('ORDERS_MANAGE') && (
          <ConfirmButton label="Order missing products" variant="primary" icon={<ShoppingCart />} disabled={!orderable}
            title="Order the missing products?" description={`${orderable} products are ordered from the cheapest suppliers. Products that are already ordered are skipped.`}
            onConfirm={async () => {
              const { orderIds } = await order.mutateAsync();
              navigate(orderIds.length === 1 ? `/orders/${orderIds[0]}` : '/orders?stage=OPEN_ORDERS');
            }} />
        )}
      />
      <LocalTable rows={shortages.data} loading={shortages.isLoading} error={shortages.error} retry={shortages.refetch} empty="All products are above their minimum"
        search={(s) => `${s.name} ${s.manufacturer}`} searchLabel="Search products"
        filters={[{
          label: 'Order',
          options: [{ value: 'ordered', label: 'Ordered' }, { value: 'open', label: 'Not ordered' }, { value: 'none', label: 'No supplier' }],
          match: (s, v) => v === (s.pendingOrderId ? 'ordered' : s.hasSupplier ? 'open' : 'none'),
        }]}
        columns={[
          { header: 'Product', meta: { sort: 'name', value: (s: Shortage) => s.name }, cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/inventory/products/${row.original.id}`}>{row.original.name}</Link> },
          { header: 'Manufacturer', accessorKey: 'manufacturer', meta: { sort: 'manufacturer', value: (s: Shortage) => s.manufacturer } },
          { header: 'In stock', meta: { align: 'right', sort: 'total', value: (s: Shortage) => s.total }, cell: ({ row }) => row.original.total },
          { header: 'Minimum', meta: { align: 'right' }, cell: ({ row }) => row.original.minQuantity },
          { header: 'Missing', meta: { align: 'right', sort: 'missing', value: (s: Shortage) => s.missing }, cell: ({ row }) => row.original.missing },
          {
            header: 'Order',
            cell: ({ row }) => row.original.pendingOrderId
              ? <Link to={`/orders/${row.original.pendingOrderId}`}><Badge tone="info">Order #{row.original.pendingOrderId}</Badge></Link>
              : row.original.hasSupplier ? <Badge tone="warn">Not ordered</Badge> : <Badge tone="danger">No supplier</Badge>,
          },
        ]} />
    </>
  );
}

export function DefectsPage() {
  const list = useListState('id,desc');
  const defects = useApi<Page<Defect>>(`/inventory/defects${query({ from: list.get('from'), to: list.get('to'), page: list.page })}`);
  return (
    <>
      <PageHeader title="Defective items" description="Report a defect from the page of the product." />
      <div className="mb-3 flex flex-wrap gap-3">
        {(['from', 'to'] as const).map((key) => (
          <label key={key} className="text-sm font-semibold">{humanize(key)}
            <DatePicker aria-label={humanize(key)} value={list.get(key)} onChange={(v) => list.set(key, v)} className="ml-2 w-44 font-normal" />
          </label>
        ))}
        <ClearFilters active={list.filtered} onClick={list.clear} />
      </div>
      <DataTable rows={defects.data?.items} loading={defects.isLoading} error={defects.error} retry={defects.refetch} empty="No defective items"
        page={defects.data} onPage={(v) => list.set('page', String(v))}
        columns={[
          { header: 'Date', cell: ({ row }) => formatDate(row.original.defectDate) },
          { header: 'Product', cell: ({ row }) => <Link className="font-semibold hover:text-brand" to={`/inventory/products/${row.original.productId}`}>{row.original.productName}</Link> },
          { header: 'Type', accessorKey: 'defectType' },
          { header: 'Description', accessorKey: 'description' },
        ]} />
    </>
  );
}

export function DiscountsPage() {
  const { may } = useAuth();
  const discounts = useApi<Discount[]>('/inventory/discounts');
  const manage = may('PRODUCTS_MANAGE');
  const products = useApi<Page<Product>>('/products?size=200', manage);
  const categories = useApi<Category[]>('/categories', manage);
  const create = useAction((v: object) => api.post('/inventory/discounts', v), 'Discount planned');
  const targets = [
    ...(categories.data?.map((c) => ({ value: `CATEGORY:${c.id}`, label: `Category: ${categoryPath(categories.data, c)}` })) ?? []),
    ...(products.data?.items.map((p) => ({ value: `PRODUCT:${p.id}`, label: `${p.name} (${p.manufacturer})` })) ?? []),
  ];

  return (
    <>
      <PageHeader title="Discounts"
        actions={manage && (
          <FormButton label="New discount" icon={<Plus />} submitLabel="Plan discount"
            schema={z.object({
              target: z.string().min(1, 'Required'), percent: z.coerce.number<string>().int().min(1).max(99),
              startDate: z.string().min(1, 'Required'), endDate: z.string().min(1, 'Required'),
            }).refine((v) => v.endDate >= v.startDate, { path: ['endDate'], message: 'Not before the start' })}
            defaultValues={{ target: '', percent: '10', startDate: today(), endDate: today() }}
            fields={[
              { name: 'target', label: 'Product or category', type: 'select', options: targets, wide: true },
              { name: 'percent', label: 'Percent off', type: 'number', wide: true },
              { name: 'startDate', label: 'From', type: 'date' }, { name: 'endDate', label: 'Until', type: 'date' },
            ]}
            onSubmit={({ target, ...rest }) => {
              const [targetType, targetId] = target.split(':');
              return create.mutateAsync({ targetType, targetId: Number(targetId), ...rest });
            }} />
        )}
      />
      {discounts.error ? <ErrorState error={discounts.error} retry={discounts.refetch} /> : (
        <LocalTable rows={discounts.data} loading={discounts.isLoading} empty="No discounts"
          search={(d) => d.targetName} searchLabel="Search discounts"
          filters={[
            { label: 'Status', options: [...new Set(discounts.data?.map((d) => d.status))].map((s) => ({ value: s, label: humanize(s) })), match: (d, v) => d.status === v },
            { label: 'Kind', options: [{ value: 'PRODUCT', label: 'Product' }, { value: 'CATEGORY', label: 'Category' }], match: (d, v) => d.targetType === v },
          ]}
          columns={[
            { header: 'On', meta: { sort: 'target', value: (d: Discount) => d.targetName }, cell: ({ row }) => <span className="font-semibold">{row.original.targetName}</span> },
            { header: 'Kind', cell: ({ row }) => humanize(row.original.targetType) },
            { header: 'Percent', meta: { align: 'right', sort: 'percent', value: (d: Discount) => d.percent }, cell: ({ row }) => `${row.original.percent}%` },
            { header: 'From', meta: { sort: 'from', value: (d: Discount) => d.startDate }, cell: ({ row }) => formatDate(row.original.startDate) },
            { header: 'Until', meta: { sort: 'until', value: (d: Discount) => d.endDate }, cell: ({ row }) => formatDate(row.original.endDate) },
            { header: 'Status', cell: ({ row }) => <StatusBadge status={row.original.status} /> },
          ]} />
      )}
    </>
  );
}
