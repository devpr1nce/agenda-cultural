import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Navigate } from 'react-router';
import { api } from '../api/cliente';
import { consultas } from '../api/consultas';
import { Aviso } from '../componentes/Aviso';
import { Campo } from '../componentes/Campo';
import { Falha } from '../componentes/Falha';
import { Formulario } from '../componentes/Formulario';
import { useToast } from '../componentes/Toast';
import { linkDoLogin } from '../util/destino';
import estilo from './Conta.module.css';

/** Onde quem tem conta comum pede para divulgar eventos e acompanha a resposta. */
export function Divulgar() {
  const cache = useQueryClient();
  const avisar = useToast();
  const sessao = useQuery(consultas.sessao);
  const comum = sessao.data?.papel === 'USUARIO';
  const pedido = useQuery({ ...consultas.solicitacao, enabled: comum });

  if (sessao.data === null) return <Navigate to={linkDoLogin('/conta/organizador')} replace />;
  if (sessao.data && !comum) return <Navigate to="/organizador/eventos" replace />;

  const falhou = [sessao, pedido].find((q) => q.isError && !q.data);
  const ultima = pedido.data?.ultima;
  return (
    <main className={estilo.pagina} aria-busy={!pedido.data && !falhou}>
      <title>Divulgar eventos · Agenda Cultural</title>
      <h1>Divulgar eventos</h1>
      {falhou?.error && <Falha erro={falhou.error} aoTentar={falhou.refetch} />}
      {ultima?.status === 'PENDENTE' && (
        <Aviso>
          <span>
            O pedido de <strong>{ultima.estabelecimento}</strong> está em análise. Quando for aprovado, entre de novo na
            sua conta para cadastrar locais e eventos.
          </span>
        </Aviso>
      )}
      {pedido.data && ultima?.status !== 'PENDENTE' && (
        <>
          {ultima?.status === 'REJEITADA' && (
            <Aviso tom="erro">
              <span>
                Seu último pedido não foi aprovado. {ultima.motivoRejeicao && `Motivo: ${ultima.motivoRejeicao}. `}
                Você pode enviar outro.
              </span>
            </Aviso>
          )}
          <p>Conte quem você representa. Depois da aprovação, você poderá cadastrar locais e publicar eventos.</p>
          <Formulario botao="Enviar pedido"
            aoEnviar={async (valor) => {
              await api.solicitar({
                estabelecimento: valor('estabelecimento'), contato: valor('contato'), mensagem: valor('mensagem'),
              });
              avisar('Pedido enviado');
              await cache.invalidateQueries({ queryKey: consultas.solicitacao.queryKey });
            }}>
            {(erros) => (
              <>
                <Campo rotulo="Estabelecimento ou projeto" erro={erros.estabelecimento}>
                  {(campo) => <input {...campo} name="estabelecimento" autoComplete="organization" />}
                </Campo>
                <Campo rotulo="Site, Instagram ou telefone" erro={erros.contato}>
                  {(campo) => <input {...campo} name="contato" placeholder="@seulocal" />}
                </Campo>
                <Campo rotulo="Que eventos você quer divulgar? (opcional)" erro={erros.mensagem}>
                  {(campo) => <textarea {...campo} name="mensagem" rows={4} />}
                </Campo>
              </>
            )}
          </Formulario>
        </>
      )}
    </main>
  );
}
