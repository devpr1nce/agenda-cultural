import { act, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { expect, test } from 'vitest';
import { ErroApi } from '../api/cliente';
import { abrir } from '../teste/abrir';

const ANA = { usuario: { nome: 'Ana', papel: 'USUARIO' } };
const escrever = async (rotulo: string | RegExp, texto: string) => userEvent.type(await screen.findByLabelText(rotulo), texto);
const clicar = (nome: string) => userEvent.click(screen.getByRole('button', { name: nome }));

test('entrar envia os dados, mostra o nome no menu e volta à página pedida', async () => {
  const { onde, envios } = abrir('/login?continuar=%2Fconta%2Forganizador', { 'POST /sessao': ANA, '/conta/solicitacao': { ultima: null } });
  expect(await screen.findByText('Entre na sua conta para continuar.')).toBeInTheDocument();
  await escrever('E-mail', 'ana@teste.com');
  await escrever('Senha', '12345678');
  await clicar('Entrar');
  expect(await screen.findByRole('heading', { name: 'Divulgar eventos' })).toBeInTheDocument();
  expect(onde()).toBe('/conta/organizador');
  expect(screen.getByText('Ana')).toBeInTheDocument();
  expect(envios).toEqual([{ rota: 'POST /sessao', corpo: { email: 'ana@teste.com', senha: '12345678' } }]);
});

// Em conexão lenta, dá para entrar antes de chegar a resposta de quem estava logado ao abrir a página.
test('resposta atrasada da sessão não desfaz o login', async () => {
  let responder = () => {};
  const atrasada = new Promise<unknown>((pronta) => { responder = () => pronta({ usuario: null }); });
  const { onde } = abrir('/login', { '/sessao': atrasada, 'POST /sessao': ANA });
  await screen.findByLabelText('E-mail');
  await clicar('Entrar');
  await waitFor(() => expect(onde()).toBe('/eventos'));
  await act(async () => { responder(); await new Promise((r) => setTimeout(r, 20)); });
  expect(screen.getByText('Ana')).toBeInTheDocument();
});

test('senha errada avisa e mantém o e-mail digitado', async () => {
  abrir('/login', { 'POST /sessao': new ErroApi(401, 'E-mail ou senha inválidos') });
  await escrever('E-mail', 'ana@teste.com');
  await clicar('Entrar');
  expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha inválidos');
  expect(screen.getByLabelText('E-mail')).toHaveValue('ana@teste.com');
});

test('criar conta já entra', async () => {
  const { onde, envios } = abrir('/registro', { 'POST /sessao': ANA });
  await escrever('Nome', 'Ana');
  await escrever('E-mail', 'ana@teste.com');
  await escrever('Senha', '12345678');
  await clicar('Criar conta');
  await waitFor(() => expect(onde()).toBe('/eventos'));
  expect(screen.getByText('Conta criada')).toBeInTheDocument();
  expect(envios.map((e) => e.rota)).toEqual(['POST /contas', 'POST /sessao']);
});

test('conta criada sem conseguir entrar leva ao login', async () => {
  const { onde } = abrir('/registro', { 'POST /sessao': new ErroApi(429, 'Muitas tentativas') });
  await screen.findByLabelText('Nome');
  await clicar('Criar conta');
  await waitFor(() => expect(onde()).toBe('/login'));
  expect(screen.getByText('Conta criada. Entre para continuar')).toBeInTheDocument();
});

test('erros aparecem nos campos, com o foco no primeiro', async () => {
  abrir('/registro', { 'POST /contas': new ErroApi(400, 'Confira', [
    { campo: 'senha', mensagem: 'Informe uma senha' }, { campo: 'nome', mensagem: 'Informe seu nome' }]) });
  await screen.findByLabelText('Nome');
  await clicar('Criar conta');
  expect(await screen.findByText('Informe uma senha')).toBeInTheDocument();
  await waitFor(() => expect(screen.getByLabelText('Nome')).toHaveFocus());
  expect(screen.getByLabelText('Nome')).toHaveAccessibleDescription('Informe seu nome');
});

test('e-mail que já tem conta aparece no campo do e-mail', async () => {
  abrir('/registro', { 'POST /contas': new ErroApi(409, 'Já existe uma conta com este e-mail') });
  await screen.findByLabelText('Nome');
  await clicar('Criar conta');
  await waitFor(() => expect(screen.getByLabelText('E-mail')).toHaveAccessibleDescription('Já existe uma conta com este e-mail'));
});

test('pedido: recusado mostra o motivo e aceita outro', async () => {
  const respostas: Record<string, unknown> = { '/sessao': ANA,
    '/conta/solicitacao': { ultima: { estabelecimento: 'Bar', status: 'REJEITADA', motivoRejeicao: 'Perfil não encontrado' } } };
  const { envios } = abrir('/conta/organizador', respostas);
  expect(await screen.findByRole('alert')).toHaveTextContent('Motivo: Perfil não encontrado.');
  await escrever('Estabelecimento ou projeto', 'Bar da Ana');
  await escrever(/Instagram/, '@bardaana');
  await clicar('Enviar pedido');
  expect(await screen.findByText('Pedido enviado')).toBeInTheDocument();
  expect(envios[0]?.corpo).toEqual({ estabelecimento: 'Bar da Ana', contato: '@bardaana', mensagem: '' });
});

test('pedido em análise não mostra o formulário', async () => {
  abrir('/conta/organizador', { '/sessao': ANA,
    '/conta/solicitacao': { ultima: { estabelecimento: 'Bar', status: 'PENDENTE', motivoRejeicao: null } } });
  expect(await screen.findByText(/está em análise/)).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Enviar pedido' })).toBeNull();
});

test('visitante e sessão que acabou vão para o login, e depois voltam', async () => {
  const { onde } = abrir('/conta/organizador', { '/sessao': ANA, '/conta/solicitacao': new ErroApi(401, 'Entre') });
  await waitFor(() => expect(onde()).toBe('/login?continuar=%2Fconta%2Forganizador'));
});

test('sair da página da conta leva à agenda, e não ao login', async () => {
  const { onde } = abrir('/conta/organizador', { '/sessao': ANA, '/conta/solicitacao': { ultima: null } });
  await userEvent.click(await screen.findByRole('button', { name: 'Sair' }));
  expect(await screen.findByRole('link', { name: 'Entrar' })).toBeInTheDocument();
  expect(onde()).toBe('/eventos');
});
