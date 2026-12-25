// Gera os escudos, os uniformes e as taças do jogo a partir dos desenhos vetoriais desta pasta.
//
//   npm i --prefix <pasta> @iconify-json/game-icons @fontsource/<fonte> (nomes em FONTS; o Playwright pode ser global)
//   node gerar.js <pasta> [saida] [escudos|uniformes|tacas]
const fs = require('fs'), path = require('path');
const mods = path.resolve(process.argv[2] || '.', 'node_modules'), out = path.resolve(process.argv[3] || path.join(__dirname, '../../assets')), only = process.argv[4];
const { chromium } = (() => { try { return require(path.join(mods, 'playwright')); } catch (e) { return require('playwright'); } })();
const FONTS = {'oswald': 'Oswald', 'cinzel': 'Cinzel', 'unifrakturcook': 'UnifrakturCook', 'uncial-antiqua': 'Uncial Antiqua', 'noto-serif-jp': 'Noto Serif JP', 'noto-sans-kr': 'Noto Sans KR',
  'noto-serif-sc': 'Noto Serif SC', 'amiri': 'Amiri', 'noto-serif-hebrew': 'Noto Serif Hebrew', 'noto-serif-devanagari': 'Noto Serif Devanagari', 'kanit': 'Kanit', 'limelight': 'Limelight',
  'playfair-display': 'Playfair Display', 'bebas-neue': 'Bebas Neue', 'pacifico': 'Pacifico', 'righteous': 'Righteous', 'montserrat': 'Montserrat', 'orbitron': 'Orbitron', 'josefin-sans': 'Josefin Sans',
  'anton': 'Anton', 'lobster': 'Lobster', 'marcellus-sc': 'Marcellus SC', 'saira-condensed': 'Saira Condensed'};
const LOGOS = {amsterdam: 'amsterdam_total'};
const SHIRTS = {amsterdam: 'amsterdan', tehran: 'theran'};

(async () => {
  const icons = JSON.parse(fs.readFileSync(path.join(mods, '@iconify-json/game-icons/icons.json'))).icons;
  const source = ['escudos.js', 'uniformes.js', 'tacas.js'].filter(f => fs.existsSync(path.join(__dirname, f))).map(f => fs.readFileSync(path.join(__dirname, f), 'utf8')).join('\n');
  const names = [...new Set([...source.matchAll(/(?:icon|tone|cast)\('([a-z0-9-]+)'|glyph: '([a-z0-9-]+)'/g)].map(m => m[1] || m[2]))];
  for (const n of names) if (!icons[n]) throw new Error('Ícone inexistente: ' + n);
  const css = Object.keys(FONTS).flatMap(p => ['400', '700'].map(w => path.join(mods, '@fontsource', p, w + '.css')).filter(fs.existsSync)
    .map(f => fs.readFileSync(f, 'utf8').replace(/url\(\.\/files\//g, `url(file://${path.join(mods, '@fontsource', p, 'files')}/`))).join('\n');
  const page = path.join(mods, '..', 'folha.html');
  fs.writeFileSync(page, `<!doctype html><meta charset="utf-8"><style>${css} body{margin:0;background:transparent}</style><body></body>`);
  const browser = await chromium.launch();
  const tab = await browser.newPage({viewport: {width: 1000, height: 1100}});
  tab.on('pageerror', e => { console.error(e); process.exitCode = 1; });
  await tab.goto('file://' + page);
  await tab.addScriptTag({content: `const ICONS=${JSON.stringify(Object.fromEntries(names.map(n => [n, icons[n].body])))};\n${source}
    const DEFS='<defs><linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#f9e29a"/><stop offset=".35" stop-color="#d9a93f"/><stop offset=".6" stop-color="#fbe9ad"/><stop offset="1" stop-color="#a87419"/></linearGradient><linearGradient id="silver" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset=".4" stop-color="#aeb8c4"/><stop offset=".62" stop-color="#f4f7fa"/><stop offset="1" stop-color="#7c8896"/></linearGradient><linearGradient id="sheen" x1="0" y1="0" x2=".35" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".20"/><stop offset=".45" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".22"/></linearGradient></defs>';
    window.shot=async(html)=>{document.body.innerHTML=html;const f=document.body.innerText;await Promise.all([...document.fonts].map(()=>0));await document.fonts.ready;
      await Promise.all([...new Set([...document.querySelectorAll('text')].map(t=>t.getAttribute('font-family')))].flatMap(n=>['400','700'].map(w=>document.fonts.load(w+' 40px "'+n+'"',f).catch(()=>0))));
      await Promise.all([...document.querySelectorAll('image')].map(i=>i.decode?i.decode().catch(()=>0):0));await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));};`});
  const save = async (html, w, h, file) => { await tab.setViewportSize({width: w, height: h}); await tab.evaluate(h => shot(h), html); await tab.screenshot({path: file, omitBackground: true, clip: {x: 0, y: 0, width: w, height: h}}); };
  const keys = await tab.evaluate(() => Object.keys(ESCUDOS));
  const logo = k => path.join(out, (LOGOS[k] || k) + '.png');
  if (!only || only === 'escudos') for (const k of keys) {
    const body = await tab.evaluate(k => DEFS + ESCUDOS[k](), k);
    await save(`<svg xmlns="http://www.w3.org/2000/svg" width="640" height="640" viewBox="-10 -40 1020 1040">${body}</svg>`, 640, 640, logo(k));
  }
  if (!only || only === 'uniformes') if (await tab.evaluate(() => typeof UNIFORMES !== 'undefined')) for (const k of keys) {
    const data = 'data:image/png;base64,' + fs.readFileSync(logo(k)).toString('base64');
    const body = await tab.evaluate(([k, d]) => DEFS + uniforme(UNIFORMES[k], d), [k, data]);
    await save(`<svg xmlns="http://www.w3.org/2000/svg" width="640" height="700" viewBox="0 0 640 700">${body}</svg>`, 640, 700, path.join(out, `uniforme_${SHIRTS[k] || k}.png`));
  }
  if (!only || only === 'tacas') if (await tab.evaluate(() => typeof TACAS !== 'undefined')) for (const k of await tab.evaluate(() => Object.keys(TACAS))) {
    const body = await tab.evaluate(k => DEFS + TACAS[k](), k);
    fs.mkdirSync(path.join(out, 'trofeus'), {recursive: true});
    await save(`<svg xmlns="http://www.w3.org/2000/svg" width="480" height="600" viewBox="0 0 400 500">${body}</svg>`, 480, 600, path.join(out, 'trofeus', k + '.png'));
  }
  await browser.close();
})();
