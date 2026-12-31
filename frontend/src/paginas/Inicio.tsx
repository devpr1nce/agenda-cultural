import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useRef, type ReactNode } from 'react';
import { Link, Outlet, useLocation, useNavigate, useParams } from 'react-router';
import { consultas } from '../api/consultas';
import type { Vitrine } from '../api/tipos';
import { Aviso } from '../componentes/Aviso';
import { BarraDeFiltros } from '../componentes/BarraDeFiltros';
import { Botao } from '../componentes/Botao';
import { CardEsqueleto, CardEvento } from '../componentes/CardEvento';
import { Carrossel, CarrosselEsqueleto } from '../componentes/Carrossel';
import { Fileira, FileiraEsqueleto } from '../componentes/Fileira';
import type { EstadoDosDetalhes } from '../componentes/LinkEvento';
import { escreverFiltros, filtrosDaFileira, lerFiltros, lerPagina, linkDaAgenda, type Filtros } from '../util/filtros';
import estilo from './Inicio.module.css';

/** Sem filtro, mostra as fileiras. Com qualquer filtro no endereço, a grade de resultados. */
export function Inicio() {
  const local = useLocation();
  const { slug } = useParams();
  const navegar = useNavigate();
  const site = useQuery(consultas.site);
  const vitrine = useQuery(consultas.vitrine);

  // Com a janela de detalhes aberta, o endereço é o do evento. Os filtros da agenda atrás dela vêm no estado.
  const endereco = slug ? ((local.state as EstadoDosDetalhes | null)?.fundo ?? '') : local.search;
  const filtros = lerFiltros(endereco);

  function mudar(mudanca: Filtros, digitando = false) {
    // Ao digitar, só a primeira letra cria uma parada no botão voltar.
    const continuando = digitando && Object.keys(mudanca).some((campo) => campo in filtros);
    navegar(linkDaAgenda({ ...filtros, ...mudanca }), { replace: continuando });
  }

  let conteudo: ReactNode;
  if (site.isError) {
    conteudo = <Falha erro={site.error} aoTentar={site.refetch} />;
  } else if (Object.keys(filtros).length > 0 || vitrine.data?.fileiras.length === 0) {
    conteudo = <Resultados filtros={filtros} pagina={lerPagina(endereco)} zona={site.data?.zona} />;
  } else if (vitrine.isError) {
    conteudo = <Falha erro={vitrine.error} aoTentar={vitrine.refetch} />;
  } else {
    conteudo = <Fileiras vitrine={vitrine.data} zona={site.data?.zona} />;
  }

  return (
    <>
      <title>Agenda Cultural</title>
      <section className={estilo.abertura}>
        <div className={estilo.texto}>
          <h1>O que fazer {site.data?.onde}</h1>
          <BarraDeFiltros filtros={filtros} aoMudar={mudar} />
        </div>
        <Destaques vitrine={vitrine.data} zona={site.data?.zona} falhou={site.isError || vitrine.isError} />
      </section>
      <main className={estilo.pagina}>
        {new URLSearchParams(endereco).has('saiu') &&
          <div className={estilo.miolo}><Aviso tom="sucesso">Você saiu da sua conta.</Aviso></div>}
        {conteudo}
      </main>
      <Outlet />
    </>
  );
}

/** Zona e vitrine ficam undefined enquanto carregam. */
function Destaques({ vitrine, zona, falhou }: { vitrine?: Vitrine; zona?: string; falhou: boolean }) {
  if (vitrine?.destaques.length && zona) return <Carrossel eventos={vitrine.destaques} zona={zona} />;
  if (falhou || vitrine?.destaques.length === 0) return <img src="/img/abertura.svg" alt="" className={estilo.cena} />;
  return <CarrosselEsqueleto />;
}

function Fileiras({ vitrine, zona }: { vitrine?: Vitrine; zona?: string }) {
  if (!vitrine || !zona) return <><FileiraEsqueleto /><FileiraEsqueleto /></>;
  return (
    <>
      {vitrine.fileiras.map((f) =>
        <Fileira key={f.titulo} fileira={f} zona={zona} verTodos={linkDaAgenda(filtrosDaFileira(f.filtro))} />)}
      <p className={estilo.miolo}><Link to={linkDaAgenda({ periodo: 'PROXIMOS' })}>Ver a agenda completa</Link></p>
    </>
  );
}

function Resultados({ filtros, pagina, zona }: { filtros: Filtros; pagina: number; zona?: string }) {
  // Mantém os resultados anteriores na tela até os novos chegarem.
  const busca = useQuery({ ...consultas.eventos(escreverFiltros(filtros, pagina)), placeholderData: keepPreviousData });
  const total = useRef<HTMLParagraphElement>(null);
  const comFiltro = Object.keys(filtros).length > 0;
  const { data } = busca;

  if (busca.isError) return <Falha erro={busca.error} aoTentar={busca.refetch} />;
  if (!data || !zona) {
    return <div className={`${estilo.miolo} ${estilo.grade}`}>{[1, 2, 3, 4].map((n) => <CardEsqueleto key={n} />)}</div>;
  }
  return (
    <section className={estilo.miolo} aria-label="Resultados" aria-busy={busca.isPlaceholderData}>
      <div className={estilo.topo}>
        <p ref={total} tabIndex={-1} role="status">{data.totalItens === 1 ? '1 evento' : `${data.totalItens} eventos`}</p>
        {comFiltro && <Link to="/eventos">Limpar filtros</Link>}
      </div>
      {data.totalItens === 0 && (comFiltro
        ? <><h2>Nada por aqui com esses filtros</h2><p>Tente outro período ou <Link to="/eventos">volte ao início</Link>.</p></>
        : <h2>Ainda não há eventos na agenda</h2>)}
      <div className={estilo.grade}>
        {data.itens.map((e) => <CardEvento key={e.slug} evento={e} zona={zona} />)}
      </div>
      {data.totalPaginas > 1 && (
        // Focar o total leva a tela, e o leitor de tela, de volta ao começo da lista.
        <nav className={estilo.paginas} aria-label="Páginas" onClick={(e) => (e.target as HTMLElement).closest('a') && total.current?.focus()}>
          {pagina > 0 && <Link to={linkDaAgenda(filtros, pagina - 1)}>Anterior</Link>}
          <span>Página {data.pagina + 1} de {data.totalPaginas}</span>
          {pagina + 1 < data.totalPaginas && <Link to={linkDaAgenda(filtros, pagina + 1)}>Próxima</Link>}
        </nav>
      )}
    </section>
  );
}

function Falha({ erro, aoTentar }: { erro: Error; aoTentar: () => unknown }) {
  return (
    <div className={estilo.miolo}>
      <Aviso tom="erro">{erro.message} <Botao variante="texto" onClick={() => void aoTentar()}>Tentar de novo</Botao></Aviso>
    </div>
  );
}
