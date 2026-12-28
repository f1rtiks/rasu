"""Люди квестів: мисливець Вовкулаки, бандит Паровика."""
SKIN = '#c58f6e'

def eyes(iris): return {'w': '#e9e4dc', 'i': iris, 'b': '#2c1d17', 'd': '#8f5b43', 'l': '#dba483', 's': '#a8714f', 'm': '#6e3b30', 'k': '#17100f'}

def limb_boot(color, cuff, sole='#1b1412'):
    def f(s): s.base(color, 'leather'); s.band(0, 1, cuff, 'leather'); s.band(s.h - 1, s.h, sole, 'leather', shade=.2)
    return f

# ── мисливець ───────────────────────────────────────────────────────────
def hunter():
    r = Rig('hunter'); coat, dark, fur, iron = '#4a4a3c', '#34302a', '#7d7f86', '#8e949c'
    r.part('root'); r.part('body', 'root', (0, 12, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-6, 10, 0)); r.part('arm_l', 'body', (6, 10, 0)); r.part('leg_r', 'root', (-2, 12, 0)); r.part('leg_l', 'root', (2, 12, 0))
    def head(s):
        s.base(SKIN, 'skin'); P = eyes('#7fa6c9')
        s.art('front', 0, 0, ['........', '........', '.bb..bb.', '.wi..iw.', '.d.ll.d.', '...ls...', '........', '........'], P)
        s.band(6, 8, '#5b5a58', 'fur', ['front', 'right', 'left']); s.art('front', 0, 5, ['h......h', 'hhhhhhhh', 'h.mmmm.h', 'jhhhhhhj'], {'h': '#6a6967', 'j': '#4b4a49', 'm': '#6e3b30'})
        s.art('front', 5, 1, ['.r', 'r.', '..', 'r.', 'r.'], {'r': '#9b4a3c'})                                   # шрам через око
        s.band(0, 5, '#4a4643', 'fur', ['back']); s.band(0, 4, '#4a4643', 'fur', ['right', 'left'], ('bottom', 2))
    r.cube('head', 0, 0, 0, 8, 8, 8, head)
    r.part('blink', 'head'); r.cube('blink', 0, 4, 3.58, 6, 1, 1, lambda s: s.base('#a8714f', 'skin').cut('front', ['..__..']).clear('top', 'bottom', 'back'))
    r.cube('head', 0, -2, 3.2, 6, 3, 2, lambda s: s.base('#6a6967', 'fur').ragged(2))                                      # борода
    r.cube('head', 0, 2, 4.5, 2, 3, 1, lambda s: s.base(SKIN, 'skin'))
    r.part('hat', 'head', (0, 6.6, 0), (-.08, 0, .05))
    def brim(s):
        s.base('#3a322b', 'leather'); n = s.w
        for f in ('top', 'bottom'):
            a = s.face(f)
            for y in range(n):
                for x in range(n):
                    if (x in (0, n - 1)) + (y in (0, n - 1)) > 1 or (x, y) in ((n - 2, 0), (0, 1), (4, n - 1), (5, n - 1)): a[y, x] = 0
                    elif x in (0, n - 1) or y in (0, n - 1): a[y, x, :3] = (a[y, x, :3] * .7).astype('uint8')
    r.cube('hat', 0, 0, 0, 16, 1, 16, brim)
    def crown(s): s.base('#443a31', 'leather'); s.band(3, 5, '#6d2a22', 'cloth'); s.art('front', 3, 3, ['ss', 'sd'], {'s': '#c9ced6', 'd': '#7f858f'})
    r.cube('hat', 0, 1, 0, 9, 5, 9, crown); r.cube('hat', 0, 6, 0, 7, 1, 8, lambda s: s.base('#443a31', 'leather'))
    def feather(s): s.clear('side', 'top', 'bottom'); s.art('right', 0, 0, ['...gw', '..gww', '.gwwg', '.gwg.', 'gwwg.', 'gwg..', 'gg...', 'd....'], {'g': '#8d939c', 'w': '#cfd4da', 'd': '#5b4636'}); s.art('left', 0, 0, ['wg...', 'wwg..', 'gwwg.', '.gwg.', '.gwwg', '..gwg', '...gg', '....d'], {'g': '#8d939c', 'w': '#cfd4da', 'd': '#5b4636'})
    r.part('feather', 'hat', (4.8, 2, 0), (-.5, 0, -.2)); r.cube('feather', 0, 0, -2, 0.02 and 1, 8, 5, feather)
    def body(s):
        s.base('#6b5a48', 'cloth'); s.band(10, 12, dark, 'leather'); s.art('front', 2, 0, ['.nn.', 'lnnl', '.ln.'], {'n': '#b98462', 'l': '#574736'})
        s.art('front', 0, 10, ['...ggg..', '...gdg..'], {'g': '#b8bcc4', 'd': '#3a3a40'})
    r.cube('body', 0, 0, 0, 8, 12, 4, body)
    def jacket(s):
        s.base(coat, 'cloth'); s.cut('front', ['..____..'] * 5 + ['...___..'] * 4 + ['...__...'] * 3); s.top[...] = 0; s.bottom[...] = 0
        for y in range(12): s.art('front', 1 if y < 5 else 2, y, ['e'], {'e': '#2c2c25'}); s.art('front', 6 if y < 5 else 6 if y < 9 else 5, y, ['e'], {'e': '#2c2c25'})
        s.art('back', 3, 0, ['a', 'a', 'a', 'a', 'a', 'a', 'a', 'a', 'a', 'a', 'a', 'a'], {'a': '#37372e'})
        for k, (x, y) in enumerate(((0, 9), (1, 8), (2, 7), (3, 6), (4, 5), (5, 4), (6, 3), (7, 2))):                    # ремінь зі срібними болтами
            s.art('front', x, y, ['t', 'u'], {'t': '#6e4a2c', 'u': '#523520'})
            if k % 2: s.art('front', x, y - 1, ['v', 'w'], {'v': '#e6ebf2', 'w': '#a7aeb9'})
            s.art('back', 7 - x, y, ['t', 'u'], {'t': '#6e4a2c', 'u': '#523520'})
    r.cube('body', 0, 0, 0, 8, 12, 4, jacket, .5)
    def tail(s): s.base(coat, 'cloth', shade=1.3); s.band(8, 9, '#38382e', 'cloth'); s.ragged(2)
    r.part('sway_back', 'body', (0, 1, -2.4), (.08, 0, 0)); r.cube('sway_back', 0, -9, 0, 9, 9, 1, tail)
    for e, n in ((-1, 'r'), (1, 'l')): r.part('sway_' + n, 'body', (3.6 * e, 1, .3), (0, 0, .06 * e)); r.cube('sway_' + n, 0, -8, 0, 2, 8, 5, tail)
    def pelt(s): s.base(fur, 'fur', spread=.8); s.band(0, 2, '#a9acb3', 'fur', None, ('bottom', 2)); s.ragged(3)
    r.cube('body', 0, 8, -.4, 14, 5, 7, pelt)
    def snout(s): s.base('#8b8e96', 'fur', spread=.8); s.art('front', 0, 0, ['.....', 'k...k', '.....', '.www.'], {'k': '#121014', 'w': '#d8dbe0'})
    r.part('wolf', 'body', (6.4, 11.4, 1.6), (.35, .5, -.12)); r.cube('wolf', 0, 0, 0, 5, 4, 5, snout)
    r.cube('wolf', 0, 0, 3.5, 3, 2, 3, lambda s: s.base('#a9acb3', 'fur').art('front', 0, 0, ['.k.', 'w.w'], {'k': '#121014', 'w': '#f0ece0'}).art('right', 0, 1, ['w.w'], {'w': '#f0ece0'}))
    for e in (-1, 1): r.cube('wolf', 1.5 * e, 4, -1, 1, 2, 2, lambda s: s.base('#6d7078', 'fur'))
    def arm(s): s.base(coat, 'cloth'); s.band(7, 8, '#6e4a2c', 'leather'); s.band(8, 12, '#4c3626', 'leather'); s.art('front', 1, 9, ['s.', '.s'], {'s': '#6e4a2c'}); s.art('right', 0, 3, ['pp', 'qp'], {'p': '#6a6652', 'q': '#3a382e'})
    r.limb('arm_r', 'fore_r', 0, -10, 0, 4, 12, 4, arm, 6); r.limb('arm_l', 'fore_l', 0, -10, 0, 4, 12, 4, arm, 6, mirror=True)
    def leg(s): s.base('#4b3d33', 'cloth'); s.art('front', 1, 3, ['pp.', 'pqp', '.pp'], {'p': '#635244', 'q': '#3a2e26'})
    for e, n in ((-1, 'leg_r'), (1, 'leg_l')):
        k = 'shin' + n[3:]; r.limb(n, k, 0, -12, 0, 4, 12, 4, leg, 6)
        def boot(s): s.base('#3d2c20', 'leather'); s.band(0, 1, '#7d7f86', 'fur'); s.band(5, 6, '#15100e', 'leather'); s.art('front', 0, 2, ['.tt.', '....', '.tt.'], {'t': '#6e4a2c'})
        r.cube(k, 0, -6, 0, 4, 6, 4, boot, .35)
    r.cube('leg_r', -2.6, -5, 0, 2, 5, 3, lambda s: s.base('#5a3f2a', 'leather').art('right', 0, 0, ['ggg', '.d.'], {'g': '#6e4a2c', 'd': '#b8bcc4'}))      # піхви ножа
    r.part('lamp', 'body', (4.8, 0, 2.4))
    def lamp(s): s.base('#4a4d55', 'metal'); [s.art(f, 0, 1, ['.o.', 'oyo', '.o.'], {'o': '#ff9d3a', 'y': '#fff0a8'}, 'oy') for f in ('front', 'right', 'back', 'left')]
    r.cube('lamp', 0, -6, 0, 3, 5, 3, lamp); r.cube('lamp', 0, -1, 0, 1, 1, 1, lambda s: s.base('#4a4d55', 'metal'))
    r.part('bow', 'fore_r', (0, -5, 1.5))                                                                                  # арбалет уздовж руки
    r.cube('bow', 0, -9, 0, 2, 13, 2, lambda s: s.base('#6a4527', 'plank').art('front', 0, 3, ['ii', '..', '..', '..', 'gg'], {'i': '#a9b0bc', 'g': '#c9a05a'}))
    def limbs(s):
        s.clear('top', 'bottom', 'right', 'left'); art = ['gg.............gg', '.iig.........gii.', '...iig.....giig..'[:17], '..s..giigggiig.s.'[:17], '...ss..giiig.ss..'[:17], '.....sssssss.....']
        for f in ('front', 'back'): s.face(f)[...] = 0; s.art(f, 0, 0, art, {'g': '#565b66', 'i': '#a9b0bc', 's': '#d9d6cc'})
    r.cube('bow', 0, -9, 1.2, 17, 6, 1, limbs); r.cube('bow', 0, -11, 1.2, 1, 8, 1, lambda s: s.base('#d9d6cc', 'bone').art('front', 0, 0, ['w', 'w'], {'w': '#eef2f7'}))
    r.save()

# ── бандит ──────────────────────────────────────────────────────────────
def bandit():
    r = Rig('bandit'); vest, shirt, red = '#5a3b28', '#cdbb98', '#a5302a'
    r.part('root'); r.part('body', 'root', (0, 12, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-6, 10, 0)); r.part('arm_l', 'body', (6, 10, 0)); r.part('leg_r', 'root', (-2, 12, 0)); r.part('leg_l', 'root', (2, 12, 0))
    def head(s):
        s.base('#b67a58', 'skin'); s.art('front', 0, 0, ['........', '........', 'bbb..bbb', '.wi..iw.', '.d....d.'], eyes('#5a7a3a')); s.band(0, 4, '#2e1f18', 'fur', ['back']); s.band(0, 5, '#2e1f18', 'fur', ['right', 'left'], ('bottom', 3))
    r.cube('head', 0, 0, 0, 8, 8, 8, head)
    r.part('blink', 'head'); r.cube('blink', 0, 4, 3.58, 6, 1, 1, lambda s: s.base('#9a6244', 'skin').cut('front', ['..__..']).clear('top', 'bottom', 'back'))
    def mask(s):
        s.base(red, 'cloth', shade=1.2); s.top[...] = 0; s.bottom[...] = 0
        for f in ('front', 'right', 'back', 'left'): s.art(f, 0, 1, ['..w...w.', '........', 'w...w...'], {'w': '#e4c9a4'})
        s.art('front', 2, 0, ['.oo.'], {'o': '#c8463c'})
    r.cube('head', 0, -.6, 0, 8, 4, 8, mask, .45)
    r.part('sway_mask', 'head', (0, -.4, 4.4), (.05, 0, 0)); r.cube('sway_mask', 0, -4, 0, 7, 4, 1, lambda s: s.base(red, 'cloth').cut('front', ['.......', '.......', '_....._', '__...__']).cut('back', ['.......', '.......', '_....._', '__...__']).clear('right', 'left', 'bottom').art('front', 0, 0, ['..w...w', '....w..'], {'w': '#e4c9a4'}))
    r.part('sway_knot', 'head', (0, 2, -4.6), (.3, 0, 0)); r.cube('sway_knot', 0, -5, 0, 4, 5, 1, lambda s: s.base(red, 'cloth').cut('front', ['....', '.__.', '.__.', '.__.', '_._.']).cut('back', ['....', '.__.', '.__.', '.__.', '._._']))
    r.part('hat', 'head', (0, 6, 0), (.05, 0, 0))
    def brim(s):
        s.base('#6d4a2e', 'leather')
        for f in ('top', 'bottom'):
            a = s.face(f)
            for y in range(s.d):
                for x in range(s.w):
                    if x in (0, s.w - 1) and y in (0, 1, s.d - 1, s.d - 2): a[y, x] = 0
                    elif x in (0, s.w - 1) or y in (0, s.d - 1): a[y, x, :3] = (a[y, x, :3] * .72).astype('uint8')
    r.cube('hat', 0, 0, 0, 12, 1, 15, brim)
    for e in (-1, 1): r.part('brim%d' % e, 'hat', (6 * e, .5, 0), (0, 0, .5 * e)); r.cube('brim%d' % e, 1.5 * e, -.5, 0, 3, 1, 13, lambda s: s.base('#75512f', 'leather'))
    def crown(s): s.base('#75512f', 'leather'); s.band(4, 6, '#2b1a14', 'leather'); s.art('front', 3, 4, ['yy', 'ys'], {'y': '#e8b84a', 's': '#a5731f'})
    r.cube('hat', 0, 1, 0, 8, 6, 9, crown); r.cube('hat', -2.5, 7, 0, 3, 1, 8, lambda s: s.base('#75512f', 'leather')); r.cube('hat', 2.5, 7, 0, 3, 1, 8, lambda s: s.base('#75512f', 'leather'))
    def body(s):
        s.base(shirt, 'cloth')
        for x in range(0, s.W, 3):
            a = s.side[:, x]; a[:, :3] = (a[:, :3] * [.72, .62, .58]).astype('uint8')
        s.band(9, 12, '#463d44', 'cloth')
    r.cube('body', 0, 0, 0, 8, 12, 4, body)
    def ves(s):
        s.base(vest, 'leather'); s.top[...] = 0; s.bottom[...] = 0; s.cut('front', ['..____..', '..____..', '...__...', '...__...', '...__...', '...__...', '...__...', '...__...', '.......' + '.', '........', '........', '........'])
        for y in range(2, 9): s.art('front', 2, y, ['e..e'], {'e': '#3b2417'})
        s.art('front', 1, 3, ['ss', 'sd'], {'s': '#e8b84a', 'd': '#a5731f'}); s.art('front', 5, 5, ['kkk', 'v.v'], {'k': '#3b2417', 'v': '#6d4a33'})
        s.band(9, 11, '#2b1a14', 'leather')
        for f in ('front', 'right', 'back', 'left'): s.art(f, 0, 9, ['c.c.c.c.', 'a.a.a.a.'], {'c': '#e8b84a', 'a': '#a5731f'})
        s.art('front', 3, 9, ['gg', 'gk'], {'g': '#d9dde4', 'k': '#555b66'}); s.band(11, 12, None or '#463d44', 'cloth')
    r.cube('body', 0, 0, 0, 8, 12, 4, ves, .45)
    def poncho(s):
        s.base('#8a4a34', 'cloth', shade=1.2)
        for y, c in ((1, '#d9b277'), (4, '#3f5a62'), (5, '#d9b277'), (8, '#3f5a62')): s.band(y, y + 1, c, 'cloth', shade=.2)
        for x in range(0, s.W, 4): s.side[4, x, :3] = (217, 178, 119)
        for x in range(0, s.W, 2): s.side[-1, x] = 0
        s.bottom[...] = 0
    r.part('sway_poncho', 'body', (3.6, 12.4, 0), (0, 0, .12)); r.cube('sway_poncho', 1.2, -10, 0, 7, 10, 6, poncho)
    def arm(s): s.base(shirt, 'cloth'); [s.side.__setitem__((slice(0, 9), x, slice(0, 3)), (s.side[0:9, x, :3] * [.72, .62, .58]).astype('uint8')) for x in range(0, s.W, 3)]; s.band(3, 4, '#2b1a14', 'cloth'); s.band(9, 12, '#7a4f31', 'leather'); s.band(8, 9, '#5a3820', 'leather')
    r.limb('arm_r', 'fore_r', 0, -10, 0, 4, 12, 4, arm, 6); r.limb('arm_l', 'fore_l', 0, -10, 0, 4, 12, 4, arm, 6, mirror=True)
    def leg(s): s.base('#3f4858', 'cloth'); s.art('front', 0, 4, ['.pp.', 'pppp', '.qp.'], {'p': '#56617a', 'q': '#2c3340'}); s.art('right', 1, 0, ['a', 'a', 'a', 'a', 'a', 'a'], {'a': '#c9a05a'})
    for e, n in ((-1, 'leg_r'), (1, 'leg_l')):
        k = 'shin' + n[3:]; r.limb(n, k, 0, -12, 0, 4, 12, 4, leg, 6)
        def boot(s): s.base('#6d3f22', 'leather'); s.cut('front', ['_.._']); s.band(5, 6, '#23140c', 'leather'); s.art('front', 1, 2, ['oo', '.o', 'oo'], {'o': '#a06a3a'})
        r.cube(k, 0, -6, 0, 4, 6, 4, boot, .35); r.cube(k, 0, -5, -3, 2, 2, 1, lambda s: s.base('#c9ced6', 'metal'))
    r.cube('leg_r', -2.7, -6, .3, 2, 6, 4, lambda s: s.base('#4a2f1e', 'leather').art('right', 0, 0, ['tttt', '.y..'], {'t': '#7a4f31', 'y': '#e8b84a'})); r.cube('leg_r', -2.7, 0, 1, 1, 2, 2, lambda s: s.base('#8e949c', 'metal'))
    r.sprite('fore_r', ['............iw', '..........iiiw', '.........iiiww', '........tiiww.', '........btiw..', '.......bt.....', '......bt......', '.....bt.......', '....bt........', '...bt.........', '..bt..........', '.rr...........', 'br............'],
             {'i': '#9aa1ad', 'w': '#e2e7ee', 't': '#9c6b3e', 'b': '#5d3c22', 'r': '#a5302a'}, (0, -5.5, -2.5), (.35, 0, 0), name='axe')
    r.save()

hunter(); bandit()
