import { useLayoutEffect, useRef, type ReactNode } from 'react';
import { BotaoRedondo } from './BotaoRedondo';
import estilo from './Janela.module.css';

interface JanelaProps {
  aberta: boolean;
  aoFechar: () => void;
  /** id do título dentro da janela, lido quando ela abre. */
  titulo: string;
  /** Para conteúdo com imagem ao lado do texto. */
  larga?: boolean;
  children: ReactNode;
}

/**
 * Modal sobre o <dialog> do navegador: ele já prende o foco, fecha com Esc
 * e devolve o foco a quem abriu. Clicar fora também fecha.
 * Todo fechamento passa pelo close() do <dialog>, e aoFechar é chamado uma vez só.
 */
export function Janela({ aberta, aoFechar, titulo, larga, children }: JanelaProps) {
  const ref = useRef<HTMLDialogElement>(null);

  // Layout effect: ao sair da página (botão voltar), fecha antes de o elemento sumir. Só assim o foco é devolvido.
  useLayoutEffect(() => {
    const janela = ref.current;
    if (!aberta || !janela) return;
    janela.showModal();
    return () => janela.close();
  }, [aberta]);

  return (
    <dialog ref={ref} className={`${estilo.janela} ${larga ? estilo.larga : ''}`} aria-labelledby={titulo}
      onClose={() => ref.current?.open === false && aoFechar()}
      onClick={(e) => e.target === e.currentTarget && e.currentTarget.close()}>
      {/* O conteúdo cobre a janela inteira: um clique que chega ao <dialog> veio de fora. */}
      {aberta && <div className={estilo.conteudo}>{children}</div>}
    </dialog>
  );
}

/** Fecha a janela em que está. */
export function BotaoFechar() {
  return (
    <BotaoRedondo icone="fechar" rotulo="Fechar" className={estilo.fechar}
      onClick={(e) => e.currentTarget.closest('dialog')?.close()} />
  );
}
