import { Link, useLocation } from 'react-router';
import type { EventoResumo } from '../api/tipos';

/** O que a janela de detalhes recebe de quem a abriu. */
export interface EstadoDosDetalhes {
  /** Os filtros da agenda que continua atrás da janela. */
  fundo: string;
  /** O que já se sabe do evento, para a janela abrir preenchida. */
  evento: EventoResumo;
}

/** Na agenda, abre os detalhes por cima dela. Em outra aba, ou a partir de outra página, vai à página completa. */
export function LinkEvento({ evento }: { evento: EventoResumo }) {
  const { pathname, search } = useLocation();
  const naAgenda = pathname === '/eventos';
  const estado: EstadoDosDetalhes = { fundo: search, evento };
  return (
    <Link to={`/eventos/${evento.slug}`} state={naAgenda ? estado : undefined} preventScrollReset={naAgenda}>
      {evento.titulo}
    </Link>
  );
}
