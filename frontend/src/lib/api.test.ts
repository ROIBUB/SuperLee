import { describe, expect, it, vi } from 'vitest';
import { fakeServer } from '@/test/render';
import { api, ApiError, setAccessToken, setSessionEndedHandler } from './api';

describe('API client', () => {
  it('turns a problem answer into an error with code and fields', async () => {
    fakeServer({ 'POST /employees': { status: 400, body: { detail: 'Invalid', code: 'VALIDATION_FAILED', fieldErrors: { username: 'Taken' } } } });
    const error = await api.post('/employees', {}).catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({ status: 400, code: 'VALIDATION_FAILED' });
  });

  it('ends the session when it cannot be renewed', async () => {
    const calls = fakeServer({ 'GET /dashboard': { status: 401 }, 'POST /auth/refresh': { status: 204 } });
    const ended = vi.fn();
    setAccessToken('old');
    setSessionEndedHandler(ended);
    await expect(api.get('/dashboard')).rejects.toBeInstanceOf(ApiError);
    expect(calls.map((c) => c.key)).toContain('POST /auth/refresh');
    expect(ended).toHaveBeenCalled();
  });
});
