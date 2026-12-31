import { useState } from 'react';
import { Link, NavLink } from 'react-router';
import estilo from './Cabecalho.module.css';

/** Quem está logado. Virá de GET /api/v1/sessao. */
export interface UsuarioDaSessao {
  nome: string;
  papel: 'USUARIO' | 'ORGANIZADOR' | 'ADMIN';
}

/** Só decide o que mostrar. Quem protege as páginas é o servidor. */
const LINKS = [
  { para: '/eventos', texto: 'Eventos' },
  { para: '/locais', texto: 'Locais' },
  { para: '/organizador/eventos', texto: 'Meus eventos', papeis: ['ORGANIZADOR', 'ADMIN'] },
  { para: '/organizador/locais', texto: 'Meus locais', papeis: ['ORGANIZADOR', 'ADMIN'] },
  { para: '/admin/solicitacoes', texto: 'Administração', papeis: ['ADMIN'] },
  { para: '/conta/organizador', texto: 'Quero divulgar eventos', papeis: ['USUARIO'] },
];

export function Cabecalho({ usuario }: { usuario: UsuarioDaSessao | null }) {
  const [aberto, setAberto] = useState(false);
  const links = LINKS.filter((l) => !l.papeis || (usuario && l.papeis.includes(usuario.papel)));
  return (
    <header className={estilo.topo}>
      <Link to="/eventos" className={estilo.marca}>
        <img src="/img/icone.svg" alt="" width="30" height="30" /> Agenda Cultural
      </Link>
      <button type="button" className={estilo.abrir} aria-expanded={aberto} aria-controls="menu"
        onClick={() => setAberto(!aberto)}>
        {aberto ? 'Fechar' : 'Menu'}
      </button>
      {/* Clicar em um link fecha o menu do celular. O NavLink marca a página atual com aria-current. */}
      <nav id="menu" aria-label="Principal" className={`${estilo.menu} ${aberto ? estilo.aberto : ''}`}
        onClick={(e) => (e.target as HTMLElement).closest('a') && setAberto(false)}>
        {links.map((l) => <NavLink key={l.para} to={l.para}>{l.texto}</NavLink>)}
        {usuario
          ? <span className={estilo.usuario}>{usuario.nome}</span>
          : <><NavLink to="/login">Entrar</NavLink><NavLink to="/registro" className={estilo.criar}>Criar conta</NavLink></>}
      </nav>
    </header>
  );
}
