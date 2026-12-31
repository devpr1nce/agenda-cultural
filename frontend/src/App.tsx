import { QueryClientProvider } from '@tanstack/react-query';
import { useState } from 'react';
import { createBrowserRouter, Outlet, type RouteObject } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { criarConsultas } from './api/consultas';
import { Cabecalho } from './componentes/Cabecalho';
import { Rodape } from './componentes/Rodape';
import { ToastProvider } from './componentes/Toast';
import { NaoEncontrada } from './paginas/NaoEncontrada';

function Moldura() {
  return (
    <>
      <Cabecalho usuario={null} />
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
  { Component: Moldura, HydrateFallback: () => null, children: [...soEmDesenvolvimento, { path: '*', Component: NaoEncontrada }] },
];

export function App() {
  const [consultas] = useState(criarConsultas);
  const [roteador] = useState(() => createBrowserRouter(rotas));
  return (
    <QueryClientProvider client={consultas}>
      <ToastProvider>
        <RouterProvider router={roteador} />
      </ToastProvider>
    </QueryClientProvider>
  );
}
