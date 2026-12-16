import { flexRender, getCoreRowModel, useReactTable, type ColumnDef } from '@tanstack/react-table';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, FilterX, Search } from 'lucide-react';
import { useEffect, useState, type ReactNode } from 'react';
import type { Page } from '@/lib/types';
import { cn } from '@/lib/utils';
import { EmptyState, ErrorState, Input, Select, Skeleton } from './basics';
import { Button } from './button';

declare module '@tanstack/react-table' {
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  interface ColumnMeta<TData, TValue> {
    /** The field name the server sorts by, or in a local table any name that makes the column sortable. */
    sort?: string;
    /** What a local table sorts by. */
    value?: (row: TData) => string | number | null | undefined;
    align?: 'right';
  }
}

export interface TableFilter<T> {
  label: string;
  options: { value: string; label: string }[];
  match: (row: T, value: string) => boolean;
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
  rowClass?: (row: T) => string | false;
  /** On a narrow screen every row becomes a card with the column names beside the values. */
  stacked?: boolean;
}

export function DataTable<T>({ columns, rows, loading, error, retry, empty = 'Nothing to show', onRowClick, sort, onSort, page, onPage, rowClass, stacked }: Props<T>) {
  const table = useReactTable({ data: rows ?? [], columns, getCoreRowModel: getCoreRowModel() });
  const [sortField, direction] = (sort ?? '').split(',');
  const pages = page ? Math.max(1, Math.ceil(page.total / page.size)) : 1;

  if (error) return <div className="rounded-xl border border-line bg-surface"><ErrorState error={error} retry={retry} /></div>;

  return (
    <div className="overflow-hidden rounded-xl border border-line bg-surface">
      <div className="relative overflow-x-auto">
        <table className={cn('w-full text-left text-sm', stacked && 'stacked')}>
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
                        <button type="button" className="inline-flex items-center gap-1 uppercase hover:text-ink"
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
                {onRowClick && <th scope="col" className="w-8"><span className="sr-only">Open</span></th>}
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
                    className={cn('group border-t border-line transition-colors', onRowClick && 'cursor-pointer hover:bg-surface-2/60', rowClass?.(row.original))}>
                    {row.getVisibleCells().map((cell) => (
                      <td key={cell.id} data-label={typeof cell.column.columnDef.header === 'string' ? cell.column.columnDef.header : undefined}
                        className={cn('px-3 py-2.5 align-middle', cell.column.columnDef.meta?.align === 'right' && 'text-right tabular-nums')}>
                        {flexRender(cell.column.columnDef.cell, cell.getContext())}
                      </td>
                    ))}
                    {onRowClick && (
                      <td className="pr-2 text-muted"><ChevronRight className="size-4 transition-transform group-hover:translate-x-0.5" aria-hidden /></td>
                    )}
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

const compare = (a: string | number | null | undefined, b: string | number | null | undefined) =>
  typeof a === 'number' && typeof b === 'number' ? a - b : String(a ?? '').localeCompare(String(b ?? ''), 'en', { numeric: true });

/** A table of a list that is loaded as a whole: search, filters, sort and pages happen in the browser. */
export function LocalTable<T>({ search, searchLabel = 'Search', filters = [], pageSize = 20, rows, ...table }: Omit<Props<T>, 'sort' | 'onSort' | 'page' | 'onPage'> & {
  search?: (row: T) => string;
  searchLabel?: string;
  filters?: TableFilter<T>[];
  pageSize?: number;
}) {
  const [text, setText] = useState('');
  const [chosen, setChosen] = useState<Record<string, string>>({});
  const [sort, setSort] = useState('');
  const [page, setPage] = useState(0);

  const needle = text.trim().toLowerCase();
  let found = (rows ?? []).filter((row) =>
    (!needle || search?.(row).toLowerCase().includes(needle)) && filters.every((f) => !chosen[f.label] || f.match(row, chosen[f.label])));
  const [field, direction] = sort.split(',');
  const value = table.columns.find((c) => c.meta?.sort === field)?.meta?.value;
  if (value) found = [...found].sort((a, b) => compare(value(a), value(b)) * (direction === 'desc' ? -1 : 1));
  const current = Math.min(page, Math.max(0, Math.ceil(found.length / pageSize) - 1));
  const filtered = !!needle || Object.values(chosen).some(Boolean);

  return (
    <>
      <Toolbar>
        {search && <SearchInput label={searchLabel} value={text} onChange={(v) => { setText(v); setPage(0); }} />}
        {filters.map((filter) => (
          <Select key={filter.label} aria-label={filter.label} value={chosen[filter.label] ?? ''}
            onChange={(e) => { setChosen({ ...chosen, [filter.label]: e.target.value }); setPage(0); }}>
            <option value="">{filter.label}: all</option>
            {filter.options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
          </Select>
        ))}
        <ClearFilters active={filtered} onClick={() => { setText(''); setChosen({}); setPage(0); }} />
        <ResultCount total={rows ? found.length : undefined} />
      </Toolbar>
      <DataTable {...table} empty={filtered ? 'Nothing matches these filters' : table.empty}
        rows={rows && found.slice(current * pageSize, (current + 1) * pageSize)}
        sort={sort} onSort={(v) => { setSort(v); setPage(0); }}
        page={found.length > pageSize ? { items: [], page: current, size: pageSize, total: found.length } : undefined} onPage={setPage} />
    </>
  );
}

export function ClearFilters({ active, onClick }: { active: boolean; onClick: () => void }) {
  return active ? <Button variant="ghost" size="sm" onClick={onClick}><FilterX /> Clear filters</Button> : null;
}

export function ResultCount({ total }: { total: number | undefined }) {
  return total === undefined ? null : <span className="ml-auto text-sm text-muted" role="status">{total} {total === 1 ? 'result' : 'results'}</span>;
}

/** A search box that reports the text when typing pauses. */
export function SearchInput({ value, onChange, label }: { value: string; onChange: (value: string) => void; label: string }) {
  const [text, setText] = useState(value);
  // The value was changed from outside, for example by "Clear filters"
  useEffect(() => setText(value), [value]);
  return (
    <div className="relative w-full sm:w-64">
      <Search className="pointer-events-none absolute top-3 left-3 size-4 text-muted" aria-hidden />
      <Input type="search" aria-label={label} placeholder={label} value={text} className="pl-9"
        onChange={(e) => setText(e.target.value)} />
      <Debounced text={text} value={value} onChange={onChange} />
    </div>
  );
}

function Debounced({ text, value, onChange }: { text: string; value: string; onChange: (value: string) => void }) {
  useEffect(() => {
    if (text === value) return;
    const timer = setTimeout(() => onChange(text), 300);
    return () => clearTimeout(timer);
    // Only typing starts the timer: a change of the value from outside must win over older text
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [text]);
  return null;
}

export function Toolbar({ children }: { children: ReactNode }) {
  return <div className="mb-3 flex flex-wrap items-center gap-2 [&_select]:w-auto">{children}</div>;
}
