import { Link, useLocation } from 'react-router';
import type { EventoResumo } from '../api/tipos';

/** O que a janela de detalhes recebe de quem a abriu. */
export interface EstadoDosDetalhes {
  /** Os filtros da agenda que continua atrás da janela. */
  fundo: string;
  /** O que já se sabe do evento, para a janela abrir preenchida. */
  evento: EventoResumo;
}

/** Abre os detalhes por cima da agenda. Em outra aba, o mesmo endereço mostra a página completa. */
export function LinkEvento({ evento }: { evento: EventoResumo }) {
  const { search } = useLocation();
  const estado: EstadoDosDetalhes = { fundo: search, evento };
  return <Link to={`/eventos/${evento.slug}`} state={estado}>{evento.titulo}</Link>;
}
