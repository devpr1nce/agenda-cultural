import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../api/cliente';
import { consultas } from '../../api/consultas';
import type { LocalDoOrganizador } from '../../api/tipos';
import { Aviso } from '../../componentes/Aviso';
import { Botao, BotaoLink } from '../../componentes/Botao';
import { Confirmacao } from '../../componentes/Confirmacao';
import { Etiqueta } from '../../componentes/Etiqueta';
import { Falha } from '../../componentes/Falha';
import { Tabela } from '../../componentes/Tabela';
import { useToast } from '../../componentes/Toast';
import estilo from './Organizador.module.css';

export function MeusLocais() {
  const cache = useQueryClient();
  const avisar = useToast();
  const locais = useQuery(consultas.meusLocais);
  const [aDesativar, setADesativar] = useState<LocalDoOrganizador | null>(null);
  const mudanca = useMutation({
    mutationFn: ({ id, ativo }: LocalDoOrganizador) => (ativo ? api.desativarLocal(id) : api.ativarLocal(id)),
    onSuccess: async (_, { ativo }) => {
      avisar(ativo ? 'Local desativado' : 'Local reativado');
      // O local e os eventos dele somem ou voltam também nas páginas públicas.
      await cache.invalidateQueries();
    },
    onSettled: () => setADesativar(null),
  });

  return (
    <main>
      <title>Meus locais · Agenda Cultural</title>
      <div className={estilo.topo}>
        <h1>Meus locais</h1>
        <BotaoLink to="/organizador/locais/novo">Novo local</BotaoLink>
      </div>
      {mudanca.error && <div className={estilo.aviso}><Aviso tom="erro">{mudanca.error.message}</Aviso></div>}
      {locais.isPending && <div aria-busy="true" className={estilo.esqueleto} />}
      {locais.isError && !locais.data && <Falha erro={locais.error} aoTentar={locais.refetch} />}
      {locais.data?.length === 0 && <p>Você ainda não tem locais. Cadastre o primeiro para poder criar eventos nele.</p>}
      {locais.data && locais.data.length > 0 && (
        <Tabela rotulo="Meus locais" itens={locais.data} chave={(l) => l.id}
          colunas={[
            { titulo: 'Nome', celula: (l) => l.nome },
            { titulo: 'Bairro', celula: (l) => l.bairro },
            { titulo: 'Situação', celula: (l) => (l.ativo ? <Etiqueta tom="sucesso">Ativo</Etiqueta> : <Etiqueta tom="erro">Desativado</Etiqueta>) },
          ]}
          acoes={(l) => (
            <>
              <BotaoLink variante="texto" to={`/organizador/locais/${l.id}/editar`} aria-label={`Editar ${l.nome}`}>Editar</BotaoLink>
              {l.ativo && <BotaoLink variante="texto" to={`/locais/${l.slug}`} aria-label={`Ver ${l.nome}`}>Ver</BotaoLink>}
              <Botao variante="texto" disabled={mudanca.isPending} aria-label={`${l.ativo ? 'Desativar' : 'Reativar'} ${l.nome}`}
                onClick={() => (l.ativo ? setADesativar(l) : mudanca.mutate(l))}>
                {l.ativo ? 'Desativar' : 'Reativar'}
              </Botao>
            </>
          )} />
      )}
      <Confirmacao aberta={aDesativar !== null} titulo={`Desativar ${aDesativar?.nome ?? ''}?`}
        consequencia="O local e os eventos dele saem da agenda. Você pode reativar quando quiser."
        acao="Desativar local" ocupado={mudanca.isPending}
        aoConfirmar={() => aDesativar && mudanca.mutate(aDesativar)} aoFechar={() => setADesativar(null)} />
    </main>
  );
}
