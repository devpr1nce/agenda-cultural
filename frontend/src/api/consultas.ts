import { QueryClient, queryOptions } from '@tanstack/react-query';
import { api, ErroApi } from './cliente';

/**
 * Repetir só ajuda em falha passageira. Um 404 ou um dado inválido dariam o mesmo resultado.
 * O 401 diz que o servidor encerrou uma sessão antiga: a segunda chamada já segue como visitante.
 */
export function valeRepetir(tentativas: number, erro: Error): boolean {
  if (erro instanceof ErroApi && erro.status === 401) return tentativas < 1;
  const passageiro = !(erro instanceof ErroApi) || erro.status === 0 || erro.status >= 500;
  return passageiro && tentativas < 2;
}

export const criarConsultas = () =>
  new QueryClient({ defaultOptions: { queries: { retry: valeRepetir, staleTime: 60_000 } } });

/** Título e fuso só mudam quando a aplicação é publicada de novo. As listas dos filtros, quase nunca. */
const RARO = { staleTime: Infinity };

export const consultas = {
  site: queryOptions({ queryKey: ['site'], queryFn: ({ signal }) => api.site(signal), ...RARO }),
  categorias: queryOptions({ queryKey: ['categorias'], queryFn: ({ signal }) => api.categorias(signal), ...RARO }),
  bairros: queryOptions({ queryKey: ['bairros'], queryFn: ({ signal }) => api.bairros(signal), ...RARO }),
  sessao: queryOptions({ queryKey: ['sessao'], queryFn: ({ signal }) => api.sessao(signal) }),
  vitrine: queryOptions({ queryKey: ['vitrine'], queryFn: ({ signal }) => api.vitrine(signal) }),
  eventos: (filtros: string) =>
    queryOptions({ queryKey: ['eventos', filtros], queryFn: ({ signal }) => api.eventos(filtros, signal) }),
  evento: (slug: string) => queryOptions({ queryKey: ['evento', slug], queryFn: ({ signal }) => api.evento(slug, signal) }),
  locais: (bairroId: string) =>
    queryOptions({ queryKey: ['locais', bairroId], queryFn: ({ signal }) => api.locais(bairroId, signal) }),
  local: (slug: string) => queryOptions({ queryKey: ['local', slug], queryFn: ({ signal }) => api.local(slug, signal) }),
};
