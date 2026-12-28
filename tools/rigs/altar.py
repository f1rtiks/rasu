"""Вівтарі Мольфара: чотири стихії, а біля кожного — речі його випробування."""
import math
KIN = {
    'fire': dict(stone='#4a3f44', trim='#2c2529', lit='#ff8a2a', hot='#ffd86a', moss='#7a3a22'),
    'ice': dict(stone='#8fb4cc', trim='#5f86a6', lit='#9be8ff', hot='#f2feff', moss='#eaf6ff'),
    'wind': dict(stone='#cfcabb', trim='#9a9484', lit='#bff2e0', hot='#ffffff', moss='#7f9c5e'),
    'gem': dict(stone='#565464', trim='#37353f', lit='#c98aff', hot='#f4dcff', moss='#7a5aa8')}
RUNE = {'fire': ['..r..', '.rr..', '.rrr.', 'rr.rr', '.rrr.'], 'ice': ['r.r.r', '.rrr.', 'rrrrr', '.rrr.', 'r.r.r'], 'wind': ['.rrr.', 'r...r', '..r.r', '....r', '.rrr.'], 'gem': ['..r..', '.rrr.', 'rr.rr', '.rrr.', '..r..']}

def altar(k):
    """Східчаста основа, стовп з рунами, чаша з чотирма кам'яними пелюстками; довкола плавають уламки."""
    c = KIN[k]; r = Rig('altar_' + k, 256); r.part('root')
    def stone(col=c['stone'], moss=.12, hang=False):
        def f(s): s.base(col, 'leather', shade=.7, spread=.5); [s.patches(c['moss'], 'moss', moss, ('side', 'top'), hang) for _ in (0,) if moss]
        return f
    def slab(s):                                                                                    # кладка: шви між каменями
        stone(moss=.14)(s)
        for f in ('front', 'right', 'back', 'left'):
            a = s.face(f); h, w = a.shape[:2]
            for x in range(4, w - 1, 8): a[:, x, :3] = (a[:, x, :3] * .62).astype('uint8')
            a[0, :, :3] = (a[0, :, :3] * 1.18).clip(0, 255).astype('uint8')
        t = s.top; t[::7, :, :3] = (t[::7, :, :3] * .72).astype('uint8'); t[:, ::7, :3] = (t[:, ::7, :3] * .72).astype('uint8')
    r.cube('root', 0, 0, 0, 34, 4, 34, slab); r.cube('root', 0, 4, 0, 26, 4, 26, slab)
    for i, (x, z) in enumerate(((-13, -13), (13, -13), (-13, 13), (13, 13))):                       # чотири наріжні стовпчики зі свічниками стихії
        r.cube('root', x, 4, z, 5, 7, 5, stone(c['trim'], .1)); r.cube('root', x, 11, z, 3, 2, 3, lambda s: s.base(c['lit'], 'skin').art('front', 0, 0, ['hhh', 'lll'], {'h': c['hot'], 'l': c['lit']}, 'hl').art('back', 0, 0, ['hhh', 'lll'], {'h': c['hot'], 'l': c['lit']}, 'hl').art('left', 0, 0, ['hhh', 'lll'], {'h': c['hot'], 'l': c['lit']}, 'hl').art('right', 0, 0, ['hhh', 'lll'], {'h': c['hot'], 'l': c['lit']}, 'hl').art('top', 0, 0, ['hhh', 'hhh', 'hhh'], {'h': c['hot']}, 'h'))
    def column(s):
        stone(moss=0)(s); s.band(0, 1, c['trim'], 'leather'); s.band(s.h - 2, s.h, c['trim'], 'leather')
        for f in ('front', 'right', 'back', 'left'): s.art(f, 4, 3, RUNE[k], {'r': c['lit']}, 'r')
    r.part('col', 'root', (0, 8, 0)); r.cube('col', 0, 0, 0, 13, 11, 13, column)
    r.cube('col', 0, 11, 0, 18, 3, 18, stone(c['trim'], .1)); r.cube('col', 0, 14, 0, 14, 1, 14, lambda s: s.base(c['lit'], 'skin', shade=.2).art('top', 2, 2, ['hhhhhhhhhh'] * 10, {'h': c['hot']}, 'h'))
    for i in range(4):
        a = i * math.pi / 2; n = 'petal%d' % i; r.part(n, 'col', (math.sin(a) * 8, 13, math.cos(a) * 8), (0, a, 0)); m = n + 'in'; r.part(m, n)
        def petal(s):
            stone(moss=.1)(s); s.art('back', 3, 3, RUNE[k], {'r': c['lit']}, 'r'); s.art('front', 3, 3, RUNE[k], {'r': c['trim']})
            for f in ('front', 'back'): s.cut(f, ['___.....___', '__.......__', '_........._'])
            s.clear('top')
        r.cube(m, 0, 0, 0, 11, 12, 3, petal)
        r.part('shard%d' % i, 'root', (math.sin(a + .78) * 21, 20 + i % 2 * 5, math.cos(a + .78) * 21), (.3 * i, i, .4)); r.cube('shard%d' % i, 0, -3, 0, 5, 6 + i % 2 * 2, 4, lambda s: (stone(moss=.15)(s), s.art('front', 0, 1, ['.rrr.', '.r.r.', '.rrr.'], {'r': c['lit']}, 'r')))
    r.part('core', 'col', (0, 22, 0))
    if k == 'ice':
        ice = lambda s: s.base('#a8ecff', 'skin', shade=1.4, spread=.5).specks(8, '#ffffff').art('front', 0, 1, ['h', 'h', 'h', '.', 'h'], {'h': '#f4ffff'}, 'h')
        r.cube('core', 0, -7, 0, 5, 16, 5, ice)
        for i, (x, z, h, a) in enumerate(((3.4, 1.6, 9, -.3), (-3.2, -1.8, 10, .3), (1.4, -3.4, 7, 0))): r.part('ice%d' % i, 'core', (x, -6, z), (.15 * i, i, a)); r.cube('ice%d' % i, 0, 0, 0, 3, h, 3, ice)
    if k == 'wind':
        for i in range(5):                                                                          # вихор із п'яти кілець
            n = 'swirl%d' % i; w = 4 + i * 3; r.part(n, 'core', (0, -8 + i * 4, 0)); r.cube(n, 0, 0, 0, w, 2, w, lambda s: (s.base('#eef6f4', 'cloth', shade=.4, spread=.35), s.clear('top', 'bottom'), s.ragged(1), [s.cut(f, [''.join('_' if (x // 3) % 3 == 0 else '.' for x in range(s.w))] * 2) for f in ('front', 'left')]))
    if k == 'gem':
        gem = lambda s: s.base('#a45ff0', 'skin', shade=1.5, spread=.7).specks(6, '#f0d4ff').art('front', 1, 0, ['h', 'h', '.', 'h'], {'h': '#f6e2ff'}, 'h')
        for i, (x, z, h, w, rx, rz) in enumerate(((0, 0, 17, 5, 0, 0), (3.6, 1, 11, 4, .1, -.4), (-3.6, .6, 12, 4, 0, .42), (.6, -3.6, 9, 3, -.45, 0), (0, 3.8, 8, 3, .5, .1))): r.part('g%d' % i, 'core', (x, -8, z), (rx, .4 * i, rz)); r.cube('g%d' % i, 0, 0, 0, w, h, w, gem)
    r.save()

def bowl():
    """Жарівня на трьох ногах: вогонь перестрибує з однієї на іншу."""
    r = Rig('brazier', 128); r.part('root')
    iron = lambda s: s.base('#4a4650', 'metal', shade=.8)
    r.cube('root', 0, 0, 0, 14, 2, 14, lambda s: s.base('#4a3f44', 'leather').patches('#7a3a22', 'moss', .15))
    for i in range(3):
        a = i * 2.0944; n = 'leg%d' % i; r.part(n, 'root', (math.sin(a) * 5, 1.5, math.cos(a) * 5), (-.35, a, 0)); r.cube(n, 0, 0, 0, 2, 11, 2, iron)
    r.part('dish', 'root', (0, 11, 0)); r.cube('dish', 0, 0, 0, 10, 2, 10, iron); r.cube('dish', 0, 2, 0, 14, 3, 14, lambda s: (iron(s), s.band(0, 1, '#a8763a', 'metal'), [s.art(f, 5, 0, ['.gg.', 'g..g', '.gg.'], {'g': '#d89a4a'}) for f in ('front', 'right', 'back', 'left')]))
    r.part('coal', 'dish', (0, 5, 0)); r.cube('coal', 0, -.6, 0, 12, 1, 12, lambda s: s.base('#2a2024', 'moss', spread=.8)); r.cube('coal', 1, 0, -1, 5, 2, 4, lambda s: s.base('#3a2a2a', 'moss')); r.cube('coal', -3, 0, 2, 4, 2, 4, lambda s: s.base('#2e2226', 'moss'))
    r.part('hot', 'coal'); r.cube('hot', 0, -.5, 0, 12, 1, 12, lambda s: (s.base('#ff7a1a', 'moss', spread=.8), s.clear('front', 'back', 'left', 'right', 'bottom'), s.face('top', True).__setitem__(Ellipsis, s.top)), .06)
    r.save()

def prism():
    """Крижане дзеркало на кам'яній вежці: вершина показує, куди піде промінь."""
    r = Rig('prism', 128); r.part('root')
    stone = lambda s: s.base('#7fa2ba', 'leather', shade=.8, spread=.5).patches('#eaf6ff', 'moss', .3, ('side', 'top'), True)
    r.cube('root', 0, 0, 0, 14, 3, 14, stone); r.cube('root', 0, 3, 0, 8, 5, 8, stone)
    r.part('head', 'root', (0, 8, 0)); r.cube('head', 0, 0, 0, 11, 2, 11, lambda s: s.base('#5f86a6', 'metal'))
    r.cube('head', 0, 2, 6, 3, 2, 8, lambda s: s.base('#c9973a', 'metal').art('top', 0, 0, ['.y.', 'yyy', 'yyy', '.y.', '.y.', '.y.', '.y.', '.y.'], {'y': '#ffe08a'}, 'y'))     # золота стрілка
    for e in (-1, 1): r.cube('head', 5 * e, 2, -1, 2, 11, 3, lambda s: s.base('#5f86a6', 'metal'))
    r.part('glass', 'head', (0, 8, -1)); ice = lambda s: s.base('#a8ecff', 'skin', shade=1.2, spread=.45).specks(6, '#ffffff')
    r.cube('glass', 0, -5, 0, 8, 10, 3, lambda s: (ice(s), s.art('front', 1, 1, ['h.....', 'hh....', '.h....', '......', '.....h', '....hh'], {'h': '#ffffff'}), [s.cut(f, ['_......_']) for f in ('front', 'back')]))
    r.part('shine', 'glass'); r.cube('shine', 0, -4, 0, 6, 8, 3, lambda s: [s.base('#e8fcff', 'plain', spread=.1)] + [s.face(f, True).__setitem__(Ellipsis, s.face(f)) for f in ('front', 'back')], .2)
    r.save()

def stones():
    """Літучі брили для вітряного вівтаря й перо на самій горі."""
    for v in range(3):
        r = Rig('skystone%d' % v, 256); r.part('root')
        rock = lambda s: s.base('#a9a496', 'leather', shade=1, spread=.55)
        def cap(s): rock(s); s.patches('#7f9c5e', 'moss', .5, ('side',), True); s.patches('#7f9c5e', 'moss', .75, ('top',))
        r.cube('root', 0, -6, 0, 32, 6, 32, cap)
        r.cube('root', (1, -2, 0)[v], -11, (0, 1, -2)[v], 24, 5, 23, rock); r.cube('root', (-2, 1, 2)[v], -17, 0, 14, 6, 13, rock); r.cube('root', 0, -21, 1, 6, 4, 6, rock)
        r.cube('root', (10, -9, 6)[v], 0, (-9, 8, 10)[v], 4, 1, 4, lambda s: s.base('#6f8c4e', 'moss')); r.part('tuft', 'root', ((-9, 9, -8)[v], 0, (8, -8, -9)[v]))
        for i in range(3): n = 'blade%d' % i; r.part(n, 'tuft', (i * 1.5 - 1.5, 0, i % 2), (.2 * (i - 1), i, .3 * (i - 1))); r.cube(n, 0, 0, 0, 1, 5 + i, 1, lambda s: s.base('#8fb45e', 'skin', shade=1.4))
        r.save()
    r = Rig('plume', 64); r.part('root'); r.part('q0', 'root'); r.cube('q0', 0, -6, 0, 1, 20, 1, lambda s: s.base('#e8dcc0', 'bone'))
    def web(s, e): 
        s.base('#f2fbff', 'cloth', shade=.8, spread=.35); s.band(9, 14, '#8fd8c8', 'cloth'); s.clear('top', 'bottom', 'left', 'right')
        for f in ('front', 'back'): s.cut(f, ['____', '__..', '_...'] + ['....'] * 7 + ['_...', '....', '__..', '___.'] if (e > 0) == (f == 'back') else ['____', '..__', '..._'] + ['....'] * 7 + ['..._', '....', '..__', '.___'])
    for e in (-1, 1): r.part('web%d' % e, 'q0', (0, 0, 0), (0, .3 * e, 0)); r.cube('web%d' % e, 2.5 * e, -1, 0, 4, 14, 1, lambda s, e=e: web(s, e))
    r.save()

def chimes():
    """Чотири співочі кристали: у кожного свій колір і своя нота."""
    for v, (mid, hot) in enumerate((('#e0567a', '#ffd0dc'), ('#e8a83a', '#fff0c0'), ('#3ab89a', '#c8ffee'), ('#5a7af0', '#d8e2ff'))):
        r = Rig('chime%d' % v, 128); r.part('root'); stone = lambda s: s.base('#565464', 'leather', shade=.8).patches('#7a5aa8', 'moss', .2)
        r.cube('root', 0, 0, 0, 14, 3, 14, stone); r.cube('root', 0, 3, 0, 9, 2, 9, stone); r.part('gems', 'root', (0, 5, 0))
        gem = lambda s: s.base(mid, 'skin', shade=1.5, spread=.7).specks(5, hot).art('front', 1, 1, ['h', 'h', 'h', '.', 'h'], {'h': hot}, 'h').art('right', 1, 2, ['h', 'h'], {'h': hot}, 'h')
        for i, (x, z, h, w, rx, rz) in enumerate(((0, 0, 15 + v % 2 * 2, 5, 0, 0), (3, 1.4, 10, 3, .15, -.42), (-3, -1, 9 + v, 3, -.1, .45), (.8, -3, 7, 3, -.5, 0), (-.6, 3.2, 6, 3, .5, 0))): r.part('g%d' % i, 'gems', (x, -.5, z), (rx, .5 * i, rz)); r.cube('g%d' % i, 0, 0, 0, w, h, w, gem)
        r.part('ring', 'gems', (0, 0, 0))
        r.save()

for k in KIN: altar(k)
bowl(); prism(); stones(); chimes()
