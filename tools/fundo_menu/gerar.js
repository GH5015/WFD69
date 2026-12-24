// Gera assets/menu.jpg: node tools/fundo_menu/gerar.js (precisa do Playwright com Chromium).
const { chromium } = require('playwright');
const path = require('path');
(async () => {
  const navegador = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--allow-file-access-from-files'] });
  const pagina = await navegador.newPage({ viewport: { width: 2560, height: 1080 } });
  pagina.setDefaultTimeout(280000);
  await pagina.goto('file://' + path.join(__dirname, 'cena.html'));
  await pagina.evaluate(() => window.desenhar());
  // Desenhado no dobro do tamanho e reduzido para suavizar as bordas.
  await pagina.addStyleTag({ content: 'canvas{width:2560px;height:1080px}' });
  await pagina.screenshot({ path: process.argv[2] || path.join(__dirname, '../../assets/menu.jpg'), type: 'jpeg', quality: 93 });
  await navegador.close();
})();
