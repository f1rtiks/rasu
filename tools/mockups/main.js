class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { cur: 0, shown: 0, fade: 1 };
this.cv = (el) => { this.canvas = el; };
this.stage = (el) => {
if (this.stageEl) this.stageEl.removeEventListener('wheel', this.onWheel);
this.stageEl = el;
if (el) el.addEventListener('wheel', this.onWheel, { passive: false });
};
this.acc = 0; this.last = 0;
this.onWheel = (e) => {
if (e.ctrlKey) return;
e.preventDefault(); e.stopPropagation();
const now = performance.now();
if (now - this.last > 250) this.acc = 0;
this.acc += e.deltaMode ? e.deltaY * 40 : e.deltaY;
if (Math.abs(this.acc) >= 40 && now - this.last > 90) { this.last = now; const s = Math.sign(this.acc); this.acc = 0; this.go(this.state.cur + s); }
};
// стан анімації
this.ang = 0; this.goal = 0; this.col = RACES[0].rgb.slice();
this.from = 0; this.to = 0; this.tt = 1; this.trail = [];
}
componentDidMount() {
this.mq = matchMedia('(prefers-reduced-motion: reduce)');
const mk = () => { const c = document.createElement('canvas'); c.width = c.height = 100; return c.getContext('2d'); };
this.A = mk(); this.B = mk(); this.O = mk(); this.M = mk();
disc(this.M, '#fff', 50, 50, 49);
this.prevT = performance.now();
const loop = (now) => { this.raf = requestAnimationFrame(loop); if (now - this.prevT < 15) return; const dt = Math.min(.05, (now - this.prevT) / 1000); this.prevT = now; this.draw(this.mq.matches ? 0 : now / 1000, dt); };
this.raf = requestAnimationFrame(loop);
}
componentWillUnmount() { cancelAnimationFrame(this.raf); clearTimeout(this.sw); if (this.stageEl) this.stageEl.removeEventListener('wheel', this.onWheel); }
go(i) {
const n = ((i % N) + N) % N;
if (n === this.state.cur) return;
let d = n - this.state.cur; if (d > N / 2) d -= N; if (d < -N / 2) d += N;
this.goal += d;
this.from = this.tt > .5 ? this.to : this.from; this.to = n; this.tt = 0;
this.setState({ cur: n, fade: 0 });
clearTimeout(this.sw);
this.sw = setTimeout(() => this.setState({ shown: n, fade: 1 }), 180);
}
scene(g, i, t, withIcon) {
const c = RACES[i].rgb, k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q));
for (let b = 0; b < 10; b++) R(g, css(mix(mix(c, DARK, .72), mix(c, WHITE, .12), b / 11)), 0, b * 10, 100, 10);
SCENES[i](g, t, k);
if (withIcon) this.big(g, i, 0);
}
big(g, i, dy) {
const r = RACES[i], k = '#08080d', x = 26, y = 26 + dy;
[[-2, 0], [2, 0], [0, -2], [0, 4], [-2, 2], [2, 2]].forEach(([a, b]) => icon(g, r.icon, x + a, y + b, 4, k, k, k, k));
const c = r.rgb;
if (r.night) { icon(g, r.icon, x, y, 4, '#1b0b14', '#1b0b14', '#1b0b14', '#ff5a6e'); return; }
icon(g, r.icon, x, y, 4, css(mix(c, WHITE, .3)), css(mix(c, WHITE, .78)), css(mix(c, DARK, .6)), '#fff');
}
draw(t, dt) {
const cv = this.canvas; if (!cv) return;
const g = cv.getContext('2d'), still = this.mq.matches;
const target = RACES[this.to].rgb, ease = still ? 1 : 1 - Math.exp(-dt * 9);
if (still) this.ang = this.goal; else for (let n = 0; n < 4; n++) { const h = dt / 4; this.vel = (this.vel || 0) + ((this.goal - this.ang) * 210 - (this.vel || 0) * 27) * h; this.ang += this.vel * h; }
this.colF = (this.colF || target.slice()).map((v, i) => v + (target[i] - v) * ease);
const c = this.colF.map(Math.round);
this.tt = still ? 1 : Math.min(1, this.tt + dt / .72);
// тло
R(g, css(mix(c, DARK, .9)), 0, 0, 400, 225);
[[176, .86], [138, .81], [104, .75]].forEach(([r, k]) => disc(g, css(mix(c, DARK, k)), CX, CY, r));
const f = FALL[RACES[this.to].f];
for (let i = 0; i < 70; i++) {
const s = .5 + rnd(i + 3) * .9, x = ((rnd(i) * 420 + f[0] * s * t) % 420 + 420) % 420 - 10, y = ((rnd(i + 90) * 240 + f[1] * s * t) % 240 + 240) % 240 - 8;
R(g, f[2][i % 2], x, y, f[3][0], f[3][1]);
}
// барабан
disc(g, '#000', CX, CY, 78); disc(g, css(mix(c, WHITE, .25)), CX, CY, 77); disc(g, css(mix(c, DARK, .45)), CX, CY, 76); disc(g, css(mix(c, DARK, .72)), CX, CY, 74);
for (let i = 0; i < N; i++) { const a = (i + .5) * STEP - Math.PI / 2; [54, 73].forEach((q) => R(g, css(mix(c, WHITE, .25)), CX + Math.cos(a) * q - .5, CY + Math.sin(a) * q - .5, 2, 2)); }
const at = (i, r) => { const a = i * STEP - Math.PI / 2; return [Math.round(CX + Math.cos(a) * r), Math.round(CY + Math.sin(a) * r)]; };
for (let i = 0; i < N; i++) { const [x, y] = at(i, RING); disc(g, css(mix(c, DARK, .86)), x, y, 8); }
// рухоме коло з піксельним слідом
const gap = this.goal - this.ang;
if (!still && Math.abs(gap) > .02) for (let i = 1; i < 7; i++) { const [x, y] = at(this.ang - gap * i * .13, RING); disc(g, css(mix(c, DARK, .25 + i * .09)), x, y, 8 - i); }
const [mx, my] = at(this.ang, RING), pulse = still ? 0 : (Math.sin(t * 4) > .4 ? 1 : 0);
disc(g, '#000', mx, my, 11 + pulse); disc(g, css(mix(c, WHITE, .72)), mx, my, 10 + pulse); disc(g, css(c), mx, my, 9);
R(g, css(mix(c, WHITE, .35)), mx - 4, my - 8, 8, 1);
RACES.forEach((r, i) => {
const [x, y] = at(i, RING); let d = Math.abs((this.ang - i) % N + N) % N; d = Math.min(d, N - d); const near = Math.max(0, 1 - d);
const m = mix(mix(r.rgb, WHITE, .28), WHITE, near), dk = near > .5 ? mix(r.rgb, DARK, .6) : mix(r.rgb, DARK, .35);
if (near > .3) icon(g, r.icon, x - 6, y - 5, 1, css(mix(c, DARK, .6)), css(mix(c, DARK, .6)), css(mix(c, DARK, .6)), css(mix(c, DARK, .6)));
icon(g, r.icon, x - 6, y - 6, 1, css(m), css(mix(mix(r.rgb, WHITE, .75), near > .5 ? mix(r.rgb, WHITE, .6) : WHITE, near)), css(dk), css(near > .5 ? r.rgb : DARK));
});
// центр
disc(g, '#000', CX, CY, 52); disc(g, css(mix(c, WHITE, .45)), CX, CY, 51);
const p = this.tt, O = this.O;
O.globalCompositeOperation = 'source-over';
if (p >= 1) this.scene(O, this.to, t, true);
else this.change(O, ramp(p, .7), t);
O.globalCompositeOperation = 'destination-in'; O.drawImage(this.M.canvas, 0, 0);
g.drawImage(O.canvas, CX - 50, CY - 50);
}
change(O, p, t) {
this.scene(this.A, this.from, t, true); this.scene(this.B, this.to, t, true);
O.drawImage(this.A.canvas, 0, 0);
const B = this.B.canvas, dir = this.to * STEP - Math.PI / 2, sx = 50 + Math.cos(dir) * 50, sy = 50 + Math.sin(dir) * 50, c2 = RACES[this.to].rgb;
const e = p, rad = e * 122;
for (let y = 0; y < 50; y++) for (let x = 0; x < 50; x++) {
const X = x * 2, Y = y * 2, a = Math.atan2(Y - sy, X - sx), d = Math.hypot(X - sx, Y - sy) + Math.sin(a * 9 + t * 14) * 3 + (rnd(x * 3 + y * 71) - .5) * 5;
if (d < rad - 9) O.drawImage(B, X, Y, 2, 2, X, Y, 2, 2);
else if (d < rad) { const z = (rad - d) / 9; R(O, z > .66 ? css(mix(c2, WHITE, .75)) : z > .33 ? css(c2) : css(mix(c2, DARK, .45)), X, Y, 2, 2); }
}
}
renderVals() {
const st = this.state, r = RACES[st.shown], c = r.rgb, L = ['I', 'II', 'III', 'IV', 'V'];
const pairs = (s) => s.split(';').map((q) => { const [t, l] = q.split('|'); return { t, l }; });
const abil = (s) => s.split(';').map((q) => { const i = q.indexOf(':'); return i < 0 ? { n: q, d: '' } : { n: q.slice(0, i), d: q.slice(i) }; });
const works = st.shown === 0;
return {
stage: this.stage, cv: this.cv, r, alt: 'Барабан із 20 рас. Обрано: ' + r.n,
fade: st.fade,
nameSize: (r.n.length > 10 ? 28 : r.n.length > 8 ? 40 : 48) + 'px',
cols: r.t.map((s) => Math.max(150, Math.round(70 + s.length * 2)) + 'fr').join(' '),
light: css(mix(c, WHITE, .62)), soft: css(mix(c, WHITE, .72)), shade: css(mix(c, DARK, .6)), panel: css(mix(c, DARK, .86)), edge: css(mix(c, DARK, .25)),
plus: pairs(r.p), minus: pairs(r.m),
tiers: r.t.map((s, i) => ({ l: L[i], items: abil(s) })),
slots: RACES.map((q, i) => { const a = i * STEP - Math.PI / 2; return { n: q.n, x: Math.round((CX + Math.cos(a) * RING) * 4 - 36) + 'px', y: Math.round((CY + Math.sin(a) * RING) * 4 - 36) + 'px', pick: () => this.go(i) }; }),
locked: !works, btn: works ? 'Обрати расу' : 'Скоро',
btnBg: works ? css(mix(c, DARK, .12)) : '#3d3d42', btnHi: works ? css(mix(c, WHITE, .4)) : '#56565c', btnLo: works ? css(mix(c, DARK, .5)) : '#29292d', btnInk: works ? '#ffffff' : '#c4c4ca',
count: (st.cur + 1) + ' / ' + N,
};
}
}
