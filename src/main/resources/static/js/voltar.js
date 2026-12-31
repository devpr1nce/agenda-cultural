// A página do evento pode ter sido aberta a partir da janela de detalhes do React. Nesse caso, o navegador
// trata a agenda e esta página como uma só: o botão voltar troca o endereço e deixa a tela como está.
// Recarregar mostra a página do novo endereço. Sai quando a página do evento também for em React.
const caminho = location.pathname;
addEventListener('popstate', () => {
    if (location.pathname !== caminho) {
        location.reload();
    }
});
