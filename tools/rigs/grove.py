"""Пуща Мавки: Фея, Лісовичок, Повітруля, олень-дух, Серце пущі й ті, хто прийшов його спалити."""
import math
import numpy as np
SKIN, LEAF, BARK, GOLD, IRON = '#e8b898', '#5f8f38', '#5d4630', '#c9973a', '#6b6f78'
EYE = {'k': '#1d1420', 'w': '#ffffff', 'g': '#7dff9a', 'b': '#6ad8ff', 'v': '#d08aff', 'p': '#e79ac0', 'd': '#a86a58', 'l': '#ffd9c0', 'r': '#ff6a2a', 'y': '#ffd84a', 'm': '#7f9c3e'}

def flower(r, part, x, y, z, c='#e79ac0', w=3, mid='#ffd84a'):
    """Плаский квіт із серединкою."""
    def f(s): s.base(c, 'skin', shade=.2); a = s.top; a[0, 0] = a[0, -1] = a[-1, 0] = a[-1, -1] = 0; a[w // 2, w // 2, :3] = rgb(mid); s.clear('bottom')
    r.cube(part, x, y, z, w, 1, w, f)

def human(r, tall=12, head=8, arm=4, wide=8):
    r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-(wide + arm) / 2, 10, 0)); r.part('arm_l', 'body', ((wide + arm) / 2, 10, 0)); r.part('leg_r', 'root', (-2, tall, 0)); r.part('leg_l', 'root', (2, tall, 0))

# ── міфічні істоти ──────────────────────────────────────────────────────

def fairy():
    """Фея вишневого гаю: сукня з пелюсток, чотири крила бабки."""
    r = Rig('fairy'); PINK, HAIR = '#e58ab8', '#c2477f'
    r.part('root'); r.part('body', 'root', (0, 9, 0)); r.part('head', 'body', (0, 7, 0))
    def head(s): s.base('#f4cdb4', 'plain', shade=.5, spread=.3); s.band(0, 7, HAIR, 'fur', ['back']); s.band(0, 5, HAIR, 'fur', ['right', 'left'], ('bottom', 2)); s.art('front', 0, 0, ['hhhhhhh', 'hHhhHhh', 'h.....h', 'kk...kk', 'wv...vw', 'wv.d.vw', 'c..m..c'], {**EYE, 'k': '#8a3a62', 'm': '#c8405e', 'h': HAIR, 'H': '#e06a9e', 'c': '#f39a9a', 'v': '#a04ae8'}, 'v'); s.top[:] = s.side[0, 13:20][None]
    r.cube('head', 0, 0, 0, 7, 7, 6, head)
    r.part('blink', 'head'); r.cube('blink', 0, 1, 2.56, 7, 2, 1, lambda s: s.base('#f4cdb4', 'plain', spread=.3).art('front', 0, 1, ['kk...kk'], {'k': '#5a2440'}).clear('top', 'bottom', 'back'))
    r.part('sway_hair', 'head', (0, 6, -3), (.12, 0, 0)); r.cube('sway_hair', 0, -11, -.4, 7, 12, 2, lambda s: s.base(HAIR, 'fur', shade=1.6, spread=.75).ragged(5))
    for e in (-1, 1):
        r.part('sway_lock%d' % e, 'head', (3.6 * e, 5, 1)); r.cube('sway_lock%d' % e, 0, -8, 0, 1, 9, 2, lambda s: s.base(HAIR, 'fur', shade=1.4).ragged(3))
        r.part('feeler%d' % e, 'head', (1.6 * e, 7, 2), (.5, 0, -.35 * e)); r.cube('feeler%d' % e, 0, 0, 0, 1, 5, 1, lambda s: s.base('#7a3a5c', 'skin')); r.cube('feeler%d' % e, 0, 5, 0, 2, 2, 2, lambda s: s.base('#ffe08a', 'skin').art('front', 0, 0, ['yy', 'yy'], EYE, 'y').art('back', 0, 0, ['yy', 'yy'], EYE, 'y'))
    for i, (x, z) in enumerate(((-3, 2.4), (0, 3.2), (3, 2.4), (-3.4, -1), (3.4, -1), (0, -3))): flower(r, 'head', x, 6.6 + (i % 2) * .3, z, ('#ffd0e4', '#f39ac6')[i % 2])
    def dress(s): s.base(PINK, 'cloth', shade=1); s.band(0, 2, '#f4cdb4', 'skin'); s.band(4, 5, '#8fbf4a', 'moss'); s.art('front', 2, 2, ['w'], {'w': '#fff0f6'})
    r.cube('body', 0, 0, 0, 5, 7, 4, dress)
    for i in range(6):                                                                                       # спідниця з шести пелюсток
        a = i * 1.0472; n = 'petal%d' % i; r.part(n, 'body', (math.sin(a) * 1.6, 1.6, math.cos(a) * 1.3), (-.5, a, 0))
        def pet(s, i=i): s.base(('#f3a4cc', '#e07fb2')[i % 2], 'skin', shade=1.8); [s.cut(f, ['', '', '', '', '', '_...._'[:s.w], '__..__'[:s.w]]) for f in ('front', 'back')]; [s.art(f, 2, 0, ['l', 'l', 'l', 'l'], {'l': '#ffd6ea'}) for f in ('front', 'back')]; s.clear('right', 'left', 'top', 'bottom')
        r.cube(n, 0, -7, .4, 6, 7, 1, pet)
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (3.4 * e, 6, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -7, 0, 2, 8, 2, lambda s: s.base('#f4cdb4', 'skin').band(0, 2, '#f3a4cc', 'cloth').band(5, 6, '#8fbf4a', 'moss'), 4)
        r.part('leg_' + n, 'body', (1.3 * e, .4, 0)); r.limb('leg_' + n, 'shin_' + n, 0, -8, 0, 2, 8, 2, lambda s: s.base('#f4cdb4', 'skin').band(5, 8, '#7cae4a', 'moss'), 4)
        for k, (w, h, y, a) in enumerate(((15, 9, 5.4, .42), (10, 7, 3.4, -.38))):
            p = f'wing{k}_{n}'; r.part(p, 'body', (1 * e, y, -2.2), (0, 0, a * e))
            def web(s, e=e, w=w, h=h):
                s.clear('side', 'top', 'bottom')
                for f in ('front', 'back'):
                    a, g = s.face(f), s.face(f, True); out = (e > 0) == (f == 'front')
                    for y in range(h):
                        for x in range(w):
                            q = (x if out else w - 1 - x) / (w - 1); v = (y - (h - 1) / 2) / (h / 2); lim = math.sin(min(1, q * 1.25 + .12) * math.pi * .62) * (1 if q < .86 else .75)
                            if abs(v) > lim: continue
                            edge = abs(v) > lim - .3 or q > .93; vein = abs(v) < .14 or (int(q * w) % 4 == 0)
                            if not edge and not vein and (x + y) % 2: continue                                 # просвіти замість прозорості
                            c = '#ffffff' if edge else '#ffb8e0' if vein else '#d9f4ff'; a[y, x] = (*rgb(c), 255); g[y, x] = (*[int(t * .55) for t in rgb(c)], 255)
            r.cube(p, w / 2 * e, -h / 2, 0, w, h, 1, web)
    r.save()

def forester():
    """Лісовичок: дідусь-гриб із бородою з моху й ліхтарем зі світлячками."""
    r = Rig('forester'); MOSS, COAT = '#6f8a36', '#5a4a30'
    r.part('root'); r.part('body', 'root', (0, 6, 0)); r.part('head', 'body', (0, 9, .6)); r.part('arm_r', 'body', (-6, 8, 0)); r.part('arm_l', 'body', (6, 8, 0)); r.part('leg_r', 'root', (-2.6, 6, 0)); r.part('leg_l', 'root', (2.6, 6, 0))
    def coat(s): s.base(COAT, 'bark', 'bark', 1, .7); s.patches(MOSS, 'moss', .3, ('side',), True); s.band(7, 8, '#8a6a3a', 'leather'); s.art('front', 4, 7, ['gg'], {'g': GOLD}); [s.art('front', 5, y, ['n'], {'n': '#c9b07a'}) for y in (2, 4, 6)]
    r.cube('body', 0, 0, 0, 10, 10, 8, coat); r.cube('body', 0, -2, 0, 11, 4, 9, lambda s: s.base(LEAF, 'moss', shade=1.4).ragged(3).clear('bottom'), .1)
    def head(s): s.base('#c99a72', 'skin', shade=.8); s.art('front', 0, 1, ['.kk..kk.', 'kwg..gwk'.replace('w', 'g'), '.kk..kk.', 'dd....dd'], {**EYE, 'k': '#4a3426', 'd': '#d9826a'}, 'g')
    r.cube('head', 0, 0, 0, 8, 7, 7, head)
    r.part('blink', 'head'); r.cube('blink', 0, 4, 3.08, 8, 2, 1, lambda s: s.base('#b98a62', 'skin').clear('top', 'bottom', 'back'))
    r.cube('head', 0, 1.6, 4.4, 3, 3, 3, lambda s: s.base('#d98a68', 'skin', shade=1.2))
    for e in (-1, 1): r.part('ear%d' % e, 'head', (4 * e, 3, 0), (0, -.4 * e, -.2 * e)); r.cube('ear%d' % e, 1.6 * e, -1, 0, 4, 3, 1, lambda s: s.base('#c99a72', 'skin')); r.part('brow%d' % e, 'head', (2.1 * e, 5.8, 3.8), (0, 0, .12 * e)); r.cube('brow%d' % e, 0, 0, 0, 4, 1, 1, lambda s: s.base('#c8d49a', 'moss'))
    r.part('sway_front', 'head', (0, 1.4, 3.6), (-.12, 0, 0)); r.cube('sway_front', 0, -9, 0, 8, 10, 2, lambda s: s.base('#a9ba62', 'moss', shade=1.8, spread=.7).ragged(6)); r.cube('sway_front', 0, -11, -.2, 4, 6, 1, lambda s: s.base('#c8d49a', 'moss', shade=1.4).ragged(3)); flower(r, 'sway_front', 2, -3, 1.4, '#f4f0e0', 3)
    r.part('hat', 'head', (0, 6.4, 0), (-.05, 0, .06)); CAP = '#b5382a'
    def cap(s): s.base(CAP, 'skin', shade=1.3); s.specks(7, '#f4ead6', ('side',), 2); s.specks(5, '#f4ead6', ('top',), 2); s.bottom[..., :3] = (226, 206, 172); s.bottom[::2, :, :3] = (190, 166, 130)
    r.cube('hat', 0, 0, 0, 16, 3, 15, cap); r.cube('hat', 0, 3, 0, 12, 3, 11, cap); r.cube('hat', 0, 6, 0, 7, 2, 6, cap); r.part('snail', 'hat', (4, 6, 1)); r.cube('snail', 0, 0, 0, 3, 3, 2, lambda s: s.base('#c98d4a', 'rings')); r.cube('snail', 1.6, 0, 0, 3, 1, 1, lambda s: s.base('#d8c8a0', 'skin'))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -8, 0, 4, 9, 4, lambda s: s.base(COAT, 'bark', shade=1).band(5, 6, MOSS, 'moss').band(6, 9, '#c99a72', 'skin'), 4)
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -6, 0, 4, 6, 4, lambda s: s.base('#4a3a28', 'bark'), 3); r.cube('shin' + n[3:], 0, -3, 1, 5, 2, 7, lambda s: s.base('#6b4a2a', 'leather').band(0, 1, MOSS, 'moss'))
    r.sprite('fore_r', ['.........gg.', '........g..g', '.......bb..g', '......bb....', '.....bb.....', '....bb......', '...bb.......', '..bb........', '.bb.........', 'bb..........'], {'b': '#7a5a38', 'g': '#8fbf4a'}, (0, -10, .5), (-.78, 0, 0), name='staff')
    r.part('lamp', 'fore_l', (0, -4, .6)); r.cube('lamp', 0, -3, 0, 1, 3, 1, lambda s: s.base('#7a5a38', 'bark')); r.cube('lamp', 0, -8, 0, 4, 5, 4, lambda s: [s.base('#5a4630', 'plank')] + [s.art(f, 1, 1, ['yg', 'gy', 'yy'], {'y': '#f4ff9a', 'g': '#9dff5a'}, 'yg') for f in ('front', 'back', 'right', 'left')])
    def pack(s): s.base('#7a5a38', 'plank', 'plank'); s.band(0, 2, LEAF, 'moss')
    r.part('sway_sack', 'body', (0, 7, -4.2)); r.cube('sway_sack', 0, -6, -2, 8, 7, 4, pack); [r.cube('sway_sack', x, 1, -2 + z, 1, h, 1, lambda s: s.base('#d8cdb4', 'bone')) or r.cube('sway_sack', x, 1 + h, -2 + z, 3, 1, 3, lambda s: s.base('#c98d4a', 'skin')) for x, z, h in ((-2, 0, 3), (1.6, -.6, 2))]
    r.save()

def windmaid():
    """Повітруля: діва вітру з волоссям-хмарою; замість ніг стрічки туману."""
    r = Rig('windmaid'); P, H, D = '#c4dcec', '#e6f2fa', '#6a9ac8'
    r.part('root'); r.part('body', 'root', (0, 15, 0)); r.part('head', 'body', (0, 11, 0))
    def head(s): s.base(P, 'skin', shade=.7); s.art('front', 0, 3, ['.kk..kk.', 'kbb..bbk', '........', 'l..dd..l', '..dddd..'], {'k': '#3a5a80', 'b': '#8af0ff', 'd': '#7a8ec0', 'l': '#a8b8e8'}, 'b'); s.art('front', 3, 1, ['.b.'[1:], 'bb'], {'b': '#8af0ff'}, 'b'); s.band(0, 8, H, 'fur', ['back']); s.band(0, 6, H, 'fur', ['right', 'left'], ('bottom', 2))
    r.cube('head', 0, 0, 0, 8, 8, 7, head)
    r.part('blink', 'head'); r.cube('blink', 0, 3, 3.08, 8, 1, 1, lambda s: s.base(P, 'skin').clear('top', 'bottom', 'back'))
    r.cube('head', 0, 6.4, -.6, 9, 3, 8, lambda s: s.base(H, 'fur', shade=1).cut('front', ['', '', '_.__._...'])); r.part('crown', 'head', (0, 8.4, 2.4), (-.1, 0, 0))
    r.cube('crown', 0, 0, 0, 8, 1, 2, lambda s: s.base('#9ab8d8', 'metal')); [r.cube('crown', x, 1, 0, 1, h, 1, lambda s: s.base('#d9f4ff', 'metal')) for x, h in ((-3, 2), (0, 4), (3, 2))]
    # волосся тягнеться за нею трьома ланками
    r.part('hair0', 'head', (0, 6, -3.6), (.35, 0, 0)); r.cube('hair0', 0, -10, 0, 10, 11, 3, lambda s: s.base(H, 'fur', shade=.8, spread=.7)); r.part('hair1', 'hair0', (0, -9.6, 0), (.15, 0, 0)); r.cube('hair1', 0, -9, 0, 9, 10, 2, lambda s: s.base('#cfe4f4', 'fur', shade=.8)); r.part('hair2', 'hair1', (0, -8.6, 0), (.1, 0, 0)); r.cube('hair2', 0, -9, 0, 7, 10, 1, lambda s: s.base('#a8cbe8', 'fur', shade=1.2).ragged(8))
    def dress(s): s.base(D, 'cloth', shade=1); s.band(0, 3, P, 'skin', wave=('bottom', 1)); s.band(8, 9, '#d9f4ff', 'metal'); s.art('front', 2, 3, ['w..w', '.ww.', '.bb.', '.ww.'], {'w': '#d9f4ff', 'b': '#8af0ff'}, 'b')
    r.cube('body', 0, 0, 0, 8, 12, 4, dress)
    r.part('skirt', 'body', (0, 1, 0)); r.cube('skirt', 0, -8, 0, 10, 9, 7, lambda s: s.base(D, 'cloth', shade=1.6).ragged(2).clear('bottom'))
    r.part('tail0', 'skirt', (0, -6, 0), (.15, 0, 0)); r.cube('tail0', 0, -7, 0, 8, 8, 5, lambda s: s.base('#86b2d8', 'cloth', shade=1.2).ragged(2).clear('bottom', 'top')); r.part('tail1', 'tail0', (0, -6, 0), (.2, 0, 0)); r.cube('tail1', 0, -7, 0, 5, 8, 3, lambda s: s.base('#b4d4ec', 'cloth', shade=.8).ragged(3).clear('bottom', 'top')); r.part('tail2', 'tail1', (0, -6, 0), (.25, 0, 0)); r.cube('tail2', 0, -7, 0, 3, 8, 1, lambda s: s.base('#e6f2fa', 'cloth', shade=.4).ragged(6))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (5.2 * e, 10.4, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -11, 0, 3, 12, 3, lambda s: s.base(P, 'skin').band(0, 3, D, 'cloth').band(8, 9, '#d9f4ff', 'metal'), 6)
        r.part('sash0_' + n, 'fore_' + n, (0, -1, 0), (.2, 0, .1 * e)); r.cube('sash0_' + n, 0, -10, 0, 5, 10, 1, lambda s: s.base('#d9ecf8', 'cloth', shade=1)); r.part('sash1_' + n, 'sash0_' + n, (0, -9.6, 0), (.2, 0, 0)); r.cube('sash1_' + n, 0, -10, 0, 4, 10, 1, lambda s: s.base('#a8cbe8', 'cloth', shade=1).ragged(6))
    r.save()

def deer(name='deer', F='#a9cfcb', D='#6d9c9e', HORN='#d9c9a0', side='#bcdcd6', green=LEAF):
    """Олень-дух: перлинна шерсть, на спині мох і квіти, цвіт на рогах прибуває зі стоянками."""
    r = Rig(name, 256)
    r.part('root'); r.part('body', 'root', (0, 15, 0))
    def torso(s):
        s.base(F, 'skin', shade=1.4, spread=.42); s.band(8, 10, '#e4f4ee', 'fur', ['right', 'left', 'front'], ('top', 1))
        for f in ('right', 'left'):
            for x, y in ((3, 2), (7, 1), (6, 4), (11, 3), (14, 1), (16, 4), (10, 6), (18, 2)): s.art(f, x, y, ['o'], {'o': '#d8fff6'}, 'o')
    r.cube('body', 0, -1, 0, 9, 10, 21, torso); r.cube('body', 0, -1.6, 6.4, 10, 11, 8, lambda s: s.base(side, 'skin', shade=1.2, spread=.42).ragged(2)); r.cube('body', 0, 0, -7.4, 10, 9, 7, lambda s: s.base(F, 'skin', shade=1.2, spread=.42).art('back', 3, 2, ['llll', 'llll', '.ll.'], {'l': '#eef8f2'}))
    r.cube('body', 0, 8.4, -1, 8, 2, 14, lambda s: s.base(green, 'moss', shade=1).ragged(1).clear('bottom'))
    for x, z, c in ((-2, 3, '#ffd0e4'), (2, 0, '#ffffff'), (-1, -4, '#ffe08a'), (2.4, -6, '#ffd0e4'), (0, 5, '#b8e0ff')): flower(r, 'body', x, 10.2, z, c)
    r.part('wound', 'body', (4.9, 4, -2)); r.cube('wound', 0, -2, 0, 1, 4, 6, lambda s: s.base(D, 'skin').art('right', 0, 0, ['.r..r.', 'rRrrRr', '.rRRr.', '..rr..'], {'r': '#ff5a6a', 'R': '#ffc0b8'}, 'rR').clear('front', 'back', 'top', 'bottom').cut('right', ['_.__._', '......', '_...._', '__..__']))
    r.part('tail', 'body', (0, 7, -10.6), (.7, 0, 0)); r.cube('tail', 0, -5, 0, 4, 6, 2, lambda s: s.base('#eef8f2', 'fur', shade=1).ragged(2))
    r.part('neck', 'body', (0, 5, 9), (.62, 0, 0)); r.cube('neck', 0, 0, 0, 5, 13, 6, lambda s: s.base(F, 'skin', shade=-.4, spread=.42)); r.part('sway_front', 'neck', (0, 8, 3), (-.5, 0, 0)); r.cube('sway_front', 0, -9, 0, 5, 10, 2, lambda s: s.base('#eef8f2', 'fur', shade=1.4).ragged(5))
    r.part('head', 'neck', (0, 12, .4), (-.62, 0, 0))
    def skull(s): s.base(F, 'skin', shade=.7, spread=.42); s.art('right', 3, 1, ['.kk.', 'kbbk', '.kk.'], {'k': '#2a4450', 'b': '#b8fff4'}, 'b'); s.art('left', 1, 1, ['.kk.', 'kbbk', '.kk.'], {'k': '#2a4450', 'b': '#b8fff4'}, 'b'); s.art('front', 2, 0, ['ll', 'll', 'll'], {'l': '#eef8f2'})
    r.cube('head', 0, -1, 1.4, 6, 6, 8, skull); r.cube('head', 0, -1, 7.4, 4, 4, 5, lambda s: s.base('#c8e4de', 'fur', shade=.6).art('front', 0, 0, ['kkkk', '.kk.'], {'k': '#2a3a44'}))
    r.part('blink', 'head'); r.cube('blink', 0, 1.5, 1.4, 6, 3, 6, lambda s: s.base(F, 'fur').clear('front', 'back', 'top', 'bottom'), .06)
    r.part('jaw', 'head', (0, -.6, 5)); r.cube('jaw', 0, -1, 2, 3, 1, 5, lambda s: s.base('#8fb8b8', 'fur'))
    AN = ['#..........#..', '##...#....##..', '.##..##..##..#', '..##..#.##..##', '#..##.####.##.', '##..#####.##..', '.#######.##...', '...#####......', '....###.......', '.....##.......', '.....##.......']
    for e in (-1, 1):
        r.part('ear%d' % e, 'head', (3 * e, 4, -1), (0, -.3 * e, -1.05 * e)); r.cube('ear%d' % e, 0, 0, 0, 3, 6, 1, lambda s: s.base(F, 'fur').art('front', 1, 1, ['p', 'p', 'p', 'p'], {'p': '#d8a0a8'}).cut('front', ['_._']).cut('back', ['_._']))
        p = 'antler%d' % e; r.part(p, 'head', (1.6 * e, 5, -.4), (-.3, -.5 * e, -.28 * e))
        def ant(s, e=e):
            s.clear('side', 'top', 'bottom')
            for f, flip in (('front', e < 0), ('back', e > 0)):
                rows = [x[::-1] if flip else x for x in AN]
                s.art(f, 0, 0, rows, {'#': HORN})
                for y, row in enumerate(rows):
                    for x, c in enumerate(row):
                        if c == '#' and (y + 1 >= len(rows) or rows[y + 1][x] == '.'): s.art(f, x, y, ['d'], {'d': '#9a8658'})
                        elif c == '#' and (x * 5 + y * 3) % 7 == 0: s.art(f, x, y, ['m'], {'m': '#8fae52'})
        r.cube(p, (.5 if e > 0 else -.5), 0, 0, 14, 11, 1, ant)
        for i, (x, y) in enumerate(((-6, 9.6), (4.6, 9.4), (-1, 8), (6.4, 7.4), (-5.6, 5), (1.6, 6))):
            n = f'bloom{i}_{e}'; r.part(n, p, (x * e, y, 0)); r.cube(n, 0, -1, 0, 3, 3, 3, lambda s, i=i: s.base(('#ffb0dc', '#ffffff', '#ffe08a')[i % 3], 'skin').art('front', 1, 1, ['y'], EYE, 'y').art('back', 1, 1, ['y'], EYE, 'y'))
    for e, a in ((-1, 'r'), (1, 'l')):
        for z, b in ((7.4, 'f'), (-7.6, 'b')):
            n = f'hip_{a}{b}'; k = f'hoof_{a}{b}'; r.part(n, 'root', (3 * e, 15, z)); r.limb(n, k, 0, -15, 0, 3, 16, 3, lambda s: s.base(F, 'skin', shade=1, spread=.45).band(9, 11, '#eef8f2', 'fur').band(14, 16, '#34505a', 'metal'), 8)
            r.cube(n, 0, -4, 0 if b == 'f' else -.6, 4, 6, 5, lambda s: s.base(F, 'skin', shade=.7, spread=.42))
    if name != 'deer':                                               # білий олень: жодної зелені, лише рана й очі лишаються кольоровими
        for q in r.quads:
            if q[1] is None or 'wound' in q[0]: continue
            for k in ('side', 'top', 'bottom'):
                a = getattr(q[3], k); c = a[..., :3].astype(int); eye = q[3].glow[k][..., 3] > 0; v = c.max(-1); pale = (v - c.min(-1) > 14) & ~eye & (v > 60)
                g = np.clip(v[pale] * .75 + 62, 0, 250); a[pale, :3] = np.stack([g * .93, g * .965, np.minimum(255, g * 1.03)], -1).astype(np.uint8)
    r.save()

# ── Серце пущі ──────────────────────────────────────────────────────────

def oak():
    """Живе дерево: обличчя в корі, дві руки-гілки, вісім гілок крони, які горять кожна окремо."""
    r = Rig('oak', 256); W = '#6d5138'
    r.part('root'); r.part('trunk', 'root', (0, 0, 0))
    def low(s): s.base(W, 'bark', 'rings', 1.2, .8); s.patches('#6f8a36', 'moss', .24, ('side',), False)
    r.cube('trunk', 0, 0, 0, 16, 9, 14, low)
    for i in range(7):                                                                                       # корені
        a = i * .8976 + .3; n = 'rootlet%d' % i; r.part(n, 'root', (math.sin(a) * 7, 3, math.cos(a) * 6), (.42, a, 0)); r.cube(n, 0, -2, 4, 4, 4, 10, lambda s: s.base(W, 'bark', shade=.8, spread=.75)); r.part(n + 't', n, (0, 0, 8.6), (.2, .3 * (-1) ** i, 0)); r.cube(n + 't', 0, -1.6, 3, 3, 3, 7, lambda s: s.base('#5d4630', 'bark'))
    r.part('waist', 'trunk', (0, 8.4, 0))
    def face(s):
        s.base(W, 'bark', 'rings', 1, .8); s.patches('#6f8a36', 'moss', .16, ('side',), True)
        s.art('front', 1, 5, ['.kkkk..kkkk.', 'kkkkkkkkkkkk', 'kkkkk..kkkkk', '.kkk....kkk.'], {'k': '#1b120a'}); s.art('front', 2, 12, ['kkkkkkkkkk', 'kkkkkkkkkk', '.kkkkkkkk.', '..kkkkkk..'], {'k': '#1b120a'})
        s.art('front', 0, 3, ['l............l'], {'l': '#8a6b48'})
    r.cube('waist', 0, 0, 0, 14, 18, 12, face)
    for e in (-1, 1):
        r.part('eye%d' % e, 'waist', (3.4 * e, 10.4, 5.7)); r.cube('eye%d' % e, 0, -1.5, 0, 3, 3, 1, lambda s: s.base('#9dff5a', 'skin').art('front', 0, 0, ['ggg', 'gwg', 'ggg'], {'g': '#9dff5a', 'w': '#f4ffd0'}, 'gw').clear('back'))
        r.part('lid%d' % e, 'waist', (3.4 * e, 13.4, 6)); r.cube('lid%d' % e, 0, -1, 0, 5, 1, 2, lambda s: s.base('#4c3826', 'bark')); r.cube('lid%d' % e, 0, 0, .2, 6, 2, 3, lambda s: s.base('#7f9c3e', 'moss').ragged(1))
    r.cube('waist', 0, 6, 7, 3, 5, 4, lambda s: s.base('#7d6142', 'bark', 'rings', shade=1.2))
    r.part('jaw', 'waist', (0, 3.6, 4)); r.cube('jaw', 0, -3, 1.4, 11, 4, 4, lambda s: s.base('#5d4630', 'bark', shade=1.2)); r.part('sway_front', 'jaw', (0, -1.4, 3.6), (-.1, 0, 0)); r.cube('sway_front', 0, -8, 0, 9, 9, 1, lambda s: s.base('#7f9c3e', 'moss', shade=1.6).ragged(6).clear('right', 'left', 'top', 'bottom'))
    def knot(s): s.base('#8a6b48', 'rings', 'rings')
    r.cube('waist', 7, 3, -1, 2, 5, 5, knot); r.cube('waist', -6.8, 12, 1, 2, 4, 4, knot)
    r.part('top', 'waist', (0, 17, 0)); r.cube('top', 0, 0, 0, 12, 7, 10, lambda s: s.base(W, 'bark', 'rings', .6, .8))
    GREENS = ('#6f9a35', '#7fae40', '#5f8a30', '#8abb4c')
    def clump(c, bloom):
        def f(s):
            s.base(c, 'moss', shade=1.5, spread=.85); s.patches('#4c7026', 'moss', .22, ('side',)); s.ragged(2)
            if bloom: s.specks(6, '#f39ac6', ('side',), 2); s.specks(5, '#ffd0e4', ('top',), 2)
        return f
    # гілка: кут, нахил, довжина; листя в трьох грудках
    for i in range(8):
        a = i * .7854 + .2; hi = i % 2; n = 'bough%d' % i; r.part(n, 'top', (math.sin(a) * 3.4, 4 + hi * 2, math.cos(a) * 3), (1.05 - .5 * hi, a, 0))
        r.cube(n, 0, 0, 0, 4, 12, 4, lambda s: s.base(W, 'bark', shade=.6, spread=.75)); r.part('leaf%d' % i, n, (0, 11, 0), (-.95 + .5 * hi, 0, 0)); c = GREENS[i % 4]; b = i % 3 != 1
        r.cube('leaf%d' % i, 0, -4, 0, 14, 9, 13, clump(c, b)); r.cube('leaf%d' % i, 0, 5, -1, 9, 4, 9, clump(GREENS[(i + 1) % 4], b)); r.cube('leaf%d' % i, 5, -6, 3, 7, 6, 7, clump(GREENS[(i + 2) % 4], False))
        r.part('sway_vine%d' % i, 'leaf%d' % i, (-4, -3.6, 4), (0, .4 * i, 0)); r.cube('sway_vine%d' % i, 0, -10, 0, 4, 10, 1, lambda s: s.base('#5f8a30', 'moss', shade=.8).ragged(7).specks(3, '#f39ac6').clear('right', 'left', 'top', 'bottom'))
        # та сама гілка обвуглена: видно, коли листя згоріло
        def coal(s): s.base('#2a2422', 'bark', shade=.6); s.specks(5, '#ff7a1a', ('side',), 1); [s.art(f, 1, y, ['r', '.', 'y'], {'r': '#ff5a1a', 'y': '#ffb03a'}, 'ry') for f, y in (('front', 2), ('back', 6), ('right', 4))]
        k = 'char%d' % i; r.part(k, 'top', (math.sin(a) * 3.4, 4 + hi * 2, math.cos(a) * 3), (1.05 - .5 * hi, a, 0)); r.cube(k, 0, 0, 0, 4, 10, 4, coal)
        r.part(k + 'a', k, (1, 8, 0), (.2, 0, -.7)); r.cube(k + 'a', 0, 0, 0, 2, 9, 2, coal); r.part(k + 'b', k, (-1, 9, 0), (-.5, 0, .5)); r.cube(k + 'b', 0, 0, 0, 2, 7, 2, coal)
    # зарубки від сокир: дедалі глибші
    for i, (e, y) in enumerate(((1, 3), (-1, 5), (1, -5))):
        n = 'notch%d' % i; r.part(n, 'waist', (7.1 * e, y, 1)); r.cube(n, 0, -3, 0, 1, 6, 9, lambda s, e=e: s.base('#d8b27a', 'rings', spread=.5).art('left' if e > 0 else 'right', 0, 0, ['kkkddkkkk', 'dd.....dd', '.........', '..dkkkd..', 'dd.....dd', 'kkkddkkkk'], {'k': '#4a3420', 'd': '#a8824e'}), .1)
    r.part('leafcap', 'top', (0, 12, 0)); r.cube('leafcap', 0, 0, 0, 16, 8, 16, clump('#8abb4c', True)); r.cube('leafcap', 0, 8, 0, 9, 4, 9, clump('#7fae40', True))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'waist', (7 * e, 13, 0)); r.cube('arm_' + n, 1 * e, -14, 0, 5, 16, 5, lambda s: s.base(W, 'bark', shade=.8, spread=.78)); r.part('fore_' + n, 'arm_' + n, (1 * e, -13, 0)); r.cube('fore_' + n, 0, -13, 0, 6, 14, 6, low); r.cube('fore_' + n, 0, -6, 0, 7, 4, 7, lambda s: s.base('#7f9c3e', 'moss').ragged(2), .1)
        for i, (x, z) in enumerate(((-2, 2), (0, 2.6), (2, 2), (0, -2.4))): f = f'twig_{n}{i}'; r.part(f, 'fore_' + n, (x, -12.6, z), (-.25 if z > 0 else .4, 0, .12 * x)); r.cube(f, 0, -7, 0, 2, 8, 2, lambda s: s.base('#7a6044', 'bark', shade=1.4))
        r.cube('arm_' + n, 1 * e, 1, 0, 8, 4, 8, clump('#6f9a35', e > 0))
    r.save()

# ── напасники ───────────────────────────────────────────────────────────

def cutter():
    """Лісоруб: картата сорочка, борода, сокира на довгому держаку."""
    r = Rig('cutter'); human(r); RED = '#a5342a'
    def head(s): s.base('#d09a78', 'skin'); s.art('front', 0, 2, ['bbb..bbb', '.wk..kw.', '...ss...', 'dd.ss.dd'], {'b': '#5a2a1a', 'w': '#f0e8dc', 'k': '#2a3a2a', 's': '#b87a5c', 'd': '#c2745c'}); s.band(5, 8, '#7a3a20', 'fur', ['front', 'right', 'left']); s.art('front', 2, 5, ['....', '.kk.'], {'k': '#3a1a10'})
    r.cube('head', 0, 0, 0, 8, 8, 8, head); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 1, 1, lambda s: s.base('#d09a78', 'skin').clear('top', 'bottom', 'back'))
    r.part('sway_front', 'head', (0, 2, 3.8), (-.1, 0, 0)); r.cube('sway_front', 0, -6, .4, 8, 7, 2, lambda s: s.base('#7a3a20', 'fur', shade=1.6).ragged(4))
    r.part('hat', 'head', (0, 5.6, 0)); r.cube('hat', 0, 0, 0, 8, 4, 8, lambda s: s.base('#4a3a2e', 'leather'), .6); r.cube('hat', 0, 0, 0, 8, 2, 8, lambda s: s.base('#b8a080', 'fur', shade=.8).clear('top', 'bottom'), 1)
    for e in (-1, 1): r.part('ear%d' % e, 'hat', (4.8 * e, .6, 0)); r.cube('ear%d' % e, .2 * e, -4, 0, 1, 5, 4, lambda s: s.base('#b8a080', 'fur').ragged(1))
    def plaid(s):
        s.base(RED, 'cloth', shade=.9)
        for x in range(1, s.W, 4): s.side[:, x, :3] = (s.side[:, x, :3] * .5).astype('uint8')
        for y in range(1, s.h, 4): s.side[y, :, :3] = (s.side[y, :, :3] * .5).astype('uint8')
    def body(s): plaid(s); [s.art(f, x, 0, ['l'] * 9, {'l': '#5a3d26'}) for f in ('front', 'back') for x in (1, s.w - 2)]; s.band(9, 11, '#5a3d26', 'leather'); s.art('front', 3, 9, ['gg', 'gg'], {'g': GOLD}); s.band(11, 12, '#3a4a66', 'cloth')
    r.cube('body', 0, 0, 0, 8, 12, 4, body); r.part('sway_sack', 'body', (-3.4, 1, -2.6)); r.cube('sway_sack', 0, -4, 0, 4, 5, 2, lambda s: s.base('#6b4a2a', 'leather').band(0, 2, '#54341f', 'leather'))
    r.part('sway_l', 'body', (4.2, .6, 0)); r.cube('sway_l', 0, -4, 0, 1, 5, 3, lambda s: s.base('#7d828e', 'metal').band(0, 2, '#4a2f1e', 'plank'))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 4, 12, 4, lambda s: (plaid(s), s.band(6, 7, '#7a241c', 'cloth'), s.band(7, 10, '#d09a78', 'skin'), s.band(9, 12, '#6b4a2a', 'leather')), 6, mirror=e > 0)
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 4, 12, 4, lambda s: s.base('#3a4a66', 'cloth').specks(3, '#5a6a86').band(7, 12, '#4a3020', 'leather'), 6); r.cube('shin' + n[3:], 0, -6, 2.6, 4, 2, 2, lambda s: s.base('#4a3020', 'leather'))
    r.sprite('fore_r', ['..............ww', '...........iiiiw', '..........iiiiiw', '.........bbiiiww', '........bb.iiw..', '.......bb...w...', '......bb........', '.....bb.........', '....bb..........', '...bb...........', '..bb............', '.bb.............', 'bb..............'], {'i': '#7d828e', 'w': '#dfe5ee', 'b': '#7a5230'}, (0, -8, -3), (.4, 0, 0), name='axe')
    r.save()

def ember():
    """Палій: закопчена хламида, маска-решітка, на спині жаровня, у руці горщик із жаром."""
    r = Rig('ember'); human(r, wide=7, arm=3); C = '#3a3036'
    FIRE = {'r': '#ff5a1a', 'y': '#ffd84a', 'k': '#140c0c', 'i': '#8a6a50'}
    def head(s): s.base('#6b5a50', 'leather', shade=.6); s.art('front', 0, 1, ['iiiiiiii', 'ikkiikki', 'iyyiiyyi', 'ikkiikki', 'iikrrkii', 'i.krrk.i', '.iiiiii.'], FIRE, 'yr')
    r.cube('head', 0, 0, 0, 8, 8, 7, head); r.part('blink', 'head'); r.cube('head', 0, 1, 4, 4, 3, 2, lambda s: s.base('#8a6a50', 'metal').art('front', 0, 0, ['krrk', 'krrk', '.kk.'], FIRE, 'r'))
    def hood(s):
        s.base(C, 'cloth', shade=1.2); s.bottom[...] = 0; a = s.face('front'); a[2:, 1:-1] = 0; s.specks(6, '#ff7a2a', ('side',))
    r.cube('head', 0, -.6, -.2, 9, 9, 8, hood, .4); r.part('sway_hoodtip', 'head', (0, 7, -4), (.7, 0, 0)); r.cube('sway_hoodtip', 0, -8, -.6, 5, 9, 2, lambda s: s.base(C, 'cloth', shade=1.4).ragged(4))
    def robe(s): s.base(C, 'cloth', shade=1); s.band(8, 10, '#6b4a2a', 'leather'); s.art('front', 1, 0, ['l....', '.l...', '..l..', '...l.', '....l'], {'l': '#6b4a2a'}); s.art('front', 2, 8, ['yy', 'yy'], {'y': '#c9973a'}); s.specks(8, '#ff7a2a')
    r.cube('body', 0, 0, 0, 7, 12, 4, robe)
    for n, at, w, d in (('sway_back', (0, 1.4, -2.2), 8, 1), ('sway_front', (0, 1.4, 2.3), 6, 1), ('sway_r', (-3.6, 1.4, 0), 1, 5), ('sway_l', (3.6, 1.4, 0), 1, 5)): r.part(n, 'body', at); r.cube(n, 0, -9, 0, w, 10, d, lambda s: s.base(C, 'cloth', shade=1.4).ragged(5).specks(4, '#ff7a2a'))
    def oven(s): s.base('#4a4d55', 'metal', shade=.5); [s.art(f, 1, 3, ['ryyr'[:s.w - 2], 'yrry'[:s.w - 2]] if f != 'back' else ['ryrryr', 'yyryyr'], FIRE, 'ry') for f in ('back', 'right', 'left')]; [s.art(f, 0, 6, ['b' * s.w], {'b': '#2b2d34'}) for f in ('back', 'right', 'left')]; s.top[1:-1, 1:-1] = (*rgb('#ff8a2a'), 255); s.glow['top'][1:-1, 1:-1] = (*rgb('#ff8a2a'), 255)
    r.part('sway_sack', 'body', (0, 10, -2.4)); r.cube('sway_sack', 0, -9, -3, 8, 9, 6, oven); r.part('fume', 'sway_sack', (0, 0, -3))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 3, 12, 3, lambda s: s.base(C, 'cloth').band(5, 6, '#c9973a', 'metal').band(6, 12, '#4a3630', 'leather'), 6)
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 3, 12, 3, lambda s: s.base('#2e262a', 'cloth').band(6, 12, '#54402e', 'leather').specks(3, '#8a6a50'), 6)
    r.part('pot', 'fore_r', (0, -6.4, 1.4)); r.cube('pot', 0, -3, 0, 5, 4, 5, lambda s: [s.base('#8a4a2e', 'skin', shade=.8), s.art('front', 1, 1, ['k.k', '.k.'], {'k': '#4a2214'})]); r.cube('pot', 0, 1, 0, 3, 2, 3, lambda s: s.base('#ff8a2a', 'skin').art('front', 0, 0, ['yry', 'ryr'], FIRE, 'ry').art('back', 0, 0, ['yry', 'ryr'], FIRE, 'ry').art('right', 0, 0, ['yry', 'ryr'], FIRE, 'ry').art('left', 0, 0, ['yry', 'ryr'], FIRE, 'ry'))
    r.save()

def chief():
    """Жаровик, ватажок паліїв: коваль у горні замість обладунку, замість лівої руки — вогнемет-міх."""
    r = Rig('chief', 256); human(r, 12, 8, 6, 14); I, D = '#5a5e68', '#2b2d34'; FIRE = {'r': '#ff5a1a', 'y': '#ffd84a', 'k': '#140c0c', 'w': '#b9bfca', 'd': D}
    r.parts[2]['at'] = [0, 15, 1]; r.parts[3]['at'] = [-10, 12, 0]; r.parts[4]['at'] = [10, 12, 0]; r.parts[5]['at'] = [-3.6, 12, 0]; r.parts[6]['at'] = [3.6, 12, 0]
    def mask(s): s.base(I, 'metal', shade=.8); s.art('front', 0, 1, ['wwwwwwww', 'dkkddkkd', 'dyykkyyd', 'dkkddkkd', 'wdkrkrdw'.replace('kr', 'kr'), '.dkyyyd.', '.drkrkd.', '..dddd..'], FIRE, 'yr'); s.art('right', 2, 3, ['w', 'w'], FIRE); s.art('left', 5, 3, ['w', 'w'], FIRE)
    r.cube('head', 0, 0, 0, 8, 9, 8, mask); r.part('blink', 'head'); r.cube('head', 0, 8, -.6, 9, 3, 8, lambda s: s.base('#8a2a1a', 'fur', shade=1).ragged(1))
    for e in (-1, 1): r.part('ear%d' % e, 'head', (4.4 * e, 6, 0), (0, 0, -.7 * e)); r.cube('ear%d' % e, 0, 0, 0, 2, 6, 2, lambda s: s.base('#d2c6ae', 'bone', shade=1.4)); r.cube('ear%d' % e, .8 * e, 5, 0, 1, 4, 1, lambda s: s.base('#efe6d2', 'bone'))
    def belly(s):
        s.base(I, 'metal', shade=.8); s.art('front', 3, 4, ['dddddddd', 'dkyryrkd', 'dyrkkryd', 'drykkyrd', 'dkryyrkd', 'dkkrrkkd', 'dddddddd'], FIRE, 'ry')
        for f in ('front', 'back', 'right', 'left'): [s.art(f, x, y, ['w'], FIRE) for x in (1, s.face(f).shape[1] - 2) for y in (1, 13)]
        s.band(13, 15, '#4a2f1e', 'leather')
    r.cube('body', 0, 0, 0, 14, 15, 9, belly); r.cube('body', 0, 12, -.4, 17, 4, 11, lambda s: s.base('#54402e', 'fur', shade=1.4).ragged(2))
    for x, h in ((-4, 9), (4, 12)): r.cube('body', x, 11, -6, 4, h, 4, lambda s: [s.base(D, 'metal', shade=.8), s.band(1, 2, '#c9973a', 'metal')]); r.cube('body', x, 11 + h, -6, 3, 1, 3, lambda s: s.base('#ff8a2a', 'skin').art('front', 0, 0, ['yry'], FIRE, 'ry'))
    r.part('sway_front', 'body', (0, .6, 4.8), (-.04, 0, 0)); r.cube('sway_front', 0, -9, 0, 9, 10, 1, lambda s: s.base('#6b4a2a', 'leather', shade=1.4).ragged(3).specks(5, '#ff7a2a')); r.part('sway_back', 'body', (0, .6, -4.8)); r.cube('sway_back', 0, -9, 0, 10, 10, 1, lambda s: s.base('#54402e', 'leather', shade=1.4).ragged(3))
    r.limb('arm_r', 'fore_r', 0, -10, 0, 6, 13, 6, lambda s: s.base('#b8735a', 'skin').band(0, 4, I, 'metal').band(8, 13, '#4a2f1e', 'leather'), 6); r.cube('arm_r', -.6, 1, 0, 8, 4, 8, lambda s: s.base(I, 'metal', shade=.8).art('front', 1, 1, ['w....w'], FIRE)); [r.cube('arm_r', -1.4 + z, 5, z * 2 - 1, 2, 3, 2, lambda s: s.base('#d2c6ae', 'bone', shade=1.4)) for z in (-1, 1)]
    r.limb('arm_l', 'fore_l', 0, -10, 0, 6, 13, 6, lambda s: s.base('#b8735a', 'skin').band(0, 4, I, 'metal').band(7, 13, D, 'metal'), 6); r.cube('arm_l', .6, 1, 0, 8, 4, 8, lambda s: s.base(I, 'metal', shade=.8).art('front', 1, 1, ['w....w'], FIRE)); r.cube('fore_l', 0, -11, 0, 8, 7, 8, lambda s: [s.base(D, 'metal'), s.band(1, 2, '#c9973a', 'metal'), s.bottom.__setitem__((slice(1, -1), slice(1, -1)), (*rgb('#ff8a2a'), 255)), s.glow['bottom'].__setitem__((slice(1, -1), slice(1, -1)), (*rgb('#ff8a2a'), 255))], .2)
    r.sprite('fore_r', ['.........ddddd', '........dddwdd', '........ddwwdd', '.......bdddddd', '......bb.dddd.', '.....bb.......', '....bb........', '...bb.........', '..bb..........', '.bb...........', 'bb............'], {'d': '#4a4d55', 'w': '#8f95a2', 'b': '#7a5230'}, (0, -9, -4), (.4, 0, 0), k=1.3, name='axe')
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 6, 12, 6, lambda s: s.base('#3a3236', 'cloth').band(6, 12, I, 'metal').specks(2, '#b9bfca'), 6); r.cube('shin' + n[3:], 0, -6, 3, 6, 2, 3, lambda s: s.base(D, 'metal'))
    r.save()

# ── паросток і те, що вабить оленя ─────────────────────────────────────

def sprout():
    """Паросток пущі: личко в бруньці, п'ять пелюсток, два листки замість рук."""
    r = Rig('sprout', 64); G = '#8fd45a'
    r.part('root'); r.part('stem', 'root', (0, 0, 0)); r.cube('stem', 0, 0, 0, 2, 10, 2, lambda s: s.base('#5f9a3e', 'skin', shade=1.2)); r.part('stem2', 'stem', (0, 9.6, 0)); r.cube('stem2', 0, 0, 0, 2, 9, 2, lambda s: s.base('#6aa84a', 'skin'))
    for e, y, n in ((-1, 3, 'stem2'), (1, 6, 'stem')):
        p = 'palm%d' % e; r.part(p, n, (1 * e, y, 0), (0, 0, -.5 * e)); r.cube(p, 4 * e, -.5, 0, 8, 1, 5, lambda s, e=e: s.base('#7cc84a', 'skin', shade=.6).art('top', 0, 2, ['llllllll'], {'l': '#b4ec7a'}))
    r.part('head', 'stem2', (0, 8.6, 0)); 
    def head(s): s.base(G, 'skin', shade=1, spread=.4); s.art('front', 0, 1, ['........', '.kk..kk.', '.kw..kw.', 'p......p', '...kk...'], {'k': '#1d2a12', 'w': '#f4ffe0', 'p': '#f39ab0'}); s.band(7, 8, '#5f9a3e', 'moss')
    r.cube('head', 0, 0, 0, 8, 8, 8, head); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 3, 1, lambda s: s.base(G, 'skin', spread=.4).art('front', 1, 1, ['kk..kk'], {'k': '#1d2a12'}).clear('top', 'bottom', 'back'))
    r.part('sway_leaf', 'head', (0, 8, 0)); r.cube('sway_leaf', 0, 0, 0, 1, 5, 1, lambda s: s.base('#6aa84a', 'skin')); r.cube('sway_leaf', 0, 5, 0, 3, 3, 3, lambda s: s.base('#ffd84a', 'skin').art('front', 0, 0, ['yyy', 'yyy', 'yyy'], {'y': '#ffe08a'}, 'y'))
    for i in range(5):
        a = i * 1.2566 + .628; n = 'petal%d' % i; r.part(n, 'head', (math.sin(a) * 3.4, 6.4, math.cos(a) * 3.4), (.9, a, 0))
        def pet(s, i=i): s.base(('#f3a4cc', '#ea8cbc')[i % 2], 'skin', shade=1.6); [s.art(f, 2, 0, ['ww', 'ww', 'ww', 'w.'], {'w': '#ffdcee'}) for f in ('front', 'back')]; [s.cut(f, ['__..__', '_....._'[:6]]) for f in ('front', 'back')]
        r.cube(n, 0, 0, 0, 6, 9, 1, pet)
    r.save()

def lure():
    """Квітка, що світиться вночі: олень не може пройти повз."""
    r = Rig('lure', 64)
    r.part('root'); r.part('stem', 'root'); r.cube('stem', 0, 0, 0, 1, 8, 1, lambda s: s.base('#4f8a4a', 'skin')); r.part('bud', 'stem', (0, 8, 0), (.25, 0, 0)); r.cube('bud', 0, 0, 0, 3, 3, 3, lambda s: s.base('#ffe9a0', 'skin').art('front', 0, 0, ['yyy', 'yyy', 'yyy'], {'y': '#ffe08a'}, 'y').art('top', 0, 0, ['yyy', 'yyy', 'yyy'], {'y': '#ffe08a'}, 'y'))
    for i in range(6):
        a = i * 1.0472; n = 'petal%d' % i; r.part(n, 'bud', (math.sin(a) * 1.2, .6, math.cos(a) * 1.2), (1.0, a, 0)); r.cube(n, 0, 0, 0, 3, 6, 1, lambda s, i=i: [s.base(('#8fb8ff', '#a8a0ff')[i % 2], 'skin', shade=1.2)] + [s.art(f, 0, 0, ['_l_', '.l.', '.l.', '.l.'], {'l': '#e4ecff'}, 'l') for f in ('front', 'back')])
    for i, a in enumerate((.4, 2.6, 4.4)): n = 'blade%d' % i; r.part(n, 'root', (math.sin(a), 0, math.cos(a)), (.6, a, 0)); r.cube(n, 0, 0, 0, 2, 6, 1, lambda s: s.base('#5fa052', 'skin', shade=1.4))
    r.save()

def spike():
    """Корінь, що вистромлюється із землі: чотири суглоби, на кінці кіготь."""
    r = Rig('spike', 64); r.part('root'); up = 'root'; y = 0
    for i, (w, h) in enumerate(((5, 9), (4, 9), (3, 8), (2, 8))):
        n = 's%d' % i; r.part(n, up, (0, y, 0)); up = n; y = h - .6
        def bark(s, i=i): s.base(('#5d4630', '#6d5138', '#7a6044', '#8a7050')[i], 'bark', shade=.8, spread=.75); [s.patches('#6f8a36', 'moss', .3, ('side',), True) for _ in (0,) if i < 2]
        r.cube(n, 0, 0, 0, w, h, w, bark)
        if i in (1, 2): r.part(n + 't', n, (w / 2, 4, 0), (0, 0, -1.0)); r.cube(n + 't', 0, 0, 0, 1, 5, 1, lambda s: s.base('#8a7050', 'bark'))
    r.save()

def pot():
    r = Rig('pot', 32); r.part('root'); r.cube('root', 0, -2.5, 0, 5, 5, 5, lambda s: [s.base('#8a4a2e', 'skin', shade=.8), s.art('front', 1, 1, ['k.k', '.k.'], {'k': '#4a2214'})]); r.cube('root', 0, 2.5, 0, 3, 1, 3, lambda s: s.base('#6a3622', 'skin').art('top', 0, 0, ['ooo', 'oyo', 'ooo'], {'o': '#ff8a1a', 'y': '#ffd23a'}, 'oy'))
    r.save()

def flame():
    """Полум'я: чотири кадри, у кожному три язики навхрест."""
    r = Rig('flame', 256); r.part('root'); W, H = 14, 18
    for k in range(4):
        r.part('f%d' % k, 'root')
        for j in range(3):
            hs = [max(0, (H - 1) * (1 - abs(x - 6.5) / 7.6) ** .55 * (.62 + .38 * math.sin(x * 1.7 + k * 1.9 + j * 2.3) ** 2)) for x in range(W)]
            rows = []
            for y in range(H):
                up = H - 1 - y; row = ''
                for x in range(W):
                    q = up / hs[x] if hs[x] > 1 else 2; side = abs(x - 6.5) / 7
                    row += '_' if q > 1 else 'r' if q > .8 or side > .86 else 'o' if q > .52 or side > .62 else 'y' if q > .22 or side > .34 else 'w'
                rows.append(row)
            n = 'f%dp%d' % (k, j); r.part(n, 'f%d' % k, (0, 0, 0), (0, j * 1.0472, 0))
            def tongue(s, rows=rows): s.base('#ff8a1a', 'plain', spread=.05); [s.art(g, 0, 0, rows if g == 'front' else [q[::-1] for q in rows], {'r': '#e0401a', 'o': '#ff8a1a', 'y': '#ffd23a', 'w': '#fff4b0'}, 'royw') for g in ('front', 'back')]; [s.cut(g, rows if g == 'front' else [q[::-1] for q in rows]) for g in ('front', 'back')]; s.clear('top', 'bottom', 'right', 'left')
            r.cube(n, 0, 0, 0, W, H, 1, tongue)
    r.save()

def butterfly():
    r = Rig('butterfly', 32)
    r.part('root'); r.part('body', 'root'); r.cube('body', 0, -.5, 0, 1, 1, 5, lambda s: s.base('#3a2a3a', 'fur'))
    for e, n in ((-1, 'r'), (1, 'l')):
        def web(s, e=e):
            rows = ['.ooob.', 'oyoooo', 'ooobo.', 'oboo..', '.oo...']
            s.base('#ffa83a', 'plain', spread=.2)
            for f in ('top',): s.art(f, 0, 0, [q if e > 0 else q[::-1] for q in rows], {'o': '#ffb04a', 'b': '#3a2030', 'y': '#fff0b0'}, 'oy')
            s.clear('front', 'back', 'right', 'left', 'bottom')
        r.part('wing_' + n, 'body', (.4 * e, .5, 0)); r.cube('wing_' + n, 3 * e, 0, 0, 6, 1, 5, web)
    r.save()

fairy(); forester(); windmaid(); deer(); deer('whitedeer', '#e6eaf2', '#b4bccc', '#cfe0f4', '#f6f8fc', '#ffffff'); oak(); cutter(); ember(); chief(); sprout(); lure(); butterfly(); flame(); spike(); pot()
