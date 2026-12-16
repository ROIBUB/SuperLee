import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import type { Dashboard } from '@/lib/types';
import { formatDate, formatDay, parseDate } from '@/lib/utils';

const axis = { stroke: 'var(--muted)', fontSize: 12, tickLine: false } as const;
const tooltipStyle = { background: 'var(--surface)', border: '1px solid var(--line)', borderRadius: 8, fontSize: 13, color: 'var(--ink)' };
const dayMonth = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short' });

export function InventoryTrend({ data }: { data: NonNullable<Dashboard['inventoryTrend']> }) {
  return (
    <>
      <div className="h-64" role="img" aria-label={`Units received and sold per day during the last ${data.length} days. The numbers are in the table below.`}>
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data} margin={{ left: -20, right: 4, top: 4 }} barGap={data.length > 30 ? 0 : 2}>
            <CartesianGrid vertical={false} stroke="var(--line)" />
            <XAxis dataKey="date" {...axis} minTickGap={8} tickFormatter={(value: string) => dayMonth.format(parseDate(value))} />
            <YAxis {...axis} axisLine={false} allowDecimals={false} />
            <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'var(--surface-2)' }} labelFormatter={(value) => formatDay(String(value))}
              itemStyle={{ color: 'var(--ink)' }} />
            <Legend iconType="circle" wrapperStyle={{ fontSize: 13 }} formatter={(value) => <span style={{ color: 'var(--ink)' }}>{value}</span>} />
            <Bar dataKey="received" name="Units received" fill="var(--chart-1)" radius={[4, 4, 0, 0]} isAnimationActive={false} />
            <Bar dataKey="sold" name="Units sold" fill="var(--chart-2)" radius={[4, 4, 0, 0]} isAnimationActive={false} />
          </BarChart>
        </ResponsiveContainer>
      </div>
      <details className="mt-2 text-sm">
        <summary className="cursor-pointer text-muted">Show as table</summary>
        <div className="mt-2 max-h-56 overflow-y-auto">
          <table className="w-full text-right tabular-nums">
            <thead><tr><th scope="col" className="text-left">Day</th><th scope="col">Received</th><th scope="col">Sold</th></tr></thead>
            <tbody>
              {data.map((point) => (
                <tr key={point.date} className="border-t border-line"><td className="text-left">{formatDate(point.date)}</td><td>{point.received}</td><td>{point.sold}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </details>
    </>
  );
}
