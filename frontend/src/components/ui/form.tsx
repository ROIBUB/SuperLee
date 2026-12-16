import { zodResolver } from '@hookform/resolvers/zod';
import { useId, useState, type ReactNode } from 'react';
import { Controller, useForm, type DefaultValues, type FieldValues, type Path, type Resolver } from 'react-hook-form';
import type { z } from 'zod';
import { ApiError } from '@/lib/api';
import { cn } from '@/lib/utils';
import { Input, Select } from './basics';
import { Button } from './button';
import { DatePicker } from './date-picker';
import { Dialog } from './dialog';

export interface Field<T> {
  name: Path<T>;
  label: string;
  type?: 'text' | 'number' | 'date' | 'time' | 'password' | 'select' | 'checkboxes' | 'checkbox';
  options?: { value: string; label: string }[];
  hint?: string;
  /** Takes the whole width of the form. */
  wide?: boolean;
}

export function FieldShell({ label, error, hint, htmlFor, wide, children }: {
  label: string; error?: string; hint?: string; htmlFor?: string; wide?: boolean; children: ReactNode;
}) {
  return (
    <div className={cn(wide && 'sm:col-span-2')}>
      <label htmlFor={htmlFor} className="mb-1 block text-sm font-semibold">
        {label}
      </label>
      {children}
      {error ? (
        <p id={`${htmlFor}-error`} className="mt-1 text-xs text-danger">
          {error}
        </p>
      ) : (
        hint && <p className="mt-1 text-xs text-muted">{hint}</p>
      )}
    </div>
  );
}

interface FormProps<T extends FieldValues> {
  schema: z.ZodType<T, FieldValues>;
  fields: Field<T>[];
  /** What the inputs show at first: numbers are still texts here. */
  defaultValues: Record<string, unknown>;
  submitLabel: string;
  onSubmit: (values: T) => Promise<unknown>;
  onDone?: () => void;
}

/** A form that validates in the browser and shows the field errors of the server next to the fields. */
export function Form<T extends FieldValues>({ schema, fields, defaultValues, submitLabel, onSubmit, onDone }: FormProps<T>) {
  const id = useId();
  const { register, control, handleSubmit, setError, formState } = useForm<T>({
    resolver: zodResolver(schema) as unknown as Resolver<T>,
    defaultValues: defaultValues as DefaultValues<T>,
  });

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit(values);
      onDone?.();
    } catch (error) {
      if (error instanceof ApiError) {
        Object.entries(error.fieldErrors).forEach(([name, message]) => setError(name as Path<T>, { message }));
      }
    }
  });

  return (
    <form onSubmit={submit} noValidate className="grid gap-3 sm:grid-cols-2">
      {fields.map((field) => {
        const inputId = `${id}-${field.name}`;
        const error = formState.errors[field.name]?.message as string | undefined;
        const common = { id: inputId, 'aria-invalid': !!error, 'aria-describedby': error ? `${inputId}-error` : undefined };
        if (field.type === 'checkbox') {
          return (
            <label key={field.name} className={cn('flex items-center gap-2 text-sm', field.wide && 'sm:col-span-2')}>
              <input type="checkbox" className="size-4 accent-brand" {...register(field.name)} />
              {field.label}
            </label>
          );
        }
        return (
          <FieldShell key={field.name} label={field.label} error={error} hint={field.hint} htmlFor={inputId} wide={field.wide}>
            {field.type === 'date' ? (
              <Controller control={control} name={field.name}
                render={({ field: input }) => <DatePicker {...common} value={(input.value as string) ?? ''} onChange={input.onChange} onBlur={input.onBlur} />} />
            ) : field.type === 'select' ? (
              <Select {...common} {...register(field.name)}>
                <option value="">Choose…</option>
                {field.options?.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </Select>
            ) : field.type === 'checkboxes' ? (
              <div className="flex flex-wrap gap-x-4 gap-y-2">
                {field.options?.map((option) => (
                  <label key={option.value} className="flex items-center gap-2 text-sm">
                    <input type="checkbox" value={option.value} className="size-4 accent-brand" {...register(field.name)} />
                    {option.label}
                  </label>
                ))}
              </div>
            ) : (
              <Input {...common} type={field.type ?? 'text'} step={field.type === 'number' ? 'any' : undefined} {...register(field.name)} />
            )}
          </FieldShell>
        );
      })}
      <div className="mt-2 flex justify-end sm:col-span-2">
        <Button type="submit" loading={formState.isSubmitting}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}

/** A button that opens a form in a dialog. */
export function FormButton<T extends FieldValues>({ label, title, description, icon, variant = 'primary', size = 'md', drawer, ...form }: {
  label: string;
  title?: string;
  description?: ReactNode;
  icon?: ReactNode;
  variant?: 'primary' | 'secondary' | 'ghost';
  size?: 'sm' | 'md';
  drawer?: boolean;
} & Omit<FormProps<T>, 'onDone' | 'submitLabel'> & { submitLabel?: string }) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <Button variant={variant} size={size} onClick={() => setOpen(true)}>
        {icon}
        {label}
      </Button>
      <Dialog title={title ?? label} description={description} open={open} onOpenChange={setOpen} drawer={drawer}>
        <Form {...form} submitLabel={form.submitLabel ?? 'Save'} onDone={() => setOpen(false)} />
      </Dialog>
    </>
  );
}
