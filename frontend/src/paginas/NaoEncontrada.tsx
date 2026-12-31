import { Link } from 'react-router';

export function NaoEncontrada() {
  return (
    <main>
      <title>Página não encontrada · Agenda Cultural</title>
      <h1>Página não encontrada</h1>
      <p>O que você procura não existe ou foi removido. <Link to="/eventos">Ir para a agenda</Link></p>
    </main>
  );
}
