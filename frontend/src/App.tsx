import { QueryClientProvider, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useRef, useState } from 'react';
import { createBrowserRouter, Navigate, Outlet, redirectDocument, ScrollRestoration, useLocation, useNavigate,
  type LoaderFunctionArgs, type RouteObject } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { api, ErroApi } from './api/cliente';
import { consultas, criarConsultas, trocarUsuario } from './api/consultas';
import { Cabecalho } from './componentes/Cabecalho';
import { Rodape } from './componentes/Rodape';
import { ToastProvider, useToast } from './componentes/Toast';
import { CriarConta } from './paginas/CriarConta';
import { Divulgar } from './paginas/Divulgar';
import { Entrar } from './paginas/Entrar';
import { Eventos } from './paginas/Eventos';
import { Locais } from './paginas/Locais';
import { NaoEncontrada } from './paginas/NaoEncontrada';
import { AreaDoOrganizador } from './paginas/organizador/AreaDoOrganizador';
import { EditarLocal } from './paginas/organizador/EditarLocal';
import { MeusLocais } from './paginas/organizador/MeusLocais';
import { PaginaLocal } from './paginas/PaginaLocal';

/**
 * Trocar de página sem recarregar deixaria o teclado e o leitor de tela no link que sumiu.
 * A janela de detalhes cuida do próprio foco, e filtrar não é trocar de página.
 */
function useFocoAoTrocarDePagina() {
  const { pathname, state } = useLocation();
  const conteudo = useRef<HTMLDivElement>(null);
  const pagina = state ? '/eventos' : pathname;
  const anterior = useRef(pagina);
  useEffect(() => {
    if (anterior.current !== pagina) conteudo.current?.focus({ preventScroll: true });
    anterior.current = pagina;
  }, [pagina]);
  return conteudo;
}

function Moldura() {
  const sessao = useQuery(consultas.sessao);
  const cache = useQueryClient();
  const avisar = useToast();
  const conteudo = useFocoAoTrocarDePagina();
  const { pathname } = useLocation();
  const navegar = useNavigate();

  async function sair() {
    try {
      await api.sair();
      // Sai antes das páginas que exigem login: como visitante, elas mandariam para o login.
      if (/^\/(conta|organizador)\//.test(pathname)) await navegar('/eventos', { flushSync: true });
      await trocarUsuario(cache, null);
      avisar('Você saiu da sua conta');
    } catch (erro) {
      avisar(erro instanceof ErroApi ? erro.message : 'Não foi possível sair. Tente de novo');
    }
  }

  return (
    <>
      {/* Se não der para saber quem é, mostra o menu de visitante. */}
      <Cabecalho usuario={sessao.isError ? null : sessao.data} aoSair={sair} />
      <div ref={conteudo} tabIndex={-1} className="conteudo"><Outlet /></div>
      <Rodape />
      <ScrollRestoration />
    </>
  );
}

// import.meta.env.DEV vira false no build, e a página de referência nem entra no pacote de produção.
const soEmDesenvolvimento: RouteObject[] = import.meta.env.DEV
  ? [{ path: '/referencia', lazy: async () => ({ Component: (await import('./paginas/Referencia')).default }) }]
  : [];

/** Páginas que ainda vêm do servidor: qualquer caminho do React até elas recarrega o navegador. */
const abrirNoServidor = ({ request }: LoaderFunctionArgs) => redirectDocument(request.url);

export const rotas: RouteObject[] = [
  // Sem HydrateFallback, o React Router avisa no console enquanto uma página carregada à parte não chega.
  { Component: Moldura, HydrateFallback: () => null, children: [
    { path: '/', element: <Navigate to="/eventos" replace /> },
    { path: '/eventos/:slug?', Component: Eventos },
    { path: '/locais', Component: Locais },
    { path: '/locais/:slug', Component: PaginaLocal },
    { path: '/login', Component: Entrar },
    { path: '/registro', Component: CriarConta },
    { path: '/conta/organizador', Component: Divulgar },
    { path: '/organizador/locais', Component: AreaDoOrganizador, children: [
      { index: true, Component: MeusLocais },
      { path: 'novo', Component: EditarLocal },
      { path: ':id/editar', Component: EditarLocal },
    ] },
    { path: '/organizador/*', loader: abrirNoServidor },
    { path: '/admin/*', loader: abrirNoServidor },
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
