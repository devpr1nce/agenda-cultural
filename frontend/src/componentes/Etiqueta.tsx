import type { ReactNode } from 'react';
import estilo from './Etiqueta.module.css';

export type Tom = 'neutro' | 'sucesso' | 'erro';

export function Etiqueta({ tom = 'neutro', children }: { tom?: Tom; children: ReactNode }) {
  return <span className={`${estilo.etiqueta} ${estilo[tom]}`}>{children}</span>;
}
