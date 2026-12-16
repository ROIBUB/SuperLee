import type { ColumnDef } from '@tanstack/react-table';
import { ArrowLeft, CalendarClock, MapPin, UserPlus, Users } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import { useUser } from '@/auth/context';
import { Avatar, RoleBadge } from '@/components/ui/avatar';
import { Badge, Card, CardTitle, ErrorState, Facts, PageHeader, Select, Skeleton, StatusBadge } from '@/components/ui/basics';
import { ConfirmButton } from '@/components/ui/dialog';
import { FormButton } from '@/components/ui/form';
import { StatCard } from '@/components/ui/stat';
import { ClearFilters, DataTable, LocalTable, SearchInput, Toolbar } from '@/components/ui/table';
import { api, query } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Branch, Employee, Page, RoleRow } from '@/lib/types';
import { useListState } from '@/lib/useListState';
import { addDays, formatDate, formatMoney, roleName, today } from '@/lib/utils';

const LICENSES = ['A', 'B', 'C', 'C1', 'D'].map((value) => ({ value, label: value }));
const salary = z.coerce.number<string>().int('Whole shekels only').min(34, 'The minimum wage is 34').max(1000);
const licenses = z.preprocess((value) => (Array.isArray(value) ? value : []), z.array(z.string()));

const Roles = ({ roles }: { roles: string | null }) => (
  <span className="flex flex-wrap gap-1">
    {roles?.split(',').map((role) => <RoleBadge key={role} role={role} />)}
  </span>
);

const THRESHOLD_KEY = 'superlee-contract-days';
const daysUntil = (iso: string) => Math.round((Date.parse(iso) - Date.parse(today())) / 86_400_000);
const endsWithin = (employee: Employee, days: number) => employee.status === 'ACTIVE' && employee.endContract <= addDays(today(), days);

/** Active employees, their spread over the branches and the contracts that end soon. */
function Summary({ branches, days, onDays }: { branches: Branch[] | undefined; days: number; onDays: (days: number) => void }) {
  const active = useApi<Page<Employee>>('/employees?status=ACTIVE&sort=endContract&size=200');
  const ending = active.data?.items.filter((e) => endsWithin(e, days));
  return (
    <div className="mb-4 grid gap-3 lg:grid-cols-3">
      <StatCard label="Active employees" value={active.data?.total ?? '…'} icon={Users} to="/employees?status=ACTIVE" />
      <Card className="flex items-start justify-between gap-3 !p-4">
        <div className="min-w-0 flex-1">
          <p className="text-sm text-muted">Active per branch</p>
          <ul className="mt-1 space-y-0.5 text-sm">
            {branches?.map((b) => (
              <li key={b.id} className="flex justify-between gap-3"><span className="truncate">{b.city}</span><strong className="tabular-nums">{b.employees}</strong></li>
            ))}
          </ul>
        </div>
        <span className="flex size-11 items-center justify-center rounded-lg bg-info-bg text-info"><MapPin className="size-6" aria-hidden /></span>
      </Card>
      <Card className="flex items-start justify-between gap-3 !p-4">
        <div className="min-w-0">
          <p className="text-sm text-muted">Contracts ending soon</p>
          <p className="mt-1 font-display text-3xl font-semibold">{ending?.length ?? '…'}</p>
          <label className="text-xs text-muted">within{' '}
            <select aria-label="Contract warning period" className="rounded border border-line bg-surface px-1 py-0.5" value={days} onChange={(e) => onDays(Number(e.target.value))}>
              {[30, 60, 90, 180, 365].map((d) => <option key={d} value={d}>{d} days</option>)}
            </select>
          </label>
        </div>
        <span className="flex size-11 items-center justify-center rounded-lg bg-warn-bg text-warn"><CalendarClock className="size-6" aria-hidden /></span>
      </Card>
    </div>
  );
}

export function EmployeesPage() {
  const list = useListState('fullName');
  const navigate = useNavigate();
  const [threshold, setThreshold] = useState(() => Number(localStorage.getItem(THRESHOLD_KEY)) || 90);
  const changeThreshold = (days: number) => {
    localStorage.setItem(THRESHOLD_KEY, String(days));
    setThreshold(days);
  };
  const roles = useApi<RoleRow[]>('/employees/roles');
  const branches = useApi<Branch[]>('/employees/branches');
  const employees = useApi<Page<Employee>>(
    `/employees${query({ search: list.get('search'), role: list.get('role'), branchId: list.get('branch'), status: list.get('status'), sort: list.sort, page: list.page })}`,
  );
  const hire = useAction((values: object) => api.post('/employees', values), 'Employee hired');

  const columns: ColumnDef<Employee>[] = [
    {
      header: 'Name', meta: { sort: 'fullName' },
      cell: ({ row }) => (
        <Link to={`/employees/${row.original.username}`} className="flex items-center gap-2.5 font-semibold hover:text-brand">
          <Avatar name={row.original.fullName} />
          <span>
            {row.original.fullName}
            <span className="block text-xs font-normal text-muted">{row.original.username}</span>
          </span>
        </Link>
      ),
    },
    { header: 'Roles', cell: ({ row }) => <Roles roles={row.original.roles} /> },
    { header: 'Branch', meta: { sort: 'branchCity' }, cell: ({ row }) => row.original.branchCity },
    { header: 'Contract until', meta: { sort: 'endContract' }, cell: ({ row }) => (
      <span className="whitespace-nowrap">
        {formatDate(row.original.endContract)}
        {endsWithin(row.original, threshold) && <Badge tone="warn" className="ml-2">{daysUntil(row.original.endContract) < 0 ? 'Ended' : `${daysUntil(row.original.endContract)} days`}</Badge>}
      </span>
    ) },
    { header: 'Status', meta: { sort: 'status' }, cell: ({ row }) => <StatusBadge status={row.original.status} /> },
  ];

  return (
    <>
      <PageHeader title="Employees" description="Staff of all branches"
        actions={
          <FormButton
            label="Hire employee" icon={<UserPlus />} drawer submitLabel="Hire"
            schema={z.object({
              username: z.string().regex(/^[A-Za-z0-9._-]{3,50}$/, '3 to 50 letters, digits, dots, dashes or underscores'),
              fullName: z.string().trim().min(1, 'Required').max(100),
              branchId: z.coerce.number<string>({ error: 'Required' }).int(),
              role: z.string().min(1, 'Required'),
              password: z.string().min(8, 'At least 8 characters').max(72),
              hourlySalary: salary,
              bankAccount: z.string().trim().min(1, 'Required').max(50),
              licenses,
            })}
            defaultValues={{ username: '', fullName: '', branchId: '', role: '', password: '', hourlySalary: '40', bankAccount: '', licenses: [] }}
            fields={[
              { name: 'fullName', label: 'Full name' },
              { name: 'username', label: 'User name' },
              { name: 'password', label: 'Initial password', type: 'password' },
              { name: 'branchId', label: 'Branch', type: 'select', options: branches.data?.map((b) => ({ value: String(b.id), label: b.city })) },
              { name: 'role', label: 'Role', type: 'select', options: roles.data?.map((r) => ({ value: r.name, label: roleName(r.name) })) },
              { name: 'hourlySalary', label: 'Hourly salary (₪)', type: 'number' },
              { name: 'bankAccount', label: 'Bank account', wide: true },
              { name: 'licenses', label: 'Driving licences (drivers only)', type: 'checkboxes', options: LICENSES, wide: true },
            ]}
            onSubmit={(values) => hire.mutateAsync(values)}
          />
        }
      />
      <Summary branches={branches.data} days={threshold} onDays={changeThreshold} />
      <Toolbar>
        <SearchInput label="Search by name" value={list.get('search')} onChange={(v) => list.set('search', v)} />
        <Select aria-label="Role" value={list.get('role')} onChange={(e) => list.set('role', e.target.value)}>
          <option value="">All roles</option>
          {roles.data?.map((r) => <option key={r.name} value={r.name}>{roleName(r.name)}</option>)}
        </Select>
        <Select aria-label="Branch" value={list.get('branch')} onChange={(e) => list.set('branch', e.target.value)}>
          <option value="">All branches</option>
          {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.city}</option>)}
        </Select>
        <Select aria-label="Status" value={list.get('status')} onChange={(e) => list.set('status', e.target.value)}>
          <option value="">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="CONTRACT_ENDED">Contract ended</option>
          <option value="DISMISSED">Dismissed</option>
        </Select>
        <ClearFilters active={list.filtered} onClick={list.clear} />
      </Toolbar>
      <DataTable columns={columns} rows={employees.data?.items} loading={employees.isLoading} error={employees.error} retry={employees.refetch}
        empty="No employees match these filters" sort={list.sort} onSort={(v) => list.set('sort', v)} page={employees.data}
        onPage={(v) => list.set('page', String(v))} onRowClick={(e) => navigate(`/employees/${e.username}`)} />
    </>
  );
}

export function EmployeePage() {
  const { username = '' } = useParams();
  const me = useUser();
  const path = `/employees/${encodeURIComponent(username)}`;
  const { data: employee, error, refetch } = useApi<Employee>(path);
  const roles = useApi<RoleRow[]>('/employees/roles');
  const rename = useAction((v: object) => api.put(`${path}/name`, v), 'Name saved');
  const changeSalary = useAction((v: object) => api.put(`${path}/salary`, v), 'Salary saved');
  const extend = useAction((v: object) => api.put(`${path}/contract`, v), 'Contract extended');
  const addRole = useAction((v: object) => api.post(`${path}/roles`, v), 'Role added');
  const removeRole = useAction((role: string) => api.delete(`${path}/roles/${encodeURIComponent(role)}`), 'Role removed');
  const setLicenses = useAction((v: object) => api.put(`${path}/licenses`, v), 'Licences saved');
  const dismiss = useAction(() => api.post(`${path}/dismissal`), 'Employee dismissed');

  if (error) return <ErrorState error={error} retry={refetch} />;
  if (!employee) return <Skeleton className="h-64" />;

  const owned = employee.roles?.split(',') ?? [];
  const held = employee.licenses?.split(',') ?? [];
  const active = employee.status !== 'DISMISSED';

  return (
    <>
      <Link to="/employees" className="mb-3 inline-flex items-center gap-1 text-sm text-muted hover:text-brand"><ArrowLeft className="size-4" /> Employees</Link>
      <div className="mb-2 flex items-center gap-3">
        <Avatar name={employee.fullName} className="size-14 text-base" />
        <span className="flex flex-wrap gap-1">{owned.map((role) => <RoleBadge key={role} role={role} />)}</span>
      </div>
      <PageHeader title={employee.fullName} description={<>{employee.username} · <StatusBadge status={employee.status} />{employee.demo && ' · demo data'}</>}
        actions={active && employee.username !== me.username && (
          <ConfirmButton label="Dismiss" title={`Dismiss ${employee.fullName}?`} confirmLabel="Dismiss employee"
            description="The employee can no longer sign in and leaves the schedule of next week. This cannot be undone."
            onConfirm={() => dismiss.mutateAsync()} />
        )}
      />
      <Card className="mb-4">
        <Facts items={[
          ['Branch', employee.branchCity],
          ['Hourly salary', formatMoney(employee.hourlySalary)],
          ['Contract start', formatDate(employee.startContract)],
          ['Contract end', formatDate(employee.endContract)],
          ['Bank account', employee.bankAccount],
          ...(employee.firedDate ? [['Dismissed on', formatDate(employee.firedDate)] as [string, string]] : []),
        ]} />
        {active && (
          <div className="mt-4 flex flex-wrap gap-2">
            <FormButton label="Change name" variant="secondary" size="sm"
              schema={z.object({ fullName: z.string().trim().min(1, 'Required').max(100) })}
              defaultValues={{ fullName: employee.fullName }} fields={[{ name: 'fullName', label: 'Full name', wide: true }]}
              onSubmit={(v) => rename.mutateAsync(v)} />
            <FormButton label="Change salary" variant="secondary" size="sm" schema={z.object({ hourlySalary: salary })}
              defaultValues={{ hourlySalary: String(employee.hourlySalary) }}
              fields={[{ name: 'hourlySalary', label: 'Hourly salary (₪)', type: 'number', wide: true }]}
              onSubmit={(v) => changeSalary.mutateAsync(v)} />
            <FormButton label="Extend contract" variant="secondary" size="sm" schema={z.object({ endDate: z.string().min(1, 'Required') })}
              defaultValues={{ endDate: employee.endContract }} fields={[{ name: 'endDate', label: 'New end date', type: 'date', wide: true }]}
              onSubmit={(v) => extend.mutateAsync(v)} />
          </div>
        )}
      </Card>

      <div className="grid items-start gap-4 lg:grid-cols-2">
        <Card>
          <CardTitle action={active && (
            <FormButton label="Add role" variant="secondary" size="sm" schema={z.object({ role: z.string().min(1, 'Required') })}
              defaultValues={{ role: '' }}
              fields={[{ name: 'role', label: 'Role', type: 'select', wide: true, options: roles.data?.filter((r) => !owned.includes(r.name)).map((r) => ({ value: r.name, label: roleName(r.name) })) }]}
              onSubmit={(v) => addRole.mutateAsync(v)} />
          )}>Roles</CardTitle>
          <ul className="divide-y divide-line">
            {owned.map((role) => (
              <li key={role} className="flex items-center justify-between py-2 text-sm">
                {roleName(role)}
                {active && owned.length > 1 && (
                  <ConfirmButton label="Remove" size="sm" title={`Remove the role ${roleName(role)}?`}
                    description={`${employee.fullName} loses the permissions of this role at once.`} onConfirm={() => removeRole.mutateAsync(role)} />
                )}
              </li>
            ))}
          </ul>
        </Card>

        {owned.includes('Driver') && (
          <Card>
            <CardTitle action={active && (
              <FormButton label="Edit" variant="secondary" size="sm" title="Driving licences" schema={z.object({ licenses })}
                defaultValues={{ licenses: held }}
                fields={[{ name: 'licenses', label: 'Licences', type: 'checkboxes', options: LICENSES, wide: true, hint: 'No licence includes another one. Select every licence the driver holds.' }]}
                onSubmit={(v) => setLicenses.mutateAsync(v)} />
            )}>Driving licences</CardTitle>
            <p className="flex flex-wrap gap-1">
              {held.length ? held.map((l) => <Badge key={l} tone="info">Licence {l}</Badge>) : <span className="text-sm text-muted">No licence recorded</span>}
            </p>
          </Card>
        )}
      </div>
    </>
  );
}

export function RolesPage() {
  const roles = useApi<RoleRow[]>('/employees/roles');
  const branches = useApi<Branch[]>('/employees/branches');
  const user = useUser();
  const createRole = useAction((v: object) => api.post('/employees/roles', v), 'Role created');
  const createBranch = useAction((v: object) => api.post('/employees/branches', v), 'Branch opened');

  return (
    <>
      <PageHeader title="Roles & branches" description={user.demo ? 'New roles and branches cannot be created in the demo.' : undefined} />
      <div className="grid items-start gap-4 lg:grid-cols-[1fr_2fr]">
        <Card>
          <CardTitle action={!user.demo && (
            <FormButton label="New role" variant="secondary" size="sm"
              schema={z.object({ name: z.string().regex(/^[A-Za-z][A-Za-z ]{1,49}$/, '2 to 50 letters') })}
              defaultValues={{ name: '' }} fields={[{ name: 'name', label: 'Role name', wide: true }]}
              onSubmit={(v) => createRole.mutateAsync(v)} />
          )}>Roles</CardTitle>
          {roles.error ? <ErrorState error={roles.error} retry={roles.refetch} /> : (
            <ul className="divide-y divide-line text-sm">
              {roles.data?.map((r) => (
                <li key={r.name} className="flex justify-between py-2">
                  <Link to={`/employees?role=${encodeURIComponent(r.name)}`} className="hover:text-brand">{roleName(r.name)}</Link>
                  <span className="text-muted">{r.employees} employees</span>
                </li>
              ))}
            </ul>
          )}
        </Card>
        <div>
          <div className="mb-3 flex items-center justify-between">
            <h2 className="font-display text-lg font-semibold">Branches</h2>
            {!user.demo && (
              <FormButton label="Open branch" variant="secondary" size="sm"
                schema={z.object({
                  city: z.string().trim().min(1, 'Required'),
                  shippingArea: z.coerce.number<string>().int().min(0).max(99),
                  phone: z.string().regex(/^[0-9+() -]{7,20}$/, 'Enter a phone number'),
                  contactName: z.string().trim().min(1, 'Required'),
                })}
                defaultValues={{ city: '', shippingArea: '1', phone: '', contactName: '' }}
                fields={[
                  { name: 'city', label: 'City' }, { name: 'shippingArea', label: 'Shipping area', type: 'number' },
                  { name: 'phone', label: 'Phone' }, { name: 'contactName', label: 'Contact person' },
                ]}
                onSubmit={(v) => createBranch.mutateAsync(v)} />
            )}
          </div>
          <LocalTable
            rows={branches.data} loading={branches.isLoading} error={branches.error} retry={branches.refetch}
            search={(b) => `${b.city} ${b.contactName}`} searchLabel="Search branches"
            columns={[
              { header: 'City', accessorKey: 'city', meta: { sort: 'city', value: (b: Branch) => b.city } },
              { header: 'Area', accessorKey: 'shippingArea', meta: { sort: 'area', value: (b: Branch) => b.shippingArea } },
              { header: 'Contact', cell: ({ row }) => `${row.original.contactName} · ${row.original.phone}` },
              { header: 'Employees', accessorKey: 'employees', meta: { align: 'right', sort: 'employees', value: (b: Branch) => b.employees } },
            ]}
          />
        </div>
      </div>
    </>
  );
}
