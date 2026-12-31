import { Aviso } from './Aviso';
import { Botao } from './Botao';

/** Algo não carregou: diz o motivo e deixa tentar de novo. */
export function Falha({ erro, aoTentar }: { erro: Error; aoTentar: () => unknown }) {
  return (
    <Aviso tom="erro">{erro.message} <Botao variante="texto" onClick={() => void aoTentar()}>Tentar de novo</Botao></Aviso>
  );
}
