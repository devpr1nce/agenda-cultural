import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { rotas } from '../App';
import { evento, ZONA } from '../teste/evento';

const fileira = { titulo: 'Entrada gratuita', filtro: { periodo: null, gratuito: true, categoriaId: null }, eventos: [evento()] };
const RESPOSTAS: Record<string, unknown> = {
  '/site': { onde: 'em Maceió', zona: ZONA },
  '/vitrine': { destaques: [evento({ slug: 'destaque', titulo: 'Destaque' })], fileiras: [fileira] },
  '/categorias': [{ id: 1, nome: 'Música ao vivo', slug: 'musica-ao-vivo' }],
  '/bairros': [],
  '/sessao': { usuario: null },
  '/eventos/forro-no-quintal': { ...evento(), descricao: 'Sanfona a noite toda.', local: { ...evento().local, endereco: 'Rua A' } },
  '/eventos': { itens: [evento({ slug: 'achado', titulo: 'Achado' })], pagina: 0, totalItens: 13, totalPaginas: 2 },
};

/** A tela inteira, com a API trocada por respostas prontas. Devolve o roteador e as buscas feitas. */
function abrir(endereco: string, mudancas: Record<string, unknown> = {}) {
  const buscas: string[] = [];
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url) => {
    const [rota = '', filtros] = String(url).replace('/api/v1', '').split('?');
    if (rota === '/eventos') buscas.push(filtros ?? '');
    const corpo = { ...RESPOSTAS, ...mudancas }[rota];
    if (corpo === 404) return new Response('{"detail":"Não encontrado"}', { status: 404 });
    return corpo instanceof Error
      ? new Response(JSON.stringify({ detail: corpo.message }), { status: 400 })
      : new Response(JSON.stringify(corpo));
  });
  const roteador = createMemoryRouter(rotas, { initialEntries: [endereco] });
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <RouterProvider router={roteador} />
    </QueryClientProvider>,
  );
  return { roteador, buscas, onde: () => roteador.state.location.pathname + roteador.state.location.search };
}

test('sem filtro mostra destaques e fileiras, sem buscar a lista', async () => {
  const { buscas } = abrir('/eventos');
  expect(await screen.findByRole('heading', { name: 'O que fazer em Maceió' })).toBeInTheDocument();
  expect(await screen.findByRole('region', { name: 'Eventos em destaque' })).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'Ver todos: Entrada gratuita' })).toHaveAttribute('href', '/eventos?gratuito=true');
  expect(buscas).toEqual([]);
});

test('digitar busca uma vez só, muda o endereço, e limpar volta às fileiras', async () => {
  const { buscas, onde } = abrir('/eventos');
  const campo = await screen.findByRole('searchbox');
  await userEvent.type(campo, 'forró');
  expect(await screen.findByRole('link', { name: 'Achado' })).toBeInTheDocument();
  expect(screen.getByText('13 eventos')).toBeInTheDocument();
  expect(buscas).toEqual(['q=forr%C3%B3']);
  expect(onde()).toBe('/eventos?q=forr%C3%B3');

  await userEvent.click(screen.getByRole('link', { name: 'Limpar filtros' }));
  expect(onde()).toBe('/eventos');
  expect(campo).toHaveValue('');
  expect(screen.getByRole('heading', { name: 'Entrada gratuita' })).toBeInTheDocument();
});

test('filtro escolhido logo depois de digitar não se perde', async () => {
  const { onde } = abrir('/eventos');
  await userEvent.type(await screen.findByRole('searchbox'), 'forro');
  await userEvent.click(screen.getByRole('button', { name: 'Hoje' }));
  await waitFor(() => expect(onde()).toBe('/eventos?q=forro&periodo=HOJE'));
});

test('filtros se somam, e mudar um deles volta à primeira página', async () => {
  const { onde } = abrir('/eventos?categoriaId=1&pagina=1');
  await userEvent.click(await screen.findByRole('button', { name: 'Hoje' }));
  expect(onde()).toBe('/eventos?periodo=HOJE&categoriaId=1');
  expect(screen.getByRole('button', { name: 'Hoje' })).toHaveAttribute('aria-pressed', 'true');
  await userEvent.click(await screen.findByRole('link', { name: 'Próxima' }));
  expect(onde()).toBe('/eventos?periodo=HOJE&categoriaId=1&pagina=1');
});

test('evento abre em janela sobre a agenda, e fechar volta para onde estava', async () => {
  const { onde, roteador } = abrir('/eventos');
  await userEvent.click(await screen.findByRole('link', { name: 'Forró no Quintal' }));
  const janela = await screen.findByRole('dialog', { name: 'Forró no Quintal' });
  expect(onde()).toBe('/eventos/forro-no-quintal');
  expect(await within(janela).findByText('Sanfona a noite toda.')).toBeInTheDocument();

  await userEvent.click(within(janela).getByRole('button', { name: 'Fechar' }));
  await waitFor(() => expect(onde()).toBe('/eventos'));
  expect(roteador.state.historyAction).toBe('POP');
  expect(screen.queryByRole('dialog')).toBeNull();
});

test('da janela para a página completa, e voltar leva à agenda', async () => {
  const { onde, roteador } = abrir('/eventos');
  await userEvent.click(await screen.findByRole('link', { name: 'Forró no Quintal' }));
  await userEvent.click(await screen.findByRole('link', { name: 'Ver página do evento' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Forró no Quintal' })).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).toBeNull();
  await act(() => roteador.navigate(-1));
  expect(onde()).toBe('/eventos');
});

test('link direto do evento mostra a página completa, sem carregar a agenda', async () => {
  abrir('/eventos/forro-no-quintal', { '/eventos/forro-no-quintal': {
    ...evento(), descricao: 'Sanfona a noite toda.', classificacao: '18 anos', remarcadoDe: '2027-01-01T23:00:00Z',
    repeticao: { descricao: 'Semanal, sábado às 20:00', ate: '2027-12-31' }, local: { ...evento().local, endereco: 'Rua A' } } });
  expect(await screen.findByRole('heading', { level: 1, name: 'Forró no Quintal' })).toBeInTheDocument();
  const texto = screen.getByRole('main').textContent;
  for (const trecho of ['sáb., 02/01/2027 às 20:00', 'até dom., 03/01/2027 às 00:00', 'Semanal, sábado às 20:00, até 31/12/2027',
    'A data original era sex., 01/01/2027 às 20:00', 'Rua A, Jatiúca', '18 anos', 'Sanfona a noite toda.']) {
    expect(texto).toContain(trecho);
  }
  expect(screen.getByRole('link', { name: 'Quintal da Sanfona' })).toHaveAttribute('href', '/locais/quintal-da-sanfona');
  expect(vi.mocked(fetch).mock.calls.map(([u]) => u)).not.toContain('/api/v1/vitrine');
});

test('evento que não existe', async () => {
  abrir('/eventos/nada', { '/eventos/nada': 404 });
  expect(await screen.findByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument();
});

test('locais: filtra por bairro e abre um deles', async () => {
  const { onde } = abrir('/locais', { '/bairros': [{ id: 7, nome: 'Centro' }],
    '/locais': [{ slug: 'bar', nome: 'Bar Meia-Lua', bairro: 'Centro', descricao: null }],
    '/locais/bar': { slug: 'bar', nome: 'Bar Meia-Lua', bairro: 'Centro', endereco: 'Rua B', descricao: null, telefone: '(82) 99999-0000',
      instagram: '@barmeialua', site: null, latitude: null, longitude: null, eventos: [evento()] } });
  await screen.findByRole('option', { name: 'Centro' });
  await userEvent.selectOptions(screen.getByLabelText('Bairro'), 'Centro');
  expect(onde()).toBe('/locais?bairroId=7');
  expect(vi.mocked(fetch).mock.calls.map(([u]) => u)).toContain('/api/v1/locais?bairroId=7');

  await userEvent.click(await screen.findByRole('link', { name: 'Bar Meia-Lua' }));
  expect(await screen.findByRole('link', { name: '@barmeialua' })).toHaveAttribute('href', 'https://instagram.com/barmeialua');
  expect(screen.getByRole('link', { name: '(82) 99999-0000' })).toHaveAttribute('href', 'tel:82999990000');
  // Fora da agenda não há o que mostrar atrás da janela: vai direto à página.
  await userEvent.click(screen.getByRole('link', { name: 'Forró no Quintal' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Forró no Quintal' })).toBeInTheDocument();
});

test('a grade continua atrás da janela, com os mesmos filtros', async () => {
  const { buscas } = abrir('/eventos?periodo=HOJE', { '/eventos/achado': RESPOSTAS['/eventos/forro-no-quintal'] });
  await userEvent.click(await screen.findByRole('link', { name: 'Achado' }));
  await screen.findByRole('dialog');
  expect(screen.getByText('13 eventos')).toBeInTheDocument();
  expect(buscas).toEqual(['periodo=HOJE']);
});

test('sem destaques nem fileiras, mostra a ilustração e a lista completa', async () => {
  const { buscas } = abrir('/eventos', { '/vitrine': { destaques: [], fileiras: [] } });
  expect(await screen.findByRole('link', { name: 'Achado' })).toBeInTheDocument();
  expect(document.querySelector('img[src="/img/abertura.svg"]')).toBeInTheDocument();
  expect(screen.queryByText('Limpar filtros')).toBeNull();
  expect(buscas).toEqual(['']);
});

test('nenhum resultado', async () => {
  abrir('/eventos?q=xyz', { '/eventos': { itens: [], pagina: 0, totalItens: 0, totalPaginas: 0 } });
  expect(await screen.findByText('Nada por aqui com esses filtros')).toBeInTheDocument();
});

test('erro mostra a mensagem e tenta de novo', async () => {
  const mudancas: Record<string, unknown> = { '/vitrine': new Error('Servidor em manutenção') };
  abrir('/eventos', mudancas);
  expect(await screen.findByRole('alert')).toHaveTextContent('Servidor em manutenção');
  vi.mocked(fetch).mockImplementation(async () => new Response(JSON.stringify(RESPOSTAS['/vitrine'])));
  await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));
  expect(await screen.findByRole('heading', { name: 'Entrada gratuita' })).toBeInTheDocument();
});

test('quem saiu por uma página antiga vê a confirmação', async () => {
  abrir('/eventos?saiu');
  expect(await screen.findByText('Você saiu da sua conta.')).toBeInTheDocument();
});
