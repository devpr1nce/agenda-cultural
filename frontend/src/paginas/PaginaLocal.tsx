import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { ErroApi } from '../api/cliente';
import { consultas } from '../api/consultas';
import { CardEvento } from '../componentes/CardEvento';
import { Falha } from '../componentes/Falha';
import { NaoEncontrada } from './NaoEncontrada';
import estilo from './PaginaLocal.module.css';

export function PaginaLocal() {
  const { slug = '' } = useParams();
  const site = useQuery(consultas.site);
  const busca = useQuery(consultas.local(slug));

  if (busca.error instanceof ErroApi && busca.error.status === 404) return <NaoEncontrada />;
  const falhou = [busca, site].find((q) => q.isError && !q.data);
  if (falhou?.error) return <main><Falha erro={falhou.error} aoTentar={falhou.refetch} /></main>;
  if (!busca.data || !site.data) return <main aria-busy="true"><div className={estilo.esqueleto} /></main>;

  const local = busca.data;
  const instagram = local.instagram?.replaceAll('@', '');
  return (
    <main>
      <title>{`${local.nome} · Agenda Cultural`}</title>
      <p className={estilo.voltar}><Link to="/locais">Ver todos os locais</Link></p>
      <h1>{local.nome}</h1>
      <p className={estilo.endereco}>{local.endereco}, {local.bairro}</p>
      {local.descricao && <p className={estilo.descricao}>{local.descricao}</p>}
      {(instagram || local.site || local.telefone) && (
        <ul className={estilo.contatos}>
          {instagram && <li><a href={`https://instagram.com/${encodeURIComponent(instagram)}`} target="_blank" rel="noopener">@{instagram}</a></li>}
          {local.site && <li><a href={local.site} target="_blank" rel="noopener">Site</a></li>}
          {local.telefone && <li><a href={`tel:${local.telefone.replace(/[^\d+]/g, '')}`}>{local.telefone}</a></li>}
        </ul>
      )}
      <h2 className={estilo.proximos}>Próximos eventos</h2>
      {local.eventos.length === 0 && <p>Nenhum evento programado.</p>}
      <div className={estilo.grade}>
        {local.eventos.map((e) => <CardEvento key={e.slug} evento={e} zona={site.data.zona} />)}
      </div>
    </main>
  );
}
