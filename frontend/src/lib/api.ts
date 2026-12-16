import type { Session } from './types';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
  }
}

let accessToken: string | null = null;
let onSessionEnded: () => void = () => {};
let refreshing: Promise<Session | null> | null = null;

export const setAccessToken = (token: string | null) => {
  accessToken = token;
};

export const setSessionEndedHandler = (handler: () => void) => {
  onSessionEnded = handler;
};

async function send(method: string, path: string, body?: unknown): Promise<Response> {
  const headers: Record<string, string> = { 'X-SuperLee-Client': 'web' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  try {
    return await fetch(`/api/v1${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new ApiError(0, 'NETWORK', 'The server cannot be reached. Check your connection and try again.');
  }
}

async function read<T>(response: Response): Promise<T> {
  const text = await response.text();
  let data: Record<string, unknown> | null = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    // Not from the API, for example the error page of a proxy
  }
  if (!response.ok) {
    throw new ApiError(
      response.status,
      (data?.code as string) ?? 'ERROR',
      (data?.detail as string) ?? 'The server is not available right now. Please try again.',
      (data?.fieldErrors as Record<string, string>) ?? {},
    );
  }
  return data as T;
}

/** Gets a new access token with the session cookie. Parallel callers share one request. */
export function refreshSession(): Promise<Session | null> {
  refreshing ??= send('POST', '/auth/refresh')
    .then((response) => (response.status === 204 ? null : read<Session>(response)))
    .then((session) => {
      accessToken = session?.accessToken ?? null;
      return session;
    })
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  let response = await send(method, path, body);
  if (response.status === 401 && accessToken && !path.startsWith('/auth/login')) {
    if (await refreshSession()) {
      response = await send(method, path, body);
    } else {
      onSessionEnded();
    }
  }
  return read<T>(response);
}

export const api = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T = void>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T = void>(path: string, body?: unknown) => request<T>('PUT', path, body),
  delete: <T = void>(path: string) => request<T>('DELETE', path),
};

/** Builds a query string without empty values. */
export function query(params: Record<string, string | number | null | undefined>): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== '') search.set(key, String(value));
  });
  const text = search.toString();
  return text ? `?${text}` : '';
}
