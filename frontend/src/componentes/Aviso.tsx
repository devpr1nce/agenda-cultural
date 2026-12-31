import type { ReactNode } from 'react';
import estilo from './Aviso.module.css';
import type { Tom } from './Etiqueta';

/** Mensagem que fica na página. O leitor de tela lê um erro na hora, e os outros quando puder. */
export function Aviso({ tom = 'neutro', children }: { tom?: Tom; children: ReactNode }) {
  return <div role={tom === 'erro' ? 'alert' : 'status'} className={`${estilo.aviso} ${estilo[tom]}`}>{children}</div>;
}
