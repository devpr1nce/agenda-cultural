import type { BairroResposta, CategoriaResposta, CsrfResposta, EventoDetalhe, LocalDetalhe, LocalResumo,
  PaginaRespostaEventoResumo, SessaoResposta, SiteResposta, Vitrine } from './tipos';

export interface CampoInvalido {
  campo: string;
  mensagem: string;
}

/** Erro da API (Problem Details). A mensagem já vem pronta para mostrar na tela. */
export class ErroApi extends Error {
  readonly status: number;
  readonly campos: CampoInvalido[];

  constructor(status: number, mensagem: string, campos: CampoInvalido[] = []) {
    super(mensagem);
    this.name = 'ErroApi';
    this.status = status;
    this.campos = campos;
  }
}

const SEM_CONEXAO = 'Não foi possível conectar. Confira sua internet e tente de novo';
const INESPERADO = 'Algo deu errado. Tente de novo em instantes';

/** O sinal vem do TanStack Query, que cancela a chamada quando a tela não precisa mais dela. */
async function ler<T>(rota: string, sinal?: AbortSignal): Promise<T> {
  return (await pedir(rota, { signal: sinal })).json() as Promise<T>;
}

/** Toda escrita leva o token CSRF. Ele muda ao entrar e ao sair, então é pedido na hora. */
async function escrever(metodo: 'POST' | 'PUT' | 'DELETE', rota: string): Promise<void> {
  const csrf = await ler<CsrfResposta>('/csrf');
  await pedir(rota, { method: metodo, headers: { [csrf.cabecalho]: csrf.token } });
}

async function pedir(rota: string, opcoes: RequestInit): Promise<Response> {
  let resposta: Response;
  try {
    resposta = await fetch(`/api/v1${rota}`, { ...opcoes, headers: { Accept: 'application/json', ...opcoes.headers } });
  } catch (causa) {
    if (opcoes.signal?.aborted) throw causa;
    throw new ErroApi(0, SEM_CONEXAO);
  }
  if (resposta.ok) return resposta;
  // Um proxy no caminho pode responder HTML: nesse caso fica a mensagem genérica.
  const problema = await resposta.json().catch(() => ({}));
  throw new ErroApi(resposta.status, problema.detail ?? INESPERADO, problema.campos);
}

export const api = {
  site: (sinal?: AbortSignal) => ler<SiteResposta>('/site', sinal),
  vitrine: (sinal?: AbortSignal) => ler<Vitrine>('/vitrine', sinal),
  eventos: (filtros: string, sinal?: AbortSignal) => ler<PaginaRespostaEventoResumo>(`/eventos?${filtros}`, sinal),
  evento: (slug: string, sinal?: AbortSignal) => ler<EventoDetalhe>(`/eventos/${encodeURIComponent(slug)}`, sinal),
  locais: (bairroId: string, sinal?: AbortSignal) => ler<LocalResumo[]>(bairroId ? `/locais?bairroId=${bairroId}` : '/locais', sinal),
  local: (slug: string, sinal?: AbortSignal) => ler<LocalDetalhe>(`/locais/${encodeURIComponent(slug)}`, sinal),
  bairros: (sinal?: AbortSignal) => ler<BairroResposta[]>('/bairros', sinal),
  sessao: async (sinal?: AbortSignal) => (await ler<SessaoResposta>('/sessao', sinal)).usuario,
  sair: () => escrever('DELETE', '/sessao'),
  categorias: (sinal?: AbortSignal) => ler<CategoriaResposta[]>('/categorias', sinal),
};
