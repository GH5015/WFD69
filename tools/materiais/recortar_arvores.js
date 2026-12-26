// Fotografa as árvores escaneadas de vários lados e o gramado (linha 8) de cima: node tools/materiais/recortar_arvores.js PASTA_DE_TRABALHO PASTA_DO_THREE
// A pasta de trabalho é a do importar_materiais.py ("modelos"); a do three é o pacote "three" do npm descompactado.
// Saem os quadros em recortes/, que o importar_materiais.py ("arvores") junta numa folha só. Números no fim escolhem as linhas.
// Precisa do Playwright com Chromium.
const { chromium } = require('playwright');
const http = require('http');
const path = require('path');
const fs = require('fs');

// tipo: 0 folhosa, 1 conífera, 2 palmeira, 3 cipreste, 4 choupo, como em world/SceneParts.java
// objeto: qual das plantas do arquivo; fino: quanto a copa é estreitada para virar outra silhueta
const ARVORES = [
  { tipo: 0, modelo: 'jacaranda_tree', recorte: 'leaves_alpha.png' },
  { tipo: 0, modelo: 'tree_small_02', recorte: 'leaves_alpha.png' },
  { tipo: 0, modelo: 'island_tree_01', recorte: 'leaves_alpha.png' },
  { tipo: 2, modelo: 'fern_02', recorte: 'Alpha.png', palmeira: ['fern_02_a', 'fern_02_b', 'fern_02_c'] },
  { tipo: 1, modelo: 'fir_tree_01', recorte: 'twig_alpha.png' },
  { tipo: 1, modelo: 'fir_sapling_medium', recorte: 'twigs_alpha.png' },
  { tipo: 3, modelo: 'fir_sapling_medium', objeto: 1, recorte: 'twigs_alpha.png', fino: 0.55 },
  { tipo: 4, modelo: 'island_tree_01', recorte: 'leaves_alpha.png', fino: 0.45 }
];
const LADOS = 8, ALTURAS = [9, 44];

(async () => {
  const [trabalho, three] = process.argv.slice(2, 4).map(p => path.resolve(p)), so = process.argv.slice(4).map(Number);
  const tipos = { '.js': 'text/javascript', '.html': 'text/html', '.jpg': 'image/jpeg', '.png': 'image/png' };
  const servidor = http.createServer((pedido, resposta) => {
    const pedido_ = decodeURIComponent(pedido.url.split('?')[0]);
    const arquivo = pedido_ === '/' ? path.join(__dirname, 'recortar_arvores.html') : pedido_.startsWith('/three/') ? path.join(three, pedido_.slice(7)) : path.join(trabalho, pedido_);
    if (!fs.existsSync(arquivo)) { resposta.writeHead(404); return resposta.end(); }
    resposta.writeHead(200, { 'Content-Type': tipos[path.extname(arquivo)] || 'application/octet-stream' });
    fs.createReadStream(arquivo).pipe(resposta);
  }).listen(0, '127.0.0.1');
  await new Promise(pronto => servidor.once('listening', pronto));
  const navegador = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const pagina = await navegador.newPage();
  pagina.on('console', m => console.log(m.text()));
  pagina.on('pageerror', e => console.log('erro', e.message));
  await pagina.goto('http://127.0.0.1:' + servidor.address().port + '/');
  await pagina.waitForFunction(() => window.pronto);
  fs.mkdirSync(path.join(trabalho, 'recortes'), { recursive: true });
  if (!so.length || so.includes(8)) {
    const [cor, relevo] = await pagina.evaluate(() => window.semear(15000));
    fs.writeFileSync(path.join(trabalho, 'recortes', 'gramado.png'), Buffer.from(cor.split(',')[1], 'base64'));
    fs.writeFileSync(path.join(trabalho, 'recortes', 'gramado_h.png'), Buffer.from(relevo.split(',')[1], 'base64'));
  }
  for (let linha = 0; linha < ARVORES.length; linha++) {
    if (so.length && !so.includes(linha)) continue;
    const arvore = ARVORES[linha], { quadros, lado, centro } = await pagina.evaluate(([a, l, h]) => window.fotografar(a, l, h), [arvore, LADOS, ALTURAS]);
    quadros.forEach((q, i) => fs.writeFileSync(path.join(trabalho, 'recortes', `${linha}_${i}.png`), Buffer.from(q.split(',')[1], 'base64')));
    fs.writeFileSync(path.join(trabalho, 'recortes', linha + '.txt'), [linha, arvore.tipo, lado.toFixed(4), centro.toFixed(4), arvore.modelo].join(' '));
  }
  await navegador.close();
  servidor.close();
})();
