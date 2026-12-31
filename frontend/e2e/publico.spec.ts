import { expect, test as base, type Page } from '@playwright/test';

/** Todo teste falha também se a página registrar um erro no console, como um bloqueio da CSP. */
const test = base.extend<{ semErros: void }>({
  semErros: [async ({ page }, usar) => {
    const erros: string[] = [];
    page.on('pageerror', (e) => erros.push(e.message));
    page.on('console', (m) => m.type() === 'error' && erros.push(m.text()));
    await usar();
    expect(erros).toEqual([]);
  }, { auto: true }],
});

const semRolagemLateral = async (page: Page) =>
  expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0);

test('da agenda à página do local, e de volta', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('O que fazer em Maceió');
  await semRolagemLateral(page);

  await page.getByRole('searchbox').fill('forro');
  await expect(page).toHaveURL(/\/eventos\?q=forro$/);
  await page.getByRole('main').getByRole('link', { name: 'Forró no Quintal' }).first().click();
  const janela = page.getByRole('dialog', { name: 'Forró no Quintal' });
  await expect(janela).toBeVisible();
  await janela.getByRole('link', { name: 'Ver página do evento' }).click();

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Forró no Quintal');
  await expect(page).toHaveTitle('Forró no Quintal · Agenda Cultural');
  expect(await page.evaluate(() => scrollY)).toBe(0);
  await semRolagemLateral(page);

  await page.getByRole('link', { name: 'Quintal da Sanfona' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Quintal da Sanfona');
  await semRolagemLateral(page);

  await page.goBack();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Forró no Quintal');
  await page.goBack();
  await expect(page).toHaveURL(/\/eventos\?q=forro$/);
  await expect(page.getByRole('searchbox')).toHaveValue('forro');
});

test('fechar a janela devolve o foco e a posição da página', async ({ page }) => {
  await page.goto('/eventos');
  const link = page.getByRole('main').getByRole('link', { name: /./ }).and(page.locator('h3 a')).nth(5);
  await link.scrollIntoViewIfNeeded();
  const antes = await page.evaluate(() => scrollY);
  await link.click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(link).toBeFocused();
  expect(Math.abs(await page.evaluate(() => scrollY) - antes)).toBeLessThan(5);
});

test('recarregar e abrir em outra aba mostram o evento', async ({ page, context }) => {
  await page.goto('/eventos?q=forro');
  await page.getByRole('main').getByRole('link', { name: 'Forró no Quintal' }).first().click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.reload();
  await expect(page.getByRole('dialog', { name: 'Forró no Quintal' })).toBeVisible();

  const outra = await context.newPage();
  await outra.goto(page.url());
  await expect(outra.getByRole('heading', { level: 1 })).toHaveText('Forró no Quintal');
});

test('locais filtram por bairro', async ({ page }) => {
  await page.goto('/locais');
  await expect(page.getByRole('status').filter({ hasText: /^\d+ loca/ })).toBeVisible();
  await semRolagemLateral(page);
  await page.getByLabel('Bairro').selectOption({ label: 'Jatiúca' });
  await expect(page.getByRole('link', { name: 'Quintal da Sanfona' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Bar Meia-Lua' })).toHaveCount(0);
});

/** No celular, os links ficam dentro do menu. */
const abrirMenu = async (page: Page, isMobile: boolean) => {
  if (isMobile) await page.getByRole('button', { name: 'Menu' }).click();
};

test('página protegida pede o login, abre depois dele, e sair volta à agenda', async ({ page, isMobile }) => {
  await page.goto('/organizador/eventos');
  await expect(page.getByText('Entre na sua conta para continuar.')).toBeVisible();
  await semRolagemLateral(page);
  await page.getByLabel('E-mail').fill('organizador@agenda.local');
  await page.getByLabel('Senha').fill('senha123');
  await page.getByRole('main').getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Meus eventos');
  await expect(page).toHaveURL(/\/organizador\/eventos$/);

  await page.goto('/eventos');
  await abrirMenu(page, isMobile);
  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page.getByText('Você saiu da sua conta')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Entrar' })).toBeVisible();
});

test('organizador cadastra, edita, desativa e reativa um local', async ({ page, isMobile }) => {
  const nome = `Teste ${isMobile ? 'celular' : 'computador'} ${Date.now()}`;
  await page.goto('/organizador/locais');
  await page.getByLabel('E-mail').fill('organizador@agenda.local');
  await page.getByLabel('Senha').fill('senha123');
  await page.getByRole('main').getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Meus locais');
  await semRolagemLateral(page);

  await page.getByRole('link', { name: 'Novo local' }).click();
  await page.getByLabel('Nome').fill(nome);
  await page.getByLabel('Endereço').fill('Rua do Teste, 1');
  await page.getByLabel('Bairro').selectOption({ label: 'Jatiúca' });
  await semRolagemLateral(page);
  await page.getByRole('button', { name: 'Salvar' }).click();
  await page.getByRole('link', { name: `Editar ${nome}` }).click();
  await expect(page.getByLabel('Endereço')).toHaveValue('Rua do Teste, 1');
  await page.getByLabel('Endereço').fill('Rua do Teste, 2');
  await page.getByRole('button', { name: 'Salvar' }).click();

  await page.getByRole('link', { name: `Ver ${nome}` }).click();
  await expect(page.getByText('Rua do Teste, 2, Jatiúca')).toBeVisible();
  await page.goBack();

  await page.getByRole('button', { name: `Desativar ${nome}` }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Desativar local' }).click();
  await expect(page.getByRole('row', { name: nome })).toContainText('Desativado');
  await page.getByRole('button', { name: `Reativar ${nome}` }).click();
  await expect(page.getByRole('link', { name: `Ver ${nome}` })).toBeVisible();
  // Fica desativado no fim, para não aparecer na lista pública.
  await page.getByRole('button', { name: `Desativar ${nome}` }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Desativar local' }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
});

test('criar conta, pedir para divulgar eventos e sair', async ({ page, isMobile }) => {
  await page.goto('/eventos');
  await abrirMenu(page, isMobile);
  await page.getByRole('link', { name: 'Criar conta' }).click();
  await page.getByLabel('Nome').fill('Teste do Navegador');
  await page.getByLabel('E-mail').fill(`teste-${Date.now()}-${isMobile ? 'c' : 'p'}@agenda.local`);
  await page.getByLabel('Senha').fill('senha-de-teste');
  await semRolagemLateral(page);
  await page.getByRole('main').getByRole('button', { name: 'Criar conta' }).click();
  await expect(page).toHaveURL(/\/eventos$/);

  await abrirMenu(page, isMobile);
  await page.getByRole('link', { name: 'Quero divulgar eventos' }).click();
  await page.getByLabel('Estabelecimento ou projeto').fill('Bar do Teste');
  await page.getByLabel(/Instagram/).fill('@bardoteste');
  await semRolagemLateral(page);
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByText('O pedido de Bar do Teste está em análise.')).toBeVisible();

  await abrirMenu(page, isMobile);
  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page).toHaveURL(/\/eventos$/);
});

base('senha errada avisa sem sair da página', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('E-mail').fill('ninguem@agenda.local');
  await page.getByLabel('Senha').fill('errada');
  await page.getByRole('main').getByRole('button', { name: 'Entrar' }).click();
  await expect(page.getByRole('alert')).toHaveText('E-mail ou senha inválidos');
});

base('evento que não existe responde 404 com uma página amigável', async ({ page }) => {
  const resposta = await page.goto('/eventos/nao-existe');
  expect(resposta?.status()).toBe(404);
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Página não encontrada');
});

test('o link do evento leva a própria ilustração na prévia', async ({ page, request }) => {
  const { itens } = await (await request.get('/api/v1/eventos?q=forro')).json();
  await page.goto(`/eventos/${itens[0].slug}`);
  const imagem = await page.locator('meta[property="og:image"]').getAttribute('content');
  expect(imagem).toMatch(/\/img\/previa\/forro\.png$/);
  expect((await request.get(imagem!)).headers()['content-type']).toBe('image/png');
});
