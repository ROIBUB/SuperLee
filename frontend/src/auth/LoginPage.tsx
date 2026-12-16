import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery } from '@tanstack/react-query';
import { ArrowRight, Eye, EyeOff, Lock, Moon, Sun, User } from 'lucide-react';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { Input } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { Dialog } from '@/components/ui/dialog';
import { FieldShell } from '@/components/ui/form';
import { Logo } from '@/components/Logo';
import { api } from '@/lib/api';
import type { DemoAccount, Session } from '@/lib/types';
import { useTheme } from '@/theme/theme';
import { useAuth } from './context';
import { Storefront } from './Storefront';

const schema = z.object({
  username: z.string().trim().min(1, 'Enter your user name'),
  password: z.string().min(1, 'Enter your password'),
});

export function LoginPage() {
  const { signIn, expired } = useAuth();
  const { dark, setTheme } = useTheme();
  const [visible, setVisible] = useState(false);
  const [choosing, setChoosing] = useState(false);
  const { register, handleSubmit, formState } = useForm({ resolver: zodResolver(schema), defaultValues: { username: '', password: '' } });

  const login = useMutation({ mutationFn: (values: z.infer<typeof schema>) => api.post<Session>('/auth/login', values), onSuccess: signIn });
  const demoLogin = useMutation({ mutationFn: (account: string) => api.post<Session>('/auth/demo', { account }), onSuccess: signIn });
  const demo = useQuery({ queryKey: ['demo-accounts'], queryFn: () => api.get<DemoAccount[]>('/auth/demo') });
  const { errors } = formState;

  return (
    <div className="grid min-h-screen lg:grid-cols-[minmax(0,6fr)_minmax(0,5fr)]">
      <aside className="hidden flex-col justify-between overflow-hidden bg-[#12352a] text-[#f3ecdc] lg:flex">
        <div className="px-12 pt-10">
          <Logo className="text-2xl" />
          <p className="mt-10 max-w-md font-display text-5xl leading-tight font-semibold">From supplier to shelf.</p>
          <p className="mt-4 max-w-md text-[#c3d3c0]">Staff, stock, purchasing and deliveries of the whole chain in one place.</p>
        </div>
        <Storefront className="w-full" />
      </aside>

      <main className="relative flex items-center justify-center bg-bg px-5 py-16">
        <Button variant="ghost" size="icon" className="absolute top-4 right-4" aria-label={dark ? 'Use light theme' : 'Use dark theme'}
          onClick={() => setTheme(dark ? 'light' : 'dark')}>
          {dark ? <Sun /> : <Moon />}
        </Button>
        <div className="w-full max-w-sm">
          <Logo className="mb-8 text-brand lg:hidden" />
          <h1 className="font-display text-3xl font-semibold">Welcome back</h1>
          <p className="mt-1 mb-6 text-sm text-muted">Sign in to the SuperLee retail management system.</p>

          {(expired || login.error || demoLogin.error) && (
            <p role="alert" className="mb-4 rounded-lg bg-danger-bg px-3 py-2 text-sm text-danger">
              {login.error?.message ?? demoLogin.error?.message ?? 'Your session has ended. Please sign in again.'}
            </p>
          )}

          <form onSubmit={handleSubmit((values) => login.mutate(values))} noValidate className="space-y-4">
            <FieldShell label="Username" htmlFor="username" error={errors.username?.message}>
              <div className="relative">
                <User className="pointer-events-none absolute top-3 left-3 size-4 text-muted" aria-hidden />
                <Input id="username" autoComplete="username" autoCapitalize="none" className="pl-9" aria-invalid={!!errors.username} {...register('username')} />
              </div>
            </FieldShell>
            <FieldShell label="Password" htmlFor="password" error={errors.password?.message}>
              <div className="relative">
                <Lock className="pointer-events-none absolute top-3 left-3 size-4 text-muted" aria-hidden />
                <Input id="password" type={visible ? 'text' : 'password'} autoComplete="current-password" className="px-9"
                  aria-invalid={!!errors.password} {...register('password')} />
                <button type="button" className="absolute top-3 right-3 text-muted" aria-label={visible ? 'Hide password' : 'Show password'}
                  aria-pressed={visible} onClick={() => setVisible(!visible)}>
                  {visible ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
                </button>
              </div>
            </FieldShell>
            <Button type="submit" size="lg" className="w-full" loading={login.isPending}>
              Sign In
            </Button>
          </form>

          {!!demo.data?.length && (
            <>
              <div className="my-5 flex items-center gap-3 text-xs text-muted">
                <span className="h-px flex-1 bg-line" />
                or
                <span className="h-px flex-1 bg-line" />
              </div>
              <Button variant="accent" size="lg" className="w-full" onClick={() => setChoosing(true)}>
                Explore Demo <ArrowRight />
              </Button>
              <p className="mt-2 text-center text-xs text-muted">No account needed. All data is fictitious.</p>
              <Dialog title="Explore the demo" description="Choose a role to see the system through its eyes." open={choosing} onOpenChange={setChoosing}>
                <ul className="space-y-2">
                  {demo.data.map((account) => (
                    <li key={account.key}>
                      <button type="button" disabled={demoLogin.isPending}
                        className="flex w-full items-center justify-between gap-3 rounded-lg border border-line px-3 py-2.5 text-left hover:bg-surface-2"
                        onClick={() => {
                          setChoosing(false);
                          demoLogin.mutate(account.key);
                        }}>
                        <span>
                          <span className="block font-semibold">{account.label}</span>
                          <span className="block text-xs text-muted">{account.description}</span>
                        </span>
                        <ArrowRight className="size-4 shrink-0 text-muted" aria-hidden />
                      </button>
                    </li>
                  ))}
                </ul>
              </Dialog>
            </>
          )}
        </div>
      </main>
    </div>
  );
}
