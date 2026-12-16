import { expect, test } from '@playwright/test';
import { demoLogin, open } from './helpers';

test('hires an employee and finds them again', async ({ page }) => {
  const username = `e2e.${Date.now()}`;
  await demoLogin(page);
  await open(page, 'Employees');
  await page.getByRole('button', { name: 'Hire employee' }).click();
  const form = page.getByRole('dialog');
  await form.getByRole('button', { name: 'Hire' }).click();
  await expect(form.getByText('Required').first()).toBeVisible();

  await form.getByLabel('Full name').fill('Test Person');
  await form.getByLabel('User name').fill(username);
  await form.getByLabel('Initial password').fill('a-long-password');
  await form.getByLabel('Branch').selectOption({ label: "Be'er Sheva" });
  await form.getByLabel('Role').selectOption({ label: 'Cashier' });
  await form.getByLabel('Bank account').fill('10-200-300');
  await form.getByRole('button', { name: 'Hire' }).click();
  await expect(form).toBeHidden();

  await page.getByLabel('Search by name').fill('Test Person');
  await page.getByRole('link', { name: new RegExp(username) }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Test Person' })).toBeVisible();
});

test('moves an employee to another shift and keeps it after a reload', async ({ page }) => {
  await demoLogin(page, /^HR Manager/);
  await open(page, 'Weekly schedule');
  // Friday of next week has no staff in the demo
  const from = page.getByTestId('shift-0');
  const to = page.getByTestId('shift-10');
  const chip = from.getByRole('listitem').filter({ has: page.getByRole('button', { name: /^Drag / }) }).first();
  const name = (await chip.getByRole('button', { name: /^Drag / }).getAttribute('aria-label'))!.replace('Drag ', '');

  await chip.getByRole('button', { name: new RegExp(`^${name}`) }).click();
  await page.getByLabel('Move to another shift').selectOption('10');
  await expect(to.getByText(name)).toBeVisible();
  await expect(from.getByText(name)).toHaveCount(0);

  await page.reload();
  await expect(page.getByTestId('shift-10').getByText(name)).toBeVisible();
});
