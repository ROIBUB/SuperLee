import { describe, expect, it } from 'vitest';
import type { Permission } from '@/lib/types';
import { visibleNavigation } from './navigation';

const links = (...permissions: Permission[]) =>
  visibleNavigation((p) => permissions.includes(p)).flatMap((group) => group.items.map((item) => item.to));

describe('navigation by permission', () => {
  it('shows everybody the dashboard, their schedule and the settings only', () => {
    expect(links()).toEqual(['/', '/my-schedule', '/settings']);
  });

  it('adds the screens of a role and drops empty groups', () => {
    expect(links('DELIVERIES_MANAGE')).toContain('/logistics/plan');
    expect(links('DELIVERIES_MANAGE')).not.toContain('/employees');
    expect(visibleNavigation(() => false).map((g) => g.label)).not.toContain('Suppliers');
  });
});
