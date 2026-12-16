import { expect, test, type Page } from '@playwright/test';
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

/** Drags the first employee of Sunday morning onto another shift with the mouse. */
async function dragFirst(page: Page, target: string) {
  const handle = page.getByTestId('shift-0').getByRole('button', { name: /^Drag / }).first();
  const name = (await handle.getAttribute('aria-label'))!.replace('Drag ', '');
  const from = (await handle.boundingBox())!;
  const to = (await page.getByTestId(target).getByRole('heading').boundingBox())!;
  await page.mouse.move(from.x + from.width / 2, from.y + from.height / 2);
  await page.mouse.down();
  await page.mouse.move(to.x + 10, to.y + 10, { steps: 12 });
  await page.mouse.up();
  return name;
}

test('drags an employee to another shift', async ({ page }) => {
  await page.setViewportSize({ width: 1600, height: 1400 });
  await demoLogin(page, /^HR Manager/);
  await open(page, 'Weekly schedule');
  const name = await dragFirst(page, 'shift-12');
  await expect(page.getByTestId('shift-12').getByText(name)).toBeVisible();
  await page.reload();
  await expect(page.getByTestId('shift-12').getByText(name)).toBeVisible();
});

test('moves the employee back when the server refuses', async ({ page }) => {
  await page.setViewportSize({ width: 1600, height: 1400 });
  await demoLogin(page, /^HR Manager/);
  await open(page, 'Weekly schedule');
  await page.route('**/move', (route) => route.fulfill({ status: 409, contentType: 'application/problem+json', body: JSON.stringify({ detail: 'This move is not allowed' }) }));
  const name = await dragFirst(page, 'shift-13');
  await expect(page.getByText('This move is not allowed')).toBeVisible();
  await expect(page.getByTestId('shift-0').getByText(name)).toBeVisible();
  await expect(page.getByTestId('shift-13').getByText(name)).toHaveCount(0);
});

test('opens the screen a notification is about', async ({ page }) => {
  await demoLogin(page);
  await page.getByRole('button', { name: /^Notifications, [1-9]/ }).click();
  await page.getByRole('button', { name: /Products are low on stock/ }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Shortages' })).toBeVisible();
});
