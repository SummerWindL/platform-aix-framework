import { defineConfig } from '@playwright/test';

const baseURL = process.env.PLAYWRIGHT_BASE_URL ?? 'http://127.0.0.1:5173';
// Local E2E-only key; production must use environment-provided TCM_API_KEY.
const e2eApiKey = process.env.TCM_API_KEY ?? 'local-e2e-only-key';

export default defineConfig({
  testDir: './e2e',
  timeout: 180_000,
  expect: { timeout: 20_000 },
  fullyParallel: false,
  workers: 1,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL,
    channel: 'chrome',
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'off',
  },
  webServer: {
    command: 'npm run dev',
    url: 'http://127.0.0.1:5173',
    reuseExistingServer: true,
    timeout: 120_000,
    env: {
      ...(process.env as Record<string, string>),
      TCM_API_PROXY_TARGET:
        process.env.TCM_API_PROXY_TARGET ?? 'http://127.0.0.1:8071',
      TCM_API_KEY: e2eApiKey,
    },
  },
});
