import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, Navigate, useSearchParams } from 'react-router';
import { api } from '../api/cliente';
import { consultas, trocarUsuario } from '../api/consultas';
import { Aviso } from '../componentes/Aviso';
import { Campo } from '../componentes/Campo';
import { Formulario } from '../componentes/Formulario';
import { destinoSeguro } from '../util/destino';
import estilo from './Conta.module.css';

export function Entrar() {
  const [params] = useSearchParams();
  const cache = useQueryClient();
  const { data: usuario } = useQuery(consultas.sessao);
  const continuar = params.get('continuar');
  // Vale para quem acabou de entrar e para quem abriu esta página já com a sessão aberta.
  if (usuario) return <Navigate to={destinoSeguro(continuar)} replace />;

  return (
    <main className={estilo.pagina}>
      <title>Entrar · Agenda Cultural</title>
      <h1>Entrar</h1>
      {params.has('encerrada')
        ? <Aviso>Sua sessão foi encerrada porque os dados da conta mudaram. Entre de novo.</Aviso>
        : continuar && <Aviso>Entre na sua conta para continuar.</Aviso>}
      <Formulario botao="Entrar"
        aoEnviar={async (valor) => trocarUsuario(cache, await api.entrar({ email: valor('email'), senha: valor('senha') }))}>
        {(erros) => (
          <>
            <Campo rotulo="E-mail" erro={erros.email}>
              {(campo) => <input {...campo} type="email" name="email" autoComplete="username" />}
            </Campo>
            <Campo rotulo="Senha" erro={erros.senha}>
              {(campo) => <input {...campo} type="password" name="senha" autoComplete="current-password" />}
            </Campo>
          </>
        )}
      </Formulario>
      <p>Ainda não tem conta? <Link to={{ pathname: '/registro', search: continuar ? `?${new URLSearchParams({ continuar })}` : '' }}>Criar conta</Link></p>
    </main>
  );
}
