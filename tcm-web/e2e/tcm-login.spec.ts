import { expect, test } from '@playwright/test';

const TCM_E2E_EMAIL = process.env.TCM_E2E_EMAIL ?? 'tcm-e2e@example.test';
const TCM_E2E_PASSWORD = process.env.TCM_E2E_PASSWORD ?? 'TcmE2E#2026!';

test('登录页：未登录跳转，登录后进入问诊台并可打开管理员角色页', async ({ page }) => {
  await page.goto('/consult');
  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('heading', { name: /登录后/ })).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/login-desktop.png', fullPage: true });

  await page.getByLabel('邮箱').fill(TCM_E2E_EMAIL);
  await page.getByLabel('密码').fill(TCM_E2E_PASSWORD);
  await page.getByRole('button', { name: /登录 TCM/ }).click();
  await expect(page).toHaveURL(/\/consult$/);
  await expect(page.getByRole('heading', { name: '把不适，说清楚。' })).toBeVisible();
  await expect(page.getByText('管理员', { exact: true }).first()).toBeVisible();

  await page.goto('/admin');
  await expect(page.getByRole('heading', { name: '角色管理' })).toBeVisible();
  await expect(page.getByRole('table', { name: 'TCM 用户角色' })).toBeVisible();
  await expect(page.getByRole('combobox', { name: /的角色$/ }).first()).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/admin-roles-desktop.png', fullPage: true });

  await page.goto('/consultations');
  const allUsers = page.getByLabel('查看全部用户的问诊');
  await expect(allUsers).toBeVisible();
  await allUsers.click();
  await expect(allUsers).toBeChecked();
  await expect(page).toHaveURL(/all=1/);
});
