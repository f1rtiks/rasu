"""Мідний автомат: песик Гвинтик, ящики, млин, дзвони, іржаві жуки, турель, прес, Дзиґар із зозулями, котел і ті, хто йде його гасити."""
import math
COP, BRASS, VERD, IRON, DARK, RUST, LAMP, CYAN, HOT = '#c4703a', '#dcaa3e', '#4f9c88', '#8e929c', '#322c30', '#8c4826', '#ffcf5a', '#8fe8ff', '#ff8a2a'

def plain(c, kind='metal', **k): return lambda s: s.base(c, kind, **k)
def panel(c=COP, verd=.12, rivet=BRASS, shade=1.1):
    """Клепаний лист: заклепки по кутах кожного боку, шов посередині й зелень у западинах."""
    def f(s):
        s.base(c, 'metal', shade=shade)
        if verd: s.patches(VERD, 'moss', verd, ('side',), True)
        for n in ('front', 'right', 'back', 'left'):
            a = s.face(n); h, w = a.shape[:2]
            if w < 4 or h < 4: continue
            for y in (1, h - 2):
                for x in (1, w - 2): a[y, x] = (*rgb(rivet), 255); a[min(h - 1, y + 1), x, :3] = (a[min(h - 1, y + 1), x, :3] * .6).astype('uint8')
    return f
def rusty(c=RUST, n=8): return lambda s: s.base(c, 'leather', shade=1.2, spread=.75).patches('#5a2c1c', 'moss', .22, ('side', 'top')).specks(n, '#d07a34').specks(n // 2, VERD)
def gear(r, name, parent, at, R, th, c=COP, hub=BRASS, rot=(0, 0, 0)):
    """Шестерня в площині xy, вісь уздовж z: дві пластини навхрест, із них виходить вісім зубців."""
    r.part(name, parent, at, rot); a = max(2, round(R * 1.5)); L = round(2 * R + 2); w = max(2, round(R * .5))
    for i in (0, 1):
        n = f'{name}_{i}'; r.part(n, name, (0, 0, 0), (0, 0, .7854 * i)); g = -.12 * i
        r.cube(n, 0, -a / 2, 0, a, a, th, plain(c, shade=1.3), g); r.cube(n, 0, -w / 2, 0, L, w, th, plain(c), g - .05); r.cube(n, 0, -L / 2, 0, w, L, th, plain(c), g - .08)
    h = max(2, round(R * .7)); r.cube(name, 0, -h / 2, 0, h, h, th + 2, lambda s: [s.base(hub, 'metal', shade=1.3), h > 3 and s.art('front', h // 2 - 1, h // 2 - 1, ['kk', 'kk'], {'k': DARK})])
def key(r, name, parent, at, rot=(0, 0, 0), k=1):
    """Заводний ключ: стержень уздовж -z і вушко метеликом."""
    r.part(name, parent, at, rot); L = 5 * k; r.cube(name, 0, -k, -L / 2, 2 * k, 2 * k, L, plain(BRASS))
    for e in (-1, 1):
        x = 3 * k * e; z = -L - k + .5
        for y, h in ((2 * k, k), (-3 * k, k)): r.cube(name, x, y, z, 5 * k, h, 2 * k, plain(BRASS, shade=1.3))
        r.cube(name, x + 2 * k * e + (.5 * k * e if k == 1 else 0), -2 * k, z, k, 4 * k, 2 * k, plain(BRASS))
    r.cube(name, 0, -2 * k, z, 2 * k, 4 * k, 2 * k, plain('#b88428'), .05)
def spring(r, name, parent, at, n, w, c=IRON, step=2, rot=(0, 0, 0)):
    """Пружина: ланки одна на одній, кожна окрема частина, тож може стискатися."""
    r.part(name, parent, at, rot)
    for i in range(n): q = f'{name}_{i}'; r.part(q, name, (0, i * step, 0), (0, i * .5, .14)); r.cube(q, 0, 0, 0, w, 1, w, lambda s: [s.base(c, 'metal'), w > 3 and [s.face(f).__setitem__((slice(1, w - 1), slice(1, w - 1)), 0) for f in ('top', 'bottom')]])

# ── II. Вежа, що стереже деталь ─────────────────────────────────────────

def tower():
    r = Rig('tower', 512); r.part('root'); BRICK = '#7a6a62'
    def stone(s): s.base(BRICK, 'metal', shade=1.1, spread=.5).patches('#5f7a4a', 'moss', .16, ('side',), True)
    r.cube('root', 0, 0, 0, 38, 14, 38, stone); r.cube('root', 0, 14, 0, 34, 3, 34, plain(BRASS))
    r.cube('root', 0, 17, 0, 28, 44, 28, panel()); r.cube('root', 0, 61, 0, 32, 3, 32, plain(BRASS)); r.cube('root', 0, 64, 0, 24, 40, 24, panel(verd=.22)); r.cube('root', 0, 104, 0, 30, 4, 30, plain(BRASS))
    for e in (-1, 1):
        for g in (-1, 1): r.cube('root', 14 * e, 17, 14 * g, 4, 44, 4, plain(DARK)); r.cube('root', 11 * e, 108, 11 * g, 3, 18, 3, plain(DARK))
    r.cube('root', 0, 17, 14, 12, 18, 1, lambda s: s.base('#4a3428', 'leather').art('front', 9, 9, ['y', 'y'], {'y': BRASS}))
    for f in (-1, 1): r.cube('root', 8 * f, 42, 14, 5, 9, 1, lambda s: s.base(LAMP, 'skin', shade=.4).art('front', 0, 0, ['yykyy'] * 4 + ['kkkkk'] + ['yykyy'] * 4, {'k': DARK, 'y': LAMP}, 'y'))
    r.cube('root', 0, 74, 12, 18, 18, 1, lambda s: s.base(BRASS, 'metal')); r.cube('root', 0, 76, 12.6, 14, 14, 1, lambda s: s.base('#f4ead0', 'skin', spread=.2).art('front', 6, 0, ['kk'], {'k': DARK}).art('front', 6, 13, ['kk'], {'k': DARK}).art('front', 0, 6, ['k', 'k'], {'k': DARK}).art('front', 13, 6, ['k', 'k'], {'k': DARK}))
    r.part('hand', 'root', (0, 83, 13.8)); r.cube('hand', 0, 0, 0, 1, 6, 1, plain(DARK)); r.part('hand2', 'root', (0, 83, 14.4)); r.cube('hand2', 0, 0, 0, 2, 4, 1, plain(RUST))
    gear(r, 'gear', 'root', (16.5, 52, 0), 9, 3, rot=(0, 1.5708, 0)); gear(r, 'gear2', 'root', (14.5, 71, 7), 7, 3, c=VERD, rot=(0, 1.5708, 0))
    r.cube('root', 0, 108, 0, 10, 4, 10, plain(DARK)); r.cube('root', 0, 112, 0, 8, 11, 8, lambda s: [s.base(LAMP, 'skin', shade=.3), [s.art(f, 0, 0, ['yywwwwyy'] * 11, {'y': LAMP, 'w': '#fff4c8'}, 'yw') for f in ('front', 'right', 'back', 'left')]])
    r.cube('root', 0, 126, 0, 32, 4, 32, panel(VERD, 0)); r.cube('root', 0, 130, 0, 24, 5, 24, panel(VERD, 0)); r.cube('root', 0, 135, 0, 16, 5, 16, panel(VERD, 0)); r.cube('root', 0, 140, 0, 8, 5, 8, plain(BRASS))
    r.cube('root', 6, 128, -8, 6, 24, 6, plain(IRON)); r.part('vane', 'root', (0, 145, 0)); r.cube('vane', 0, 0, 0, 1, 14, 1, plain(DARK)); r.cube('vane', 0, 11, 2, 1, 2, 14, plain(COP)); r.cube('vane', 0, 9, -6, 1, 6, 4, plain(COP))
    r.save()

# ── I. Гвинтик, ящики, млин ─────────────────────────────────────────────

def pup():
    """Заводний песик: казанок на лапках, об'єктив замість ока, вуха-пелюстки й хвіст-пружина."""
    r = Rig('cog_pup', 256); r.part('root'); r.part('body', 'root', (0, 6, 0))
    r.cube('body', 0, 0, 0, 7, 6, 11, panel(COP, .1)); r.cube('body', 0, .5, 0, 8, 5, 3, plain(BRASS)); r.cube('body', 0, -1, 0, 5, 1, 9, plain(DARK))
    key(r, 'key', 'body', (0, 7, -1), (1.571, 0, 0))
    r.part('neck', 'body', (0, 4, 5), (.5, 0, 0)); r.cube('neck', 0, -1, 0, 3, 5, 3, plain(IRON)); r.part('head', 'neck', (0, 4, 0), (-.5, 0, 0))
    def face(s): panel(COP, .08)(s); s.art('front', 0, 1, ['.kkkkkk.', 'kykkkcck', 'kyykkcwk', 'kykkkcck', '.kkkkkk.'], {'k': DARK, 'y': '#6a4a24', 'c': LAMP, 'w': '#ffffff'}, 'cw')
    r.cube('head', 0, 0, 1, 8, 7, 7, face); r.part('lens', 'head', (2, 3.5, 4.4)); r.cube('lens', 0, -2, .5, 4, 4, 3, lambda s: s.base(BRASS, 'metal').art('front', 1, 1, ['wy', 'yy'], {'w': '#ffffff', 'y': LAMP}, 'wy'))
    r.part('blink', 'head'); r.cube('blink', 2, 1.4, 6.6, 4, 4, 1, lambda s: s.base('#9a5228', 'metal').clear('top', 'bottom', 'back')); r.cube('head', -2, 2, 4.6, 3, 3, 1, lambda s: s.base(DARK, 'metal').art('front', 1, 1, ['y'], {'y': LAMP}, 'y'))
    r.part('jaw', 'head', (0, 0, 2)); r.cube('jaw', 0, -2, 1.5, 6, 2, 6, plain(BRASS)); r.cube('head', 0, 5, 5, 2, 2, 1, plain(DARK))
    for e in (-1, 1): n = f'sway_ear{e}'; r.part(n, 'head', (3.6 * e, 6.6, -.5), (0, 0, -.5 * e)); r.cube(n, 0, 0, 0, 3, 5, 1, plain(BRASS, shade=1.3)); r.cube(n, 0, 1, .4, 1, 3, 1, plain('#8a4a2a')); r.part(f'tip{e}', n, (0, 4.6, 0), (.9, 0, 0)); r.cube(f'tip{e}', 0, 0, 0, 3, 3, 1, plain(BRASS))
    p = 'body'
    for i in range(5): n = f'tail{i}'; r.part(n, p, (0, 5, -5.4) if i == 0 else (0, 2, 0), (-.7, 0, 0) if i == 0 else (.12, 0, 0)); r.cube(n, 0, 0, 0, 3 if i % 2 else 2, 1, 3 if i % 2 else 2, plain(IRON)); r.cube(n, 0, 1, 0, 1, 1, 1, plain(DARK)); p = n
    r.part('pom', p, (0, 2, 0)); r.cube('pom', 0, 0, 0, 3, 3, 3, plain(BRASS))
    for i, (x, z) in enumerate(((-2.6, 3.6), (2.6, 3.6), (-2.6, -3.6), (2.6, -3.6))): r.part(f'leg{i}', 'body', (x, .6, z)); r.cube(f'leg{i}', 0, -4, 0, 2, 4, 2, plain(IRON)); r.cube(f'leg{i}', 0, -1, 0, 3, 2, 3, plain(BRASS)); r.part(f'paw{i}', f'leg{i}', (0, -4, 0)); r.cube(f'paw{i}', 0, -2.6, .5, 3, 3, 4, plain('#a85a2c'))
    r.save()

def crates():
    r = Rig('gear_crate', 256); r.part('root'); r.part('body', 'root')
    def wood(s): s.base('#a87a48', 'plank', shade=1.2); s.band(0, 1, '#6a4a2a', 'plank'); s.band(s.h - 1, s.h, '#6a4a2a', 'plank')
    r.cube('body', 0, 0, 0, 14, 10, 14, lambda s: [wood(s), s.top.__setitem__((slice(1, 13), slice(1, 13)), (*rgb('#1c1614'), 255)), s.art('front', 4, 2, ['..yy..', 'yyyyyy', '.yy.yy'[:6], 'yyyyyy', '..yy..'], {'y': BRASS})])
    for x in (-1, 1):
        for z in (-1, 1): r.cube('body', 6.6 * x, -.2, 6.6 * z, 3, 11, 3, plain(COP))
    r.part('lid', 'body', (0, 10, -7)); r.cube('lid', 0, 0, 7, 15, 2, 15, wood); r.cube('lid', 0, .2, 7, 3, 2, 16, plain(COP), .1); r.cube('lid', 0, -2, 14.8, 4, 4, 1, plain(BRASS))
    r.save()
    r = Rig('jackbox', 256); r.part('root')                                                                                   # ящик-стрибунець: під дном пружина, у щілині очі
    spring(r, 'coil', 'root', (0, 0, 0), 4, 8, IRON, 2); r.part('body', 'root', (0, 8, 0))
    r.cube('body', 0, 0, 0, 13, 9, 13, lambda s: [s.base('#a84a3a', 'plank', shade=1.2), s.band(0, 1, BRASS, 'metal'), s.band(8, 9, BRASS, 'metal'), s.top.__setitem__((slice(1, 12), slice(1, 12)), (*rgb('#1c1614'), 255)), s.art('front', 2, 0, ['kkkkkkkkk', 'kywk.kywk'.replace('.', 'k'), 'kkkkkkkkk'], {'k': '#1c1614', 'y': LAMP, 'w': '#ffffff'}, 'yw')])
    r.part('lid', 'body', (0, 9, -6.5)); r.cube('lid', 0, 0, 6.5, 14, 2, 14, lambda s: s.base('#c85a44', 'plank').band(0, 2, BRASS, 'metal')); r.part('crank', 'body', (7, 4, 0)); r.cube('crank', 1, -1, 0, 3, 2, 2, plain(BRASS)); r.cube('crank', 2.6, -1, 2, 1, 2, 6, plain(BRASS)); r.cube('crank', 4, -1, 4.6, 3, 2, 2, plain('#4a2a1e', 'plank'))
    spring(r, 'jack', 'body', (0, 4, 0), 5, 4, IRON, 3); r.part('clown', 'jack', (0, 15, 0))
    r.cube('clown', 0, 0, 0, 8, 7, 7, lambda s: s.base('#e8d8c0', 'skin').art('front', 0, 1, ['.kk..kk.', 'kywkkywk', '.kk..kk.', '...rr...', 'r..rr..r', '.rrrrrr.'], {'k': DARK, 'y': LAMP, 'w': '#ffffff', 'r': '#c83a30'}, 'yw'))
    for e in (-1, 1): r.part(f'horn{e}', 'clown', (2.6 * e, 6.6, 0), (0, 0, -.8 * e)); r.cube(f'horn{e}', 0, 0, 0, 4, 7, 4, plain('#c83a30' if e < 0 else BRASS, 'cloth')); r.cube(f'horn{e}', 0, 6.6, 0, 3, 3, 3, plain(BRASS))
    r.save()

def mill():
    """Привід: клепаний стояк, маховик із ручкою, жорна й лоток."""
    r = Rig('mill', 256); r.part('root'); r.cube('root', 0, 0, 0, 20, 4, 20, lambda s: s.base('#6d6a70', 'leather', shade=1).specks(10, '#8f8c94')); r.cube('root', 0, 4, 0, 16, 7, 16, panel(COP, .16)); r.cube('root', 0, 4, 9, 8, 4, 4, lambda s: s.base(DARK, 'metal'))
    r.part('stone', 'root', (0, 11, 0)); r.cube('stone', 0, 0, 0, 13, 4, 13, lambda s: s.base('#a09a94', 'leather', 'rings', shade=1).specks(8, '#c8c2ba')); r.part('stone1', 'stone', (0, 0, 0), (0, .785, 0)); r.cube('stone1', 0, 0, 0, 13, 4, 13, lambda s: s.base('#a09a94', 'leather', 'rings', shade=1), -.1)
    r.part('hopper', 'root', (0, 17, 0))
    for e in (-1, 1): r.cube('root', 9 * e, 11, 0, 2, 14, 4, plain(IRON)); r.cube('hopper', 5 * e, 0, 0, 2, 5, 12, plain(BRASS)); r.cube('hopper', 0, 0, 5 * e, 8, 5, 2, plain(BRASS))
    r.cube('root', 0, 23, 0, 20, 2, 3, plain(IRON)); r.cube('hopper', 0, 5, 0, 2, 2, 2, plain(IRON))
    gear(r, 'wheel', 'root', (0, 10, 12), 8, 2); r.part('grip', 'wheel', (0, 6, 1)); r.cube('grip', 0, -1, 2.5, 2, 2, 5, plain('#5a3a22', 'plank')); gear(r, 'side', 'root', (11.6, 9, 4), 5, 2, VERD, BRASS, (0, 1.571, 0)); gear(r, 'side2', 'root', (11.6, 16, -2), 4, 2, BRASS, IRON, (0, 1.571, 0))
    r.part('ore', 'root', (0, 19, 0)); r.cube('ore', 0, 0, 0, 7, 6, 7, lambda s: s.base('#8a5a40', 'leather', shade=1.3).specks(14, '#f08a4a').specks(8, VERD)); r.save()
    r = Rig('ingot', 64); r.part('root'); r.cube('root', 0, 0, 0, 4, 2, 7, plain('#e08a50')); r.cube('root', 0, 2, 0, 2, 1, 5, plain('#f0a870')); r.save()

# ── II. дзвони, жуки, турель, прес ──────────────────────────────────────

def chimes():
    """Дзвін на стійці з молоточком; колір обідка відрізняє один від одного. Посередині скринька із замком-барабаном."""
    for i, (w, h, c) in enumerate(((11, 11, '#d8584a'), (9, 9, LAMP), (7, 7, '#5ab0e0'))):
        r = Rig(f'chime{i}', 128); r.part('root'); r.cube('root', 0, 0, 0, 12, 3, 8, plain(DARK)); r.cube('root', 0, 3, -3, 3, 25, 3, panel(COP, .2)); r.cube('root', 0, 26, 1, 3, 2, 7, plain(COP))
        r.part('bell', 'root', (0, 26, 3)); r.cube('bell', 0, -h, 0, w - 2, h, w - 2, plain(BRASS, shade=1.5)); r.cube('bell', 0, -h - 2, 0, w, 3, w, lambda s: [s.base(c, 'metal'), s.glow['side'].__setitem__((1, slice(None)), (*rgb(c), 255))]); r.cube('bell', 0, -1, 0, 3, 2, 3, plain(IRON)); r.part('clap', 'bell', (0, -h, 0)); r.cube('clap', 0, -4, 0, 2, 4, 2, plain(IRON))
        r.part('hammer', 'root', (0, 14, -4), (.5, 0, 0)); r.cube('hammer', 0, 0, -1, 1, 9, 1, plain('#6a4a2a', 'plank')); r.cube('hammer', 0, 8, 0, 3, 3, 5, plain(IRON)); r.save()
    r = Rig('songbox', 256); r.part('root'); r.cube('root', 0, 0, 0, 16, 9, 12, panel(COP, .2)); r.cube('root', 0, 0, 0, 17, 2, 13, plain(BRASS))
    r.part('drum', 'root', (0, 9, 0)); r.cube('drum', 0, -3, 0, 11, 6, 6, lambda s: s.base(BRASS, 'metal').specks(18, DARK)); r.part('drum1', 'drum', (0, 0, 0), (.785, 0, 0)); r.cube('drum1', 0, -3, 0, 11, 6, 6, lambda s: s.base(BRASS, 'metal').specks(18, DARK), -.1)
    for e in (-1, 1): r.part(f'door{e}', 'root', (8 * e, 9, 0)); r.cube(f'door{e}', -4 * e, 0, 0, 8, 4, 12, panel(COP, .1)); r.cube('root', 9 * e, 3, 0, 1, 4, 4, plain(IRON))
    r.save()

def parts():
    r = Rig('part_heart', 128); r.part('root'); gear(r, 'g', 'root', (0, 0, 0), 6, 3); r.part('core', 'root'); r.cube('core', 0, -2, 0, 4, 4, 6, lambda s: [s.base(CYAN, 'skin'), [s.glow[k].__setitem__((slice(None), slice(None)), (*rgb(CYAN), 255)) for k in ('side',)]]); r.save()
    r = Rig('part_bulb', 128); r.part('root'); r.cube('root', 0, -7, 0, 6, 3, 6, panel(COP)); r.cube('root', 0, -4, 0, 5, 1, 5, plain(BRASS)); r.cube('root', 0, -3, 0, 5, 7, 5, lambda s: [s.base('#bff2ff', 'skin', shade=1.4), s.art('front', 1, 1, ['.w.', 'yyy', '.y.', '.y.', 'yyy'], {'w': '#ffffff', 'y': LAMP}, 'wy')]); r.cube('root', 0, 4, 0, 3, 2, 3, plain('#dff8ff', 'skin'))
    for e in (-1, 1): r.cube('root', 3 * e, -4, 0, 1, 9, 1, plain(BRASS)); r.cube('root', 0, -4, 3 * e, 1, 9, 1, plain(BRASS))
    r.save()
    r = Rig('part_spring', 128); r.part('root'); r.cube('root', 0, -6, 0, 7, 1, 7, plain(BRASS)); spring(r, 'c', 'root', (0, -5, 0), 5, 6, '#b8bcc8', 2); r.cube('root', 0, 5, 0, 7, 1, 7, plain(BRASS)); r.save()

def mite():
    """Іржавий жук: панцир-шестерня, шість гачків, щелепи-кусачки."""
    r = Rig('rustmite', 128); r.part('root'); r.part('body', 'root', (0, 4, 0)); r.cube('body', 0, 0, -1, 9, 4, 11, rusty(RUST, 14)); r.cube('body', 0, -1, 0, 6, 2, 10, plain(DARK))
    for e in (-1, 1): r.part(f'wing{e}', 'body', (.4 * e, 4, 4), (0, 0, -.12 * e)); r.cube(f'wing{e}', 2.6 * e, -.4, -5, 5, 2, 11, rusty('#a85a2a', 10)); r.cube(f'wing{e}', 5 * e, -2, -5, 2, 3, 9, rusty('#7a3c20', 4))
    r.cube('body', 0, 4, -1, 2, 2, 8, plain(IRON)); r.part('head', 'body', (0, 1, 5)); r.cube('head', 0, -1, 2, 6, 4, 4, lambda s: s.base('#5a2e1e', 'leather').art('front', 0, 1, ['yy..yy', 'oy..yo'], {'y': '#ffd23a', 'o': HOT}, 'yo'))
    for e in (-1, 1): r.part(f'jaw{e}', 'head', (2 * e, 0, 4), (0, -.3 * e, 0)); r.cube(f'jaw{e}', 0, -1, 2, 1, 2, 5, plain(IRON)); r.cube(f'jaw{e}', -1 * e, -1, 4, 2, 2, 1, plain('#c8ccd4')); r.part(f'sway_feel{e}', 'head', (1.6 * e, 3, 3), (-.6, 0, -.4 * e)); r.cube(f'sway_feel{e}', 0, 0, 0, 1, 6, 1, plain(DARK)); r.cube(f'sway_feel{e}', 0, 6, 0, 2, 1, 2, plain(BRASS))
    for i in range(6): e = -1 if i < 3 else 1; j = i % 3; r.part(f'leg{i}', 'body', (3.6 * e, 0, 3 - 3.4 * j), (0, .5 * e * (j - 1), 0)); r.part(f'hip{i}', f'leg{i}', (0, 0, 0), (0, 0, .5 * e)); r.cube(f'hip{i}', 2.5 * e, -1, 0, 5, 1, 1, plain(IRON)); r.part(f'foot{i}', f'hip{i}', (5 * e, 0, 0), (0, 0, -1.7 * e)); r.cube(f'foot{i}', 2.5 * e, -1, 0, 6, 1, 1, rusty('#6a3420', 2))
    r.save()

def sentry():
    """Вартова турель: тринога, поворотна голова з лінзою, самостріл на кілочки; на потилиці стирчить її пружина."""
    r = Rig('sentry', 256); r.part('root')
    for i in range(3): a = i * 2.094 + .5; n = f'leg{i}'; r.part(n, 'root', (0, 14, 0), (0, a, 0)); r.part(n + 'b', n, (0, 0, 2), (-.55, 0, 0)); r.cube(n + 'b', 0, -15, 0, 3, 16, 3, panel(COP, .25)); r.cube(n + 'b', 0, -16, 1, 5, 2, 5, plain(DARK))
    r.cube('root', 0, 12, 0, 8, 4, 8, plain(BRASS)); gear(r, 'ring', 'root', (0, 17, 0), 7, 2, VERD, IRON, (1.571, 0, 0)); r.part('head', 'root', (0, 18, 0))
    def face(s): panel(COP, .14)(s); s.art('front', 2, 2, ['.kkkkkk.', 'kkrrrrkk', 'krrwwrrk', 'krrwwrrk', 'kkrrrrkk', '.kkkkkk.'], {'k': DARK, 'r': '#ff4a3a', 'w': '#fff0d0'}, 'rw')
    r.cube('head', 0, 0, 0, 12, 10, 13, face); r.cube('head', 0, 10, -1, 8, 3, 9, plain(BRASS)); r.part('lens', 'head', (0, 5, 6.6)); r.cube('lens', 0, -3, 1, 6, 6, 3, lambda s: s.base(BRASS, 'metal').art('front', 1, 1, ['rrrr', 'rwwr', 'rwwr', 'rrrr'], {'r': '#ff4a3a', 'w': '#fff0d0'}, 'rw'))
    r.part('lid', 'head', (0, 10, 6)); r.cube('lid', 0, -1, 1.6, 10, 2, 4, plain('#9a5228'))
    for e in (-1, 1): r.part(f'gun{e}', 'head', (7.6 * e, 4, 1)); r.cube(f'gun{e}', 0, -2, 0, 3, 4, 8, plain(IRON)); r.cube(f'gun{e}', 0, -1, 7, 2, 2, 7, plain(DARK)); r.cube(f'gun{e}', 0, -1.4, 10.6, 3, 3, 1, plain(BRASS))
    r.part('horn', 'head', (4, 12, -3), (.3, 0, -.3)); r.cube('horn', 0, 0, 0, 2, 5, 2, plain(IRON)); r.cube('horn', 0, 5, 0, 4, 3, 4, plain(BRASS))
    spring(r, 'spring', 'head', (0, 4, -6.5), 5, 5, '#c8ccd8', 2, (-1.571, 0, 0)); r.save()

def press():
    r = Rig('press', 256); r.part('root'); r.cube('root', 0, 0, 0, 30, 4, 20, panel('#5c5a64', 0)); r.cube('root', 0, 4, 0, 14, 2, 12, plain(BRASS))
    for e in (-1, 1): r.cube('root', 12 * e, 4, -2, 4, 40, 6, panel(COP, .22)); r.cube('root', 12 * e, 4, -2, 6, 4, 8, plain(BRASS)); gear(r, f'gear{e}', 'root', (12 * e, 42, 3), 6, 2, VERD if e > 0 else BRASS, IRON); r.cube('root', 12 * e, 24, 1.4, 2, 12, 1, lambda s: s.base('#5a1e18', 'skin').art('front', 0, 1, ['oo', '..'] * 5, {'o': HOT}, 'o'))
    r.cube('root', 0, 40, -2, 30, 7, 8, panel(COP, .16)); r.cube('root', 0, 47, -2, 12, 3, 6, plain(IRON)); r.part('ram', 'root', (0, 40, -2)); r.cube('ram', 0, -12, 0, 4, 14, 4, plain('#c8ccd4')); r.cube('ram', 0, -18, 0, 16, 7, 12, panel(IRON, 0)); r.cube('ram', 0, -19, 0, 14, 1, 10, plain(DARK)); r.save()
    r = Rig('newbody', 256); r.part('root'); r.part('legs', 'root')                                                                    # нове тіло автомата: складається по шматку
    for e in (-1, 1): r.cube('legs', 2 * e, 0, 0, 3, 9, 3, panel(COP, .1)); r.cube('legs', 2 * e, 0, .5, 4, 2, 5, plain(BRASS))
    r.part('chest', 'root', (0, 9, 0)); r.cube('chest', 0, 0, 0, 8, 10, 5, lambda s: [panel(COP, .1)(s), s.art('front', 2, 2, ['kkkk', 'kcck', 'kcck', 'kkkk'], {'k': DARK, 'c': CYAN}, 'c')])
    for e, n in ((-1, 'r'), (1, 'l')): r.part('arm_' + n, 'chest', (5.6 * e, 9, 0)); r.cube('arm_' + n, 0, -9, 0, 3, 10, 3, panel(COP, .1)); r.cube('arm_' + n, 0, -1, 0, 4, 3, 4, plain(VERD))
    r.part('head', 'chest', (0, 10, 0)); r.cube('head', 0, .5, 0, 7, 7, 7, lambda s: [panel(COP, .08)(s), s.art('front', 0, 2, ['kkkkkkk', 'kyykyyk', 'kkkkkkk'], {'k': DARK, 'y': LAMP}, 'y')]); r.cube('head', 0, 7, 0, 2, 2, 2, plain(BRASS)); key(r, 'key', 'chest', (0, 5, -2.5)); r.save()

# ── III. Дзиґар ─────────────────────────────────────────────────────────

def dzyhar():
    """Дзиґар: баштовий годинник, що встав на ноги. Груди — циферблат із дверцятами зозулі, права рука — молот, ліва — годинникова стрілка, на спині ключ."""
    r = Rig('dzyhar', 512); r.part('root'); r.part('hips', 'root', (0, 17, 0)); r.cube('hips', 0, -3, 0, 14, 7, 10, panel('#5c5a64', 0)); r.cube('hips', 0, 1, 0, 16, 3, 12, plain(BRASS)); gear(r, 'waist', 'hips', (0, 5, 0), 7, 3, VERD, IRON, (1.571, 0, 0)); r.part('body', 'hips', (0, 6, 0))
    def case(s): panel(COP, .16)(s); s.band(0, 2, BRASS, 'metal'); s.band(s.h - 2, s.h, BRASS, 'metal')
    r.cube('body', 0, 0, 0, 22, 20, 14, case)
    for e in (-1, 1): r.cube('body', 11 * e, 0, 5, 3, 21, 4, plain('#7a4a2a', 'plank')); r.cube('body', 11 * e, 0, -5, 3, 21, 4, plain('#7a4a2a', 'plank'))
    r.part('dial', 'body', (0, 11, 7.2))
    F = ['....yyyyyy....', '..yywwnnwwyy..', '.ywwwwwwwwwwy.', '.ywnwwwwwwnwy.', 'ywwwwwwwwwwwwy', 'ywwwwwwwwwwwwy', 'ynwwwwwwwwwwny', 'ynwwwwwwwwwwny', 'ywwwwwwwwwwwwy', 'ywwwwwwwwwwwwy', '.ywnwwwwwwnwy.', '.ywwwwwwwwwwy.', '..yywwnnwwyy..', '....yyyyyy....']
    r.cube('dial', 0, -7, 0, 14, 14, 1, lambda s: [s.clear('side', 'top', 'bottom'), s.art('front', 0, 0, F, {'y': BRASS, 'w': '#fff0cc', 'n': '#4a2a1e'}, 'w')], .1)
    r.part('hand1', 'dial', (0, 0, 1)); r.cube('hand1', 0, -1, 0, 1, 6, 1, plain(DARK)); r.part('hand2', 'dial', (0, 0, 1.5)); r.cube('hand2', 0, -1, 0, 1, 5, 1, plain('#a02a22')); r.cube('dial', 0, -1, 1.6, 2, 2, 1, plain(BRASS))
    r.part('roof', 'body', (0, 20, 0)); r.cube('roof', 0, 0, 0, 26, 3, 18, plain('#3f7f70', 'plank')); r.cube('roof', 0, 3, 0, 18, 3, 13, plain('#4f9c88', 'plank')); r.cube('roof', 0, -1, 0, 24, 1, 16, plain(BRASS))
    for e in (-1, 1): r.cube('roof', 12 * e, 3, 7, 2, 4, 2, plain(BRASS)); r.cube('roof', 12 * e, 3, -7, 2, 4, 2, plain(BRASS))
    r.part('head', 'roof', (0, 6, 1)); r.cube('head', 0, 0, 0, 12, 10, 10, lambda s: [panel(COP, .1)(s), s.art('front', 0, 2, ['kkkkkkkkkkkk', 'koyykkkkyyok', 'kyywkkkkwyyk', 'kkkkkkkkkkkk'], {'k': DARK, 'o': HOT, 'y': LAMP, 'w': '#ffffff'}, 'oyw')])
    r.part('blink', 'head'); r.cube('blink', 0, 4, 4.7, 12, 4, 1, lambda s: s.base('#9a5228', 'metal').cut('front', ['__....____..'.ljust(12, '_')] * 0).clear('top', 'bottom', 'back'))
    r.cube('head', 0, 7, .5, 14, 2, 12, plain(BRASS)); r.part('jaw', 'head', (0, 2, 0)); r.cube('jaw', 0, -4, 1, 10, 4, 10, lambda s: s.base(BRASS, 'metal').art('front', 1, 0, ['kwkwkwkw', 'wkwkwkwk'], {'k': DARK, 'w': '#e8dcc0'})); r.part('spire', 'head', (0, 9, 0)); r.cube('spire', 0, 0, 0, 6, 3, 6, plain('#4f9c88', 'plank')); r.cube('spire', 0, 3, 0, 2, 5, 2, plain(BRASS)); r.part('vane', 'spire', (0, 6, 0)); r.cube('vane', 0, 0, 0, 1, 3, 9, lambda s: s.base(BRASS, 'metal').cut('right', ['__...____', '.........', '__...____'])); r.cube('vane', 0, 0, 0, 1, 1, 1, plain(BRASS))
    r.part('cuckoo', 'body', (0, 3, 7)); [(r.part(f'door{e}', 'cuckoo', (4 * e, 0, 0)), r.cube(f'door{e}', -2 * e, -2, .6, 4, 5, 1, lambda s: s.base('#a84a3a', 'plank').art('front', 1, 2, ['yy'], {'y': BRASS}))) for e in (-1, 1)]; r.cube('cuckoo', 0, -2, .1, 7, 5, 1, plain('#1c1614'))
    key(r, 'key', 'body', (0, 11, -7), (0, 0, 0), 2)
    for i, (x, y) in enumerate(((-7, 15), (7, 15))): r.cube('body', x, y - 12, -7.6, 3, 10, 2, plain(VERD))
    # ноги: поршні з широкими стопами
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('leg_' + n, 'root', (5 * e, 17, 0)); r.limb('leg_' + n, 'shin_' + n, 0, -17, 0, 6, 17, 6, panel('#5c5a64', 0), 9); r.cube('shin_' + n, 0, -8, 1.4, 9, 4, 13, panel(COP, .2)); r.cube('shin_' + n, 0, -2, 0, 8, 4, 8, plain(BRASS)); r.cube('leg_' + n, 0, -6, 0, 8, 5, 8, panel(COP, .1))
        r.part('arm_' + n, 'body', (15 * e, 16, 0)); gear(r, 'joint_' + n, 'arm_' + n, (1.4 * e, 0, 0), 6, 4, BRASS if e < 0 else VERD, IRON, (0, 1.571, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -20, 0, 6, 22, 6, panel(COP, .14), 11); r.cube('fore_' + n, 0, -4, 0, 8, 5, 8, plain(BRASS))
    r.part('hammer', 'fore_r', (0, -10, 0)); r.cube('hammer', 0, -4, 0, 4, 5, 4, plain('#6a4a2a', 'plank')); r.cube('hammer', 0, -14, 0, 12, 11, 20, panel('#6a6872', 0)); r.cube('hammer', 0, -14.5, 0, 13, 12, 3, plain(BRASS)); [r.cube('hammer', 0, -13, 10.6 * e, 10, 9, 2, plain('#a8acb6')) for e in (-1, 1)]
    r.part('needle', 'fore_l', (0, -10, 0), (1.2, 0, 0)); r.cube('needle', 0, -3, 0, 5, 6, 5, plain(BRASS)); r.cube('needle', 0, -24, 0, 2, 22, 4, plain(DARK)); r.cube('needle', 0, -16, 0, 2, 7, 9, plain(DARK)); r.cube('needle', 0, -28, 0, 2, 5, 2, plain('#c8ccd4'))
    r.save()
    r = Rig('cuckoo_bomb', 128); r.part('root'); r.part('body', 'root'); r.cube('body', 0, -3, 0, 6, 6, 8, panel('#4a8ab0', 0)); r.cube('body', 0, -4, 0, 4, 1, 6, plain('#e8d8b8')); r.part('head', 'body', (0, 3, 3)); r.cube('head', 0, -1, 1, 5, 5, 5, lambda s: s.base('#5a9ac0', 'metal').art('right', 1, 1, ['yy', 'yk'], {'y': LAMP, 'k': DARK}, 'y').art('left', 2, 1, ['yy', 'ky'], {'y': LAMP, 'k': DARK}, 'y')); r.cube('head', 0, 0, 4.5, 2, 2, 3, plain(BRASS)); r.cube('head', 0, 4, 0, 1, 3, 3, plain('#c8443a'))
    for e in (-1, 1): r.part(f'wing{e}', 'body', (3 * e, 1, 0)); r.cube(f'wing{e}', 4 * e, 0, 0, 8, 1, 6, lambda s: s.base(BRASS, 'plank'))
    r.part('fuse', 'body', (0, 1, -4), (-.8, 0, 0)); r.cube('fuse', 0, 0, 0, 1, 4, 1, plain('#6a5a4a')); r.save()
    r = Rig('shaft_post', 128); r.part('root'); r.cube('root', 0, 0, 0, 12, 3, 12, plain('#5c5a64', 'leather')); r.cube('root', 0, 3, -4, 5, 14, 4, panel(COP, .2)); r.cube('root', 0, 15, -4, 7, 3, 6, plain(BRASS)); r.save()
    for n, R, c, h in (('cog_big', 11, COP, BRASS), ('cog_mid', 8, VERD, BRASS), ('cog_small', 5, BRASS, IRON)): r = Rig(n, 128); r.part('root'); gear(r, 'g', 'root', (0, 0, 0), R, 3, c, h); r.save()

# ── IV. котел ───────────────────────────────────────────────────────────

def boiler():
    r = Rig('steamheart', 512); r.part('root'); r.cube('root', 0, 0, 0, 28, 10, 28, lambda s: s.base('#7a4438', 'leather', shade=1.1).art('front', 6, 1, ['kkkkkkkkkkkkkkkk'] * 2 + ['kk' + 'ok' * 6 + 'kk'] * 6, {'k': '#1c1614', 'o': HOT}, 'o')); [s_brick(r, y) for y in (2, 6)]
    r.part('body', 'root', (0, 10, 0)); r.part('tank', 'body')
    for i in (0, 1): n = f'tank{i}'; r.part(n, 'tank', (0, 0, 0), (0, .785 * i, 0)); r.cube(n, 0, 0, 0, 22, 26, 22, panel(COP, .14), -.1 * i); [r.cube(n, 0, y, 0, 23, 2, 23, plain(BRASS), -.1 * i) for y in (3, 13, 22)]
    r.cube('tank', 0, 26, 0, 18, 4, 18, panel(COP, .2)); r.cube('tank', 0, 30, 0, 10, 3, 10, plain(BRASS)); r.part('pipe', 'tank', (7, 29, -5)); r.cube('pipe', 0, 0, 0, 5, 14, 5, panel(IRON, 0)); r.cube('pipe', 0, 13, 0, 7, 3, 7, lambda s: [s.base(DARK, 'metal'), s.top.__setitem__((slice(2, 5), slice(2, 5)), (*rgb('#0e0a0a'), 255))])
    r.part('valve', 'tank', (-5, 33, 2)); r.cube('valve', 0, -1, 0, 2, 5, 2, plain(IRON)); r.part('wheel', 'valve', (0, 4, 0)); r.cube('wheel', 0, 0, 0, 11, 2, 3, plain('#c8443a')); r.cube('wheel', 0, 0, 0, 3, 2, 11, plain('#c8443a'), -.05); r.part('hatch', 'root', (-8, 5, 14)); r.cube('hatch', -4, -4, .6, 9, 9, 1, panel(IRON, 0)); r.cube('hatch', -8, 0, 1.4, 2, 2, 2, plain(BRASS))
    r.save()
    r = Rig('leakpipe', 256); r.part('root'); r.cube('root', 0, 0, 0, 10, 2, 10, plain(DARK)); r.cube('root', 0, 2, 0, 6, 16, 6, panel(COP, .2)); r.cube('root', 0, 7, 0, 8, 2, 8, plain(BRASS)); r.part('cap', 'root', (0, 18, 0)); r.cube('cap', 0, 0, 0, 8, 4, 8, panel(VERD, 0, BRASS)); r.part('wheel', 'root', (0, 12, 4)); r.cube('wheel', 0, -4, 1, 2, 8, 1, plain('#c8443a')); r.cube('wheel', 0, -1, 1, 8, 2, 1, plain('#c8443a'), -.05); r.save()
def s_brick(r, y): r.cube('root', 0, y, 0, 28, 1, 28, plain('#4a2a24', 'leather'), .15)

def human(r, tall=12, arm=4, wide=8, high=12):
    r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, high, 0))
    for e, n in ((-1, 'r'), (1, 'l')): r.part('arm_' + n, 'body', ((wide + arm) / 2 * e, high - 2, 0)); r.part('leg_' + n, 'root', (2.4 * e, tall, 0))
def rustman():
    """Іржавець: водолазний шолом, у грудях діра, рука-гак."""
    r = Rig('rustman', 256); human(r, 12, 4, 10, 13)
    r.cube('head', 0, 0, 0, 9, 9, 9, lambda s: [rusty('#7a4a30', 10)(s), s.art('front', 1, 2, ['bbbbbbb', 'bkkkkkb', 'bkokokb', 'bkkkkkb', 'bbbbbbb'], {'b': '#a87a3a', 'k': '#160e0c', 'o': HOT}, 'o')]); r.cube('head', 0, 0, 0, 10, 2, 10, plain('#8a6232')); r.cube('head', 0, 9, 0, 3, 2, 3, rusty()); r.part('blink', 'head')
    r.cube('blink', 0, 4, 4.1, 5, 1, 1, lambda s: s.base('#160e0c', 'skin').clear('top', 'bottom', 'back'))
    r.cube('body', 0, 0, 0, 10, 13, 7, lambda s: [rusty(RUST, 16)(s), s.art('front', 2, 3, ['.kkkk.', 'kkhhkk', 'khyyhk', 'kkhhkk', '.kkk..'], {'k': '#160e0c', 'h': '#c84a1a', 'y': HOT}, 'hy')]); r.cube('body', -4, 10, -1, 5, 4, 9, rusty('#a05a2a', 5)); r.part('sway_back', 'body', (0, 12, -4)); r.cube('sway_back', 0, -12, 0, 8, 12, 1, lambda s: s.base('#4a3a34', 'cloth').ragged(5))
    for e, n in ((-1, 'r'), (1, 'l')): r.limb('arm_' + n, 'fore_' + n, 0, -11, 0, 4, 13, 4, rusty('#7a3c22' if e < 0 else '#8a5a3a', 6), 6, mirror=e > 0); r.limb('leg_' + n, 'shin_' + n, 0, -12, 0, 4, 12, 4, rusty('#5a3226', 6), 6, mirror=e > 0); r.cube('shin_' + n, 0, -6, 1, 5, 3, 7, rusty('#6a4a3a', 3))
    r.part('hook', 'fore_r', (0, -5, 0)); r.cube('hook', 0, -3, 0, 2, 4, 2, plain(IRON)); r.cube('hook', 0, -5, 2, 2, 2, 6, plain('#b8bcc4')); r.cube('hook', 0, -4, 5, 2, 5, 2, plain('#b8bcc4')); r.save()
def riveter():
    """Клепальник: худий, в окулярах, із самострілом на заклепки й балоном за спиною."""
    r = Rig('riveter', 256); human(r, 13, 3, 7, 12)
    r.cube('head', 0, 0, 0, 7, 8, 7, lambda s: [s.base('#7a8088', 'metal', shade=1.2).patches(RUST, 'moss', .3, ('side', 'top')), s.art('front', 0, 2, ['bbbbbbb', 'byybyyb', 'bywbywb', 'bbbbbbb'], {'b': '#4a3226', 'y': LAMP, 'w': '#ffffff'}, 'yw')]); r.cube('head', 0, 7, 0, 9, 1, 11, rusty('#8a5a2a', 4)); r.cube('head', 0, 8, 0, 7, 3, 7, rusty('#8a5a2a', 4)); r.part('blink', 'head'); r.cube('blink', 0, 3, 3.1, 7, 2, 1, lambda s: s.base('#4a3226', 'skin').clear('top', 'bottom', 'back'))
    r.part('jaw', 'head', (0, 1, 1)); r.cube('jaw', 0, -2, 0, 6, 2, 6, rusty('#6a4a3a', 2)); r.cube('body', 0, 0, 0, 7, 12, 5, lambda s: [s.base('#6a7078', 'metal').patches(RUST, 'moss', .35, ('side',)), s.band(8, 10, '#4a3226', 'leather')]); r.cube('body', 0, 2, -5, 6, 9, 5, panel(VERD, .1)); r.cube('body', 0, 11, -5, 2, 2, 2, plain(BRASS))
    for e, n in ((-1, 'r'), (1, 'l')): r.limb('arm_' + n, 'fore_' + n, 0, -10, 0, 3, 12, 3, plain('#6a7078'), 6, mirror=e > 0); r.cube('arm_' + n, 0, -1, 0, 4, 3, 5, rusty('#8a5a2a', 3)); r.limb('leg_' + n, 'shin_' + n, 0, -13, 0, 3, 13, 3, plain('#5a5e66'), 6, mirror=e > 0); r.cube('shin_' + n, 0, -7, 1, 4, 2, 6, plain(DARK))
    r.part('tool', 'fore_r', (0, -5, 0), (1.5, 0, 0)); r.cube('tool', 0, -2, 0, 3, 4, 5, plain(COP)); r.cube('tool', 0, 1, 0, 2, 9, 3, plain(DARK)); r.cube('tool', 0, 9, 0, 4, 3, 5, plain(BRASS)); r.cube('tool', 0, 3, -2.6, 2, 5, 3, plain(RUST)); r.save()
def pop():
    """Казанок-підривник: чотири лапки, кришка підскакує, манометр росте на лобі."""
    r = Rig('popkettle', 256); r.part('root'); r.part('body', 'root', (0, 6, 0)); r.cube('body', 0, 0, 0, 11, 13, 11, lambda s: [panel(COP, .3)(s), s.band(0, 2, BRASS, 'metal'), s.art('front', 1, 4, ['kk.....kk', 'kyk...kyk', '.kk...kk.', '.........', '.kwkwkwk.', '.wkwkwkw.'], {'k': DARK, 'y': HOT, 'w': '#e8dcc0'}, 'y')])
    r.cube('body', 0, -1, 0, 9, 1, 9, plain(DARK)); r.part('lid', 'body', (0, 13, -5)); r.cube('lid', 0, 0, 5, 12, 2, 12, plain(BRASS)); r.cube('lid', 0, 2, 5, 6, 2, 6, plain(COP)); r.cube('lid', 0, 4, 5, 2, 2, 2, plain('#c8443a')); r.part('spout', 'body', (5.5, 8, 0), (0, 0, -.7)); r.cube('spout', 0, 0, 0, 3, 7, 3, plain(COP)); r.part('handle', 'body', (-5.5, 7, 0)); r.cube('handle', -2, -3, 0, 4, 1, 2, plain(IRON)); r.cube('handle', -2, 3, 0, 4, 1, 2, plain(IRON)); r.cube('handle', -4, -3, 0, 1, 7, 2, plain(IRON))
    for i, (x, z) in enumerate(((-3.6, 3.6), (3.6, 3.6), (-3.6, -3.6), (3.6, -3.6))): r.part(f'foot{i}', 'root', (x, 6, z)); r.cube(f'foot{i}', 0, -5, 0, 3, 5, 3, plain(IRON)); r.cube(f'foot{i}', 0, -6, .6, 4, 2, 5, plain(DARK))
    r.save()
def windkey():
    r = Rig('windkey', 128); r.part('root'); r.cube('root', 0, -3, 0, 7, 7, 2, panel(COP, .1)); key(r, 'key', 'root', (0, 0, -1), (0, 0, 0), 1); r.save()

for f in (pup, crates, mill, tower, chimes, parts, mite, sentry, press, dzyhar, boiler, rustman, riveter, pop, windkey): f()
