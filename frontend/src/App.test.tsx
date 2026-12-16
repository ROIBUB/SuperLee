import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { App } from './App';
import { account, fakeServer, renderWith } from './test/render';

describe('App', () => {
  it('shows the login to visitors', async () => {
    fakeServer({ 'GET /auth/demo': { body: [] } });
    renderWith(<App />, { user: null, path: '/employees' });
    expect(await screen.findByRole('heading', { name: 'Welcome back' })).toBeInTheDocument();
  });

  it('refuses a page without the permission', async () => {
    fakeServer({ 'GET /notifications': { body: [] } });
    renderWith(<App />, { user: account(['SALES_MANAGE']), path: '/employees' });
    expect(await screen.findByText('You do not have access to this page')).toBeInTheDocument();
  });

  it('waits while the session is being restored', () => {
    renderWith(<App />, { auth: { user: undefined } });
    expect(screen.getByRole('status', { name: 'Loading' })).toBeInTheDocument();
  });
});
