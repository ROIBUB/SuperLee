import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { z } from 'zod';
import { ApiError } from '@/lib/api';
import { Form } from './form';

const show = (onSubmit: (v: { name: string }) => Promise<unknown>) =>
  render(<Form schema={z.object({ name: z.string().min(1, 'Required') })} defaultValues={{ name: '' }}
    fields={[{ name: 'name', label: 'Name' }]} submitLabel="Save" onSubmit={onSubmit} />);

describe('Form', () => {
  it('does not send invalid values', async () => {
    const submit = vi.fn(async () => {});
    show(submit);
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    expect(await screen.findByText('Required')).toBeInTheDocument();
    expect(screen.getByLabelText('Name')).toHaveAttribute('aria-invalid', 'true');
    expect(submit).not.toHaveBeenCalled();
  });

  it('shows the field errors of the server next to the field', async () => {
    show(async () => {
      throw new ApiError(400, 'VALIDATION_FAILED', 'Invalid', { name: 'This name is taken' });
    });
    await userEvent.type(screen.getByLabelText('Name'), 'Dana');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    expect(await screen.findByText('This name is taken')).toBeInTheDocument();
  });

  it('cannot be sent twice while it is being saved', async () => {
    const submit = vi.fn(() => new Promise<void>(() => {}));
    show(submit);
    await userEvent.type(screen.getByLabelText('Name'), 'Dana');
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    await userEvent.click(screen.getByRole('button', { name: 'Save' }));
    expect(submit).toHaveBeenCalledTimes(1);
  });
});
