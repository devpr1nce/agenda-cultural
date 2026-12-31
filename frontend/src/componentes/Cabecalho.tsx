import { useState } from 'react';
import { Link, NavLink } from 'react-router';
import type { UsuarioDaSessao } from '../api/tipos';
import { Botao } from './Botao';
import estilo from './Cabecalho.module.css';

interface LinkDoMenu {
  para: string;
  texto: string;
  papeis?: UsuarioDaSessao['papel'][];
  /** Já é uma página do React. As outras vêm do servidor e recarregam o navegador. */
  react?: boolean;
}

/** Só decide o que mostrar. Quem protege as páginas é o servidor. */
const LINKS: LinkDoMenu[] = [
  { para: '/eventos', texto: 'Eventos', react: true },
  { para: '/locais', texto: 'Locais', react: true },
  { para: '/organizador/eventos', texto: 'Meus eventos', papeis: ['ORGANIZADOR', 'ADMIN'] },
  { para: '/organizador/locais', texto: 'Meus locais', papeis: ['ORGANIZADOR', 'ADMIN'] },
  { para: '/admin/solicitacoes', texto: 'Administração', papeis: ['ADMIN'] },
  { para: '/conta/organizador', texto: 'Quero divulgar eventos', papeis: ['USUARIO'] },
];

interface CabecalhoProps {
  /** undefined enquanto não se sabe: assim "Entrar" não pisca para quem já entrou. */
  usuario: UsuarioDaSessao | null | undefined;
  aoSair: () => void;
}

export function Cabecalho({ usuario, aoSair }: CabecalhoProps) {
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
        {links.map((l) => <NavLink key={l.para} to={l.para} reloadDocument={!l.react}>{l.texto}</NavLink>)}
        {usuario && (
          <>
            <span className={estilo.usuario}>{usuario.nome}</span>
            <Botao variante="texto" onClick={aoSair}>Sair</Botao>
          </>
        )}
        {usuario === null && (
          <>
            <NavLink to="/login" reloadDocument>Entrar</NavLink>
            <NavLink to="/registro" reloadDocument className={estilo.criar}>Criar conta</NavLink>
          </>
        )}
      </nav>
    </header>
  );
}
