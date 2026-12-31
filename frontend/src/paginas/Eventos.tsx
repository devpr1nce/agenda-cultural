import { useLocation, useParams } from 'react-router';
import type { EstadoDosDetalhes } from '../componentes/LinkEvento';
import { DetalhesRapidos } from './DetalhesRapidos';
import { Inicio } from './Inicio';
import { PaginaEvento } from './PaginaEvento';

/**
 * /eventos e /eventos/algum-evento. Clicar em um evento da agenda deixa um estado no histórico, e ele abre em uma
 * janela por cima dela. Pelo link direto não há estado, e aparece a página completa.
 */
export function Eventos() {
  const { slug } = useParams();
  const local = useLocation();
  const estado = local.state as EstadoDosDetalhes | null;
  if (slug && !estado) return <PaginaEvento slug={slug} />;
  return (
    <>
      <Inicio endereco={slug && estado ? estado.fundo : local.search} />
      {slug && estado && <DetalhesRapidos slug={slug} resumo={estado.evento} />}
    </>
  );
}
