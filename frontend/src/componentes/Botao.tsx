import type { ComponentProps } from 'react';
import { Link } from 'react-router';
import estilo from './Botao.module.css';

type Variante = 'primario' | 'secundario' | 'perigo' | 'texto';

interface BotaoProps extends ComponentProps<'button'> {
  variante?: Variante;
  /** Trava o botão enquanto a ação acontece, para um clique duplo não enviar duas vezes. */
  ocupado?: boolean;
}

export function Botao({ variante = 'primario', ocupado = false, disabled, type = 'button', ...resto }: BotaoProps) {
  return (
    <button {...resto} type={type} disabled={disabled || ocupado} aria-busy={ocupado || undefined}
      className={`${estilo.botao} ${estilo[variante]}`} />
  );
}

/** Mesma aparência, para quando o clique leva a outra página. */
export function BotaoLink({ variante = 'primario', ...resto }: ComponentProps<typeof Link> & { variante?: Variante }) {
  return <Link {...resto} className={`${estilo.botao} ${estilo[variante]}`} />;
}
