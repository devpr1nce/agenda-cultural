import estilo from './Rodape.module.css';

export function Rodape() {
  return (
    <footer className={estilo.rodape}>
      <strong>Agenda Cultural</strong>
      <span>Projeto de portfólio em Java e Spring Boot. Locais e eventos são fictícios.</span>
    </footer>
  );
}
