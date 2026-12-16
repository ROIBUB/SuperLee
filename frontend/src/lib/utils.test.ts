import { describe, expect, it } from 'vitest';
import { addDays, formatDate, formatKg, humanize, roleName, weekStartOf } from './utils';

describe('dates and names', () => {
  it('counts days across months', () => {
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28');
  });

  it('starts the week on Sunday', () => {
    expect(weekStartOf('2026-12-16')).toBe('2026-12-13');
    expect(weekStartOf('2026-12-13')).toBe('2026-12-13');
  });

  it('shows a dash for missing values', () => {
    expect(formatDate(null)).toBe('—');
    expect(formatKg(null)).toBe('—');
  });

  it('turns codes into words', () => {
    expect(humanize('READY_TO_RECEIVE')).toBe('Ready to receive');
    expect(humanize('StoreKeeper')).toBe('Store Keeper');
    expect(roleName('DriverManager')).toBe('Transport Manager');
  });
});
