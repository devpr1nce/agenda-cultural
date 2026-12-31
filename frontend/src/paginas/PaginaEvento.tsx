import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { ErroApi } from '../api/cliente';
import { consultas } from '../api/consultas';
import { Aviso } from '../componentes/Aviso';
import { Capa } from '../componentes/CardEvento';
import { Falha } from '../componentes/Falha';
import { dataCompleta, dataSimples, preco } from '../util/formatos';
import { NaoEncontrada } from './NaoEncontrada';
import estilo from './PaginaEvento.module.css';

export function PaginaEvento({ slug }: { slug: string }) {
  const site = useQuery(consultas.site);
  const busca = useQuery(consultas.evento(slug));

  if (busca.error instanceof ErroApi && busca.error.status === 404) return <NaoEncontrada />;
  const falhou = [busca, site].find((q) => q.isError && !q.data);
  if (falhou?.error) return <main><Falha erro={falhou.error} aoTentar={falhou.refetch} /></main>;
  if (!busca.data || !site.data) return <main aria-busy="true"><div className={estilo.esqueleto} /></main>;

  const evento = busca.data;
  const { zona } = site.data;
  return (
    <main>
      <title>{`${evento.titulo} · Agenda Cultural`}</title>
      <p className={estilo.voltar}><Link to="/eventos">Ver a agenda</Link></p>
      {evento.status === 'CANCELADO' && <Aviso tom="erro">Este evento foi cancelado.</Aviso>}
      {evento.status === 'ENCERRADO' && <Aviso>Este evento já aconteceu.</Aviso>}
      {evento.remarcadoDe && (
        <Aviso><span><strong>Remarcado.</strong> A data original era {dataCompleta(evento.remarcadoDe, zona)}.</span></Aviso>
      )}

      <div className={estilo.evento}>
        <Capa evento={evento} />
        <div>
          <h1>{evento.titulo}</h1>
          <dl>
            <dt>Quando</dt>
            <dd>{dataCompleta(evento.inicio, zona)}<br />até {dataCompleta(evento.fim, zona)}</dd>
            {evento.repeticao && (
              <><dt>Repete</dt><dd>{evento.repeticao.descricao}, até {dataSimples(evento.repeticao.ate)}</dd></>
            )}
            <dt>Onde</dt>
            <dd>
              <Link to={`/locais/${evento.local.slug}`}>{evento.local.nome}</Link><br />
              {evento.local.endereco}, {evento.local.bairro}
            </dd>
            <dt>Entrada</dt>
            <dd>{preco(evento)}</dd>
            <dt>Classificação</dt>
            <dd>{evento.classificacao}</dd>
          </dl>
        </div>
      </div>
      {evento.descricao && <p className={estilo.descricao}>{evento.descricao}</p>}
    </main>
  );
}
