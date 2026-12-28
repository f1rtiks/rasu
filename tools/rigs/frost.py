"""Морозник: паливода, Сніжинка, завійниця, жаринка, Жаровар, жерла, крижані квіти, вінець і чум."""
import math
ICE, SNOW, DEEP, FIRE, HOT, SOOT = '#8fd0f0', '#e6f1fa', '#3f86b8', '#ff7a22', '#ffd45a', '#2e2a2c'

def ice(c=ICE, shine=3, lit=False):
    """Крига: гладкі тони, навскісні відблиски й білі ребра."""
    def f(s):
        s.base(c, 'metal', shade=.9, spread=.5)
        for _ in range(shine):
            x, y, n = s.r.randint(s.W), s.r.randint(max(1, s.h)), 2 + s.r.randint(3)
            for i in range(n):
                if y + i < s.h: s.side[y + i, (x - i) % s.W] = (*rgb('#f2fbff'), 255)
                if lit and y + i < s.h: s.glow['side'][y + i, (x - i) % s.W] = (*rgb('#bfefff'), 255)
        s.side[0] = (*rgb('#e6f8ff'), 255)
    return f
def snow(rag=0):
    def f(s):
        s.base(SNOW, 'moss', shade=1, spread=.28)
        if rag: s.ragged(rag); s.bottom[...] = 0
    return f
def veins(s, n, c=FIRE, tip=HOT):
    """Розпечені тріщини: світяться, до середини ясніші."""
    for _ in range(n):
        x, y = s.r.randint(s.W), s.r.randint(s.h); long = 3 + s.r.randint(5)
        for i in range(long):
            if 0 <= y < s.h and s.side[y, x % s.W, 3]:
                q = (*rgb(tip if 0 < i < long - 1 and i % 3 else c), 255); s.side[y, x % s.W] = q; s.glow['side'][y, x % s.W] = q
            x += s.r.randint(-1, 2); y += 1
    return s
def basalt(n=2, c='#3a3438'):
    def f(s): s.base(c, 'leather', shade=1.2, spread=.8); veins(s, n)
    return f
def human(r, tall=12, arm=4, wide=8):
    r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, 12, 0))
    for e, n in ((-1, 'r'), (1, 'l')): r.part('arm_' + n, 'body', ((wide + arm) / 2 * e, 10, 0)); r.part('leg_' + n, 'root', (2 * e, tall, 0))
def lids(r, c, y=4, w=8, z=3.55, rows=('_..__.._',)): r.part('blink', 'head'); r.cube('blink', 0, y, z, w, len(rows), 1, lambda s: s.base(c, 'skin').cut('front', list(rows)).clear('top', 'bottom', 'back'))

# ── паливода ────────────────────────────────────────────────────────────

def stoker():
    r = Rig('stoker', 256); human(r); SK, FUR = '#c0886a', '#8a7460'
    def face(s):
        s.base(SK, 'skin'); s.art('front', 0, 1, ['kk....kk', '.bbb.bbb', '.wo..ow.', 's..nn..s', '.sbbbbs.', '.bbmmbb.', '.bbbbbb.'], {'k': '#5a4238', 'b': '#8a3a1e', 'w': '#f0e6da', 'o': '#ff8a2a', 'n': '#d0684a', 's': '#6a5048', 'm': '#4a2018'}); s.band(0, 7, '#8a3a1e', 'fur', ['back'])
    r.cube('head', 0, 0, 0, 8, 8, 8, face); lids(r, '#a06a50')
    r.part('sway_front', 'head', (0, 1, 4.4)); r.cube('sway_front', 0, -6, 0, 6, 6, 2, lambda s: s.base('#93401f', 'fur', shade=1.4).ragged(3).specks(3, '#ffb04a'))          # руда борода з іскрами
    r.part('hat', 'head', (0, 6.4, -.2)); r.cube('hat', 0, -1.4, 0, 10, 4, 10, lambda s: s.base(FUR, 'fur', shade=1.3).ragged(1)); r.cube('hat', 0, 2.4, 0, 8, 2, 8, lambda s: s.base('#5a3a2c', 'leather'))
    for e in (-1, 1): n = 'sway_ear%d' % e; r.part(n, 'hat', (4.9 * e, -1, 0)); r.cube(n, 0, -6, 0, 1, 6, 5, lambda s: s.base(FUR, 'fur', shade=1.4).ragged(2))
    r.cube('hat', 0, .4, 5, 6, 3, 1, lambda s: s.base('#3a3a40', 'metal').art('front', 1, 1, ['g..g'], {'g': '#ffb04a'}, 'g'))                                              # закопчені окуляри
    def coat(s): s.base('#6a5a50', 'cloth'); s.art('front', 3, 0, ['tt'] * 12, {'t': '#4a3c36'}); s.band(8, 10, '#3a2a22', 'leather'); s.art('front', 3, 8, ['yy', 'yy'], {'y': '#c8a040'})
    r.cube('body', 0, 0, 0, 8, 12, 4, coat, .1); r.cube('body', 0, 9.4, 0, 10, 3, 6, lambda s: s.base(FUR, 'fur', shade=1.5).ragged(1))
    r.part('apron', 'body', (0, 9, 2.6)); r.cube('apron', 0, -14, 0, 7, 14, 1, lambda s: s.base('#4a3026', 'leather', shade=1.3).specks(10, SOOT).specks(4, '#ff8a3a').art('front', 1, 5, ['ppppp', 'pqqqp', 'ppppp'], {'p': '#3a231a', 'q': '#5a3c30'}).ragged(2))
    r.part('sway_back', 'body', (0, 1, -2.6)); r.cube('sway_back', 0, -7, 0, 8, 8, 1, lambda s: s.base('#5a4a42', 'cloth', shade=1.3).ragged(2))
    r.part('bellows', 'body', (0, 5, -4.4), (0, 0, .5))                                                                                                                      # міх за спиною
    for n, z in (('bel1', 1.3), ('bel2', -1.3)): r.part(n, 'bellows', (0, -4, z)); r.cube(n, 0, 0, 0, 8, 9, 1, lambda s: s.base('#7a5230', 'plank').art('front', 2, 3, ['.yy.', 'y..y', '.yy.'], {'y': '#c8a040'}))
    r.cube('bellows', 0, -3.6, 0, 6, 8, 2, lambda s: s.base('#5a2a1e', 'leather', shade=.5)); r.cube('bellows', 0, -8, 0, 2, 5, 2, lambda s: s.base('#6b6f78', 'metal'))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.limb('arm_' + n, 'fore_' + n, 0, -10, 0, 4, 12, 4, lambda s: s.base('#6a5a50', 'cloth').band(8, 12, '#3a2a22', 'leather'), 6); r.cube('fore_' + n, 0, -4, 0, 5, 3, 5, lambda s: s.base(FUR, 'fur').ragged(1)); r.cube('arm_' + n, .3 * e, .2, 0, 5, 3, 5, lambda s: s.base(FUR, 'fur', shade=1.3).ragged(1))
        r.limb('leg_' + n, 'shin_' + n, 0, -12, 0, 4, 12, 4, lambda s: s.base('#4a4a54', 'cloth').band(6, 12, '#3a2a22', 'leather'), 6); r.cube('shin_' + n, 0, -2, 0, 5, 3, 5, lambda s: s.base(FUR, 'fur').ragged(1)); r.cube('shin_' + n, 0, -6, 2.6, 3, 2, 2, lambda s: s.base('#2e211b', 'leather'))
    r.part('brand', 'fore_r', (0, -5, 0), (1.45, 0, 0)); r.cube('brand', 0, -4, 0, 2, 15, 2, lambda s: s.base('#6a4a2e', 'bark').band(0, 4, SOOT, 'leather')); r.cube('brand', 0, 9, 0, 4, 5, 4, lambda s: s.base('#4a2a1c', 'cloth', shade=.6).specks(10, FIRE))
    F = ['...o...', '..oo...', '..oyo..', '.oyyo..', '.oywyo.', 'oywwyo.', 'oywwyyo', '.oywyo.', '..ooo..']; P = {'o': FIRE, 'y': HOT, 'w': '#fff8d8'}
    r.part('sway_flame', 'brand', (0, 12, 0)); r.part('flame2', 'sway_flame', (0, 0, 0), (0, 1.5708, 0))
    for p in ('sway_flame', 'flame2'): r.cube(p, 0, 0, 0, 7, 9, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, F, P, 'oyw').art('back', 0, 0, [x[::-1] for x in F], P, 'oyw'))
    r.save()

# ── Сніжинка ────────────────────────────────────────────────────────────

def snizhka():
    """Маленьке серце зими: сніжне тільце, велика голова й крижані вії. Рот і щоки міняє сцена."""
    r = Rig('snizhka', 128); r.part('root'); r.part('body', 'root', (0, 3, 0))
    r.cube('body', 0, 0, 0, 8, 7, 7, snow()); r.cube('body', 0, -1, 0, 10, 4, 9, lambda s: [snow(2)(s), s.specks(6, '#a8dcf6')])
    r.part('heart', 'body', (0, 4, 3.7)); r.cube('heart', 0, -2, 0, 5, 4, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, ['bb.bb', 'bwbbb', '.bbb.', '..b..'], {'b': '#4ad0ff', 'w': '#f0fcff'}, 'bw'))
    r.part('head', 'body', (0, 7, 0))
    def face(s):
        s.base(SNOW, 'skin', shade=.8, spread=.24); s.art('front', 1, 3, ['kkk....kkk', 'kwk....kwk'[:10], 'kbk....kbk', 'kBk....kBk'], {'k': '#16324e', 'w': '#ffffff', 'b': '#2a7ab8', 'B': '#5ad8ff'}, 'B')
    r.cube('head', 0, 0, 0, 12, 10, 10, face); r.part('cheeks', 'head'); r.cube('cheeks', 0, 1, 4.55, 12, 2, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, ['.pp......pp.', '.pp......pp.'], {'p': '#9adcf8'}))
    r.part('blink', 'head'); r.cube('blink', 0, 3, 4.6, 12, 4, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, ['.sss....sss.', '.sss....sss.', '.kkk....kkk.', '.sss....sss.'], {'s': '#d4e4f0', 'k': '#4a7a9a'}))
    for n, rows in (('smile', ['k..k', '.kk.']), ('gape', ['.kk.', '.kk.']), ('sad', ['.kk.', 'k..k'])): r.part(n, 'head'); r.cube(n, 0, .6, 4.6, 4, 2, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, rows, {'k': '#16324e'}))
    r.cube('head', 0, 7, -.4, 14, 4, 12, snow(2))                                                                                                                             # снігова шапка-волосся
    for i in range(5):
        a = (i - 2) * .42; n = 'shard%d' % i; r.part(n, 'head', (math.sin(a) * 6.4, 9.4, -.5), (0, 0, -a * 1.1)); r.cube(n, 0, 0, 0, 3, 6 - abs(i - 2) + (i == 2) * 2, 3, ice(ICE, 2, True)); r.cube(n, 0, 5 - abs(i - 2) + (i == 2) * 2, 0, 1, 3, 1, ice('#c8f0ff', 0, True))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (4.6 * e, 5.6, 0), (0, 0, .5 * e)); r.cube('arm_' + n, .4 * e, -5, 0, 3, 6, 3, snow()); r.cube('arm_' + n, .4 * e, -6.6, 0, 4, 3, 4, ice(ICE, 2))
        r.part('leg_' + n, 'root', (2.2 * e, 3, 0)); r.cube('leg_' + n, 0, -3, .5, 3, 4, 4, ice('#a8dcf6', 1))
    r.part('sway_back', 'body', (0, 7, -3.8)); r.cube('sway_back', 0, -7, 0, 9, 7, 1, lambda s: [ice('#b8e6fa', 4)(s), s.ragged(3)])                                              # крижаний плащик
    r.save()

# ── завійниця ───────────────────────────────────────────────────────────

def wraith():
    r = Rig('wraith', 256); r.part('root'); r.part('hips', 'root', (0, 12, 0)); r.part('body', 'hips', (0, 1, 0)); r.part('head', 'body', (0, 12, 0)); PALE = '#c4d8e8'
    def gown(s): s.base('#a9c6de', 'cloth', shade=1, spread=.4); s.art('front', 2, 0, ['bb..bb'[:4], '.bb.', 'b..b', '.bb.'], {'b': '#6aa8d0'}); s.band(9, 11, '#5a90b8'); s.specks(6, '#8ac8ec')
    r.cube('body', 0, 0, 0, 8, 12, 4, gown); r.cube('body', 0, 9.6, 0, 11, 3, 6, snow(1))
    def tress(rag): return lambda s: s.base('#7fa3c4', 'fur', shade=1.5, spread=.5).ragged(rag).specks(4, '#e6f4ff')
    def shawl(c, rag, h): return lambda s: s.base(c, 'cloth', shade=1.6, spread=.5).ragged(rag).specks(8, '#ffffff')
    r.cube('hips', 0, -5, 0, 9, 7, 6, shawl('#8fb2d0', 1, 7))
    for n, x, z, w, d in (('sway_front', 0, 3.2, 9, 1), ('sway_back', 0, -3.2, 10, 1), ('sway_r', -4.8, 0, 1, 7), ('sway_l', 4.8, 0, 1, 7)): r.part(n, 'hips', (x, -3, z)); r.cube(n, 0, -13, 0, w, 13, d, shawl('#6f97bd', 6, 13))
    r.part('tail', 'hips', (0, -8, 0)); r.cube('tail', 0, -8, 0, 5, 9, 4, shawl('#5a80a8', 5, 9))
    def face(s): s.base(PALE, 'skin', shade=1.1); s.art('front', 0, 1, ['.dd..dd.', 'dkk..kkd', 'dkEddEkd', '.kk..kk.', '...dd...', '..kkkk..', '..kwwk..'], {'d': '#8aa8c0', 'k': '#122436', 'E': '#8af0ff', 'w': '#e8f8ff'}, 'E')
    r.cube('head', 0, 0, 0, 8, 8, 8, face); lids(r, '#9ab8cc', 3, 8, 3.6, ('_...__.._'[:8], '_...__.._'[:8]))
    r.cube('head', 0, 5.6, -.4, 10, 4, 10, tress(2)); r.cube('head', 0, 1, -4.6, 9, 8, 3, tress(2))
    for i, (x, z) in enumerate(((-3.6, -4.8), (0, -5.6), (3.6, -4.8))): a = 'hair%d' % i; r.part(a, 'head', (x, 6, z)); r.cube(a, 0, -10, 0, 4, 11, 2, tress(1)); r.part(a + 'b', a, (0, -9, 0)); r.cube(a + 'b', 0, -9, 0, 3, 10, 1, tress(4))
    for i in range(5): a = (i - 2) * .5; r.part('spine%d' % i, 'head', (math.sin(a) * 4.6, 8, math.cos(a) * 3), (-.1, 0, -a * .7)); r.cube('spine%d' % i, 0, 0, 0, 1, 6 - abs(i - 2), 1, ice('#a8e4ff', 0, True))      # крижаний кокошник
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (5.4 * e, 10.6, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -13, 0, 3, 14, 3, lambda s: s.base(PALE, 'skin').band(0, 6, '#dcebf6', 'cloth', wave=('bottom', 2)), 7)
        r.part('sleeve_' + n, 'fore_' + n, (0, 1, 0)); r.cube('sleeve_' + n, 0, -8, -1, 5, 9, 5, shawl('#8fb2d0', 5, 9)); r.part('hand_' + n, 'fore_' + n, (0, -6, 0))
        for i in range(3): c = 'claw_' + n + str(i); r.part(c, 'hand_' + n, ((i - 1) * 1.3, 0, .4), (-.1, 0, (i - 1) * .16)); r.cube(c, 0, -5, 0, 1, 5, 1, ice('#a8e4ff', 0, True))
    r.save()

# ── жаринка ─────────────────────────────────────────────────────────────

def zharyna():
    r = Rig('zharyna', 128); r.part('root'); r.part('body', 'root', (0, 3, 0))
    def b(s): basalt(5, '#4a3230')(s); s.art('front', 1, 2, ['yy....yy', 'ywy..ywy', '.yy..yy.', '........', 'y.y.yy.y', 'yyyyyyyy', '.y.yy.y.'], {'y': HOT, 'w': '#ffffff'}, 'yw')
    r.cube('body', 0, 0, 0, 10, 10, 9, b); r.part('head', 'body', (0, 10, 0)); r.cube('head', 0, -.4, 0, 8, 2, 7, basalt(3))
    F = ['....o....', '..o.oo...', '..oooo.o.', '.ooyyo.o.', '.oyyyyoo.', 'ooywwyyo.', 'oyywwwyoo', '.oywwwyo.']; P = {'o': FIRE, 'y': HOT, 'w': '#fff8d8'}
    r.part('sway_flame', 'head', (0, 1, 0)); r.part('flame2', 'sway_flame', (0, 0, 0), (0, 1.5708, 0))
    for p in ('sway_flame', 'flame2'): r.cube(p, 0, 0, 0, 9, 8, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, F, P, 'oyw').art('back', 0, 0, [x[::-1] for x in F], P, 'oyw'))
    for e, n in ((-1, 'r'), (1, 'l')): r.part('arm_' + n, 'body', (5.6 * e, 6, 0), (0, 0, .4 * e)); r.cube('arm_' + n, .6 * e, -6, 0, 3, 7, 3, basalt(3)); r.part('leg_' + n, 'root', (2.6 * e, 3, 0)); r.cube('leg_' + n, 0, -3, .6, 3, 4, 5, basalt(1))
    r.save()

# ── Жаровар ─────────────────────────────────────────────────────────────

def zharovar():
    """Господар джерел: горно на двох ногах. У грудях піч із ґратами, замість серця жар; крига наростає на ньому від влучань."""
    r = Rig('zharovar', 256); r.part('root'); r.part('hips', 'root', (0, 17, 0)); r.part('body', 'hips', (0, 3, 0)); IRON = '#5a4a46'
    r.cube('hips', 0, -5, 0, 14, 8, 10, basalt(3)); r.cube('hips', 0, -1, 0, 16, 3, 12, lambda s: s.base(IRON, 'metal').specks(10, '#c8743a'))
    for i, x in enumerate((-4, 0, 4)): n = ('sway_r', 'sway_front', 'sway_l')[i]; r.part(n, 'hips', (x, -1, 6)); r.cube(n, 0, -10 + abs(x) // 2, 0, 4, 10 - abs(x) // 2, 1, lambda s: s.base(IRON, 'metal', shade=1).art('front', 1, 3, ['oo', 'oo'], {'o': FIRE}, 'o'))
    def furnace(s):
        basalt(5)(s); s.art('front', 5, 3, ['.kkkkkkkkkk.', 'kooyyyyyyook', 'koyywwwwyyok', 'koywwwwwwyok', 'koywwwwwwyok', 'koyywwwwyyok', '.kooyyyyook.'.ljust(12, '.'), '..kkkkkkkk..'], {'k': '#1c1618', 'o': FIRE, 'y': HOT, 'w': '#fff6cc'}, 'oyw')
    r.cube('body', 0, 0, 0, 16, 7, 11, basalt(4)); r.cube('body', 0, 6, 0, 22, 14, 14, furnace)
    r.part('grate', 'body', (0, 13, 7.6)); [r.cube('grate', x, -5, 0, 1, 9, 1, lambda s: s.base('#6b5a54', 'metal')) for x in (-4, -1, 2, 5)]; [r.cube('grate', .5, y, .3, 12, 1, 1, lambda s: s.base('#6b5a54', 'metal')) for y in (-5.6, 4)]
    for i, (x, z, h) in enumerate(((-7, -5, 13), (0, -7, 17), (7, -5, 11))):                                                                                                      # димарі на спині
        n = 'pipe%d' % i; r.part(n, 'body', (x, 18, z), (-.3, 0, -.05 * x)); r.cube(n, 0, 0, 0, 5, h, 5, lambda s: s.base(IRON, 'metal', shade=1.2).band(2, 4, '#8a5a3a', 'metal').band(h - 3, h - 2, '#8a5a3a', 'metal')); r.cube(n, 0, h - .6, 0, 7, 2, 7, lambda s: [s.base('#3a3234', 'metal'), s.face('top').__setitem__((slice(2, 5), slice(2, 5)), (*rgb(FIRE), 255)), s.face('top', True).__setitem__((slice(2, 5), slice(2, 5)), (*rgb(FIRE), 255))])
    r.part('head', 'body', (0, 18, 6))
    def face(s): basalt(2)(s); s.art('front', 0, 1, ['kkkk....kkkk', '.kyyk..kyyk.', '.kywyk.ywyk.'[:12], '..kk....kk..', '.....kk.....', '..o.o..o.o..'], {'k': '#1c1618', 'y': HOT, 'w': '#ffffff', 'o': FIRE}, 'ywo')
    r.cube('head', 0, -2, 1, 12, 9, 10, face); r.part('blink', 'head'); r.cube('blink', 0, 3, 5.6, 12, 2, 1, lambda s: s.base('#2a2428', 'skin').cut('front', ['__..____..__'] * 2).clear('top', 'bottom', 'back'))
    r.part('jaw', 'head', (0, -1, 1)); r.cube('jaw', 0, -4, 1, 11, 5, 10, lambda s: [basalt(2)(s), s.art('front', 1, 0, ['y.yy.yy.y', 'yoyyoyyoy'], {'y': HOT, 'o': FIRE}, 'yo')])
    for e in (-1, 1): n = 'horn%d' % e; r.part(n, 'head', (5.6 * e, 4, 0), (0, 0, -.9 * e)); r.cube(n, 0, 0, 0, 4, 7, 4, basalt(1, '#2a2428')); r.part('tip%d' % e, n, (0, 6.4, 0), (0, 0, .9 * e)); r.cube('tip%d' % e, 0, 0, 0, 3, 8, 3, lambda s: s.base('#6a3426', 'metal', shade=1.2).band(0, 3, HOT, 'skin'))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('leg_' + n, 'root', (4.8 * e, 17, 0)); r.limb('leg_' + n, 'shin_' + n, 0, -17, 0, 7, 17, 8, basalt(4), 9); r.cube('shin_' + n, 0, -8, 1.6, 9, 4, 12, lambda s: s.base(IRON, 'metal').specks(6, '#c8743a'))
        r.part('arm_' + n, 'body', (14.4 * e, 16.6, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -18, 0, 7, 21, 7, basalt(4), 11); r.cube('arm_' + n, .8 * e, -2, 0, 10, 7, 11, lambda s: s.base(IRON, 'metal', shade=1.1).specks(12, '#c8743a')); r.cube('arm_' + n, 1.6 * e, 4, 0, 3, 4, 3, basalt(0, '#6a3426'))
        r.cube('fore_' + n, 0, -5, 0, 9, 6, 9, lambda s: s.base(IRON, 'metal').art('front', 2, 2, ['ooooo'], {'o': FIRE}, 'o')); r.part('hand_' + n, 'fore_' + n, (0, -9, 0)); r.cube('hand_' + n, 0, -7, .4, 10, 8, 10, basalt(6, '#4a3230'))
    # крига: з кожним влучанням росте ще шматок
    for i, (p, x, y, z, w, h, d) in enumerate((('fore_r', 0, -9, 0, 12, 12, 12), ('fore_l', 0, -9, 0, 12, 12, 12), ('body', 0, 2, 2, 25, 13, 15))):
        n = 'ice%d' % i; r.part(n, p); r.cube(n, x, y, z, w, h, d, ice(ICE, 7, True)); [r.cube(n, x + (j - 1) * w * .32, y - 3 if p != 'body' else y + h, z + d * .3, 3, 5, 3, ice('#c8f0ff', 1, True)) for j in range(3)]
    r.save()

# ── речі ────────────────────────────────────────────────────────────────

def things():
    r = Rig('vent', 128); r.part('root')                                                                                                                                      # жерло
    for i in range(8): a = i * .785; r.part('st%d' % i, 'root', (math.cos(a) * 11, 0, math.sin(a) * 11), (0, -a, .22)); r.cube('st%d' % i, 0, -2, 0, 7, 6 + (i * 5) % 4, 9, basalt(3))
    r.cube('root', 0, 0, 0, 16, 2, 16, lambda s: [s.base('#6a1e10', 'leather'), s.face('top').__setitem__((slice(None), slice(None)), (*rgb('#e85a1a'), 255)), s.specks(50, HOT, ('top',)), s.specks(20, '#a8300e', ('top',)), s.face('top', True).__setitem__((slice(None), slice(None)), s.face('top'))])
    r.save()
    r = Rig('iceflame', 128); r.part('root')                                                                                                                                  # замерзле полум'я: язики криги
    for i, (x, z, h, t) in enumerate(((0, 0, 24, 0), (4, 2, 16, .25), (-4, 1, 17, -.22), (1, 5, 13, 0), (-1, -5, 14, 0), (3, -4, 10, .3), (-4, -4, 9, -.3))): n = 'ton%d' % i; r.part(n, 'root', (x, 0, z), (-.04 * z, i * .5, -t)); r.cube(n, 0, 0, 0, 6, h * 2 // 3, 6, ice(ICE, 4, True)); r.cube(n, 0, h * 2 // 3 - .2, 0, 4, h // 4, 4, ice('#a8e0f8', 2, True)); r.cube(n, 0, h * 2 // 3 + h // 4 - .4, 0, 2, h // 5 + 1, 2, ice('#d8f6ff', 0, True))
    r.cube('root', 0, 0, 0, 14, 3, 14, snow()); r.save()
    r = Rig('frostbloom', 128); r.part('root'); r.cube('root', 0, 0, 0, 2, 9, 2, ice('#5aa8d8', 1)); r.part('cup', 'root', (0, 8, 0))                                           # крижана квітка
    r.cube('cup', 0, 0, 0, 4, 4, 4, lambda s: s.base('#f0fcff', 'skin').specks(8, '#ffe9a0', ('top', 'side')))
    PET = ['...w...', '..wbw..', '.wbbbw.', '.wbBbw.', 'wbbBbbw', 'wbBBBbw', '.wbBbw.', '..wbw..', '...w...']
    for i in range(6): r.part('petal%d' % i, 'cup', (0, 1, 0), (0, i * 1.0472, 0)); r.cube('petal%d' % i, 0, 0, 2, 7, 9, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, PET, {'w': '#f2fbff', 'b': '#a8e0f8', 'B': '#4ab8f0'}, 'B').art('back', 0, 0, PET, {'w': '#e0f2fc', 'b': '#8fd0f0', 'B': '#3aa0dc'}, 'B'))
    r.save()
    r = Rig('icecrown', 128); r.part('root')                                                                                                                                  # вінець зими: три великі зубці ламаються від вогню
    for f, (x, z, w, d) in enumerate(((0, 4.7, 11, 1), (0, -4.7, 11, 1), (4.7, 0, 1, 9), (-4.7, 0, 1, 9))): r.cube('root', x, 0, z, w, 3, d, ice('#7ac8f0', 2, True))
    for i, (x, z) in enumerate(((0, 5), (-5, 0), (5, 0))): n = 'tooth%d' % i; r.part(n, 'root', (x, 2, z), (.12 if z else 0, 0, -.02 * x)); r.cube(n, 0, 0, 0, 3, 6 + (i == 0) * 2, 2 if z else 3, ice('#a8e4ff', 2, True)); r.cube(n, 0, 6 + (i == 0) * 2 - .3, 0, 1, 3, 1, ice('#e0f8ff', 0, True)); r.cube(n, 0, .6, 1.2 if z else 0, 1, 2, 1, lambda s: s.base('#2ab0ff', 'skin', shade=.3))
    for x, z in ((-4, 4), (4, 4), (-4, -4), (4, -4), (0, -5)): r.cube('root', x, 2.6, z, 2, 3, 2, ice('#a8e4ff', 1))
    r.save()
    r = Rig('chum', 256); r.part('root')                                                                                                                                      # чум зі шкур
    HIDE = ('#a88a6c', '#8a6e54', '#b89c80')
    for i in range(8):
        a = i * .785 + .392; n = 'hide%d' % i
        if i == 1: continue
        r.part(n, 'root', (math.sin(a) * 17, 0, math.cos(a) * 17), (0, a, 0)); r.part(n + 't', n, (0, 0, 0), (-.42, 0, 0)); r.cube(n + 't', 0, 0, 0, 14, 20, 1, lambda s: s.base(HIDE[i % 3], 'fur', shade=1).art('front', 1 + i % 3, 5, ['s.s.s.s.s.s'], {'s': '#4a3626'}).specks(10, '#d8c4a8')); r.cube(n + 't', 0, 19, .2, 9, 18, 1, lambda s: s.base(HIDE[(i + 1) % 3], 'fur', shade=1).specks(6, '#6a523c'))
    for i in range(5): a = i * 1.257; r.part('pole%d' % i, 'root', (math.sin(a) * 3, 32, math.cos(a) * 3), (math.cos(a) * .4, 0, -math.sin(a) * .4)); r.cube('pole%d' % i, 0, -3, 0, 2, 14, 2, lambda s: s.base('#6a4e36', 'bark'))
    r.cube('root', 0, 0, 0, 26, 1, 26, lambda s: s.base('#7a6250', 'fur')); [r.cube('root', math.sin(i * .785 + .392) * 18.4, -1, math.cos(i * .785 + .392) * 18.4, 13, 4, 6, snow(1)) for i in (0, 2, 3, 4, 5, 6, 7)]
    r.part('charm', 'root', (6, 21, 13)); r.cube('charm', 0, -7, 0, 1, 7, 1, lambda s: s.base('#c8a040', 'cloth')); r.cube('charm', 0, -11, 0, 4, 4, 2, lambda s: s.base('#e6dcc4', 'bone').art('front', 0, 1, ['k..k', '.kk.'], {'k': '#3a2a20'})); r.save()
    r = Rig('drift', 128); r.part('root'); [r.cube('root', x, 0, z, w, h, d, snow()) for x, z, w, h, d in ((0, 0, 20, 7, 18), (-7, 4, 12, 4, 14), (8, -3, 11, 5, 12), (1, 1, 13, 10, 12), (0, 8, 14, 3, 7))]; r.save()

stoker(); snizhka(); wraith(); zharyna(); zharovar(); things()
