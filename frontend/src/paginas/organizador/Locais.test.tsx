import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { expect, test } from 'vitest';
import { ErroApi } from '../../api/cliente';
import { abrir } from '../../teste/abrir';

const LOCAIS = '/organizador/locais';
const BASE = {
  '/sessao': { usuario: { nome: 'Org', papel: 'ORGANIZADOR' } },
  '/bairros': [{ id: 7, nome: 'Centro' }, { id: 8, nome: 'Jatiúca' }],
  [LOCAIS]: [
    { id: 1, slug: 'bar', nome: 'Bar Meia-Lua', bairro: 'Centro', ativo: true },
    { id: 2, slug: 'galpao', nome: 'Galpão', bairro: 'Jaraguá', ativo: false },
  ],
  [`${LOCAIS}/1`]: { nome: 'Bar Meia-Lua', descricao: 'Jazz', endereco: 'Rua A', bairroId: 8, latitude: -9.5, longitude: null,
    telefone: null, instagram: '@bar', site: null },
};

test('desativar pede confirmação, e reativar não', async () => {
  const { envios } = abrir(LOCAIS, BASE);
  expect(await screen.findByRole('row', { name: /Galpão Jaraguá Desativado/ })).toBeInTheDocument();
  expect(screen.queryByRole('link', { name: 'Ver Galpão' })).toBeNull();

  await userEvent.click(screen.getByRole('button', { name: 'Desativar Bar Meia-Lua' }));
  const janela = screen.getByRole('dialog', { name: 'Desativar Bar Meia-Lua?' });
  expect(envios).toEqual([]);
  await userEvent.click(within(janela).getByRole('button', { name: 'Desativar local' }));
  expect(await screen.findByText('Local desativado')).toBeInTheDocument();
  await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

  await userEvent.click(screen.getByRole('button', { name: 'Reativar Galpão' }));
  expect(await screen.findByText('Local reativado')).toBeInTheDocument();
  expect(envios.map((e) => e.rota)).toEqual([`POST ${LOCAIS}/1/desativar`, `POST ${LOCAIS}/2/ativar`]);
});

test('cadastrar envia os dados e volta à lista', async () => {
  const { envios, onde } = abrir(`${LOCAIS}/novo`, BASE);
  await userEvent.type(await screen.findByLabelText('Nome'), 'Bar Novo');
  await userEvent.type(screen.getByLabelText('Endereço'), 'Rua B');
  await userEvent.selectOptions(screen.getByLabelText('Bairro'), 'Centro');
  await userEvent.type(screen.getByLabelText(/Latitude/), '-9,665833');
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
  await waitFor(() => expect(onde()).toBe(LOCAIS));
  expect(envios).toEqual([{ rota: `POST ${LOCAIS}`, corpo: { nome: 'Bar Novo', endereco: 'Rua B', bairroId: 7, latitude: -9.665833,
    longitude: null, telefone: '', instagram: '', site: '', descricao: '' } }]);
});

test('editar mostra os dados atuais e salva no mesmo local', async () => {
  const { envios } = abrir(`${LOCAIS}/1/editar`, BASE);
  expect(await screen.findByLabelText('Nome')).toHaveValue('Bar Meia-Lua');
  expect(screen.getByLabelText('Bairro')).toHaveDisplayValue('Jatiúca');
  expect(screen.getByLabelText(/Latitude/)).toHaveValue('-9.5');
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
  expect(await screen.findByText('Local atualizado')).toBeInTheDocument();
  expect(envios[0]).toMatchObject({ rota: `PUT ${LOCAIS}/1`, corpo: { bairroId: 8, latitude: -9.5, longitude: null } });
});

// Com os dados antigos guardados, salvar de novo desfaria a edição anterior.
test('abrir a edição de novo busca os dados outra vez', async () => {
  const respostas: Record<string, unknown> = { ...BASE };
  const { roteador } = abrir(`${LOCAIS}/1/editar`, respostas);
  await screen.findByDisplayValue('Bar Meia-Lua');
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
  await screen.findByRole('table');
  respostas[`${LOCAIS}/1`] = { ...BASE[`${LOCAIS}/1`], nome: 'Bar Renomeado' };
  await roteador.navigate(`${LOCAIS}/1/editar`);
  expect(await screen.findByLabelText('Nome')).toHaveValue('Bar Renomeado');
});

test('coordenada que não é número é recusada sem enviar, e o erro da API aparece no campo', async () => {
  const { envios } = abrir(`${LOCAIS}/novo`, { ...BASE,
    [`POST ${LOCAIS}`]: new ErroApi(400, 'Confira', [{ campo: 'bairroId', mensagem: 'Escolha o bairro' }]) });
  const latitude = await screen.findByLabelText(/Latitude/);
  await userEvent.type(latitude, 'norte');
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
  await waitFor(() => expect(latitude).toHaveAccessibleDescription('Use só números'));
  expect(envios).toEqual([]);

  await userEvent.clear(latitude);
  await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
  await waitFor(() => expect(screen.getByLabelText('Bairro')).toHaveAccessibleDescription('Escolha o bairro'));
  expect(envios[0]).toMatchObject({ corpo: { bairroId: null } });
});

test('visitante vai ao login, conta comum vai ao pedido, e local inexistente dá não encontrado', async () => {
  const visitante = abrir(`${LOCAIS}/1/editar`);
  await waitFor(() => expect(visitante.onde()).toBe('/login?continuar=%2Forganizador%2Flocais%2F1%2Feditar'));
  const comum = abrir(LOCAIS, { '/sessao': { usuario: { nome: 'Ana', papel: 'USUARIO' } }, '/conta/solicitacao': { ultima: null } });
  await waitFor(() => expect(comum.onde()).toBe('/conta/organizador'));
  abrir(`${LOCAIS}/9/editar`, { ...BASE, [`${LOCAIS}/9`]: 404 });
  expect(await screen.findByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument();
});
