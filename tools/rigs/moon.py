"""Вовкулака: його друга подоба, вовки-привиди, альфа зі зграєю, гончаки, ловчі, пеньок із ножем, капкан і сліди оленя."""
import math
IRON, GOLD, BONE, SKIN = '#8e949c', '#c9973a', '#e6dcc4', '#c58f6e'

_ragged = Skin.ragged
def _open(s, n, end='bottom', keep=0):
    """Рваний край без кришки: інакше під бахромою висить темна пластина."""
    _ragged(s, n, end, keep); (s.bottom if end == 'bottom' else s.top)[...] = 0; return s
Skin.ragged = _open

def snout_art(s, nose='#15131a'): s.art('front', 0, 0, ['n' * s.w, '.' + 'n' * (s.w - 2) + '.'], {'n': nose})

# ── подоба Вовкулаки ────────────────────────────────────────────────────

def werewolf():
    """Звір на двох ногах: широкі груди, грива, лапи до колін, пальцехідні ноги й рештки людського вбрання."""
    r = Rig('werewolf', 256); F, D, L, EYE = '#4b4550', '#2c2833', '#8b8390', {'y': '#ffb52e', 'w': '#fff3c0', 'k': '#120f16'}
    fur = lambda c=F, sh=1.2: (lambda s: s.base(c, 'fur', shade=sh, spread=.8))
    r.part('root'); r.part('hips', 'root', (0, 17, -1))
    r.cube('hips', 0, -3, 0, 9, 8, 7, lambda s: [s.base('#3d4c66', 'cloth', shade=1), s.band(0, 2, '#5b3b24', 'leather'), s.art('front', 3, 0, ['ggg', 'g.g'], {'g': GOLD})])
    for n, z, w in (('sway_front', 3.6, 7), ('sway_back', -3.6, 8)): r.part(n, 'hips', (0, -1, z)); r.cube(n, 0, -8, 0, w, 8, 1, lambda s: s.base('#33415a', 'cloth', shade=1.6).ragged(5))
    r.part('body', 'hips', (0, 4.4, .4), (.34, 0, 0))
    def chest(s): s.base(F, 'fur', shade=1.1, spread=.8); s.art('front', 4, 1, ['.lllll.', 'lllLlll', 'llLLLll', 'lllLlll', '.llLll.', '.lllll.', '..lLl..', '..lll..', '...l...'], {'l': L, 'L': '#a59dab'})
    r.cube('body', 0, 0, 0, 11, 7, 8, lambda s: s.base(F, 'fur', shade=1, spread=.8).art('front', 3, 0, ['.lll.', 'lLlLl', '.lLl.', 'lLlLl', '.lll.', '..l..'], {'l': L, 'L': '#a59dab'})); r.cube('body', 0, 6, .6, 15, 9, 10, chest)
    r.cube('body', 0, 9.6, -1, 17, 7, 12, lambda s: s.base(D, 'fur', shade=1.5, spread=.95).ragged(5).cut('front', ['....' + '_' * 9 + '....'] * 7), .2)                       # грива на плечах
    for i in range(4): r.part('mane%d' % i, 'body', (0, 13.4 - i * 3.4, -5.4 + (i > 1) * .8), (-.75 - i * .12, 0, 0)); r.cube('mane%d' % i, 0, 0, 0, 7 - i, 5, 2, lambda s: s.base(D, 'fur', shade=1.8, spread=1).ragged(3, 'top'))
    r.cube('body', -4.9, 8, 5.4, 5, 5, 1, lambda s: s.base('#6d2a22', 'cloth').ragged(3).clear('back'), -.05)                                                    # клапоть сорочки
    # голова
    r.part('head', 'body', (0, 13.4, 4.4), (-.3, 0, 0))
    def skull(s): s.base(F, 'fur', shade=.9, spread=.8); s.art('front', 0, 1, ['DD.....DD', 'kDD...DDk', 'kyykDkyyk', '.kwk.kwk.', '..k...k..'], {**EYE, 'D': '#1f1b26'}, 'yw')
    r.cube('head', 0, 0, 1.4, 9, 8, 8, skull)
    r.cube('head', 0, .6, 8, 5, 4, 6, lambda s: [s.base('#5d5663', 'fur', shade=.8, spread=.7), s.art('front', 0, 0, ['.nnn.', '.nnn.', '..n..'], {'n': '#15131a'}), [s.art(f, 0, 3, ['w.w.w.' if f == 'left' else '.w.w.w'], {'w': '#f7f0dc'}) for f in ('right', 'left')]])
    for e in (-1, 1): r.cube('head', 1.9 * e, -1.2, 10.1, 1, 2, 1, lambda s: s.base('#f7f0dc', 'bone', shade=1))
    r.part('jaw', 'head', (0, 1, 4.6), (.1, 0, 0)); r.cube('jaw', 0, -2, 3, 5, 2, 6, lambda s: [s.base('#494350', 'fur', shade=.8), s.art('front', 0, 0, ['w...w'], {'w': '#f7f0dc'}), [s.art(f, 0, 0, ['w.w.w.'], {'w': '#f7f0dc'}) for f in ('right', 'left')]]); r.cube('jaw', 0, -.6, 3.2, 3, 1, 5, lambda s: s.base('#a8404e', 'skin'))
    r.part('blink', 'head'); r.cube('blink', 0, 3.4, 5, 9, 2, 1, lambda s: s.base(D, 'fur').cut('front', ['.___.___.'.replace('_', '.')]).clear('top', 'bottom', 'back').cut('front', ['...___...'] * 2))
    for e in (-1, 1):
        def ear(s, e=e): s.base(D, 'fur', shade=1.2); c = ['__.__', '__.._' if e > 0 else '_..__', '_...' + '_', '.....', '.....', '.....']; s.cut('front', c); s.cut('back', [x[::-1] for x in c]); s.clear('right', 'left', 'top'); s.art('front', 1, 3, ['.p.', 'ppp', 'ppp'], {'p': '#8f5a62'})
        r.part('ear%d' % e, 'head', (3.1 * e, 7, -.4), (-.1, -.25 * e, -.24 * e)); r.cube('ear%d' % e, 0, 0, 0, 5, 7, 2, ear)
        r.part('ruff%d' % e, 'head', (4.4 * e, 5, 0), (0, .35 * e, .2 * e)); r.cube('ruff%d' % e, .3 * e, -8, 0, 2, 10, 6, lambda s: s.base(D, 'fur', shade=1.7, spread=.95).ragged(5))
    # лапи
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (8.2 * e, 11.4, .8), (-.34, 0, 0)); r.cube('arm_' + n, .4 * e, -4, 0, 7, 8, 7, lambda s: s.base(D, 'fur', shade=1.5, spread=.95).ragged(3))
        r.limb('arm_' + n, 'fore_' + n, .4 * e, -11, 0, 5, 14, 5, fur(), 4); r.parts[-1]['at'][1] = -8
        for q in r.quads[-2:]: pass
        r.quads.pop(); r.cube('fore_' + n, 0, -10, 0, 6, 11, 6, lambda s: s.base(F, 'fur', shade=1.4, spread=.85).ragged(2)); r.cube('fore_' + n, 0, -9.6, -3.2, 4, 7, 2, lambda s: s.base(D, 'fur', shade=1.6, spread=1).ragged(4))
        r.part('hand_' + n, 'fore_' + n, (0, -9.6, 0)); r.cube('hand_' + n, 0, -4, .2, 6, 5, 5, lambda s: s.base('#38323e', 'skin', shade=1))
        for i in range(3): f = f'claw_{n}{i}'; r.part(f, 'hand_' + n, ((i - 1) * 2, -3.6, 1.4), (-.25, 0, (i - 1) * .14)); r.cube(f, 0, -5, 0, 1, 5, 2, lambda s: s.base('#ece2cc', 'bone', shade=1.6).cut('right', ['..', '..', '..', '._', '._']).cut('left', ['..', '..', '..', '_.', '_.']))
        r.part('thumb_' + n, 'hand_' + n, (-2.8 * e, -1.6, 1.6), (-.3, 0, -.5 * -e)); r.cube('thumb_' + n, 0, -4, 0, 1, 4, 1, lambda s: s.base('#ece2cc', 'bone', shade=1.4))
        # нога: стегно, гомілка, плесно
        r.part('leg_' + n, 'root', (3.4 * e, 17, -1)); r.cube('leg_' + n, 0, -8, 0, 6, 10, 7, lambda s: s.base('#3d4c66', 'cloth', shade=1.3).ragged(3))
        r.cube('leg_' + n, 0, -8, 0, 5, 9, 6, fur()); r.part('shin_' + n, 'leg_' + n, (0, -8, 0)); r.cube('shin_' + n, 0, -8, 0, 4, 9, 4, fur(F, 1.3))
        r.part('foot_' + n, 'shin_' + n, (0, -8, 0)); r.cube('foot_' + n, 0, -5, 0, 3, 6, 3, fur(D, 1)); r.part('paw_' + n, 'foot_' + n, (0, -5, 0)); r.cube('paw_' + n, 0, -1.6, 1.8, 5, 3, 7, lambda s: s.base('#38323e', 'fur', shade=1))
        for i in range(3): r.cube('paw_' + n, (i - 1) * 1.7, -1.6, 5.9, 1, 2, 2, lambda s: s.base('#ece2cc', 'bone', shade=1.2))
    r.part('tail0', 'hips', (0, 2, -3.6), (.7, 0, 0)); r.cube('tail0', 0, -8, 0, 4, 9, 4, lambda s: s.base(F, 'fur', shade=1.3, spread=.9)); r.part('tail1', 'tail0', (0, -7.4, 0), (.2, 0, 0)); r.cube('tail1', 0, -10, 0, 5, 11, 5, lambda s: s.base(D, 'fur', shade=1.8, spread=1).ragged(4))
    r.save()
    # та сама лапа для виду від першої особи
    r = Rig('werewolf_paw', 128); r.part('root'); r.part('fore', 'root'); r.cube('fore', 0, -10, 0, 6, 16, 6, lambda s: s.base(F, 'fur', shade=1.4, spread=.85)); r.cube('fore', 0, -9.6, -3.2, 4, 12, 2, lambda s: s.base(D, 'fur', shade=1.6, spread=1).ragged(4))
    r.part('hand', 'fore', (0, -9.6, 0)); r.cube('hand', 0, -4, .2, 6, 5, 5, lambda s: s.base('#38323e', 'skin', shade=1))
    for i in range(3): r.part('claw%d' % i, 'hand', ((i - 1) * 2, -3.6, 1.4), (-.25, 0, (i - 1) * .14)); r.cube('claw%d' % i, 0, -6, 0, 1, 6, 2, lambda s: s.base('#ece2cc', 'bone', shade=1.6).cut('right', ['..', '..', '..', '..', '._', '._']).cut('left', ['..', '..', '..', '..', '_.', '_.']))
    r.part('thumb', 'hand', (2.8, -1.6, 1.6), (-.3, 0, .5)); r.cube('thumb', 0, -4, 0, 1, 4, 1, lambda s: s.base('#ece2cc', 'bone', shade=1.4))
    r.save()

# ── вовки ───────────────────────────────────────────────────────────────

def wolf(name, F, D, L, eye, white='#ffffff', mane=2, extra=None, ghost=False, short=False):
    """Вовк: таз на висоті 12, холка вища за круп. ghost — низ розвіюється туманом."""
    r = Rig(name, 128); P = {'y': eye, 'w': white, 'k': '#101018', 'n': '#15131a', 'l': L, 'f': '#f7f0dc'}
    fur = lambda c, sh=1.1, sp=.8: (lambda s: s.base(c, 'fur', shade=sh, spread=sp))
    def lit(s, n=9):
        if ghost: s.specks(n, eye, ('side',)); g = s.glow['side']; m = (s.side[..., :3] == rgb(eye)).all(-1) & (s.side[..., 3] > 0); g[m] = s.side[m]
    r.part('root'); r.part('body', 'root', (0, 12, 0))
    r.cube('body', 0, -4, 3.4, 8, 9, 9, lambda s: [fur(F)(s), s.band(7, 9, L, 'fur', None, ('top', 1)), lit(s)]); r.cube('body', 0, -3, -4.4, 7, 7, 9, lambda s: [fur(F, 1)(s), s.band(5, 7, L, 'fur', ['right', 'left'], ('top', 1)), lit(s, 5)])
    def ruff(s): s.base(D, 'fur', shade=1.6, spread=.95); s.ragged(4)
    r.cube('body', 0, -3 + (4 - mane), 4, 9 + mane, 6 + mane, 7, ruff)
    for i in range(3 + mane // 2): r.part('mane%d' % i, 'body', (0, 5.4 - i * .3, 4 - i * 3), (-.9, 0, 0)); r.cube('mane%d' % i, 0, 0, 0, 4 + mane // 2, 2 + mane, 1, lambda s: s.base(D, 'fur', shade=1.8, spread=1).ragged(2 + mane // 2, 'top'))
    r.part('neck', 'body', (0, 2.4, 7), (.62, 0, 0)); r.cube('neck', 0, -1, 0, 6, 8, 7, lambda s: [s.base(D, 'fur', shade=1.4, spread=.9), lit(s, 4)])
    r.part('head', 'neck', (0, 6, .6), (-.62, 0, 0))
    r.cube('head', 0, -2, 1.6, 7, 6, 6, lambda s: [s.base(F, 'fur', shade=.9), s.art('front', 0, 1, ['kk...kk', 'kyk.kyk', '.wk.kw.'], P, 'yw'), s.art('right', 0, 2, ['y'], P, 'y'), s.art('left', 5, 2, ['y'], P, 'y')])
    r.part('blink', 'head'); r.cube('blink', 0, 0, 4.16, 7, 2, 1, lambda s: s.base(D, 'fur').clear('top', 'bottom', 'back').cut('front', ['...' + '_' + '...'] * 2))
    n = 3 if short else 5
    r.cube('head', 0, -1.4, 4.6 + n / 2, 3, 3, n, lambda s: [s.base(L, 'fur', shade=.6), snout_art(s), [s.art(f, 0, 2, ['f.f.f'[:n]], P) for f in ('right', 'left')]])
    r.part('jaw', 'head', (0, -1.2, 3.6)); r.cube('jaw', 0, -1, 1 + n / 2, 3, 1, n, lambda s: s.base('#4a3a40' if not ghost else D, 'fur').art('front', 0, 0, ['f.f'], P)); r.cube('jaw', 0, -.3, .6 + n / 2, 2, 1, n - 1, lambda s: s.base('#b04a58' if not ghost else eye, 'skin'), -.1)
    for e in (-1, 1):
        def ear(s, e=e):
            s.base(D, 'fur', shade=1); s.clear('right', 'left', 'top')
            c = ['_.__', '_.._', '....', '....'] if e > 0 else ['__._', '_.._', '....', '....']; s.cut('front', c); s.cut('back', [x[::-1] for x in c]); s.art('front', 1, 2, ['pp', 'pp'], {'p': '#8f5a62' if not ghost else eye})
        r.part('ear%d' % e, 'head', (2.3 * e, 3.6, 1), (0, -.1 * e, -.12 * e)); r.cube('ear%d' % e, 0, 0, 0, 4, 4, 1, ear)
        r.part('ruff%d' % e, 'head', (3.4 * e, 1.6, .6), (0, .3 * e, .18 * e)); r.cube('ruff%d' % e, 0, -5, 0, 1, 7, 4, lambda s: s.base(D, 'fur', shade=1.6, spread=.95).ragged(4))
    for e, a in ((-1, 'r'), (1, 'l')):
        for z, b in ((5.4, 'f'), (-6.4, 'b')):
            h, k = f'hip_{a}{b}', f'hoof_{a}{b}'; r.part(h, 'root', (2.4 * e, 12, z))
            def paint(s): s.base(F, 'fur', shade=1.1); s.band(9, 13, D if not ghost else L, 'fur', None, ('top', 2)); (s.ragged(4) if ghost else None)
            r.limb(h, k, 0, -12, 0, 3, 13, 3, paint, 6); r.cube(h, 0, -4.4, 0 if b == 'f' else -.4, 4, 6, 5, lambda s: s.base(F, 'fur', shade=1.2).ragged(1))
            if not ghost: r.cube(k, 0, -6, 1, 4, 2, 5, lambda s: [s.base(D, 'fur', shade=.8), s.art('front', 0, 1, ['f.ff'], P)])
    r.part('tail0', 'body', (0, 2.4, -8.6), (.55, 0, 0)); r.cube('tail0', 0, -6, 0, 3, 7, 3, fur(F)); r.part('tail1', 'tail0', (0, -5.4, 0), (.15, 0, 0)); r.cube('tail1', 0, -8, 0, 4, 9, 4, lambda s: s.base(D, 'fur', shade=1.8, spread=1).ragged(4))
    if extra: extra(r, P)
    r.save()

def horns(r, P):
    """Роги білого привида: гілляки з льоду."""
    A = ['#......#', '##..#.##', '.##.#.#.', '..####..', '...##...', '...##...', '...#....']
    for e in (-1, 1):
        def ant(s, e=e):
            s.clear('side', 'top', 'bottom')
            for f, flip in (('front', e < 0), ('back', e > 0)): s.art(f, 0, 0, [x[::-1] if flip else x for x in A], {'#': '#bfe6ff'}, '#')
        r.part('horn%d' % e, 'head', (1.4 * e, 3.6, .4), (-.35, -.4 * e, -.3 * e)); r.cube('horn%d' % e, 0, 0, 0, 8, 7, 1, ant)

def scars(r, P):
    """Альфа: рвані шрами, старе вухо, обламана стріла в холці."""
    r.cube('body', -4.1, -1, 3, 1, 5, 6, lambda s: s.base('#8a3a3a', 'skin').clear('front', 'back', 'top', 'bottom', 'right').cut('left', ['._..._', '_._.._', '__._._', '_._._.', '.__._.'.replace('.', '.')]), .06)
    r.part('arrow', 'body', (3, 6, 2), (.5, 0, -.5)); r.cube('arrow', 0, 0, 0, 1, 7, 1, lambda s: s.base('#7a5230', 'plank')); r.cube('arrow', 0, 6, 0, 3, 3, 1, lambda s: s.base('#d8d8e0', 'fur').cut('front', ['._.']).cut('back', ['._.']))
    for i in range(3): r.cube('head', -2.6 + i * .9, .4 + i * .4, 4.62, 1, 3, 1, lambda s: s.base('#a84848', 'skin').clear('back', 'top', 'bottom'), -.38)
    for x, h in ((-2.4, 3), (0, 4), (2.4, 3)): r.cube('neck', x, 6.4, -2.4, 1, h, 1, lambda s: s.base(BONE, 'bone', shade=1.4))

def collar(r, P):
    """Гончак ловчих: ошийник із шипами й срібна бляха."""
    r.cube('neck', 0, 1.6, 0, 7, 2, 8, lambda s: [s.base('#6d2a22', 'leather'), [s.art(f, 1, 0, ['s.s.s.s'[:s.face(f).shape[1] - 1]], {'s': '#dfe5ee'}) for f in ('front', 'right', 'left', 'back')]])
    for a in range(6): r.cube('neck', 3.8 * math.sin(a * 1.047), 2.2, 4.4 * math.cos(a * 1.047), 1, 1, 1, lambda s: s.base('#dfe5ee', 'metal'), .1)
    r.cube('body', 0, 4.6, -.4, 8, 1, 8, lambda s: s.base('#7a3b2a', 'leather', shade=1)); r.cube('body', 0, -4.4, 0, 8, 10, 2, lambda s: s.base('#5b3b24', 'leather'), .12)

# ── ловчі ───────────────────────────────────────────────────────────────

def human(r, tall=12, arm=4, wide=8): r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-(wide + arm) / 2, 10, 0)); r.part('arm_l', 'body', ((wide + arm) / 2, 10, 0)); r.part('leg_r', 'root', (-2, tall, 0)); r.part('leg_l', 'root', (2, tall, 0))
def face(s, iris='#7fa6c9', beard='#4a4643'):
    s.base(SKIN, 'skin'); s.art('front', 0, 2, ['bbb..bbb', '.wi..iw.', '...ss...', 'h.ssss.h', 'hhmmmmhh', '.hhhhhh.'], {'b': '#2c1d17', 'w': '#e9e4dc', 'i': iris, 's': '#a8714f', 'm': '#6e3b30', 'h': beard}); s.band(0, 5, beard, 'fur', ['back']); s.band(0, 3, beard, 'fur', ['right', 'left'], ('bottom', 2))

def netter():
    """Ловець: сітка через плече, рогатина, шкіряний лицар полювання."""
    r = Rig('netter'); human(r); C, R = '#5a4a34', '#c8b48a'
    r.cube('head', 0, 0, 0, 8, 8, 8, lambda s: face(s, '#8aa05a', '#7a4a26')); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 1, 1, lambda s: s.base('#a8714f', 'skin').cut('front', ['_..__.._']).clear('top', 'bottom', 'back'))
    r.part('hat', 'head', (0, 5.4, 0)); r.cube('hat', 0, 0, 0, 8, 4, 8, lambda s: s.base('#8a7a5e', 'fur', shade=1.4).ragged(1), .7); r.cube('hat', 0, 3, 3.4, 4, 3, 5, lambda s: [s.base('#8a7a5e', 'fur'), snout_art(s)]); [r.cube('hat', 2.6 * e, 4, 0, 2, 3, 1, lambda s: s.base('#6e5f46', 'fur')) for e in (-1, 1)]
    r.part('sway_mask', 'head', (0, 6, -4.2)); r.cube('sway_mask', 0, -13, -.4, 7, 14, 1, lambda s: s.base('#8a7a5e', 'fur', shade=1.6).ragged(5))
    r.cube('body', 0, 0, 0, 8, 12, 4, lambda s: [s.base(C, 'leather'), s.band(9, 11, '#34251a', 'leather'), s.art('front', 3, 9, ['gg', 'gg'], {'g': GOLD}), [s.art(f, x, y, ['s'], {'s': '#c9ced6'}) for f in ('front', 'back') for x in (1, 4, 6) for y in (2, 5, 8)]])
    for n, z in (('sway_back', -2.4), ('sway_front', 2.4)): r.part(n, 'body', (0, 1, z)); r.cube(n, 0, -7, 0, 8, 8, 1, lambda s: s.base(C, 'leather', shade=1.4).ragged(2))
    def mesh(s):
        s.base(R, 'cloth'); a = s.side
        for y in range(s.h):
            for x in range(s.W):
                if (x + y) % 3 and (x - y) % 3: a[y, x] = 0
        s.clear('top', 'bottom')
    r.part('sway_sack', 'body', (4.6, 10, 0), (0, 0, .1)); r.cube('sway_sack', 0, -12, 0, 3, 13, 6, mesh); r.cube('sway_sack', 0, -11, 0, 1, 11, 4, lambda s: s.base('#9a865e', 'cloth').ragged(3)); [r.cube('sway_sack', 0, -13.4, z, 2, 2, 2, lambda s: s.base('#5a5e68', 'metal')) for z in (-2, 2)]
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 4, 12, 4, lambda s: s.base('#7a6a50', 'cloth').band(6, 10, '#4a3020', 'leather').band(10, 12, SKIN, 'skin'), 6); r.cube(n, .3 * e, .6, 0, 5, 3, 5, lambda s: s.base('#6e5f46', 'fur', shade=1.3).ragged(1))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 4, 12, 4, lambda s: s.base('#4a4234', 'cloth').band(6, 12, '#34251a', 'leather'), 6)
    r.sprite('fore_r', ['....................w', '..................ww.', '...............i.ww..', '................ii...', '...............bi.i..', '..............b......', '.............b.......', '............b........', '...........b.........', '..........b..........', '.........b...........', '........b............', '.......b.............', '......b..............', '.....b...............', '....b................', '...b.................', '..b..................'], {'i': '#8e949c', 'w': '#e8eef6', 'b': '#7a5230'}, (0, -9, -7), (.4, 0, 0), name='axe')
    r.save()

def priest():
    """Священник ловчих: біла риза, срібна маска, кадило на ланцюгу."""
    r = Rig('priest'); human(r); W, S = '#cfc8b8', '#b9c0cc'
    r.cube('head', 0, 0, 0, 8, 8, 8, lambda s: [s.base(S, 'metal', shade=.6), s.art('front', 0, 1, ['..gggg..', '.gggggg.', 'gkkggkkg', '.klggkl.', '...gg...', '...dd...', '..d..d..'], {'g': '#dfe5ee', 'k': '#15131a', 'l': '#ffe68a', 'd': '#6b6f78'}, 'l')]); r.part('blink', 'head')
    def hood(s): s.base(W, 'cloth', shade=1.2); s.bottom[...] = 0; a = s.face('front'); a[1:, 1:-1] = 0; s.band(9, 10, GOLD, 'metal')
    r.cube('head', 0, -1, -.3, 9, 10, 9, hood, .5); r.part('sway_hoodtip', 'head', (0, 7, -4.6), (.6, 0, 0)); r.cube('sway_hoodtip', 0, -9, -.4, 5, 10, 2, lambda s: s.base(W, 'cloth', shade=1.5).ragged(4))
    def robe(s): s.base(W, 'cloth'); [s.art('front', x, 0, ['g'] * 12, {'g': GOLD}) for x in (2, 5)]; s.art('front', 3, 2, ['.g', 'gg', '.g'], {'g': GOLD}); s.band(9, 10, '#7a2a30', 'cloth')
    r.cube('body', 0, 0, 0, 8, 12, 4, robe, .2)
    for n, at, w, d in (('sway_back', (0, 1.4, -2.2), 9, 1), ('sway_front', (0, 1.4, 2.3), 8, 1), ('sway_r', (-4.1, 1.4, 0), 1, 5), ('sway_l', (4.1, 1.4, 0), 1, 5)): r.part(n, 'body', at); r.cube(n, 0, -11, 0, w, 12, d, lambda s: s.base(W, 'cloth', shade=1.5).band(9, 10, GOLD, 'metal').ragged(2))
    r.part('stole', 'body', (0, 10, 2.6)); [r.cube('stole', 2.4 * e, -12, 0, 2, 13, 1, lambda s: s.base('#7a2a30', 'cloth').art('front', 0, 9, ['gg', 'gg'], {'g': GOLD})) for e in (-1, 1)]
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 4, 12, 4, lambda s: s.base(W, 'cloth').band(8, 10, GOLD, 'metal').band(10, 12, SKIN, 'skin'), 6); r.cube('fore' + n[3:], 0, -4.4, 0, 5, 5, 6, lambda s: s.base(W, 'cloth', shade=1.6).ragged(2))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 4, 12, 4, lambda s: s.base('#4a4238', 'cloth').band(9, 12, '#34251a', 'leather'), 6)
    r.part('lamp', 'fore_r', (0, -6.4, 1)); r.parts[-1]['scale'] = .75; [r.cube('lamp', 0, -2 - i * 2, 0, 1, 1, 1, lambda s: s.base('#dfe5ee', 'metal')) for i in range(4)]
    r.cube('lamp', 0, -14, 0, 5, 5, 5, lambda s: [s.base(GOLD, 'metal'), [s.art(f, 1, 1, ['lyl', 'yly', 'lyl'], {'l': '#fff3c0', 'y': '#ffd84a'}, 'ly') for f in ('front', 'back', 'right', 'left')]]); r.cube('lamp', 0, -9, 0, 3, 2, 3, lambda s: s.base('#a87a28', 'metal'))
    r.save()

def catcher():
    """Ловчий, ватажок: шкура вовка на голові й плечах, срібні лати, глевія, ланцюг із трофеями."""
    r = Rig('catcher', 256); human(r, 12, 5, 10); H, D, S = '#8a8a94', '#54545e', '#b9c4d4'
    r.parts[2]['at'] = [0, 13, .6]; r.parts[3]['at'] = [-7.5, 11, 0]; r.parts[4]['at'] = [7.5, 11, 0]; r.parts[5]['at'] = [-2.8, 12, 0]; r.parts[6]['at'] = [2.8, 12, 0]
    r.cube('head', 0, 0, 0, 8, 8, 8, lambda s: [face(s, '#d8e4f0', '#8a8078'), s.art('front', 5, 1, ['.r', 'r.', '..', 'r.', 'r.', 'r.'], {'r': '#9b4a3c'})]); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 1, 1, lambda s: s.base('#a8714f', 'skin').cut('front', ['_..__.._']).clear('top', 'bottom', 'back'))
    r.part('sway_front', 'head', (0, 1.4, 3.8), (-.12, 0, 0)); r.cube('sway_front', 0, -7, .3, 7, 7, 2, lambda s: s.base('#8a8078', 'fur', shade=1.6).ragged(4))
    # вовча голова замість каптура
    r.part('hat', 'head', (0, 5.6, 0)); r.cube('hat', 0, 0, -.6, 9, 5, 9, lambda s: s.base(H, 'fur', shade=1.2).ragged(1), .5); r.cube('hat', 0, 1, 6, 5, 4, 5, lambda s: [s.base('#a8a8b0', 'fur'), snout_art(s), [s.art(f, 0, 3, ['f.f.f'], {'f': '#f7f0dc'}) for f in ('right', 'left')]])
    [r.cube('hat', 2 * e, -.8, 7.8, 1, 2, 1, lambda s: s.base('#f7f0dc', 'bone')) for e in (-1, 1)]; [r.cube('hat', 2.6 * e, 2.6, 4, 2, 2, 1, lambda s: s.base('#15131a', 'skin')) for e in (-1, 1)]
    for e in (-1, 1): r.part('ear%d' % e, 'hat', (3.2 * e, 5, -1), (0, 0, -.2 * e)); r.cube('ear%d' % e, 0, 0, 0, 3, 4, 1, lambda s: s.base(D, 'fur').cut('front', ['_._']).cut('back', ['_._']))
    for e in (-1, 1): r.part('sway_%s' % ('r' if e < 0 else 'l'), 'head', (4.6 * e, 4, .6)); r.cube('sway_%s' % ('r' if e < 0 else 'l'), 0, -11, 0, 2, 12, 4, lambda s: s.base(H, 'fur', shade=1.6).ragged(3)); r.cube('sway_%s' % ('r' if e < 0 else 'l'), 0, -12, .4, 3, 3, 4, lambda s: s.base(D, 'fur').art('front', 0, 2, ['fff'], {'f': '#f7f0dc'}))
    def plate(s):
        s.base(S, 'metal', shade=1); s.art('front', 3, 1, ['..k..', '.kkk.', 'kk.kk', 'k...k', '.k.k.', '..k..'], {'k': '#5a6474'}); s.band(10, 13, '#5b3b24', 'leather'); s.art('front', 4, 10, ['ggg', 'gkg', 'ggg'], {'g': GOLD, 'k': '#5b3b24'})
        [s.art(f, x, 8, ['w'], {'w': '#ffffff'}) for f in ('front', 'back') for x in (1, 9)]
    r.cube('body', 0, 0, 0, 11, 13, 6, plate); r.cube('body', 0, 9.4, -.4, 15, 5, 8, lambda s: s.base(H, 'fur', shade=1.7).ragged(3))
    r.part('sway_back', 'body', (0, 11, -3.8), (.06, 0, 0)); r.cube('sway_back', 0, -15, 0, 11, 16, 1, lambda s: s.base(H, 'fur', shade=1.4, spread=.85).ragged(4)); r.part('sway_backk', 'sway_back', (0, -13, 0)); r.cube('sway_backk', 0, -7, 0, 3, 8, 2, lambda s: s.base(D, 'fur', shade=1.6).ragged(3))
    for i, x in enumerate((-4, -1.4, 1.4, 4)): r.cube('body', x, -3 - i % 2, 3.4, 1, 3 + i % 2, 1, lambda s: s.base(BONE, 'bone', shade=1.6))
    for n, e in (('sway_poncho', 1),): r.part(n, 'body', (0, .6, 0)); r.cube(n, 0, -6, 0, 11, 7, 7, lambda s: s.base('#4a3a30', 'leather', shade=1.4).ragged(3).clear('top', 'bottom'), .2)
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 5, 13, 5, lambda s: s.base('#4a4654', 'cloth').band(6, 11, S, 'metal').band(11, 13, '#34251a', 'leather'), 6); r.cube(n, .6 * e, .4, 0, 7, 4, 7, lambda s: s.base(S, 'metal', shade=.9).band(3, 4, '#5a6474', 'metal')); r.cube(n, 1.4 * e, 4, 0, 1, 3, 1, lambda s: s.base('#dfe5ee', 'metal'))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 5, 12, 5, lambda s: s.base('#3a3630', 'cloth').band(5, 11, S, 'metal').band(11, 12, '#1b1412', 'leather'), 6); r.cube('shin' + n[3:], 0, -6, 2.8, 5, 2, 2, lambda s: s.base('#5a6474', 'metal'))
    G = ['......................www', '.....................wwiw', '....................wwiiw', '...................wwiiiw', '...................wiiiw.', '..................wwiiw..', '..................wiiw...', '.................gwiw....', '................ggww.....', '...............bgg.......', '..............b..g.......', '.............b...........', '............b............', '...........b.............', '..........b..............', '.........b...............', '........b................', '.......b.................', '......b..................', '.....b...................', '....b....................', '...g.....................']
    r.sprite('fore_r', G, {'i': '#a9b4c4', 'w': '#f2f7ff', 'b': '#4a3020', 'g': GOLD}, (0, -12, -9), (.4, 0, 0), k=1.15, name='axe')
    r.save()

# ── речі ────────────────────────────────────────────────────────────────

def things():
    r = Rig('knife', 64); r.part('root')
    r.sprite('root', ['...d...', '..ddd..', '...l...', '...L...', '...l...', '...L...', '..ggg..', '.gGGGg.', '..iww..', '..iww..', '..iww..', '..iRw..', '..iww..', '..iwR..', '..iww..', '..iw...', '...w...', '...w...'], {'d': '#c9973a', 'l': '#5b3b24', 'L': '#7a5230', 'g': '#8a6a28', 'G': '#e8c05a', 'i': '#8e9aac', 'w': '#eaf2ff', 'R': '#8ad0ff'}, (0, 0, -3.5), glow='R', k=1.35)
    r.save()
    r = Rig('stump', 256); r.part('root'); W = '#6a5038'
    r.cube('root', 0, 0, 0, 20, 12, 18, lambda s: s.base(W, 'bark', 'rings', 1.2, .8).patches('#6f8a36', 'moss', .22, ('side',)))
    r.cube('root', 0, 11, 0, 18, 2, 16, lambda s: s.base('#a8875e', 'rings', 'rings', shade=.5))
    for i, a in enumerate((.3, 1.4, 2.5, 3.6, 4.6, 5.6)):
        n = 'rootlet%d' % i; r.part(n, 'root', (math.sin(a) * 9, 5, math.cos(a) * 8), (.5, a, 0)); r.cube(n, 0, -3, 3, 5, 5, 9, lambda s: s.base(W, 'bark', shade=.9, spread=.75)); r.cube(n, 0, -2.4, 9, 3, 3, 7, lambda s: s.base(W, 'bark', shade=.7, spread=.75))
    for x, z, c, h in ((-8, 9.4, '#c8483a', 3), (-5.4, 10, '#c8483a', 2), (9.6, 5, '#d8b070', 2)): r.cube('root', x, 0, z, 1, h, 1, lambda s: s.base('#e8dcc8', 'skin')); r.cube('root', x, h, z, 3, 2, 3, lambda s: s.base(c, 'skin').specks(2, '#ffffff'))
    r.save()
    # капкан ловчих
    r = Rig('trap', 64); r.part('root'); r.cube('root', 0, 0, 0, 3, 1, 14, lambda s: s.base('#5a5e68', 'metal')); r.cube('root', 0, 1, 0, 5, 1, 5, lambda s: s.base('#8e949c', 'metal').art('top', 1, 1, ['ddd', 'd.d', 'ddd'], {'d': '#4a4d55'}))
    for i in range(3): r.cube('root', 0, .4, -9 - i * 2, 2 - i % 2, 1, 2, lambda s: s.base('#6b6f78', 'metal'))
    T = ['i.....i.....i', 'ii.i..i..i.ii', 'iiiiiiiiiiiii']
    for e in (-1, 1): r.part('jaw%d' % e, 'root', (.4 * e, 1, 0)); r.cube('jaw%d' % e, 3 * e, 0, 0, 7, 1, 14, lambda s: [s.base('#7a7f8a', 'metal'), s.top.__setitem__((slice(2, -2), slice(2, -2) if e < 0 else slice(2, -2)), 0), s.bottom.__setitem__((slice(2, -2), slice(2, -2)), 0)]); [r.cube('jaw%d' % e, 6 * e, 1, z * 2.4, 1, 2 + (z % 2 == 0), 1, lambda s: s.base('#dfe5ee', 'metal')) for z in range(-2, 3)]
    r.save()
    # сліди білого оленя
    r = Rig('clue_bush', 64); r.part('root')
    for i in range(5): a = i * 1.2566; n = 'b%d' % i; r.part(n, 'root', (0, 0, 0), (.45 + .1 * (i % 2), a, 0)); r.cube(n, 0, 0, 0, 1, 11 + i % 3 * 2, 1, lambda s: s.base('#5a4a34', 'bark')); r.cube(n, 0, 7 + i % 3, 0, 5, 4, 5, lambda s: s.base('#7d8f78', 'moss', shade=1).ragged(1)); r.cube(n, .3, 10.6 + i % 3, 0, 5, 2, 5, lambda s: s.base('#eef4fa', 'fur', shade=.6).ragged(1))
    r.part('tuft', 'b0', (0, 6, 1.4)); r.cube('tuft', 0, -3, 0, 4, 4, 2, lambda s: s.base('#ffffff', 'fur', shade=1).ragged(2).specks(3, '#cfe6ff')); r.save()
    r = Rig('clue_bark', 128); r.part('root'); r.cube('root', 0, 0, 0, 9, 22, 9, lambda s: [s.base('#7a6248', 'bark', 'rings', 1, .75), s.art('front', 1, 5, ['.l.l.l.', '.l.lLl.', 'lL.lLl.', 'lLllLl.', '.LllLlL', '.LllLlL', '.l.lL.L', '.l..L.l', '....L..'], {'l': '#e0c090', 'L': '#f4dcb0'})]); r.cube('root', 0, 22, 0, 9, 1, 9, lambda s: s.base('#eef4fa', 'fur')); [r.cube('root', math.sin(a) * 5.4, 0, math.cos(a) * 5.4, 4, 4, 4, lambda s: s.base('#6a5238', 'bark')) for a in (.8, 2.4, 4, 5.5)]
    r.part('tuft', 'root', (0, 12, 4.8)); r.cube('tuft', 0, -2, 0, 3, 4, 1, lambda s: s.base('#ffffff', 'fur').ragged(2)); r.save()
    r = Rig('clue_bed', 128); r.part('root'); r.cube('root', 0, 0, 0, 24, 1, 16, lambda s: [s.base('#8a9a6a', 'moss', shade=.4), s.specks(24, '#c8d4a0', ('top',), 2)]); [r.cube('root', math.sin(a) * 11, 0, math.cos(a) * 7, 6, 3 + i % 2, 5, lambda s: s.base('#eaf1f8', 'fur', shade=.6)) for i, a in enumerate(x * .7854 for x in range(8))]
    r.part('tuft', 'root', (2, 1, 1)); r.cube('tuft', 0, 0, 0, 4, 2, 3, lambda s: s.base('#ffffff', 'fur').ragged(1)); r.save()

werewolf()
wolf('ghost_grey', '#8fb0dc', '#5f7fb8', '#cfe2ff', '#8ae0ff', mane=2, ghost=True)
wolf('ghost_black', '#2a2f4c', '#171a30', '#4a557c', '#a88aff', mane=3, ghost=True)
wolf('ghost_horn', '#d8e8fa', '#a8c4e8', '#ffffff', '#5ab8ff', mane=4, ghost=True, extra=horns)
wolf('alpha', '#3f3d46', '#232129', '#77727c', '#ffc22e', '#fff3c0', mane=5, extra=scars)
wolf('packwolf', '#7d7a80', '#55525a', '#b5b0b2', '#ffd95a', '#fff8d8', mane=2)
wolf('hound', '#8a5a38', '#4a2e20', '#c89a6a', '#e8e0c8', '#ffffff', mane=0, extra=collar, short=True)
netter(); priest(); catcher(); things()
Skin.ragged = _ragged
