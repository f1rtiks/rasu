const TIERS = ['Новачок', 'Учень', 'Майстер', 'Герой', 'Легенда'];
const COST = [0, 0, 5, 10, 15, 25], BURN = [0, 20, 40, 70, 100];
const spell = (a) => [1, 2, 3, 4, 5].map((i) => 'Закляття ' + i + ' рівня' + (i > 1 ? ', ' + a : ''));

// навички: x,y вузла; t ступінь; up батько (число = орб); k: 1 чари, 0 дар
const SK0 = [
{ id: 'ray', n: 'Промінь знесилення', b: 'Кров', k: 1, t: 1, x: 94, y: 176, up: 0, d: 'Висмоктує життя з ворога й лікує тебе. Витрачає ману.', lv: spell('більше шкоди'), i: ['oo..........', 'ooo.........', '.oo#........', '...##.......', '....##......', '.....##.....', '......##..#.', '.......####.', '........####', '.......#####', '........###.', '............'] },
{ id: 'mana', n: 'Запас крові', b: 'Кров', k: 0, t: 2, x: 58, y: 158, up: 'ray', d: 'Більше мани для чарів крові.', lv: ['+20 мани', '+40 мани', '+60 мани'], i: ['.....#......', '.....##.....', '....###.....', '....####....', '...#####....', '..#######...', '..#o#####...', '.##o######..', '.##oo#####..', '..##oo###...', '...#####....', '............'] },
{ id: 'step', n: 'Кров’яний крок', b: 'Кров', k: 1, t: 3, x: 36, y: 122, up: 'mana', d: 'Стрибок крізь простір туди, куди дивишся. Витрачає ману.', lv: spell('далі'), i: ['............', '.##...##....', '..##...##...', '...##...##..', '....##...##.', '.....##...##', '....##...##.', '...##...##..', '..##...##...', '.##...##....', '............', '............'] },
{ id: 'devour', n: 'Пожирання', b: 'Кров', k: 1, t: 4, x: 52, y: 80, up: 'step', d: 'Щелепи з крові кусають ціль. Витрачає ману.', lv: spell('більше шкоди'), i: ['......', '.#####', '######', '#o##o#', '.o..o.', '......', '......', '.o..o.', '#o##o#', '######', '.#####', '......'] },
{ id: 'eyes', n: 'Очі ночі', b: 'Ніч', k: 0, t: 2, x: 98, y: 134, up: 1, d: 'Темрява для тебе прозора.', lv: ['Бачить у темряві', 'Видно живих за 8 блоків', 'Видно живих за 16 блоків'], i: ['......', '......', '...###', '..####', '.##ooo', '##oorr', '##oorr', '.##ooo', '..####', '...###', '......', '......'] },
{ id: 'speed', n: 'Нічна хода', b: 'Ніч', k: 0, t: 2, x: 92, y: 96, up: 'eyes', d: 'Уночі ноги самі несуть.', lv: ['+10% швидкості вночі', '+15% швидкості вночі', '+20% швидкості вночі'], i: ['............', '......###...', '....###.....', '...###......', 'oo.###......', '...###......', 'ooo####.....', '...#####..#.', 'oo..#######.', '.....#####..', '............', '............'] },
{ id: 'claw', n: 'Гострі ікла', b: 'Плоть', k: 0, t: 2, x: 178, y: 158, up: 1, d: 'Удари вночі стають болючішими.', lv: ['+1 до шкоди вночі', '+1,5 до шкоди вночі', '+2 до шкоди вночі'], i: ['............', '..#...#...#.', '..#...#...#.', '.##..##..##.', '.##..##..##.', '.#...#...#..', '##..##..##..', '##..##..##..', '#...#...#...', '#...#...#...', '............', '............'] },
{ id: 'heart', n: 'Густа кров', b: 'Плоть', k: 0, t: 3, x: 216, y: 134, up: 'claw', d: 'Крові більше, ніж має бути в одному тілі.', lv: ['+2 серця', '+3 серця', '+4 серця'], i: ['............', '..###..###..', '.##########.', '.#oo#######.', '.#o########.', '.##########.', '..########..', '...######...', '....####....', '.....##.....', '............', '............'] },
{ id: 'thirst', n: 'Жага', b: 'Плоть', k: 0, t: 4, x: 240, y: 98, up: 'heart', d: 'Кожен удар зблизька повертає тобі здоров’я.', lv: ['Удар лікує 0,5 серця', 'Удар лікує 0,75 серця', 'Удар лікує 1 серце'], i: ['......', '.#####', '######', '.oo##.', '.oo...', '.oo...', '..o...', '..o..#', '....##', '....##', '......', '......'] },
{ id: 'undying', n: 'Невмирущий', b: 'Плоть', k: 0, t: 5, x: 222, y: 60, up: 'thirst', d: 'Переживаєш удар, який мав тебе вбити.', lv: ['Раз на 20 хвилин', 'Раз на 15 хвилин', 'Раз на 10 хвилин'], i: ['......', '..####', '.#####', '.#####', '.#rr##', '.#rr##', '.####r', '..####', '..#.#.', '..#.#.', '......', '......'] },
{ id: 'bat', n: 'Форма кажана', b: 'Кажан', k: 1, t: 5, x: 180, y: 32, up: 4, d: 'Перетворення на кажана з польотом. Кажан не б’ється, а політ витрачає голод.', lv: ['Політ витрачає голод', 'На 25% менше голоду', 'На 50% менше голоду'], i: ['......', '......', '.#....', '##..#.', '###.##', '####r#', '######', '#.####', '..#.##', '.....#', '......', '......'] },
{ id: 'land', n: 'М’яке приземлення', b: 'Кажан', k: 0, t: 5, x: 224, y: 20, up: 'bat', d: 'Падіння тебе більше не ранить.', lv: ['Без шкоди від падіння'], i: ['......', '....##', '....##', '....##', '....##', '.#####', '..####', '...###', '....##', '.....#', 'oooooo', '......'] }
];
SK0.forEach((s) => { s.i = mir(s.i); });
const Q = [
{ n: 'Перша кров', d: 'Ти щойно прокинувся. Покажи ночі, що ти вже не людина.', s: ['Здолай ворога самим лише Променем', 'Зустрінь світанок у тіні, бачачи сонце'], r: 'Літопис крові' },
{ n: 'Нічний гість', d: 'Підкрадися до жителя з порожніми руками й укуси. Село без голема не рахується.', s: ['Укуси по жителю в 3 різних селах', 'Встигни за одну ніч', 'Не потрап на очі жодному голему'], r: 'Ступінь II' },
{ n: 'Суд крові', d: 'Король-небіжчик судить усіх, хто п’є чужу кров. З першим ударом у тебе лишиться половина здоров’я.', s: ['Здолай Короля-небіжчика', 'Лікуйся лише Променем'], r: 'Ступінь III' },
{ n: 'Дорога без світанку', d: 'Предок просить перенести його домовину туди, де ніхто не знає його імені. На дорозі чатують мисливці.', s: ['Пронеси домовину 5000 блоків', 'Жодного разу не вийди на сонце', 'Постав домовину вночі й здолай того, хто з неї встане'], r: 'Ступінь IV' },
{ n: 'Кривавий бенкет', d: 'Три ночі, три гості. Насичує лише вбитий бос.', s: ['Здолай Короля-небіжчика', 'Здолай Вардена', 'Здолай Маледиктуса', 'Без смерті та без звичайної їжі'], r: 'Ступінь V' }
];
Q.forEach((q) => { q.d = q.d.replace(/'/g, '’'); });
// дерево раси: Упир має власну розкладку, решта складається з її здібностей
const TREE = RACES.map((r, i) => {
const L = LAY[i], sk = i ? autoNodes(i) : SK0, by = (id) => sk.find((s) => s.id === id), from = (s) => typeof s.up === 'number' ? L.orb[s.up] : [by(s.up).x, by(s.up).y];
sk.forEach((s) => { s.path = linkPath(L, from(s), [s.x, s.y]); });
const quests = i ? [{ n: 'Перше пробудження', d: 'Вступний квест цієї раси. Напишемо його, коли дійдемо до неї.', s: [], r: 'Дерево навичок' }].concat(QUESTS[i].map(([n, d], j) => ({ n, d, s: [], r: 'Ступінь ' + L5[j + 1] }))) : Q;
const trunk = [1, 2, 3, 4].map((j) => ({ a: L.tp[j], b: j, p: trunkPath(L, L.tp[j], j) })).concat((L.ex || []).map(([a, b]) => ({ a, b, x: 1, p: trunkPath(L, a, b) })));
const roots = L.root ? [[-40, 16, 12], [-24, 22, 11], [24, 21, 11], [42, 15, 12], [3, 24, 12]].map(([dx, dy, w]) => [curve(L.orb[0], [L.orb[0][0] + dx, L.orb[0][1] + dy * L.root], -6 * L.root), w * L.w / 21 + 1]) : [];
return { sk, by, quests, orb: L.orb, trunk, roots, L };
});

class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { race: 0, tier: 3, xp: 47, lv: { ray: 2 }, q: 0, sel: 'q3', show: 'q3', fade: 1 };
this.cv = (el) => { this.canvas = el; };
this.ic = (el) => { this.icon = el; };
this.on = { }; this.parts = [];
}
componentDidMount() {
this.mq = matchMedia('(prefers-reduced-motion: reduce)');
this.last = performance.now();
LAY[0].orb.forEach((o, i) => { this.on['o' + i] = i < this.state.tier ? 1 : 0; });
TREE[0].sk.forEach((s) => { this.on[s.id] = s.t <= this.state.tier ? 1 : 0; });
const loop = (now) => { this.raf = requestAnimationFrame(loop); if (now - this.last < 15) return; const dt = Math.min(.05, (now - this.last) / 1000); this.last = now; this.draw(this.mq.matches ? 1 : now / 1000, dt); };
this.raf = requestAnimationFrame(loop);
}
componentWillUnmount() { cancelAnimationFrame(this.raf); clearTimeout(this.sw); }
pick(id) { if (id === this.state.sel) return; this.setState({ sel: id, fade: 0 }); clearTimeout(this.sw); this.sw = setTimeout(() => this.setState({ show: id, fade: 1 }), 180); }
setRace(i) { if (i === this.state.race) return; this.setState({ fade: 0 }); clearTimeout(this.sw); this.sw = setTimeout(() => { this.on = {}; this.setState({ race: i, lv: i ? {} : { ray: 2 }, q: 0, sel: 'q' + Math.min(4, this.state.tier), show: 'q' + Math.min(4, this.state.tier), fade: 1 }); }, 180); }
setTier(n) { this.setState({ tier: n, q: 0 }); this.pick('q' + Math.min(4, n)); }
burst(x, y, n) { if (this.mq && this.mq.matches) return; for (let i = 0; i < n; i++) { const a = i / n * 6.283 + rnd(i) * .5, v = 18 + rnd(i + 9) * 38; this.parts.push([x, y, Math.cos(a) * v, Math.sin(a) * v, .5 + rnd(i + 4) * .5]); } }
level(id) { return this.state.lv[id] || 1; }
draw(t, dt) {
const cv = this.canvas; if (!cv) return;
const g = cv.getContext('2d'), st = this.state, still = this.mq.matches, ri = st.race, c = RACES[ri].rgb, T = TH[ri], { sk, by, orb: ORB, trunk, roots, L } = TREE[ri];
const k = (q) => css(q < 0 ? mix(c, DARK, -q) : mix(c, WHITE, q));
BG[ri](g, t, k); if (PROP[ri]) PROP[ri](g, t, k, ORB, trunk);
const big = ['star', 'float', 'wire', 'rail'].includes(T[0]);
for (let pass = 0; pass < 3; pass++) {
if (T[0] !== 'star' && T[0] !== 'bolt') roots.forEach(([p, w], i) => limb(g, T, p, w, 2, pass, t, i * 5));
trunk.forEach((q, i) => limb(g, T, q.p, L.w * (1 - q.a * .13), L.w * (1 - q.b * .13) + 1, pass, t, i * 9));
sk.forEach((s, i) => limb(g, T, s.path, typeof s.up === 'number' ? Math.min(10, L.w * .6 + 1) : 6, 5, pass, t, i * 3));
}
// гілочки й листя: живі лише на відкритих навичках
sk.forEach((s, j) => { [.35, .7].forEach((q, n) => { const [x, y] = s.path[Math.floor(q * (s.path.length - 1))], d = (j + n) % 2 ? 1 : -1, a = this.on[s.id] || 0; if (!big && T[0] !== 'bolt') for (let i = 0; i < 8; i++) R(g, T[1], x + i * d * .8, y - i, 2, 2); [[7, -9], [3, -11], [9, -5]].forEach(([u, v], m) => { const lx = x + u * d + Math.sin(t * 1.4 + j + m) * .6, ly = y + v; if (a > .9) R(g, T[1], lx - 1, ly - 1, T[5] + 2, T[6] + 2); R(g, a > .9 ? T[4][m] : '#2a2430', lx, ly, T[5], T[6]); }); }); });
// сік кольору раси наростає від батька до вузла
const sp = still ? 9 : dt * 2.4;
ORB.forEach((o, i) => { const q = 'o' + i, want = i < st.tier, ok = i === 0 || (this.on['o' + (i - 1)] >= 1 && this.on['o' + L.tp[i]] >= 1), v = this.on[q] || 0; if (want && ok && v < 1) { this.on[q] = Math.min(1, v + sp); if (this.on[q] === 1) this.burst(o[0], o[1], 34); } else if (!want) this.on[q] = 0; });
sk.forEach((s) => { const want = s.t <= st.tier, ok = (typeof s.up === 'number' ? this.on['o' + s.up] : this.on[s.up]) >= 1 && this.on['o' + (s.t - 1)] >= 1, v = this.on[s.id] || 0; if (want && ok && v < 1) { this.on[s.id] = Math.min(1, v + sp); if (this.on[s.id] === 1) this.burst(s.x, s.y, 14); } else if (!want) this.on[s.id] = 0; });
const s0 = k(0), s1 = k(.35), s2 = k(.8);
const sap = (p, a, w) => { const n = Math.floor(p.length * ramp(a, .75)); for (let i = 0; i < n; i++) { const [x, y] = p[i], h = ((i * .055 - t * .9) % 1 + 1) % 1; R(g, h > .82 ? s2 : h > .6 ? s1 : s0, x - w / 2, y - w / 2, w, w); } };
trunk.forEach((q) => { const both = Math.min(this.on['o' + q.a] || 0, this.on['o' + q.b] || 0); sap(q.p, q.x ? (q.a > 4 || q.b > 4 ? ((this.on.o4 || 0) >= 1 ? 1 : 0) : both >= 1 ? 1 : 0) : this.on['o' + q.b] || 0, 3); });
sk.forEach((s) => sap(s.path, this.on[s.id] || 0, 2));
sk.forEach((s) => { const a = this.on[s.id] >= 1; nodeFrame(g, c, s.i, s.k, s.x, s.y, a);
const n = s.lv ? s.lv.length : 3, l = a ? this.level(s.id) : 0; for (let i = 0; i < n; i++) { const x = s.x - n * 2 + i * 4 + .5; R(g, '#000', x - 1, s.y + 8, 5, 4); R(g, i < l ? '#ffd84a' : '#5a5260', x, s.y + 9, 3, 2); }
if (st.sel === s.id) this.mark(g, s.x, s.y, 13, t); });
ORB.forEach((o, i) => { const a = (this.on['o' + i] || 0) >= 1, next = i === st.tier; if (a || next) disc(g, next ? '#8a5a1e' : k(-.5), o[0], o[1], 12 + (next ? 2 + Math.round((Math.sin(t * 3) + 1) * 1.5) : 1)); orb(g, c, o[0], o[1], i, t, 11, a, next, a ? 1 : next ? [.18, .5, .95][st.q] : 0, true); if (next) for (let m = 0; m < 4; m++) { const b = t * 1.6 + m * 1.571; R(g, '#ffe08a', o[0] + Math.cos(b) * 15 - .5, o[1] + Math.sin(b) * 15 - .5, 2, 2); } if (st.sel === 'q' + i) this.mark(g, o[0], o[1], 16, t); });
const f = FALL[RACES[ri].f];
for (let i = 0; i < 40; i++) { const s = .5 + rnd(i + 3) * .9, x = ((rnd(i) * 290 + f[0] * s * t) % 290 + 290) % 290 - 10, y = ((rnd(i + 90) * 240 + f[1] * s * t) % 240 + 240) % 240 - 8; R(g, f[2][i % 2], x, y, f[3][0], f[3][1]); }
this.parts = this.parts.filter((p) => { p[0] += p[2] * dt; p[1] += p[3] * dt; p[3] += 30 * dt; p[4] -= dt; R(g, p[4] > .4 ? s2 : s0, p[0], p[1], 2, 2); return p[4] > 0; });
R(g, 'rgba(8,8,13,.72)', 0, 205, 400, 20);
const ic = this.icon; if (ic) { const h = ic.getContext('2d'); h.clearRect(0, 0, 18, 18); const s = by(st.show); if (s) nodeFrame(h, c, s.i, s.k, 9, 9, this.on[s.id] >= 1); else { const i = +st.show[1], a = i < st.tier, next = i === st.tier; orb(h, c, 9, 9, i, t, 8, a, next, a ? 1 : next ? [.18, .5, .95][st.q] : 0, true); } }
}
mark(g, x, y, r, t) { const k = r + (Math.sin(t * 5) > 0 ? 1 : 0); [[-1, -1], [1, -1], [-1, 1], [1, 1]].forEach(([u, v]) => { const px = x + u * k, py = y + v * k; R(g, '#fff', u < 0 ? px : px - 4, py - (v > 0 ? 1 : 0), 4, 1); R(g, '#fff', px - (u > 0 ? 1 : 0), v < 0 ? py : py - 4, 1, 4); }); }
detail(id) {
const st = this.state, { sk: SK, by, quests: Q } = TREE[st.race], c = RACES[st.race].rgb, s = by(id), has = '#ffffff', dim = '#b4adb8';
if (s) {
const open = s.t <= st.tier, l = open ? this.level(id) : 0;
return { n: s.n, d: s.d, kind: (s.b ? 'Гілка «' + s.b + '» · ' : 'Ступінь ' + L5[s.t - 1] + ' · ') + (s.k ? 'чари' : 'дар'), kindInk: '#ffe08a',
blocks: !s.lv ? [] : [{ n: open ? 'Рівень ' + l + ' із ' + s.lv.length : 'Рівні', rows: s.lv.map((e, i) => ({ m: i + 1, t: e, v: i < l ? '' : i === 0 ? '' : COST[i + 1] + ' рів.', bg: i === l - 1 ? css(mix(c, DARK, .6)) : 'transparent', ink: i < l ? has : dim, mark: i < l ? '#ffd84a' : dim })) }],
note: !open ? 'Відкриється на ступені ' + L5[s.t - 1] + '. Виконай квест «' + Q[s.t - 1].n + '».' : !s.lv ? 'Рівні прокачування розпишемо, коли робитимемо цю расу.' : l >= s.lv.length ? 'Найвищий рівень.' : '' };
}
const i = +id[1], q = Q[i], done = i < st.tier, next = i === st.tier, act = next && st.q === 1, fin = done || (next && st.q === 2);
return { n: q.n, d: q.d, kind: 'Орб ' + L5[i] + ' · ' + (done ? 'пройдено' : next ? ['квест доступний', 'квест узято', 'квест виконано'][st.q] : 'запечатано'), kindInk: done ? '#8dfa8d' : next ? '#ffe08a' : dim,
blocks: (q.s.length ? [{ n: 'Випробування', rows: q.s.map((e) => ({ m: fin ? '+' : '–', t: e, v: '', bg: 'transparent', ink: done || next ? has : dim, mark: fin ? '#8dfa8d' : act ? '#ffe08a' : dim })) }] : []).concat([{ n: 'Нагорода', rows: (i ? [{ t: q.r, v: 'спалити ' + BURN[i] + ' рів.' }] : [{ t: q.r, v: '' }]).concat(SK.filter((x) => x.t === i + 1).map((x) => ({ t: x.n, v: '' }))).map((r) => ({ m: '+', bg: 'transparent', ink: has, mark: css(mix(c, WHITE, .45)), ...r })) }]),
note: !done && !next ? 'Спершу пройди орб ' + L5[i - 1] + '.' : act ? 'Провал повертає до початку, але ступінь лишається.' : next && st.q === 2 && st.xp < BURN[i] ? 'Бракує ' + (BURN[i] - st.xp) + ' рівнів досвіду.' : '' };
}
action(id) {
const st = this.state, { by } = TREE[st.race], c = RACES[st.race].rgb, s = by(id), off = (t) => ({ t, off: true, bg: '#38343c', hi: '#56505c', lo: '#26232a', ink: '#c9c2ce', go: () => {} });
const yes = (t, go) => ({ t, off: false, bg: css(mix(c, DARK, .3)), hi: css(mix(c, WHITE, .35)), lo: css(mix(c, DARK, .6)), ink: '#ffffff', go });
if (s) {
if (s.t > st.tier) return off('Запечатано'); if (!s.lv) return off('Скоро');
const l = this.level(id); if (l >= s.lv.length) return off('Найвищий рівень');
const p = COST[l + 1]; if (st.xp < p) return off('Треба ' + p + ' рівнів');
return yes('Прокачати: ' + p + ' рів.', () => { this.burst(s.x, s.y, 22); this.setState({ xp: st.xp - p, lv: { ...st.lv, [id]: l + 1 } }); });
}
const i = +id[1]; if (i < st.tier) return off('Пройдено'); if (i > st.tier) return off('Запечатано');
if (st.q === 0) return yes('Взяти квест', () => { this.burst(TREE[st.race].orb[i][0], TREE[st.race].orb[i][1], 18); this.setState({ q: 1 }); });
if (st.q === 1) return off('Квест триває');
if (st.xp < BURN[i]) return off('Треба ' + BURN[i] + ' рівнів');
return yes('Еволюціонувати', () => this.setState({ tier: i + 1, xp: st.xp - BURN[i], q: 0 }));
}
renderVals() {
const st = this.state, r = RACES[st.race], c = r.rgb, { sk: SK, quests: Q } = TREE[st.race], px = (v) => Math.round(v * 4) + 'px';
return {
cv: this.cv, ic: this.ic, fade: st.fade,
tierName: 'Ступінь ' + L5[st.tier - 1] + ' · ' + TIERS[st.tier - 1],
r, nameSize: (r.n.length > 10 ? 25 : r.n.length > 8 ? 36 : 48) + 'px', book: st.race ? 'Літопис раси' : 'Літопис крові', light: css(mix(c, WHITE, .62)), soft: css(mix(c, WHITE, .72)), shade: css(mix(c, DARK, .6)), panel: css(mix(c, DARK, .88)), edge: css(mix(c, DARK, .25)), tag: css(mix(c, DARK, .93)),
races: RACES.map((q, i) => ({ n: q.n, bg: i === st.race ? css(q.rgb) : '#1b1b22', bd: i === st.race ? '#1b1b22' : '#ececf1', px: q.icon.map((row, y) => row.split('').map((ch, x) => ch === '.' ? '' : 'M' + x + ' ' + y + 'h1v1h-1z').join('')).join(''), ink: i === st.race ? '#ffffff' : css(mix(q.rgb, WHITE, .3)), pick: () => this.setRace(i) })),
branches: st.race ? [] : [['Кров', 12, 98], ['Ніч', 84, 74], ['Плоть', 236, 156], ['Кажан', 154, 8]].map(([n, x, y]) => ({ n, x: px(x), y: px(y) })),
nodes: SK.map((s) => ({ n: s.n, x: Math.round(s.x * 4 - 110) + 'px', y: px(s.y - 9), on: st.sel === s.id, ink: s.t <= st.tier ? '#ffffff' : '#bdb4c2', aria: s.n + (s.t <= st.tier ? ', рівень ' + this.level(s.id) : ', запечатано до ступеня ' + L5[s.t - 1]), pick: () => this.pick(s.id) })),
orbs: TREE[st.race].orb.map((o, i) => ({ x: Math.round(o[0] * 4 - 50) + 'px', y: Math.round(o[1] * 4 - 50) + 'px', on: st.sel === 'q' + i, aria: 'Орб ' + L5[i] + ': квест «' + Q[i].n + '»', pick: () => this.pick('q' + i) })),
d: this.detail(st.show), act: this.action(st.show),
xp: String(st.xp), xpW: Math.min(100, st.xp / (BURN[Math.min(4, st.tier)] || 100) * 100) + '%', xpAria: 'Рівнів досвіду: ' + st.xp,
xpNote: st.tier > 4 ? 'Найвищий ступінь' : 'До ступеня ' + L5[st.tier] + ': ' + BURN[st.tier] + ' рівнів',
demo: L5.map((n, i) => ({ n, on: st.tier === i + 1, bg: st.tier === i + 1 ? '#1b1b22' : '#fff', ink: st.tier === i + 1 ? '#fff' : '#1b1b22', go: () => this.setTier(i + 1) })).concat([
{ n: '+30 рівнів досвіду', on: false, bg: '#fff', ink: '#1b1b22', go: () => this.setState({ xp: this.state.xp + 30 }) },
{ n: 'Виконати взятий квест', on: false, bg: '#fff', ink: '#1b1b22', go: () => { if (this.state.q === 1) { this.setState({ q: 2 }); this.pick('q' + this.state.tier); } } }])
};
}
}
