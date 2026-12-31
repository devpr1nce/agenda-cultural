import type { CategoriaResposta, SiteResposta, Vitrine } from './tipos';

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
  let resposta: Response;
  try {
    resposta = await fetch(`/api/v1${rota}`, { headers: { Accept: 'application/json' }, signal: sinal });
  } catch (causa) {
    if (sinal?.aborted) throw causa;
    throw new ErroApi(0, SEM_CONEXAO);
  }
  if (resposta.ok) return (await resposta.json()) as T;
  // Um proxy no caminho pode responder HTML: nesse caso fica a mensagem genérica.
  const problema = await resposta.json().catch(() => ({}));
  throw new ErroApi(resposta.status, problema.detail ?? INESPERADO, problema.campos);
}

export const api = {
  site: (sinal?: AbortSignal) => ler<SiteResposta>('/site', sinal),
  vitrine: (sinal?: AbortSignal) => ler<Vitrine>('/vitrine', sinal),
  categorias: (sinal?: AbortSignal) => ler<CategoriaResposta[]>('/categorias', sinal),
};
