import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export const cn = (...inputs: ClassValue[]) => twMerge(clsx(inputs));

const money = new Intl.NumberFormat('en-IL', { style: 'currency', currency: 'ILS' });
const dates = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
const shortDates = new Intl.DateTimeFormat('en-GB', { weekday: 'short', day: 'numeric', month: 'short' });
const dateTimes = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

/** Reads a date without time as a local date. */
export const parseDate = (iso: string) => new Date(iso.length === 10 ? `${iso}T00:00:00` : iso);

export const formatMoney = (value: number) => money.format(value);
export const formatDate = (iso: string | null | undefined) => (iso ? dates.format(parseDate(iso)) : '—');
export const formatDay = (iso: string) => shortDates.format(parseDate(iso));
export const formatDateTime = (iso: string) => dateTimes.format(parseDate(iso));
export const formatTime = (time: string | null | undefined) => (time ? time.slice(0, 5) : '—');
export const formatKg = (value: number | null | undefined) =>
  value == null ? '—' : `${value.toLocaleString('en', { maximumFractionDigits: 1 })} kg`;

export function toIsoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function addDays(iso: string, days: number): string {
  const date = parseDate(iso);
  date.setDate(date.getDate() + days);
  return toIsoDate(date);
}

export const today = () => toIsoDate(new Date());

/** Weeks start on Sunday. */
export const weekStartOf = (iso: string) => addDays(iso, -parseDate(iso).getDay());

/** "StoreManager" becomes "Store Manager", "READY_TO_RECEIVE" becomes "Ready to receive". */
export function humanize(value: string): string {
  if (value.includes('_') || value === value.toUpperCase()) {
    const words = value.replaceAll('_', ' ').toLowerCase();
    return words.charAt(0).toUpperCase() + words.slice(1);
  }
  return value.replace(/([a-z])([A-Z])/g, '$1 $2');
}

export const roleName = (role: string) => (role === 'HrManager' ? 'HR Manager' : role === 'DriverManager' ? 'Transport Manager' : humanize(role));
