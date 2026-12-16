import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react';
import { Popover } from 'radix-ui';
import { useEffect, useRef, useState, type KeyboardEvent } from 'react';
import { addDays, cn, formatDate, parseDate, toIsoDate, today, weekStartOf } from '@/lib/utils';
import { fieldStyles } from './basics';
import { Button } from './button';

const monthName = new Intl.DateTimeFormat('en-GB', { month: 'long', year: 'numeric' });
const isDate = (text: string) => /^\d{4}-\d{2}-\d{2}$/.test(text) && toIsoDate(parseDate(text)) === text;

const addMonths = (iso: string, months: number) => {
  const date = parseDate(iso);
  const day = date.getDate();
  date.setDate(1);
  date.setMonth(date.getMonth() + months);
  date.setDate(Math.min(day, new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate()));
  return toIsoDate(date);
};

interface Props {
  value: string;
  onChange: (value: string) => void;
  onBlur?: () => void;
  min?: string;
  max?: string;
  id?: string;
  className?: string;
  'aria-label'?: string;
  'aria-invalid'?: boolean;
  'aria-describedby'?: string;
}

/** A date that can be typed as YYYY-MM-DD or chosen in a calendar with the mouse or the keyboard. */
export function DatePicker({ value, onChange, onBlur, min, max, className, ...input }: Props) {
  const [text, setText] = useState(value);
  const [open, setOpen] = useState(false);
  const [focused, setFocused] = useState(value || today());
  const grid = useRef<HTMLTableElement>(null);
  useEffect(() => setText(value), [value]);

  const allowed = (iso: string) => (!min || iso >= min) && (!max || iso <= max);
  const firstOfMonth = `${focused.slice(0, 7)}-01`;
  const start = weekStartOf(firstOfMonth);
  const days = Array.from({ length: 42 }, (_, i) => addDays(start, i));

  const choose = (iso: string) => {
    onChange(iso);
    setText(iso);
    setOpen(false);
  };

  const move = (event: KeyboardEvent) => {
    const next = {
      ArrowLeft: addDays(focused, -1), ArrowRight: addDays(focused, 1), ArrowUp: addDays(focused, -7), ArrowDown: addDays(focused, 7),
      PageUp: addMonths(focused, -1), PageDown: addMonths(focused, 1),
    }[event.key];
    if (!next) return;
    event.preventDefault();
    setFocused(next);
    requestAnimationFrame(() => grid.current?.querySelector<HTMLElement>(`[data-date="${next}"]`)?.focus());
  };

  return (
    <span className={cn('relative inline-flex w-full min-w-40', className)}>
      <input
        {...input}
        className={cn(fieldStyles, 'pr-10 tabular-nums')}
        placeholder="YYYY-MM-DD"
        inputMode="numeric"
        autoComplete="off"
        value={text}
        onChange={(event) => {
          const typed = event.target.value.trim();
          setText(typed);
          if (typed === '') onChange('');
          else if (isDate(typed) && allowed(typed)) onChange(typed);
        }}
        onBlur={() => {
          setText(value);
          onBlur?.();
        }}
      />
      <Popover.Root
        open={open}
        onOpenChange={(next) => {
          if (next) setFocused(value || (min && today() < min ? min : today()));
          setOpen(next);
        }}
      >
        <Popover.Trigger asChild>
          <button type="button" aria-label={`Open calendar${value ? `, ${formatDate(value)} chosen` : ''}`}
            className="absolute top-1 right-1 flex size-8 items-center justify-center rounded-md text-muted hover:bg-surface-2">
            <CalendarDays className="size-4" />
          </button>
        </Popover.Trigger>
        <Popover.Portal>
          <Popover.Content align="end" sideOffset={6} className="pop z-60 w-72 rounded-xl border border-line bg-surface p-3 shadow-xl"
            onOpenAutoFocus={(event) => {
              event.preventDefault();
              grid.current?.querySelector<HTMLElement>('[tabindex="0"]')?.focus();
            }}>
            <div className="mb-2 flex items-center justify-between">
              <Button variant="ghost" size="icon" aria-label="Previous month" onClick={() => setFocused(addMonths(focused, -1))}><ChevronLeft /></Button>
              <span className="text-sm font-semibold" aria-live="polite">{monthName.format(parseDate(focused))}</span>
              <Button variant="ghost" size="icon" aria-label="Next month" onClick={() => setFocused(addMonths(focused, 1))}><ChevronRight /></Button>
            </div>
            <table ref={grid} role="grid" className="w-full text-center text-sm" onKeyDown={move}>
              <thead>
                <tr className="text-xs text-muted">{['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'].map((d) => <th key={d} scope="col" className="py-1 font-semibold">{d}</th>)}</tr>
              </thead>
              <tbody>
                {Array.from({ length: 6 }, (_, week) => (
                  <tr key={week}>
                    {days.slice(week * 7, week * 7 + 7).map((day) => (
                      <td key={day}>
                        <button type="button" data-date={day} tabIndex={day === focused ? 0 : -1} aria-label={formatDate(day)}
                          aria-pressed={day === value} aria-current={day === today() ? 'date' : undefined} disabled={!allowed(day)}
                          onClick={() => choose(day)}
                          className={cn('size-9 rounded-md tabular-nums hover:bg-surface-2 disabled:opacity-30 disabled:hover:bg-transparent',
                            day.slice(0, 7) !== focused.slice(0, 7) && 'text-muted/60',
                            day === today() && 'font-bold text-brand underline',
                            day === value && 'bg-brand text-on-brand hover:bg-brand-hover')}>
                          {Number(day.slice(8))}
                        </button>
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </Popover.Content>
        </Popover.Portal>
      </Popover.Root>
    </span>
  );
}
