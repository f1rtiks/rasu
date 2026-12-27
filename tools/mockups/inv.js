const RACEBTN = (self) => RACES.map((q, i) => ({ n: q.n, bg: i === self.state.race ? css(q.rgb) : '#1b1b22', bd: i === self.state.race ? '#1b1b22' : '#ececf1', px: q.icon.map((row, y) => row.split('').map((ch, x) => ch === '.' ? '' : 'M' + x + ' ' + y + 'h1v1h-1z').join('')).join(''), ink: i === self.state.race ? '#ffffff' : css(mix(q.rgb, WHITE, .3)), pick: () => self.setRace(i) }));
const OX = [14, 202], OY = 27;
// жили: від кнопки в щілини між слотами (координати панелі інвентаря)
const path = (pts) => { let o = []; for (let i = 1; i < pts.length; i++) o = o.concat(curve(pts[i - 1], pts[i], i % 2 ? 2 : -2)); return o; };
const V1 = [[[142, 70], [156, 62], [167, 54], [172, 40], [170, 24], [173, 12]], [[142, 70], [160, 74], [172, 80], [173, 100], [171, 124], [173, 146]], [[142, 70], [140, 81], [122, 82], [96, 82], [70, 82], [44, 82]], [[142, 70], [132, 58], [118, 56], [100, 57], [92, 48]], [[142, 70], [148, 56], [144, 48], [150, 44]], [[142, 70], [152, 80], [150, 83]], [[156, 62], [150, 52], [138, 52]]].map(path);
const V2 = [[[176, 62], [166, 54], [152, 56], [140, 54], [128, 58]], [[176, 62], [164, 72], [150, 78], [128, 82], [100, 82], [76, 82]], [[176, 62], [173, 42], [172, 26], [166, 8], [148, 5]], [[176, 62], [173, 84], [172, 106], [173, 130], [171, 150]], [[150, 78], [146, 70], [134, 71]], [[172, 26], [174, 14], [176, 4]]].map(path);
const DRIP = [[[182, 68], [186, 80], [184, 92]], [[176, 72], [180, 88], [178, 104], [181, 114]], [[186, 58], [190, 62], [189, 74]]].map(path);

class Component extends DCLogic {
constructor(props) { super(props); this.state = { race: 0, hov: -1 }; this.cv = (el) => { this.canvas = el; }; this.grow = 1; this.h = [0, 0]; }
componentDidMount() {
this.mq = matchMedia('(prefers-reduced-motion: reduce)'); this.last = performance.now();
const loop = (now) => { this.raf = requestAnimationFrame(loop); if (now - this.last < 15) return; const dt = Math.min(.05, (now - this.last) / 1000); this.last = now; this.draw(this.mq.matches ? 1 : now / 1000, dt); };
this.raf = requestAnimationFrame(loop);
}
componentWillUnmount() { cancelAnimationFrame(this.raf); }
setRace(i) { this.setState({ race: i }); this.grow = 0; }
slot(g, x, y, s) { R(g, '#373737', x - 1, y - 1, s + 1, 1); R(g, '#373737', x - 1, y - 1, 1, s + 1); R(g, '#fff', x, y + s, s + 1, 1); R(g, '#fff', x + s, y, 1, s + 1); R(g, '#8b8b8b', x, y, s, s); }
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
}
veins(g, T, c, list, ox, t, a, w0) {
const k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q)), U = ['wood', css(mix(c, DARK, .82)), css(mix(c, hex(T[2]), .35).map((v) => Math.round(v * .72))), k(.25)];
const cut = list.map((p) => p.slice(0, Math.max(0, Math.ceil(p.length * a))).map(([x, y]) => [x + ox, y + OY]));
// тріщини панелі під коренем
cut.forEach((p, j) => p.forEach(([x, y], i) => { if (i % 7 === 3) { const s = (i + j) % 2 ? 1 : -1; R(g, 'rgba(40,30,34,.55)', x + s * 3, y - 1, 2, 1); R(g, 'rgba(40,30,34,.4)', x + s * 5, y - 2, 2, 1); } }));
for (let q = 0; q < 2; q++) cut.forEach((p, j) => limb(g, U, p, w0, 2, q, t, j));
cut.forEach((p, j) => p.forEach(([x, y], i) => { const w = w0 + (2 - w0) * i / list[j].length, h = ((i * .04 - t * .7 + j * .2) % 1 + 1) % 1; if (w > 2.4) R(g, h > .8 ? k(.7) : k(.12), x - 1, y - 1, 1, 1); else if (h > .84) R(g, k(.6), x - 1, y - 1, 2, 2); }));
cut.forEach((p, j) => [.45, .75, 1].forEach((q, m) => { const i = Math.floor(q * (list[j].length - 1)); if (i < p.length && list[j].length > 14) { const [x, y] = p[i], s = (j + m) % 2 ? 1 : -1, lx = x + s * 3, ly = y - 3 + Math.round(Math.sin(t * 1.5 + j + m) * .6); R(g, T[1], lx - 1, ly - 1, T[5] + 2, T[6] + 2); R(g, T[4][m], lx, ly, T[5], T[6]); } }));
}
draw(t, dt) {
const cv = this.canvas; if (!cv) return;
const g = cv.getContext('2d'), ri = this.state.race, c = RACES[ri].rgb, T = TH[ri], k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q));
this.grow = this.mq.matches ? 1 : Math.min(1, this.grow + dt / 1.5);
const a = 1 - (1 - this.grow) ** 2, pop = Math.min(1, this.grow * 3), beat = Math.max(0, Math.sin(t * 2.4)) ** 6;
[0, 1].forEach((i) => { const w = this.state.hov === i ? 1 : 0; this.h[i] += (w - this.h[i]) * Math.min(1, dt * 12); });
BG[ri](g, t, k); R(g, 'rgba(6,6,10,.72)', 0, 0, 400, 225);
OX.forEach((x) => this.inv(g, x, OY, c));
// варіант 1
{ const ox = OX[0], x = ox + 142, y = OY + 70, h = Math.round(this.h[0] * 2 + beat);
this.veins(g, T, c, V1, ox, t, a, 5);
const s = Math.round(pop * 10); if (s > 2) {
const box = (q, m) => { R(g, q, x - m, y - m + 2, m * 2, m * 2 - 4); R(g, q, x - m + 2, y - m, m * 2 - 4, m * 2); R(g, q, x - m + 1, y - m + 1, m * 2 - 2, m * 2 - 2); };
if (h) box(k(-.2), s + 2 + h); box(css(mix(c, DARK, .85)), s + 2); box(k(-.35), s + 1); R(g, k(.35), x - s + 1, y - s, s * 2 - 3, 1); R(g, k(.35), x - s, y - s + 1, 1, s * 2 - 3); box(k(-.62 + this.h[0] * .25), s - 1);
if (s > 8) { const q = k(-.85); icon(g, RACES[ri].icon, x - 6, y - 5, 1, q, q, q, q); icon(g, RACES[ri].icon, x - 6, y - 6, 1, k(.55 + beat * .3), '#fff', q, q); }
[[-s - 1, -s], [s - 1, -s - 1], [-s - 1, s - 2], [s - 1, s - 1]].forEach(([u, v], i) => { R(g, T[1], x + u - 1, y + v - 1, 5, 5); R(g, T[4][i % 3], x + u, y + v, 3, 3); });
R(g, '#000', x + s - 2, y - s - 3, 6, 6); R(g, Math.sin(t * 4) > -.3 ? '#ffd84a' : '#c98f1e', x + s - 1, y - s - 2, 4, 4); } }
// варіант 2
{ const ox = OX[1], x = ox + 177, y = OY + 62, br = Math.sin(t * 1.8) * 1.1 + beat * 1.2 + this.h[1] * 2;
this.veins(g, T, c, V2, ox, t, a, 6); this.veins(g, T, c, DRIP, ox, t, a, 4);
const B = [[0, 0, 13], [-7, -9, 7], [6, -11, 7], [9, 5, 8], [-6, 10, 7], [3, 13, 6], [-10, 1, 6]].map(([u, v, r], i) => [Math.round(x + u), Math.round(y + v), Math.max(1, Math.round((r + (i ? Math.sin(t * 1.8 + i) * .8 : br * .7)) * pop))]);
const e = css(mix(c, DARK, .85)), bd = css(mix(mix(c, hex(T[2]), .3), DARK, .38));
B.forEach(([u, v, r]) => disc(g, e, u, v, r + 1)); B.forEach(([u, v, r]) => disc(g, bd, u, v, r)); B.slice(1).forEach(([u, v, r], i) => { disc(g, k(-.18), u - 1, v - 1, Math.max(1, r - 3)); R(g, k(.55), u - Math.round(r * .5), v - Math.round(r * .6), 2, 1); if (i % 2) R(g, e, u + 2, v + 2, 1, 1); });
if (pop >= 1) { const r = 9 + Math.round(this.h[1]); disc(g, e, x, y, r + 1); disc(g, k(.4), x, y, r); disc(g, k(-.68 + this.h[1] * .25), x, y, r - 1); const q = k(-.88); icon(g, RACES[ri].icon, x - 6, y - 5, 1, q, q, q, q); icon(g, RACES[ri].icon, x - 6, y - 6, 1, k(.55 + beat * .3), '#fff', q, q);
[[-13, -10], [13, -4], [-9, 15], [10, 13]].forEach(([u, v], i) => { R(g, T[1], x + u - 1, y + v - 1, T[5] + 2, T[6] + 2); R(g, T[4][i % 3], x + u, y + v, T[5], T[6]); });
R(g, '#000', x + 6, y - 13, 6, 6); R(g, Math.sin(t * 4) > -.3 ? '#ffd84a' : '#c98f1e', x + 7, y - 12, 4, 4);
const f = (t * .5) % 1; R(g, k(.1), ox + 181, OY + 116 + f * f * 40, 2, 3); } }
}
renderVals() {
const c = RACES[this.state.race].rgb, S = [[OX[0] + 130, OY + 57, 25, 25], [OX[1] + 162, OY + 46, 32, 34]], px = (v) => v * 4 + 'px';
return { cv: this.cv, races: RACEBTN(this), regrow: () => { this.grow = 0; }, light: css(mix(c, WHITE, .62)), panel: css(mix(c, DARK, .88)), edge: css(mix(c, DARK, .25)),
spots: S.map(([x, y, w, h], i) => ({ x: px(x), y: px(y), w: px(w), h: px(h), enter: () => this.setState({ hov: i }), leave: () => this.setState({ hov: -1 }) })),
tips: this.state.hov < 0 ? [] : [{ x: px(S[this.state.hov][0] - (this.state.hov ? 60 : 20)), y: px(S[this.state.hov][1] - 21) }] };
}
}
