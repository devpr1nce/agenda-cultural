import { act, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, expect, test, vi } from 'vitest';
import type { EventoResumo, UsuarioDaSessao } from '../api/tipos';
import { evento, ZONA } from '../teste/evento';
import { Botao } from './Botao';
import { Cabecalho } from './Cabecalho';
import { Campo } from './Campo';
import { CardEvento } from './CardEvento';
import { Carrossel } from './Carrossel';
import { Confirmacao } from './Confirmacao';
import { Fileira } from './Fileira';
import { ToastProvider, useToast } from './Toast';

afterEach(() => vi.useRealTimers());

test('botão ocupado não aceita outro clique', async () => {
  const clique = vi.fn();
  render(<Botao ocupado onClick={clique}>Publicar</Botao>);
  await userEvent.click(screen.getByRole('button', { name: 'Publicar' }));
  expect(clique).not.toHaveBeenCalled();
});

test('campo liga rótulo, dica e erro à entrada', () => {
  render(<Campo rotulo="E-mail" dica="Não será divulgado" erro="Informe seu e-mail">{(c) => <input {...c} />}</Campo>);
  const entrada = screen.getByLabelText('E-mail');
  expect(entrada).toBeInvalid();
  expect(entrada).toHaveAccessibleDescription('Não será divulgado Informe seu e-mail');
});

test('campo sem erro não é anunciado como inválido', () => {
  render(<Campo rotulo="Nome">{(c) => <input {...c} />}</Campo>);
  expect(screen.getByLabelText('Nome')).toBeValid();
  expect(screen.getByLabelText('Nome')).not.toHaveAttribute('aria-describedby');
});

const card = (mudancas?: Partial<EventoResumo>) =>
  render(<MemoryRouter><CardEvento evento={evento(mudancas)} zona={ZONA} /></MemoryRouter>);

test('card leva ao evento e mostra data, horário, local e preço', () => {
  const { container } = card();
  expect(screen.getByRole('link', { name: 'Forró no Quintal' })).toHaveAttribute('href', '/eventos/forro-no-quintal');
  for (const texto of ['sáb', '2', 'jan', '20:00 às 00:00', 'Quintal da Sanfona', 'Jatiúca', /25,00/]) {
    expect(screen.getByText(texto)).toBeInTheDocument();
  }
  expect(container.querySelector('img')).toHaveAttribute('src', '/img/eventos/forro.svg');
});

test('imagem que não carrega vira um cartaz com a categoria, sem repetir o nome', () => {
  const { container } = card();
  fireEvent.error(container.querySelector('img')!);
  expect(container.querySelector('img')).toBeNull();
  expect(screen.getAllByText('Música ao vivo')).toHaveLength(1);
});

test('evento cancelado avisa e não mostra preço', () => {
  card({ status: 'CANCELADO' });
  expect(screen.getByText('Cancelado')).toBeInTheDocument();
  expect(screen.queryByText(/25,00/)).toBeNull();
});

test('confirmação só age no botão da ação', async () => {
  const confirmar = vi.fn();
  const fechar = vi.fn();
  render(<Confirmacao aberta titulo="Cancelar evento?" consequencia="Não dá para desfazer." acao="Cancelar evento"
    aoConfirmar={confirmar} aoFechar={fechar} />);
  expect(screen.getByRole('dialog', { name: 'Cancelar evento?' })).toBeInTheDocument();

  await userEvent.click(screen.getByText('Não dá para desfazer.')); // dentro: não fecha
  expect(fechar).not.toHaveBeenCalled();
  await userEvent.click(screen.getByRole('button', { name: 'Voltar' }));
  expect(fechar).toHaveBeenCalledTimes(1);
  expect(confirmar).not.toHaveBeenCalled();
  await userEvent.click(screen.getByRole('button', { name: 'Cancelar evento' }));
  expect(confirmar).toHaveBeenCalledOnce();

  await userEvent.click(screen.getByRole('dialog')); // fora do conteúdo
  expect(fechar).toHaveBeenCalledTimes(2);
});

test('toast aparece em uma região anunciada, some sozinho e recomeça o prazo a cada aviso', () => {
  vi.useFakeTimers();
  const Publicar = () => {
    const avisar = useToast();
    return <button onClick={() => avisar('Evento publicado')}>Publicar</button>;
  };
  render(<ToastProvider><Publicar /></ToastProvider>);
  const regiao = screen.getByRole('status');
  expect(regiao).toBeEmptyDOMElement();

  fireEvent.click(screen.getByText('Publicar'));
  act(() => vi.advanceTimersByTime(4000));
  fireEvent.click(screen.getByText('Publicar'));
  act(() => vi.advanceTimersByTime(4000));
  expect(regiao).toHaveTextContent('Evento publicado');
  act(() => vi.advanceTimersByTime(1000));
  expect(regiao).toBeEmptyDOMElement();
});

const links = (usuario: UsuarioDaSessao | null | undefined, sair = vi.fn()) => {
  render(<MemoryRouter initialEntries={['/locais']}><Cabecalho usuario={usuario} aoSair={sair} /></MemoryRouter>);
  return screen.getByRole('navigation').textContent;
};

test('menu mostra só o que serve a cada papel', () => {
  expect(links(null)).toBe('EventosLocaisEntrarCriar conta');
});
test('menu não oferece entrar enquanto não sabe quem é', () => {
  expect(links(undefined)).toBe('EventosLocais');
});
test('botão sair', async () => {
  const sair = vi.fn();
  links({ nome: 'Ana', papel: 'USUARIO' }, sair);
  await userEvent.click(screen.getByRole('button', { name: 'Sair' }));
  expect(sair).toHaveBeenCalledOnce();
});
test('menu do usuário comum', () => {
  expect(links({ nome: 'Ana', papel: 'USUARIO' })).toBe('EventosLocaisQuero divulgar eventosAnaSair');
});
test('menu do organizador', () => {
  expect(links({ nome: 'Ana', papel: 'ORGANIZADOR' })).toBe('EventosLocaisMeus eventosMeus locaisAnaSair');
});
test('menu do admin', () => {
  expect(links({ nome: 'Ana', papel: 'ADMIN' })).toBe('EventosLocaisMeus eventosMeus locaisAdministraçãoAnaSair');
});

test('menu marca a página atual, e o do celular fecha ao navegar', async () => {
  links(null);
  expect(screen.getByRole('link', { current: 'page' })).toHaveTextContent('Locais');
  const abrir = screen.getByRole('button', { name: 'Menu' });
  await userEvent.click(abrir);
  expect(abrir).toHaveAttribute('aria-expanded', 'true');
  await userEvent.click(screen.getByRole('link', { name: 'Eventos' }));
  expect(abrir).toHaveAttribute('aria-expanded', 'false');
});

const destaques = ['Um', 'Dois', 'Três'].map((titulo) => evento({ titulo, slug: titulo }));
const carrossel = (eventos = destaques) => render(<MemoryRouter><Carrossel eventos={eventos} zona={ZONA} /></MemoryRouter>);
const atual = () => screen.getByRole('button', { current: true });

test('carrossel passa ao próximo quando a barrinha enche e volta ao primeiro no fim', () => {
  carrossel();
  for (const esperado of ['Um', 'Dois', 'Três', 'Um']) {
    expect(atual()).toHaveAccessibleName(`Ir para ${esperado}`);
    // O jsdom não conhece animações de CSS, e por isso o React escuta o nome antigo do evento.
    fireEvent(atual().firstElementChild!, new Event('webkitAnimationEnd', { bubbles: true }));
  }
});

test('carrossel obedece às setas, às barrinhas e à pausa', async () => {
  carrossel();
  await userEvent.click(screen.getByRole('button', { name: 'Destaque anterior' }));
  expect(atual()).toHaveAccessibleName('Ir para Três');
  await userEvent.click(screen.getByRole('button', { name: 'Ir para Dois' }));
  expect(atual()).toHaveAccessibleName('Ir para Dois');
  await userEvent.click(screen.getByRole('button', { name: 'Pausar destaques' }));
  expect(screen.getByRole('button', { name: 'Continuar destaques' })).toBeInTheDocument();
});

test('um destaque só não tem controles', () => {
  carrossel(destaques.slice(0, 1));
  expect(screen.queryByRole('button')).toBeNull();
});

test('fileira só mostra as setas quando há mais eventos do que cabem', () => {
  const largura = vi.spyOn(HTMLElement.prototype, 'scrollWidth', 'get').mockReturnValue(0);
  const dados = { titulo: 'Hoje', filtro: { periodo: null, gratuito: null, categoriaId: null }, eventos: [evento()] };
  render(<MemoryRouter><Fileira fileira={dados} verTodos="/eventos" zona={ZONA} /></MemoryRouter>);
  expect(screen.queryByRole('button')).toBeNull();
  largura.mockReturnValue(900);
  fireEvent(window, new Event('resize'));
  expect(screen.getByRole('button', { name: 'Hoje: avançar' })).toBeInTheDocument();
});
