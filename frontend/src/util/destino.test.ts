import { expect, test } from 'vitest';
import { destinoSeguro, linkDoLogin } from './destino';

test('volta para páginas deste site, com os filtros', () => {
  expect(destinoSeguro('/admin/usuarios?q=ana&pagina=1')).toBe('/admin/usuarios?q=ana&pagina=1');
  expect(linkDoLogin('/admin/usuarios?q=a b')).toBe('/login?continuar=%2Fadmin%2Fusuarios%3Fq%3Da+b');
});

test.each([null, '', 'eventos', 'https://falso.com', '//falso.com', '/\\falso.com', '/\t/falso.com', '/.//falso.com', '/x/..//falso.com', 'javascript:alert(1)'])(
  'ignora %j', (valor) => {
    expect(destinoSeguro(valor)).toBe('/eventos');
  });
