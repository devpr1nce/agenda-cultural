import { expect, test, vi } from 'vitest';
import { api, ErroApi } from './cliente';
import { valeRepetir } from './consultas';

const responder = (corpo: string, status: number) =>
  vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(corpo, { status }));

test('devolve os dados da rota', async () => {
  const fetch = responder('{"onde":"em Maceió","zona":"America/Sao_Paulo"}', 200);
  expect(await api.site()).toEqual({ onde: 'em Maceió', zona: 'America/Sao_Paulo' });
  expect(fetch.mock.calls[0]?.[0]).toBe('/api/v1/site');
});

test('erro da API traz a mensagem e os campos', async () => {
  responder('{"detail":"Confira os campos informados","campos":[{"campo":"q","mensagem":"Muito longo"}]}', 400);
  await expect(api.site()).rejects.toMatchObject({
    status: 400, message: 'Confira os campos informados', campos: [{ campo: 'q', mensagem: 'Muito longo' }],
  });
});

test('resposta que não é JSON vira uma mensagem compreensível', async () => {
  responder('<html>502 Bad Gateway</html>', 502);
  await expect(api.site()).rejects.toMatchObject({ status: 502, message: expect.stringContaining('Tente de novo'), campos: [] });
});

test('sem internet', async () => {
  vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));
  await expect(api.site()).rejects.toMatchObject({ status: 0, message: expect.stringContaining('Confira sua internet') });
});

test('só repete falha passageira, e no máximo duas vezes', () => {
  expect(valeRepetir(0, new ErroApi(503, ''))).toBe(true);
  expect(valeRepetir(0, new ErroApi(0, ''))).toBe(true);
  expect(valeRepetir(2, new ErroApi(503, ''))).toBe(false);
  expect(valeRepetir(0, new ErroApi(404, ''))).toBe(false);
  expect([0, 1].map((n) => valeRepetir(n, new ErroApi(401, '')))).toEqual([true, false]);
});

test('sair envia o token pedido na hora', async () => {
  const fetch = vi.spyOn(globalThis, 'fetch')
    .mockResolvedValueOnce(new Response('{"cabecalho":"X-CSRF-TOKEN","token":"abc"}'))
    .mockResolvedValueOnce(new Response(null, { status: 204 }));
  await api.sair();
  expect(fetch.mock.calls[1]).toEqual(['/api/v1/sessao',
    expect.objectContaining({ method: 'DELETE', headers: expect.objectContaining({ 'X-CSRF-TOKEN': 'abc' }) })]);
});
