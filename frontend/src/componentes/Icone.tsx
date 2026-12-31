const DESENHOS = {
  voltar: 'M15 5l-7 7 7 7',
  avancar: 'M9 5l7 7-7 7',
  pausar: 'M8 5v14M16 5v14',
  tocar: 'M8 5l11 7-11 7z',
  fechar: 'M6 6l12 12M18 6L6 18',
};

/** Só desenho: quem dá o nome para o leitor de tela é o botão em volta. */
export function Icone({ nome }: { nome: keyof typeof DESENHOS }) {
  return (
    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2.6"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={DESENHOS[nome]} />
    </svg>
  );
}
