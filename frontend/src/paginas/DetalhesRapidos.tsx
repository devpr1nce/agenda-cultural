import { useQuery } from '@tanstack/react-query';
import { useId } from 'react';
import { useNavigate } from 'react-router';
import { consultas } from '../api/consultas';
import type { EventoResumo } from '../api/tipos';
import { Aviso } from '../componentes/Aviso';
import { BotaoLink } from '../componentes/Botao';
import { Capa, DataEvento } from '../componentes/CardEvento';
import { BotaoFechar, Janela } from '../componentes/Janela';
import { horario, preco } from '../util/formatos';
import estilo from './DetalhesRapidos.module.css';

/** Quick view: o evento em uma janela sobre a agenda. Abre com o que o card já sabe e completa com a API. */
export function DetalhesRapidos({ slug, resumo }: { slug: string; resumo: EventoResumo }) {
  const navegar = useNavigate();
  const site = useQuery(consultas.site);
  const detalhe = useQuery(consultas.evento(slug));
  const id = useId();

  const evento = detalhe.data ?? resumo;
  const zona = site.data?.zona;

  return (
    // Quem abriu foi um clique na agenda, então fechar é voltar. Sem isso, o botão voltar reabriria a janela.
    <Janela aberta aoFechar={() => void navegar(-1)} titulo={id} larga>
      <BotaoFechar />
      {zona ? (
        <div className={estilo.detalhes}>
          <title>{`${evento.titulo} · Agenda Cultural`}</title>
          <Capa evento={evento} />
          <div className={estilo.texto}>
            <h2 id={id}>{evento.titulo}</h2>
            <div className={estilo.quando}>
              <DataEvento inicio={evento.inicio} zona={zona} />
              <div>
                <p><strong>{horario(evento.inicio, evento.fim, zona)}</strong></p>
                <p>{evento.local.nome}, {evento.local.bairro}</p>
                {evento.status !== 'CANCELADO' && <p>{preco(evento)}</p>}
              </div>
            </div>
            {detalhe.isPending && <p className={estilo.fraco}>Carregando descrição…</p>}
            {detalhe.isError && <Aviso tom="erro">{detalhe.error.message}</Aviso>}
            {detalhe.data?.descricao && <p className={estilo.descricao}>{detalhe.data.descricao}</p>}
            {/* O mesmo endereço, sem o estado que faz a janela abrir. */}
            <BotaoLink to={`/eventos/${slug}`} replace>Ver página do evento</BotaoLink>
          </div>
        </div>
      ) : (
        <div className={estilo.texto}>
          <h2 id={id}>{evento.titulo}</h2>
          <p>Carregando…</p>
        </div>
      )}
    </Janela>
  );
}
