// Envia o formulário assim que um filtro marcado com data-envia muda.
// Fica em arquivo, e não no HTML, porque a política de conteúdo (CSP) bloqueia código embutido.
document.addEventListener('change', (evento) => {
    if (evento.target.matches('[data-envia]')) {
        evento.target.form.submit();
    }
});
