import { Plus, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Input, Select } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';

export interface LineOption { id: number; label: string }
export interface LineValue { productId: number; quantity: number }

/** Rows of product and quantity, used by sales and orders. */
export function LinesEditor({ options, submitLabel, busy, onSubmit }: {
  options: LineOption[];
  submitLabel: string;
  busy?: boolean;
  onSubmit: (lines: LineValue[]) => void;
}) {
  const [rows, setRows] = useState([{ key: 0, productId: '', quantity: '1' }]);
  const [error, setError] = useState('');
  const change = (key: number, patch: Partial<(typeof rows)[number]>) => setRows(rows.map((r) => (r.key === key ? { ...r, ...patch } : r)));

  const submit = () => {
    const lines = rows.map((r) => ({ productId: Number(r.productId), quantity: Number(r.quantity) }));
    if (lines.some((l) => !l.productId)) return setError('Choose a product in every row');
    if (lines.some((l) => !Number.isInteger(l.quantity) || l.quantity < 1)) return setError('Quantities are whole numbers from 1');
    if (new Set(lines.map((l) => l.productId)).size !== lines.length) return setError('Every product may appear once');
    setError('');
    onSubmit(lines);
  };

  return (
    <form noValidate onSubmit={(e) => { e.preventDefault(); submit(); }} className="space-y-2">
      {rows.map((row, index) => (
        <div key={row.key} className="flex gap-2">
          <Select aria-label={`Product ${index + 1}`} value={row.productId} onChange={(e) => change(row.key, { productId: e.target.value })}>
            <option value="">Choose a product…</option>
            {options.map((o) => <option key={o.id} value={o.id}>{o.label}</option>)}
          </Select>
          <Input aria-label={`Quantity ${index + 1}`} type="number" min={1} className="w-24" value={row.quantity}
            onChange={(e) => change(row.key, { quantity: e.target.value })} />
          <Button variant="ghost" size="icon" aria-label={`Remove row ${index + 1}`} disabled={rows.length === 1}
            onClick={() => setRows(rows.filter((r) => r.key !== row.key))}>
            <Trash2 />
          </Button>
        </div>
      ))}
      {error && <p role="alert" className="text-xs text-danger">{error}</p>}
      <div className="flex justify-between pt-2">
        <Button variant="secondary" size="sm" onClick={() => setRows([...rows, { key: rows.at(-1)!.key + 1, productId: '', quantity: '1' }])}>
          <Plus /> Add row
        </Button>
        <Button type="submit" loading={busy}>{submitLabel}</Button>
      </div>
    </form>
  );
}
