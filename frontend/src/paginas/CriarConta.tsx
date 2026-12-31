import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router';
import { api } from '../api/cliente';
import { consultas, trocarUsuario } from '../api/consultas';
import { Campo } from '../componentes/Campo';
import { Formulario } from '../componentes/Formulario';
import { useToast } from '../componentes/Toast';
import { destinoSeguro } from '../util/destino';
import estilo from './Conta.module.css';

export function CriarConta() {
  const [params] = useSearchParams();
  const cache = useQueryClient();
  const navegar = useNavigate();
  const avisar = useToast();
  const { data: usuario } = useQuery(consultas.sessao);
  const continuar = params.get('continuar');
  const login = { pathname: '/login', search: continuar ? `?${new URLSearchParams({ continuar })}` : '' };
  if (usuario) return <Navigate to={destinoSeguro(continuar)} replace />;

  async function criar(valor: (campo: string) => string) {
    const [email, senha] = [valor('email'), valor('senha')];
    await api.criarConta({ nome: valor('nome'), email, senha });
    try {
      await trocarUsuario(cache, await api.entrar({ email, senha }));
      avisar('Conta criada');
    } catch {
      // A conta já existe: mostrar o erro aqui faria a pessoa tentar criá-la de novo.
      avisar('Conta criada. Entre para continuar');
      await navegar(login);
    }
  }

  return (
    <main className={estilo.pagina}>
      <title>Criar conta · Agenda Cultural</title>
      <h1>Criar conta</h1>
      <Formulario botao="Criar conta" aoEnviar={criar} campoDoConflito="email">
        {(erros) => (
          <>
            <Campo rotulo="Nome" erro={erros.nome}>
              {(campo) => <input {...campo} name="nome" autoComplete="name" />}
            </Campo>
            <Campo rotulo="E-mail" erro={erros.email}>
              {(campo) => <input {...campo} type="email" name="email" autoComplete="username" />}
            </Campo>
            <Campo rotulo="Senha" dica="Pelo menos 8 caracteres" erro={erros.senha}>
              {(campo) => <input {...campo} type="password" name="senha" autoComplete="new-password" />}
            </Campo>
          </>
        )}
      </Formulario>
      <p>Já tem conta? <Link to={login}>Entrar</Link></p>
    </main>
  );
}
