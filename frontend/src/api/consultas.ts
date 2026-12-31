import { QueryClient } from '@tanstack/react-query';
import { ErroApi } from './cliente';

/** Repetir só ajuda em falha passageira. Um 404 ou um dado inválido dariam o mesmo resultado. */
export function valeRepetir(tentativas: number, erro: Error): boolean {
  const passageiro = !(erro instanceof ErroApi) || erro.status === 0 || erro.status >= 500;
  return passageiro && tentativas < 2;
}

export const criarConsultas = () =>
  new QueryClient({ defaultOptions: { queries: { retry: valeRepetir, staleTime: 60_000 } } });
