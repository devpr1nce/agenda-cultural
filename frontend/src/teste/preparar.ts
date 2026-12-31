import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';

afterEach(cleanup);

// O jsdom não implementa o <dialog>. Aqui vai só o necessário para abrir e fechar; foco e Esc são do navegador.
HTMLDialogElement.prototype.showModal ??= function () {
  this.open = true;
};
HTMLDialogElement.prototype.close ??= function () {
  this.open = false;
  this.dispatchEvent(new Event('close'));
};

// Também não rola a página.
window.scrollTo = () => {};
