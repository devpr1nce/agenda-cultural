import { useRef, useState } from 'react';
import type { EventoResumo } from '../api/tipos';
import { horario, preco } from '../util/formatos';
import { BotaoRedondo } from './BotaoRedondo';
import { Capa, DataEvento } from './CardEvento';
import estilo from './Carrossel.module.css';
import { LinkEvento } from './LinkEvento';

/** Quanto esperar a rolagem parar antes de ver em que destaque ela ficou. */
const PAROU = 140;

/**
 * Hero carousel. A rolagem e o encaixe são do navegador (scroll snap), e o tempo de cada destaque
 * é a animação da barrinha: quando ela enche, passa ao próximo. Por isso as pausas (mouse, foco,
 * janela aberta e "reduzir movimento") são regras do CSS.
 */
export function Carrossel({ eventos, zona }: { eventos: EventoResumo[]; zona: string }) {
  const [atual, setAtual] = useState(0);
  const [tocando, setTocando] = useState(true);
  const trilho = useRef<HTMLDivElement>(null);
  const espera = useRef<ReturnType<typeof setTimeout>>(undefined);

  /** Onde cada destaque começa, em pixels de rolagem. */
  const posicoes = () => {
    const slides = [...(trilho.current?.children ?? [])] as HTMLElement[];
    return slides.map((s) => s.offsetLeft - slides[0]!.offsetLeft);
  };

  function ir(indice: number) {
    const destino = (indice + eventos.length) % eventos.length;
    setAtual(destino);
    if (trilho.current) trilho.current.scrollLeft = posicoes()[destino]!;
  }

  /** Quem arrasta com o dedo também muda o destaque atual. */
  function aoRolar() {
    clearTimeout(espera.current);
    espera.current = setTimeout(() => {
      const x = trilho.current?.scrollLeft ?? 0;
      const distancias = posicoes().map((p) => Math.abs(p - x));
      if (distancias.length) setAtual(distancias.indexOf(Math.min(...distancias)));
    }, PAROU);
  }

  const varios = eventos.length > 1;
  return (
    <section className={`${estilo.carrossel} ${tocando ? '' : estilo.pausado}`} aria-roledescription="carrossel"
      aria-label="Eventos em destaque">
      <div ref={trilho} className={`${estilo.trilho} ${varios ? estilo.varios : ''}`} onScroll={aoRolar}>
        {eventos.map((e) => (
          <article key={e.slug} className={estilo.slide}>
            <Capa evento={e} />
            <div className={estilo.legenda}>
              <DataEvento inicio={e.inicio} zona={zona} />
              <div>
                <h2><LinkEvento evento={e} /></h2>
                <p>{horario(e.inicio, e.fim, zona)}, {e.local.nome}, {e.local.bairro}</p>
              </div>
              <strong className={estilo.preco}>{preco(e)}</strong>
            </div>
          </article>
        ))}
      </div>
      {varios && (
        <div className={estilo.controles}>
          <BotaoRedondo icone={tocando ? 'pausar' : 'tocar'} className={estilo.pausa}
            rotulo={tocando ? 'Pausar destaques' : 'Continuar destaques'} onClick={() => setTocando(!tocando)} />
          <div className={estilo.barras}>
            {eventos.map((e, i) => (
              <button key={e.slug} type="button" aria-label={`Ir para ${e.titulo}`}
                aria-current={i === atual ? 'true' : undefined} onClick={() => ir(i)}>
                <i className={i < atual ? estilo.vista : ''} onAnimationEnd={() => ir(atual + 1)} />
              </button>
            ))}
          </div>
          <BotaoRedondo icone="voltar" rotulo="Destaque anterior" className={estilo.seta} onClick={() => ir(atual - 1)} />
          <BotaoRedondo icone="avancar" rotulo="Próximo destaque" className={estilo.seta} onClick={() => ir(atual + 1)} />
        </div>
      )}
    </section>
  );
}

export function CarrosselEsqueleto() {
  return <div className={estilo.esqueleto} aria-hidden="true" />;
}
