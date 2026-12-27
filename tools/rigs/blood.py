"""Упир: домовина, кажани, Предок у двох подобах і вартові склепу."""
BONE, RED, DARK, GOLD = '#d2c6ae', '#6e1420', '#1f1318', '#c9973a'

def coffin():
    """Шестикутна домовина в цілих пікселях; віко — окрема частина, дивиться вперед."""
    r = Rig('coffin'); r.part('root'); W = '#3d2619'
    SHAPE = ((0, 4, 8), (4, 5, 10), (9, 5, 12), (14, 5, 14), (19, 3, 12), (22, 3, 9))
    def side(s): s.base(W, 'plank', 'plank', .5, .7); s.clear('front'); s.face('back')[-1:, :, :3] = (s.face('back')[-1:, :, :3] * .7).astype('uint8')
    for y, h, w in SHAPE: r.cube('root', 0, y, 0, w, h, 5, side)
    for y, h, w in SHAPE:                                                                                    # оксамит усередині
        r.cube('root', 0, y, 2.1, w - 2, h, 1, lambda s: s.base('#7d1524', 'cloth', shade=.3).clear('back', 'left', 'right', 'top', 'bottom'))
        for e in (-1, 1): r.cube('root', e * (w / 2 - .5), y, 2.6, 1, h, 1, lambda s: s.base('#54341f', 'plank'))
    r.cube('root', 0, 18, 2.2, 7, 4, 2, lambda s: s.base('#a32a35', 'cloth').art('front', 1, 1, ['d...d', '..d..'], {'d': '#5c0f1b'}))
    def iron(s): s.base('#5a5e68', 'metal', shade=.4); [s.art(f, x, 0, ['w', 'd'], {'w': '#b9bfca', 'd': '#2b2d34'}) for f, x in (('back', 1), ('back', s.w - 2), ('right', 2), ('left', 2))]
    r.cube('root', 0, 5, -.2, 10, 2, 5, iron, .35); r.cube('root', 0, 16, -.2, 14, 2, 5, iron, .35)
    for e in (-1, 1): r.cube('root', e * 7.6, 10, 0, 1, 4, 3, lambda s: s.base(GOLD, 'metal').cut('right', ['...', '._.', '._.', '...']).cut('left', ['...', '._.', '._.', '...']))
    r.cube('root', 0, 6, -2.9, 6, 13, 1, lambda s: s.clear('side', 'top', 'bottom').art('back', 0, 0, ['..gg..', '..gg..', 'gggggg', 'gggggg', '..gg..', '..gg..', '..gg..', '..gg..', '..gg..', '..gg..', '..dd..'], {'g': GOLD, 'd': '#8a5f22'}))
    r.part('lid', 'root', (0, 0, 3.2))
    def top(s): s.base('#4a2f1f', 'plank', 'plank', .5, .7); s.face('front')[:, 0, :3] = rgb('#6d4a30'); s.face('front')[:, -1, :3] = rgb('#26160e')
    for i, (y, h, w) in enumerate(SHAPE):
        r.cube('lid', 0, y, .5, w, h, 1, top)
        r.cube('lid', 0, y, 1.5, w - 3, h, 1, lambda s: s.base('#57371f' if i % 2 else '#523420', 'plank', 'plank', .4, .6))
    def cross(s):
        s.base(GOLD, 'metal', shade=.3); s.art('front', 0, 0, ['..ww..', '..ww..', 'wgrrgw', 'gwrRwd', '..gd..', '..gd..', '..gd..', '..gd..', '..gd..', '..gd..', '..gd..', '..dd..', '...d..'], {'w': '#f0cd74', 'g': GOLD, 'd': '#8a5f22', 'r': '#ff2b43', 'R': '#c40f28'}, 'rR')
        a = s.face('front')
        for y in range(s.h):
            for x in range(6):
                if x in (0, 1, 4, 5) and y not in (2, 3): a[y, x] = 0
        s.clear('back'); s.face('right')[[0, 1] + list(range(4, s.h))] = 0; s.face('left')[[0, 1] + list(range(4, s.h))] = 0; s.top[:, [0, 1, 4, 5]] = 0; s.bottom[...] = 0
    r.cube('lid', 0, 7, 2.4, 6, 13, 1, cross)
    for x, y in ((-5, 16), (5, 16), (-3, 23), (3, 23), (-4, 6), (4, 6)): r.cube('lid', x, y, 1.6, 1, 1, 2, lambda s: s.base('#b9bfca', 'metal'))
    for y in (3, 12): r.cube('lid', 0, y, 1.3, 9 if y < 5 else 12, 1, 2, lambda s: s.base('#5a5e68', 'metal'))
    r.save()

def bat():
    """Малий кажан зграї: і форма Упиря, і ті, що розлітаються."""
    r = Rig('bat', 64); F = '#4a3038'; r.part('root', None, (0, 0, 0)); r.part('body', 'root', (0, 6, 0))
    r.cube('body', 0, -4, 0, 5, 7, 4, lambda s: s.base(F, 'fur', shade=1.2, spread=.8).art('front', 1, 1, ['.a.', 'aaa', 'aaa', '.a.'], {'a': '#6d4a4c'}))
    r.part('head', 'body', (0, 3, .4))
    def head(s): s.base(F, 'fur', spread=.8); s.art('front', 0, 0, ['......', '......', 'kr..rk', '..nn..', '.w..w.'], {'k': '#170c10', 'r': '#ff2b43', 'n': '#8d5a5c', 'w': '#f2e9dc'}, 'r')
    r.cube('head', 0, 0, 0, 6, 5, 5, head); r.cube('head', 0, .6, 2.8, 2, 2, 1, lambda s: s.base('#8d5a5c', 'skin').art('front', 0, 0, ['kk'], {'k': '#2a1418'}))
    for e in (-1, 1):
        r.part('ear%d' % e, 'head', (2 * e, 4.6, 0), (-.1, 0, -.22 * e)); r.cube('ear%d' % e, 0, 0, 0, 3, 5, 1, lambda s, e=e: s.base(F, 'fur').cut('front', ['.__', '.._'] if e < 0 else ['__.', '_..']).cut('back', ['__.', '_..'] if e < 0 else ['.__', '.._']).art('front', 1, 2, ['p', 'p', 'p'], {'p': '#a8646a'}).clear('top'))
        r.part('foot%d' % e, 'body', (1.4 * e, -4, 0), (.3, 0, 0)); r.cube('foot%d' % e, 0, -2, 0, 1, 2, 1, lambda s: s.base('#2a1a1e', 'skin'))
        wing(r, 'bat', e, 'body', (2.4 * e, 1.6, 0), 7, 8, 8, 8)
    r.save()

def wing(r, name, e, parent, at, w1, h1, w2, h2, a='wing_', bone='#2b171d', skin='#7a1f2e'):
    """Крило з двох ланок: кістка згори, пальці донизу, перетинка між ними рвана."""
    n = a + ('l' if e > 0 else 'r'); m = n.replace(a, a.rstrip('_') + '2_'); r.part(n, parent, at); r.part(m, n, (w1 * e, 0, 0))
    def web(last):
        def f(s):
            s.base(skin, 'cloth', shade=1.1); w, h = s.w, s.h
            for fc in ('front', 'back'):
                a = s.face(fc); out = (e > 0) == (fc == 'front')                                               # де на цьому боці зовнішній край
                if fc == 'back': a[..., :3] = (a[..., :3] * .62).astype('uint8')
                for x in range(w):
                    q = x if out else w - 1 - x; seg = max(3, w // 3); k = (q % seg) / seg; dip = int(round(abs(k - .5) * -2 * (h * .16) + h * .16)); cut = dip + (int((q / w) ** 1.6 * h * .62) if last else 0)
                    if cut: a[h - cut:, x] = 0
                    a[0, x, :3] = rgb(bone); a[0, x, 3] = 255
                    if h > 12: a[1, x, :3] = rgb('#4a2a30')
                    if q % seg == 0:
                        for y in range(h):
                            if a[y, x, 3]: a[y, x, :3] = rgb(bone)
            s.clear('right', 'left', 'top', 'bottom')
        return f
    r.cube(n, w1 / 2 * e, -h1 + 1, 0, w1, h1, 1, web(False)); r.cube(m, w2 / 2 * e, -h2 + 1, 0, w2, h2, 1, web(True))
    t = 2 if h1 > 12 else 1
    r.cube(n, w1 / 2 * e, 0, 0, w1, t, t, lambda s: s.base(bone, 'skin')); r.cube(m, w2 / 2 * e, 0, 0, w2, t, t, lambda s: s.base(bone, 'skin'))
    if t > 1: r.cube(m, 0, 1, 0, 1, 4, 1, lambda s: s.base(BONE, 'bone'))
    return n, m

PALE = '#a99aa6'
def ancestor():
    """Предок: зсохлий шляхтич у кістяній короні; плащ — це крила."""
    r = Rig('ancestor', 256)
    r.part('root'); r.part('body', 'root', (0, 14, 0)); r.part('head', 'body', (0, 14, .4)); r.part('arm_r', 'body', (-6.4, 11.6, 0)); r.part('arm_l', 'body', (6.4, 11.6, 0)); r.part('leg_r', 'root', (-2.2, 14, 0)); r.part('leg_l', 'root', (2.2, 14, 0))
    def head(s):
        s.base(PALE, 'skin', shade=1.2); s.art('front', 0, 0, ['.l....l.', 'dd....dd', 'kkd..dkk', 'krRkkRrk', 'dkk..kkd', '.d.ll.d.', 'd......d', '.dkkkkd.', '..d..d..'], {'l': '#cbbfc8', 'd': '#74616f', 'k': '#1c0f15', 'r': '#ff2b43', 'R': '#ffb0a0'}, 'rR')
        s.band(0, 4, '#cfc8d2', 'fur', ['back']); s.band(0, 6, '#cfc8d2', 'fur', ['right', 'left'], ('bottom', 3)); s.art('right', 1, 5, ['..v.', '.v..'], {'v': '#7f4a5e'}); s.art('left', 3, 5, ['.v..', '..v.'], {'v': '#7f4a5e'})
    r.cube('head', 0, 0, 0, 8, 9, 8, head)
    r.part('blink', 'head'); r.cube('blink', 0, 5, 3.58, 8, 1, 1, lambda s: s.base('#74616f', 'skin').clear('top', 'bottom', 'back'))
    r.cube('head', 0, 2.6, 4.4, 2, 4, 2, lambda s: s.base('#b8aab4', 'skin', shade=1.5))
    r.part('jaw', 'head', (0, 1.6, 1)); r.cube('jaw', 0, -2, 1.2, 6, 3, 5, lambda s: s.base('#8f7f8c', 'skin').art('front', 0, 0, ['w.ww.w', '......', '..dd..'], {'w': '#f2e9dc', 'd': '#5c4a58'}))
    for e in (-1, 1): r.cube('head', 1.9 * e, 0, 4.1, 1, 2, 1, lambda s: s.base('#f4ecdf', 'bone'))
    for e in (-1, 1):
        r.part('ear%d' % e, 'head', (4 * e, 3.6, -.4), (0, -.5 * e, -.35 * e)); r.cube('ear%d' % e, 2 * e, 0, 0, 4, 5, 1, lambda s, e=e: s.base(PALE, 'skin').cut('front' if e > 0 else 'back', ['__..', '_...', '....', '...' + '_', '..__']).cut('back' if e > 0 else 'front', ['..__', '...' + '_', '....', '_...', '__..']).clear('right', 'left', 'top', 'bottom').art('front', 1, 2, ['pp'], {'p': '#8d5a6c'}))
        r.part('sway_lock%d' % e, 'head', (4.2 * e, 6, 1)); r.cube('sway_lock%d' % e, .2 * e, -13, 0, 2, 14, 3, lambda s: s.base('#cfc8d2', 'fur', shade=1.6).ragged(5))
    r.part('sway_hair', 'head', (0, 7, -4.2), (.05, 0, 0)); r.cube('sway_hair', 0, -18, -.4, 9, 19, 2, lambda s: s.base('#cfc8d2', 'fur', shade=1.8, spread=.7).ragged(7))
    # корона з кісток
    r.part('crown', 'head', (0, 7.4, 0), (-.06, 0, 0))
    def band(s): s.base(GOLD, 'metal', shade=.4); s.band(1, 2, '#7d5520', 'metal'); s.art('front', 3, 0, ['wrrw'.replace('w', 'g'), '.rr.', '.gg.'], {'r': '#ff2b43', 'g': '#f0cd74'}, 'r'); s.clear('top', 'bottom')
    r.cube('crown', 0, 0, 0, 9, 3, 9, band, .3)
    for i, (x, z, h) in enumerate(((-4, 4, 5), (0, 4.4, 8), (4, 4, 5), (-4.4, 0, 6), (4.4, 0, 6), (-4, -4, 5), (0, -4.4, 5), (4, -4, 5))):
        n = 'spike%d' % i; r.part(n, 'crown', (x, 2.6, z), (.18 * (z > 1) - .18 * (z < -1), 0, -.18 * (x > 1) + .18 * (x < -1))); r.cube(n, 0, 0, 0, 2, h - 3, 2, lambda s: s.base(BONE, 'bone', shade=1.4)); r.cube(n, 0, h - 3, 0, 1, 3, 1, lambda s: s.base('#efe6d2', 'bone'))
    # тулуб: каптан, під ним ребра й живе серце
    def chest(s):
        s.base(RED, 'cloth', shade=1.3); s.top[...] = 0
        s.art('front', 2, 1, ['bkkkkb', 'kbbbbk', 'bkRRkb', 'kbRrbk', 'bkRRkb', 'kbbbbk', '.kkkk.', '..kk..'], {'b': '#c9bda6', 'k': '#23141b', 'R': '#c40f28', 'r': '#ff5a5a'}, 'Rr')
        for y in range(0, 14): s.art('front', 1 if y < 8 else 2 if y < 9 else 3, y, ['g'], {'g': GOLD}); s.art('front', 8 if y < 8 else 7 if y < 9 else 6, y, ['g'], {'g': '#a5782c'})
        s.band(11, 13, DARK, 'leather'); s.art('front', 4, 11, ['gg', 'gg'], {'g': '#f0cd74'}); s.art('back', 2, 1, ['g....g', '.g..g.', '..gg..', '..gg..', '.g..g.', 'g....g'], {'g': '#8a5f22'})
    r.cube('body', 0, 0, 0, 10, 14, 5, chest)
    r.part('sway_front', 'body', (0, 1, 2.8), (-.04, 0, 0)); r.cube('sway_front', 0, -13, 0, 5, 14, 1, lambda s: s.base('#8a1a29', 'cloth', shade=1.4).art('front', 0, 1, ['g...g', '.g.g.', '..g..', '.g.g.', 'g...g', '.g.g.', '..g..'], {'g': GOLD}).ragged(4))
    r.part('sway_back', 'body', (0, 1, -2.8), (.06, 0, 0)); r.cube('sway_back', 0, -14, 0, 10, 15, 1, lambda s: s.base(RED, 'cloth', shade=1.6).ragged(4))
    for e, n in ((-1, 'r'), (1, 'l')): r.part('sway_' + n, 'body', (4.8 * e, 1, 0), (0, 0, .08 * e)); r.cube('sway_' + n, 0, -14, 0, 2, 15, 6, lambda s: s.base(RED, 'cloth', shade=1.6).band(0, 14, '#8a5f22', 'cloth', ['front']).ragged(4))
    # високий комір
    r.part('collar', 'body', (0, 11, -2.6), (-.32, 0, 0))
    def col(s): s.base(DARK, 'cloth'); s.face('front')[..., :3] = [(int(v[0]) // 2 + 60, 14, 26) for v in s.face('front')[..., :3].reshape(-1, 3)] and s.face('front')[..., :3]; s.band(1, 9, '#8a1a29', 'cloth', ['front']); s.band(0, 1, GOLD, 'metal'); [s.cut(f, ['____......____'[:s.w], '__..........__'[:s.w], '_............_'[:s.w]]) for f in ('front', 'back')]
    r.cube('collar', 0, 0, 0, 14, 11, 1, col)
    for e in (-1, 1): r.part('collar%d' % e, 'collar', (6.6 * e, 0, .4), (0, .9 * -e, 0)); r.cube('collar%d' % e, 2.4 * e, 0, 0, 5, 8, 1, lambda s, e=e: s.base('#8a1a29', 'cloth').band(0, 1, GOLD, 'metal').cut('front', ['___..', '__...'] [::1] if e < 0 else ['..___', '...__']).cut('back', ['..___', '...__'] if e < 0 else ['___..', '__...']))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')):
        r.cube(n, -.4 * -e, -.6, 0, 6, 3, 6, lambda s: s.base(BONE, 'bone', shade=.9).art('front', 1, 1, ['k..k', '.kk.'], {'k': '#4a3a34'})); r.cube(n, 1.6 * e, 2, 0, 2, 3, 2, lambda s: s.base('#efe6d2', 'bone', shade=1.4))
        def arm(s): s.base('#5a101b', 'cloth'); s.band(5, 7, GOLD, 'metal'); s.band(7, 13, PALE, 'skin'); s.art('front', 1, 8, ['.v', 'v.', '.v'], {'v': '#7f4a5e'})
        k = 'fore' + n[3:]; r.limb(n, k, 0, -12, 0, 4, 13, 4, arm, 7, mirror=e > 0)
        r.cube(k, 0, -5, 0, 5, 5, 5, lambda s: s.base('#7d1524', 'cloth', shade=1.5).band(0, 1, GOLD, 'metal').ragged(3), .3)
        c = 'clawm' + n[3:]; r.part(c, k, (0, -6.6, 0))
        for i in range(4): f = f'{c}{i}'; r.part(f, c, (-1.5 + i, 0, 1.4 if i in (1, 2) else .9), (-.25, 0, (i - 1.5) * .12)); r.cube(f, 0, -3, 0, 1, 3, 1, lambda s: s.base('#8f7f8c', 'skin')); r.part(f + 't', f, (0, -3, 0), (.35, 0, 0)); r.cube(f + 't', 0, -3, 0, 1, 3, 1, lambda s: s.base('#2a171d', 'bone', shade=1.6))
        r.part(c + 'x', c, (1.6 * -e, 2, 1.4), (-.5, 0, .5 * -e)); r.cube(c + 'x', 0, -4, 0, 1, 4, 1, lambda s: s.base('#6b5866', 'skin'))
    for n in ('leg_r', 'leg_l'):
        k = 'shin' + n[3:]; r.limb(n, k, 0, -14, 0, 4, 14, 4, lambda s: s.base('#24161c', 'cloth'), 7)
        r.cube(k, 0, -7, 0, 4, 6, 4, lambda s: s.base('#2e1c22', 'leather').band(0, 1, GOLD, 'metal').art('front', 1, 2, ['gg', '..', 'gg'], {'g': '#8a5f22'}), .4); r.cube(k, 0, -7, 3, 3, 2, 3, lambda s: s.base('#2e1c22', 'leather'))
    for e in (-1, 1): wing(r, 'ancestor', e, 'body', (4 * e, 12, -2.8), 13, 24, 15, 24, skin='#7d1524', bone='#20121a')
    r.save()

def beast():
    """Друга подоба Предка: велетенський кажан із рештками корони."""
    r = Rig('bloodbeast', 256); F = '#3b232b'
    r.part('root', None, (0, 0, 0)); r.part('body', 'root', (0, 16, 0), (.35, 0, 0))
    def torso(s): s.base(F, 'fur', shade=1.3, spread=.85); s.art('front', 3, 2, ['..aaaa..', '.akaaka.', 'aakRRkaa', 'aaRrrRaa', 'aakRRkaa', '.akaaka.', '..aaaa..', '...aa...'], {'a': '#7a5257', 'k': '#24121a', 'R': '#c40f28', 'r': '#ff6a5a'}, 'Rr')
    r.cube('body', 0, -8, 0, 14, 17, 11, torso); r.cube('body', 0, 6, -.6, 17, 6, 13, lambda s: s.base('#4b2f37', 'fur', shade=1.4, spread=.9).ragged(3)); r.cube('body', 0, -11, 0, 10, 4, 8, lambda s: s.base(F, 'fur', spread=.85).ragged(2))
    for i in range(4): r.cube('body', 0, -6 + i * 4, -6.4, 2, 3, 3, lambda s: s.base(BONE, 'bone'))                    # хребет стирчить
    r.part('head', 'body', (0, 11, 2), (-.35, 0, 0))
    def head(s): s.base(F, 'fur', shade=.8, spread=.85); s.art('front', 0, 1, ['kk........kk', 'krrk....krrk', '.krRk..kRrk.', '..kk....kk..'], {'k': '#170b11', 'r': '#ff2b43', 'R': '#ffd0a8'}, 'rR'); s.specks(6, '#6b434c', ('side', 'top'), 2)
    r.cube('head', 0, 0, 0, 12, 9, 10, head)
    r.cube('head', 0, 1, 6.4, 8, 5, 4, lambda s: s.base('#6b434c', 'skin', shade=1).art('front', 1, 0, ['.kkkk.', 'knkknk', '......', 'w.ww.w', 'w....w'], {'k': '#24121a', 'n': '#b0646a', 'w': '#f4ecdf'}))
    for e in (-1, 1): r.cube('head', 2.6 * e, -2.6, 7.4, 1, 4, 1, lambda s: s.base('#f4ecdf', 'bone', shade=1.4))
    r.part('jaw', 'head', (0, 1.6, 2)); r.cube('jaw', 0, -2.4, 3.4, 7, 2, 7, lambda s: s.base('#4b2f37', 'skin').art('front', 0, 0, ['w.w.w.w'], {'w': '#f4ecdf'})); r.cube('jaw', 0, -1, 4, 4, 1, 5, lambda s: s.base('#a32a3a', 'skin'))
    EAR = ['______..', '____....', '__......', '_.......', '_.......', '........', '........', '_......_']
    for e in (-1, 1):
        def ear(s, e=e):
            s.base(F, 'fur'); q = [x if e > 0 else x[::-1] for x in EAR] ; s.clear('right', 'left', 'top', 'bottom')
            s.cut('front', [x[::-1] for x in q]); s.cut('back', q); s.art('front', 2, 4, ['.pp.', 'ppp.', '.pp.'], {'p': '#a8646a'})
        r.part('ear%d' % e, 'head', (4 * e, 8, -1), (-.1, 0, -.3 * e)); r.cube('ear%d' % e, 1 * e, 0, 0, 8, 10, 2, lambda s, f=ear: f(s))
    r.part('crown', 'head', (1, 8.6, 1), (.1, 0, -.16)); r.cube('crown', 0, 0, 0, 8, 2, 8, lambda s: s.base(GOLD, 'metal').art('front', 3, 0, ['rr', 'rr'], {'r': '#ff2b43'}, 'r').clear('top', 'bottom'))
    for x, z, h in ((-3.5, 3.5, 4), (0, 3.5, 6), (3.5, 3.5, 3), (-3.5, -3, 4), (3.5, -3, 4)): r.cube('crown', x, 2, z, 1, h, 1, lambda s: s.base(BONE, 'bone', shade=1.4))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('leg_' + n, 'body', (4 * e, -9, 0), (.2, 0, 0)); r.cube('leg_' + n, 0, -6, 0, 4, 7, 4, lambda s: s.base(F, 'fur', spread=.85)); r.part('shin_' + n, 'leg_' + n, (0, -6, 0), (.4, 0, 0)); r.cube('shin_' + n, 0, -5, 0, 3, 5, 3, lambda s: s.base('#6b434c', 'skin'))
        for i in range(3): f = f'toe_{n}{i}'; r.part(f, 'shin_' + n, ((i - 1) * 1.6, -5, .6), (-.5, 0, (i - 1) * .3)); r.cube(f, 0, -4, 0, 1, 4, 1, lambda s: s.base('#1d1014', 'bone', shade=1.6))
        wing(r, 'beast', e, 'body', (7 * e, 8, -1), 24, 26, 28, 26, skin='#7d1524', bone='#24141a')
    r.save()

def guard():
    """Вартовий склепу: кістяк у чернечій рясі з кадилом-ліхтарем і тесаком."""
    r = Rig('crypt_guard'); C = '#3a2a33'
    r.part('root'); r.part('body', 'root', (0, 12, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-5.4, 10, 0)); r.part('arm_l', 'body', (5.4, 10, 0)); r.part('leg_r', 'root', (-2, 12, 0)); r.part('leg_l', 'root', (2, 12, 0))
    def skull(s): s.base(BONE, 'bone'); s.art('front', 0, 1, ['.d....d.', 'kkk..kkk', 'krk..krk', '.kk..kk.', '...kk...', 'd......d', 'wkwkkwkw'], {'k': '#1c1114', 'r': '#ff2b43', 'd': '#8f8168', 'w': '#e8dfc8'}, 'r'); s.art('right', 3, 1, ['c.', '.c', 'c.'], {'c': '#6b5d49'})
    r.cube('head', 0, 0, 0, 8, 8, 8, skull); r.part('blink', 'head')
    def hood(s):
        s.base(C, 'cloth', shade=1.2); s.bottom[...] = 0; a = s.face('front')
        for y in range(s.h):
            for x in range(s.w):
                if 1 <= x < s.w - 1 and y >= 2 and not (y == 2 and x in (1, s.w - 2)): a[y, x] = 0
    r.cube('head', 0, -.6, 0, 8, 9, 8, hood, .7); r.part('sway_hoodtip', 'head', (0, 6, -4.4), (.5, 0, 0)); r.cube('sway_hoodtip', 0, -5, -.6, 5, 6, 2, lambda s: s.base(C, 'cloth').ragged(2))
    def robe(s): s.base(C, 'cloth', shade=1.2); s.art('front', 2, 0, ['bkkb', '.bb.', 'kbbk', '.bb.', 'kbbk'], {'b': BONE, 'k': '#1c1114'}); s.band(9, 10, '#b79a63', 'cloth'); s.art('front', 5, 10, ['t', 't'], {'t': '#b79a63'}); s.art('back', 2, 2, ['r..r', '.rr.', '.rr.', 'r..r'], {'r': '#7d1524'})
    r.cube('body', 0, 0, 0, 8, 12, 4, robe, .1)
    r.cube('body', 0, 9, 0, 11, 3, 6, lambda s: s.base('#4a3640', 'cloth', shade=1.4).ragged(2))
    for n, at, w, d in (('sway_back', (0, 1, -2.2), 9, 1), ('sway_front', (0, 1, 2.3), 7, 1), ('sway_r', (-4, 1, 0), 1, 5), ('sway_l', (4, 1, 0), 1, 5)): r.part(n, 'body', at); r.cube(n, 0, -11, 0, w, 11, d, lambda s: s.base(C, 'cloth', shade=1.6).ragged(4))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')):
        k = 'fore' + n[3:]; r.limb(n, k, 0, -10, 0, 3, 12, 3, lambda s: s.base(BONE, 'bone').specks(5, '#8f8168'), 6); r.cube(n, 0, -4, 0, 4, 6, 4, lambda s: s.base(C, 'cloth', shade=1.3).ragged(2), .2)
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 3, 12, 3, lambda s: s.base(BONE, 'bone').specks(5, '#8f8168'), 6)
    r.sprite('fore_r', ['.........iw', '........iiw', '.......iiiw', '......iiiww', '.....iiiww.', '....iiiww..', '...giiww...', '..ggg......', '.bbg.......', 'bb.........'], {'i': '#7d828e', 'w': '#cfd5de', 'g': GOLD, 'b': '#4a2f1e'}, (0, -5.5, -1.2), (.35, 0, 0), name='axe')
    r.part('lamp', 'fore_l', (0, -5.4, .6)); r.cube('lamp', 0, -4, 0, 1, 4, 1, lambda s: s.base('#6b6f78', 'metal').cut('front', ['.', '_', '.', '_'])); r.cube('lamp', 0, -9, 0, 4, 5, 4, lambda s: [s.base('#4a4d55', 'metal')] + [s.art(f, 1, 1, ['rr', 'ro', 'rr'], {'r': '#ff2b43', 'o': '#ffc0a0'}, 'ro') for f in ('front', 'right', 'back', 'left')])
    r.save()

coffin(); bat(); ancestor(); beast(); guard()
