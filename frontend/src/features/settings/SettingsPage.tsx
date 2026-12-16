import { z } from 'zod';
import { useAuth, useUser } from '@/auth/context';
import { Card, CardTitle, Facts, PageHeader } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { Form } from '@/components/ui/form';
import { api } from '@/lib/api';
import { useAction } from '@/lib/query';
import { humanize, roleName } from '@/lib/utils';
import { useTheme, type ThemeChoice } from '@/theme/theme';

export function SettingsPage() {
  const user = useUser();
  const { signOut } = useAuth();
  const { choice, setTheme } = useTheme();
  const change = useAction((v: object) => api.post('/auth/password', v), 'Password changed. Please sign in again.');

  return (
    <>
      <PageHeader title="Settings" />
      <div className="grid items-start gap-4 lg:grid-cols-2">
        <Card className="lg:col-span-2">
          <CardTitle>Profile</CardTitle>
          <Facts items={[
            ['Name', user.fullName], ['User name', user.username], ['Branch', user.branchCity], ['Roles', user.roles.map(roleName).join(', ')],
          ]} />
        </Card>
        <Card>
          <CardTitle>Preferences</CardTitle>
          <fieldset>
            <legend className="mb-2 text-sm font-semibold">Theme</legend>
            <div className="flex gap-2">
              {(['light', 'dark', 'system'] as ThemeChoice[]).map((value) => (
                <Button key={value} variant={choice === value ? 'primary' : 'secondary'} aria-pressed={choice === value} onClick={() => setTheme(value)}>
                  {humanize(value)}
                </Button>
              ))}
            </div>
          </fieldset>
        </Card>
        <Card>
          <CardTitle>Security</CardTitle>
          {user.demo ? (
            <p className="text-sm text-muted">The password of a demo account cannot be changed.</p>
          ) : (
            <Form
              submitLabel="Change password"
              schema={z
                .object({
                  currentPassword: z.string().min(1, 'Required'),
                  newPassword: z.string().min(8, 'At least 8 characters').max(72),
                  repeat: z.string(),
                })
                .refine((v) => v.newPassword === v.repeat, { path: ['repeat'], message: 'The passwords differ' })}
              defaultValues={{ currentPassword: '', newPassword: '', repeat: '' }}
              fields={[
                { name: 'currentPassword', label: 'Current password', type: 'password', wide: true },
                { name: 'newPassword', label: 'New password', type: 'password' },
                { name: 'repeat', label: 'Repeat new password', type: 'password' },
              ]}
              onSubmit={async ({ currentPassword, newPassword }) => {
                await change.mutateAsync({ currentPassword, newPassword });
                await signOut();
              }}
            />
          )}
        </Card>
      </div>
    </>
  );
}
