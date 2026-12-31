import { useQuery } from '@tanstack/react-query';
import { useEffect, useLayoutEffect, useRef, type ComponentProps } from 'react';
import { consultas } from '../api/consultas';
import { PERIODOS, type Filtros } from '../util/filtros';
import estilo from './BarraDeFiltros.module.css';

const ESPERA = 300;

interface BarraProps {
  filtros: Filtros;
  /** digitando: a mudança veio de um texto, e cada letra não deve virar uma parada do botão voltar. */
  aoMudar: (mudanca: Filtros, digitando?: boolean) => void;
}

export function BarraDeFiltros({ filtros, aoMudar }: BarraProps) {
  const categorias = useQuery(consultas.categorias);
  const bairros = useQuery(consultas.bairros);
  return (
    <form role="search" className={estilo.barra} onSubmit={(e) => e.preventDefault()}>
      <TextoComEspera type="search" className={estilo.busca} maxLength={100} valor={filtros.q}
        aoParar={(q) => aoMudar({ q }, true)}
        placeholder="Busque por evento ou local" aria-label="Buscar por evento ou local" />

      <div className={estilo.chips} role="group" aria-label="Período e preço">
        {PERIODOS.map((p) => (
          <button key={p.valor} type="button" aria-pressed={filtros.periodo === p.valor}
            onClick={() => aoMudar({ periodo: filtros.periodo === p.valor ? '' : p.valor })}>{p.texto}</button>
        ))}
        <button type="button" aria-pressed={!!filtros.gratuito}
          onClick={() => aoMudar({ gratuito: filtros.gratuito ? '' : 'true' })}>Gratuitos</button>
      </div>

      <div className={estilo.refinar}>
        <select aria-label="Categoria" value={filtros.categoriaId ?? ''} onChange={(e) => aoMudar({ categoriaId: e.target.value })}>
          <option value="">Todas as categorias</option>
          {categorias.data?.map((c) => <option key={c.id} value={c.id}>{c.nome}</option>)}
        </select>
        <select aria-label="Bairro" value={filtros.bairroId ?? ''} onChange={(e) => aoMudar({ bairroId: e.target.value })}>
          <option value="">Todos os bairros</option>
          {bairros.data?.map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
        </select>
        <TextoComEspera type="number" min="0" max="99999999" step="any" valor={filtros.precoMax}
          aoParar={(precoMax) => aoMudar({ precoMax }, true)} placeholder="Preço até (R$)" aria-label="Preço até, em reais" />
      </div>
    </form>
  );
}

interface TextoProps extends ComponentProps<'input'> {
  valor: string | undefined;
  aoParar: (valor: string) => void;
}

/** Live search: avisa 300 ms depois da última tecla, ou na hora com Enter. */
function TextoComEspera({ valor = '', aoParar, ...resto }: TextoProps) {
  const campo = useRef<HTMLInputElement>(null);
  const espera = useRef<ReturnType<typeof setTimeout>>(undefined);
  const enviado = useRef(valor);

  // Durante a espera, outro filtro pode mudar. O aviso precisa usar a versão atual, e não a de quando se digitou.
  const avisar = useRef(aoParar);
  useLayoutEffect(() => {
    avisar.current = aoParar;
  });

  // O valor mudou por fora ("Limpar filtros" ou botão voltar): o campo acompanha.
  useEffect(() => {
    if (valor === enviado.current || !campo.current) return;
    clearTimeout(espera.current);
    enviado.current = valor;
    campo.current.value = valor;
  }, [valor]);

  useEffect(() => () => clearTimeout(espera.current), []);

  function enviar(texto: string) {
    clearTimeout(espera.current);
    if (texto === enviado.current) return;
    enviado.current = texto;
    avisar.current(texto);
  }

  return (
    <input {...resto} ref={campo} defaultValue={valor}
      onChange={(e) => {
        const texto = e.target.value.trim();
        clearTimeout(espera.current);
        espera.current = setTimeout(() => enviar(texto), ESPERA);
      }}
      onKeyDown={(e) => e.key === 'Enter' && enviar(e.currentTarget.value.trim())} />
  );
}
