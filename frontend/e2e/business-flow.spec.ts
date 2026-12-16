import { expect, test, type Page } from '@playwright/test';
import { demoLogin, open } from './helpers';

const PRODUCT = 'Sliced Cheese';

async function stockOf(page: Page) {
  await open(page, 'Products & stock');
  await page.getByLabel('Search products').fill(PRODUCT);
  const row = page.getByRole('row', { name: new RegExp(PRODUCT) });
  await expect(page.getByRole('row')).toHaveCount(2);
  return Number((await row.getByRole('cell').nth(5).innerText()).split('/')[0]);
}

async function choose(page: Page) {
  await page.getByRole('radio', { disabled: false }).first().check();
  await page.getByRole('button', { name: 'Continue' }).click();
}

test('from a shortage to stock on the shelf', async ({ page }) => {
  await demoLogin(page);
  const before = await stockOf(page);

  // Order the missing products
  await open(page, 'Shortages');
  await page.getByRole('button', { name: 'Order missing products' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Order missing products' }).click();
  await open(page, 'Shortages');
  const orderLink = page.getByRole('row', { name: new RegExp(PRODUCT) }).getByRole('link', { name: /^Order #/ });
  const orderId = (await orderLink.innerText()).replace(/\D/g, '');
  await expect(page.getByRole('button', { name: 'Order missing products' })).toBeDisabled();

  // Plan its delivery
  await open(page, 'Plan a delivery');
  await page.getByRole('checkbox', { name: new RegExp(`order #${orderId} from .* to Be'er Sheva`) }).check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Date', { exact: true }).selectOption({ index: 1 });
  const date = await page.getByLabel('Date', { exact: true }).inputValue();
  await page.getByRole('button', { name: 'Continue' }).click();
  await choose(page);
  await choose(page);
  await page.getByRole('button', { name: 'Confirm delivery' }).click();
  await expect(page.getByRole('heading', { level: 1, name: /^Delivery #/ })).toBeVisible();
  const deliveryUrl = page.url();

  // The truck and the driver cannot be booked a second time
  await open(page, 'Plan a delivery');
  await page.getByRole('checkbox', { disabled: false }).first().check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Date', { exact: true }).selectOption(date);
  await page.getByRole('button', { name: 'Continue' }).click();
  await expect(page.getByText(`Booked by delivery #${deliveryUrl.split('/').pop()}`, { exact: true })).toBeVisible();

  // Dispatch, arrive, receive
  await page.goto(deliveryUrl);
  await page.getByRole('button', { name: 'Dispatch' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Dispatch' }).click();
  await page.getByRole('button', { name: 'Report arrival' }).click();
  await expect(page.getByRole('button', { name: 'Report arrival' })).toHaveCount(0);

  await page.getByRole('link', { name: `#${orderId}` }).click();
  await page.getByLabel(`Expiry date of ${PRODUCT}`).fill('2030-01-01');
  await page.getByRole('button', { name: 'Confirm receipt' }).click();
  await expect(page.getByText('Received').first()).toBeVisible();
  // A received order offers no second receipt
  await expect(page.getByRole('button', { name: 'Confirm receipt' })).toHaveCount(0);

  await page.goto(deliveryUrl);
  await page.getByRole('button', { name: 'Complete delivery' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Complete delivery' }).click();
  await expect(page.getByText('Completed').first()).toBeVisible();

  expect(await stockOf(page)).toBeGreaterThan(before);
  await page.reload();
  expect(await stockOf(page)).toBeGreaterThan(before);
});
