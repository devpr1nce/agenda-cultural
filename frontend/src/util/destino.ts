const AGENDA = '/eventos';

/**
 * Para onde ir depois do login. O valor vem do endereço, então qualquer pessoa pode montar um link com ele:
 * só vale uma página deste site. Senão, um link nosso poderia levar a um site falso.
 */
export function destinoSeguro(valor: string | null): string {
  if (!valor?.startsWith('/') || !URL.canParse(valor, location.origin)) return AGENDA;
  const url = new URL(valor, location.origin);
  // "//outro.com" no caminho seria lido como outro site na hora de navegar.
  if (url.origin !== location.origin || url.pathname.startsWith('//')) return AGENDA;
  return url.pathname + url.search + url.hash;
}

export const linkDoLogin = (pagina: string) => `/login?${new URLSearchParams({ continuar: pagina })}`;
