import { createContext, useContext } from 'react';
import type { Account, Permission, Session } from '@/lib/types';

export interface Auth {
  /** undefined while the saved session is being restored. */
  user: Account | null | undefined;
  expired: boolean;
  signIn: (session: Session) => void;
  signOut: () => Promise<void>;
  may: (permission: Permission) => boolean;
}

export const AuthContext = createContext<Auth | null>(null);

export function useAuth(): Auth {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error('AuthProvider is missing');
  return auth;
}

/** The signed-in user. For pages that are only shown after the login. */
export function useUser(): Account {
  const { user } = useAuth();
  if (!user) throw new Error('No user is signed in');
  return user;
}
