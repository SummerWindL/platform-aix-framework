import { expect, test } from '@playwright/test';

const createdIds: number[] = [];
const TCM_E2E_EMAIL = process.env.TCM_E2E_EMAIL ?? 'tcm-e2e@example.test';
const TCM_E2E_PASSWORD = process.env.TCM_E2E_PASSWORD ?? 'TcmE2E#2026!';

test.beforeEach(async ({ page, request }) => {
  const loginResponse = await request.post('/api/tcm/auth/login', {
    data: { email: TCM_E2E_EMAIL, password: TCM_E2E_PASSWORD },
  });
  expect(loginResponse.ok()).toBeTruthy();
  const loginBody = await loginResponse.json();
  expect(loginBody.code).toBe(200);
  await page.addInitScript((session) => {
    window.localStorage.setItem('qihuang-tcm-session-v1', JSON.stringify(session));
  }, loginBody.data);
});

test.afterEach(async ({ request }) => {
  while (createdIds.length > 0) {
    const id = createdIds.pop();
    if (id === undefined) continue;
    try {
      await request.delete('/api/tcm/consultation/sessions/' + id);
    } catch {
      // the UI test may already have deleted it; cleanup is best-effort
    }
  }
});

test('问诊闭环：首页 → 问诊台 → 结果 → 补四诊 → 归档 → 档案 → 删除', async ({ page, request }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1, name: /观其脉证/ })).toBeVisible();
  await expect(page.locator('.hero-stats dd').first()).toHaveText('318,811');
  await expect(page.locator('.source-card')).toHaveCount(4);
  await page.screenshot({ path: 'documentation/screenshots/home-desktop.png', fullPage: true });

  await page.locator('.hero__actions').getByRole('link', { name: /开始问诊/ }).click();
  await expect(page).toHaveURL(/\/consult$/);
  await expect(page.getByRole('heading', { level: 1, name: '把不适，说清楚。' })).toBeVisible();

  await page.locator('.quick-symptoms').getByRole('button', { name: '添加症状：失眠' }).click();
  await expect(page.locator('#chiefComplaint')).toHaveValue('失眠');
  await page.locator('#chiefComplaint').fill('入睡困难、心悸乏力、纳差两周');
  await page.locator('.basic-panel__summary').click();
  await page.locator('#patientName').fill('端到端-林女士');
  await page.locator('#gender').selectOption('FEMALE');
  await page.locator('#age').fill('35');
  await page.locator('#inspection').fill('面色少华，舌淡，苔薄白');
  await page.locator('#auscultation').fill('语声低微');
  await page.locator('#inquiry').fill('失眠多梦，心悸，乏力，食欲不振，大便稀');
  await page.locator('#palpation').fill('脉细弱');
  await expect(page.locator('.autosave')).toContainText('草稿已自动保存');
  await page.evaluate(() => window.scrollTo(0, 0));
  await page.screenshot({ path: 'documentation/screenshots/consult-workbench-desktop.png', fullPage: true });

  const createResponsePromise = page.waitForResponse(
    (response) =>
      response.url().endsWith('/api/tcm/consultation/sessions') &&
      response.request().method() === 'POST',
  );
  await page.getByRole('button', { name: /开始分析/ }).click();
  const createResponse = await createResponsePromise;
  const createBody = await createResponse.json();
  expect(createBody.code).toBe(200);
  const id = createBody.data.id as number;
  createdIds.push(id);
  expect(createBody.data.status).toBe('ANALYZED');
  expect(createBody.data.analysis.recommendations.length).toBeGreaterThan(0);

  await page.waitForURL(new RegExp('/consultations/' + id + '$'));
  await page.waitForFunction(() => window.scrollY === 0);
  await expect(page.getByRole('heading', { level: 1, name: /入睡困难、心悸乏力/ })).toBeVisible();
  await expect(page.getByRole('heading', { name: '已识别的线索' })).toBeVisible();
  await expect(page.locator('.term-cloud')).toContainText('失眠');
  await expect(page.locator('.term-cloud')).toContainText('心悸');
  await expect(page.locator('.reference-tab')).toHaveCount(4);
  await expect(page.locator('.recommendation-card').first()).toBeVisible();
  await expect(page.getByText('已收录这份问诊')).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/consult-detail-desktop.png', fullPage: true });

  await page.getByRole('button', { name: '补充四诊' }).first().click();
  const dialog = page.getByRole('dialog');
  await expect(dialog).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/intake-sheet-desktop.png', fullPage: false });
  await dialog.locator('#inquiry').fill('失眠多梦，心悸，乏力，食欲不振，大便稀，夜间易醒');
  const intakePromise = page.waitForResponse(
    (response) =>
      response.url().includes('/api/tcm/consultation/sessions/' + id + '/intake') &&
      response.request().method() === 'PUT',
  );
  await dialog.getByRole('button', { name: /保存并重新分析/ }).click();
  expect((await intakePromise).status()).toBe(200);
  await expect(dialog).toBeHidden();
  await expect(page.locator('.term-cloud')).toContainText('失眠');

  const reanalyzePromise = page.waitForResponse(
    (response) =>
      response.url().endsWith('/sessions/' + id + '/reanalyze') &&
      response.request().method() === 'POST',
  );
  await page.getByRole('button', { name: '重新分析' }).click();
  expect((await reanalyzePromise).status()).toBe(200);
  await expect(page.locator('.term-cloud')).toContainText('心悸');

  const completePromise = page.waitForResponse(
    (response) =>
      response.url().endsWith('/sessions/' + id + '/complete') &&
      response.request().method() === 'POST',
  );
  await page.getByRole('button', { name: '标记为完成' }).click();
  expect((await completePromise).status()).toBe(200);
  await expect(page.getByText('这份案卷已归档。')).toBeVisible();
  await expect(page.getByRole('button', { name: '补充四诊' })).toHaveCount(0);

  await page.goto('/consultations');
  const archiveRow = page.locator('.archive-row').filter({ hasText: '端到端-林女士' }).first();
  await expect(archiveRow).toBeVisible();
  await expect(archiveRow).toContainText('已归档');
  await page.locator('#archive-keyword').fill('林女士');
  await page.getByRole('button', { name: '搜索', exact: true }).click();
  await expect(page).toHaveURL(/keyword=/);
  await expect(page.locator('.archive-row').filter({ hasText: '端到端-林女士' }).first()).toBeVisible();
  await page.locator('.archive-row').filter({ hasText: '端到端-林女士' }).first().click();
  await expect(page).toHaveURL(new RegExp('/consultations/' + id + '$'));

  page.once('dialog', (dialogEvent) => dialogueEventAccept(dialogEvent));
  const deletePromise = page.waitForResponse(
    (response) =>
      response.url().endsWith('/api/tcm/consultation/sessions/' + id) &&
      response.request().method() === 'DELETE',
  );
  await page.getByRole('button', { name: '删除此次问诊' }).click();
  expect((await deletePromise).status()).toBe(200);
  await page.waitForURL(/\/consultations$/);
  await expect(page.getByText('已删除这份问诊记录。')).toBeVisible();
  await expect(page.locator('.archive-row').filter({ hasText: '端到端-林女士' })).toHaveCount(0);

  const gone = await request.get('/api/tcm/consultation/sessions/' + id);
  const goneBody = await gone.json();
  expect(goneBody.code).toBe(404);
});

function dialogueEventAccept(dialogEvent: import('@playwright/test').Dialog) {
  void dialogEvent.accept();
}

test('知识库：搜索过滤 → 详情 → 返回 → 分类树 → source 切换', async ({ page }) => {
  await page.goto('/knowledge');
  await expect(page.getByRole('heading', { level: 1, name: /循着线索/ })).toBeVisible();
  await expect(page.locator('.knowledge-tab')).toHaveCount(4);

  await page.locator('#knowledge-keyword').fill('头痛');
  await page.getByRole('button', { name: '检索', exact: true }).click();
  await expect(page).toHaveURL(/keyword=/);
  await expect(page.locator('.knowledge-results__count')).toHaveText(/共 1,411 条/);
  await expect(page.locator('.knowledge-card h3').first()).toContainText('立止头痛散');
  await page.screenshot({ path: 'documentation/screenshots/knowledge-desktop.png', fullPage: true });

  await page.locator('.knowledge-card').first().click();
  await expect(page).toHaveURL(/\/knowledge\/formula\/\d+$/);
  await expect(page.getByRole('heading', { level: 1 })).toContainText('立止头痛散');
  await expect(page.getByRole('heading', { name: '功能主治', exact: true })).toBeVisible();
  await page.locator('.raw-fields summary').click();
  await expect(page.locator('.raw-fields')).toHaveAttribute('open', '');
  await expect(page.locator('.related-section .knowledge-card').first()).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/knowledge-detail-desktop.png', fullPage: true });

  await page.goBack();
  await expect(page.locator('#knowledge-keyword')).toHaveValue('头痛');
  await page.locator('.knowledge-search__clear').click();

  // 同名多出处关系：一字散有 3 个 source 版本，详情页列出其余 2 条。
  await page.goto('/knowledge/formula/1324');
  await expect(page.getByRole('heading', { level: 1 })).toContainText('一字散');
  await expect(page.getByRole('heading', { name: '同名条目，另有这些出处。' })).toBeVisible();
  await expect(page.locator('.related-section--same-name .knowledge-card')).toHaveCount(2);
  await page.goto('/knowledge?source=formula');

  // 当前仍在 formula；点是 theory 图书的分类，《中医基础理论》 contentCount=150，应自动切到 theory。
  await page.locator('.category-tree__toggle').filter({ hasText: '中医书籍' }).first().click();
  await page.locator('.category-tree__toggle--section').filter({ hasText: '中医教材' }).first().click();
  await page.locator('.category-tree__item').filter({ hasText: '《中医基础理论》' }).first().click();
  await expect(page).toHaveURL(/source=theory/);
  await expect(page).toHaveURL(/categoryId=44/);
  await expect(page.locator('.active-filter')).toContainText('《中医基础理论》');
  await expect(page.locator('.knowledge-tab.is-active')).toContainText('典籍理论');
  await expect(page.locator('.knowledge-results__count')).toContainText('共 ');

  await page.locator('.knowledge-tab').filter({ hasText: '综合知识' }).click();
  await expect(page).toHaveURL(/source=article/);
  await expect(page).not.toHaveURL(/categoryId=/);

  // 名医“沈丕安”没有 typeid 命中的知识行，但 分类目录 cell_neirong 里是一篇完整档案。
  await page.goto('/knowledge?source=formula&categoryId=1178');
  await expect(page.locator('.category-profile__title')).toHaveText('沈丕安');
  await expect(page.locator('.category-profile__lead')).toContainText('药食同源');
  await expect(page.getByText('「沈丕安」暂未收录直接内容。')).toHaveCount(0);
  await expect(page.getByText('这个分类没有额外的同分类条目。')).toBeVisible();
  await page.locator('.category-profile__more summary').click();
  await expect(page.locator('.category-profile__body')).toContainText('标本虚实论病机');
  await page.evaluate(() => window.scrollTo(0, 0));
  await page.screenshot({ path: 'documentation/screenshots/category-profile-desktop.png', fullPage: true });

  const profileCategory = page.locator('.category-tree__item').filter({ hasText: '沈丕安' }).first();
  await expect(profileCategory).toBeEnabled();
  await expect(profileCategory).toContainText('档案');
  await expect(page.locator('.knowledge-head__total')).toContainText('1,177 份分类档案');
});

test('指南、404 和移动端：信息完整且无横向溢出', async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto('/guide');
  await expect(page.getByRole('heading', { level: 1, name: /先把话说清楚/ })).toBeVisible();
  await expect(page.locator('.symptom-cloud span')).toHaveCount(89);
  await expect(page.locator('.guide-urgent__signs span')).toHaveCount(12);

  await page.goto('/this-page-does-not-exist');
  await expect(page.getByRole('heading', { level: 1, name: '这一页，没有被收录。' })).toBeVisible();

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1, name: /观其脉证/ })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(1);
  await page.getByRole('button', { name: '打开导航菜单' }).click();
  await expect(page.locator('#primary-navigation')).toBeVisible();
  await page.screenshot({ path: 'documentation/screenshots/home-mobile.png', fullPage: true });

  await page.goto('/knowledge');
  await expect(page.locator('.knowledge-tab')).toHaveCount(4);
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(1);

  await page.goto('/consult');
  await expect(page.locator('#chiefComplaint')).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)).toBeLessThanOrEqual(1);
  await page.screenshot({ path: 'documentation/screenshots/consult-workbench-mobile.png', fullPage: true });
});
