import { useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, refreshSession, setAccessToken, setSessionEndedHandler } from '@/lib/api';
import type { Account, Session } from '@/lib/types';
import { AuthContext, type Auth } from './context';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Account | null>();
  const [expired, setExpired] = useState(false);
  const client = useQueryClient();

  useEffect(() => {
    setSessionEndedHandler(() => {
      setAccessToken(null);
      setExpired(true);
      setUser(null);
      client.clear();
    });
    refreshSession()
      .then((session) => setUser(session?.user ?? null))
      .catch(() => setUser(null));
  }, [client]);

  const signIn = useCallback(
    (session: Session) => {
      client.clear();
      setAccessToken(session.accessToken);
      setExpired(false);
      setUser(session.user);
    },
    [client],
  );

  const signOut = useCallback(async () => {
    await api.post('/auth/logout').catch(() => {});
    setAccessToken(null);
    setUser(null);
    client.clear();
  }, [client]);

  const value = useMemo<Auth>(
    () => ({ user, expired, signIn, signOut, may: (permission) => !!user?.permissions.includes(permission) }),
    [user, expired, signIn, signOut],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
