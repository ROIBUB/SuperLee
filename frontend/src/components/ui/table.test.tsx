import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { DataTable } from './table';

const columns = [{ header: 'Name', meta: { sort: 'name' }, accessorKey: 'name' }];

describe('DataTable', () => {
  it('shows the rows and asks for another order and page', async () => {
    const onSort = vi.fn();
    const onPage = vi.fn();
    render(<DataTable columns={columns} rows={[{ name: 'Milk' }]} sort="name" onSort={onSort}
      page={{ items: [], page: 0, size: 20, total: 45 }} onPage={onPage} />);
    expect(screen.getByRole('cell', { name: 'Milk' })).toBeInTheDocument();
    expect(screen.getByText('1–20 of 45')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Name' }));
    expect(onSort).toHaveBeenCalledWith('name,desc');
    await userEvent.click(screen.getByRole('button', { name: 'Next page' }));
    expect(onPage).toHaveBeenCalledWith(1);
    expect(screen.getByRole('button', { name: 'Previous page' })).toBeDisabled();
  });

  it('says that there is nothing', () => {
    render(<DataTable columns={columns} rows={[]} empty="No products" />);
    expect(screen.getByText('No products')).toBeInTheDocument();
  });

  it('shows the error with a way to try again', async () => {
    const retry = vi.fn();
    render(<DataTable columns={columns} rows={undefined} error={new Error('The server cannot be reached')} retry={retry} />);
    expect(screen.getByRole('alert')).toHaveTextContent('The server cannot be reached');
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(retry).toHaveBeenCalled();
  });
});
