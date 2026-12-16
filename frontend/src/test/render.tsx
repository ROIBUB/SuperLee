import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { Tooltip } from 'radix-ui';
import type { ReactNode } from 'react';
import { MemoryRouter } from 'react-router';
import { AuthContext, type Auth } from '@/auth/context';
import type { Account, Permission } from '@/lib/types';

export const account = (permissions: Permission[] = []): Account => ({
  username: 'tester', fullName: 'Test User', branchId: 0, branchCity: "Be'er Sheva", roles: ['Cashier'], permissions, demo: false,
});

export function renderWith(ui: ReactNode, { user = account(), path = '/', auth = {} }: { user?: Account | null; path?: string; auth?: Partial<Auth> } = {}) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const value: Auth = {
    user, expired: false, signIn: () => {}, signOut: async () => {}, may: (p) => !!user?.permissions.includes(p), ...auth,
  };
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[path]}>
        <AuthContext.Provider value={value}>
          <Tooltip.Provider>{ui}</Tooltip.Provider>
        </AuthContext.Provider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

/** Answers the requests of the page. The keys are "METHOD /path" without the /api/v1 prefix. */
export function fakeServer(routes: Record<string, { status?: number; body?: unknown }>) {
  const calls: { key: string; body: unknown }[] = [];
  globalThis.fetch = async (input, init) => {
    const url = String(input instanceof Request ? input.url : input);
    const key = `${init?.method ?? 'GET'} ${url.replace(/^.*\/api\/v1/, '')}`;
    calls.push({ key, body: init?.body ? JSON.parse(String(init.body)) : undefined });
    const { status = 200, body = {} } = routes[key] ?? { status: 404, body: { detail: `No fake for ${key}` } };
    return new Response(status === 204 ? null : JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
  };
  return calls;
}
