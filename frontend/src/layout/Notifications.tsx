import { Bell, CheckCheck } from 'lucide-react';
import { Popover } from 'radix-ui';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { EmptyState, ErrorState, Skeleton } from '@/components/ui/basics';
import { Button } from '@/components/ui/button';
import { api } from '@/lib/api';
import { useAction, useApi } from '@/lib/query';
import type { Notification } from '@/lib/types';
import { cn, formatDateTime } from '@/lib/utils';

export function Notifications() {
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();
  const { data, error, refetch } = useApi<Notification[]>('/notifications');
  const markRead = useAction((id: number) => api.post(`/notifications/${id}/read`));
  const markAll = useAction(() => api.post('/notifications/read-all'));
  const unread = data?.filter((n) => n.unread).length ?? 0;

  return (
    <Popover.Root open={open} onOpenChange={setOpen}>
      <Popover.Trigger asChild>
        <Button variant="ghost" size="icon" className="relative" aria-label={`Notifications, ${unread} unread`}>
          <Bell />
          {unread > 0 && (
            <span className="absolute -top-0.5 -right-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-accent px-1 text-[10px] font-bold text-on-brand">
              {unread}
            </span>
          )}
        </Button>
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Content align="end" sideOffset={8} className="pop z-50 w-[min(22rem,calc(100vw-2rem))] rounded-xl border border-line bg-surface shadow-xl">
          <div className="flex items-center justify-between border-b border-line px-3 py-2">
            <h2 className="font-semibold">Notifications</h2>
            <Button variant="ghost" size="sm" disabled={!unread} loading={markAll.isPending} onClick={() => markAll.mutate()}>
              <CheckCheck /> Mark all read
            </Button>
          </div>
          <div className="max-h-96 overflow-y-auto">
            {error ? (
              <ErrorState error={error} retry={refetch} />
            ) : !data ? (
              <div className="space-y-2 p-3"><Skeleton className="h-10" /><Skeleton className="h-10" /></div>
            ) : data.length === 0 ? (
              <EmptyState title="Nothing needs your attention" />
            ) : (
              data.map((n) => (
                <button key={n.id} type="button" className={cn('block w-full border-b border-line px-3 py-2.5 text-left last:border-0 hover:bg-surface-2', !n.unread && 'opacity-65')}
                  onClick={() => {
                    if (n.unread) markRead.mutate(n.id);
                    setOpen(false);
                    navigate(n.link);
                  }}>
                  <span className="flex items-center gap-2 text-sm font-semibold">
                    {n.unread && <span className="size-2 shrink-0 rounded-full bg-accent" aria-label="Unread" />}
                    {n.title}
                  </span>
                  <span className="block text-xs text-muted">{n.message}</span>
                  {n.branchCity && <span className="block text-[11px] font-semibold">{n.branchCity} branch</span>}
                  <span className="block text-[11px] text-muted">{formatDateTime(n.createdAt)}</span>
                </button>
              ))
            )}
          </div>
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  );
}
