"""Чорт: покупці ярмарку, троє при свічках, Куций, Гравець із казанами, вартовий корони, Писар пекла і їхні речі."""
import math
FIRE, HOT, RED, INK, GOLD, BONE = '#ff7a22', '#ffd45a', '#a8322c', '#1c1418', '#e2b23c', '#d8ccb0'

def human(r, tall=12, arm=4, wide=8, high=12):
    r.part('root'); r.part('body', 'root', (0, tall, 0)); r.part('head', 'body', (0, high, 0))
    for e, n in ((-1, 'r'), (1, 'l')): r.part('arm_' + n, 'body', ((wide + arm) / 2 * e, high - 2, 0)); r.part('leg_' + n, 'root', (2 * e, tall, 0))
def lids(r, c, y=4, w=8, z=3.55, rows=('_..__.._',)): r.part('blink', 'head'); r.cube('blink', 0, y, z, w, len(rows), 1, lambda s: s.base(c, 'skin').cut('front', list(rows)).clear('top', 'bottom', 'back'))
def plain(c, kind='cloth', **k): return lambda s: s.base(c, kind, **k)
def limbs(r, sleeve, hand, legs, boot, arm=4, tall=12, cuff=None, hoof=False):
    def a(s): s.base(sleeve, 'cloth'); s.band(9, 12, hand, 'skin'); s.band(8, 9, cuff or sleeve, 'cloth')
    def l(s): s.base(legs, 'cloth'); s.band(tall - 4, tall, boot, 'leather')
    for e, n in ((-1, 'r'), (1, 'l')):
        r.limb('arm_' + n, 'fore_' + n, 0, -10, 0, arm, 12, 4, a, 6, mirror=e > 0); r.limb('leg_' + n, 'shin_' + n, 0, -tall, 0, 4, tall, 4, l, tall // 2, mirror=e > 0)
        r.cube('shin_' + n, 0, -tall // 2, 2.6, 4 if not hoof else 3, 2, 2, plain(boot, 'leather'))
def horn(r, name, parent, at, rot, sizes, c='#4a3a38', tip='#8a7468'):
    """Ріг із кількох ланок; sizes — (товщина, довжина, згин)."""
    p = parent
    for i, (w, h, bend) in enumerate(sizes):
        n = name + (str(i) if i else ''); r.part(n, p, at if i == 0 else (0, sizes[i - 1][1] - .6, 0), rot if i == 0 else (bend[0], 0, bend[1]))
        r.cube(n, 0, 0, 0, w, h, w, lambda s: [s.base(c if i < len(sizes) - 1 else tip, 'bone', shade=1.2), [s.band(y, y + 1, '#33262a', 'bone') for y in range(1, h, 3)]]); p = n

# ── I. покупці ──────────────────────────────────────────────────────────

def cook():
    """Голодний: пузатий чортяка з черпаком, у засмальцьованому фартусі."""
    r = Rig('buyer_cook', 256); human(r, 10, 4, 12, 13); SK = '#c25a42'
    def face(s): s.base(SK, 'skin'); s.art('front', 0, 1, ['..........', '.kkk..kkk.', '.wo....ow.', '..........', '..mmmmmm..', '.dmtmmtmd.', '..mmmmmm..'], {'k': '#5a2018', 'w': '#fff2d8', 'o': '#2a1410', 'm': '#4a1410', 't': '#f4ead0', 'd': '#8f3a2c'})
    r.cube('head', 0, 0, 0, 10, 9, 9, face); lids(r, '#a04634', 5, 10, 4.05, ('_..____..'.ljust(10, '_'),)); r.cube('head', 0, 3, 5.4, 4, 3, 2, lambda s: s.base('#d06a50', 'skin').art('front', 0, 1, ['k..k'], {'k': '#5a2018'}))
    for e in (-1, 1): horn(r, 'horn%d' % e, 'head', (3.6 * e, 7.4, 0), (0, 0, -.6 * e), ((3, 3, None), (2, 3, (0, .7 * e)))); n = 'sway_ear%d' % e; r.part(n, 'head', (5 * e, 4, 0), (0, 0, -.5 * e)); r.cube(n, 1.5 * e, -1, 0, 4, 3, 1, plain('#d06a50', 'skin'))
    r.part('hat', 'head', (0, 8.4, 0), (0, 0, .1)); r.cube('hat', 0, 0, 0, 8, 3, 8, plain('#e8e0d0')); r.cube('hat', 0, 2.6, 0, 11, 5, 11, lambda s: s.base('#f0eadc', 'cloth', shade=1.3).specks(4, '#b06a4a'))
    r.cube('body', 0, 0, 0, 12, 13, 8, plain('#7a3a30')); r.part('belly', 'body', (0, 4, 3)); r.cube('belly', 0, -4, 0, 13, 9, 5, plain(SK, 'skin'))
    r.part('sway_front', 'body', (0, 11, 6)); r.cube('sway_front', 0, -15, 0, 10, 15, 1, lambda s: s.base('#e2d8c4', 'cloth', shade=1).specks(16, '#a04a2a').specks(8, '#6a7a2a').art('front', 2, 7, ['pppppp', 'pqqqqp', 'pppppp'], {'p': '#b8ac94', 'q': '#d0c6b0'}).ragged(2))
    limbs(r, '#7a3a30', SK, '#4a2a28', INK, 5, 10, '#e2d8c4', True)
    r.part('tool', 'fore_r', (0, -5, 0), (1.5, 0, 0)); r.cube('tool', 0, -5, 0, 1, 16, 1, plain('#7a5230', 'plank')); r.cube('tool', 0, 11, 1, 5, 3, 5, lambda s: [s.base('#8a8e96', 'metal'), s.face('top').__setitem__((slice(1, 4), slice(1, 4)), (*rgb('#c87a30'), 255))])
    r.part('tail', 'body', (0, 1, -4), (.7, 0, 0)); r.cube('tail', 0, -9, 0, 2, 9, 2, plain(SK, 'skin')); r.part('tail2', 'tail', (0, -8, 0), (.6, 0, 0)); r.cube('tail2', 0, -6, 0, 1, 6, 1, plain(SK, 'skin')); r.cube('tail2', 0, -9, 0, 4, 4, 3, plain('#3a2020', 'fur'))
    r.save()

def mason():
    """Каменяр: кремезний, наче сам витесаний, з клином і кайлом."""
    r = Rig('buyer_mason', 256); human(r, 11, 6, 13, 13); ST = '#6d6672'
    def stone(n=3): return lambda s: [s.base(ST, 'leather', shade=1.2, spread=.7), s.specks(n * 3, '#8f8896'), [s.side.__setitem__((slice(y, y + 2), x % s.W), (*rgb(FIRE), 255)) or s.glow['side'].__setitem__((slice(y, y + 2), x % s.W), (*rgb(FIRE), 255)) for y, x in ((s.r.randint(max(1, s.h - 2)), s.r.randint(s.W)) for _ in range(n))]]
    def face(s): stone(1)(s); s.art('front', 0, 1, ['kkkk..kkkk', '.kkk..kkk.', '.koo..ook.', '..........', '...kkkk...', '..bbbbbb..', '.bbbbbbbb.'], {'k': '#39343e', 'o': HOT, 'b': '#4a4450'}, 'o')
    r.cube('head', 0, 0, 1, 10, 9, 9, face); lids(r, '#575060', 5, 10, 5.05, ('_...__...'.ljust(10, '_'),)); r.part('sway_front', 'head', (0, 2, 6)); r.cube('sway_front', 0, -7, 0, 8, 7, 2, lambda s: s.base('#4a4450', 'fur').ragged(3))
    for e in (-1, 1): horn(r, 'horn%d' % e, 'head', (4.6 * e, 7, 1), (0, 0, -1.1 * e), ((3, 4, None), (3, 3, (0, 1.0 * e))), '#8a8078', '#b4a898')
    r.cube('body', 0, 0, 0, 13, 13, 8, stone(4)); r.cube('body', 0, 0, 0, 13, 3, 8, plain('#4a3020', 'leather'), .3); r.part('apron', 'body', (0, 10, 4.6)); r.cube('apron', 0, -15, 0, 9, 15, 1, lambda s: s.base('#6a4a30', 'leather', shade=1.2).specks(12, '#a09aa4').art('front', 1, 8, ['iii.iii', 'iii.iii'], {'i': '#4a3020'}).ragged(1))
    for e in (-1, 1): r.part('strap%d' % e, 'body', (4 * e, 8, 0)); r.cube('strap%d' % e, 0, 0, 0, 2, 6, 8, plain('#4a3020', 'leather'), .35)
    limbs(r, ST, '#8a8290', '#4a4450', '#2e2a34', 6, 11, '#4a3020')
    for e, n in ((-1, 'r'), (1, 'l')): r.cube('arm_' + n, .5 * e, -1, 0, 8, 5, 7, stone(2))
    r.part('tool', 'fore_r', (0, -5, 0), (1.5, 0, 0)); r.cube('tool', 0, -7, 0, 2, 20, 2, plain('#7a5230', 'plank')); r.cube('tool', 0, 11, 0, 3, 3, 14, lambda s: s.base('#9aa0aa', 'metal')); r.cube('tool', 0, 10, 7, 2, 2, 3, plain('#c8ced6', 'metal')); r.cube('tool', 0, 10, -7, 2, 2, 3, plain('#c8ced6', 'metal'))
    r.save()

def scribe(name, sly):
    """Писар: довготелесий, у пенсне, з пером за вухом. Хитрун той самий на вигляд, але хвіст із-під поли й куце вухо його виказують."""
    r = Rig(name, 256); human(r, 13, 3, 8, 13); SK = '#d8a08a'
    def face(s): s.base(SK, 'skin'); s.art('front', 0, 1, ['........', '.kk..kk.', 'gwogowgg'[:8], 'gwwggwwg', '.gg..gg.', '...dd...', '..mmmm..' if not sly else '..mmmmm.'], {'k': '#3a2420', 'w': '#f8f0e0', 'o': '#2a4a3a' if not sly else '#7a2a1a', 'g': GOLD, 'd': '#a86a58', 'm': '#6a2a24'}); s.band(0, 2, '#3a2a34', 'fur', ['back', 'right', 'left'])
    r.cube('head', 0, 0, 0, 8, 9, 7, face); lids(r, '#b8806a', 5, 8, 3.05, ('_..__.._',)); r.part('nose', 'head', (0, 4, 3.6), (.25, 0, 0)); r.cube('nose', 0, -2, 1.5, 2, 2, 4, plain('#c88a74', 'skin'))
    r.part('hat', 'head', (0, 8.4, 0)); r.cube('hat', 0, 0, 0, 10, 3, 9, plain('#2e2a44')); r.cube('hat', 0, 3, 0, 8, 2, 7, plain('#3a3458')); r.part('tassel', 'hat', (4, 4.6, 0), (0, 0, -.3)); r.cube('tassel', 0, -7, 0, 1, 7, 1, plain(GOLD))
    r.part('quill', 'head', (4.4, 6, -1), (-.7, 0, -.3)); r.cube('quill', 0, 0, 0, 1, 8, 3, lambda s: s.base('#e8e4f0', 'fur').ragged(2, 'top'))
    for e in (-1, 1): horn(r, 'horn%d' % e, 'head', (2.6 * e, 9, 2.4), (-.3, 0, -.3 * e), ((2, 3, None),), '#6a5048', '#6a5048')
    r.cube('body', 0, 0, 0, 8, 13, 5, lambda s: s.base('#3a3458', 'cloth').art('front', 3, 0, ['ww', 'ww', '.w', 'yw', 'y.', '..', 'y.', '..', 'y.'], {'w': '#e8e0d0', 'y': GOLD}))
    r.part('sway_front', 'body', (0, 1, 2.6)); r.cube('sway_front', 0, -11, 0, 9, 12, 1, lambda s: s.base('#332e50', 'cloth', shade=1.3).ragged(2)); r.part('sway_back', 'body', (0, 1, -2.6)); r.cube('sway_back', 0, -11, 0, 9, 12, 1, lambda s: s.base('#2a2642', 'cloth', shade=1.3).ragged(3))
    limbs(r, '#3a3458', SK, '#241f38', INK, 3, 13, '#e8e0d0')
    r.part('tool', 'fore_l', (0, -5, 1), (1.3, 0, 0)); r.cube('tool', 0, -5, 1, 7, 9, 2, lambda s: s.base('#6a2a2e' if not sly else '#5a3a2a', 'leather').art('front', 1, 1, ['yyyyy', 'y...y', 'y.y.y', 'y...y', 'yyyyy'], {'y': GOLD}))
    if sly:
        r.part('tail', 'body', (2, 0, -3), (1.2, .5, 0)); r.cube('tail', 0, -10, 0, 2, 10, 2, plain('#a8322c', 'skin')); r.part('tail2', 'tail', (0, -9, 0), (.9, 0, 0)); r.cube('tail2', 0, -7, 0, 1, 7, 1, plain('#a8322c', 'skin')); r.cube('tail2', 0, -10, 0, 5, 4, 1, lambda s: s.base('#7a1e1c', 'skin').cut('front', ['__.__', '_..._', '.....', '_..._']).cut('back', ['__.__', '_..._', '.....', '_..._']))
    r.save()

# ── II. троє при свічках ────────────────────────────────────────────────

def folk(name, SK, hair, shirt, belt, pants, boot, face, extra, wide=8):
    r = Rig(name, 256); human(r, 12, 4, wide, 12)
    def f(s): s.base(SK, 'skin'); s.art('front', 0, 1, face, {'k': hair, 'w': '#f6f0e4', 'o': '#3a5a7a', 'b': hair, 'm': '#7a3a30', 'n': '#d89a80', 'd': '#a8705a'}); s.band(0, 5, hair, 'fur', ['back']); s.band(0, 3, hair, 'fur', ['right', 'left'], ('bottom', 2))
    r.cube('head', 0, 0, 0, 8, 8, 8, f); lids(r, '#a87058'); r.part('nose', 'head', (0, 3, 4)); r.cube('nose', 0, -1, .6, 2, 3, 2, plain('#d08e74', 'skin'))
    def b(s): s.base(shirt, 'cloth'); s.art('front', wide // 2 - 1, 0, ['rr', 'rr', 'xr', 'rr', 'rx'], {'r': RED, 'x': '#2a2a34'}); s.band(9, 12, belt, 'cloth')
    r.cube('body', 0, 0, 0, wide, 12, 5, b)
    limbs(r, shirt, SK, pants, boot, 4, 12, RED); extra(r); r.save()

def hnat():
    def x(r):
        S = '#d8b45a'; r.part('hat', 'head', (0, 6.6, 0), (-.06, 0, .04)); r.cube('hat', 0, 0, 0, 15, 1, 15, plain(S, 'plank')); r.cube('hat', 0, 1, 0, 9, 4, 9, lambda s: s.base(S, 'plank').band(2, 4, RED))
        r.part('sway_front', 'head', (0, 1.4, 4)); r.cube('sway_front', 0, -7, 0, 8, 8, 2, lambda s: s.base('#8a6a4a', 'fur', shade=1.4).ragged(3)); r.part('belly', 'body', (0, 3, 2)); r.cube('belly', 0, -2, 0, 9, 7, 3, plain('#e4dac4')); r.cube('belly', 0, -2, 0, 9, 3, 3, plain(RED), .2)
    folk('man_hnat', '#d0967c', '#8a6a4a', '#e4dac4', RED, '#5a4a6a', '#3a2820', ['.bbb.bbb', '........', '.wo..ow.', '........', '........', '..mmmm..', '........'], x, 10)

def panas():
    def x(r):
        H = '#2a1e1a'; r.part('sway_lock1', 'head', (1, 8, 0), (.2, 0, -.9)); r.cube('sway_lock1', 0, -.4, 0, 2, 9, 2, plain(H, 'fur'))                                          # оселедець
        for e in (-1, 1): r.part('stache%d' % e, 'head', (.8 * e, 2.4, 4.6), (0, 0, .5 * e)); r.cube('stache%d' % e, 0, -7, 0, 2, 7, 1, plain(H, 'fur'))
        r.cube('head', -4.6, 0, 0, 1, 2, 1, plain(GOLD, 'metal'))
        for e, n in ((-1, 'r'), (1, 'l')): r.cube('leg_' + n, .4 * e, -8, 0, 6, 8, 7, plain('#a83a30'))
        r.part('sway_back', 'body', (0, 11, -3)); r.cube('sway_back', 0, -14, 0, 10, 14, 1, lambda s: s.base('#3a4a6a', 'cloth', shade=1.2).ragged(1)); r.part('pipe', 'head', (1.4, 1.6, 4.4), (.2, .3, 0)); r.cube('pipe', 0, 0, 2.5, 1, 1, 5, plain('#5a3820', 'plank')); r.cube('pipe', 0, 0, 5, 2, 3, 2, plain('#7a3a28', 'bark'))
    folk('man_panas', '#c88a6c', '#2a1e1a', '#ece4d4', '#3a7a5a', '#a83a30', '#7a2420', ['kkk..kkk', '.k....k.', '.wo..ow.', '........', '........', '..mmmm..', '........'], x)

def kyrylo():
    def x(r):
        r.part('hat', 'head', (0, 6, 0), (-.05, 0, -.08)); r.cube('hat', 0, 0, 0, 9, 3, 9, lambda s: s.base('#3a3638', 'fur', shade=1.3)); r.cube('hat', 0, 2.6, 0, 8, 4, 8, plain('#4a5a3a')); r.cube('hat', 0, 6, 0, 5, 3, 5, plain('#4a5a3a'))
        r.part('sway_front', 'body', (0, 9, 3)); r.cube('sway_front', 0, -14, 0, 7, 14, 1, lambda s: s.base('#d8d4c8', 'cloth', shade=1).specks(20, '#ffffff').ragged(1)); r.cube('head', 0, 1.4, 4, 5, 1, 1, plain('#b0653a', 'fur')); r.part('sack', 'body', (3, 8, -4), (.1, 0, -.2)); r.cube('sack', 0, -7, 0, 7, 9, 4, plain('#c0a47a')); r.cube('sack', 0, 2, 0, 3, 2, 3, plain('#a88a60'))
    folk('man_kyrylo', '#e0aa90', '#b0653a', '#d4c8b0', '#6a4a30', '#4a4438', '#4a3426', ['........', '.bb..bb.', '.wo..ow.', 'nn....nn', '........', '..mmmm..', '........'], x)

def kutsyi():
    """Куций: козячі ноги, свинячий писок, куций хвіст і жилетка з чужого плеча."""
    r = Rig('kutsyi', 256); r.part('root'); r.part('body', 'root', (0, 11, 0)); r.part('head', 'body', (0, 10, 1)); FUR, SK = '#38242a', '#b8443a'
    def b(s): s.base(SK, 'skin'); s.art('front', 1, 2, ['.d..d.', '......', '.dddd.'], {'d': '#8a2e2a'})
    r.cube('body', 0, 0, 0, 7, 10, 4, b); r.cube('body', 0, -1, 0, 8, 3, 5, lambda s: s.base(FUR, 'fur', shade=1.4).ragged(1))
    def v(s): s.base('#2e4a4a', 'cloth'); s.cut('front', ['...__...'] * 5 + ['........'] * 3); s.top[...] = 0; s.bottom[...] = 0; [s.art('front', 3, y, ['yy'], {'y': GOLD}) for y in (5, 7)]; s.art('back', 2, 2, ['pppp', 'pqqp', 'pppp'], {'p': '#7a5a30', 'q': '#a88a50'})
    r.cube('body', 0, 2, 0, 8, 8, 5, v, .2)
    def face(s): s.base(SK, 'skin'); s.art('front', 0, 1, ['kk....kk', '.kkk.kkk'[:8], '.yo..oy.', '........', '........', 'tmmmmmmt', '.mtmmtm.'], {'k': '#5a1a18', 'y': HOT, 'o': '#2a0e0c', 'm': '#3a1010', 't': '#f8eed8'}, 'y'); s.band(0, 3, FUR, 'fur', ['back', 'right', 'left'], ('bottom', 2))
    r.cube('head', 0, 0, 0, 8, 8, 8, face); lids(r, '#8a2e2a', 4, 8, 3.55); r.part('nose', 'head', (0, 3, 4)); r.cube('nose', 0, -1.4, 1, 4, 3, 3, lambda s: s.base('#d8705e', 'skin').art('front', 0, 1, ['k..k'], {'k': '#4a1410'})); r.part('jaw', 'head', (0, 1, .6)); r.cube('jaw', 0, -2, 1, 6, 2, 6, plain('#a03a32', 'skin')); r.part('sway_goatee', 'jaw', (0, -1.6, 4)); r.cube('sway_goatee', 0, -5, 0, 2, 5, 1, lambda s: s.base(FUR, 'fur').ragged(1))
    r.cube('head', 0, 6.6, -1, 7, 3, 7, lambda s: s.base(FUR, 'fur', shade=1.5).ragged(1, 'top'))
    for e in (-1, 1):
        horn(r, 'horn%d' % e, 'head', (2.8 * e, 7.4, 1), (-.25, 0, -.45 * e), ((3, 4, None), (2, 4, (-.5, .4 * e)), (1, 3, (-.4, .5 * e))), '#6a5a50', '#d8ccb0'); n = 'sway_ear%d' % e; r.part(n, 'head', (4 * e, 5, 0), (0, 0, -.25 * e)); r.cube(n, 2 * e, -1, 0, 5, 3, 1, plain('#c8564a', 'skin'))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (5 * e, 8.6, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -10, 0, 3, 11, 3, lambda s: s.base(SK, 'skin').band(7, 9, FUR, 'fur'), 5); r.part('hand_' + n, 'fore_' + n, (0, -5, 0))
        for i in range(3): r.cube('hand_' + n, (i - 1) * 1.1, -3, .3, 1, 3, 1, plain('#2a1614', 'bone'))
        r.part('leg_' + n, 'root', (2.2 * e, 11, 0)); r.limb('leg_' + n, 'shin_' + n, 0, -11, 0, 4, 11, 4, lambda s: s.base(FUR, 'fur', shade=1.5), 5); r.cube('shin_' + n, 0, -5, .6, 4, 2, 5, lambda s: s.base('#1a1214', 'bone').art('front', 1, 0, ['kk'], {'k': '#000000'})); r.cube('leg_' + n, .2 * e, -5, 0, 5, 6, 5, lambda s: s.base(FUR, 'fur', shade=1.4).ragged(2))
    r.part('tail', 'body', (0, 0, -2.4), (1.0, 0, 0)); r.cube('tail', 0, -6, 0, 2, 6, 2, plain(SK, 'skin')); r.part('tail2', 'tail', (0, -5.4, 0), (.5, 0, 0)); r.cube('tail2', 0, -5, 0, 3, 5, 3, lambda s: s.base(FUR, 'fur', shade=1.5).ragged(2))
    r.save()

# ── III. Гравець і казани ───────────────────────────────────────────────

def hazard():
    """Дух-картяр: циліндр, маска з усмішкою, рукавички без рук і поли, що стають димом."""
    r = Rig('hazard', 256); r.part('root'); r.part('body', 'root', (0, 22, 0)); r.part('head', 'body', (0, 14, 1)); V, D = '#4a2450', '#2a1430'
    def coat(s): s.base(V, 'cloth', shade=1.1); s.cut('front', ['.....__.....'] * 2); s.art('front', 3, 0, ['r....r', 'rr..rr', '.rwwr.', '.rwwr.', '..ww..', '..yw..', '..ww..', '..yw..', '..ww..', '..yw..'], {'r': RED, 'w': '#e8dccc', 'y': GOLD})
    r.cube('body', 0, 0, 0, 12, 14, 7, coat); r.cube('body', 0, 11, 0, 16, 4, 9, lambda s: s.base('#5c2e62', 'cloth', shade=1.3).ragged(1)); r.part('bow', 'body', (0, 12, 4.4)); r.cube('bow', -2.6, -1.5, 0, 4, 4, 1, plain(RED)); r.cube('bow', 2.6, -1.5, 0, 4, 4, 1, plain(RED)); r.cube('bow', 0, -1, .3, 2, 3, 1, plain(GOLD, 'metal'))
    def smoke(rag, c): return lambda s: s.base(c, 'cloth', shade=1.8, spread=.7).ragged(rag)
    for n, x, z, w, d in (('sway_front', 0, 3, 11, 1), ('sway_back', 0, -3, 12, 1), ('sway_r', -5.6, 0, 1, 7), ('sway_l', 5.6, 0, 1, 7)): r.part(n, 'body', (x, 1, z)); r.cube(n, 0, -14, 0, w, 14, d, smoke(7, D))
    r.part('tail', 'body', (0, 0, 0)); r.cube('tail', 0, -10, 0, 7, 11, 5, smoke(4, '#3a1c42')); r.part('tail2', 'tail', (0, -9, 0)); r.cube('tail2', 0, -9, 0, 4, 10, 3, smoke(5, '#5a2a62'))
    def mask(s): s.base('#efe6d6', 'bone', shade=.8, spread=.3); s.art('front', 0, 1, ['..........', '.kkk..kkk.', 'kyyyk.kyyyk'[:10], '.kyyk.kyyk'[:10], '..kk...kk.', 'r........r', 'kk......kk', 'kwkwkwkwkk', '.kkkkkkkk.'], {'k': '#1a0e1c', 'y': '#ffe14a', 'w': '#ffffff', 'r': '#c83a5a'}, 'y')
    r.cube('head', 0, 0, 0, 10, 11, 8, mask); r.cube('head', 0, .4, -3, 11, 10, 5, plain(D, 'cloth')); lids(r, '#d8cebc', 6, 10, 3.6, ('_...__...'.ljust(10, '_'), '_...__...'.ljust(10, '_')))
    r.part('laugh', 'head'); r.cube('laugh', 0, .6, 3.62, 10, 5, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, ['kk......kk', 'kwwwwwwwwk', 'krrrrrrrrk', '.kwwwwwwk.', '..kkkkkk..'], {'k': '#1a0e1c', 'w': '#ffffff', 'r': '#c81a3a'}))
    r.part('sulk', 'head'); r.cube('sulk', 0, .6, 3.62, 10, 5, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, ['eeeeeeeeee', 'eekkkkkkee', 'ekwkwkwkke', 'kkeeeeeekk', 'eeeeeeeeee'], {'e': '#e0d6c4', 'k': '#1a0e1c', 'w': '#ffffff'}))
    r.part('hat', 'head', (0, 10, -.4), (-.08, 0, .12)); r.cube('hat', 0, 0, 0, 16, 1, 15, plain(D)); r.cube('hat', 0, 1, 0, 10, 11, 10, lambda s: s.base(D, 'cloth').band(8, 11, RED)); r.cube('hat', 0, 12, 0, 11, 1, 11, plain('#3a1c42')); r.part('card', 'hat', (4, 3, 5), (0, 0, -.35)); r.cube('card', 0, 0, .2, 4, 6, 1, lambda s: s.base('#f4eee0', 'bone', spread=.2).art('front', 0, 0, ['r...', '.rr.', '.rr.', '..r.', '...r'], {'r': '#c81a3a'}))
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('hand_' + n, 'root', (17 * e, 24, 12)); r.cube('hand_' + n, 0, -3, 0, 6, 6, 4, plain('#f0ece4', 'cloth')); r.cube('hand_' + n, 0, 3, 0, 7, 2, 5, plain('#f0ece4', 'cloth')); r.cube('hand_' + n, 0, 5, 0, 5, 3, 4, plain(RED))
        for i in range(3): c = 'finger_' + n + str(i); r.part(c, 'hand_' + n, ((i - 1) * 2, -3, .6)); r.cube(c, 0, -4, 0, 2, 5, 2, plain('#e4ded2', 'cloth'))
        r.part('thumb_' + n, 'hand_' + n, (-3.4 * e, 0, .6), (0, 0, -.7 * e)); r.cube('thumb_' + n, 0, -4, 0, 2, 4, 2, plain('#e4ded2', 'cloth'))
    r.save()

def pot():
    """Казан на чотирьох лапках: кришка підскакує, вуха дрижать."""
    r = Rig('potling', 128); IR = '#4a4650'; r.part('root'); r.part('body', 'root', (0, 5, 0))
    r.cube('body', 0, 0, 0, 12, 2, 12, plain(IR, 'metal')); r.cube('body', 0, 2, 0, 15, 8, 15, lambda s: s.base(IR, 'metal', shade=1.2).band(2, 3, '#6a5a3a', 'metal').specks(8, '#2a262e').art('front', 3, 4, ['kk...kk', 'kyk.kyk', '.k...k.'], {'k': '#1a161c', 'y': '#ff6ab0'}, 'y')); r.cube('body', 0, 10, 0, 17, 2, 17, lambda s: [s.base('#5a5662', 'metal'), s.face('top').__setitem__((slice(2, 15), slice(2, 15)), (*rgb('#0c080e'), 255))])
    r.part('lid', 'body', (0, 12, -7)); r.cube('lid', 0, 0, 7, 15, 2, 15, plain('#565260', 'metal')); r.cube('lid', 0, 2, 7, 9, 1, 9, plain('#6a6674', 'metal')); r.cube('lid', 0, 3, 7, 3, 2, 3, plain('#8a6a34', 'metal'))
    for e in (-1, 1): n = 'sway_ear%d' % e; r.part(n, 'body', (8 * e, 8, 0)); r.cube(n, 1 * e, -4, 0, 1, 4, 7, lambda s: s.base('#8a6a34', 'metal').cut('right', ['.......', '._____.', '._____.']).cut('left', ['.......', '._____.', '._____.']))
    for i, (a, b) in enumerate(((-1, 1), (1, 1), (-1, -1), (1, -1))): n = 'foot%d' % i; r.part(n, 'root', (4.6 * a, 6, 4.6 * b)); r.cube(n, 0, -5, 0, 3, 5, 3, plain(IR, 'metal')); r.cube(n, 0, -6, .8, 4, 2, 5, plain('#3a363e', 'metal'))
    r.save()

# ── IV. корона ──────────────────────────────────────────────────────────

def guard():
    """Вартовий корони: пігліняча туша в чорненому обладунку із золотою личиною й алебардою."""
    r = Rig('crown_guard', 256); human(r, 12, 5, 12, 13); SK, PL = '#d88a74', '#2e2832'
    def face(s): s.base(SK, 'skin'); s.art('front', 0, 2, ['.kkk..kkk.', '.kyk..kyk.', '..........'], {'k': '#3a1c1c', 'y': HOT}, 'y')
    r.cube('head', 0, 0, 0, 10, 8, 8, face); lids(r, '#b06a58', 4, 10, 3.55, ('_...__...'.ljust(10, '_'),)); r.cube('head', 0, 0, 4.6, 6, 4, 2, lambda s: s.base('#c87a66', 'skin').art('front', 1, 1, ['k..k'], {'k': '#5a2a24'}))
    def helm(s): s.base(GOLD, 'metal', shade=1); s.cut('front', ['..........', '.___..___.', '.___..___.', '....__....', '...____...', '...____...']); s.bottom[...] = 0
    r.cube('head', 0, 2, 0, 10, 7, 8, helm, .5); r.part('crest', 'head', (0, 9, 0)); r.cube('crest', 0, 0, -.5, 2, 5, 9, lambda s: s.base(RED, 'fur', shade=1.4).ragged(2, 'top'))
    for e in (-1, 1):
        r.cube('head', 3 * e, 0, 5.4, 1, 4, 1, plain(BONE, 'bone')); n = 'sway_ear%d' % e; r.part(n, 'head', (5 * e, 6, 0), (0, 0, .5 * e)); r.cube(n, .6 * e, -5, 0, 1, 5, 4, plain('#e09a84', 'skin')); horn(r, 'horn%d' % e, 'head', (4.4 * e, 7.6, .6), (-.1, 0, -.9 * e), ((2, 3, None), (2, 3, (0, .9 * e))), '#c8a03a', '#f0d070')
    r.cube('body', 0, 0, 0, 12, 13, 7, lambda s: s.base(PL, 'metal', shade=1.1).art('front', 2, 2, ['y......y', '.y.yy.y.', '.yyyyyy.', '.yyrryy.', '.yyyyyy.'], {'y': GOLD, 'r': '#ff3a5a'}, 'r').band(10, 13, '#5a3a24', 'leather')); r.part('sway_front', 'body', (0, 1, 3.8)); r.cube('sway_front', 0, -9, 0, 6, 9, 1, lambda s: s.base(RED, 'cloth').art('front', 2, 2, ['yy', 'yy'], {'y': GOLD}).ragged(2)); r.part('sway_back', 'body', (0, 12, -4)); r.cube('sway_back', 0, -20, 0, 12, 20, 1, lambda s: s.base('#7a2424', 'cloth', shade=1.3).ragged(4))
    limbs(r, PL, SK, '#4a3428', '#201a22', 5, 12, GOLD)
    for e, n in ((-1, 'r'), (1, 'l')): r.part('plate_' + n, 'arm_' + n, (.6 * e, 1, 0), (0, 0, -.12 * e)); r.cube('plate_' + n, 0, -3, 0, 8, 5, 8, plain(GOLD, 'metal')); r.cube('plate_' + n, 1.6 * e, 2, 0, 2, 3, 2, plain(BONE, 'bone')); r.cube('shin_' + n, 0, -4, .4, 5, 4, 5, plain(PL, 'metal'))
    r.part('tool', 'fore_r', (0, -5, 0), (1.45, 0, 0)); r.cube('tool', 0, -12, 0, 1, 34, 1, plain('#4a3020', 'plank')); r.cube('tool', 0, 14, 3, 1, 8, 6, lambda s: s.base(GOLD, 'metal').cut('right', ['...___', '.....', '......', '......', '......', '.....', '....__', '...___']).cut('left', ['___...', '_.....', '......', '......', '......', '_.....', '__....', '___...'])); r.cube('tool', 0, 16, -2, 1, 3, 4, plain(GOLD, 'metal')); r.cube('tool', 0, 22, 0, 1, 6, 2, plain('#f4e0a0', 'metal'))
    r.save()

def crown():
    r = Rig('hellcrown', 64); r.part('root'); G = '#eab93a'
    def band(s): s.base(G, 'metal', shade=.8); s.top[...] = 0; s.bottom[...] = 0; [s.art(f, 1, 1, ['r..p..r'], {'r': '#ff3a5a', 'p': '#ff9a3a'}, 'rp') for f in ('front', 'right', 'back', 'left')]
    r.cube('root', 0, 0, 0, 9, 3, 9, band, .2); r.cube('root', 0, 0, 0, 8, 3, 8, plain('#7a1e26', 'cloth'), -.1)
    for i in range(8):
        a = i * math.pi / 4; big = i % 2 == 0; n = 'tine%d' % i; r.part(n, 'root', (math.sin(a) * 4.2 * (1 if big else 1.25), 3, math.cos(a) * 4.2 * (1 if big else 1.25)), (.18 * math.cos(a), 0, -.18 * math.sin(a))); r.cube(n, 0, 0, 0, 2, 5 if big else 3, 2, plain(G, 'metal'))
        if big: r.cube(n, 0, 5, 0, 1, 2, 1, lambda s: [s.base('#ff3a5a', 'metal'), s.glow['side'].__setitem__(slice(None), s.side)])
    r.save()

def pedestal():
    r = Rig('crown_stand', 128); r.part('root'); B = '#2c2630'
    r.cube('root', 0, 0, 0, 16, 3, 16, plain(B, 'leather')); r.cube('root', 0, 3, 0, 11, 8, 11, lambda s: s.base('#37303c', 'leather').art('front', 2, 1, ['y.....y', '.y...y.', '.yyyyy.', '.yryry.', '.yyyyy.'], {'y': GOLD, 'r': '#ff3a5a'}, 'r').specks(6, GOLD)); r.cube('root', 0, 11, 0, 14, 2, 14, plain(GOLD, 'metal')); r.cube('root', 0, 13, 0, 10, 2, 10, lambda s: s.base('#8a2030', 'cloth').ragged(0))
    for i, (a, b) in enumerate(((-1, 1), (1, 1), (-1, -1), (1, -1))): r.cube('root', 6.4 * a, 3, 6.4 * b, 2, 4, 2, plain(BONE, 'bone')); r.part('tassel%d' % i, 'root', (4.6 * a, 13, 4.6 * b)); r.cube('tassel%d' % i, .6 * a, -4, .6 * b, 1, 4, 1, plain(GOLD))
    r.save()

# ── V. договір ──────────────────────────────────────────────────────────

def clerk():
    """Писар пекла: згорблений суддя в чорній мантії, баранячі роги, монокль, перо завбільшки зі спис."""
    r = Rig('hellclerk', 256); r.part('root'); r.part('hips', 'root', (0, 16, 0)); r.part('body', 'hips', (0, 4, 0)); r.part('head', 'body', (0, 15, 5)); SK, R = '#8a3a34', '#241a28'
    def robe(rag=0, c=R): return lambda s: [s.base(c, 'cloth', shade=1.2), rag and s.ragged(rag)]
    r.cube('hips', 0, -5, 0, 12, 10, 9, robe()); r.cube('hips', 0, 2, 0, 13, 3, 10, lambda s: s.base(GOLD, 'metal').specks(8, '#8a5a1a'))
    for n, x, z, w, d in (('sway_front', 0, 4.8, 11, 1), ('sway_back', 0, -4.8, 12, 1), ('sway_r', -6.3, 0, 1, 10), ('sway_l', 6.3, 0, 1, 10)): r.part(n, 'hips', (x, -3, z)); r.cube(n, 0, -13, 0, w, 13, d, robe(3))
    r.cube('body', 0, 0, 0, 14, 16, 9, lambda s: s.base(R, 'cloth', shade=1.2).art('front', 4, 0, ['wwwwww', 'wwwwww', '.wwww.', '.wwww.', '..ww..', '..ww..'], {'w': '#e8e0d0'})); r.cube('body', 0, 12, 0, 19, 6, 12, lambda s: s.base('#7a2024', 'fur', shade=1.4).ragged(2))
    r.part('sway_ruff', 'body', (0, 15, 6.4)); r.cube('sway_ruff', 0, -9, 0, 6, 9, 1, lambda s: s.base('#efe8da', 'cloth', shade=1.3).ragged(2))
    def face(s): s.base(SK, 'skin'); s.art('front', 0, 2, ['kkkk..kkkk', '.kyk..gggg', '.kkk..gyyg', '......gggg', '...dddd...', '.mmmmmmmm.', '.tmtmmtmt.'], {'k': '#3a1414', 'y': HOT, 'g': GOLD, 'd': '#6a2824', 'm': '#2a0c0c', 't': '#f4ead0'}, 'y')
    r.cube('head', 0, 0, 0, 10, 11, 9, face); lids(r, '#6a2824', 6, 10, 4.05, ('_...______', '_...______')); r.part('nose', 'head', (0, 5, 4.6), (.35, 0, 0)); r.cube('nose', 0, -2.4, 2, 3, 3, 5, plain('#a04a40', 'skin')); r.part('jaw', 'head', (0, 1, 1)); r.cube('jaw', 0, -3, 1, 8, 3, 7, plain('#7a322c', 'skin')); r.part('sway_beard', 'jaw', (0, -2.4, 4.4)); r.cube('sway_beard', 0, -11, 0, 5, 11, 1, lambda s: s.base('#d8d0c0', 'fur', shade=1.4).ragged(4))
    r.cube('head', 0, 9, -1, 11, 3, 9, lambda s: s.base('#e8e2d4', 'fur', shade=1.3)); [r.cube('head', 5.6 * e, 1, -1, 2, 9, 7, lambda s: s.base('#e0d8c8', 'fur', shade=1.4).ragged(2)) for e in (-1, 1)]
    for e in (-1, 1): horn(r, 'horn%d' % e, 'head', (4.6 * e, 9, .4), (-.4, 0, -1.0 * e), ((4, 5, None), (4, 5, (.3, -.8 * e)), (3, 5, (.5, -.9 * e)), (2, 4, (.5, -.9 * e))), '#5a4a44', '#c8b898')
    for e, n in ((-1, 'r'), (1, 'l')):
        r.part('arm_' + n, 'body', (9 * e, 13, 0)); r.limb('arm_' + n, 'fore_' + n, 0, -17, 0, 4, 18, 4, lambda s: s.base(R, 'cloth').band(14, 18, SK, 'skin'), 9); r.part('sleeve_' + n, 'fore_' + n, (0, 1, 0)); r.cube('sleeve_' + n, 0, -7, -1, 7, 8, 8, lambda s: s.base('#30233a', 'cloth', shade=1.5).ragged(2)); r.part('hand_' + n, 'fore_' + n, (0, -8, 0)); [r.cube('hand_' + n, (i - 1) * 1.4, -4, .4, 1, 4, 1, plain('#2a1414', 'bone')) for i in range(3)]
    r.part('tool', 'hand_r', (0, -1.4, .6), (1.35, 0, 0)); r.cube('tool', 0, -9, 0, 1, 14, 1, plain('#e8dcc0', 'bone')); r.cube('tool', 0, -12, 0, 1, 3, 1, lambda s: [s.base('#ff5a8a', 'metal'), s.glow['side'].__setitem__(slice(None), s.side)]); r.cube('tool', 0, 4, 0, 1, 17, 7, lambda s: s.base('#7a1e2a', 'fur', shade=1.2).ragged(4, 'top')); r.cube('tool', 0, 3, 0, 1, 14, 9, lambda s: s.base('#a82e3a', 'fur', shade=1.4).ragged(5, 'top'))
    r.part('book', 'hand_l', (0, -2, 2), (1.2, 0, 0)); r.cube('book', 0, -6, 0, 11, 13, 3, lambda s: s.base('#3a1a1e', 'leather').art('front', 2, 2, ['y.....y', '.y...y.', '..yyy..', '.yryry.', '..yyy..', '...y...'], {'y': GOLD, 'r': '#ff3a5a'}, 'r'))
    r.save()

def deed():
    """Договір: сувій пекельного пергаменту між двома кам'яними стовпами, на ньому п'ять печаток."""
    r = Rig('deed', 512); r.part('root')
    for e in (-1, 1):
        n = 'post%d' % e; r.part(n, 'root', (44 * e, 0, 0)); r.cube(n, 0, 0, 0, 12, 6, 14, plain('#2c2630', 'leather')); r.cube(n, 0, 6, 0, 8, 46, 9, lambda s: [s.base('#37303c', 'leather', shade=1.3), [s.art('front', 2, y, ['.oo.', 'o..o', '.oo.'], {'o': '#ff4a7a'}, 'o') for y in (6, 18, 30)]]); r.cube(n, 0, 52, 0, 12, 4, 13, plain('#2c2630', 'leather')); horn(r, 'peak%d' % e, n, (0, 56, 0), (0, 0, -.35 * e), ((5, 5, None), (4, 5, (0, .4 * e)), (2, 4, (0, .4 * e))), '#5a4a44', '#c8b898')
    r.part('roll', 'root', (0, 50, 0)); r.cube('roll', 0, -3, 0, 84, 6, 6, plain('#6a4a2a', 'plank')); r.part('sheet', 'root', (0, 47, 1))
    def paper(s): s.base('#d8b88a', 'cloth', shade=.8, spread=.45); [s.art('front', 6 + s.r.randint(3), y, [''.join('l' if s.r.rand() > .22 else '.' for _ in range(64))], {'l': '#8a5a3a'}) for y in (3, 5, 7, 30, 32, 34)]; s.ragged(3); s.specks(20, '#a87a4a')
    r.cube('sheet', 0, -40, 0, 78, 40, 1, paper)
    for i in range(5): n = 'seal%d' % i; r.part(n, 'sheet', ((2 - i) * 15.4, -19, 1)); r.cube(n, 0, -6.5, 0, 13, 13, 1, lambda s: s.base('#6a1420', 'leather').cut('front', ['__.........__', '_..........._'] + ['.............'] * 9 + ['_..........._', '__.........__']).clear('back')); r.cube(n, 0, -5, .6, 10, 10, 1, plain('#8a1e2a', 'leather'))
    r.save()

# ── речі ────────────────────────────────────────────────────────────────

def kettle():
    r = Rig('hellkettle', 256); r.part('root'); W, I = '#5a4030', '#3a363e'
    for i in range(3): a = i * 2.094 + .5; n = 'pole%d' % i; r.part(n, 'root', (math.sin(a) * 14, 0, math.cos(a) * 14), (-.42 * math.cos(a), 0, .42 * math.sin(a))); r.cube(n, 0, 0, 0, 2, 36, 2, plain(W, 'bark'))
    r.cube('root', 0, 30, 0, 5, 3, 5, plain('#8a6a34', 'metal')); r.part('body', 'root', (0, 30, 0)); r.cube('body', 0, -9, 0, 1, 9, 1, plain('#6a6670', 'metal'))
    r.cube('body', 0, -21, 0, 12, 2, 12, plain(I, 'metal')); r.cube('body', 0, -19, 0, 15, 8, 15, lambda s: s.base(I, 'metal', shade=1.1).art('front', 3, 2, ['y.......y', '.y.y.y.y.', '..yyyyy..', '..yryry..', '...yyy...'], {'y': '#c8963a', 'r': '#ff5a3a'}, 'r')); r.cube('body', 0, -11, 0, 17, 2, 17, lambda s: [s.base('#565260', 'metal'), s.face('top').__setitem__((slice(2, 15), slice(2, 15)), (0, 0, 0, 0))]); 
    r.part('hearth', 'root')
    for i in range(9): a = i * .698; r.cube('hearth', math.sin(a) * 11, 0, math.cos(a) * 11, 5, 3 + i % 2, 5, plain('#5a5460', 'leather'))
    for i in range(3): n = 'log%d' % i; r.part(n, 'hearth', (0, 1, 0), (0, i * 1.05, 0)); r.cube(n, 0, 0, 0, 16, 3, 3, plain('#4a3426', 'bark'))
    r.part('ladle', 'body', (0, -11, 0), (.35, 0, .3)); r.cube('ladle', 0, -5, 0, 1, 17, 1, plain('#8a6a44', 'plank'))
    r.save()

def stall():
    """Ятка пекельного ярмарку: прилавок і смугастий дашок."""
    r = Rig('hellstall', 256); r.part('root')
    r.cube('root', 0, 0, 12, 30, 12, 8, lambda s: s.base('#4a3028', 'plank').art('front', 11, 3, ['y......y', '.y.yy.y.', '..yyyy..', '..yrry..', '...yy...'], {'y': GOLD, 'r': '#ff5a3a'}, 'r')); r.cube('root', 0, 12, 12, 33, 2, 11, plain('#6a4634', 'plank'))
    for e in (-1, 1): r.cube('root', 15 * e, 14, 8, 2, 30, 2, plain('#4a3028', 'bark')); r.cube('root', 15 * e, 0, -10, 2, 44, 2, plain('#4a3028', 'bark'))
    r.part('sway_front', 'root', (0, 43, -1), (.18, 0, 0))
    def cloth(s):
        s.base('#a83028', 'cloth', shade=.6)
        for f in ('front', 'back', 'top', 'bottom'):
            a = s.face(f)
            for x in range(0, a.shape[1], 8): a[:, x:x + 4, :3] = (a[:, x:x + 4, :3] * .25 + [168, 150, 120]).clip(0, 255).astype('uint8')
    r.cube('sway_front', 0, 0, 0, 36, 2, 30, cloth); r.part('fringe', 'sway_front', (0, 1, 15)); r.cube('fringe', 0, -6, 0, 36, 6, 1, lambda s: [cloth(s), s.cut('front', ['.' * 36] * 4 + ['_......_' * 5][:1] + ['__....__' * 5][:1])])
    r.part('charm', 'root', (11, 42, 13)); r.cube('charm', 0, -9, 0, 1, 9, 1, plain('#6a6670', 'metal')); r.cube('charm', 0, -15, 0, 5, 6, 5, lambda s: [s.base('#6a4a2a', 'metal'), [s.art(f, 1, 1, ['yyy', 'yyy', 'yyy'], {'y': HOT}, 'y') for f in ('front', 'right', 'back', 'left')]])
    r.save()

def table():
    r = Rig('talktable', 128); r.part('root'); r.cube('root', 0, 0, 0, 10, 10, 10, lambda s: s.base('#6a4a30', 'plank').band(2, 3, '#4a4650', 'metal').band(7, 8, '#4a4650', 'metal')); r.cube('root', 0, 10, 0, 13, 2, 13, plain('#7a5638', 'plank'))
    r.cube('root', 0, 12, 0, 6, 1, 6, plain('#9a7a34', 'metal')); r.part('candle', 'root', (0, 13, 0)); r.cube('candle', 0, 0, 0, 3, 7, 3, lambda s: s.base('#eee2c4', 'bone').ragged(2, 'top')); r.cube('candle', 0, 6, 0, 1, 2, 1, plain(INK)); r.cube('root', -4, 12, 3, 3, 3, 3, plain('#8a5a3a', 'bark')); r.save()

def deal():
    """Те, що виростає на Чорті, коли діє Угода."""
    r = Rig('dealhorns', 64); r.part('root')
    for e in (-1, 1): horn(r, 'horn%d' % e, 'root', (3 * e, 7, 1), (.15, 0, -.7 * e), ((3, 4, None), (3, 4, (-.1, .5 * e)), (2, 4, (-.1, .5 * e)), (1, 3, (0, .3 * e))), '#2a1a20', '#ff6a3a')
    r.save()
    r = Rig('dealtail', 64); r.part('tail0'); p = 'tail0'
    for i in range(5):
        if i: r.part('tail%d' % i, p, (0, 0, -4.6)); p = 'tail%d' % i
        w = 3 if i < 2 else 2; r.cube(p, 0, -w / 2, -2.4, w, w, 5, plain('#8a2a26', 'skin'))
    r.cube(p, 0, -.5, -6.5, 7, 1, 5, lambda s: [s.base('#c83a2a', 'skin'), s.cut('top', ['___.___', '__...__', '_....._', '.......', '_.___._']), s.cut('bottom', ['___.___', '__...__', '_....._', '.......', '_.___._']), s.clear('side')])
    r.save()

cook(); mason(); scribe('buyer_scribe', False); scribe('buyer_rogue', True); hnat(); panas(); kyrylo(); kutsyi(); hazard(); pot(); guard(); crown(); pedestal(); clerk(); deed(); kettle(); stall(); table(); deal()
