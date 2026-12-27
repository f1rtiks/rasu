// ---------- перехід: інвентар -> дерево ----------
const IX = 112, BTN = [IX + 142, OY + 70], TIME = 1.6;
const io = (v) => v < .5 ? 4 * v * v * v : 1 - (-2 * v + 2) ** 3 / 2, c1 = (v) => Math.max(0, Math.min(1, v)), seg = (p, a, b) => c1((p - a) / (b - a)), lerp = (a, b, q) => [a[0] + (b[0] - a[0]) * q, a[1] + (b[1] - a[1]) * q];
// корені від центра до країв екрана, центр у (0, 0)
const FAN = Array.from({ length: 34 }, (_, i) => { const a = i / 34 * 6.283 + rnd(i) * .12, r = 345, m = 60 + rnd(i + 5) * 40, s = (i % 2 ? 1 : -1) * 16, p1 = [Math.cos(a) * m - Math.sin(a) * s, Math.sin(a) * m + Math.cos(a) * s], p2 = [Math.cos(a) * r, Math.sin(a) * r]; return curve([0, 0], p1, s * .4).concat(curve(p1, p2, -s * .8)); });
const base = { draw: Component.prototype.draw, vals: Component.prototype.renderVals, mount: Component.prototype.componentDidMount };
Object.assign(Component.prototype, INV, {
componentDidMount() {
const mk = () => { const c = document.createElement('canvas'); c.width = 400; c.height = 225; const g = c.getContext('2d'); g.imageSmoothingEnabled = false; return g; };
this.gA = mk(); this.gB = mk(); this.p = 0; this.dir = 0; this.h = [0, 0]; this.grow = 1;
base.mount.call(this);
},
open() { if (this.p > 0) return; this.setState({ scr: 'move', hov: 0 }); this.on = { o0: 1 }; this.parts = []; this.dir = 1; },
back() { if (this.p >= 1) { this.setState({ scr: 'move' }); this.dir = -1; } },
drawInv(g, t, dt) {
const ri = this.state.race, c = RACES[ri].rgb, T = TH[ri], k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q));
this.grow = Math.min(1, this.grow + dt / 1.5); const w = this.state.hov ? 1 : 0; this.h[0] += (w - this.h[0]) * Math.min(1, dt * 12);
const a = ramp(this.grow, .7), pop = Math.min(1, this.grow * 3), beat = Math.max(0, Math.sin(t * 2.4)) ** 6;
BG[ri](g, t, k); R(g, 'rgba(6,6,10,.72)', 0, 0, 400, 225); this.inv(g, IX, OY, c);
g.fillStyle = '#404040'; g.font = "8px 'Rasy Body'"; g.textBaseline = 'alphabetic'; g.fillText('Створення', IX + 97, OY + 14);
this.button1(g, c, T, k, IX, t, a, pop, beat);
},
draw(t, dt) {
if (!this.canvas) return;
if (this.dir) { const v = this.mq.matches ? 9 : dt / TIME * (this.dir < 0 ? 1.4 : 1); this.p = c1(this.p + v * this.dir); if (this.p >= 1 || this.p <= 0) { this.dir = 0; this.setState({ scr: this.p >= 1 ? 'tree' : 'inv' }); } }
const cv = this.canvas; if (!cv) return;
const g = cv.getContext('2d'); g.imageSmoothingEnabled = false;
const p = ramp(this.p, .42);
if (p < 1) this.drawInv(this.gA, t, p > 0 ? 0 : dt);
if (p > 0) { this.canvas = { getContext: () => this.gB }; base.draw.call(this, t, p > .8 || this.dir < 0 ? dt : 0); this.canvas = cv; }
const A = this.gA.canvas, B = this.gB.canvas;
if (p <= 0) { g.drawImage(A, 0, 0); return; } if (p >= 1) { g.drawImage(B, 0, 0); return; }
const ri = this.state.race, c = RACES[ri].rgb, T = TH[ri], k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q));
const X = { g, A, B, p, t, c, T, k, ri, U: ['wood', css(mix(c, DARK, .84)), css(mix(c, hex(T[2]), .35).map((v) => Math.round(v * .6))), k(.05)] };
this.mPull(X);
},
// віяло коренів: q 0 нічого, 1 закрито весь екран
fan({ g, T, t, k, U, p }, o, q) {
if (q <= 0) return; const u = c1(q * 1.12), len = c1((u * .45 + u * u * (3 - 2 * u) * .55) * 1.04), w = 3 + q * q * q * 54, cut = FAN.map((r) => r.slice(0, Math.ceil(r.length * len)));
if (q > .985) R(g, U[2], 0, 0, 400, 225);
g.save(); g.translate(Math.round(o[0]), Math.round(o[1]));
for (let s = 0; s < 3; s++) cut.forEach((r, i) => { if (s < 2 || i % 2) limb(g, U, r, w, Math.max(2, w * .8), s, t, i); });
cut.forEach((r, i) => { for (let j = (i * 7) % 26 + 8; j < r.length; j += 26) { const [x, y] = r[j], d = i % 2 ? 1 : -1, lx = x + d * (w * .3 + 2), ly = y - 2; R(g, T[1], lx - 1, ly - 1, T[5] + 2, T[6] + 2); R(g, T[4][(i + j) % 3], lx, ly, T[5], T[6]); } for (let j = 0; j < r.length; j += 2) { const h = ((j * .02 - p * 3 + i * .3) % 1 + 1) % 1; if (h > .8) R(g, k(.55), r[j][0], r[j][1], 2, 2); } });
g.restore();
},
// серцевина: m 0 кнопка зі знаком раси, 1 перший орб дерева
core({ g, t, c, k, ri }, o, m, sq) {
const x = Math.round(o[0]), y = Math.round(o[1]), r = 11 + Math.round(Math.sin(m * Math.PI) * 2); g.save(); g.translate(x, y); if (sq) g.scale(1 + sq, 1 - sq);
if (m < .5) { const s = Math.round(11 * (1 - m * .4)), z = Math.round(m * 12); [[k(-.85), 2], [k(.2), 1], [k(-.55), 0]].forEach(([q, d]) => { for (let v = -s - d; v < s + d; v++) { const e = Math.max(0, Math.abs(v + .5) - (s + d - 2 - z)), w = s + d - Math.round(e * .8); R(g, q, -w, v, w * 2, 1); } }); const q = k(-.88); icon(g, RACES[ri].icon, -6, -5, 1, q, q, q, q); icon(g, RACES[ri].icon, -6, -6, 1, k(.6), '#fff', q, q); }
else orb(g, c, 0, 0, 0, t, r, true, false, 1, m > .8);
g.restore();
},
glow({ g, k }, o, r) { [[r, -.35], [r * .7, -.1], [r * .4, .4]].forEach(([q, z]) => { if (q >= 1) { g.globalAlpha = .45; disc(g, k(z), Math.round(o[0]), Math.round(o[1]), Math.round(q)); g.globalAlpha = 1; } }); },
mPull(X) {
const BASE = LAY[X.ri].orb[0], { g, A, B, p, t, k, U } = X, q = p < .5 ? seg(p, 0, .4) : 1 - seg(p, .62, 1), z = seg(p, .25, .78), mv = z * z * (3 - 2 * z), o = lerp(BTN, BASE, mv);
g.drawImage(p < .5 ? A : B, 0, 0); this.fan(X, o, q);
// натягнутий корінь: спершу долітає до землі, потім скорочується
const L = seg(p, .06, .27), end = lerp(BTN, BASE, L), sag = Math.sin(p * 60) * (mv > 0 && mv < 1 ? 1.6 : 0) + (1 - L) * 14;
if (mv < 1 && L > 0) { const r = curve(o, end, sag); const V = ['wood', '#0b0407', k(.22), k(.7)]; [0, 1, 2].forEach((s) => limb(g, V, r, 9 - mv * 2, 6, s, t, 3)); r.forEach(([x, y], i) => { if (((i * .06 - p * 9) % 1 + 1) % 1 > .7) R(g, '#fff', x - 1, y - 1, 2, 2); }); if (L >= 1) this.glow(X, BASE, 16 * (1 - mv * .5)); }
this.core(X, o, seg(p, .4, .66), Math.sin(mv * Math.PI) * .18);
},
renderVals() {
const v = base.vals.call(this), st = this.state, scr = st.scr || 'inv', c = RACES[st.race].rgb, px = (n) => n * 4 + 'px';
return { ...v, ui: scr === 'tree' ? 1 : 0, vis: scr === 'tree' ? 'visible' : 'hidden',
spots: scr === 'inv' ? [{ x: px(IX + 130), y: px(OY + 57), go: () => this.open(), enter: () => this.setState({ hov: 1 }), leave: () => this.setState({ hov: 0 }) }] : [],
tips: scr === 'inv' && st.hov ? [{ x: px(IX + 110), y: px(OY + 36) }] : [],
hint: scr === 'tree' ? 'Назад в інвентар' : 'Відкрити дерево', flip: () => (this.p >= 1 ? this.back() : this.open()) };
}
});
