import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'VITE_');
  const proc = (globalThis as any).process;
  const apiTarget = proc?.env?.VITE_API_TARGET || env.VITE_API_TARGET || 'http://localhost:8080';
  const rawPort = Number(proc?.env?.VITE_PORT || env.VITE_PORT || 5173);
  const port = Number.isFinite(rawPort) && rawPort > 0 && rawPort < 65536 ? rawPort : 5173;
  return {
    plugins: [react()],
    server: {
      port,
      proxy: {
        '/api': {
          target: apiTarget,
          changeOrigin: true,
        },
      },
    },
  };
});
