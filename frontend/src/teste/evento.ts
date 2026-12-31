import type { EventoResumo } from '../api/tipos';

export const ZONA = 'America/Sao_Paulo';

export const evento = (mudancas: Partial<EventoResumo> = {}): EventoResumo => ({
  slug: 'forro-no-quintal',
  titulo: 'Forró no Quintal',
  inicio: '2027-01-02T23:00:00Z',
  fim: '2027-01-03T03:00:00Z',
  status: 'PUBLICADO',
  gratuito: false,
  precoMinimo: 25,
  imagemCapaUrl: '/img/eventos/forro.svg',
  categoria: { id: 1, nome: 'Música ao vivo', slug: 'musica-ao-vivo' },
  local: { slug: 'quintal-da-sanfona', nome: 'Quintal da Sanfona', bairro: 'Jatiúca' },
  ...mudancas,
});
