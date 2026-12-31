import { useId } from 'react';
import { Botao } from './Botao';
import estilo from './Confirmacao.module.css';
import { Janela } from './Janela';

interface ConfirmacaoProps {
  aberta: boolean;
  titulo: string;
  /** O que vai acontecer, e se dá para desfazer. */
  consequencia: string;
  /** O verbo da ação, igual ao do botão que abriu: "Cancelar evento". */
  acao: string;
  ocupado?: boolean;
  aoConfirmar: () => void;
  aoFechar: () => void;
}

export function Confirmacao({ aberta, titulo, consequencia, acao, ocupado, aoConfirmar, aoFechar }: ConfirmacaoProps) {
  const id = useId();
  return (
    <Janela aberta={aberta} aoFechar={aoFechar} titulo={id}>
      <h2 id={id} className={estilo.titulo}>{titulo}</h2>
      <p>{consequencia}</p>
      <div className={estilo.acoes}>
        {/* Primeiro na ordem: recebe o foco, e um Enter distraído não confirma. */}
        <Botao variante="secundario" onClick={aoFechar}>Voltar</Botao>
        <Botao variante="perigo" ocupado={ocupado} onClick={aoConfirmar}>{acao}</Botao>
      </div>
    </Janela>
  );
}
