import { expect, test } from '@playwright/test';
import { demoLogin, open } from './helpers';

test('signs in with a password, survives a reload and signs out', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByText('Enter your user name')).toBeVisible();

  await page.getByLabel('Username').fill('admin');
  await page.getByLabel('Password', { exact: true }).fill('wrong-password');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByRole('alert')).toBeVisible();

  await page.getByLabel('Password', { exact: true }).fill(process.env.E2E_PASSWORD ?? 'admin');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByRole('heading', { name: /^Good (morning|afternoon|evening)/ })).toBeVisible();

  await page.reload();
  await expect(page.getByRole('heading', { name: /^Good (morning|afternoon|evening)/ })).toBeVisible();

  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible();
});

test('a role only reaches its own screens', async ({ page }) => {
  await demoLogin(page, /^Cashier/);
  const menu = page.getByRole('navigation', { name: 'Main' });
  await expect(menu.getByRole('link', { name: 'Sales' })).toBeVisible();
  await expect(menu.getByRole('link', { name: 'Employees' })).toHaveCount(0);
  await expect(menu.getByRole('link', { name: 'Purchase orders' })).toHaveCount(0);

  await page.goto('/employees');
  await expect(page.getByText('You do not have access to this page')).toBeVisible();
});

test('keeps the chosen theme and offers the navigation on a phone', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 800 });
  await demoLogin(page);
  await page.getByRole('button', { name: 'Use dark theme' }).click();
  await page.reload();
  await expect(page.locator('html')).toHaveClass(/dark/);

  await page.getByRole('button', { name: 'Open navigation' }).click();
  await open(page, 'Purchase orders');
  await expect(page.getByRole('navigation', { name: 'Main' })).toBeHidden();
});
