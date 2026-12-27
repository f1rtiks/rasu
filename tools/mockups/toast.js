const RACEBTN = (self) => RACES.map((q, i) => ({ n: q.n, bg: i === self.state.race ? css(q.rgb) : '#1b1b22', bd: i === self.state.race ? '#1b1b22' : '#ececf1', px: q.icon.map((row, y) => row.split('').map((ch, x) => ch === '.' ? '' : 'M' + x + ' ' + y + 'h1v1h-1z').join('')).join(''), ink: i === self.state.race ? '#ffffff' : css(mix(q.rgb, WHITE, .3)), pick: () => self.setRace(i) }));
const EV = ['Квест узято', 'Поступ', 'Квест виконано', 'Провал', 'Новий ступінь'];
// звуки подій: узято, поступ, виконано, провал, новий ступінь
const TAKE = '/_blob/5d7b20271144a944a4bc10d0c272f41b';
const SOUNDS = [
{ n: 'У тон твоєму', u: [TAKE, '/_blob/af66bbbc07f19ed732ae475b19046ddc', '/_blob/256264a9cc51e8f5d492d6888e1b027a', '/_blob/cc3d24acc4512f87957cf205afe787f6', '/_blob/34c3f9c1060c65c42ece9802b9724566'] },
{ n: 'Kenney', u: [TAKE, '/_blob/727dde2dac282a5a28e9f493b4b0668d', '/_blob/1ffe7c7a7698c10d6b1d406f8bcfeac0', '/_blob/c86db0a5fa7d024a5b7d4eb21318632e', '/_blob/f7678b508379016db2e01d3f253c04d1'] }
];
const HH = 10, CYT = 166, UP = .22, M0 = .13, M1 = .46, HOLD = 3.3, B1 = 3.65, END = 3.9, VOLUME = .5;
const cl = (v) => Math.max(0, Math.min(1, v)), ss = (v) => v * v * v * (v * (v * 6 - 15) + 10);
// звідки з тла раси береться фон віконця
const SRC = [[20, 98], [40, 164], [60, 130], [30, 150], [60, 140], [60, 160], [36, 160], [40, 150], [30, 160], [60, 150], [30, 150], [40, 166], [36, 100], [30, 82], [60, 130], [40, 130], [30, 60], [0, 60], [40, 150], [0, 90]];
const msg = (r, e) => { const q = r ? QUESTS[r][2][0] : 'Дорога без світанку';
return [{ k: 'Квест узято', n: q }, { k: q, n: r ? 'Половину пройдено' : '2500 із 5000 блоків' }, { k: 'Квест виконано', n: q }, { k: 'Квест провалено', n: r ? q : 'Тебе торкнулося сонце' }, { k: 'Новий ступінь', n: 'IV · Герой' }][e]; };

class Component extends DCLogic {
constructor(props) { super(props); this.state = { race: 0, ev: 0, op: 1, snd: '' }; this.cv = (el) => { this.canvas = el; }; this.time = -1; this.parts = []; }
componentDidMount() {
this.mq = matchMedia('(prefers-reduced-motion: reduce)'); this.last = performance.now(); const o = document.createElement('canvas'); o.width = 400; o.height = 225; this.off = o.getContext('2d');
this.bufs = {}; SOUNDS.forEach((q) => q.u.forEach((u) => { if (!(u in this.bufs)) { this.bufs[u] = null; fetch(u).then((r) => r.arrayBuffer()).then((d) => { this.bufs[u] = d; }).catch(() => this.setState({ snd: 'Звук не завантажився' })); } }));
document.fonts && document.fonts.load("24px 'Rasy Body'", 'Їж').then(() => this.setState({}));
const loop = (now) => { this.raf = requestAnimationFrame(loop); if (now - this.last < 15) return; const dt = Math.min(.05, (now - this.last) / 1000); this.last = now; this.draw(this.mq.matches ? 1 : now / 1000, dt); };
this.raf = requestAnimationFrame(loop);
}
componentWillUnmount() { cancelAnimationFrame(this.raf); this.tm && this.tm.forEach(clearTimeout); }
play(ev) {
const u = SOUNDS[this.state.set || 0].u[ev], raw = this.bufs && this.bufs[u]; if (!raw) return;
try { const A = this.ac = this.ac || new (window.AudioContext || window.webkitAudioContext)(); A.resume(); this.dec = this.dec || {};
const go = (d) => { this.dec[u] = d; if (this.src) { try { this.src.stop(); } catch (e) {} } const s = this.src = A.createBufferSource(), v = A.createGain(); s.buffer = d; v.gain.value = VOLUME; s.connect(v); v.connect(A.destination); s.start(); };
this.dec[u] ? go(this.dec[u]) : A.decodeAudioData(raw.slice(0)).then(go).catch(() => this.setState({ snd: 'Браузер не зміг відтворити звук' })); } catch (e) { this.setState({ snd: 'Браузер не зміг відтворити звук' }); }
}
fire(ev, race) {
(this.tm || []).forEach(clearTimeout); this.setState({ ev, race: race == null ? this.state.race : race, op: 0 }); this.time = 0; this.parts = []; this.play(ev);
this.tm = [setTimeout(() => this.setState({ op: 1 }), 370), setTimeout(() => this.setState({ op: 0 }), HOLD * 1000 - 120)];
}
setRace(i) { this.fire(this.state.ev, i); }
burst(x, y, n, v0) { for (let i = 0; i < n; i++) { const a = i / n * 6.283 + rnd(i) * .5, v = v0 * (.4 + rnd(i + 9) * .8); this.parts.push([x, y, Math.cos(a) * v, Math.sin(a) * v - 10, .4 + rnd(i + 4) * .5]); } }
world(g, t) {
for (let y = 0; y < 23; y++) R(g, css(mix([22, 28, 52], [74, 84, 122], Math.min(1, y / 14))), 0, y * 10, 400, 10); stars(g, t, '#dfe6f5', 50); R(g, '#e8ecf4', 316, 22, 20, 20); R(g, '#c6ccda', 321, 26, 5, 5); R(g, '#c6ccda', 328, 34, 4, 4);
const hill = (y0, s, top, body) => { for (let x = 0; x < 400; x += s) { const h = Math.round((y0 + Math.sin(x * .021 + s) * 14 + Math.sin(x * .05) * 6) / s) * s; R(g, body, x, h, s, 230 - h); R(g, top, x, h, s, Math.ceil(s / 3)); for (let j = 0; j < 4; j++) if (rnd(x + j * 7) > .6) R(g, 'rgba(0,0,0,.12)', x, h + s * (j + 1), s, s); } };
hill(112, 8, '#33503f', '#2b3f3a'); hill(136, 12, '#3d6a3c', '#4a3a2c');
[[44, 104], [330, 96], [372, 118]].forEach(([x, y]) => { R(g, '#3a2a1c', x, y, 8, 44); R(g, '#28482c', x - 16, y - 20, 40, 22); R(g, '#325a36', x - 8, y - 32, 24, 14); });
hill(182, 20, '#4c8443', '#5a4532');
R(g, '#e8e8e8', 199, 108, 1, 9); R(g, '#e8e8e8', 195, 112, 9, 1);
}
hud(g) {
R(g, '#000', 109, 203, 182, 22); for (let i = 0; i < 9; i++) { R(g, '#6d6d6d', 110 + i * 20, 204, 20, 20); R(g, '#2f2f33', 111 + i * 20, 205, 18, 18); } R(g, '#fff', 108, 202, 24, 24); R(g, '#2f2f33', 111, 205, 18, 18);
[[IC.claw, '#c8d0da', '#fff', 0], [IC.pick, '#8d6a42', '#d8dde4', 1], [IC.food, '#b5613c', '#e8d8c0', 4], [IC.shield, '#6d7f9a', '#c8d4e4', 8]].forEach(([ic, m, o, i]) => icon(g, ic, 114 + i * 20, 208, 1, m, o, '#222', '#222'));
R(g, '#000', 109, 196, 182, 5); R(g, '#274312', 110, 197, 180, 3); R(g, '#7ddc3c', 110, 197, 84, 3);
for (let i = 0; i < 10; i++) { const x = 109 + i * 8, y = 185; [[1, 0, 3], [5, 0, 3], [0, 1, 9], [0, 2, 9], [0, 3, 9], [1, 4, 7], [2, 5, 5], [3, 6, 3], [4, 7, 1]].forEach(([a, b, w]) => R(g, '#000', x + a, y + b, w, 1)); [[1, 1, 3], [5, 1, 3], [1, 2, 7], [1, 3, 7], [2, 4, 5], [3, 5, 3], [4, 6, 1]].forEach(([a, b, w]) => R(g, i < 8 ? '#e02828' : '#3a1414', x + a, y + b, w, 1)); if (i < 8) R(g, '#ff9a9a', x + 2, y + 2, 1, 1); const u = 283 - i * 8; R(g, '#000', u, y, 7, 8); R(g, '#a8662e', u + 1, y + 1, 5, 4); R(g, '#e8d8c0', u + 1, y + 5, 2, 2); }
}
width(m) { const o = this.meas = this.meas || document.createElement('canvas').getContext('2d'); o.font = "24px 'Rasy Body', monospace"; return Math.ceil(Math.max(o.measureText(m.k).width, o.measureText(m.n).width) / 8) * 2 + 34; }
// крапля: прямокутник із круглими кутами, крок пів пікселя
blob(cx, cy, hw, hh, rad, wob, t) { const o = []; for (let y = -hh; y < hh; y += .5) { const d = Math.max(0, Math.abs(y + .25) - (hh - rad)), i = rad - Math.sqrt(Math.max(0, rad * rad - d * d)), w = hw - i, s = Math.sin(y * .45 + t * 11) * wob, z = Math.cos(y * .5 - t * 9) * wob; o.push([Math.round((cx - w + s) * 2) / 2, Math.round((cy + y) * 2) / 2, Math.max(0, Math.round((w * 2 + z - s) * 2) / 2)]); } return o; }
draw(t, dt) {
const cv = this.canvas; if (!cv) return;
const g = cv.getContext('2d'), st = this.state, ri = st.race, c = RACES[ri].rgb, T = TH[ri], k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q)), still = this.mq.matches;
g.setTransform(2, 0, 0, 2, 0, 0); g.imageSmoothingEnabled = false;
this.world(g, t);
const prev = this.time; if (this.time >= 0) this.time += dt; const s = this.time, live = s < 0 || (still && s < HOLD);
const fail = st.ev === 3, big = st.ev === 4 || st.ev === 2, W = this.width(msg(ri, st.ev));
// m: 0 кулька, 1 віконце; rise: 0 у хотбарі, 1 на місці
let m = 1, rise = 1; if (!live) { m = s < HOLD ? ss(cl((s - M0) / (M1 - M0))) : 1 - ss(cl((s - HOLD) / (B1 - HOLD))); rise = s < HOLD ? ramp(cl(s / UP), .5) : 1 - cl((s - B1) / (END - B1)) ** 2.2; }
const gone = !live && s > END;
if (!live && prev < .03 && s >= .03 && !still) this.burst(200, 200, 12, 46);
if (!live && prev < END && s >= END && !still) this.burst(200, 200, 12, 40);
if (!gone) {
const v = live ? 0 : s < UP ? (1 - ramp(cl(s / UP), .5)) : s > B1 ? cl((s - B1) / (END - B1)) : 0, mv = live ? 0 : Math.sin(m * Math.PI), settle = live || s < M1 ? 0 : Math.exp(-(s - M1) * 9) * Math.sin((s - M1) * 28);
const cy = CYT + (1 - rise) * 38, hw = 10 + (W / 2 - 10) * m + settle * 2.2 - v * 1.6, hh = HH + v * 2.4 - mv * 1.3 - settle * .5, rad = Math.min(hh, 10 - 6.5 * ss(cl(m * 1.2 - .2))), wob = mv * 1.1 + v * .5;
const rows = (d) => this.blob(200, cy, hw + d, hh + d, Math.max(1, rad + d), wob, t), put = (list, q) => { g.fillStyle = q; list.forEach(([x, y, w]) => g.fillRect(x, y, w, .5)); };
// хвіст краплі, поки вона летить
if (v > .05) for (let i = 1; i < 6; i++) { const r = Math.max(.5, 6 - i * 1.1) * v; g.fillStyle = k(-.1 * i); g.fillRect(200 - r, cy + hh + i * 3 * v, r * 2, 3 * v + .5); }
put(rows(1), '#000'); put(rows(0), fail ? '#6a6470' : k(.2)); const inn = rows(-1);
g.save(); g.beginPath(); inn.forEach(([x, y, w]) => g.rect(x, y, w, .5)); g.clip();
const hL = 200 - hw, bg = cl(m * 1.6 - .6);
BG[ri](this.off, t, k); g.drawImage(this.off.canvas, SRC[ri][0] + 30, SRC[ri][1] + 6, W, 24, 200 - W / 2, CYT - 12, W, 24);
for (let i = 0; i < W; i += 3) { const q = i / W; g.fillStyle = (fail ? 'rgba(18,16,22,' : 'rgba(8,8,13,') + (q < .65 ? .68 : .68 - (q - .65) * 1.5).toFixed(2) + ')'; g.fillRect(200 - W / 2 + i, CYT - 12, 3, 24); }
// сік раси: заповнює кульку, а в віконці стікається в орб
if (bg < 1) { g.globalAlpha = 1 - bg; const q0 = Math.floor(200 - hw - 1), q1 = Math.ceil(200 + hw + 1); for (let y = Math.floor(cy - hh - 1); y < cy + hh + 1; y++) for (let x = q0; x < q1; x++) { const h = Math.sin(x * .35 + t * 5) + Math.sin(y * .6 - t * 4) + Math.sin((x + y) * .22 + t * 3) * .6; g.fillStyle = fail ? (h > .6 ? '#57505e' : '#38333e') : h > 1.2 ? k(.4) : h > -.3 ? k(0) : k(-.28); g.fillRect(x, y, 1, 1); } g.globalAlpha = 1; }
g.restore();
// відблиск зверху
g.fillStyle = fail ? '#8d8494' : k(.6); const hi = 200 - hw + rad; g.fillRect(hi, cy - hh, Math.max(2, (hw * 2 - rad * 2) * .5), .5);
// орб із знаком раси пливе до лівого краю
const X = Math.round((200 - (hw - 10) * 1) * 2) / 2, r = 8, X0 = Math.round(X), Y0 = Math.round(cy);
g.save(); g.translate(X - X0, Math.round((cy - Y0) * 2) / 2);
const o = live ? 1 : cl(m * 2 - .8), lvl = [.35, .55, 1, .06, 1][st.ev];
if (o > 0) { g.globalAlpha = o; if (st.ev === 4) orb(g, c, X0, Y0, 3, t, r, true, false, 1, true); else orb(g, c, X0, Y0, 3, t, r, big, !big && !fail, lvl, false); g.globalAlpha = 1; }
if (st.ev !== 4 || o < 1) { g.globalAlpha = st.ev === 4 ? 1 - o : 1; const q = k(-.88); [[-1, 0], [1, 0], [0, -1], [0, 1]].forEach(([a, b]) => icon(g, RACES[ri].icon, X0 - 6 + a, Y0 - 6 + b, 1, q, q, q, q)); icon(g, RACES[ri].icon, X0 - 6, Y0 - 6, 1, fail ? '#8d8494' : k(.6), fail ? '#a59caa' : '#fff', q, q); g.globalAlpha = 1; }
g.restore();
// матеріал раси проростає кутами, коли віконце вже стало
const gr = live ? 1 : s < HOLD ? cl((s - M1) / .35) : cl(1 - (s - HOLD) / .07), x1 = 200 + W / 2, x0 = 200 - W / 2, U = ['star', 'bolt', 'ice', 'crystal'].includes(T[0]) ? ['wood', T[0] === 'bolt' ? '#3a3310' : T[1], T[2], T[3]] : T;
if (gr > 0) { const Lm = [curve([x1 - 1, CYT + 7], [x1, CYT - 6], 0).concat(curve([x1, CYT - 6], [x1 - 9, CYT - 11], 0), curve([x1 - 9, CYT - 11], [x1 - 30, CYT - 11], -1)), curve([x0 + 26, CYT + 10], [x0 + 52, CYT + 11], 1)], cut = Lm.map((p) => p.slice(0, Math.ceil(p.length * ss(gr)))); for (let q = 0; q < 3; q++) cut.forEach((p, j) => limb(g, U, p, 3, 1, q, t, j * 4)); cut.forEach((p, j) => [.35, .8].forEach((q, n) => { const i = Math.floor(q * Lm[j].length); if (i < p.length) { const lx = p[i][0], ly = p[i][1] - 3; R(g, T[1], lx - 1, ly - 1, Math.min(3, T[5]) + 2, Math.min(3, T[6]) + 2); R(g, fail ? '#5a5560' : T[4][n + j], lx, ly, Math.min(3, T[5]), Math.min(3, T[6])); } })); }
}
this.hud(g);
this.parts = this.parts.filter((p) => { p[0] += p[2] * dt; p[1] += p[3] * dt; p[3] += 90 * dt; p[4] -= dt; g.fillStyle = p[4] > .4 ? k(.7) : k(0); g.fillRect(Math.round(p[0] * 2) / 2, Math.round(p[1] * 2) / 2, 1.5, 1.5); return p[4] > 0; });
}
renderVals() {
const st = this.state, c = RACES[st.race].rgb;
const mm = msg(st.race, st.ev);
return { cv: this.cv, op: st.op, m: mm, tx: (200 - this.width(mm) / 2 + 24) * 4 + 'px', soft: css(mix(c, WHITE, .72)), kInk: st.ev === 3 ? '#ff9494' : '#ffe08a', races: RACEBTN(this), snd: st.snd,
sets: SOUNDS.map((q, i) => { const on = i === (st.set || 0); return { n: q.n, on, bg: on ? '#1b1b22' : '#fff', ink: on ? '#fff' : '#1b1b22', go: () => { this.setState({ set: i }); this.fire(st.ev || 2); } }; }),
events: EV.map((n, i) => ({ n, on: i === st.ev, bg: i === st.ev ? '#1b1b22' : '#fff', ink: i === st.ev ? '#fff' : '#1b1b22', go: () => this.fire(i) })) };
}
}
