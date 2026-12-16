import { expect, test } from '@playwright/test';
import { demoLogin, open } from './helpers';

test('asks to sign in again when the session has ended', async ({ page }) => {
  await demoLogin(page);
  // The access token is refused and the session cookie no longer gives a new one
  await page.route('**/api/v1/auth/refresh', (route) => route.fulfill({ status: 204 }));
  await page.route('**/api/v1/suppliers**', (route) => route.fulfill({ status: 401, contentType: 'application/problem+json', body: '{"detail":"Expired"}' }));
  await page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name: 'Suppliers', exact: true }).click();
  await expect(page.getByRole('alert')).toHaveText('Your session has ended. Please sign in again.');
});

test('reports a network failure and recovers', async ({ page }) => {
  await demoLogin(page);
  await page.route('**/api/v1/suppliers**', (route) => route.abort());
  await open(page, 'Suppliers');
  await expect(page.getByRole('alert')).toBeVisible();
  await page.unroute('**/api/v1/suppliers**');
  await page.getByRole('button', { name: 'Try again' }).click();
  await expect(page.getByRole('row').nth(1)).toBeVisible();
});

test('another role sees another menu after signing in again', async ({ page }) => {
  await demoLogin(page, /^Cashier/);
  await expect(page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name: 'Employees' })).toHaveCount(0);
  await page.getByRole('button', { name: 'Sign out' }).click();
  await demoLogin(page, /^HR Manager/);
  await expect(page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name: 'Employees' })).toBeVisible();
});

test('does not offer to assign an employee twice to a shift', async ({ page }) => {
  await demoLogin(page, /^HR Manager/);
  await open(page, 'Weekly schedule');
  const shift = page.getByTestId('shift-1');
  const name = (await shift.getByRole('button', { name: /^Drag / }).first().getAttribute('aria-label'))!.replace('Drag ', '');
  const role = await shift.getByRole('button', { name: new RegExp(`^${name}`) }).innerText();
  await shift.getByRole('button', { name: 'Assign' }).click();
  const dialog = page.getByRole('dialog');
  await dialog.getByLabel('Role in the shift').selectOption({ value: role.split('\n')[1].split(' · ')[0].replaceAll(' ', '') });
  await expect(dialog.getByRole('listitem').filter({ hasText: name }).getByRole('button')).toBeDisabled();
});
