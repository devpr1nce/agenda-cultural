import { useMutation } from '@tanstack/react-query';
import { useEffect, useRef, type ReactNode } from 'react';
import { ErroApi } from '../api/cliente';
import { Aviso } from './Aviso';
import { Botao } from './Botao';
import estilo from './Formulario.module.css';

/** O texto de um campo pelo nome dele. */
type Valores = (campo: string) => string;

/** Aceita vírgula ou ponto. Vazio vira nulo, e um texto que não é número é recusado aqui, antes de enviar. */
export function numeroOpcional(valor: Valores, campo: string): number | null {
  const texto = valor(campo).trim();
  if (!texto) return null;
  const numero = Number(texto.replace(',', '.'));
  if (!Number.isFinite(numero)) throw new ErroApi(400, 'Dados inválidos', [{ campo, mensagem: 'Use só números' }]);
  return numero;
}

interface FormularioProps {
  botao: string;
  aoEnviar: (valores: Valores) => Promise<unknown>;
  /** Campo a que se refere uma regra de negócio recusada (409), como o e-mail que já tem conta. */
  campoDoConflito?: string;
  /** Ao lado do botão de enviar, como um link para voltar. */
  extra?: ReactNode;
  /** Recebe o erro de cada campo pelo nome: {(erros) => <Campo rotulo="Nome" erro={erros.nome}>…}. */
  children: (erros: Record<string, string>) => ReactNode;
}

/** Quem confere os dados é o servidor. O erro de cada campo aparece ao lado dele, e os outros, no topo. */
export function Formulario({ botao, aoEnviar, campoDoConflito, extra, children }: FormularioProps) {
  const form = useRef<HTMLFormElement>(null);
  const envio = useMutation({
    mutationFn: async (dados: FormData) => aoEnviar((campo) => String(dados.get(campo) ?? '')),
  });
  const erros = porCampo(envio.error, campoDoConflito);
  const geral = envio.error && Object.keys(erros).length === 0 ? envio.error.message : null;

  // Leva ao primeiro campo recusado. Sem isso, no celular o erro pode ficar fora da tela.
  useEffect(() => {
    if (envio.error) form.current?.querySelector<HTMLElement>('[aria-invalid]')?.focus();
  }, [envio.error]);

  return (
    <form ref={form} noValidate className={estilo.formulario}
      onSubmit={(e) => {
        e.preventDefault();
        envio.mutate(new FormData(e.currentTarget));
      }}>
      {geral && <Aviso tom="erro">{geral}</Aviso>}
      {children(erros)}
      <div className={estilo.acoes}><Botao type="submit" ocupado={envio.isPending}>{botao}</Botao>{extra}</div>
    </form>
  );
}

function porCampo(erro: Error | null, campoDoConflito?: string): Record<string, string> {
  if (!(erro instanceof ErroApi)) return {};
  if (erro.status === 409 && campoDoConflito) return { [campoDoConflito]: erro.message };
  return Object.fromEntries(erro.campos.map((c) => [c.campo, c.mensagem]));
}
