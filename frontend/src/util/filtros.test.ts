import { expect, test } from 'vitest';
import { escreverFiltros, filtrosDaFileira, lerFiltros, lerPagina, linkDaAgenda } from './filtros';

test('lê os links que já circulam', () => {
  // Assim o formulário antigo montava o endereço, com campos vazios.
  expect(lerFiltros('?q=forr%C3%B3&periodo=HOJE&categoriaId=1&bairroId=&precoMax=30.50&_gratuito=on&gratuito=true'))
    .toEqual({ q: 'forró', periodo: 'HOJE', categoriaId: '1', precoMax: '30.50', gratuito: 'true' });
});

test('ignora o que não serve', () => {
  expect(lerFiltros('?q=%20&periodo=ONTEM&categoriaId=abc&precoMax=1e9&gratuito=false&saiu')).toEqual({});
  expect(['?pagina=2', '?pagina=-1', '?pagina=x', ''].map(lerPagina)).toEqual([2, 0, 0, 0]);
});

test('escreve só o que está preenchido', () => {
  expect(escreverFiltros({ q: 'a&b', periodo: '' }, 2)).toBe('q=a%26b&pagina=2');
  expect(linkDaAgenda({ q: '' })).toBe('/eventos');
});

test('"ver todos" usa o filtro da fileira', () => {
  expect(linkDaAgenda(filtrosDaFileira({ periodo: null, gratuito: null, categoriaId: 3 }))).toBe('/eventos?categoriaId=3');
  expect(linkDaAgenda(filtrosDaFileira({ periodo: null, gratuito: true, categoriaId: null }))).toBe('/eventos?gratuito=true');
});
