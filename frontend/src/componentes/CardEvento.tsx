import { useState } from 'react';
import type { EventoResumo } from '../api/tipos';
import { dia, diaDaSemana, horario, mes, preco } from '../util/formatos';
import estilo from './CardEvento.module.css';
import { LinkEvento } from './LinkEvento';

export function CardEvento({ evento, zona }: { evento: EventoResumo; zona: string }) {
  const cancelado = evento.status === 'CANCELADO';
  return (
    <article className={`${estilo.card} ${cancelado ? estilo.cancelado : ''}`}>
      <Capa evento={evento} />
      <div className={estilo.corpo}>
        <DataEvento inicio={evento.inicio} zona={zona} />
        <div className={estilo.texto}>
          {/* Só o título é link, para o leitor de tela ler um nome curto. O CSS estende o clique ao card todo. */}
          <h3><LinkEvento evento={evento} /></h3>
          <p>{horario(evento.inicio, evento.fim, zona)}</p>
          <p>{evento.local.nome}</p>
          <p>{evento.local.bairro}</p>
          {!cancelado && <p className={estilo.preco}>{preco(evento)}</p>}
        </div>
      </div>
    </article>
  );
}

/** Dia da semana, dia grande e mês, um embaixo do outro. */
export function DataEvento({ inicio, zona }: { inicio: string; zona: string }) {
  return (
    <p className={estilo.data}>
      <span>{diaDaSemana(inicio, zona)}</span>
      <strong>{dia(inicio, zona)}</strong>
      <span>{mes(inicio, zona)}</span>
    </p>
  );
}

/** Sem imagem, ou se ela não carregar, a capa vira um cartaz com a cor e o nome da categoria. */
export function Capa({ evento }: { evento: Pick<EventoResumo, 'categoria' | 'imagemCapaUrl' | 'status'> }) {
  const [falhou, setFalhou] = useState(false);
  const { slug, nome } = evento.categoria;
  const comImagem = evento.imagemCapaUrl && !falhou;
  return (
    <div className={estilo.capa} data-categoria={slug}>
      {comImagem
        ? <img src={evento.imagemCapaUrl!} alt="" loading="lazy" onError={() => setFalhou(true)} />
        : <span className={estilo.cartaz}>{nome}</span>}
      {comImagem && <span className={estilo.selo}>{nome}</span>}
      {evento.status === 'CANCELADO' && <span className={`${estilo.selo} ${estilo.seloCancelado}`}>Cancelado</span>}
    </div>
  );
}

/** Ocupa o mesmo espaço do card enquanto os dados não chegam, para a página não pular. */
export function CardEsqueleto() {
  return (
    <div className={`${estilo.card} ${estilo.esqueleto}`} aria-hidden="true">
      <div className={estilo.capa} />
      <div className={estilo.corpo}><i /><div className={estilo.texto}><i /><i /><i /></div></div>
    </div>
  );
}
