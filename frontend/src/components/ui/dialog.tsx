import { X } from 'lucide-react';
import { Dialog as Base } from 'radix-ui';
import { useState, type ReactNode } from 'react';
import { cn } from '@/lib/utils';
import { Button } from './button';

interface Props {
  title: string;
  description?: ReactNode;
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** A drawer slides in from the side and suits longer content. */
  drawer?: boolean;
  children: ReactNode;
}

export function Dialog({ title, description, open, onOpenChange, drawer, children }: Props) {
  return (
    <Base.Root open={open} onOpenChange={onOpenChange}>
      <Base.Portal>
        <Base.Overlay className="fixed inset-0 z-40 bg-black/45" />
        <Base.Content
          {...(description ? {} : { 'aria-describedby': undefined })}
          className={cn(
            'pop fixed z-50 overflow-y-auto border-line bg-surface p-5 shadow-xl',
            drawer
              ? 'inset-y-0 right-0 w-full max-w-lg border-l'
              : 'top-1/2 left-1/2 max-h-[90vh] w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 rounded-xl border',
          )}
        >
          <div className="mb-4 flex items-start justify-between gap-3">
            <div>
              <Base.Title className="font-display text-xl font-semibold">{title}</Base.Title>
              {description && <Base.Description className="mt-1 text-sm text-muted">{description}</Base.Description>}
            </div>
            <Base.Close asChild>
              <Button variant="ghost" size="icon" aria-label="Close">
                <X />
              </Button>
            </Base.Close>
          </div>
          {children}
        </Base.Content>
      </Base.Portal>
    </Base.Root>
  );
}

/** A button that asks before an action that cannot be taken back. */
export function ConfirmButton({ label, title, description, confirmLabel, onConfirm, variant = 'danger', size = 'md', icon, disabled }: {
  label: string;
  title: string;
  description: ReactNode;
  confirmLabel?: string;
  onConfirm: () => Promise<unknown>;
  variant?: 'danger' | 'primary' | 'secondary' | 'ghost';
  size?: 'sm' | 'md' | 'icon';
  icon?: ReactNode;
  disabled?: boolean;
}) {
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const confirm = async () => {
    setBusy(true);
    try {
      await onConfirm();
      setOpen(false);
    } catch {
      // The action reports its own errors
    } finally {
      setBusy(false);
    }
  };
  return (
    <>
      <Button variant={variant} size={size} disabled={disabled} onClick={() => setOpen(true)} aria-label={size === 'icon' ? label : undefined}>
        {icon}
        {size !== 'icon' && label}
      </Button>
      <Dialog title={title} description={description} open={open} onOpenChange={setOpen}>
        <div className="flex justify-end gap-2">
          <Button variant="secondary" onClick={() => setOpen(false)}>
            Cancel
          </Button>
          <Button variant={variant === 'danger' ? 'danger' : 'primary'} loading={busy} onClick={confirm}>
            {confirmLabel ?? label}
          </Button>
        </div>
      </Dialog>
    </>
  );
}
