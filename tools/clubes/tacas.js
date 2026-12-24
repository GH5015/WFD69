// As duas taças da sala de troféus.
const metal = (id, a, b, c, d) => `<linearGradient id="${id}" x1="0" x2="1"><stop offset="0" stop-color="${d}"/><stop offset=".16" stop-color="${b}"/><stop offset=".34" stop-color="${a}"/><stop offset=".52" stop-color="${b}"/><stop offset=".74" stop-color="${c}"/><stop offset=".9" stop-color="${b}"/><stop offset="1" stop-color="${d}"/></linearGradient>`;
const base = (y, w, plate, label) => `<path d="M${200 - w / 2},${y}H${200 + w / 2}L${212 + w / 2},480H${188 - w / 2}Z" fill="url(#wood)"/><rect x="${186 - w / 2}" y="466" width="${w + 28}" height="18" rx="4" fill="#0e0906"/><rect x="${200 - w / 2}" y="${y}" width="${w}" height="6" fill="#fff" opacity=".22"/><rect x="${200 - w * .4}" y="${y + 20}" width="${w * .8}" height="34" rx="4" fill="url(#${plate})"/>${text(label, 200, y + 43, label.length > 4 ? 17 : 21, '#2a1a08', 'Cinzel', B + S(1))}`;
const wood = '<linearGradient id="wood" x1="0" x2="1"><stop offset="0" stop-color="#160c06"/><stop offset=".3" stop-color="#6b3f20"/><stop offset=".6" stop-color="#3d2110"/><stop offset="1" stop-color="#120904"/></linearGradient>';
const TACAS = {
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
