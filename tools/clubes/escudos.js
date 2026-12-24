// Desenho vetorial dos 30 escudos. Cada um tem silhueta, letra e símbolo da sua região.
const P = {
  circle: r => `M${500 - r},500a${r},${r} 0 1 0 ${2 * r},0a${r},${r} 0 1 0 ${-2 * r},0Z`,
  oval: 'M500,50C730,50 850,260 850,500S730,950 500,950S150,740 150,500S270,50 500,50Z',
  heater: 'M120,100H880V520C880,740 700,870 500,950C300,870 120,740 120,520Z',
  swiss: 'M110,150Q320,160 500,70Q680,160 890,150V500C890,740 700,880 500,950C300,880 110,740 110,500Z',
  french: 'M120,90H880V750Q880,850 780,850H610Q530,855 500,940Q470,855 390,850H220Q120,850 120,750Z',
  spanish: 'M130,90H870V580A370,370 0 0 1 130,580Z',
  hex: 'M500,50L890,275V725L500,950L110,725V275Z',
  arch: 'M500,45C620,190 880,240 880,470V810Q880,930 760,930H240Q120,930 120,810V470C120,240 380,190 500,45Z',
  baroque: 'M165,95Q330,150 500,80Q670,150 835,95Q905,205 855,330Q905,560 820,700Q720,870 500,945Q280,870 180,700Q95,560 145,330Q95,205 165,95Z',
  deco: 'M390,45H610L640,110H740L770,175H850V690L500,950L150,690V175H230L260,110H360Z',
  gable: 'M430,45H570V115H650V185H730V255H810V325H880V560C880,760 700,880 500,950C300,880 120,760 120,560V325H190V255H270V185H350V115H430Z',
  seal: 'M190,90H810Q910,90 910,190V810Q910,910 810,910H190Q90,910 90,810V190Q90,90 190,90Z',
  gate: 'M120,90H230V160H330V90H440V160H560V90H670V160H770V90H880V640C880,800 700,890 500,950C300,890 120,800 120,640Z',
  steps: 'M340,60H660V140H760V240H860V340H930V660H860V760H760V860H660V940H340V860H240V760H140V660H70V340H140V240H240V140H340Z',
  badge: 'M500,45Q590,120 700,105Q790,95 850,60Q930,190 880,330Q850,430 885,560Q900,780 500,955Q100,780 115,560Q150,430 120,330Q70,190 150,60Q210,95 300,105Q410,120 500,45Z',
  garuda: 'M500,60L900,200L840,640Q760,850 500,950Q240,850 160,640L100,200Z',
  thai: 'M500,30Q540,130 650,150Q800,170 870,120Q850,260 890,380Q930,560 800,720Q680,850 500,965Q320,850 200,720Q70,560 110,380Q150,260 130,120Q200,170 350,150Q460,130 500,30Z',
  organic: 'M500,55Q610,35 690,110Q810,120 850,230Q940,310 905,430Q950,560 860,650Q830,780 710,820Q620,930 500,945Q380,930 290,820Q170,780 140,650Q50,560 95,430Q60,310 150,230Q190,120 310,110Q390,35 500,55Z',
  cartouche: 'M300,50H700Q880,50 880,230V700Q880,850 730,850H270Q120,850 120,700V230Q120,50 300,50ZM150,875H850V945H150Z'
};
const polar = (n, rs, cx = 500, cy = 500, a0 = -90) => Array.from({length: n}, (_, i) => {
  const a = (a0 + 360 * i / n) * Math.PI / 180, r = rs[i % rs.length];
  return `${(cx + r * Math.cos(a)).toFixed(1)},${(cy + r * Math.sin(a)).toFixed(1)}`;
});
const star = (cx, cy, r, fill, n = 5, k = .4, a = -90) => `<polygon points="${polar(2 * n, [r, r * k], cx, cy, a).join(' ')}" fill="${fill}"/>`;
P.octagram = 'M' + polar(16, [455, 372]).join('L') + 'Z';
P.scallop = (() => { const p = polar(24, [425]); let d = 'M' + p[0]; for (let i = 1; i <= 24; i++) d += `A58,58 0 0 1 ${p[i % 24]}`; return d + 'Z'; })();
P.sakura = (() => { let d = ''; const t = (a, r) => { a = (a - 90) * Math.PI / 180; return `${(500 + r * Math.cos(a)).toFixed(1)},${(505 + r * Math.sin(a)).toFixed(1)}`; };
  for (let i = 0; i < 5; i++) { const a = 72 * i; d += `${i ? 'L' : 'M'}${t(a - 36, 330)}C${t(a - 36, 420)} ${t(a - 22, 475)} ${t(a - 8, 470)}L${t(a, 435)}L${t(a + 8, 470)}C${t(a + 22, 475)} ${t(a + 36, 420)} ${t(a + 36, 330)}`; } return d + 'Z'; })();

const GOLD = 'url(#gold)', SILVER = 'url(#silver)';
let uid = 0;
/** Contornos concêntricos: [cor, espessura] do mais externo ao mais interno, e o miolo recortado. */
function crest(path, rings, fill, inner, over = '') {
  const id = 'c' + uid++;
  return `<clipPath id="${id}"><path d="${path}"/></clipPath>`
    + rings.map(([c, w]) => `<path d="${path}" fill="${c}" stroke="${c}" stroke-width="${w}" stroke-linejoin="round"/>`).join('')
    + `<g clip-path="url(#${id})"><path d="${path}" fill="${fill}"/>${inner}<path d="${path}" fill="url(#sheen)"/>`
    + `<path d="${path}" fill="none" stroke="#000" stroke-opacity=".28" stroke-width="16"/></g>${over}`;
}
const text = (t, x, y, size, fill, font, extra = '') => `<text x="${x}" y="${y}" font-size="${size}" fill="${fill}" font-family="${font}" text-anchor="middle" ${extra}>${t}</text>`;
function arc(t, r, size, fill, font, bottom = false, extra = '', cy = 500, cx = 500) {
  const id = 'a' + uid++;
  const d = bottom ? `M${cx - r},${cy}A${r},${r} 0 0 0 ${cx + r},${cy}` : `M${cx - r},${cy}A${r},${r} 0 0 1 ${cx + r},${cy}`;
  return `<path id="${id}" d="${d}" fill="none"/><text font-size="${size}" fill="${fill}" font-family="${font}" text-anchor="middle" ${extra}><textPath href="#${id}" startOffset="50%">${t}</textPath></text>`;
}
const icon = (name, cx, cy, size, fill, extra = '') => `<svg x="${cx - size / 2}" y="${cy - size / 2}" width="${size}" height="${size}" viewBox="0 0 512 512" ${extra}>${ICONS[name].replace(/currentColor|#fff(fff)?/gi, fill)}</svg>`;
const stripes = (n, colors, x0 = 0, x1 = 1000) => Array.from({length: n}, (_, i) => `<rect x="${x0 + (x1 - x0) * i / n}" y="0" width="${(x1 - x0) / n + 1}" height="1000" fill="${colors[i % colors.length]}"/>`).join('');
const wave = (y, amp, len, fill, h = 1000) => { let d = `M-100,${y}`; for (let x = -100; x < 1100; x += len) d += `q${len / 4},${-amp} ${len / 2},0t${len / 2},0`; return `<path d="${d}V${y + h}H-100Z" fill="${fill}"/>`; };
const ribbon = (y, w, h, fill, dark, t, size, tf, font, extra = '') => `<path d="M${500 - w / 2 - 60},${y + 26}h110v${h}h-110l34,${-h / 2}Z M${500 + w / 2 + 60},${y + 26}h-110v${h}h110l-34,${-h / 2}Z" fill="${dark}"/><rect x="${500 - w / 2}" y="${y}" width="${w}" height="${h}" fill="${fill}"/><rect x="${500 - w / 2}" y="${y + 7}" width="${w}" height="3" fill="${tf}" opacity=".45"/><rect x="${500 - w / 2}" y="${y + h - 10}" width="${w}" height="3" fill="${tf}" opacity=".45"/>${text(t, 500, y + h / 2 + size * .36, size, tf, font, extra)}`;
const rays = (cx, cy, n, r0, r1, w, fill, a0 = 0, wavy = false) => Array.from({length: n}, (_, i) => {
  const d = wavy && i % 2 ? `M${-w},${-r0}q${w * 1.6},${-(r1 - r0) / 3} 0,${-(r1 - r0) / 1.6}q${w * .2},${-(r1 - r0) / 6} ${w * 1.2},${-(r1 - r0) / 3.2}q${w * .3},${(r1 - r0) / 3} ${w * .2},${(r1 - r0) / 2}q${w * 1.2},${(r1 - r0) / 4} ${w * .6},${(r1 - r0) / 2.2}Z` : `M${-w},${-r0}L0,${-r1}L${w},${-r0}Z`;
  return `<path transform="translate(${cx} ${cy}) rotate(${a0 + 360 * i / n})" d="${d}" fill="${fill}"/>`; }).join('');
const ball = (cx, cy, r, a = '#fff', b = '#1a1a1a') => `<circle cx="${cx}" cy="${cy}" r="${r}" fill="${a}" stroke="${b}" stroke-width="${r * .07}"/>`
  + `<polygon points="${polar(5, [r * .36], cx, cy).join(' ')}" fill="${b}"/>` + Array.from({length: 5}, (_, i) => { const q = (-90 + 72 * i) * Math.PI / 180, x = Math.cos(q), y = Math.sin(q), t = q + .32, u = q - .32;
    return `<path d="M${cx + x * r * .36},${cy + y * r * .36}L${cx + x * r * .72},${cy + y * r * .72}" stroke="${b}" stroke-width="${r * .07}"/><polygon points="${cx + x * r * .68},${cy + y * r * .68} ${cx + Math.cos(t) * r * .8},${cy + Math.sin(t) * r * .8} ${cx + Math.cos(q + .2) * r * .97},${cy + Math.sin(q + .2) * r * .97} ${cx + Math.cos(q - .2) * r * .97},${cy + Math.sin(q - .2) * r * .97} ${cx + Math.cos(u) * r * .8},${cy + Math.sin(u) * r * .8}" fill="${b}"/>`; }).join('');
const ringText = (r, w, fill) => `<circle cx="500" cy="500" r="${r}" fill="none" stroke="${fill}" stroke-width="${w}"/>`;
const pattern = (w, h, body, extra = '') => { const id = 'p' + uid++; return [`url(#${id})`, `<pattern id="${id}" width="${w}" height="${h}" patternUnits="userSpaceOnUse" ${extra}>${body}</pattern>`]; };
const S = s => `letter-spacing="${s}"`, B = 'font-weight="700"';

const ESCUDOS = {
  santos() { // Litoral paulista: ondas, farol e bola como sol nascente.
    return crest(P.circle(420), [['#0b0b0c', 60], [GOLD, 34], ['#0b0b0c', 14]], '#0b0b0c',
      `<circle cx="500" cy="500" r="292" fill="#fff"/>${rays(500, 520, 32, 120, 330, 9, '#d8b45a', 5)}${ball(500, 455, 128)}
       <clipPath id="sa"><circle cx="500" cy="500" r="292"/></clipPath><g clip-path="url(#sa)">${wave(545, 60, 260, '#0b0b0c')}${wave(600, 60, 260, '#fff')}${wave(632, 60, 260, '#0b0b0c')}${wave(686, 50, 260, '#c79b36')}${wave(718, 50, 260, '#0b0b0c')}</g>
       ${ringText(292, 12, GOLD)}${arc('SANTOS ATLÂNTICO', 322, 78, '#fff', 'Montserrat', false, B + S(3))}${arc('FUTEBOL CLUBE', 378, 60, '#e7c56a', 'Montserrat', true, B + S(8))}${star(160, 545, 24, '#e7c56a')}${star(840, 545, 24, '#e7c56a')}`);
  },
  rio() { // Pão de Açúcar, bondinho e o calçadão de Copacabana.
    return crest(P.french, [['#3d0912', 60], [GOLD, 34], ['#3d0912', 12]], '#7d1424',
      `<rect y="235" width="1000" height="800" fill="#f2a33a"/><rect y="235" width="1000" height="170" fill="#e8743b" opacity=".55"/><circle cx="500" cy="420" r="105" fill="#ffe9ae"/>
       <path d="M90,640C160,560 210,560 270,600C330,520 380,500 430,560C470,600 520,600 560,560C590,380 650,300 700,300C770,300 800,430 830,600L920,650V720H90Z" fill="#14323f"/><path d="M700,300C770,300 800,430 830,600L760,640C770,480 750,360 700,300Z" fill="#2b5a68"/>
       <path d="M300,560L690,318" stroke="#fff" stroke-width="6"/><rect x="455" y="462" width="72" height="42" rx="12" fill="#fff"/><path d="M490,440V464" stroke="#fff" stroke-width="7"/>
       <rect y="630" width="1000" height="60" fill="#1f6f8b"/><rect y="675" width="1000" height="400" fill="#fff"/>${[0, 1, 2, 3].map(i => `<path d="M-60,${716 + i * 62}q70,-58 140,0t140,0t140,0t140,0t140,0t140,0t140,0t140,0v30q-70,58 -140,0t-140,0t-140,0t-140,0t-140,0t-140,0t-140,0t-140,0Z" fill="#111"/>`).join('')}
       <rect y="222" width="1000" height="16" fill="${GOLD}"/>${text('RIO IMPERIAL', 500, 200, 100, '#fff', 'Bebas Neue', S(8))}`, icon('imperial-crown', 500, 34, 140, GOLD));
  },
  milano() { // Oval italiano, listras e as agulhas do Duomo.
    const spire = (x, h, w) => `<path d="M${x - w},700V${700 - h}L${x},${700 - h - w * 2.6}L${x + w},${700 - h}V700Z"/>`;
    return crest(P.oval, [['#120d10', 60], [GOLD, 36], ['#120d10', 14]], '#120d10',
      `<rect y="330" width="1000" height="420" fill="#fff"/>${stripes(11, ['#a3132a', '#17131a'], 130, 870)}<rect width="1000" height="318" fill="#120d10"/><rect y="722" width="1000" height="300" fill="#120d10"/>
       <g fill="#f6efe0" stroke="#17131a" stroke-width="5">${spire(270, 95, 20)}${spire(730, 95, 20)}${spire(335, 160, 20)}${spire(665, 160, 20)}${spire(405, 235, 21)}${spire(595, 235, 21)}${spire(500, 320, 24)}<path d="M250,722V640L500,455L750,640V722Z"/></g>
       <g fill="#a3132a"><path d="M462,722V655Q500,600 538,655V722Z"/><path d="M345,722V672Q370,640 395,672V722ZM605,722V672Q630,640 655,672V722Z"/><circle cx="500" cy="560" r="25"/></g>
       <rect y="312" width="1000" height="12" fill="${GOLD}"/><rect y="722" width="1000" height="12" fill="${GOLD}"/>${text('MILANO', 500, 278, 122, '#fff', 'Playfair Display', 'font-weight="700" ' + S(2))}${text('CALCIO', 500, 826, 86, '#e7c56a', 'Playfair Display', B + S(10))}
       <rect x="440" y="858" width="40" height="26" fill="#1d8a4e"/><rect x="480" y="858" width="40" height="26" fill="#fff"/><rect x="520" y="858" width="40" height="26" fill="#c8202f"/>${star(500, 130, 34, GOLD)}`);
  },
  bavaria() { // Losangos da Baviera, letra gótica e as torres da Frauenkirche.
    const [f, d] = pattern(110, 170, '<rect width="110" height="170" fill="#fff"/><path d="M55,0L110,85L55,170L0,85Z" fill="#1f63b5"/>', 'patternTransform="rotate(18)"');
    const tower = x => `<path d="M${x - 46},690V430H${x + 46}V690Z" fill="#f4ead6"/><path d="M${x - 54},432Q${x - 60},352 ${x},336Q${x + 60},352 ${x + 54},432Z" fill="#2f8f6d"/><path d="M${x},340V292" stroke="#e0b64f" stroke-width="9"/><circle cx="${x}" cy="296" r="10" fill="#e0b64f"/><rect x="${x - 15}" y="455" width="30" height="60" rx="15" fill="#0c2b57"/><rect x="${x - 15}" y="545" width="30" height="60" rx="15" fill="#0c2b57"/>`;
    return d + crest(P.circle(420), [['#0a2247', 60], [SILVER, 34], ['#0a2247', 14]], '#0c2b57',
      `<circle cx="500" cy="500" r="290" fill="${f}"/><circle cx="500" cy="500" r="290" fill="none" stroke="${SILVER}" stroke-width="14"/><g stroke="#0a2247" stroke-width="8" stroke-linejoin="round">${tower(415)}${tower(585)}<path d="M350,690V585L500,520L650,585V690Z" fill="#c8202f"/></g><path d="M478,690V640Q500,612 522,640V690Z" fill="#0a2247"/><path d="M225,690H775V712H225Z" fill="#0a2247"/>
       ${arc('Bavaria München', 316, 104, '#fff', 'UnifrakturCook', false, B)}${arc('FUSSBALL', 382, 58, '#cfe0f5', 'Oswald', true, B + S(18))}${star(166, 560, 22, '#cfe0f5', 4, .35)}${star(834, 560, 22, '#cfe0f5', 4, .35)}`);
  },
  manchester() { // Abelha operária num alvéolo, com a engrenagem das fábricas.
    const [f, d] = pattern(104, 180, '<path d="M52,0L104,30V90L52,120L0,90V30ZM0,90L52,120V180M104,90L52,120" fill="none" stroke="#7a1420" stroke-width="7"/>');
    return d + crest(P.hex, [['#2b2d33', 60], [GOLD, 34], ['#2b2d33', 14]], '#a81c2c',
      `<rect width="1000" height="1000" fill="${f}"/>${icon('big-gear', 500, 505, 520, '#2b2d33')}<circle cx="500" cy="505" r="168" fill="#f3c74f"/>${icon('bee', 500, 500, 340, '#1b1c20')}
       ${text('MANCHESTER', 500, 245, 100, '#fff', 'Bebas Neue', S(5))}${text('ALBION', 500, 838, 100, '#f3c74f', 'Bebas Neue', S(12))}`);
  },
  london() { // Tower Bridge sobre o Tâmisa e a coroa da realeza.
    return crest(P.heater, [['#24104a', 60], [SILVER, 36], ['#24104a', 14]], '#4b1f8f',
      `<path d="M500,0H1000V1000H500Z" fill="#3c1677"/><rect width="1000" height="262" fill="#24104a"/><rect y="256" width="1000" height="12" fill="${SILVER}"/>${text('LONDON', 500, 212, 126, '#fff', 'Cinzel', B + S(4))}
       ${icon('tower-bridge', 500, 500, 500, '#f2eefc')}${wave(704, 22, 170, '#9c84d6')}${wave(742, 22, 170, '#24104a')}${text('ROYALS', 500, 836, 74, '#f0cf72', 'Cinzel', B + S(4))}`, icon('queen-crown', 500, 46, 150, GOLD));
  },
  amsterdam() { // Fachada em degraus dos canais, moinho e as três cruzes da cidade.
    const x = (cx, cy, s) => `<path transform="translate(${cx} ${cy}) rotate(45)" d="M${-s},${-s * .3}H${-s * .3}V${-s}H${s * .3}V${-s * .3}H${s}V${s * .3}H${s * .3}V${s}H${-s * .3}V${s * .3}H${-s}Z" fill="#fff"/>`;
    return crest(P.gable, [['#1c1c1f', 60], ['#fff', 34], ['#1c1c1f', 12]], '#f06a12',
      `<rect x="395" width="210" height="1000" fill="#1c1c1f"/>${x(500, 150, 42)}${x(500, 255, 42)}${x(500, 360, 42)}<rect y="425" width="1000" height="600" fill="#f06a12"/><rect y="418" width="1000" height="10" fill="#fff"/>
       <circle cx="500" cy="580" r="142" fill="#fff"/>${icon('windmill', 500, 575, 236, '#1c1c1f')}${wave(726, 18, 150, '#fff')}${wave(742, 18, 150, '#1c1c1f')}${text('AMSTERDÃ', 274, 396, 41, '#fff', 'Josefin Sans', B, )}${text('1969', 738, 396, 46, '#fff', 'Josefin Sans', B + S(6))}${text('TOTAL', 500, 846, 92, '#fff', 'Josefin Sans', B + S(8))}`);
  },
  madrid() { // Escudo ibérico com o castelo de Castela e a borda de estrelas.
    return crest(P.spanish, [['#241a3d', 60], [GOLD, 38], ['#241a3d', 14]], '#fff',
      `<path d="M0,0H1000V240H0Z" fill="#241a3d"/><path d="M0,240H1000V1000H0Z" fill="#fbf8f0"/><path d="M130,1000L870,250V480L350,1000Z" fill="#5b3a94"/>${icon('castle', 500, 480, 400, '#c3922e')}
       <rect y="236" width="1000" height="12" fill="${GOLD}"/>${text('MADRID', 500, 206, 120, '#fff', 'Cinzel', B + S(6))}<path d="M130,690H870V790H130Z" fill="#241a3d"/>${text('CASTILLA', 500, 768, 78, '#f0cf72', 'Cinzel', B + S(4))}${[-2, -1, 0, 1, 2].map(i => star(500 + i * 76, 852 - Math.abs(i) * 14, 24, '#c3922e')).join('')}`, icon('jewel-crown', 500, 40, 170, GOLD));
  },
  barcelona() { // Contorno orgânico, mosaico de cacos e o sol sobre o Mediterrâneo.
    let tiles = ''; const col = ['#f2b632', '#e4572e', '#f7d774', '#d7263d', '#ef8e3b']; let s = 7; const R = () => (s = s * 16807 % 2147483647) / 2147483647;
    for (let i = 0; i < 22; i++) for (let k = 0; k < 4; k++) { const a = i * 360 / 22, r0 = 128 + k * 66, r1 = r0 + 62, p = (q, r) => { q = (q - 90) * Math.PI / 180; return `${500 + r * Math.cos(q)},${470 + r * Math.sin(q)}`; }; tiles += `<polygon points="${p(a + 1 + R() * 2, r0)} ${p(a + 14.5, r0 + 4)} ${p(a + 15 - R() * 2, r1)} ${p(a + 1, r1 - R() * 7)}" fill="${col[Math.floor(R() * 5)]}"/>`; }
    return crest(P.organic, [['#10264d', 60], [GOLD, 34], ['#10264d', 12]], '#8f1230',
      `${stripes(9, ['#8f1230', '#17479b'])}<circle cx="500" cy="470" r="392" fill="#10264d"/><circle cx="500" cy="470" r="118" fill="#fbe08a"/>${tiles}${icon('soccer-ball', 500, 470, 190, '#10264d')}
       ${wave(545, 40, 210, '#1c8fb0')}${wave(592, 40, 210, '#0f6a92')}${wave(638, 40, 210, '#10264d')}${text('BARCELONA', 500, 752, 98, '#fff', 'Righteous', S(2))}${text('MEDITERRÂNEO', 500, 812, 44, '#fbe08a', 'Righteous', S(3))}`);
  },
  budapest() { // Contorno barroco, tricolor e a Ponte das Correntes sobre o Danúbio.
    return crest(P.baroque, [['#0d2f22', 60], [GOLD, 36], ['#0d2f22', 14]], '#fff',
      `<rect width="1000" height="330" fill="#b81f30"/><rect y="322" width="1000" height="10" fill="${GOLD}"/><rect y="330" width="1000" height="330" fill="#fbf7ea"/><g fill="none" stroke="#0d2f22" stroke-width="13"><path d="M80,470Q200,470 318,398Q500,650 682,398Q800,470 920,470"/><path d="${[160, 215, 265, 365, 410, 455, 500, 545, 590, 635, 735, 785, 840].map(x => { const y = x < 318 ? 470 - (x - 80) * .24 : x > 682 ? 470 - (920 - x) * .24 : 524 - Math.pow((x - 500) / 182, 2) * 122; return `M${x},${y}V600`; }).join('')}" stroke-width="7"/></g><rect x="60" y="592" width="880" height="26" fill="#0d2f22"/><g fill="#0d2f22">${[318, 682].map(x => `<path d="M${x - 46},690V392H${x + 46}V690H${x + 20}V500Q${x},462 ${x - 20},500V690Z"/><rect x="${x - 56}" y="376" width="112" height="22"/>`).join('')}</g><rect y="640" width="1000" height="400" fill="#17603f"/>${wave(660, 22, 180, '#7cc3d6')}${wave(700, 22, 180, '#17603f')}${wave(730, 18, 180, '#7cc3d6')}${wave(752, 18, 180, '#0d2f22')}
       ${text('BUDAPEST', 500, 278, 112, '#fff', 'Marcellus SC', B + S(3))}${text('DANUBE', 500, 846, 76, '#f0cf72', 'Marcellus SC', B + S(6))}`, icon('crown', 500, 44, 130, GOLD));
  },
  lisboa() { // Caravela emoldurada por azulejos.
    const [f, d] = pattern(96, 96, '<rect width="96" height="96" fill="#fff"/><path d="M48,6Q56,40 90,48Q56,56 48,90Q40,56 6,48Q40,40 48,6Z" fill="#1c5fa8"/><path d="M0,0L22,0L0,22ZM96,0V22L74,0ZM0,96V74L22,96ZM96,96H74L96,74Z" fill="#1c5fa8"/><circle cx="48" cy="48" r="8" fill="#fff"/>');
    const inner = 'M240,190H760V570A260,260 0 0 1 240,570Z';
    return d + crest(P.spanish, [['#073b45', 60], [GOLD, 34], ['#073b45', 12]], f,
      `<path d="${inner}" fill="#0b5563" stroke="${GOLD}" stroke-width="14"/><clipPath id="li"><path d="${inner}"/></clipPath><g clip-path="url(#li)"><circle cx="610" cy="350" r="78" fill="#f7d774"/>${icon('caravel', 500, 420, 420, '#fdfaf0')}${wave(590, 30, 170, '#58b7bd')}${wave(630, 30, 170, '#0b7480')}${wave(674, 30, 170, '#073b45')}</g>`,
      ribbon(690, 640, 112, '#fdfaf0', '#b98a2a', 'LISBOA', 92, '#073b45', 'Marcellus SC', B + S(12)) + text('ATLÂNTICA', 500, 884, 58, '#fff', 'Marcellus SC', B + S(6) + 'stroke="#073b45" stroke-width="18" paint-order="stroke"'));
  },
  buenosaires() { // Elipse platina com o Sol de Mayo e filete porteño.
    return crest(P.oval, [['#0d2546', 60], [GOLD, 36], ['#0d2546', 14]], '#74b6e6',
      `<rect y="336" width="1000" height="304" fill="#fff"/>${rays(500, 487, 32, 86, 200, 12, '#c98d16', 0, true)}<circle cx="500" cy="487" r="94" fill="#f3b72f" stroke="#a86f0a" stroke-width="8"/><g fill="none" stroke="#a86f0a" stroke-width="7" stroke-linecap="round"><path d="M455,470q18,-14 34,0M511,470q18,-14 34,0M500,470v32M478,524q22,18 44,0"/></g>
       <path d="M0,640H1000V1000H0Z" fill="#0d2546"/><rect y="636" width="1000" height="11" fill="${GOLD}"/>${text('BUENOS', 500, 212, 88, '#0d2546', 'Lobster', '')}${text('AIRES', 500, 300, 88, '#0d2546', 'Lobster', '')}${text('PLATA', 500, 754, 100, '#fff', 'Lobster', S(4))}<path d="M370,800q65,-34 130,0q65,34 130,0M400,832q50,24 100,0q50,-24 100,0" fill="none" stroke="#f3b72f" stroke-width="9" stroke-linecap="round"/><circle cx="500" cy="872" r="13" fill="#f3b72f"/>`);
  },
  montevideo() { // A fortaleza do Cerro, seu farol e as listras do Prata.
    return crest(P.swiss, [['#0a1a2b', 60], ['#fff', 34], ['#0a1a2b', 14]], '#5fb1e3',
      `${stripes(9, ['#5fb1e3', '#fff'], 110, 890)}<path d="M0,0H1000V300Q500,240 0,300Z" fill="#0a1a2b"/>
       <path d="M330,430L60,300V390L330,455ZM670,430L940,300V390L670,455Z" fill="#f6d365"/><path d="M70,800Q300,585 500,575Q700,585 930,800V1000H70Z" fill="#0a1a2b"/>
       <path d="M300,640V520H340V545H380V520H420V545H460V520H540V545H580V520H620V545H660V520H700V640Z" fill="#f4efe2" stroke="#0a1a2b" stroke-width="8"/><path d="M455,520L468,395H532L545,520Z" fill="#f4efe2" stroke="#0a1a2b" stroke-width="8"/><rect x="456" y="368" width="88" height="34" fill="#f6d365" stroke="#0a1a2b" stroke-width="8"/><path d="M450,368L500,326L550,368Z" fill="#c8202f" stroke="#0a1a2b" stroke-width="8"/><path d="M470,640V600Q500,565 530,600V640Z" fill="#0a1a2b"/>
       ${text('MONTEVIDEO', 500, 238, 88, '#fff', 'Oswald', B + S(4))}${text('ORIENTAL', 500, 764, 82, '#8fd0f5', 'Oswald', B + S(6))}${wave(806, 14, 120, '#5fb1e3', 14)}${wave(846, 14, 120, '#fff', 12)}`);
  },
  paris() { // Placa art déco: torre, feixes de luz e letra de cartaz.
    return crest(P.deco, [['#0a1636', 60], [GOLD, 36], ['#0a1636', 14]], '#14265c',
      `${rays(500, 640, 26, 60, 900, 34, '#1f3a86', 0)}${rays(500, 640, 13, 60, 700, 9, '#d8b45a', 13.8)}<path d="M500,175C512,330 540,470 640,690H585C560,620 535,590 500,590S440,620 415,690H360C460,470 488,330 500,175Z" fill="#f7efd8" stroke="#0a1636" stroke-width="8"/><path d="M446,480H554V500H446ZM408,572H592V594H408ZM478,330H522V344H478Z" fill="#0a1636"/><circle cx="500" cy="168" r="17" fill="#f3c74f"/>
       <rect y="686" width="1000" height="400" fill="#0a1636"/><rect y="684" width="1000" height="10" fill="${GOLD}"/>${text('PARIS', 500, 786, 104, '#fff', 'Limelight', S(10))}${text('LUMIÈRE', 500, 838, 44, '#e7c56a', 'Limelight', S(6))}${star(500, 888, 20, '#c8202f')}`);
  },
  belfast() { // Estrela do norte cercada por trança celta.
    let knot = ''; const n = 24; for (const ph of [0, 1]) { let d = ''; for (let i = 0; i <= 240; i++) { const a = i / 240 * 2 * Math.PI, r = 252 + 24 * Math.sin(n / 2 * a + ph * Math.PI); d += `${i ? 'L' : 'M'}${(500 + r * Math.cos(a)).toFixed(1)},${(500 + r * Math.sin(a)).toFixed(1)}`; } knot += `<path d="${d}Z" fill="none" stroke="#06301e" stroke-width="26"/><path d="${d}Z" fill="none" stroke="#d9e6df" stroke-width="13"/>`; }
    return crest(P.circle(420), [['#06301e', 60], [SILVER, 34], ['#06301e', 14]], '#0c5c39',
      `<circle cx="500" cy="500" r="296" fill="#06301e"/>${knot}<circle cx="500" cy="500" r="214" fill="#0f7a4b"/>${star(500, 500, 130, '#a9c9b8', 4, .3, -45)}${star(500, 500, 206, '#fff', 4, .24)}${[0, 90, 180, 270].map(a => `<path transform="rotate(${a} 500 500)" d="M500,294L535,465L500,500Z" fill="#a9c9b8"/>`).join('')}${icon('shamrock', 500, 500, 96, '#0c5c39')}
       ${arc('Belfast', 322, 104, '#fff', 'Uncial Antiqua', false, S(4))}${arc('Northern Stars', 374, 70, '#d9e6df', 'Uncial Antiqua', true, S(1))}`);
  },
  tokyo() { // Emblema de família (mon) em flor, com o Fuji e o disco do sol.
    return crest(P.sakura, [['#1b1b22', 56], ['#fff', 34], ['#1b1b22', 10]], '#c3142d',
      `<circle cx="500" cy="505" r="300" fill="#fff"/><clipPath id="to"><circle cx="500" cy="505" r="288"/></clipPath><g clip-path="url(#to)"><circle cx="500" cy="420" r="150" fill="#c3142d"/><path d="M130,760L420,440Q500,400 580,440L870,760V900H130Z" fill="#1b1b22"/><path d="M420,440Q500,400 580,440L655,522L610,508L580,548L540,506L500,556L462,506L420,548L392,508L345,522Z" fill="#fff"/>${wave(640, 26, 150, '#fff')}${wave(660, 26, 150, '#1f4e79')}${wave(706, 26, 150, '#fff')}${wave(720, 26, 150, '#1b1b22')}</g><circle cx="500" cy="505" r="294" fill="none" stroke="#1b1b22" stroke-width="12"/>
       ${text('東京', 500, 150, 92, '#fff', 'Noto Serif JP', B)}`, ribbon(735, 640, 92, '#1b1b22', '#6d0a18', 'TOKYO', 80, '#fff', 'Josefin Sans', B + S(14)) + text('RISING SUN', 500, 880, 58, '#fff', 'Josefin Sans', B + S(8) + 'stroke="#1b1b22" stroke-width="20" paint-order="stroke"'));
  },
  seoul() { // Tigre sob o telhado de um palácio coreano.
    const roof = 'M70,300Q190,290 250,190Q500,225 750,190Q810,290 930,300Q860,330 830,360H170Q140,330 70,300Z';
    return crest('M170,250H830V620C830,790 680,880 500,950C320,880 170,790 170,620Z', [['#0b1d45', 60], [GOLD, 34], ['#0b1d45', 14]], '#17409c',
      `<path d="M500,0H1000V1000H500Z" fill="#c3202f"/>${icon('tiger-head', 500, 545, 400, '#0b1d45')}${icon('tiger-head', 500, 536, 392, '#fff')}`,
      `<path d="${roof}" fill="#0b1d45" stroke="#0b1d45" stroke-width="44" stroke-linejoin="round"/><path d="${roof}" fill="#1f6e5a" stroke="${GOLD}" stroke-width="14" stroke-linejoin="round"/>${Array.from({length: 13}, (_, i) => `<path d="M${260 + i * 40},212L${200 + i * 50},345" stroke="#0b1d45" stroke-width="7" opacity=".55"/>`).join('')}<path d="M260,190Q500,226 740,190L730,160Q500,196 270,160Z" fill="#0b1d45"/>${text('서울', 500, 142, 92, '#fff', 'Noto Sans KR', B + 'stroke="#0b1d45" stroke-width="24" paint-order="stroke"')}${ribbon(742, 660, 96, '#fff', '#8a1420', 'SEOUL TIGERS', 74, '#0b1d45', 'Oswald', B + S(3))}`);
  },
  tehran() { // Estrela persa de azulejo (girih) com o leão ao centro.
    const [f, d] = pattern(120, 120, `<rect width="120" height="120" fill="#0d7a63"/><polygon points="${polar(16, [46, 34], 60, 60).join(' ')}" fill="none" stroke="#e9d9a6" stroke-width="5"/><path d="M0,0L26,26M120,0L94,26M0,120L26,94M120,120L94,94M60,0V14M60,106V120M0,60H14M106,60H120" stroke="#e9d9a6" stroke-width="5"/>`);
    return d + crest(P.octagram, [['#083f35', 56], [GOLD, 34], ['#083f35', 12]], f,
      `<circle cx="500" cy="500" r="306" fill="#083f35" stroke="${GOLD}" stroke-width="14"/><circle cx="500" cy="500" r="206" fill="#f7f1df"/><circle cx="500" cy="500" r="206" fill="none" stroke="#c8202f" stroke-width="12"/>${icon('lion', 500, 500, 330, '#083f35')}
       ${arc('تهران', 232, 88, '#f0cf72', 'Amiri', false, B)}${arc('TEHRAN LIONS', 284, 62, '#fff', 'Marcellus SC', true, B + S(2))}`);
  },
  baghdad() { // Muralha da Porta de Ishtar, zigurate e os dois rios.
    const [f, d] = pattern(90, 60, '<rect width="90" height="60" fill="#16469b"/><path d="M0,0H90M0,30H90M45,0V30M0,30V60M90,30V60" stroke="#0e2f70" stroke-width="5"/>');
    const zig = [[560, 610], [440, 545], [330, 480], [220, 415]].map(([w, y]) => `<rect x="${500 - w / 2}" y="${y}" width="${w}" height="66" fill="#e0b85c" stroke="#0a2150" stroke-width="7"/>`).join('');
    return d + crest(P.gate, [['#0a2150', 60], [GOLD, 34], ['#0a2150', 12]], f,
      `${star(500, 330, 88, '#fff', 8, .42)}<circle cx="500" cy="330" r="22" fill="#0a2150"/>${zig}<path d="M470,676V415H530V676Z" fill="#fff" stroke="#0a2150" stroke-width="7"/>${[0, 1, 2, 3, 4, 5, 6].map(i => `<path d="M472,${446 + i * 34}H528" stroke="#0a2150" stroke-width="5"/>`).join('')}${wave(676, 18, 150, '#4fb6d8')}${wave(700, 18, 150, '#0a2150')}${text('BAGHDAD', 500, 800, 90, '#fff', 'Marcellus SC', B + S(4))}${text('MESOPOTAMIA', 500, 858, 44, '#f0cf72', 'Marcellus SC', B + S(4))}${text('بغداد', 235, 330, 86, '#f0cf72', 'Amiri', B)}${text('بغداد', 765, 330, 86, '#f0cf72', 'Amiri', B)}`);
  },
  telaviv() { // Arquitetura Bauhaus da Cidade Branca, mar e constelação.
    return crest(P.circle(420), [['#0f3e78', 60], ['#fff', 36], ['#0f3e78', 14]], '#2a7fd0',
      `<rect width="1000" height="600" fill="#123f7c"/><circle cx="700" cy="370" r="62" fill="#ffd873"/>${star(270, 300, 34, '#fff')}${star(385, 205, 26, '#fff')}${star(520, 165, 34, '#fff')}${star(655, 215, 24, '#fff')}${star(330, 400, 20, '#fff')}
       <g fill="#fff"><path d="M330,650V390H590Q690,390 690,490V650Z"/></g><g fill="#123f7c"><path d="M330,440H606Q640,442 646,474H330ZM330,510H646V544H330ZM330,580H646V614H330Z"/></g><rect x="300" y="340" width="70" height="310" fill="#fff"/><g fill="#123f7c"><rect x="322" y="370" width="26" height="230"/></g>
       ${wave(650, 24, 190, '#6fc3ee')}${wave(686, 24, 190, '#fff')}${wave(704, 24, 190, '#0f3e78')}${text('TEL AVIV', 500, 806, 92, '#fff', 'Josefin Sans', B + S(5))}${text('STARS', 500, 872, 54, '#ffd873', 'Josefin Sans', B + S(12))}`);
  },
  mexico() { // Contorno em degraus de templo asteca e a Pedra do Sol.
    const greca = Array.from({length: 24}, (_, i) => `<path transform="rotate(${i * 15} 500 500)" d="M478,205V165H522V190H498V205Z" fill="#f0c04a"/>`).join('');
    return crest(P.steps, [['#062e1e', 56], [GOLD, 34], ['#062e1e', 12]], '#0e6b42',
      `<path d="M0,0H1000V1000H0Z" fill="#0e6b42"/><circle cx="500" cy="500" r="352" fill="#a81f2b" stroke="${GOLD}" stroke-width="12"/>${greca}${rays(500, 500, 8, 215, 330, 38, '#f7ecd2', 0)}${rays(500, 500, 8, 215, 296, 26, '#f0c04a', 22.5)}<circle cx="500" cy="500" r="226" fill="#062e1e" stroke="${GOLD}" stroke-width="10"/>${icon('aztec-calendar-sun', 500, 500, 440, '#f0c04a')}`,
      ribbon(700, 700, 104, '#f7ecd2', '#7c1420', 'MEXICO CITY', 88, '#062e1e', 'Anton', S(5)) + text('AZTECS', 500, 902, 88, '#fff', 'Anton', S(8) + 'stroke="#062e1e" stroke-width="22" paint-order="stroke"'));
  },
  cairo() { // Cartucho real com a máscara do faraó e as pirâmides.
    return crest(P.cartouche, [['#141210', 56], [GOLD, 34], ['#141210', 12]], '#141210',
      `<rect y="230" width="1000" height="440" fill="#d9a441"/><clipPath id="ca"><rect y="230" width="1000" height="440"/></clipPath><g clip-path="url(#ca)">${rays(500, 420, 40, 60, 700, 14, '#eec468')}</g><path d="M90,670L280,440L470,670ZM530,670L720,440L910,670Z" fill="#8c5f1a"/><path d="M280,440L470,670H330ZM720,440L910,670H770Z" fill="#5f3f0e"/>${icon('pharoah', 500, 460, 410, '#141210')}<rect y="222" width="1000" height="12" fill="${GOLD}"/><rect y="664" width="1000" height="12" fill="${GOLD}"/>
       ${text('القاهرة', 500, 178, 96, '#f0cf72', 'Amiri', B)}${text('CAIRO', 500, 764, 92, '#fff', 'Cinzel', B + S(12))}${text('PHARAOHS', 500, 826, 52, '#f0cf72', 'Cinzel', B + S(8))}`);
  },
  shanghai() { // Selo chinês com o dragão.
    const [f, d] = pattern(80, 80, '<path d="M0,40A40,40 0 0 1 80,40M14,40A26,26 0 0 1 66,40M28,40A12,12 0 0 1 52,40M-40,80A40,40 0 0 1 40,80M-26,80A26,26 0 0 1 26,80M40,80A40,40 0 0 1 120,80M54,80A26,26 0 0 1 106,80" fill="none" stroke="#8f0f18" stroke-width="5"/>');
    return d + crest(P.seal, [['#5c0a10', 60], [GOLD, 34], ['#5c0a10', 12]], '#c5161f',
      `<rect width="1000" height="1000" fill="${f}"/><path d="M150,210V150H210M790,150H850V210M150,790V850H210M790,850H850V790" fill="none" stroke="#f0c04a" stroke-width="16"/><circle cx="500" cy="440" r="262" fill="#5c0a10" stroke="${GOLD}" stroke-width="14"/>${icon('spiked-dragon-head', 500, 440, 400, '#f6cf5e')}
       ${text('上', 212, 330, 104, '#fff', 'Noto Serif SC', B)}${text('海', 788, 330, 104, '#fff', 'Noto Serif SC', B)}<rect x="90" y="700" width="820" height="150" fill="#5c0a10"/><rect x="90" y="696" width="820" height="8" fill="${GOLD}"/><rect x="90" y="846" width="820" height="8" fill="${GOLD}"/>${text('SHANGHAI', 500, 778, 80, '#fff', 'Oswald', B + S(14))}${text('DRAGONS', 500, 834, 50, '#f6cf5e', 'Oswald', B + S(16))}`);
  },
  sidney() { // Cruzeiro do Sul sobre a Opera House e a baía.
    const sail = (x, y, w, h) => `<path d="M${x},${y}C${x + w * .1},${y - h * .6} ${x + w * .5},${y - h} ${x + w},${y - h}C${x + w * .85},${y - h * .5} ${x + w * .9},${y - h * .2} ${x + w},${y}Z"/>`;
    return crest(P.heater, [['#07183a', 60], [GOLD, 34], ['#07183a', 14]], '#12336f',
      `<rect y="560" width="1000" height="500" fill="#0c2250"/>${star(500, 170, 40, '#fff', 7, .45)}${star(500, 470, 46, '#fff', 7, .45)}${star(385, 320, 38, '#fff', 7, .45)}${star(620, 285, 38, '#fff', 7, .45)}${star(568, 372, 22, '#fff', 5, .45)}
       <g fill="#fff" stroke="#07183a" stroke-width="8" stroke-linejoin="round">${sail(215, 640, 170, 130)}${sail(320, 640, 210, 190)}${sail(455, 640, 170, 135)}<g transform="translate(1000 0) scale(-1 1)">${sail(205, 640, 150, 115)}</g></g><rect x="190" y="634" width="620" height="22" fill="#e0b64f"/>${wave(668, 20, 150, '#4aa3d8')}${wave(700, 20, 150, '#07183a')}
       ${text('SYDNEY', 500, 786, 86, '#fff', 'Montserrat', B + S(5))}${text('SOUTHERN CROSS', 500, 838, 38, '#f0cf72', 'Montserrat', B + S(1))}`);
  },
  newyork() { // Distintivo americano com a coroa da Liberdade e arranha-céus.
    const b = [[205, 90], [275, 150], [340, 110], [600, 130], [665, 175], [735, 100]].map(([x, h]) => `<rect x="${x}" y="${650 - h}" width="60" height="${h + 60}"/>`).join('');
    return crest(P.badge, [['#0a1530', 58], [GOLD, 36], ['#0a1530', 14]], '#15264f',
      `${rays(500, 560, 15, 100, 430, 15, '#e0b64f', 0)}<path d="M0,560H1000V1000H0Z" fill="#15264f"/><g fill="#9fb2d9">${b}</g><path d="M405,710V480H430V420H455V360H478V300H494V215H506V300H522V360H545V420H570V480H595V710Z" fill="#fff" stroke="#0a1530" stroke-width="8"/><g fill="#15264f">${[440, 470, 500, 530, 560].map(x => `<rect x="${x - 5}" y="430" width="10" height="270"/>`).join('')}</g>
       <path d="M0,672H1000V1000H0Z" fill="#0a1530"/><rect y="668" width="1000" height="10" fill="${GOLD}"/>${text('NEW YORK', 500, 772, 104, '#fff', 'Anton', S(5))}${text('EMPIRE', 500, 848, 66, '#f0cf72', 'Anton', S(14))}${star(250, 200, 28, '#fff')}${star(750, 200, 28, '#fff')}`);
  },
  riyadh() { // Portal pontiagudo do Najd e o falcão.
    const tri = Array.from({length: 13}, (_, i) => `<path d="M${110 + i * 60},300L${140 + i * 60},250L${170 + i * 60},300Z" fill="#f0cf72"/>`).join('');
    return crest(P.arch, [['#063a22', 60], [GOLD, 34], ['#063a22', 12]], '#0c7a44',
      `<path d="M500,45L880,470V1000H120V470Z" fill="#0a693a"/><circle cx="500" cy="478" r="222" fill="#fff"/>${icon('hawk-emblem', 500, 480, 380, '#063a22')}<rect y="702" width="1000" height="300" fill="#063a22"/><g transform="translate(0 446)">${tri}</g>${text('الرياض', 500, 236, 96, '#fff', 'Amiri', B)}${text('RIYADH', 500, 846, 94, '#fff', 'Marcellus SC', B + S(8))}${text('FALCONS', 500, 902, 50, '#f0cf72', 'Marcellus SC', B + S(8))}`);
  },
  bangkok() { // Moldura de folha tailandesa e o elefante real.
    return crest(P.thai, [['#3a0716', 58], [GOLD, 36], ['#3a0716', 14]], '#7a1230',
      `${rays(500, 470, 24, 120, 520, 22, '#94193d')}<path d="M500,170C640,270 770,330 770,480A270,240 0 0 1 230,480C230,330 360,270 500,170Z" fill="#f7ecd2" stroke="${GOLD}" stroke-width="14"/>${icon('elephant-head', 500, 490, 340, '#5a0c22')}`, ribbon(702, 640, 104, '#3a0716', '#a9812b', 'BANGKOK', 82, '#fff', 'Kanit', B + S(5)) + text('ELEPHANTS', 500, 870, 58, '#f6cf5e', 'Kanit', B + S(3) + 'stroke="#3a0716" stroke-width="18" paint-order="stroke"') + icon('lotus', 500, 122, 130, GOLD));
  },
  bombay() { // Roda recortada em pétalas, tigre e letra devanágari.
    return crest(P.scallop, [['#0f2454', 40], ['#fff', 22], ['#0f2454', 6]], '#f07c1c',
      `<circle cx="500" cy="500" r="414" fill="#0f2454"/>${rays(500, 500, 24, 300, 412, 13, '#f07c1c', 7.5)}<circle cx="500" cy="500" r="318" fill="#fff"/><circle cx="500" cy="500" r="296" fill="#f07c1c"/>${icon('tiger-head', 500, 470, 404, '#0f2454')}`,
      ribbon(652, 760, 106, '#fff', '#b4530a', 'BOMBAY TIGERS', 82, '#0f2454', 'Kanit', B + S(1)) + `<path d="M380,770H620V850Q500,900 380,850Z" fill="#0f2454" stroke="#fff" stroke-width="8"/>` + text('मुंबई', 500, 842, 66, '#fff', 'Noto Serif Devanagari', B));
  },
  marseille() { // Rosa dos ventos provençal com corda de marinheiro.
    const rope = Array.from({length: 60}, (_, i) => `<path transform="rotate(${i * 6} 500 500)" d="M478,72q34,8 44,40" stroke="#1a6fae" stroke-width="9" fill="none"/>`).join('');
    return crest(P.circle(420), [['#0d4f86', 56], ['#fff', 34]], '#fff',
      `${rope}<circle cx="500" cy="500" r="384" fill="#29a3dc" stroke="#0d4f86" stroke-width="12"/><circle cx="500" cy="500" r="244" fill="#fff" stroke="#0d4f86" stroke-width="12"/>${star(500, 500, 150, '#0d4f86', 4, .35, -45)}${[0, 90, 180, 270].map(a => `<g transform="rotate(${a} 500 500)"><path d="M500,270L540,460L500,500Z" fill="#29a3dc"/><path d="M500,270L460,460L500,500Z" fill="#0d4f86"/></g>`).join('')}${ball(500, 500, 58, '#fff', '#0d4f86')}
       ${arc('MARSEILLE', 278, 92, '#fff', 'Josefin Sans', false, B + S(12))}${arc('MÉDITERRANÉE', 340, 66, '#fff', 'Josefin Sans', true, B + S(4))}`);
  },
  jakarta() { // Escudo de asas da Garuda sobre batik kawung.
    const [f, d] = pattern(110, 110, '<g fill="none" stroke="#e2454f" stroke-width="6"><ellipse cx="28" cy="28" rx="14" ry="30" transform="rotate(-45 28 28)"/><ellipse cx="82" cy="28" rx="14" ry="30" transform="rotate(45 82 28)"/><ellipse cx="28" cy="82" rx="14" ry="30" transform="rotate(45 28 82)"/><ellipse cx="82" cy="82" rx="14" ry="30" transform="rotate(-45 82 82)"/></g>');
    const w = (s) => `<g transform="translate(500 0) scale(${s} 1)">${[0, 1, 2, 3, 4, 5].map(i => `<path d="M${40 - i * 2},${470 + i * 34}C${130},${400 + i * 34} ${250 - i * 12},${330 + i * 50} ${330 - i * 26},${300 + i * 66}C${300 - i * 20},${420 + i * 46} ${170},${500 + i * 34} ${36},${530 + i * 30}Z" fill="${i % 2 ? '#e0b64f' : '#fff'}" stroke="#16100f" stroke-width="7"/>`).join('')}</g>`;
    return d + crest(P.garuda, [['#16100f', 60], ['#fff', 34], ['#16100f', 14]], '#b3131f',
      `<rect width="1000" height="1000" fill="${f}"/>${w(1)}${w(-1)}<path d="M430,470Q500,430 570,470L586,640Q500,740 414,640Z" fill="#b3131f" stroke="#16100f" stroke-width="9"/><path d="M430,556H577L586,640Q500,740 414,640Z" fill="#fff" stroke="#16100f" stroke-width="9"/>${icon('eagle-head', 505, 385, 200, '#16100f')}${icon('eagle-head', 505, 380, 188, '#f3c74f')}
       ${text('JAKARTA', 500, 232, 92, '#fff', 'Oswald', B + S(8) + 'stroke="#16100f" stroke-width="20" paint-order="stroke"')}${text('GARUDAS', 500, 806, 84, '#fff', 'Oswald', B + S(5) + 'stroke="#16100f" stroke-width="22" paint-order="stroke"')}`);
  }
};
