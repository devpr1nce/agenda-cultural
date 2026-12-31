import type { BairroResposta, CategoriaResposta, CsrfResposta, EventoDetalhe, LocalDetalhe, LocalDoOrganizador,
  LocalForm, LocalResumo,
  LoginPedido, PaginaRespostaEventoResumo, RegistroForm, SessaoResposta, SiteResposta, SolicitacaoForm,
  SolicitacaoResposta, Vitrine } from './tipos';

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
async function escrever(metodo: 'POST' | 'PUT' | 'DELETE', rota: string, corpo?: object): Promise<Response> {
  const csrf = await ler<CsrfResposta>('/csrf');
  return pedir(rota, {
    method: metodo,
    headers: { [csrf.cabecalho]: csrf.token, ...(corpo && { 'Content-Type': 'application/json' }) },
    body: corpo && JSON.stringify(corpo),
  });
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
  entrar: async (pedido: LoginPedido) => ((await (await escrever('POST', '/sessao', pedido)).json()) as SessaoResposta).usuario,
  criarConta: (dados: RegistroForm) => escrever('POST', '/contas', dados),
  solicitacao: (sinal?: AbortSignal) => ler<SolicitacaoResposta>('/conta/solicitacao', sinal),
  solicitar: (dados: SolicitacaoForm) => escrever('POST', '/conta/solicitacao', dados),
  sair: () => escrever('DELETE', '/sessao'),
  meusLocais: (sinal?: AbortSignal) => ler<LocalDoOrganizador[]>('/organizador/locais', sinal),
  localParaEditar: (id: string, sinal?: AbortSignal) => ler<LocalForm>(`/organizador/locais/${encodeURIComponent(id)}`, sinal),
  criarLocal: (dados: LocalForm) => escrever('POST', '/organizador/locais', dados),
  salvarLocal: (id: string, dados: LocalForm) => escrever('PUT', `/organizador/locais/${encodeURIComponent(id)}`, dados),
  ativarLocal: (id: number) => escrever('POST', `/organizador/locais/${id}/ativar`),
  desativarLocal: (id: number) => escrever('POST', `/organizador/locais/${id}/desativar`),
  categorias: (sinal?: AbortSignal) => ler<CategoriaResposta[]>('/categorias', sinal),
};
