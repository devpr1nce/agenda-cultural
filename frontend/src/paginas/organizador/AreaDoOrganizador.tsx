import { useQuery } from '@tanstack/react-query';
import { Navigate, Outlet, useLocation } from 'react-router';
import { consultas } from '../../api/consultas';
import { Falha } from '../../componentes/Falha';
import { linkDoLogin } from '../../util/destino';

/** Leva cada um ao lugar certo. Quem protege os dados é o servidor. */
export function AreaDoOrganizador() {
  const { pathname, search } = useLocation();
  const sessao = useQuery(consultas.sessao);
  if (sessao.data) return sessao.data.papel === 'USUARIO' ? <Navigate to="/conta/organizador" replace /> : <Outlet />;
  if (sessao.data === null) return <Navigate to={linkDoLogin(pathname + search)} replace />;
  return <main aria-busy={!sessao.isError}>{sessao.isError && <Falha erro={sessao.error} aoTentar={sessao.refetch} />}</main>;
}
