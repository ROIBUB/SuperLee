import { expect, test } from '@playwright/test';
import { demoLogin, open } from './helpers';

test('an order can be chosen for a delivery with the keyboard alone', async ({ page }) => {
  await demoLogin(page);
  await open(page, 'Plan a delivery');
  const order = page.getByRole('checkbox', { name: /^Select order / }).first();
  await order.focus();
  await page.keyboard.press('Space');
  await expect(order).toBeChecked();
  const next = page.getByRole('button', { name: 'Continue' });
  await next.focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('combobox', { name: 'Date' })).toBeVisible();
});
