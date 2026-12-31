import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

// Em desenvolvimento, tudo o que ainda não é React vem do Spring Boot: dados, imagens e as outras páginas.
// changeOrigin desligado: sem isso, o login redireciona para o endereço do Spring, e a CSP o bloqueia.
const servidor = { target: process.env.AGENDA_SERVIDOR ?? 'http://localhost:8080', changeOrigin: false };

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    // '^' indica expressão regular. /eventos é do React, e /eventos/algum-evento ainda é do servidor.
    proxy: { '^/(api|img|fonts|css|js|login|registro|logout|locais|conta|organizador|admin)(/|\\?|$)': servidor, '^/eventos/.+': servidor },
  },
  // A política de conteúdo (CSP) bloqueia imagens embutidas no código como data:.
  build: { assetsInlineLimit: 0 },
  test: { environment: 'jsdom', setupFiles: 'src/teste/preparar.ts', restoreMocks: true },
});
