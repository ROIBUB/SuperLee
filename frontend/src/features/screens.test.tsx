import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { Route, Routes } from 'react-router';
import { beforeEach, expect, test } from 'vitest';
import { DatePicker } from '@/components/ui/date-picker';
import { themeChoice } from '@/theme/theme';
import { account, fakeServer, renderWith } from '@/test/render';
import { DeliveryPage } from './logistics/pages';
import { PlanDeliveryPage } from './logistics/PlanDeliveryPage';
import SchedulePage from './shifts/SchedulePage';

beforeEach(() => localStorage.clear());

test('a new visitor gets the light theme', () => {
  expect(themeChoice()).toBe('light');
});

function Field() {
  const [value, setValue] = useState('2030-05-10');
  return <DatePicker aria-label="Expiry" value={value} onChange={setValue} min="2030-05-05" />;
}

test('a date can be typed or picked, and days before the minimum cannot be picked', async () => {
  const user = userEvent.setup();
  renderWith(<Field />);
  await user.click(screen.getByRole('button', { name: /open calendar/i }));
  expect(screen.getByRole('button', { name: /^0?4 May 2030/ })).toBeDisabled();
  await user.click(screen.getByRole('button', { name: /^20 May 2030/ }));
  expect(screen.getByRole('textbox', { name: 'Expiry' })).toHaveValue('2030-05-20');

  await user.clear(screen.getByRole('textbox', { name: 'Expiry' }));
  await user.type(screen.getByRole('textbox', { name: 'Expiry' }), '2030-06-01');
  expect(screen.getByRole('textbox', { name: 'Expiry' })).toHaveValue('2030-06-01');
});

// Order numbers repeat between branches: a link to another branch's number would open the wrong order
test('a delivery links only to the orders of the own branch', async () => {
  const order = { orderId: 7, supplierId: 1, supplierName: 'Dairy', weight: 10, shipmentArea: 1, status: 'PLANNED' };
  fakeServer({
    'GET /deliveries/3': {
      body: {
        delivery: { id: 3, deliveryDate: '2030-05-10', shiftId: 0, sourceBranchId: 0, sourceCity: "Be'er Sheva", truck: null, driver: null, driverName: null,
          departureTime: null, arrivalTime: null, orderCount: 2, arrivedCount: 0, ordersWeight: 20, truckCapacity: null, status: 'DRAFT' },
        orders: [{ ...order, branchId: 0, branchCity: "Be'er Sheva" }, { ...order, branchId: 1, branchCity: 'Tel Aviv' }],
      },
    },
  });
  renderWith(<Routes><Route path="/logistics/deliveries/:id" element={<DeliveryPage />} /></Routes>,
    { user: account(['DELIVERIES_MANAGE']), path: '/logistics/deliveries/3' });

  await screen.findByRole('heading', { name: 'Delivery #3' });
  expect(screen.getAllByText('#7')).toHaveLength(2);
  expect(screen.getAllByRole('link', { name: '#7' })).toHaveLength(1);
});

test('the wizard keeps the choices when the user goes back and drops a truck that became too small', async () => {
  const order = { branchId: 0, branchCity: "Be'er Sheva", supplierId: 1, supplierName: 'Dairy', shipmentArea: 1, supplyDate: '2030-05-10', type: 'REGULAR', overdue: false, possibleDates: ['2030-05-10'] };
  const at = 'branchId=0&date=2030-05-10&shift=MORNING';
  fakeServer({
    'GET /deliveries/waiting-orders': { body: [{ ...order, orderId: 1, weight: 80 }, { ...order, orderId: 2, weight: 50 }] },
    'GET /employees/branches': { body: [{ id: 0, city: "Be'er Sheva" }] },
    [`GET /deliveries/planning/trucks?${at}`]: { body: [{ licensePlate: '11-111', model: 'Van', requiredLicense: 'B', capacity: 100, bookedBy: null, matchingDrivers: 1 }] },
  });
  const user = userEvent.setup();
  renderWith(<PlanDeliveryPage />, { user: account(['DELIVERIES_MANAGE']) });
  const next = () => user.click(screen.getByRole('button', { name: 'Continue' }));

  await user.click(await screen.findByRole('checkbox', { name: /order #1 / }));
  expect(screen.getByRole('complementary', { name: 'Selection summary' })).toHaveTextContent('1 order selected · total weight 80 kg');
  await next();
  await user.selectOptions(screen.getByRole('combobox', { name: 'Date' }), '2030-05-10');
  await next();
  await user.click(await screen.findByRole('radio', { name: /11-111/ }));

  await user.click(screen.getByRole('button', { name: 'Back' }));
  expect(screen.getByRole('combobox', { name: 'Date' })).toHaveValue('2030-05-10');
  await user.click(screen.getByRole('button', { name: 'Back' }));
  await user.click(screen.getByRole('checkbox', { name: /order #2 / }));
  await next();
  await next();
  expect(await screen.findByRole('radio', { name: /11-111/ })).toBeDisabled();
  expect(screen.getByText('Too small for this load')).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Continue' })).toBeDisabled();
});

test('the schedule shows what is missing and moves an employee back when the server refuses', async () => {
  const shift = (shiftId: number, employees: unknown[]) => ({
    shiftId, date: '2030-05-05', startTime: '08:00', endTime: '15:00', closed: false,
    requirements: [{ role: 'Cashier', required: 2, assigned: employees.length }], employees,
  });
  const employee = { shiftId: 0, username: 'dana', fullName: 'Dana Cohen', role: 'Cashier', available: false, drivesDelivery: false };
  const base = '/shifts/branches/0/weeks/2030-05-05';
  const calls = fakeServer({
    'GET /employees/branches': { body: [{ id: 0, city: "Be'er Sheva" }] },
    [`GET ${base}`]: { body: { editable: true, published: false, availabilityOpen: false, shifts: [shift(0, [employee]), shift(1, [])] } },
    [`POST ${base}/0/employees/dana/move`]: { status: 409, body: { detail: 'This move is not allowed' } },
  });
  const user = userEvent.setup();
  renderWith(<SchedulePage />, { user: account(['SHIFTS_MANAGE']), path: '/shifts?week=2030-05-05' });

  expect(await screen.findByText('1 missing')).toBeInTheDocument();
  expect(screen.getByText('1 not available')).toBeInTheDocument();
  await user.click(screen.getByRole('button', { name: /^Dana Cohen/ }));
  await user.selectOptions(screen.getByLabelText('Move to another shift'), '1');

  await waitFor(() => expect(calls.some((c) => c.key === `POST ${base}/0/employees/dana/move`)).toBe(true));
  await waitFor(() => expect(screen.getByTestId('shift-0')).toHaveTextContent('Dana Cohen'));
  expect(screen.getByTestId('shift-1')).not.toHaveTextContent('Dana Cohen');
});
