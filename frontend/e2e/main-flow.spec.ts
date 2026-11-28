import { expect, test } from '@playwright/test';

test('register, add an expense, set a budget and view the dashboard', async ({ page }, testInfo) => {
  const runId = process.env['E2E_RUN_ID'] || `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  const email = `e2e-${runId}-${testInfo.project.name}@example.test`;
  await page.goto('/');
  if (process.env['DOC_SCREENSHOT_AUTH'] && testInfo.project.name === 'desktop') {
    await page.screenshot({ path: process.env['DOC_SCREENSHOT_AUTH'], fullPage: true });
  }
  await page.getByRole('button', { name: 'New here? Create an account' }).click();
  await page.getByLabel('Name').fill('Browser Test');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill('example-password-123');
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();

  await page.getByRole('link', { name: 'Expenses' }).click();
  const expenseForm = page.locator('form');
  const expenseMonth = await page.evaluate(() => {
    const today = new Date();
    return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;
  });
  const expenseDate = `${expenseMonth}-01`;
  await expenseForm.getByLabel('Category').selectOption({ label: 'Food' });
  await expenseForm.getByLabel('Amount (MYR)').fill('42.50');
  await expenseForm.getByLabel('Date').fill(expenseDate);
  await expenseForm.getByLabel('Description').fill('Browser test lunch');
  await expenseForm.getByRole('button', { name: 'Add expense' }).click();
  await expect(page.getByText('Browser test lunch')).toBeVisible();
  if (testInfo.project.name === 'mobile') {
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  }

  await page.getByRole('link', { name: 'Budgets' }).click();
  const budgetForm = page.locator('form');
  await budgetForm.getByLabel('Month').fill(expenseMonth);
  await budgetForm.getByLabel('Limit (MYR)').fill('100');
  await expect(budgetForm.getByLabel('Month')).toHaveValue(expenseMonth);
  await expect(budgetForm.getByLabel('Limit (MYR)')).toHaveValue('100');
  expect(await budgetForm.evaluate(form => (form as HTMLFormElement).checkValidity())).toBe(true);
  const [budgetResponse] = await Promise.all([
    page.waitForResponse(response => response.url().endsWith('/api/v1/budgets') && response.request().method() === 'POST'),
    budgetForm.getByRole('button', { name: 'Add budget' }).click(),
  ]);
  expect(budgetResponse.status()).toBe(201);
  expect((await budgetResponse.json()).utilization).toBe(42.5);
  await expect(page.getByText('42.5%')).toBeVisible();

  await page.getByRole('link', { name: 'Dashboard' }).click();
  await expect(page.getByText('Six-month spending trend')).toBeVisible();
  await expect(page.getByText('Browser test lunch')).toBeVisible();
  await expect(page.getByText('Budget progress')).toBeVisible();
  if (testInfo.project.name === 'mobile') {
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  }
  if (process.env['DOC_SCREENSHOT'] && testInfo.project.name === 'desktop') {
    await page.screenshot({ path: process.env['DOC_SCREENSHOT'], fullPage: true });
  }
  if (process.env['DOC_SCREENSHOT_MOBILE'] && testInfo.project.name === 'mobile') {
    await page.screenshot({ path: process.env['DOC_SCREENSHOT_MOBILE'], fullPage: true });
  }

  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible();
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill('example-password-123');
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
  await expect(page.getByText('Browser test lunch')).toBeVisible();
});
