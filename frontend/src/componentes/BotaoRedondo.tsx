import type { ComponentProps } from 'react';
import estilo from './BotaoRedondo.module.css';
import { Icone } from './Icone';

interface BotaoRedondoProps extends ComponentProps<'button'> {
  icone: ComponentProps<typeof Icone>['nome'];
  /** O que o botão faz: ele só tem desenho, e este é o nome dele para o leitor de tela. */
  rotulo: string;
}

export function BotaoRedondo({ icone, rotulo, className = '', ...resto }: BotaoRedondoProps) {
  return (
    <button {...resto} type="button" aria-label={rotulo} className={`${estilo.botao} ${className}`}>
      <Icone nome={icone} />
    </button>
  );
}
