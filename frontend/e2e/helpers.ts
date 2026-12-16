import { expect, type Page } from '@playwright/test';

export async function demoLogin(page: Page, role: RegExp = /^Administrator/) {
  await page.goto('/');
  await page.getByRole('button', { name: 'Explore Demo' }).click();
  await page.getByRole('button', { name: role }).click();
  await expect(page.getByRole('heading', { name: /^Good (morning|afternoon|evening)/ })).toBeVisible();
}

/** Opens a page through the sidebar, as a user would. */
export async function open(page: Page, link: string, heading: string | RegExp = link) {
  await page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name: link, exact: true }).click();
  await expect(page.getByRole('heading', { level: 1, name: heading })).toBeVisible();
}
