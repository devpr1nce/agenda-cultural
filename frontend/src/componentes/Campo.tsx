import { useId, type ReactNode } from 'react';
import estilo from './Campo.module.css';

/** O que o campo precisa receber para ficar ligado ao rótulo, à dica e ao erro. */
interface Ligacoes {
  id: string;
  className: string | undefined;
  'aria-invalid': true | undefined;
  'aria-describedby': string | undefined;
}

interface CampoProps {
  rotulo: string;
  dica?: string;
  erro?: string;
  /** Ex.: {(campo) => <input {...campo} name="nome" />}. Serve também para select e textarea. */
  children: (campo: Ligacoes) => ReactNode;
}

export function Campo({ rotulo, dica, erro, children }: CampoProps) {
  const id = useId();
  const descricoes = [dica && `${id}-dica`, erro && `${id}-erro`].filter(Boolean).join(' ');
  return (
    <div className={estilo.campo}>
      <label htmlFor={id}>{rotulo}</label>
      {dica && <p id={`${id}-dica`} className={estilo.dica}>{dica}</p>}
      {children({
        id,
        className: estilo.entrada,
        'aria-invalid': erro ? true : undefined,
        'aria-describedby': descricoes || undefined,
      })}
      {erro && <p id={`${id}-erro`} className={estilo.erro}>{erro}</p>}
    </div>
  );
}
