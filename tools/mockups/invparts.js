const OY = 27;
// жили: від кнопки в щілини між слотами (координати панелі інвентаря)
const path = (pts) => { let o = []; for (let i = 1; i < pts.length; i++) o = o.concat(curve(pts[i - 1], pts[i], i % 2 ? 2 : -2)); return o; };
const V1 = [[[142, 70], [156, 62], [167, 54], [172, 40], [170, 24], [173, 12]], [[142, 70], [160, 74], [172, 80], [173, 100], [171, 124], [173, 146]], [[142, 70], [140, 81], [122, 82], [96, 82], [70, 82], [44, 82]], [[142, 70], [132, 58], [118, 56], [100, 57], [92, 48]], [[142, 70], [148, 56], [144, 48], [150, 44]], [[142, 70], [152, 80], [150, 83]], [[156, 62], [150, 52], [138, 52]]].map(path);
const INV = {
slot(g, x, y, s) { R(g, '#373737', x - 1, y - 1, s + 1, 1); R(g, '#373737', x - 1, y - 1, 1, s + 1); R(g, '#fff', x, y + s, s + 1, 1); R(g, '#fff', x + s, y, 1, s + 1); R(g, '#8b8b8b', x, y, s, s); },
inv(g, x, y, c) {
R(g, '#000', x + 2, y, 172, 166); R(g, '#000', x, y + 2, 176, 162); R(g, '#000', x + 1, y + 1, 174, 164);
R(g, '#fff', x + 1, y + 2, 173, 162); R(g, '#fff', x + 2, y + 1, 172, 163); R(g, '#555', x + 3, y + 3, 172, 161); R(g, '#555', x + 4, y + 163, 170, 2); R(g, '#c6c6c6', x + 3, y + 3, 170, 160);
for (let i = 0; i < 4; i++) this.slot(g, x + 8, y + 8 + i * 18, 16);
R(g, '#373737', x + 25, y + 7, 51, 72); R(g, '#fff', x + 26, y + 8, 51, 72); R(g, '#000', x + 26, y + 8, 49, 70);
const w = (q) => css(mix(c, WHITE, q)), d = (q) => css(mix(c, DARK, q)), px = x + 50, py = y + 14;
R(g, '#caa58c', px - 8, py, 16, 16); R(g, d(.6), px - 8, py, 16, 5); R(g, d(.6), px - 8, py, 2, 9); R(g, d(.6), px + 6, py, 2, 9); R(g, w(.2), px - 5, py + 8, 3, 2); R(g, w(.2), px + 2, py + 8, 3, 2); R(g, '#8f6a55', px - 2, py + 12, 4, 1);
R(g, d(.35), px - 8, py + 16, 16, 22); R(g, d(.5), px - 14, py + 16, 6, 22); R(g, d(.5), px + 8, py + 16, 6, 22); R(g, '#caa58c', px - 14, py + 34, 6, 4); R(g, '#caa58c', px + 8, py + 34, 6, 4); R(g, w(.1), px - 1, py + 18, 2, 14); R(g, '#2b2832', px - 8, py + 38, 8, 20); R(g, '#37333f', px, py + 38, 8, 20);
this.slot(g, x + 77, y + 62, 16);
for (let i = 0; i < 4; i++) this.slot(g, x + 98 + i % 2 * 18, y + 18 + (i >> 1) * 18, 16);
R(g, '#8b8b8b', x + 136, y + 35, 10, 3); [[0, 9], [1, 7], [2, 5], [3, 3], [4, 1]].forEach(([i, h]) => R(g, '#8b8b8b', x + 145 + i, y + 36 - (h >> 1), 1, h));
this.slot(g, x + 154, y + 28, 16);
for (let r = 0; r < 3; r++) for (let i = 0; i < 9; i++) this.slot(g, x + 8 + i * 18, y + 84 + r * 18, 16);
for (let i = 0; i < 9; i++) this.slot(g, x + 8 + i * 18, y + 142, 16);
[[IC.pick, '#8d6a42', '#d8dde4', 0, 142], [IC.food, '#b5613c', '#e8d8c0', 2, 142], [IC.bomb, '#444', '#bbb', 5, 102], [IC.gear, '#c47a4a', '#f0b080', 7, 84], [IC.shield, '#6d7f9a', '#c8d4e4', 1, 120], [IC.drop, '#4a86d0', '#cfe4ff', 4, 84]].forEach(([ic, m, o, sx, sy]) => icon(g, ic, x + 10 + sx * 18, y + sy + 2, 1, m, o, '#222', '#222'));
// кнопка книжки крафтів
const bx = x + 104, by = y + 61; R(g, '#000', bx, by, 20, 18); R(g, '#aaa', bx + 1, by + 1, 18, 16); R(g, '#6f6f6f', bx + 2, by + 2, 17, 15); R(g, '#8f8f8f', bx + 2, by + 2, 16, 13); R(g, '#4f7a35', bx + 4, by + 4, 12, 10); R(g, '#6ea04a', bx + 5, by + 4, 10, 8); R(g, '#e8dfc8', bx + 5, by + 12, 11, 2); R(g, '#e3c26a', bx + 8, by + 6, 4, 4);
},
veins(g, T, c, list, ox, t, a, w0) {
const k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q)), U = ['wood', css(mix(c, DARK, .82)), css(mix(c, hex(T[2]), .35).map((v) => Math.round(v * .72))), k(.25)];
const cut = list.map((p) => p.slice(0, Math.max(0, Math.ceil(p.length * a))).map(([x, y]) => [x + ox, y + OY]));
// тріщини панелі під коренем
cut.forEach((p, j) => p.forEach(([x, y], i) => { if (i % 7 === 3) { const s = (i + j) % 2 ? 1 : -1; R(g, 'rgba(40,30,34,.55)', x + s * 3, y - 1, 2, 1); R(g, 'rgba(40,30,34,.4)', x + s * 5, y - 2, 2, 1); } }));
for (let q = 0; q < 2; q++) cut.forEach((p, j) => limb(g, U, p, w0, 2, q, t, j));
cut.forEach((p, j) => p.forEach(([x, y], i) => { const w = w0 + (2 - w0) * i / list[j].length, h = ((i * .04 - t * .7 + j * .2) % 1 + 1) % 1; if (w > 2.4) R(g, h > .8 ? k(.7) : k(.12), x - 1, y - 1, 1, 1); else if (h > .84) R(g, k(.6), x - 1, y - 1, 2, 2); }));
cut.forEach((p, j) => [.45, .75, 1].forEach((q, m) => { const i = Math.floor(q * (list[j].length - 1)); if (i < p.length && list[j].length > 14) { const [x, y] = p[i], s = (j + m) % 2 ? 1 : -1, lx = x + s * 3, ly = y - 3 + Math.round(Math.sin(t * 1.5 + j + m) * .6); R(g, T[1], lx - 1, ly - 1, T[5] + 2, T[6] + 2); R(g, T[4][m], lx, ly, T[5], T[6]); } }));
},
button1(g, c, T, k, ox, t, a, pop, beat) {
const ri = this.state.race, x = ox + 142, y = OY + 70, h = Math.round(this.h[0] * 2 + beat);
this.veins(g, T, c, V1, ox, t, a, 5);
const s = Math.round(pop * 10); if (s > 2) {
const box = (q, m) => { R(g, q, x - m, y - m + 2, m * 2, m * 2 - 4); R(g, q, x - m + 2, y - m, m * 2 - 4, m * 2); R(g, q, x - m + 1, y - m + 1, m * 2 - 2, m * 2 - 2); };
if (h) box(k(-.2), s + 2 + h); box(css(mix(c, DARK, .85)), s + 2); box(k(-.35), s + 1); R(g, k(.35), x - s + 1, y - s, s * 2 - 3, 1); R(g, k(.35), x - s, y - s + 1, 1, s * 2 - 3); box(k(-.62 + this.h[0] * .25), s - 1);
if (s > 8) { const q = k(-.85); icon(g, RACES[ri].icon, x - 6, y - 5, 1, q, q, q, q); icon(g, RACES[ri].icon, x - 6, y - 6, 1, k(.55 + beat * .3), '#fff', q, q); }
[[-s - 1, -s], [s - 1, -s - 1], [-s - 1, s - 2], [s - 1, s - 1]].forEach(([u, v], i) => { R(g, T[1], x + u - 1, y + v - 1, 5, 5); R(g, T[4][i % 3], x + u, y + v, 3, 3); });
R(g, '#000', x + s - 2, y - s - 3, 6, 6); R(g, Math.sin(t * 4) > -.3 ? '#ffd84a' : '#c98f1e', x + s - 1, y - s - 2, 4, 4); }
}
};
