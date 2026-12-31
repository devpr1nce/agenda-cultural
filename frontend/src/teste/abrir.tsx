import { QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { vi } from 'vitest';
import { ErroApi } from '../api/cliente';
import { criarConsultas } from '../api/consultas';
import { rotas } from '../App';
import { ToastProvider } from '../componentes/Toast';
import { evento, ZONA } from './evento';

const fileira = { titulo: 'Entrada gratuita', filtro: { periodo: null, gratuito: true, categoriaId: null }, eventos: [evento()] };
export const RESPOSTAS: Record<string, unknown> = {
  '/site': { onde: 'em Maceió', zona: ZONA },
  '/vitrine': { destaques: [evento({ slug: 'destaque', titulo: 'Destaque' })], fileiras: [fileira] },
  '/categorias': [{ id: 1, nome: 'Música ao vivo', slug: 'musica-ao-vivo' }],
  '/bairros': [],
  '/sessao': { usuario: null },
  '/csrf': { cabecalho: 'X-CSRF-TOKEN', token: 'segredo' },
  '/eventos/forro-no-quintal': { ...evento(), descricao: 'Sanfona a noite toda.', local: { ...evento().local, endereco: 'Rua A' } },
  '/eventos': { itens: [evento({ slug: 'achado', titulo: 'Achado' })], pagina: 0, totalItens: 13, totalPaginas: 2 },
};

/** A tela inteira, com a API trocada por respostas prontas. Um ErroApi vira a resposta de erro dele, e uma promessa, uma resposta atrasada.
 * A chave de uma escrita leva o método: 'POST /sessao'. */
export function abrir(endereco: string, mudancas: Record<string, unknown> = {}) {
  const buscas: string[] = [];
  const envios: { rota: string; corpo: unknown }[] = [];
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url, opcoes) => {
    const [rota = '', filtros] = String(url).replace('/api/v1', '').split('?');
    if (rota === '/eventos') buscas.push(filtros ?? '');
    const escrita = opcoes?.method;
    if (escrita) envios.push({ rota: `${escrita} ${rota}`, corpo: opcoes.body ? JSON.parse(String(opcoes.body)) : null });
    const corpo = await { ...RESPOSTAS, ...mudancas }[escrita ? `${escrita} ${rota}` : rota];
    if (corpo === 404) return new Response('{"detail":"Não encontrado"}', { status: 404 });
    if (corpo instanceof ErroApi) {
      return new Response(JSON.stringify({ detail: corpo.message, campos: corpo.campos }), { status: corpo.status });
    }
    return new Response(JSON.stringify(corpo ?? null));
  });
  const consultas = criarConsultas();
  consultas.setDefaultOptions({ queries: { retry: false } });
  const roteador = createMemoryRouter(rotas, { initialEntries: [endereco] });
  render(
    <QueryClientProvider client={consultas}>
      <ToastProvider><RouterProvider router={roteador} /></ToastProvider>
    </QueryClientProvider>,
  );
  return { roteador, buscas, envios, onde: () => roteador.state.location.pathname + roteador.state.location.search };
}
