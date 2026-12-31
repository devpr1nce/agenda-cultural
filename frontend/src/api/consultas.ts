import { MutationCache, QueryCache, QueryClient, queryOptions } from '@tanstack/react-query';
import { api, ErroApi } from './cliente';
import type { UsuarioDaSessao } from './tipos';

/**
 * Repetir só ajuda em falha passageira. Um 404 ou um dado inválido dariam o mesmo resultado.
 * O 401 diz que o servidor encerrou uma sessão antiga: a segunda chamada já segue como visitante.
 */
export function valeRepetir(tentativas: number, erro: Error): boolean {
  if (erro instanceof ErroApi && erro.status === 401) return tentativas < 1;
  const passageiro = !(erro instanceof ErroApi) || erro.status === 0 || erro.status >= 500;
  return passageiro && tentativas < 2;
}

export function criarConsultas(): QueryClient {
  // A sessão acabou enquanto a página estava aberta: ela passa a ser de visitante, e as telas de conta pedem o login.
  const onError = (erro: Error) => {
    if (erro instanceof ErroApi && erro.status === 401) void trocarUsuario(cache, null);
  };
  const cache = new QueryClient({
    queryCache: new QueryCache({ onError }),
    mutationCache: new MutationCache({ onError }),
    defaultOptions: { queries: { retry: valeRepetir, staleTime: 60_000 } },
  });
  return cache;
}

/** Ao entrar e ao sair, apaga o que era da outra conta, para não aparecer a quem usar o navegador depois. */
export async function trocarUsuario(cache: QueryClient, usuario: UsuarioDaSessao | null) {
  // Uma consulta feita antes da troca pode responder depois dela, e desfaria o que é gravado aqui.
  await cache.cancelQueries({ queryKey: consultas.sessao.queryKey });
  cache.removeQueries({ queryKey: DA_CONTA });
  cache.setQueryData(consultas.sessao.queryKey, usuario);
}

/** Começo da chave de tudo o que depende de quem está logado. */
const DA_CONTA = ['conta'];

/** Título e fuso só mudam quando a aplicação é publicada de novo. As listas dos filtros, quase nunca. */
const RARO = { staleTime: Infinity };

export const consultas = {
  site: queryOptions({ queryKey: ['site'], queryFn: ({ signal }) => api.site(signal), ...RARO }),
  categorias: queryOptions({ queryKey: ['categorias'], queryFn: ({ signal }) => api.categorias(signal), ...RARO }),
  bairros: queryOptions({ queryKey: ['bairros'], queryFn: ({ signal }) => api.bairros(signal), ...RARO }),
  sessao: queryOptions({ queryKey: ['sessao'], queryFn: ({ signal }) => api.sessao(signal) }),
  solicitacao: queryOptions({ queryKey: [...DA_CONTA, 'solicitacao'], queryFn: ({ signal }) => api.solicitacao(signal) }),
  meusLocais: queryOptions({ queryKey: [...DA_CONTA, 'locais'], queryFn: ({ signal }) => api.meusLocais(signal) }),
  /**
   * Para preencher um formulário: sempre busca ao abrir, porque dados velhos desfariam a edição anterior,
   * e não busca de novo enquanto a pessoa escreve.
   */
  localParaEditar: (id: string) => queryOptions({
    queryKey: [...DA_CONTA, 'local', id], queryFn: ({ signal }) => api.localParaEditar(id, signal), staleTime: Infinity, gcTime: 0,
  }),
  vitrine: queryOptions({ queryKey: ['vitrine'], queryFn: ({ signal }) => api.vitrine(signal) }),
  eventos: (filtros: string) =>
    queryOptions({ queryKey: ['eventos', filtros], queryFn: ({ signal }) => api.eventos(filtros, signal) }),
  evento: (slug: string) => queryOptions({ queryKey: ['evento', slug], queryFn: ({ signal }) => api.evento(slug, signal) }),
  locais: (bairroId: string) =>
    queryOptions({ queryKey: ['locais', bairroId], queryFn: ({ signal }) => api.locais(bairroId, signal) }),
  local: (slug: string) => queryOptions({ queryKey: ['local', slug], queryFn: ({ signal }) => api.local(slug, signal) }),
};
