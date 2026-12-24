// Camisas dos 30 clubes: mesmas cores de sempre, estampa da região e patrocinador fictício.
const BODY = 'M232,62Q320,104 408,62L486,92Q470,170 486,262Q478,450 498,662Q320,690 142,662Q162,450 154,262Q170,170 154,92Z';
const SLEEVE_L = 'M154,92Q96,116 70,180L22,318Q66,350 124,352L154,262Q170,170 154,92Z';
const CUFF_L = 'M30,296L22,318Q66,350 124,352L132,328Q78,326 30,296Z';
const mirror = s => `<g transform="translate(640 0) scale(-1 1)">${s}</g>`;
const both = s => s + mirror(s);
const pat = (w, h, body, op = 1, tr = '') => { const [f, d] = pattern(w, h, body, tr ? `patternTransform="${tr}"` : ''); return `${d}<rect width="640" height="700" fill="${f}" opacity="${op}"/>`; };
const bars = (n, a, b, x0 = 154, x1 = 486) => Array.from({length: n}, (_, i) => i % 2 ? `<rect x="${x0 + (x1 - x0) * i / n}" y="0" width="${(x1 - x0) / n}" height="700" fill="${b}"/>` : '').join('');
const tone = (glyph, size, fill, op) => pat(size * 1.5, size * 1.5, icon(glyph, size * .4, size * .4, size * .62, fill) + icon(glyph, size * 1.15, size * 1.15, size * .62, fill), op);

/** Gola: 'polo', 'v', 'redonda' ou 'cadarco'. */
function collar(kind, c, c2, back) {
  const inside = `<path d="M232,62Q320,34 408,62Q320,${kind === 'v' || kind === 'polo' ? 190 : 118} 232,62Z" fill="${back}"/><path d="M232,62Q320,34 408,62Q320,84 232,62Z" fill="#000" opacity=".34"/><path d="M302,60h36v18h-36Z" fill="#fff" opacity=".75"/>`;
  if (kind === 'redonda') return inside + `<path d="M224,60Q320,146 416,60L402,54Q320,116 238,54Z" fill="${c}"/><path d="M231,57Q320,131 409,57" fill="none" stroke="${c2}" stroke-width="5"/>`;
  if (kind === 'v') return inside + `<path d="M222,62L320,196L418,62L402,52L320,160L238,52Z" fill="${c}"/><path d="M230,57L320,178L410,57" fill="none" stroke="${c2}" stroke-width="5"/>`;
  const placket = kind === 'cadarco'
    ? `<path d="M306,112H334V206H306Z" fill="${back}"/><path d="M302,126L338,144M338,126L302,144M302,152L338,170M338,152L302,170M302,178L338,196M338,178L302,196" stroke="${c2}" stroke-width="4"/>`
    : `<path d="M306,112H334V212L320,220L306,212Z" fill="${c}"/><g fill="${c2}"><circle cx="320" cy="142" r="4.5"/><circle cx="320" cy="170" r="4.5"/><circle cx="320" cy="198" r="4.5"/></g>`;
  return inside + placket + both(`<path d="M236,48Q222,56 214,72L262,150L320,112Q262,92 236,48Z" fill="${c}"/><path d="M221,72L264,140L312,109" fill="none" stroke="${c2}" stroke-width="5"/><path d="M262,150L320,112L262,140Z" fill="#000" opacity=".25"/>`);
}

function sponsor(s, y = 352) {
  const [name, sub, font, color, o = {}] = s, lines = name.split('|');
  const longest = Math.max(...lines.map(l => l.length)), size = Math.min(o.max || 58, 250 / (longest * (o.w || .58)));
  const h = lines.length * size * 1.02, top = y - h / 2 + (o.glyph ? 22 : 0);
  let svg = '';
  if (o.box) svg += `<rect x="190" y="${top - 14}" width="260" height="${h + (sub ? 46 : 26)}" rx="${o.round ? 40 : 6}" fill="${o.box}"/>`;
  if (o.glyph) svg += icon(o.glyph, 320, top - (o.box ? 46 : 32), 60, o.glyphColor || color);
  lines.forEach((l, i) => svg += `<text x="320" y="${top + size * (.82 + i * 1.02)}" font-size="${size}" font-family="${font}" font-weight="700" text-anchor="middle" fill="${color}" ${l.length > 6 ? `textLength="${Math.min(240, l.length * size * (o.w || .58))}" lengthAdjust="spacingAndGlyphs"` : ''} ${o.stroke ? `stroke="${o.stroke}" stroke-width="7" stroke-linejoin="round" paint-order="stroke"` : ''}>${l}</text>`);
  if (sub) svg += `<text x="320" y="${top + h + 18}" font-size="${/Amiri|Devanagari/.test(o.subFont) ? 25 : 19}" letter-spacing="${/Amiri|Devanagari/.test(o.subFont) ? 0 : 4}" font-family="${o.subFont || 'Oswald'}" font-weight="700" text-anchor="middle" fill="${o.subColor || color}" ${o.stroke ? `stroke="${o.stroke}" stroke-width="5" paint-order="stroke"` : ''}>${sub}</text>`;
  return svg;
}

function uniforme(u, crestData) {
  const id = 'u' + uid++, sleeve = u.sleeve || u.base, cuff = u.cuff || u.trim;
  const weave = pattern(6, 6, '<path d="M0,0L3,3M3,3L6,0M0,6L3,3M3,3L6,6" stroke="#000" stroke-width=".7" opacity=".16"/>');
  const clip = `<clipPath id="${id}"><path d="${BODY}"/></clipPath><clipPath id="${id}s"><path d="${SLEEVE_L}"/></clipPath><clipPath id="${id}a"><path d="${BODY}"/><path d="${SLEEVE_L}"/><path d="${SLEEVE_L}" transform="translate(640 0) scale(-1 1)"/></clipPath>
    <filter id="${id}b" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="9"/></filter><filter id="${id}c" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="4"/></filter>`;
  const left = `<g clip-path="url(#${id}s)"><path d="${SLEEVE_L}" fill="${sleeve}"/>${u.sleeveArt || ''}<path d="${CUFF_L}" fill="${cuff}"/><path d="M32,291Q80,322 133,323" fill="none" stroke="${u.cuffLine || '#fff'}" stroke-width="4"/>
    <g filter="url(#${id}b)"><path d="M150,110Q120,190 118,352L170,352V110Z" fill="#000" opacity=".30"/><path d="M96,128Q58,210 40,300" stroke="#fff" stroke-width="17" fill="none" opacity=".26"/><path d="M20,320L52,230L30,220Z" fill="#000" opacity=".3"/></g>
    <path d="M150,262Q112,250 84,262M148,284Q110,280 92,296" stroke="#000" stroke-width="6" opacity=".22" fill="none" filter="url(#${id}c)"/></g>`;
  const folds = `<g filter="url(#${id}b)"><path d="M154,92Q176,170 154,262Q164,450 142,662H176Q196,430 182,262Q196,170 154,92Z" fill="#000" opacity=".34"/><path d="M486,92Q464,170 486,262Q476,450 498,662H456Q438,430 456,262Q444,170 486,92Z" fill="#000" opacity=".42"/>
    <path d="M214,120Q222,360 206,640" stroke="#fff" stroke-width="26" opacity=".17" fill="none"/><path d="M402,250Q392,420 410,640" stroke="#fff" stroke-width="15" opacity=".12" fill="none"/>
    <path d="M160,270Q240,300 300,280M480,270Q410,304 350,284M170,560Q250,520 330,570Q400,610 480,560" stroke="#000" stroke-width="12" opacity=".15" fill="none"/><path d="M262,430Q250,540 272,664M366,470Q380,570 360,668" stroke="#000" stroke-width="13" opacity=".17" fill="none"/><rect x="130" y="640" width="380" height="40" fill="#000" opacity=".25"/></g>
    <g filter="url(#${id}c)"><path d="M156,268Q196,300 236,300M484,268Q444,302 404,300M158,300Q190,340 214,346M482,300Q452,340 428,346" stroke="#000" stroke-width="5" opacity=".24" fill="none"/><path d="M160,280Q196,312 232,312M480,280Q444,314 408,312" stroke="#fff" stroke-width="4" opacity=".2" fill="none"/></g>`;
  const seams = both(`<path d="M154,92Q170,170 154,262" fill="none" stroke="#000" stroke-width="3" opacity=".38"/><path d="M160,95Q176,170 160,262" fill="none" stroke="#fff" stroke-width="1.6" stroke-dasharray="5 4" opacity=".35"/>`)
    + `<path d="M143,646Q320,674 497,646" fill="none" stroke="#000" stroke-width="2.5" opacity=".3"/><path d="M143,651Q320,679 497,651" fill="none" stroke="#fff" stroke-width="1.5" stroke-dasharray="5 4" opacity=".3"/>`;
  const outline = `<path d="${BODY}"/>` + both(`<path d="${SLEEVE_L}"/>`);
  return `<g>${clip}<g fill="#000" stroke="#0a0d10" stroke-width="7" stroke-linejoin="round">${outline}</g>${both(left)}
    <g clip-path="url(#${id})"><path d="${BODY}" fill="${u.base}"/>${u.art || ''}${u.side ? both(`<path d="M140,262Q176,300 172,460T180,680H130Z" fill="${u.side}"/>`) : ''}</g>
    <g clip-path="url(#${id}a)">${u.over || ''}<rect width="640" height="700" fill="${weave[0]}"/></g>${weave[1]}
    <g clip-path="url(#${id})">${folds}</g>${seams}${collar(u.collar, u.trim, u.trim2 || '#fff', u.back || u.base)}
    ${sponsor(u.sponsor, u.sponsorY)}
    <image href="${crestData}" x="362" y="170" width="92" height="92"/>
    <g transform="translate(226 214)" fill="${u.mark || u.trim}"><path d="M-22,8L0,-14L22,8L12,8L0,-3L-12,8Z"/><rect x="-22" y="12" width="44" height="5"/></g></g>`;
}
const band = (y, h, c) => `<rect y="${y}" width="640" height="${h}" fill="${c}"/>`;
const sash = (c, w, c2, w2) => `<path d="M110,150L560,640" stroke="${c2 || c}" stroke-width="${w2 || w}"/><path d="M110,150L560,640" stroke="${c}" stroke-width="${w}"/>`;

const UNIFORMES = {
  santos: {base: '#f7f6f1', trim: '#141414', trim2: '#d6aa45', collar: 'polo', back: '#e2e0d8', side: '#141414', cuffLine: '#d6aa45',
    art: `<g opacity=".5">${pat(120, 34, '<path d="M0,17q15,-14 30,0t30,0t30,0t30,0" fill="none" stroke="#d9d5c8" stroke-width="7"/>')}</g>`, sponsor: ['CAFÉ|MARUJO', '', 'Montserrat', '#141414', {w: .74, max: 50}]},
  rio: {base: '#7d1424', trim: '#d8a63e', trim2: '#7d1424', collar: 'polo', back: '#4d0b16', sleeve: '#671020', cuffLine: '#fff',
    art: `${band(540, 160, '#fff')}${[0, 1, 2].map(i => `<path d="M-40,${570 + i * 44}q30,-34 60,0t60,0t60,0t60,0t60,0t60,0t60,0t60,0t60,0t60,0t60,0" fill="none" stroke="#7d1424" stroke-width="19"/>`).join('')}${band(530, 9, '#d8a63e')}`, sponsor: ['ARPOADOR', 'MATE GELADO', 'Bebas Neue', '#fff', {w: .43, max: 72, subColor: '#f1cb6e'}]},
  milano: {base: '#a3132a', trim: '#15131a', trim2: '#d6aa45', collar: 'polo', back: '#5f0b18', sleeve: '#a3132a', art: bars(9, '', '#15131a'), sleeveArt: '<path d="M96,60L70,400M150,60L124,400" stroke="#15131a" stroke-width="24"/>',
    sponsor: ['VELARDI', 'MOTORI', 'Playfair Display', '#fff', {w: .68, max: 52, box: '#15131a', subColor: '#e7c56a'}]},
  bavaria: {base: '#1f63b5', trim: '#fff', trim2: '#0c2b57', collar: 'v', back: '#123f7c', cuffLine: '#0c2b57',
    art: `<g opacity=".32">${pat(56, 92, '<path d="M28,0L56,46L28,92L0,46Z" fill="#bcd8f7"/>', 1, 'rotate(14)')}</g>`, side: '#0c2b57', sponsor: ['ALPENKRON', 'MÜNCHEN', 'UnifrakturCook', '#fff', {w: .5, max: 62, glyph: 'mountaintop'}]},
  manchester: {base: '#a81c2c', trim: '#2b2d33', trim2: '#f3c74f', collar: 'polo', back: '#5e0d18', sleeve: '#2b2d33', cuff: '#a81c2c', cuffLine: '#f3c74f',
    art: `<g opacity=".55">${pat(52, 90, '<path d="M26,0L52,15V45L26,60L0,45V15ZM0,45L26,60V90M52,45L26,60" fill="none" stroke="#7c121f" stroke-width="5"/>')}</g>`, sponsor: ['WHITLOCK', 'COTTON MILLS', 'Oswald', '#fff', {w: .55, max: 60, subColor: '#f3c74f'}]},
  london: {base: '#4b1f8f', trim: '#fff', trim2: '#24104a', collar: 'polo', back: '#2c1159', cuffLine: '#24104a',
    art: `<g opacity=".6">${pat(66, 66, '<path d="M0,0L66,66M66,0L0,66" stroke="#3a1674" stroke-width="13"/><path d="M0,33L33,66M33,0L66,33M33,0L0,33M66,33L33,66" stroke="#6d43b5" stroke-width="2.5"/>')}</g>`, sponsor: ['ASHBOURNE', 'BANKING SINCE 1804', 'Cinzel', '#fff', {w: .74, max: 44, glyph: 'crenel-crown', glyphColor: '#e7c56a', subColor: '#e7c56a'}]},
  amsterdam: {base: '#fbfaf6', trim: '#f06a12', trim2: '#1c1c1f', collar: 'redonda', back: '#dedcd4', cuffLine: '#1c1c1f',
    art: `<rect x="228" width="184" height="700" fill="#f06a12"/><rect x="222" width="6" height="700" fill="#1c1c1f"/><rect x="412" width="6" height="700" fill="#1c1c1f"/>`, mark: '#1c1c1f', sponsor: ['VAN|TULPEN', 'BLOEMEN', 'Josefin Sans', '#fff', {w: .66, max: 42}]},
  madrid: {base: '#fbf9f2', trim: '#5b3a94', trim2: '#d6aa45', collar: 'v', back: '#dcd7ea', side: '#5b3a94', cuffLine: '#d6aa45', art: tone('castle', 64, '#5b3a94', .06),
    sponsor: ['ALCAZABA', 'SEGUROS', 'Cinzel', '#5b3a94', {w: .74, max: 46, subColor: '#a87a1d'}]},
  barcelona: {base: '#8f1230', trim: '#f2b632', trim2: '#10264d', collar: 'redonda', back: '#560a1c', sleeve: '#17479b', cuffLine: '#10264d',
    art: `<g>${Array.from({length: 4}, (_, i) => `<path d="M${192 + i * 78},0q18,60 0,120t0,120t0,120t0,120t0,120t0,120h38q-18,-60 0,-120t0,-120t0,-120t0,-120t0,-120t0,-120Z" fill="#17479b"/>`).join('')}</g>`, sponsor: ['MARENYA', 'AIGUA DE MAR', 'Righteous', '#fbe08a', {w: .62, max: 58, stroke: '#10264d', subColor: '#fff'}]},
  budapest: {base: '#17603f', trim: '#fff', trim2: '#b81f30', collar: 'cadarco', back: '#0d3a26', cuffLine: '#b81f30',
    art: `${band(292, 124, '#fff')}${band(284, 8, '#b81f30')}${band(416, 8, '#b81f30')}`, over: '', sponsor: ['DUNAVOLT', 'VILLAMOS MŰVEK', 'Marcellus SC', '#17603f', {w: .66, max: 50, subColor: '#b81f30'}], sponsorY: 344},
  lisboa: {base: '#0b6b76', trim: '#fdfaf0', trim2: '#b98a2a', collar: 'polo', back: '#063f47', cuffLine: '#b98a2a', sleeveArt: `<g opacity=".9">${pat(44, 44, '<path d="M22,3Q26,18 41,22Q26,26 22,41Q18,26 3,22Q18,18 22,3Z" fill="#2f93a0"/>')}</g>`,
    art: `<g opacity=".28">${pat(96, 30, '<path d="M0,15q24,-20 48,0t48,0" fill="none" stroke="#9fe0e0" stroke-width="4"/>')}</g>`, sponsor: ['TÁGIDE', 'CONSERVAS', 'Marcellus SC', '#fdfaf0', {w: .64, max: 60, glyph: 'fish-smoking', subColor: '#f0cf72'}]},
  buenosaires: {base: '#74b6e6', trim: '#0d2546', trim2: '#f3b72f', collar: 'polo', back: '#437fae', art: sash('#fff', 96, '#0d2546', 108), cuffLine: '#f3b72f',
    sponsor: ['Don Lautaro', 'YERBA MATE', 'Lobster', '#0d2546', {w: .45, max: 58, stroke: '#fff'}]},
  montevideo: {base: '#5fb1e3', trim: '#0a1a2b', trim2: '#fff', collar: 'cadarco', back: '#2f7cab', art: bars(9, '', '#fff'), cuffLine: '#f6d365', sponsor: ['CERRAL', 'FRIGORÍFICO', 'Oswald', '#fff', {w: .56, max: 60, box: '#0a1a2b', subColor: '#8fd0f5'}]},
  paris: {base: '#14265c', trim: '#d8b45a', trim2: '#14265c', collar: 'v', back: '#0a1538', side: '#0a1636', cuffLine: '#fff',
    art: `<g opacity=".7">${rays(320, 700, 30, 40, 900, 16, '#223c8a')}</g><path d="M300,0V700M340,0V700" stroke="#c8202f" stroke-width="7"/><path d="M308,0H332V700H308Z" fill="#fff"/>`, sponsor: ['VERNEL', 'HAUTE COUTURE', 'Limelight', '#f7efd8', {w: .68, max: 56, box: '#14265c', subColor: '#e7c56a'}]},
  belfast: {base: '#0f7a4b', trim: '#fff', trim2: '#06301e', collar: 'cadarco', back: '#064429', cuffLine: '#06301e', art: `<g opacity=".5">${tone('shamrock', 48, '#0a5f39', 1)}</g>`,
    sponsor: ['LAGANCROFT', 'SHIPYARD', 'Uncial Antiqua', '#fff', {w: .64, max: 46, glyph: 'anchor'}]},
  tokyo: {base: '#fbfbf9', trim: '#c3142d', trim2: '#1b1b22', collar: 'redonda', back: '#dcdcd8', cuffLine: '#1b1b22',
    art: `<circle cx="320" cy="600" r="118" fill="#c3142d"/><g>${pat(60, 30, '<circle cx="30" cy="30" r="29" fill="#fbfbf9" stroke="#c3142d" stroke-width="4"/><circle cx="30" cy="30" r="17" fill="none" stroke="#c3142d" stroke-width="4"/><circle cx="0" cy="45" r="29" fill="#fbfbf9" stroke="#c3142d" stroke-width="4"/><circle cx="60" cy="45" r="29" fill="#fbfbf9" stroke="#c3142d" stroke-width="4"/><circle cx="0" cy="45" r="17" fill="none" stroke="#c3142d" stroke-width="4"/><circle cx="60" cy="45" r="17" fill="none" stroke="#c3142d" stroke-width="4"/>').replace('height="700"', 'height="110" y="600"')}</g>`, sponsor: ['HOSHIKAWA', '星川電機', 'Josefin Sans', '#c3142d', {w: .7, max: 46, subFont: 'Noto Serif JP', subColor: '#1b1b22'}]},
  seoul: {base: '#17409c', trim: '#c3202f', trim2: '#fff', collar: 'v', back: '#0b245e', sleeve: '#c3202f', cuff: '#17409c',
    art: `<g fill="#0f2f78">${[0, 1, 2, 3, 4].map(i => `<path d="M130,${300 + i * 76}q60,6 92,34q-52,2 -92,-6ZM510,${300 + i * 76}q-60,6 -92,34q52,2 92,-6Z"/>`).join('')}</g>`, sponsor: ['HANBITEL', '한빛텔 전자', 'Orbitron', '#fff', {w: .76, max: 44, subFont: 'Noto Sans KR'}]},
  tehran: {base: '#0d7a63', trim: '#f7f1df', trim2: '#c8202f', collar: 'polo', back: '#06463a', cuffLine: '#c8202f',
    art: `<g opacity=".34">${pat(84, 84, `<polygon points="${polar(16, [38, 28], 42, 42).join(' ')}" fill="none" stroke="#e9d9a6" stroke-width="3"/><path d="M0,0L16,16M84,0L68,16M0,84L16,68M84,84L68,68" stroke="#e9d9a6" stroke-width="3"/>`)}</g>`, sponsor: ['PERSAVAN', 'فرش پرساوان', 'Marcellus SC', '#fff', {w: .66, max: 52, subFont: 'Amiri', subColor: '#f0cf72'}]},
  baghdad: {base: '#16469b', trim: '#e0b85c', trim2: '#0a2150', collar: 'redonda', back: '#0a2963', cuffLine: '#fff',
    art: `${band(470, 70, '#e0b85c')}<g transform="translate(0 470)">${Array.from({length: 11}, (_, i) => `<path d="M${120 + i * 40},70V48h10V26h10V8h10V26h10V48h10V70Z" fill="#0a2150"/>`).join('')}</g>${band(462, 6, '#fff')}${band(542, 6, '#fff')}`, sponsor: ['DIJLAPETRO', 'نفط دجلة', 'Oswald', '#fff', {w: .55, max: 56, subFont: 'Amiri', subColor: '#f0cf72'}], sponsorY: 344},
  telaviv: {base: '#fdfdfd', trim: '#2a7fd0', trim2: '#123f7c', collar: 'v', back: '#d8e4f0', cuffLine: '#123f7c',
    art: `<path d="M190,0V700M450,0V700" stroke="#2a7fd0" stroke-width="26"/><path d="M212,0V700M428,0V700" stroke="#123f7c" stroke-width="6"/>`, sponsor: ['KOKHAVEL', 'כוכבאל', 'Josefin Sans', '#123f7c', {w: .7, max: 34, subFont: 'Noto Serif Hebrew'}]},
  mexico: {base: '#0e6b42', trim: '#f7ecd2', trim2: '#a81f2b', collar: 'redonda', back: '#073c25', cuffLine: '#a81f2b',
    art: `<g opacity=".55">${pat(64, 64, '<path d="M6,58V6H58V44H22V24H42" fill="none" stroke="#0a5232" stroke-width="8"/>')}</g><g transform="translate(320 640)" opacity=".85">${icon('aztec-calendar-sun', 0, 0, 260, '#d8a63e')}</g>`, sponsor: ['TLALOK', 'CEMENTOS', 'Anton', '#fff', {w: .52, max: 62, stroke: '#073c25', subColor: '#f0c04a'}]},
  cairo: {base: '#161412', trim: '#d9a441', trim2: '#161412', collar: 'redonda', back: '#000', cuffLine: '#fff', sleeveArt: '<path d="M20,240L150,280M26,216L156,256" stroke="#d9a441" stroke-width="9"/>',
    art: `${Array.from({length: 7}, (_, i) => `<path d="M154,${470 + i * 32}H486" stroke="#d9a441" stroke-width="${12 - i}" opacity="${.9 - i * .1}"/>`).join('')}`, sponsor: ['NILOTEX', 'قطن النيل', 'Cinzel', '#f0cf72', {w: .74, max: 54, subFont: 'Amiri', subColor: '#fff', glyph: 'eye-of-horus'}]},
  shanghai: {base: '#c5161f', trim: '#f0c04a', trim2: '#5c0a10', collar: 'redonda', back: '#750a10', cuffLine: '#5c0a10',
    art: `<g opacity=".6">${pat(56, 56, '<path d="M0,28A28,28 0 0 1 56,28M10,28A18,18 0 0 1 46,28M20,28A8,8 0 0 1 36,28M-28,56A28,28 0 0 1 28,56M-18,56A18,18 0 0 1 18,56M28,56A28,28 0 0 1 84,56M38,56A18,18 0 0 1 74,56" fill="none" stroke="#9d0e16" stroke-width="4"/>')}</g><path d="M100,560Q210,500 320,560T540,560V575Q430,635 320,575T100,575Z" fill="#f0c04a"/><path d="M100,590Q210,530 320,590T540,590V760H100Z" fill="#5c0a10"/>`, sponsor: ['LONGYUN', '龙云茶叶', 'Oswald', '#fff', {w: .56, max: 60, subFont: 'Noto Serif SC', subColor: '#f6cf5e'}], sponsorY: 340},
  sidney: {base: '#12336f', trim: '#e0b64f', trim2: '#07183a', collar: 'polo', back: '#07183a', cuffLine: '#fff',
    art: `<path d="M100,700L560,380V760H100Z" fill="#0b2352"/><path d="M100,700L560,380" stroke="#e0b64f" stroke-width="9"/>${star(320, 640, 26, '#fff', 7, .45)}${star(250, 566, 20, '#fff', 7, .45)}${star(398, 552, 20, '#fff', 7, .45)}${star(326, 480, 22, '#fff', 7, .45)}${star(364, 596, 12, '#fff', 5, .45)}`, sponsor: ['WARRAMOOR', 'WOOL & GOLD', 'Montserrat', '#fff', {w: .8, max: 40, subColor: '#f0cf72'}], sponsorY: 336},
  newyork: {base: '#15264f', trim: '#fff', trim2: '#e0b64f', collar: 'v', back: '#0a1530', art: Array.from({length: 15}, (_, i) => `<rect x="${158 + i * 23}" width="3" height="700" fill="#dbe3f5" opacity=".8"/>`).join(''), sleeveArt: Array.from({length: 7}, (_, i) => `<path d="M${40 + i * 22},60L${-20 + i * 22},400" stroke="#dbe3f5" stroke-width="3" opacity=".8"/>`).join(''), cuffLine: '#e0b64f',
    sponsor: ['HUDSON|VALE', 'BROADCASTING', 'Anton', '#fff', {w: .52, max: 54, box: '#15264f', subColor: '#f0cf72'}]},
  riyadh: {base: '#0c7a44', trim: '#fff', trim2: '#d6aa45', collar: 'polo', back: '#064526', cuffLine: '#d6aa45',
    art: `${band(500, 200, '#fff')}<g fill="#0c7a44">${Array.from({length: 9}, (_, i) => `<path d="M${126 + i * 44},560L${148 + i * 44},498L${170 + i * 44},560Z"/>`).join('')}</g><rect y="556" width="640" height="150" fill="#0c7a44"/><g fill="#fff">${Array.from({length: 9}, (_, i) => `<path d="M${137 + i * 44},606l11,-26l11,26Z"/>`).join('')}</g>`, sponsor: ['SAQRAVIA', 'خطوط صقرافيا', 'Marcellus SC', '#fff', {w: .66, max: 52, subFont: 'Amiri', subColor: '#f0cf72'}]},
  bangkok: {base: '#7a1230', trim: '#d6aa45', trim2: '#3a0716', collar: 'redonda', back: '#470a1b', cuffLine: '#fff', art: `<g opacity=".5">${pat(70, 90, '<path d="M35,4C50,26 60,34 60,54A25,25 0 0 1 10,54C10,34 20,26 35,4ZM35,34C42,46 46,50 46,58A11,11 0 0 1 24,58C24,50 28,46 35,34Z" fill="none" stroke="#a8325a" stroke-width="4"/>')}</g>`,
    side: '#d6aa45', sponsor: ['CHANGTHONG', 'ผ้าไหมไทย', 'Kanit', '#fff', {w: .66, max: 44, subFont: 'Kanit', subColor: '#f6cf5e'}]},
  bombay: {base: '#f07c1c', trim: '#0f2454', trim2: '#fff', collar: 'polo', back: '#a84f08', sleeve: '#0f2454', cuff: '#f07c1c',
    art: `<g fill="#0f2454">${[0, 1, 2, 3, 4].map(i => `<path d="M130,${296 + i * 78}q70,2 104,36q-60,-6 -104,-8ZM510,${296 + i * 78}q-70,2 -104,36q60,-6 104,-8Z"/>`).join('')}</g>`, sponsor: ['BAGHMASALA', 'बाघ मसाला', 'Kanit', '#fff', {w: .66, max: 44, subFont: 'Noto Serif Devanagari', stroke: '#0f2454'}]},
  marseille: {base: '#fdfdfd', trim: '#29a3dc', trim2: '#0d4f86', collar: 'cadarco', back: '#d3e6f1', cuffLine: '#0d4f86', art: `${[0, 1, 2, 3, 4, 5].map(i => band(450 + i * 38, 16, '#29a3dc')).join('')}`, sleeveArt: '<path d="M70,60L10,300" stroke="#29a3dc" stroke-width="16"/>',
    sponsor: ['CIGALOU', 'SAVON DE PROVENCE', 'Pacifico', '#0d4f86', {w: .56, max: 58, subColor: '#1b86bb'}], sponsorY: 342},
  jakarta: {base: '#b3131f', trim: '#fff', trim2: '#16100f', collar: 'v', back: '#6b0a11', sleeve: '#16100f', cuff: '#b3131f', sleeveArt: '',
    art: `<path d="M100,470L320,570L540,470V760H100Z" fill="#fff"/><path d="M100,500L320,600L540,500V760H100Z" fill="#16100f"/><g opacity=".22">${pat(64, 64, '<g fill="none" stroke="#ffb3b8" stroke-width="4"><ellipse cx="16" cy="16" rx="8" ry="17" transform="rotate(-45 16 16)"/><ellipse cx="48" cy="16" rx="8" ry="17" transform="rotate(45 48 16)"/><ellipse cx="16" cy="48" rx="8" ry="17" transform="rotate(45 16 48)"/><ellipse cx="48" cy="48" rx="8" ry="17" transform="rotate(-45 48 48)"/></g>')}</g>`, sponsor: ['NUSAKARTA', 'KOPI JAVA', 'Oswald', '#fff', {w: .56, max: 54}], sponsorY: 346}
};
