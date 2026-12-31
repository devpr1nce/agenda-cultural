// Gera a imagem que o WhatsApp e outros mostram ao compartilhar um link: eles não aceitam SVG.
// Rode "npm run previas" ao criar ou mudar uma ilustração. Usa o Chrome instalado.
import { mkdir, readdir, readFile } from 'node:fs/promises';
import { basename, join } from 'node:path';
import { chromium } from '@playwright/test';

const IMAGENS = join(import.meta.dirname, '../../src/main/resources/static/img');
const DESTINO = join(IMAGENS, 'previa');

const ilustracoes = (await readdir(join(IMAGENS, 'eventos'))).filter((f) => f.endsWith('.svg'))
  .map((f) => ({ svg: join(IMAGENS, 'eventos', f), png: `${basename(f, '.svg')}.png` }));
// Página inicial, locais e eventos sem imagem
ilustracoes.push({ svg: join(IMAGENS, 'abertura.svg'), png: 'agenda-cultural.png' });

await mkdir(DESTINO, { recursive: true });
const navegador = await chromium.launch({ channel: 'chrome' });
const pagina = await navegador.newPage({ viewport: { width: 1200, height: 630 } });
for (const { svg, png } of ilustracoes) {
  const dados = (await readFile(svg)).toString('base64');
  // A ilustração é 4:3 e a prévia é mais larga: preenche a largura e corta em cima e embaixo.
  await pagina.setContent(`<body style="margin:0;background:#ff8f2e"><img src="data:image/svg+xml;base64,${dados}"
    style="display:block;width:1200px;height:630px;object-fit:cover">`);
  await pagina.locator('img').evaluate((img) => img.decode());
  await pagina.screenshot({ path: join(DESTINO, png) });
}
await navegador.close();
console.log(`${ilustracoes.length} imagens em ${DESTINO}`);
