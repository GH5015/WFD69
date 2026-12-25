// As duas taças da sala de troféus e os seis troféus da noite de premiação.
const metal = (id, a, b, c, d) => `<linearGradient id="${id}" x1="0" x2="1"><stop offset="0" stop-color="${d}"/><stop offset=".16" stop-color="${b}"/><stop offset=".34" stop-color="${a}"/><stop offset=".52" stop-color="${b}"/><stop offset=".74" stop-color="${c}"/><stop offset=".9" stop-color="${b}"/><stop offset="1" stop-color="${d}"/></linearGradient>`;
const base = (y, w, plate, label) => `<path d="M${200 - w / 2},${y}H${200 + w / 2}L${212 + w / 2},480H${188 - w / 2}Z" fill="url(#wood)"/><rect x="${186 - w / 2}" y="466" width="${w + 28}" height="18" rx="4" fill="#0e0906"/><rect x="${200 - w / 2}" y="${y}" width="${w}" height="6" fill="#fff" opacity=".22"/><rect x="${200 - w * .4}" y="${y + 20}" width="${w * .8}" height="34" rx="4" fill="url(#${plate})"/>${text(label, 200, y + 43, label.length > 4 ? 17 : 21, '#2a1a08', 'Cinzel', B + S(1))}`;
const wood = '<linearGradient id="wood" x1="0" x2="1"><stop offset="0" stop-color="#160c06"/><stop offset=".3" stop-color="#6b3f20"/><stop offset=".6" stop-color="#3d2110"/><stop offset="1" stop-color="#120904"/></linearGradient>';
const gold = "url(#o)", edge = '#6b4508';
/** Troféu individual: emblema dourado com relevo, haste e a mesma base de madeira das taças. */
const award = (label, emblem) => `<defs>${wood}${metal('o', '#fff6cf', '#f0c24a', '#c98a1c', '#7a4e0a')}<filter id="relief" x="-10%" y="-10%" width="120%" height="120%"><feMorphology in="SourceAlpha" operator="dilate" radius="2.4" result="fat"/><feFlood flood-color="${edge}"/><feComposite in2="fat" operator="in" result="rim"/><feGaussianBlur in="SourceAlpha" stdDeviation="4" result="blur"/><feSpecularLighting in="blur" surfaceScale="5" specularConstant=".9" specularExponent="18" lighting-color="#fffbe6" result="light"><fePointLight x="90" y="-60" z="220"/></feSpecularLighting><feComposite in="light" in2="SourceAlpha" operator="in" result="shine"/><feMerge><feMergeNode in="rim"/><feMergeNode in="SourceGraphic"/><feMergeNode in="shine"/></feMerge></filter></defs>
  <path d="M184,296H216L213,334Q216,360 250,374H150Q184,360 187,334Z" fill="${gold}" stroke="${edge}" stroke-width="3"/><ellipse cx="200" cy="330" rx="24" ry="9" fill="${gold}" stroke="${edge}" stroke-width="3"/><rect x="138" y="372" width="124" height="15" rx="5" fill="${gold}" stroke="${edge}" stroke-width="3"/>${emblem}${base(386, 150, 'o', label).replace(/font-size="(17|21)"/, label.length > 9 ? 'font-size="13"' : 'font-size="17"')}`;
/** Gradiente em coordenadas do ícone: sem isso cada peça do glifo recebe o próprio brilho. */
const cast = (name, size, cy) => `<linearGradient id="cast" gradientUnits="userSpaceOnUse" x1="0" x2="512" y1="0" y2="360"><stop offset="0" stop-color="#8a5a0c"/><stop offset=".2" stop-color="#f0c24a"/><stop offset=".42" stop-color="#fff0b8"/><stop offset=".62" stop-color="#e0a52c"/><stop offset="1" stop-color="#8a5a0c"/></linearGradient><g filter="url(#relief)">${icon(name, 200, cy, size, 'url(#cast)')}</g>`;
const TACAS = {
  mvp() { // Bola de ouro entre louros.
    return award('MVP', `${cast('laurels', 330, 165)}${ball(200, 160, 92, 'url(#o)', '#7a4e0a')}<circle cx="200" cy="160" r="92" fill="none" stroke="${edge}" stroke-width="4"/><path d="M130,132Q146,92 184,80" stroke="#fff" stroke-width="10" opacity=".65" fill="none" stroke-linecap="round"/>`);
  },
  artilheiro() { return award('ARTILHEIRO', cast('running-shoe', 290, 186)); },
  assistencias() { return award('ASSISTÊNCIAS', cast('wingfoot', 280, 166)); },
  goleiro() { return award('GOLEIRO', cast('gloves', 280, 166)); },
  defensor() { return award('DEFENSOR', `<path d="M88,50Q200,72 312,50Q316,230 200,296Q84,230 88,50Z" fill="#7a4e0a"/>` + cast('checked-shield', 280, 166)); },
  novato() { return award('NOVATO', cast('round-star', 270, 164)); },
  liga() { // Taça de asas largas, com o futebol na tampa.
    const h = `<path d="M118,96C30,70 6,150 50,210C78,248 118,262 146,262L142,240C112,236 86,222 70,198C42,156 62,110 118,124Z" fill="url(#o)" stroke="#6b4508" stroke-width="3"/><path d="M58,140q-26,-10 -34,-34q30,0 44,20Z" fill="url(#o)" stroke="#6b4508" stroke-width="3"/>`;
    return `<defs>${wood}${metal('o', '#fff6cf', '#f0c24a', '#c98a1c', '#7a4e0a')}</defs>${h}<g transform="translate(400 0) scale(-1 1)">${h}</g>
      <path d="M104,84H296C296,200 262,272 200,286C138,272 104,200 104,84Z" fill="url(#o)" stroke="#6b4508" stroke-width="3"/><path d="M118,150H282M126,190H274" stroke="#8a5a0c" stroke-width="3" opacity=".6"/><ellipse cx="200" cy="84" rx="104" ry="17" fill="#f7dd86" stroke="#6b4508" stroke-width="3"/><ellipse cx="200" cy="86" rx="90" ry="11" fill="#7a4e0a"/>${ball(200, 46, 38, '#fbe9ad', '#7a4e0a')}
      ${star(200, 170, 34, '#fff3c4')}<path d="M126,100Q126,190 160,246" stroke="#fff" stroke-width="9" opacity=".5" fill="none" stroke-linecap="round"/>
      <path d="M182,284H218L214,320Q216,352 252,372H148Q184,352 186,320Z" fill="url(#o)" stroke="#6b4508" stroke-width="3"/><ellipse cx="200" cy="322" rx="26" ry="10" fill="url(#o)" stroke="#6b4508" stroke-width="3"/><rect x="138" y="370" width="124" height="16" rx="5" fill="url(#o)" stroke="#6b4508" stroke-width="3"/>${base(386, 150, 'o', 'WFL')}`;
  },
  conferencia() { // Salva de prata com louros.
    const leaf = Array.from({length: 9}, (_, i) => { const q = (100 + i * 18) * Math.PI / 180, x = 200 + 112 * Math.cos(q), y = 172 + 112 * Math.sin(q); return `<ellipse cx="${x}" cy="${y}" rx="8" ry="21" transform="rotate(${100 + i * 18 + 24} ${x} ${y})" fill="url(#s)" stroke="#46525f" stroke-width="2"/>`; }).join('');
    return `<defs>${wood}${metal('s', '#ffffff', '#c3ccd6', '#8794a2', '#46525f')}${metal('o', '#fff6cf', '#f0c24a', '#c98a1c', '#7a4e0a')}</defs>
      <circle cx="200" cy="172" r="150" fill="url(#s)" stroke="#36414c" stroke-width="4"/><circle cx="200" cy="172" r="136" fill="none" stroke="#6a7784" stroke-width="3"/><circle cx="200" cy="172" r="128" fill="#dfe5eb"/><circle cx="200" cy="172" r="128" fill="url(#s)" opacity=".55"/>${leaf}<g transform="translate(400 0) scale(-1 1)">${leaf}</g>
      <circle cx="200" cy="172" r="70" fill="url(#o)" stroke="#6b4508" stroke-width="3"/>${star(200, 172, 48, '#7a4e0a')}${star(200, 170, 42, '#fff3c4')}<path d="M82,120Q108,62 164,44" stroke="#fff" stroke-width="10" opacity=".75" fill="none" stroke-linecap="round"/>
      <path d="M166,318H234L246,386H154Z" fill="url(#s)" stroke="#36414c" stroke-width="3"/><rect x="132" y="372" width="136" height="16" rx="5" fill="url(#s)" stroke="#36414c" stroke-width="3"/>${base(386, 158, 's', 'CONFERÊNCIA').replace('font-size="17"', 'font-size="14"')}`;
  }
};
