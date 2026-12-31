import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

// Em desenvolvimento, dados, imagens e fontes vêm do Spring Boot.
const servidor = process.env.AGENDA_SERVIDOR ?? 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': servidor, '/img': servidor, '/fonts': servidor },
  },
  // A política de conteúdo (CSP) bloqueia imagens embutidas no código como data:.
  build: { assetsInlineLimit: 0 },
  test: { environment: 'jsdom', setupFiles: 'src/teste/preparar.ts', restoreMocks: true },
});
