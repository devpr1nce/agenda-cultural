import type { EventoResumo } from '../api/tipos';

/*
 * As datas chegam em UTC e aparecem no fuso do site, e não no de quem visita:
 * um show às 20h em Maceió é às 20h para todo mundo.
 */
const UM_DIA = 24 * 60 * 60 * 1000;

const formatar = (iso: string, zona: string, opcoes: Intl.DateTimeFormatOptions) =>
  new Intl.DateTimeFormat('pt-BR', { ...opcoes, timeZone: zona }).format(new Date(iso)).replace('.', '');

export const dia = (iso: string, zona: string) => formatar(iso, zona, { day: 'numeric' });
export const mes = (iso: string, zona: string) => formatar(iso, zona, { month: 'short' });
export const diaDaSemana = (iso: string, zona: string) => formatar(iso, zona, { weekday: 'short' });
const hora = (iso: string, zona: string) => formatar(iso, zona, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });

/** "20:00 às 23:00" ou, se durar um dia ou mais, "em cartaz até 17/01". */
export function horario(inicio: string, fim: string, zona: string): string {
  if (Date.parse(fim) - Date.parse(inicio) >= UM_DIA) {
    return `em cartaz até ${formatar(fim, zona, { day: '2-digit', month: '2-digit' })}`;
  }
  return `${hora(inicio, zona)} às ${hora(fim, zona)}`;
}

/** "sáb., 02/01/2027 às 20:00", como nas páginas do organizador. */
export function dataCompleta(iso: string, zona: string): string {
  const data = formatar(iso, zona, { day: '2-digit', month: '2-digit', year: 'numeric' });
  return `${diaDaSemana(iso, zona)}., ${data} às ${hora(iso, zona)}`;
}

/** De "2027-12-31" para "31/12/2027". Só a data, sem fuso: convertê-la poderia mudar o dia. */
export const dataSimples = (data: string) => data.split('-').reverse().join('/');

const REAIS = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function preco({ gratuito, precoMinimo }: Pick<EventoResumo, 'gratuito' | 'precoMinimo'>): string {
  return gratuito || precoMinimo === null ? 'Gratuito' : `A partir de ${REAIS.format(precoMinimo)}`;
}
