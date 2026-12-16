import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { account, fakeServer, renderWith } from '@/test/render';
import { LoginPage } from './LoginPage';

const demo = { body: [{ key: 'cashier', label: 'Cashier', description: 'Sales' }] };

describe('LoginPage', () => {
  it('asks for both fields and can reveal the password', async () => {
    const calls = fakeServer({ 'GET /auth/demo': { body: [] } });
    renderWith(<LoginPage />, { user: null });
    await userEvent.click(screen.getByRole('button', { name: 'Sign In' }));
    expect(await screen.findByText('Enter your user name')).toBeInTheDocument();
    expect(screen.getByText('Enter your password')).toBeInTheDocument();
    expect(calls.filter((c) => c.key.startsWith('POST'))).toHaveLength(0);

    const password = screen.getByLabelText('Password');
    await userEvent.click(screen.getByRole('button', { name: 'Show password' }));
    expect(password).toHaveAttribute('type', 'text');
  });

  it('shows why the server refused', async () => {
    fakeServer({ 'GET /auth/demo': { body: [] }, 'POST /auth/login': { status: 401, body: { detail: 'Wrong user name or password' } } });
    renderWith(<LoginPage />, { user: null });
    await userEvent.type(screen.getByLabelText('Username'), 'dana');
    await userEvent.type(screen.getByLabelText('Password'), 'secret123');
    await userEvent.click(screen.getByRole('button', { name: 'Sign In' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong user name or password');
  });

  it('enters the demo with a chosen role', async () => {
    const session = { accessToken: 'token', expiresInSeconds: 900, user: account() };
    const calls = fakeServer({ 'GET /auth/demo': demo, 'POST /auth/demo': { body: session } });
    const signIn = vi.fn();
    renderWith(<LoginPage />, { user: null, auth: { signIn } });
    await userEvent.click(await screen.findByRole('button', { name: 'Explore Demo' }));
    await userEvent.click(screen.getByRole('button', { name: /^Cashier/ }));
    await vi.waitFor(() => expect(signIn).toHaveBeenCalled());
    expect(calls.find((c) => c.key === 'POST /auth/demo')?.body).toEqual({ account: 'cashier' });
  });

  it('offers no demo when there is none', async () => {
    fakeServer({ 'GET /auth/demo': { body: [] } });
    renderWith(<LoginPage />, { user: null });
    await screen.findByRole('button', { name: 'Sign In' });
    expect(screen.queryByRole('button', { name: 'Explore Demo' })).not.toBeInTheDocument();
  });
});
