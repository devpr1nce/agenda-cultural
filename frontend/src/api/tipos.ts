/* eslint-disable */
/* tslint:disable */
// @ts-nocheck
/*
 * ---------------------------------------------------------------
 * ## THIS FILE WAS GENERATED VIA SWAGGER-TYPESCRIPT-API        ##
 * ##                                                           ##
 * ## AUTHOR: acacode                                           ##
 * ## SOURCE: https://github.com/acacode/swagger-typescript-api ##
 * ---------------------------------------------------------------
 */

export interface BairroResposta {
  /** @format int64 */
  id: number;
  nome: string;
}

export interface CategoriaResposta {
  /** @format int64 */
  id: number;
  nome: string;
  slug: string;
}

export interface CsrfResposta {
  cabecalho: string;
  token: string;
}

export interface EventoDetalhe {
  categoria: CategoriaResposta;
  classificacao: string;
  descricao: string | null;
  /** @format date-time */
  fim: string;
  gratuito: boolean;
  imagemCapaUrl: string | null;
  /** @format date-time */
  inicio: string;
  local: LocalComEndereco;
  precoMinimo: number | null;
  /** @format date-time */
  remarcadoDe: string | null;
  repeticao: Repeticao | null;
  slug: string;
  status: "RASCUNHO" | "PUBLICADO" | "CANCELADO" | "ENCERRADO";
  titulo: string;
}

export interface EventoResumo {
  categoria: CategoriaResposta;
  /** @format date-time */
  fim: string;
  gratuito: boolean;
  imagemCapaUrl: string | null;
  /** @format date-time */
  inicio: string;
  local: LocalDoEvento;
  precoMinimo: number | null;
  slug: string;
  status: "RASCUNHO" | "PUBLICADO" | "CANCELADO" | "ENCERRADO";
  titulo: string;
}

export interface Fileira {
  eventos: EventoResumo[];
  filtro: FiltroDaFileira;
  titulo: string;
}

export interface FiltroDaFileira {
  /** @format int64 */
  categoriaId: number | null;
  gratuito: boolean | null;
  periodo: "PROXIMOS" | "HOJE" | "AMANHA" | "FIM_DE_SEMANA" | null;
}

export interface LocalComEndereco {
  bairro: string;
  endereco: string;
  nome: string;
  slug: string;
}

export interface LocalDetalhe {
  bairro: string;
  descricao: string | null;
  endereco: string;
  eventos: EventoResumo[];
  instagram: string | null;
  latitude: number | null;
  longitude: number | null;
  nome: string;
  site: string | null;
  slug: string;
  telefone: string | null;
}

export interface LocalDoEvento {
  bairro: string;
  nome: string;
  slug: string;
}

export interface LocalDoOrganizador {
  ativo: boolean;
  bairro: string;
  /** @format int64 */
  id: number;
  nome: string;
  slug: string;
}

export interface LocalForm {
  /** @format int64 */
  bairroId: number;
  /**
   * @minLength 0
   * @maxLength 2000
   */
  descricao: string | null;
  /**
   * @minLength 0
   * @maxLength 200
   */
  endereco: string;
  /**
   * @minLength 0
   * @maxLength 80
   * @pattern ^$|^@?[A-Za-z0-9._]+$
   */
  instagram: string | null;
  /**
   * @min -90
   * @max 90
   */
  latitude: number | null;
  /**
   * @min -180
   * @max 180
   */
  longitude: number | null;
  /**
   * @minLength 0
   * @maxLength 120
   */
  nome: string;
  /**
   * @minLength 0
   * @maxLength 200
   * @pattern ^$|^https?://.+
   */
  site: string | null;
  /**
   * @minLength 0
   * @maxLength 20
   */
  telefone: string | null;
}

export interface LocalResumo {
  bairro: string;
  descricao: string | null;
  nome: string;
  slug: string;
}

export interface LoginPedido {
  /** @minLength 1 */
  email: string;
  /** @minLength 1 */
  senha: string;
}

export interface PaginaRespostaEventoResumo {
  itens: EventoResumo[];
  /** @format int32 */
  pagina: number;
  /** @format int64 */
  totalItens: number;
  /** @format int32 */
  totalPaginas: number;
}

export interface RegistroForm {
  /**
   * @format email
   * @minLength 0
   * @maxLength 160
   */
  email: string;
  /**
   * @minLength 0
   * @maxLength 120
   */
  nome: string;
  /**
   * @minLength 8
   * @maxLength 2147483647
   */
  senha: string;
}

export interface Repeticao {
  /** @format date */
  ate: string;
  descricao: string;
}

export interface SessaoResposta {
  usuario: UsuarioDaSessao | null;
}

export interface SiteResposta {
  onde: string;
  zona: string;
}

export interface SolicitacaoForm {
  /**
   * @minLength 0
   * @maxLength 200
   */
  contato: string;
  /**
   * @minLength 0
   * @maxLength 120
   */
  estabelecimento: string;
  /**
   * @minLength 0
   * @maxLength 1000
   */
  mensagem: string;
}

export interface SolicitacaoResposta {
  ultima: UltimaSolicitacao | null;
}

export interface UltimaSolicitacao {
  estabelecimento: string;
  motivoRejeicao: string | null;
  status: "PENDENTE" | "APROVADA" | "REJEITADA";
}

export interface UsuarioDaSessao {
  nome: string;
  papel: "USUARIO" | "ORGANIZADOR" | "ADMIN";
}

export interface Vitrine {
  destaques: EventoResumo[];
  fileiras: Fileira[];
}
