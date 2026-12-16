import { flexRender, getCoreRowModel, useReactTable, type ColumnDef } from '@tanstack/react-table';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, Search } from 'lucide-react';
import { useEffect, useState, type ReactNode } from 'react';
import type { Page } from '@/lib/types';
import { cn } from '@/lib/utils';
import { EmptyState, ErrorState, Input, Skeleton } from './basics';
import { Button } from './button';

declare module '@tanstack/react-table' {
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  interface ColumnMeta<TData, TValue> {
    /** The field name the server sorts by. */
    sort?: string;
    align?: 'right';
  }
}

interface Props<T> {
  columns: ColumnDef<T>[];
  rows: T[] | undefined;
  loading?: boolean;
  error?: Error | null;
  retry?: () => void;
  empty?: string;
  onRowClick?: (row: T) => void;
  sort?: string;
  onSort?: (sort: string) => void;
  page?: Page<T>;
  onPage?: (page: number) => void;
}

export function DataTable<T>({ columns, rows, loading, error, retry, empty = 'Nothing to show', onRowClick, sort, onSort, page, onPage }: Props<T>) {
  const table = useReactTable({ data: rows ?? [], columns, getCoreRowModel: getCoreRowModel() });
  const [sortField, direction] = (sort ?? '').split(',');
  const pages = page ? Math.max(1, Math.ceil(page.total / page.size)) : 1;

  if (error) return <div className="rounded-xl border border-line bg-surface"><ErrorState error={error} retry={retry} /></div>;

  return (
    <div className="overflow-hidden rounded-xl border border-line bg-surface">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-surface-2 text-xs tracking-wide text-muted uppercase">
            {table.getHeaderGroups().map((group) => (
              <tr key={group.id}>
                {group.headers.map((header) => {
                  const meta = header.column.columnDef.meta;
                  const active = meta?.sort !== undefined && meta.sort === sortField;
                  const Icon = !active ? ArrowUpDown : direction === 'desc' ? ArrowDown : ArrowUp;
                  return (
                    <th key={header.id} scope="col" aria-sort={active ? (direction === 'desc' ? 'descending' : 'ascending') : undefined}
                      className={cn('px-3 py-2.5 font-semibold whitespace-nowrap', meta?.align === 'right' && 'text-right')}>
                      {meta?.sort && onSort ? (
                        <button type="button" className="inline-flex items-center gap-1 uppercase"
                          onClick={() => onSort(active && direction !== 'desc' ? `${meta.sort},desc` : meta.sort!)}>
                          {flexRender(header.column.columnDef.header, header.getContext())}
                          <Icon className={cn('size-3.5', !active && 'opacity-45')} aria-hidden />
                        </button>
                      ) : (
                        flexRender(header.column.columnDef.header, header.getContext())
                      )}
                    </th>
                  );
                })}
              </tr>
            ))}
          </thead>
          <tbody>
            {loading
              ? Array.from({ length: 5 }, (_, i) => (
                  <tr key={i} className="border-t border-line">
                    {columns.map((_, j) => (
                      <td key={j} className="px-3 py-3"><Skeleton className="h-4 w-full max-w-32" /></td>
                    ))}
                  </tr>
                ))
              : table.getRowModel().rows.map((row) => (
                  <tr key={row.id} onClick={onRowClick && (() => onRowClick(row.original))}
                    className={cn('border-t border-line', onRowClick && 'cursor-pointer hover:bg-surface-2/60')}>
                    {row.getVisibleCells().map((cell) => (
                      <td key={cell.id} className={cn('px-3 py-2.5 align-middle', cell.column.columnDef.meta?.align === 'right' && 'text-right tabular-nums')}>
                        {flexRender(cell.column.columnDef.cell, cell.getContext())}
                      </td>
                    ))}
                  </tr>
                ))}
          </tbody>
        </table>
      </div>
      {!loading && rows?.length === 0 && <EmptyState title={empty} />}
      {page && onPage && page.total > 0 && (
        <nav aria-label="Pagination" className="flex items-center justify-between gap-3 border-t border-line px-3 py-2 text-sm text-muted">
          <span>
            {page.page * page.size + 1}–{Math.min((page.page + 1) * page.size, page.total)} of {page.total}
          </span>
          <span className="flex items-center gap-2">
            <Button variant="ghost" size="icon" aria-label="Previous page" disabled={page.page === 0} onClick={() => onPage(page.page - 1)}>
              <ChevronLeft />
            </Button>
            Page {page.page + 1} of {pages}
            <Button variant="ghost" size="icon" aria-label="Next page" disabled={page.page + 1 >= pages} onClick={() => onPage(page.page + 1)}>
              <ChevronRight />
            </Button>
          </span>
        </nav>
      )}
    </div>
  );
}

/** A search box that reports the text when typing pauses. */
export function SearchInput({ value, onChange, label }: { value: string; onChange: (value: string) => void; label: string }) {
  const [text, setText] = useState(value);
  useEffect(() => {
    if (text === value) return;
    const timer = setTimeout(() => onChange(text), 300);
    return () => clearTimeout(timer);
  }, [text, value, onChange]);
  return (
    <div className="relative w-full sm:w-64">
      <Search className="pointer-events-none absolute top-3 left-3 size-4 text-muted" aria-hidden />
      <Input type="search" aria-label={label} placeholder={label} value={text} onChange={(e) => setText(e.target.value)} className="pl-9" />
    </div>
  );
}

export function Toolbar({ children }: { children: ReactNode }) {
  return <div className="mb-3 flex flex-wrap items-center gap-2 [&_select]:w-auto">{children}</div>;
}
