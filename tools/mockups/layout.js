// ---------- побудова дерева кожної раси ----------
// orb: місця п'яти орбів; tp: з якого орба росте кожен; ex: додаткові з'єднання; link: форма гілок; w: товщина; root: куди дивиться коріння
const LAY = [
{ name: 'дерево', orb: [[136, 186], [131, 150], [139, 114], [132, 78], [137, 40]], tp: [0, 0, 1, 2, 3], link: 'curve', w: 21, root: 1 },
{ name: 'верба', orb: [[140, 186], [126, 146], [146, 106], [86, 70], [196, 52]], tp: [0, 0, 1, 2, 2], link: 'willow', w: 18, root: 1 },
{ name: 'спіраль', orb: [[128, 184], [212, 148], [182, 56], [84, 84], [140, 116]], tp: [0, 0, 1, 2, 3], link: 'curve', w: 12, arc: [140, 116] },
{ name: 'хребет', orb: [[38, 178], [88, 158], [134, 124], [172, 82], [226, 52]], tp: [0, 0, 1, 2, 3], link: 'rib', w: 15 },
{ name: 'гора', orb: [[40, 182], [234, 176], [88, 128], [188, 92], [138, 40]], tp: [0, 0, 1, 2, 3], link: 'line', w: 14 },
{ name: 'сніжинка', orb: [[138, 108], [138, 176], [210, 72], [66, 72], [138, 34]], tp: [0, 0, 0, 0, 0], link: 'line', w: 11 },
{ name: 'догори корінням', orb: [[142, 24], [150, 66], [130, 106], [150, 146], [138, 186]], tp: [0, 0, 1, 2, 3], link: 'hang', w: 19, root: -1 },
{ name: 'трубопровід', orb: [[44, 178], [138, 178], [138, 112], [226, 112], [226, 44]], tp: [0, 0, 1, 2, 3], link: 'orth', orth: 1, w: 9 },
{ name: 'клубок', orb: [[60, 172], [208, 154], [92, 92], [226, 72], [146, 40]], tp: [0, 0, 1, 2, 3], link: 'loop', loop: 26, w: 10 },
{ name: 'хата', orb: [[70, 180], [70, 110], [138, 50], [206, 110], [206, 180]], tp: [0, 0, 1, 2, 3], link: 'line', w: 11 },
{ name: 'молот', orb: [[138, 184], [138, 144], [138, 102], [78, 62], [198, 62]], tp: [0, 0, 1, 2, 2], link: 'orth', w: 14 },
{ name: 'колія', orb: [[34, 172], [138, 184], [236, 146], [142, 104], [150, 38]], tp: [0, 0, 1, 2, 3], link: 'curve', rail: 1, w: 11 },
{ name: 'корабель', orb: [[62, 164], [214, 164], [138, 134], [138, 88], [138, 36]], tp: [0, 0, 1, 2, 3], link: 'yard', hull: 1, w: 12 },
{ name: 'крила', orb: [[138, 182], [138, 128], [72, 84], [204, 84], [138, 44]], tp: [0, 0, 1, 1, 1], link: 'feather', wing: 1, w: 13 },
{ name: 'блискавка', orb: [[178, 30], [106, 74], [172, 114], [80, 168], [222, 168]], tp: [0, 0, 1, 2, 2], link: 'line', w: 14 },
{ name: 'кільце', orb: [[138, 178], [70, 134], [96, 62], [180, 62], [206, 134]], tp: [0, 0, 1, 2, 3], link: 'curve', arc: [138, 110], w: 14 },
{ name: 'сузір’я', orb: [[34, 178], [84, 146], [130, 116], [216, 124], [232, 50]], tp: [0, 0, 1, 2, 3], link: 'line', w: 6 },
{ name: 'півмісяць', orb: [[214, 178], [138, 172], [98, 112], [140, 50], [214, 40]], tp: [0, 0, 1, 2, 3], link: 'curve', arc: [168, 110], w: 17 },
{ name: 'око', orb: [[44, 110], [138, 186], [232, 110], [138, 42], [138, 98]], tp: [0, 0, 1, 2, 3], link: 'curve', bow: 1, w: 12 },
{ name: 'виверження', orb: [[138, 186], [138, 146], [138, 104], [72, 82], [204, 74]], tp: [0, 0, 1, 2, 2], link: 'burst', fount: 1, w: 24, root: 1 }
];
// правило: орб росте або з попереднього, або з того самого, що й попередній (розвилка)
LAY.forEach((L) => { for (let j = 2; j < 5; j++) if (L.tp[j] !== j - 1 && L.tp[j] !== L.tp[j - 1]) throw new Error('Порядок орбів: ' + L.name); });
const seg2 = (a, b) => curve(a, b, 0);
// дуга навколо центра c
const arcTo = (a, b, c) => { const r0 = Math.hypot(a[0] - c[0], a[1] - c[1]), r1 = Math.hypot(b[0] - c[0], b[1] - c[1]); if (r1 < 6 || r0 < 6) return curve(a, b, 12); let t0 = Math.atan2(a[1] - c[1], a[0] - c[0]), t1 = Math.atan2(b[1] - c[1], b[0] - c[0]); let d = t1 - t0; while (d > Math.PI) d -= 6.2832; while (d < -Math.PI) d += 6.2832; const n = Math.ceil(Math.abs(d) * (r0 + r1) / 2 * 1.2), o = []; for (let i = 0; i <= n; i++) { const q = i / n, r = r0 + (r1 - r0) * q, t = t0 + d * q; o.push([c[0] + Math.cos(t) * r, c[1] + Math.sin(t) * r]); } return o; };
const joint = (a, b, f) => { const m = f ? [a[0], b[1]] : [b[0], a[1]]; return seg2(a, m).concat(seg2(m, b)); };
const side = (a, b, k) => { const L = Math.hypot(b[0] - a[0], b[1] - a[1]) || 1, m = [(a[0] + b[0]) / 2 - (b[1] - a[1]) / L * k, (a[1] + b[1]) / 2 + (b[0] - a[0]) / L * k], n = Math.ceil(L * 1.4), o = []; for (let i = 0; i <= n; i++) { const q = i / n, u = 1 - q; o.push([u * u * a[0] + 2 * u * q * m[0] + q * q * b[0], u * u * a[1] + 2 * u * q * m[1] + q * q * b[1]]); } return o; };
const trunkPath = (L, i, j) => { const P = (n) => L.orb[n] || L.extra[n - L.orb.length], a = P(i), b = P(j);
if (L.orth) return joint(a, b, false); if (L.arc) return arcTo(a, b, L.arc); if (L.loop) return side(a, b, (i + j) % 2 ? L.loop : -L.loop); if (L.bow) return j === 4 || i === 4 ? seg2(a, b) : side(a, b, -16);
if (L.hull && i === 0 && j === 1) return curve(a, b, 44); if (L.rail) return i === 1 ? side(a, b, -18) : i === 2 ? side(a, b, -20) : i === 3 ? side(a, b, 22) : side(a, b, 8); if (L.wing && j > 1 && j < 4) return curve(a, b, -26); if (L.fount && j > 2) return curve(a, b, -56);
if (L.link === 'willow') return side(a, b, j > 2 ? (j === 3 ? 10 : -14) : 6); if (L.link === 'rib') return side(a, b, 5); if (L.link === 'hang') return side(a, b, i % 2 ? 7 : -7); return seg2(a, b); };
const linkPath = (L, a, b) => { switch (L.link) {
case 'line': return seg2(a, b); case 'orth': return joint(a, b, Math.abs(b[1] - a[1]) > Math.abs(b[0] - a[0])); case 'willow': return curve(a, b, -20); case 'rib': return side(a, b, b[1] > a[1] ? -9 : 9); case 'hang': return curve(a, b, 12); case 'loop': return side(a, b, 14);
case 'yard': return seg2(a, b); case 'feather': return side(a, b, b[0] < a[0] ? 8 : -8); case 'burst': return curve(a, b, -16); default: return curve(a, b, Math.abs(a[0] - b[0]) > 20 ? 7 : 0); } };
// великі деталі за деревом, що показують форму
const PROP = {
4: (g, t, k) => { for (let y = 40; y < 200; y += 2) { const w = (y - 34) * .86 + Math.sin(y * .5) * 2; R(g, y < 66 + Math.sin(y) * 4 ? k(.05) : k(-.55 - (y % 16 < 2 ? .06 : 0)), 138 - w, y, w * 2, 2); } },
5: (g, t, k, o) => { g.globalAlpha = .55; for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3 + Math.PI / 2; for (let r = 14; r < 92; r += 2) R(g, '#bfe6ff', 138 + Math.cos(a) * r, 108 + Math.sin(a) * r * .86, 2, 2); [34, 58, 78].forEach((r) => [-1, 1].forEach((s) => { for (let j = 0; j < 14; j += 2) R(g, '#e8f9ff', 138 + Math.cos(a) * r + Math.cos(a + s) * j, 108 + (Math.sin(a) * r + Math.sin(a + s) * j) * .86, 2, 2); })); } g.globalAlpha = 1; },
9: (g, t, k) => { g.globalAlpha = .35; for (let y = 54; y < 110; y += 2) { const w = (y - 50) * 1.13; R(g, '#5a3018', 138 - w, y, w * 2, 2); } R(g, '#6d4a2b', 72, 110, 134, 70); g.globalAlpha = 1; R(g, '#3b2412', 70, 177, 136, 7); R(g, '#8a6238', 70, 178, 136, 2); R(g, '#3b2412', 70, 107, 136, 5); R(g, '#1c1008', 126, 142, 24, 36); R(g, '#7a4a24', 128, 144, 20, 34); R(g, '#ffe08a', 143, 160, 2, 3); },
12: (g, t, k, o) => { const b = Math.sin(t * 1.3) * 2; [[44, 78, 34], [92, 126, 44]].forEach(([y0, y1, w]) => { for (let y = y0; y < y1; y += 2) { const q = Math.sin((y - y0) / (y1 - y0) * Math.PI) * (6 + b); R(g, y % 12 < 2 ? '#c9d8ea' : '#eef5ff', 138 - w - q * .4, y, w * 2 + q, 2); } }); for (let y = 164; y < 198; y += 2) { const w = 82 - (y - 164) * 1.1; R(g, y % 8 < 2 ? '#4a321c' : '#6b4a2a', 138 - w, y, w * 2, 2); } R(g, '#e0564a', 138, 18, 16 + b, 7); curve([62, 164], [138, 88], 6).forEach(([x, y], i) => { if (i % 3) R(g, '#2c1c10', x, y, 1, 1); }); curve([214, 164], [138, 88], 6).forEach(([x, y], i) => { if (i % 3) R(g, '#2c1c10', x, y, 1, 1); }); },
13: (g, t, k) => { const f = Math.sin(t * 1.6) * 2; [-1, 1].forEach((s) => { for (let i = 0; i < 9; i++) { const x = 138 + s * (18 + i * 11), y = 104 - Math.sin(i / 8 * 2.4) * 36 + 10, h = 26 + Math.sin(i / 8 * 3) * 34; for (let j = 0; j < h; j += 2) R(g, j > h - 6 ? '#7a5526' : i % 2 ? '#c79a4c' : '#b0853c', x + s * j * .22 - 5, y + j + f * i / 8, 10 - j / h * 4, 2); } }); },
10: (g, t, k) => { R(g, '#0d0a08', 52, 42, 172, 40); R(g, '#4f545c', 54, 44, 168, 36); R(g, '#6b7078', 54, 44, 168, 5); R(g, '#33373d', 54, 74, 168, 6); [62, 212].forEach((x) => R(g, '#a9b0ba', x, 58, 4, 4)); },
17: (g, t, k) => { for (let y = -92; y <= 92; y += 2) { const a = Math.sqrt(92 * 92 - y * y), q = 74 * 74 - y * y, x0 = 168 - a, x1 = q > 0 ? 194 - Math.sqrt(q) : 168 + a * .3; if (x1 > x0 && 110 + y > 6) R(g, '#4a5876', x0, 110 + y, x1 - x0, 2); } [[92, 90, 6], [96, 146, 8], [132, 178, 5]].forEach(([x, y, r]) => disc(g, '#3d4963', x, y, r)); },
18: (g, t, k) => { for (let y = -66; y <= 66; y += 2) { const w = Math.sqrt(1 - (y / 66) ** 2) * 98 * (1 - Math.abs(y) / 160); g.globalAlpha = .5; R(g, k(-.72), 138 - w, 112 + y, w * 2, 2); } g.globalAlpha = 1; disc(g, k(-.55), 138, 98, 30); disc(g, '#0a0412', 138, 98, 21); },
15: (g, t, k) => { disc(g, k(-.5), 138, 110, 34); disc(g, '#0c0818', 138, 110, 28); for (let i = 0; i < 40; i++) { const a = i * .157 + t * .5, r = 33 + i % 4; R(g, i % 3 ? k(.2) : k(.7), 138 + Math.cos(a) * r, 110 + Math.sin(a) * r, 2, 2); } },
11: (g, t, k) => { [[60, 192], [190, 192]].forEach(([x, y]) => R(g, '#3a2a20', x, y, 6, 14)); }
};
