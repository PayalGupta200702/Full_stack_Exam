import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// /api calls are proxied to the Spring Boot backend, so no CORS or URL config is needed in dev.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
});
