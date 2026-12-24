// Gera assets/noticias: node tools/noticias/gerar.js (precisa do Playwright com Chromium).
const { chromium } = require('playwright');
const path = require('path');
const fs = require('fs');
(async () => {
  const navegador = await chromium.launch({ args: ['--allow-file-access-from-files'] });
  const pagina = await navegador.newPage();
  await pagina.goto('file://' + path.join(__dirname, 'aparelhos.html'));
  for (const nome of ['televisao', 'teletexto', 'portal', 'celular', 'estudio']) {
    const dados = await pagina.evaluate(n => window.desenhar(n), nome);
    fs.writeFileSync(path.join(__dirname, '../../assets/noticias', nome + '.png'), Buffer.from(dados.split(',')[1], 'base64'));
  }
  await navegador.close();
})();
