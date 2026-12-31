import { useEffect, useRef, type ReactNode } from 'react';
import estilo from './Janela.module.css';

interface JanelaProps {
  aberta: boolean;
  aoFechar: () => void;
  /** id do título dentro da janela, lido quando ela abre. */
  titulo: string;
  children: ReactNode;
}

/**
 * Modal sobre o <dialog> do navegador: ele já prende o foco, fecha com Esc
 * e devolve o foco a quem abriu. Clicar fora também fecha.
 */
export function Janela({ aberta, aoFechar, titulo, children }: JanelaProps) {
  const ref = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const janela = ref.current;
    if (aberta && !janela?.open) janela?.showModal();
    if (!aberta && janela?.open) janela.close();
  }, [aberta]);

  return (
    <dialog ref={ref} className={estilo.janela} aria-labelledby={titulo} onClose={aoFechar}
      onClick={(e) => e.target === e.currentTarget && aoFechar()}>
      {/* O conteúdo cobre a janela inteira: um clique que chega ao <dialog> veio de fora. */}
      {aberta && <div className={estilo.conteudo}>{children}</div>}
    </dialog>
  );
}
