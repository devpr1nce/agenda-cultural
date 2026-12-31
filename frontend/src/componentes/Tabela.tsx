import type { ReactNode } from 'react';
import estilo from './Tabela.module.css';

interface Coluna<T> {
  titulo: string;
  celula: (item: T) => ReactNode;
}

interface TabelaProps<T> {
  /** O que a tabela lista, para o leitor de tela. */
  rotulo: string;
  itens: T[];
  chave: (item: T) => string | number;
  /** A primeira coluna é o nome do item, e vira o título do cartão no celular. */
  colunas: [Coluna<T>, ...Coluna<T>[]];
  /** Botões e links de cada linha. */
  acoes: (item: T) => ReactNode;
}

/**
 * Sem largura para as colunas, cada linha vira um cartão, com o nome da coluna ao lado do valor.
 * Os papéis (role) são explícitos porque alguns navegadores os esquecem quando o CSS muda o display da tabela.
 */
export function Tabela<T>({ rotulo, itens, chave, colunas: [principal, ...outras], acoes }: TabelaProps<T>) {
  return (
    <table role="table" aria-label={rotulo} className={estilo.tabela}>
      <thead role="rowgroup">
        <tr role="row">
          {[principal, ...outras].map((c) => <th key={c.titulo} role="columnheader">{c.titulo}</th>)}
          <th role="columnheader">Ações</th>
        </tr>
      </thead>
      <tbody role="rowgroup">
        {itens.map((item) => (
          <tr key={chave(item)} role="row">
            <th role="rowheader" scope="row">{principal.celula(item)}</th>
            {outras.map((c) => <td key={c.titulo} role="cell" data-rotulo={c.titulo}>{c.celula(item)}</td>)}
            <td role="cell"><div className={estilo.acoes}>{acoes(item)}</div></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
