"""Чугайстер: кам'яна сестра і суперник, опришки з отаманом, плем'я масок, дзвін і дзвіниця, менгіри й дрібниці гір."""
import math
MOSS, DARK, GOLD, SKIN, BONE = '#6f9436', '#3b3d3e', '#d8a83a', '#c58f6e', '#e6dcc4'
_ragged = Skin.ragged
def _open(s, n, end='bottom', keep=0): _ragged(s, n, end, keep); (s.bottom if end == 'bottom' else s.top)[...] = 0; return s
Skin.ragged = _open

def cracks(s, n, color=DARK, glow=False):
    """Ламані тріщини по стрічці; glow — у них жевріє світло."""
    for _ in range(n):
        x, y = s.r.randint(s.W), s.r.randint(s.h)
        for _ in range(3 + s.r.randint(4)):
            if s.side[y % s.h, x % s.W, 3]:
                s.side[y % s.h, x % s.W, :3] = rgb(color)
                if glow: s.glow['side'][y % s.h, x % s.W] = (*rgb(color), 255)
            x += s.r.randint(-1, 2); y += 1
            if y >= s.h: break
    return s
def rock(c, moss=.2, n=3, glow=None):
    def f(s):
        s.base(c, 'leather', shade=1.2, spread=.7)
        if moss: s.patches(MOSS, 'moss', moss, hang=True)
        cracks(s, n)
        if glow: cracks(s, 2, glow, True)
    return f

# ── велетні ─────────────────────────────────────────────────────────────

def giant(r, c, wide, arm, moss, glow=None, hip=22):
    """Кам'яне тіло: ноги-брили, руки до колін, кулаки з каменю."""
    r.part('root'); r.part('hips', 'root', (0, hip, 0)); r.part('body', 'hips', (0, 3, 0)); w = wide
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('leg_' + n, 'root', (w * .27 * e, hip, 0)); r.limb('leg_' + n, 'shin_' + n, 0, -hip, 0, int(w * .42), hip, int(w * .42), rock(c, moss * .6, 4, glow), hip // 2)
        r.cube('shin_' + n, 0, -hip // 2, 1.4, int(w * .5), 4, int(w * .55), rock(c, moss, 1))
        r.part('arm_' + n, 'body', ((w / 2 + arm / 2) * e, 17, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -20, 0, arm, 22, arm, rock(c, moss, 2, glow), 11)
        r.part('hand_' + n, 'fore_' + n, (0, -10, 0))
    return r

def sister():
    r = Rig('sister', 256); C = '#9a9c92'; giant(r, C, 14, 5, .28)
    r.cube('hips', 0, -4, 0, 13, 8, 9, rock(C, .3))
    for n, z, w in (('sway_front', 4.8, 13), ('sway_back', -4.8, 14)): r.part(n, 'hips', (0, 1, z)); r.cube(n, 0, -16, 0, w, 17, 1, lambda s: s.base('#5d7f34', 'moss', shade=1.5).ragged(5).specks(6, '#ffb6dc').specks(4, '#fff0a0'))
    for n, x in (('sway_r', -6.8), ('sway_l', 6.8)): r.part(n, 'hips', (x, 1, 0)); r.cube(n, 0, -15, 0, 1, 16, 9, lambda s: s.base('#547430', 'moss', shade=1.5).ragged(5).specks(4, '#ffb6dc'))
    def torso(s): rock(C, .12, 1)(s); s.art('front', 2, 1, ['r...y...r..'[:11], '.r.yry.r...', '..yrrry....', 'yrrryrrry..'[:11], '..yrrry....', '.r.yry.r...', 'r...y...r..'], {'r': '#a8443c', 'y': '#d8b04a'}); s.art('front', 3, 9, ['ryryryryr'], {'r': '#a8443c', 'y': '#d8b04a'})   # вишивка, вибита в камені
    r.cube('body', 0, 0, 0, 13, 9, 8, rock(C, .06, 1)); r.cube('body', 0, 8, 0, 15, 12, 9, torso)
    r.cube('body', 0, 17.6, 0, 9, 2, 10, lambda s: s.base('#a8443c', 'skin', shade=.8).specks(16, '#e8c86a'))                     # намисто
    for e, n in ((-1, 'r'), (1, 'l')): r.cube('hand_' + n, 0, -5, .4, 5, 6, 5, rock(C, .1, 1)); r.cube('arm_' + n, 0, -1, 0, 7, 5, 7, rock(C, .5, 1))
    r.part('head', 'body', (0, 20, 0))
    def face(s): s.base(C, 'skin', shade=.9, spread=.6); s.art('front', 1, 2, ['ddd..ddd', 'eel..lee', 'EkE..EkE', '...dd...', '..pddp..', '..dmmd..', '...dd...'], {'d': '#6d7068', 'e': '#e8ffb0', 'E': '#d8ff7a', 'l': '#b4b8aa', 'k': '#38502a', 'm': '#7a5a52', 'p': '#c08a80'}, 'eE'); cracks(s, 2, '#5d6058')
    r.cube('head', 0, 0, 0, 10, 10, 9, face); r.part('blink', 'head'); r.cube('blink', 0, 4.9, 4.1, 10, 3, 1, lambda s: s.base('#8a8d84', 'skin').clear('top', 'bottom', 'back').cut('front', ['_...__..._'] * 3))
    r.cube('head', 0, 8, -.6, 12, 4, 11, lambda s: s.base('#59782f', 'moss', shade=1.4).ragged(3)); r.cube('head', 0, 1, -4.6, 11, 9, 3, lambda s: s.base('#4e6b2a', 'moss', shade=1.5).ragged(4))
    for i in range(9):                                                                                                                 # вінок
        a = i * .698; c = ('#ff9ad0', '#ffe07a', '#ffffff')[i % 3]; r.cube('head', math.sin(a) * 5.8, 10.6 + i % 2, math.cos(a) * 5.4 - .4, 3, 3, 3, lambda s: [s.base(c, 'skin', shade=.8), s.art('front', 1, 1, ['y'], {'y': '#ffb43a'}), s.art('top', 1, 1, ['y'], {'y': '#ffb43a'})])
    for e in (-1, 1):
        n, k = ('sway_vine', 'braid_r') if e < 0 else ('sway_moss', 'braid_l')
        r.part(n, 'head', (5 * e, 3, 2.4)); r.cube(n, 0, -11, 0, 3, 12, 3, lambda s: s.base('#5d7f34', 'moss', shade=1).band(3, 4, '#a8443c').band(8, 9, '#a8443c')); r.part(k, n, (0, -10.6, 0)); r.cube(k, 0, -9, 0, 3, 10, 3, lambda s: s.base('#5d7f34', 'moss', shade=1.4).band(3, 4, '#a8443c').ragged(3))
    r.save()

def rival():
    r = Rig('rival', 256); C, G = '#6d6a66', '#ff8a3a'; giant(r, C, 22, 9, .12, G, 18)
    r.cube('hips', 0, -5, 0, 17, 9, 12, rock(C, .1)); r.cube('hips', 0, -9, 5.4, 9, 9, 1, lambda s: s.base('#5b3b24', 'leather').ragged(3).art('front', 3, 1, ['bbb', 'bbb'], {'b': BONE}))
    r.cube('body', 0, 0, 0, 18, 10, 12, rock(C, .06, 4, G)); r.cube('body', 0, 8, 0, 24, 13, 15, lambda s: [rock(C, .1, 6, G)(s), s.art('front', 9, 4, ['.g..g.', 'gggggg', '.gGGg.', '.gGGg.', 'gggggg', '.g..g.'], {'g': G, 'G': '#ffe08a'}, 'gG')])
    for i in range(5): r.part('spike%d' % i, 'body', ((i - 2) * 4.4, 19, -5), (-.4, 0, -.12 * (i - 2))); r.cube('spike%d' % i, 0, 0, 0, 4, 7 + (i % 2) * 3 + (i == 2) * 3, 4, lambda s: rock('#55534f', .1, 1)(s))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.cube('hand_' + n, 0, -9, .6, 12, 11, 12, rock('#787570', .06, 3, G)); [r.cube('hand_' + n, (i - 1.5) * 2.9, -8.6, 6.8, 2, 4, 2, rock('#8a8781', 0, 0)) for i in range(4)]
        r.part('plate%d' % (1 if e < 0 else 2), 'arm_' + n, (.6 * e, 1.6, 0), (0, 0, -.16 * e)); p = 'plate%d' % (1 if e < 0 else 2)
        r.cube(p, 0, -5, 0, 13, 9, 13, rock('#8d9086', .4, 3)); r.cube(p, 1.4 * e, 3.6, 0, 8, 3, 8, rock('#8d9086', .5, 1)); r.cube(p, 5 * e, 3, 0, 3, 7, 3, rock('#a4a79c', .1, 1))
    r.part('plate0', 'body', (0, 14, 7.4)); r.cube('plate0', 0, -8, .6, 18, 14, 3, lambda s: [rock('#8d9086', .3, 4)(s), s.art('front', 5, 4, ['...dd...', '..d..d..', '.d.dd.d.', 'd.d..d.d', '.d.dd.d.', '..d..d..', '...dd...'], {'d': '#4d5048'})]); r.cube('plate0', 0, 4, 1.4, 10, 3, 3, rock('#a4a79c', .2, 1))
    r.part('head', 'body', (0, 17, 7)); r.cube('head', 0, -3, 1.4, 11, 9, 9, lambda s: [rock('#7a7772', 0, 2)(s), s.art('front', 0, 1, ['ddddddddddd', '.yY.....Yy.', '..y.....y..', '...........', '...d.d.d...', '..ddddddd..'], {'d': '#35332f', 'y': G, 'Y': '#fff0a8'}, 'yY')])
    r.part('blink', 'head'); r.cube('blink', 0, 2, 5.5, 11, 3, 1, lambda s: s.base('#55534f', 'skin').clear('top', 'bottom', 'back').cut('front', ['_...___..._'.replace('...', '...')[:11]] * 3))
    r.part('jaw', 'head', (0, -2, 2)); r.cube('jaw', 0, -4, 2, 13, 5, 8, lambda s: [rock('#6d6a66', .35, 1)(s), s.art('front', 1, 0, ['w..w.w..w.w'], {'w': '#d8d4c4'})]); r.cube('jaw', 0, -8, 4, 9, 5, 3, lambda s: s.base('#5d7f34', 'moss', shade=1.6).ragged(4))
    for e in (-1, 1): r.part('horn%d' % e, 'head', (5 * e, 4, 0), (.2, 0, -.7 * e)); r.cube('horn%d' % e, 0, 0, 0, 3, 7, 3, rock('#a4a79c', 0, 1)); r.part('tip%d' % e, 'horn%d' % e, (0, 6.4, 0), (.2, 0, .7 * e)); r.cube('tip%d' % e, 0, 0, 0, 2, 5, 2, rock('#c4c6ba', 0, 0))
    r.save()

# ── опришки ─────────────────────────────────────────────────────────────

def human(r, tall=12, arm=4, wide=8): r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, 12, 0)); r.part('arm_r', 'body', (-(wide + arm) / 2, 10, 0)); r.part('arm_l', 'body', ((wide + arm) / 2, 10, 0)); r.part('leg_r', 'root', (-2, tall, 0)); r.part('leg_l', 'root', (2, tall, 0))
def face(s, iris, hair, chin=False):
    s.base(SKIN, 'skin'); s.art('front', 0, 1, ['h......h', '.bbb.bbb', '.wi..iw.', '...ss...', '.hhsshh.', 'hhhmmhhh', 'hh....hh'], {'b': hair, 'w': '#e9e4dc', 'i': iris, 's': '#a8714f', 'm': '#6e3b30', 'h': hair}); s.band(0, 6, hair, 'fur', ['back']); s.band(0, 4, hair, 'fur', ['right', 'left'], ('bottom', 2))
    if chin: s.art('front', 1, 6, ['hhhhhh', '.hhhh.'], {'h': hair})
BARTKA = ['............ii...', '...........iiww..', '..........iiiwww.', '.........biiiww..', '........b..ii....', '.......b.........', '......g..........', '.....b...........', '....b............', '...b.............', '..g..............', '.b...............']
def keptar(s, c='#c8b890', red='#a8362e'):
    s.base(c, 'leather', shade=.9); s.art('front', 0, 0, ['r..wSSw..r'[1:9]] * 9, {'r': red, 'w': '#f2ead6', 'S': '#efe9da'}); a = 'r.g.r.g.'
    for y in (2, 5): s.art('front', 0, y, ['rg....gr'], {'r': red, 'g': '#3f7a4a'}); s.art('back', 0, y, ['rgrgrgrg'], {'r': red, 'g': GOLD})
    s.band(8, 12, '#5b2f1e', 'leather'); s.art('front', 1, 9, ['yy.yy.yy'[:6], 'y.yy.y'], {'y': GOLD}); s.band(7, 8, '#f2ead6', 'fur')
def brigand(name, bow):
    r = Rig(name); human(r); red, hair = ('#a8362e', '#3a2418') if not bow else ('#3f6a4a', '#6a4626')
    r.cube('head', 0, 0, 0, 8, 8, 8, lambda s: face(s, '#5a7a3a', hair)); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 1, 1, lambda s: s.base('#a8714f', 'skin').cut('front', ['_..__.._']).clear('top', 'bottom', 'back'))
    for e in (-1, 1): r.part('whisk%d' % e, 'head', (1 * e, 2.6, 4.3), (0, 0, -.5 * e)); r.cube('whisk%d' % e, 1.6 * e, -.6, 0, 4, 1, 1, lambda s: s.base(hair, 'fur'))
    r.part('hat', 'head', (0, 6.6, 0), (0, 0, .07))
    if bow: r.cube('hat', 0, 0, 0, 12, 1, 12, lambda s: s.base('#2e2a28', 'cloth')); r.cube('hat', 0, 1, 0, 8, 4, 8, lambda s: s.base('#2e2a28', 'cloth').band(2, 4, red).specks(8, GOLD))
    else: r.cube('hat', 0, -1, 0, 10, 5, 10, lambda s: s.base('#4a3a30', 'fur', shade=1.4).ragged(2)); r.cube('hat', 0, 3.6, 0, 7, 2, 7, lambda s: s.base(red, 'cloth'))
    r.part('feather', 'hat', (4, 2, -1), (-.5, 0, -.3)); r.cube('feather', 0, 0, 0, 2, 9, 1, lambda s: s.base('#d8dce4' if not bow else '#4a7ac0', 'fur').cut('front', ['_.', '..', '..', '..', '..', '..', '._', '._', '._']).cut('back', ['._', '..', '..', '..', '..', '..', '_.', '_.', '_.']))
    r.cube('body', 0, 0, 0, 8, 12, 4, lambda s: s.base('#e8e0cc', 'cloth')); r.cube('body', 0, 0, 0, 8, 12, 4, lambda s: keptar(s, '#c8b890' if not bow else '#9a7a54', red), .45)
    for n, z in (('sway_back', -2.6), ('sway_front', 2.6)): r.part(n, 'body', (0, 1, z)); r.cube(n, 0, -5, 0, 8, 6, 1, lambda s: s.base('#e8e0cc', 'cloth', shade=1.2).band(3, 4, red).ragged(1))
    r.part('sway_sack', 'body', (4.8, 3, 0)); r.cube('sway_sack', 0, -6, 0, 2, 6, 5, lambda s: s.base('#7a4a2a', 'leather').art('right', 1, 1, ['ryr', 'yry', 'ryr'], {'r': red, 'y': GOLD}))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 4, 12, 4, lambda s: s.base('#e8e0cc', 'cloth').band(3, 4, red).band(8, 10, red).band(10, 12, SKIN, 'skin'), 6); r.cube('fore' + n[3:], 0, -4.4, 0, 5, 3, 5, lambda s: s.base('#e8e0cc', 'cloth', shade=1.2).ragged(1))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 4, 12, 4, lambda s: s.base('#8a2a26' if not bow else '#4a4438', 'cloth').band(6, 10, '#d8ccb0', 'cloth').band(10, 12, '#5b3b24', 'leather'), 6); r.cube('shin' + n[3:], 0, -6, 2.6, 3, 1, 2, lambda s: s.base('#5b3b24', 'leather'))
    P = {'i': '#8e949c', 'w': '#e8eef6', 'b': '#7a5230', 'g': GOLD, 's': '#d8d0b8', 'd': '#4a3020'}
    if bow:
        r.sprite('fore_r', ['.....ww.', '...bb...', '.sb.....', '.s.b....', '.s.bb...', '.s..b...', '.s..bi..', '.s..b...', '.s.bb...', '.s.b....', '.sb.....', '...bb...', '.....ww.'], P, (0, -15.4, -3), (1.57, 0, 0), name='bow')
        r.part('quiver', 'body', (0, 5, -3.6), (0, 0, .5)); r.cube('quiver', 0, -5, 0, 4, 10, 3, lambda s: s.base('#6a3a24', 'leather').band(1, 2, GOLD)); [r.cube('quiver', x, 5, 0, 1, 3, 1, lambda s: s.base('#e8e0cc', 'fur')) for x in (-1, 0, 1)]
    else: r.sprite('fore_r', BARTKA, P, (0, -8.6, -4), (.4, 0, 0), name='axe')
    r.save()
def otaman():
    r = Rig('otaman', 256); human(r, 12, 5, 10); red, hair = '#a8262a', '#241a18'
    r.parts[2]['at'] = [0, 13, .4]; r.parts[3]['at'] = [-7.5, 11, 0]; r.parts[4]['at'] = [7.5, 11, 0]; r.parts[5]['at'] = [-2.8, 12, 0]; r.parts[6]['at'] = [2.8, 12, 0]
    r.cube('head', 0, 0, 0, 8, 8, 8, lambda s: [face(s, '#d8a83a', hair, True), s.art('front', 6, 1, ['r', 'r', '.', 'r', 'r'], {'r': '#9b4a3c'})]); r.part('blink', 'head'); r.cube('blink', 0, 4, 3.55, 8, 1, 1, lambda s: s.base('#a8714f', 'skin').cut('front', ['_..__.._']).clear('top', 'bottom', 'back'))
    for e in (-1, 1): r.part('whisk%d' % e, 'head', (1 * e, 2.6, 4.4), (0, 0, -.35 * e)); r.cube('whisk%d' % e, 2 * e, -.8, 0, 5, 2, 1, lambda s: s.base(hair, 'fur')); r.cube('whisk%d' % e, 4.4 * e, -2.8, 0, 1, 3, 1, lambda s: s.base(hair, 'fur'))
    r.part('hat', 'head', (0, 6.6, 0), (-.05, 0, -.08)); r.cube('hat', 0, -1, 0, 11, 6, 11, lambda s: s.base('#1f1b1c', 'fur', shade=1.3).ragged(2)); r.cube('hat', 0, 4.4, 0, 8, 3, 8, lambda s: s.base(red, 'cloth')); r.cube('hat', 0, 1, 5.8, 3, 3, 1, lambda s: s.base(GOLD, 'metal').art('front', 1, 1, ['r'], {'r': '#ff5a4a'}, 'r'))
    for i in range(3): n = 'feather' if i == 0 else 'plume%d' % i; r.part(n, 'hat', (4 - i, 4, -1 - i), (-.5 - i * .2, 0, -.35 + i * .1)); r.cube(n, 0, 0, 0, 2, 12 - i * 2, 1, lambda s: s.base(('#e8ecf4', '#c23a30', '#e8ecf4')[i], 'fur').cut('front', ['_.', '..', '..', '..', '..', '..', '._', '._']).cut('back', ['._', '..', '..', '..', '..', '..', '_.', '_.']))
    r.cube('body', 0, 0, 0, 10, 13, 6, lambda s: s.base('#efe6d0', 'cloth'))
    def coat(s): s.base('#7a2422', 'leather', shade=1); s.art('front', 3, 0, ['SwwS'] * 8, {'S': GOLD, 'w': '#efe6d0'}); [s.art(f, 0, y, ['ygy....ygy' if f == 'front' else 'ygyrygyryg'], {'y': GOLD, 'g': '#3f7a4a', 'r': '#c8b890'}) for f in ('front', 'back') for y in (2, 5)]; s.band(8, 13, '#4a2a1a', 'leather'); s.art('front', 0, 9, ['.yyyyyyyy.', 'yrryyyyrry', '.yyyyyyyy.'], {'y': GOLD, 'r': red})
    r.cube('body', 0, 0, 0, 10, 13, 6, coat, .5); r.cube('body', 0, 11, 0, 13, 3, 8, lambda s: s.base('#d8ccb0', 'fur', shade=1.5).ragged(1))
    r.part('sway_back', 'body', (0, 12, -4.2), (.06, 0, 0)); r.cube('sway_back', 0, -20, 0, 12, 20, 1, lambda s: s.base('#8a1e22', 'cloth', shade=1.5).band(16, 17, GOLD).ragged(3))
    r.part('sway_front', 'body', (0, 1, 3.8)); r.cube('sway_front', -1, -8, 0, 5, 9, 1, lambda s: s.base(red, 'cloth').band(6, 7, GOLD).ragged(2))
    for x in (-3.4, 3.4): r.cube('body', x, 1.6, 3.9, 2, 5, 2, lambda s: s.base('#7a5230', 'plank').band(0, 2, GOLD, 'metal'))                         # пістолі за чересом
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 5, 13, 5, lambda s: s.base('#efe6d0', 'cloth').band(3, 5, red).band(8, 11, '#5b2f1e', 'leather').band(11, 13, SKIN, 'skin'), 6); r.cube(n, .4 * e, .6, 0, 6, 3, 6, lambda s: s.base('#7a2422', 'leather').ragged(1))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 5, 12, 5, lambda s: s.base('#2e3a5a', 'cloth').band(5, 12, '#2a1a14', 'leather').band(5, 6, GOLD), 6); r.cube('shin' + n[3:], 0, -6, 3, 4, 2, 2, lambda s: s.base('#2a1a14', 'leather'))
    r.sprite('fore_r', BARTKA[:-1] + ['.b...............'], {'i': '#a8b0bc', 'w': '#ffffff', 'b': '#4a2a1a', 'g': GOLD}, (0, -10, -5), (.4, 0, 0), k=1.35, name='axe')
    r.save()
    r = Rig('bartka', 64); r.part('root'); r.sprite('root', BARTKA, {'i': '#a8b0bc', 'w': '#ffffff', 'b': '#4a2a1a', 'g': GOLD}, (0, -6, -8), k=1.35); r.save()

# ── плем'я ──────────────────────────────────────────────────────────────

MASKS = [('#c8502e', '#f0c04a', ['.y.....y.', 'yyy...yyy', 'ykky.ykky', '.yy.r.yy.', '...rrr...', '.w.w.w.w.', '.kkkkkkk.', '.w.w.w.w.']), ('#d8a83a', '#7a2a22', ['..r...r..', '.rkr.rkr.', '.rrr.rrr.', '....r....', 'r..rrr..r', '.r.....r.', '..rkkkr..', '...www...']),
         ('#3f8a72', '#f4e6c0', ['yy.....yy', '.yyy.yyy.', '.ykk.kky.', '..yy.yy..', '....y....', '...yyy...', '.ykkkkky.', '..ywywy..']), ('#e8dcc0', '#3a5a9a', ['..y.y.y..', 'yyyyyyyyy', '.kk...kk.', 'y.k...k.y', '....y....', '..y.y.y..', '...kkk...', '...kkk...'])]
def mask(r, i, name, parent, broken=False):
    c, y, art = MASKS[i % 4]; P = {'y': y, 'r': y, 'k': '#1a1008', 'w': '#fff6e0'}
    r.part(name, parent, (0, 0, 4.4), (0, 0, .16 if broken else 0))
    def f(s):
        s.base(c, 'plank', shade=.9); s.art('front', 1, 3, art, P)
        if broken: s.cut('front', ['______.....', '____.......', '__.........', '_..........']); s.cut('back', ['.....______', '.......____', '.........__', '.........._']); s.art('front', 2, 5, ['.g', 'gg'], {'g': '#ff4a2a'}, 'g'); s.art('front', 7, 5, ['g.', 'gg'], {'g': '#ff4a2a'}, 'g'); cracks(s, 3, '#2a1a10')
    r.cube(name, 0, -3, 0, 11, 14, 2, f); r.cube(name, 0, 4, 1.2, 2, 4, 2, lambda s: s.base(y, 'plank'))
    for k in range(5):
        if broken and k > 2: continue
        a = (k - 2) * .34; q = name + 'f%d' % k; r.part(q, name, (math.sin(a) * 5.4, 10 + math.cos(a) * 1, -.2), (0, 0, -a)); r.cube(q, 0, 0, 0, 2, 7 - abs(k - 2), 1, lambda s: s.base((y, '#c23a30', '#3f8a72')[k % 3], 'fur').cut('front', ['_.', '..', '..', '..']).cut('back', ['._']))
def dancer():
    r = Rig('dancer', 256); r.part('root'); S = '#8a5230'
    r.part('body', 'root', (0, 8, 0)); r.cube('body', 0, 0, 0, 7, 8, 5, lambda s: [s.base(S, 'skin'), s.art('front', 1, 1, ['w...w', '.w.w.', '..w..', '.w.w.'], {'w': '#f0e2c0'})]); r.cube('body', 0, 6.6, 0, 8, 2, 6, lambda s: s.base('#e6dcc4', 'bone').specks(8, '#c23a30'))
    for n, z in (('sway_front', 2.8), ('sway_back', -2.8)): r.part(n, 'body', (0, 1.6, z)); r.cube(n, 0, -6, 0, 9, 7, 1, lambda s: s.base('#d8b44a', 'fur', shade=1.3).ragged(3))
    for n, x in (('sway_r', -4), ('sway_l', 4)): r.part(n, 'body', (x, 1.6, 0)); r.cube(n, 0, -6, 0, 1, 7, 5, lambda s: s.base('#c8a040', 'fur', shade=1.3).ragged(3))
    r.part('head', 'body', (0, 8, 0)); r.cube('head', 0, 0, 0, 7, 7, 7, lambda s: s.base(S, 'skin')); r.cube('head', 0, 2, -3.4, 9, 8, 3, lambda s: s.base('#3a2418', 'fur', shade=1.4).ragged(3))
    for i in range(4): mask(r, i, 'mask%d' % i, 'head')
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.part(n, 'body', (5 * e, 7, 0)); r.limb(n, 'fore' + n[3:], 0, -8, 0, 3, 9, 3, lambda s: s.base(S, 'skin').band(5, 7, '#e6dcc4', 'bone'), 4); r.cube('fore' + n[3:], 0, -1.4, 0, 4, 3, 4, lambda s: s.base('#d8b44a', 'fur').ragged(2))
    for e, n in ((-1, 'leg_r'), (1, 'leg_l')): r.part(n, 'root', (2 * e, 8, 0)); r.limb(n, 'shin' + n[3:], 0, -8, 0, 3, 8, 3, lambda s: s.base(S, 'skin').band(5, 6, '#c23a30'), 4); r.cube('shin' + n[3:], 0, -4, 1, 3, 1, 4, lambda s: s.base('#6a3e22', 'skin'))
    r.save()
def crooked():
    """Кривий: вигнанець племені з розбитою маскою, хоче зірвати танець."""
    r = Rig('crooked'); human(r); S = '#5a3a2a'
    r.cube('head', 0, 0, 0, 7, 7, 7, lambda s: s.base(S, 'skin')); r.cube('head', 0, 1, -3.6, 9, 9, 3, lambda s: s.base('#1e1614', 'fur', shade=1.4).ragged(4)); mask(r, 0, 'mask', 'head', True)
    r.cube('body', 0, 0, 0, 8, 12, 4, lambda s: [s.base(S, 'skin'), s.art('front', 1, 1, ['r....r', '.r..r.', '..rr..', 'r.rr.r', '.r..r.'], {'r': '#c23a2a'}), s.band(9, 11, '#2e1e14', 'leather')])
    for x in (-3, -1, 1, 3): r.cube('body', x, 9 - abs(x) * .4, 2.6, 1, 2, 1, lambda s: s.base(BONE, 'bone'))
    for n, z in (('sway_front', 2.4), ('sway_back', -2.4)): r.part(n, 'body', (0, 2, z)); r.cube(n, 0, -9, 0, 8, 9, 1, lambda s: s.base('#6a3a20', 'fur', shade=1.6).ragged(5))
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')): r.limb(n, 'fore' + n[3:], 0, -10, 0, 4, 12, 4, lambda s: s.base(S, 'skin').band(7, 9, '#c23a2a').band(3, 4, BONE, 'bone'), 6)
    r.cube('arm_l', .6, 0, 0, 6, 3, 6, lambda s: s.base('#6a3a20', 'fur').ragged(2))
    for n in ('leg_r', 'leg_l'): r.limb(n, 'shin' + n[3:], 0, -12, 0, 4, 12, 4, lambda s: s.base(S, 'skin').band(7, 9, '#c23a2a'), 6)
    G = ['.......................w', '.....................iww', '....................iiw.', '...................rii..', '..................b.r...', '.................b......', '................b.......', '...............b........', '..............b.........', '.............b..........', '............b...........', '...........b............', '..........b.............', '.........b..............', '........b...............', '.......b................', '......b.................', '.....b..................', '....b...................']
    r.sprite('fore_r', G, {'i': '#5a5058', 'w': '#c8c0c8', 'b': '#6a4a2a', 'r': '#c23a2a'}, (0, -12, -9), (.4, 0, 0), name='axe')
    r.save()

# ── речі ────────────────────────────────────────────────────────────────

def bell(r, p, k=1):
    """Дзвін висить від нуля вниз."""
    B = '#c98f34'; m = lambda c=B, sh=1: (lambda s: s.base(c, 'metal', shade=sh, spread=.8))
    r.cube(p, 0, -3, 0, 4, 3, 4, m('#a87428')); r.cube(p, 0, -6, 0, 9, 4, 9, m()); r.cube(p, 0, -13, 0, 12, 8, 12, lambda s: [m()(s), [s.art(f, 2, 2, ['d.dd.d.d', '.d..d.d.', 'dd.dd.dd'], {'d': '#7a5218'}) for f in ('front', 'back', 'right', 'left')]]); r.cube(p, 0, -16, 0, 15, 3, 15, m('#d8a040', .8)); r.quads[-1][3].bottom[2:-2, 2:-2] = (*rgb('#3a2408'), 255)
    r.part('clapper', p, (0, -8, 0)); r.cube('clapper', 0, -7, 0, 1, 7, 1, m('#5a5e68')); r.cube('clapper', 0, -10, 0, 3, 3, 3, m('#6b6f78'))
def plank(c='#7a5230', sh=1): return lambda s: s.base(c, 'plank', shade=sh)
def things():
    r = Rig('bell', 128); r.part('root'); r.cube('root', 0, 0, 0, 34, 3, 3, plank()); r.cube('root', 0, -.6, 0, 5, 4, 4, lambda s: s.base('#c8b48a', 'cloth')); [r.cube('root', 15 * e, -.4, 0, 2, 4, 4, lambda s: s.base('#c8b48a', 'cloth')) for e in (-1, 1)]; r.part('bell', 'root', (0, 0, 0)); bell(r, 'bell'); r.save()
    # дзвін на козлах у таборі
    r = Rig('bellrack', 256); r.part('root')
    for e in (-1, 1):
        for z in (-1, 1): n = f'post{e}{z}'; r.part(n, 'root', (13 * e, 25, 0), (.32 * z, 0, 0)); r.cube(n, 0, -26, 0, 3, 28, 3, lambda s: s.base('#6a5038', 'bark', 'rings'))
    r.cube('root', 0, 24, 0, 32, 3, 3, lambda s: s.base('#6a5038', 'bark', 'rings')); r.part('bell', 'root', (0, 24, 0)); bell(r, 'bell'); r.save()
    # дзвіниця: чотири стовпи, ґонтовий дах, дві балки для дзвонів
    r = Rig('belfry', 512); r.part('root'); W = '#8a6238'
    r.cube('root', 0, -14, 0, 48, 14, 32, rock('#77787a', .15, 6))
    r.cube('root', 0, 0, 0, 52, 4, 36, lambda s: rock('#8a8d86', .3, 5)(s))
    for x in (-21, 0, 21):
        for z in (-13, 13): r.cube('root', x, 4, z, 4, 46, 4, plank(W)); r.cube('root', x, 44, z, 6, 3, 6, plank('#6a4826'))
    for z in (-13, 13): r.cube('root', 0, 47, z, 50, 4, 4, plank('#6a4826')); [r.cube('root', x, 12, z, 17, 3, 2, plank('#a8362e')) for x in (-10.5, 10.5)]
    for i, (w, d) in enumerate(((60, 40), (50, 32), (40, 24), (30, 16), (18, 8))): r.cube('root', 0, 51 + i * 5, 0, w, 6, d, lambda s: s.base('#5d4632' if i % 2 else '#6b5139', 'plank', shade=1.7).patches(MOSS, 'moss', .12))
    r.cube('root', 0, 76, 0, 3, 9, 3, plank('#c98f34')); r.cube('root', 0, 80, 0, 7, 2, 2, plank('#c98f34'))
    for i, x in enumerate((-10.5, 10.5)): r.cube('root', x, 44, 0, 3, 3, 26, plank()); q = 'bell%d' % i; r.part(q, 'root', (x, 44, 0)); bell(r, q); r.parts[-1]['name'] = 'clapper%d' % i; [None for _ in ()]; r.quads[-2:] = [('clapper%d' % i, *t[1:]) for t in r.quads[-2:]]
    r.save()
    # намет опришків
    r = Rig('tent', 256); r.part('root')
    for e in (-1, 1): n = 'side%d' % e; r.part(n, 'root', (0, 29, 0), (0, 0, .72 * e)); r.cube(n, 0, -36, 0, 1, 37, 36, lambda s: [s.base('#a8925e', 'cloth', shade=1.3), s.band(26, 28, '#8a2a22'), s.band(30, 31, '#8a2a22'), s.patches('#8a7448', 'cloth', .1)])
    for z in (-18, 18): r.cube('root', 0, 0, z, 2, 33, 2, plank('#5a4028'))
    r.cube('root', 0, 28, 0, 2, 2, 40, plank('#5a4028')); r.part('flag', 'root', (0, 33, 18)); r.cube('flag', 5, 0, 0, 10, 6, 1, lambda s: s.base('#a8262a', 'cloth').art('front', 3, 1, ['.y.', 'yyy', '.y.'], {'y': GOLD}).cut('front', ['.' * 8 + '__', '.' * 9 + '_'])); r.cube('root', -5, 0, -4, 10, 3, 18, lambda s: s.base('#6a4a34', 'fur', shade=1)); r.cube('root', -5, 3, -10, 8, 2, 5, lambda s: s.base('#d8ccb0', 'cloth')); r.save()
    # вогнище
    r = Rig('hearth', 128); r.part('root')
    for i in range(8): a = i * .7854; r.cube('root', math.sin(a) * 9, 0, math.cos(a) * 9, 5, 4 - i % 2, 5, rock('#77787a', .1, 1))
    for i in range(3): n = 'log%d' % i; r.part(n, 'root', (0, 3, 0), (0, i * 1.05, .22)); r.cube(n, 0, -2, 0, 16, 4, 4, lambda s: [s.base('#4a3424', 'bark'), cracks(s, 3, '#ff8a2a', True)])
    r.save()
    r = Rig('drum', 128); r.part('root'); r.cube('root', 0, 0, 0, 12, 13, 12, lambda s: [s.base('#8a4a2a', 'plank', shade=1), [s.art(f, 0, 3, ['y..y..y..y..', '.yy.yy.yy.yy', '............', 'r.r.r.r.r.r.'], {'y': '#f0c04a', 'r': '#c23a30'}) for f in ('front', 'back', 'right', 'left')]]); r.part('skin', 'root', (0, 13, 0)); r.cube('skin', 0, 0, 0, 13, 2, 13, lambda s: s.base('#e6d4b0', 'leather', shade=.5)); r.save()
    # плита танцю: part sign світиться
    r = Rig('tile', 128); r.part('root'); r.cube('root', 0, 0, 0, 20, 2, 20, rock('#9a8a6a', .06, 4)); r.part('sign', 'root', (0, 2, 0))
    r.cube('sign', 0, 0, 0, 14, 1, 14, lambda s: [s.clear('side', 'bottom'), s.art('top', 0, 0, ['...gggggggg...', '..g........g..', '.g...gggg...g.', 'g...g....g...g', 'g..g..gg..g..g', 'g..g.gGGg.g..g', 'g..g.gGGg.g..g', 'g..g..gg..g..g', 'g...g....g...g', '.g...gggg...g.', '..g........g..', '...gggggggg...'], {'g': '#ffb43a', 'G': '#fff2c0'}, 'gG')], -.02); r.save()
    # менгір і його уламок
    for name, H in (('menhir', 44), ('menhir_stub', 11)):
        r = Rig(name, 256); r.part('root'); r.cube('root', 0, 0, 0, 15, H, 11, lambda s: [rock('#8d9086', .22, 9)(s), [s.art(f, 3, 8, ['...g....', '..g.g...', '.g...g..', 'g..g..g.', '.g...g..', '..g.g...', '...g....', '........', '.gggggg.', 'g......g', 'g.gggg.g', 'g.g..g.g', 'g.g.gg.g', 'g.g....g', '.ggggggg'], {'g': '#a8e05a'}, 'g') for f in ('front', 'back') if H > 20]] + ([s.ragged(6, 'top')] if H < 20 else []))
        if H > 20: r.cube('root', 1, H - 1, 0, 11, 5, 8, rock('#8d9086', .5, 1))
        for i in range(5): a = i * 1.3 + .4; r.cube('root', math.sin(a) * 9, 0, math.cos(a) * 7, 6, 3 + i % 3, 5, rock('#77787a', .3, 1))
        r.save()
    # брила; камінь сестри з повіками
    r = Rig('boulder', 128); r.part('root'); r.cube('root', 0, -10, 0, 20, 20, 20, rock('#7d7a74', .12, 9)); r.cube('root', 0, -8, 0, 15, 16, 24, rock('#86837c', .1, 5)); r.cube('root', 0, -8, 0, 24, 16, 15, rock('#86837c', .1, 5)); r.save()
    r = Rig('sisterstone', 128); r.part('root'); C = '#9a9c92'
    r.cube('root', 0, 0, 0, 14, 14, 10, lambda s: [rock(C, .1, 2)(s), s.art('front', 2, 3, ['ddd....ddd', '.EEE..EEE.', '.EkE..EkE.', '.EEE..EEE.', '....dd....', '...p..p...', '....mm....'], {'d': '#6d7068', 'E': '#d8ff7a', 'k': '#38502a', 'm': '#7a5a52', 'p': '#c08a80'}, 'E')]); r.cube('root', 0, 12.6, -.4, 15, 3, 11, lambda s: s.base('#59782f', 'moss', shade=1.3).ragged(2))
    for e in (-1, 1):
        r.part('lid%d' % e, 'root', (2.5 * e, 10, 5.1)); r.cube('lid%d' % e, 0, -3, 0, 3, 3, 1, lambda s: s.base('#8a8d84', 'skin').clear('back'), .02)
        r.cube('root', 3 * e, 3, -5.4, 2, 11, 1, lambda s: s.base('#6a4a2a', 'leather'))
    for i in range(5): a = (i - 2) * .6; r.cube('root', math.sin(a) * 6, 14.6, math.cos(a) * 4 - .4, 3, 2, 3, lambda s: [s.base(('#ff9ad0', '#ffe07a', '#ffffff')[i % 3], 'skin'), s.art('top', 1, 1, ['y'], {'y': '#ffb43a'})])
    r.save()
    # слід сестри: втоптана земля, а в ній світло
    r = Rig('track', 256); r.part('root'); F = [(0, -30, 18, 14), (0, -15, 24, 16), (1, 3, 28, 20), (2, 19, 31, 14), (-12, 31, 9, 10), (-2, 35, 7, 10), (7, 34, 7, 9), (14, 31, 6, 8)]
    for i, (x, z, w, d) in enumerate(F): r.cube('root', x, 0, z, w, 1, d, lambda s: s.base('#4a5a28', 'moss', shade=.4).specks(w // 3, '#7a8f3a', ('top',)))
    r.part('light', 'root', (0, 1, 0))
    for i, (x, z, w, d) in enumerate(F): r.cube('light', x, 0, z, w - 2, 1, d - 2, lambda s: [s.clear('side', 'bottom', 'top')] + [s.art('top', s.r.randint(1, max(2, w - 5)), s.r.randint(max(1, d - 5)), [['g...', '.g..', '.gg.', '...g'], ['..g.', '.g..', 'gg..', 'g...'], ['.g', 'gg', 'g.', 'g.']][q % 3], {'g': '#d8ff7a'}, 'g') for q in range(max(1, w * d // 60))], -.02)
    for i in range(12): a = i * .5236; r.cube('root', math.sin(a) * 19, 0, math.cos(a) * 41 + 1, 7, 3 + i % 3, 7, lambda s: s.base('#5d6f30', 'moss', shade=1).patches('#7a5a3a', 'leather', .3))
    r.save()
    r = Rig('stoneflower', 64); r.part('root'); r.cube('root', 0, 0, 0, 2, 16, 2, lambda s: s.base('#5a8a30', 'moss')); [r.cube('root', 3 * e, 4 + 2 * e, 0, 5, 1, 3, lambda s: s.base('#6fa03a', 'moss')) for e in (-1, 1)]; r.part('bud', 'root', (0, 16, 0)); r.cube('bud', 0, 0, 0, 4, 3, 4, lambda s: s.base('#ffd84a', 'skin').specks(6, '#ff9a3a'))
    for i in range(6): n = 'petal%d' % i; r.part(n, 'bud', (0, 1, 0), (0, i * 1.0472, 0)); r.cube(n, 0, 0, 5, 4, 1, 7, lambda s: s.base('#ff9ad0', 'skin', shade=.6).art('top', 1, 0, ['ww', '..', '..', 'dd', 'dd'], {'w': '#ffe0f0', 'd': '#e06aa8'}))
    r.save()

sister(); rival(); brigand('opryshok', False); brigand('opryshok_bow', True); otaman(); dancer(); crooked(); things()
Skin.ragged = _ragged
