import { useCallback, useId, useRef, useSyncExternalStore } from 'react';
import { Link } from 'react-router';
import type { Fileira as Dados } from '../api/tipos';
import { BotaoRedondo } from './BotaoRedondo';
import { CardEsqueleto, CardEvento } from './CardEvento';
import estilo from './Fileira.module.css';

function aoRedimensionar(avisar: () => void) {
  addEventListener('resize', avisar);
  return () => removeEventListener('resize', avisar);
}

/** Content rail: corre para o lado com o dedo, com a roda do mouse ou com as setas. */
export function Fileira({ fileira, verTodos, zona }: { fileira: Dados; verTodos: string; zona: string }) {
  const trilho = useRef<HTMLUListElement>(null);
  const id = useId();
  // Se tudo cabe na tela, não há para onde correr, e as setas somem.
  const cabe = useSyncExternalStore(aoRedimensionar, useCallback(() => {
    const lista = trilho.current;
    return !lista || lista.scrollWidth <= lista.clientWidth;
  }, []));
  const correr = (sentido: 1 | -1) => {
    if (trilho.current) trilho.current.scrollLeft += sentido * trilho.current.clientWidth * 0.8;
  };
  return (
    <section className={estilo.fileira} aria-labelledby={id}>
      <div className={estilo.topo}>
        <h2 id={id}>{fileira.titulo}</h2>
        <Link to={verTodos} aria-label={`Ver todos: ${fileira.titulo}`}>Ver todos</Link>
        {!cabe && <div className={estilo.setas}>
          <BotaoRedondo icone="voltar" rotulo={`${fileira.titulo}: voltar`} onClick={() => correr(-1)} />
          <BotaoRedondo icone="avancar" rotulo={`${fileira.titulo}: avançar`} onClick={() => correr(1)} />
        </div>}
      </div>
      <ul ref={trilho} className={estilo.trilho}>
        {fileira.eventos.map((e) => <li key={e.slug}><CardEvento evento={e} zona={zona} /></li>)}
      </ul>
    </section>
  );
}

export function FileiraEsqueleto() {
  return (
    <div className={`${estilo.fileira} ${estilo.trilho}`} aria-hidden="true">
      {[1, 2, 3, 4, 5].map((n) => <div key={n} className={estilo.item}><CardEsqueleto /></div>)}
    </div>
  );
}
