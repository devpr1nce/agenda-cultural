import type { FiltroDaFileira } from '../api/tipos';

export type Periodo = NonNullable<FiltroDaFileira['periodo']>;

export const PERIODOS: { valor: Periodo; texto: string }[] = [
  { valor: 'PROXIMOS', texto: 'Próximos' },
  { valor: 'HOJE', texto: 'Hoje' },
  { valor: 'AMANHA', texto: 'Amanhã' },
  { valor: 'FIM_DE_SEMANA', texto: 'Fim de semana' },
];

/** O que cada filtro aceita. São os mesmos nomes da API e dos links que já circulam. */
const VALIDOS = {
  q: /\S/,
  periodo: new RegExp(`^(${PERIODOS.map((p) => p.valor).join('|')})$`),
  gratuito: /^true$/,
  categoriaId: /^\d{1,18}$/,
  bairroId: /^\d{1,18}$/,
  precoMax: /^\d{1,8}(\.\d{1,2})?$/,
};

const CAMPOS = Object.keys(VALIDOS) as (keyof typeof VALIDOS)[];

export type Filtros = Partial<Record<keyof typeof VALIDOS, string>>;

/** Lê o endereço da página. O que não serve é ignorado, em vez de virar erro. */
export function lerFiltros(endereco: string): Filtros {
  const params = new URLSearchParams(endereco);
  return Object.fromEntries(CAMPOS.map((c) => [c, params.get(c)?.trim() ?? ''] as const).filter(([c, v]) => VALIDOS[c].test(v)));
}

/** O contrário: "periodo=HOJE&gratuito=true", ou vazio. Sempre na mesma ordem, para a mesma busca não ser feita duas vezes. */
export function escreverFiltros(filtros: Filtros, pagina = 0): string {
  const params = new URLSearchParams();
  for (const campo of CAMPOS) {
    if (filtros[campo]) params.set(campo, filtros[campo]);
  }
  if (pagina > 0) params.set('pagina', String(pagina));
  return params.toString();
}

export const lerPagina = (endereco: string) => {
  const pagina = new URLSearchParams(endereco).get('pagina') ?? '';
  return /^\d{1,5}$/.test(pagina) ? Number(pagina) : 0;
};

export const linkDaAgenda = (filtros: Filtros, pagina = 0) => {
  const texto = escreverFiltros(filtros, pagina);
  return texto ? `/eventos?${texto}` : '/eventos';
};

export const filtrosDaFileira = ({ periodo, gratuito, categoriaId }: FiltroDaFileira): Filtros => ({
  ...(periodo && { periodo }),
  ...(gratuito && { gratuito: 'true' }),
  ...(categoriaId !== null && { categoriaId: String(categoriaId) }),
});
