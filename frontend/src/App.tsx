import { QueryClientProvider, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { createBrowserRouter, Navigate, Outlet, type RouteObject } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { api, ErroApi } from './api/cliente';
import { consultas, criarConsultas } from './api/consultas';
import { Cabecalho } from './componentes/Cabecalho';
import { Rodape } from './componentes/Rodape';
import { ToastProvider, useToast } from './componentes/Toast';
import { DetalhesRapidos } from './paginas/DetalhesRapidos';
import { Inicio } from './paginas/Inicio';
import { NaoEncontrada } from './paginas/NaoEncontrada';

function Moldura() {
  const sessao = useQuery(consultas.sessao);
  const cache = useQueryClient();
  const avisar = useToast();

  async function sair() {
    try {
      await api.sair();
      cache.setQueryData(consultas.sessao.queryKey, null);
      avisar('Você saiu da sua conta');
    } catch (erro) {
      avisar(erro instanceof ErroApi ? erro.message : 'Não foi possível sair. Tente de novo');
    }
  }

  return (
    <>
      {/* Se não der para saber quem é, mostra o menu de visitante. */}
      <Cabecalho usuario={sessao.isError ? null : sessao.data} aoSair={sair} />
      <Outlet />
      <Rodape />
    </>
  );
}

// import.meta.env.DEV vira false no build, e a página de referência nem entra no pacote de produção.
const soEmDesenvolvimento: RouteObject[] = import.meta.env.DEV
  ? [{ path: '/referencia', lazy: async () => ({ Component: (await import('./paginas/Referencia')).default }) }]
  : [];

export const rotas: RouteObject[] = [
  // Sem HydrateFallback, o React Router avisa no console enquanto uma página carregada à parte não chega.
  { Component: Moldura, HydrateFallback: () => null, children: [
    { path: '/', element: <Navigate to="/eventos" replace /> },
    // Os detalhes abrem por cima da agenda. Quem abre o endereço direto recebe a página completa, do servidor.
    { path: '/eventos', Component: Inicio, children: [{ path: ':slug', Component: DetalhesRapidos }] },
    ...soEmDesenvolvimento,
    { path: '*', Component: NaoEncontrada },
  ] },
];

export function App() {
  const [cliente] = useState(criarConsultas);
  const [roteador] = useState(() => createBrowserRouter(rotas));
  return (
    <QueryClientProvider client={cliente}>
      <ToastProvider>
        <RouterProvider router={roteador} />
      </ToastProvider>
    </QueryClientProvider>
  );
}
