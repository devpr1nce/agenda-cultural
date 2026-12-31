import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router';
import { consultas } from '../api/consultas';
import { Campo } from '../componentes/Campo';
import { Falha } from '../componentes/Falha';
import { lerFiltros } from '../util/filtros';
import estilo from './Locais.module.css';

export function Locais() {
  const [params, setParams] = useSearchParams();
  const { bairroId = '' } = lerFiltros(params.toString());
  const bairros = useQuery(consultas.bairros);
  const locais = useQuery({ ...consultas.locais(bairroId), placeholderData: keepPreviousData });
  return (
    <main>
      <title>Locais · Agenda Cultural</title>
      <div className={estilo.topo}>
        <h1>Locais</h1>
        <Campo rotulo="Bairro">
          {(campo) => (
            <select {...campo} value={bairroId}
              onChange={(e) => setParams(e.target.value ? { bairroId: e.target.value } : {}, { preventScrollReset: true })}>
              <option value="">Todos os bairros</option>
              {bairros.data?.map((b) => <option key={b.id} value={b.id}>{b.nome}</option>)}
            </select>
          )}
        </Campo>
      </div>
      {locais.isError && <Falha erro={locais.error} aoTentar={locais.refetch} />}
      {locais.isPending && <ul className={estilo.lista} aria-hidden="true">{[1, 2, 3, 4, 5, 6].map((n) => <li key={n} className={estilo.esqueleto} />)}</ul>}
      {locais.data && (
        <>
          <p role="status" className={estilo.total}>
            {locais.data.length === 0 ? 'Nenhum local neste bairro' : locais.data.length === 1 ? '1 local' : `${locais.data.length} locais`}
          </p>
          <ul className={estilo.lista}>
            {locais.data.map((l) => (
              <li key={l.slug}>
                <span>{l.bairro}</span>
                <h2><Link to={`/locais/${l.slug}`}>{l.nome}</Link></h2>
                {l.descricao && <p>{l.descricao}</p>}
              </li>
            ))}
          </ul>
        </>
      )}
    </main>
  );
}
