import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const target =
    process.env.TCM_API_PROXY_TARGET ||
    env.TCM_API_PROXY_TARGET ||
    'http://127.0.0.1:8071';
  const tcmApiKey = process.env.TCM_API_KEY || env.TCM_API_KEY || '';

  const proxy = {
    '/api': {
      target,
      changeOrigin: true,
      // 后端 CorsConfig 只允许限定 origin；dev 代理视为同源请求，去掉浏览器 Origin 才能通过 POST/PUT。
      configure: (proxyServer: any) => {
        proxyServer.on('proxyReq', (proxyReq: any) => {
          proxyReq.removeHeader('origin');
          proxyReq.removeHeader('referer');
          if (tcmApiKey) {
            proxyReq.setHeader('X-TCM-API-Key', tcmApiKey);
          }
        });
      },
    },
  };

  return {
    plugins: [react()],
    server: {
      host: '127.0.0.1',
      port: 5173,
      strictPort: true,
      proxy,
    },
    preview: {
      host: '127.0.0.1',
      port: 4173,
      strictPort: true,
      proxy,
    },
  };
});
