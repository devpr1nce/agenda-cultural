import { defineConfig, devices } from '@playwright/test';

/** Caminhos principais no navegador, contra a aplicação inteira com os dados de demonstração (docker compose up). */
export default defineConfig({
  testDir: 'e2e',
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  workers: 2,
  reporter: 'list',
  use: {
    baseURL: process.env.AGENDA_SERVIDOR ?? 'http://localhost:8080',
    channel: 'chrome',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'computador', use: { ...devices['Desktop Chrome'], channel: 'chrome' } },
    { name: 'celular', use: { ...devices['Pixel 7'], channel: 'chrome' } },
  ],
});
