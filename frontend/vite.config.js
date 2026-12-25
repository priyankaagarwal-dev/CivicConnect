import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Proxy /api to Spring Boot in local dev so browser requests stay same-origin.
const apiTarget = process.env.VITE_PROXY_TARGET || 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: apiTarget,
        changeOrigin: true,
      },
    },
  },
});
