import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import type { Dashboard } from '@/lib/types';
import { formatDate, parseDate } from '@/lib/utils';

const axis = { stroke: 'var(--muted)', fontSize: 12, tickLine: false } as const;
const tooltipStyle = { background: 'var(--surface)', border: '1px solid var(--line)', borderRadius: 8, fontSize: 13 };

export function InventoryTrend({ data }: { data: NonNullable<Dashboard['inventoryTrend']> }) {
  return (
    <>
      <div className="h-64" role="img" aria-label="Units received and sold per day during the last two weeks">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data} margin={{ left: -20, right: 4, top: 4 }} barGap={2}>
            <CartesianGrid vertical={false} stroke="var(--line)" />
            <XAxis dataKey="date" {...axis} tickFormatter={(value: string) => String(parseDate(value).getDate())} />
            <YAxis {...axis} axisLine={false} allowDecimals={false} />
            <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'var(--surface-2)' }} labelFormatter={(value) => formatDate(String(value))} />
            <Legend iconType="circle" wrapperStyle={{ fontSize: 13 }} formatter={(value) => <span style={{ color: 'var(--ink)' }}>{value}</span>} />
            <Bar dataKey="received" name="Units received" fill="var(--chart-1)" radius={[4, 4, 0, 0]} isAnimationActive={false} />
            <Bar dataKey="sold" name="Units sold" fill="var(--chart-2)" radius={[4, 4, 0, 0]} isAnimationActive={false} />
          </BarChart>
        </ResponsiveContainer>
      </div>
      <details className="mt-2 text-sm">
        <summary className="cursor-pointer text-muted">Show as table</summary>
        <table className="mt-2 w-full text-right tabular-nums">
          <thead><tr><th className="text-left">Day</th><th>Received</th><th>Sold</th></tr></thead>
          <tbody>
            {data.map((point) => (
              <tr key={point.date} className="border-t border-line"><td className="text-left">{formatDate(point.date)}</td><td>{point.received}</td><td>{point.sold}</td></tr>
            ))}
          </tbody>
        </table>
      </details>
    </>
  );
}

