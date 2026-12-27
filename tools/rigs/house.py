"""Дім Домовика: порохова діжка й злидень."""
def keg():
    r = Rig('keg'); r.part('root'); r.part('body', 'root', (0, 5, 0)); W = '#7c5631'
    def staves(s):
        s.base(W, 'plank', 'rings', .9, .7); s.band(9, 11, '#6a4627', 'plank')
        s.art('front', 1, 2, ['kk......kk'[:10], 'okk....kko', 'kyk....kyk', '.kk....kk.', '....kk....', '...kookk..'[:10], '..kkyykk..', '..koyyok..', '..kk..kk..'], {'k': '#1b100a', 'o': '#ff7a1e', 'y': '#ffd75a'}, 'oy')
        s.art('back', 2, 3, ['.wwww.', 'wkwwkw', 'wwwwww', '.wkkw.', '.w..w.'], {'w': '#d8cdb4', 'k': '#2a1a10'})                                  # череп на денці
        s.art('right', 4, 3, ['rrr', 'rnr', 'rrr'], {'r': '#a5302a', 'n': '#e4c9a4'}); s.art('left', 6, 6, ['c.', 'cc', '.c', '.c'], {'c': '#2a1a10'})
    r.cube('body', 0, 0, 0, 12, 14, 12, staves)
    r.cube('body', 0, 3, 0, 14, 8, 14, lambda s: s.base(W, 'plank', shade=.5, spread=.7).clear('top', 'bottom').cut('front', ['_' * 14] * 8).cut('back', ['_' * 14] * 8).cut('right', ['_' * 14] * 8).cut('left', ['_' * 14] * 8))
    def hoop(s):
        s.base('#6b6f78', 'metal', shade=.3); s.clear('top', 'bottom')
        for f in ('front', 'right', 'back', 'left'): s.art(f, 1, 0, ['.', '.'], {}); s.art(f, 2, 0, ['w', 'd'], {'w': '#d2d7df', 'd': '#3a3d45'}); s.art(f, 9, 0, ['w', 'd'], {'w': '#d2d7df', 'd': '#3a3d45'})
    for y in (1, 11): r.part('hoop%d' % y, 'body', (0, y, 0)); r.cube('hoop%d' % y, 0, 0, 0, 12, 2, 12, hoop, .5)
    def lid(s): s.base('#8a6338', 'plank', 'plank'); s.art('top', 3, 3, ['kkkk', 'kbbk', 'kbbk', 'kkkk'], {'k': '#3b2415', 'b': '#1b100a'})
    r.part('lid', 'body', (0, 14, -5)); r.cube('lid', 0, 0, 5, 10, 1, 10, lid); r.cube('lid', 0, 1, 5, 3, 1, 3, lambda s: s.base('#2c2a2c', 'earth'))
    F = ['...sy', '..syo', '..ty.', '.tt..', '.t...', 'tt...', 't....', 'tt...', '.t...']; P = {'t': '#cdbd96', 's': '#ffdf6a', 'y': '#fff6c8', 'o': '#ff8a2a'}
    r.part('sway_fuse', 'lid', (0, 1.5, 5)); r.part('fuse2', 'sway_fuse', (0, 0, 0), (0, 1.5708, 0))
    for p in ('sway_fuse', 'fuse2'): r.cube(p, 1, 0, 0, 5, 9, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, F, P, 'syo').art('back', 0, 0, [x[::-1] for x in F], P, 'syo'))
    for e in (-1, 1):                                                                                                                        # вуха-ручки з мотузки
        n = 'sway_ear%d' % e; r.part(n, 'body', (6.6 * e, 10, 0), (0, 0, .25 * e)); r.cube(n, .5 * e, -5, 0, 1, 5, 6, lambda s: s.base('#b79a63', 'cloth').cut('right', ['......', '.____.', '.____.', '......', '_...._']).cut('left', ['......', '.____.', '.____.', '......', '_...._']))
    for x in (-1, 1):
        for z in (-1, 1):
            n = f"leg_{'r' if x < 0 else 'l'}{'f' if z > 0 else 'b'}"; r.part(n, 'root', (3.6 * x, 6, 3.6 * z))
            def foot(s): s.base('#4b3320', 'leather'); s.band(3, 6, '#33343b', 'metal'); s.art('front', 0, 5, ['w.w.w'], {'w': '#c9ced6'})
            r.cube(n, 0, -6, .4, 5, 6, 5, foot)
    r.save()

def zlyden():
    """Злидень: горбатий злодюжка з порожньою торбою за плечима й недогарком на лобі."""
    r = Rig('zlyden'); S, D = '#7f8468', '#4d4a3c'
    r.part('root'); r.part('body', 'root', (0, 6, 0), (.42, 0, 0)); r.part('head', 'body', (0, 7.5, 1.4), (-.36, 0, 0)); r.part('arm_r', 'body', (-4.4, 6.4, .6)); r.part('arm_l', 'body', (4.4, 6.4, .6)); r.part('leg_r', 'root', (-2, 6.5, 0)); r.part('leg_l', 'root', (2, 6.5, 0))
    def head(s):
        s.base(S, 'skin', shade=1.1); s.art('front', 0, 0, ['.l....l.', 'ddd..ddd', 'kyyddyyk', '.ky..yk.', '..l..l..', 'dkkkkkkd', '.wkwkkw.', '..dddd..'], {'l': '#a3a88a', 'd': '#565a44', 'k': '#17140e', 'y': '#ffcf3f', 'w': '#e8dfc0'}, 'y')
        s.specks(5, '#646a50', ('side', 'top')); s.art('right', 2, 5, ['.n', 'n.'], {'n': '#5c6048'}); s.band(0, 2, '#3a3128', 'fur', ['back'], ('bottom', 1))
    r.cube('head', 0, 0, 0, 8, 8, 7, head)
    r.part('blink', 'head'); r.cube('blink', 0, 4, 3.08, 8, 2, 1, lambda s: s.base('#6a6e55', 'skin').cut('front', ['...__...', '...__...']).clear('top', 'bottom', 'back'))
    r.part('jaw', 'head', (0, .6, .5)); r.cube('jaw', 0, -1.6, 0, 6, 2, 6, lambda s: s.base('#6f7459', 'skin').art('front', 0, 0, ['w.ww.w'], {'w': '#e8dfc0'}))
    r.part('nose', 'head', (0, 3.4, 3.4), (.35, 0, 0)); r.cube('nose', 0, -2, 1.5, 2, 3, 3, lambda s: s.base('#8f8a68', 'skin').art('front', 0, 1, ['rr'], {'r': '#a86a50'})); r.cube('nose', 0, -3, 3, 2, 2, 2, lambda s: s.base('#a57d5e', 'skin'))
    EAR = ['_____...', '__......', '........', '_.......', '___.....', '_____._.'];
    for e in (-1, 1):
        n = 'sway_ear%d' % e; r.part(n, 'head', (4 * e, 3, -.5), (0, .35 * e, .12 * e))
        def ear(s, e=e):
            s.base(S, 'skin'); rows = [x if e < 0 else x[::-1] for x in EAR]; s.clear('top', 'bottom', 'left' if e > 0 else 'right')
            for f, rr in (('front', rows), ('back', [x[::-1] for x in rows])): s.cut(f, rr)
            for f in ('right', 'left'): s.face(f)[[0, 1, 4, 5]] = 0
            s.art('front', 2 if e > 0 else 2, 2, ['iiii', 'iii.'] if e > 0 else ['iiii', '.iii'], {'i': '#a87660'}); s.art('front', 6 if e > 0 else 1, 2, ['g'], {'g': '#e8b84a'})
        r.cube(n, 4 * e, -2, 0, 8, 6, 1, ear)
    r.cube('head', 1, 8, 0, 6, 1, 5, lambda s: s.base('#d9cfa8', 'bone').ragged(1).cut('top', ['__....', '......', '......', '.....'+'_', '___...']))                                                    # воскова калюжа
    r.cube('head', 1, 9, 0, 3, 4, 3, lambda s: s.base('#e4dab4', 'bone', shade=1.4).cut('front', ['_..']))
    FL = ['.o.', '.y.', 'oyo', 'oyo', '.k.']; r.part('sway_flame', 'head', (1, 13, 0)); r.part('flame2', 'sway_flame', (0, 0, 0), (0, 1.5708, 0))
    for p in ('sway_flame', 'flame2'): r.cube(p, 0, -.4, 0, 3, 5, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, FL, {'o': '#ff9a2a', 'y': '#fff2a0', 'k': '#2a1a10'}, 'oy').art('back', 0, 0, FL, {'o': '#ff9a2a', 'y': '#fff2a0', 'k': '#2a1a10'}, 'oy'))
    def shirt(s): s.base(D, 'cloth'); s.art('front', 1, 2, ['ppp.', 'pqp.', '.pp.'], {'p': '#7a5a3a', 'q': '#c9b07a'}); s.art('front', 0, 6, ['tttttt'], {'t': '#b79a63'}); s.art('back', 1, 1, ['r..r', '.rr.'], {'r': '#2e2b22'})
    r.cube('body', 0, 0, 0, 6, 8, 4, shirt); r.part('sway_front', 'body', (0, .5, 2.2), (-.35, 0, 0)); r.cube('sway_front', 0, -5, 0, 5, 5, 1, lambda s: s.base('#5b4a35', 'cloth').ragged(2)); r.part('sway_backk', 'body', (0, .5, -2.2), (-.3, 0, 0)); r.cube('sway_backk', 0, -5, 0, 6, 5, 1, lambda s: s.base(D, 'cloth').ragged(2))
    def sack(s):
        s.base('#9a7d52', 'cloth', shade=1.3); s.art('back', 1, 3, ['ppppp', 'pxppp', 'ppppx', 'pxppp', 'ppppp'], {'p': '#6f7f8c', 'x': '#c9b07a'}); s.art('right', 1, 5, ['.d.d', 'd.d.'], {'d': '#5c472b'}); s.art('left', 2, 2, ['rrr', 'rrr', 'rr.'], {'r': '#8a3a2c'})
    r.part('sway_sack', 'body', (0, 8, -2.4), (.1, 0, 0)); r.cube('sway_sack', 0, -7, -3.6, 9, 8, 7, sack); r.cube('sway_sack', 0, 1, -2.4, 5, 2, 4, lambda s: s.base('#8a6e46', 'cloth').art('front', 0, 1, ['ttttt'], {'t': '#c9b07a'}).band(1, 2, '#c9b07a', 'cloth')); r.cube('sway_sack', 1, 3, -2.4, 3, 2, 2, lambda s: s.base('#a88a5c', 'cloth').ragged(1))
    r.part('spoon', 'sway_sack', (-2.4, 2, -2), (-.5, 0, .4)); r.cube('spoon', 0, 0, 0, 1, 6, 1, lambda s: s.base('#7c5631', 'plank')); r.cube('spoon', 0, 6, 0, 3, 3, 1, lambda s: s.base('#8a6338', 'plank').art('front', 1, 1, ['k'], {'k': '#5b3f22'}))
    def arm(s): s.base(S, 'skin'); s.band(0, 4, D, 'cloth', None, ('bottom', 2))
    def hand(s): s.base('#8a8f70', 'skin')
    for e, n in ((-1, 'arm_r'), (1, 'arm_l')):
        k = 'fore' + n[3:]; r.limb(n, k, 0, -9, 0, 2, 10, 2, arm, 5); r.cube(k, 0, -7, .4, 3, 2, 3, hand); [r.cube(k, i * 1.1, -9, 1.4, 1, 2, 1, lambda s: s.base('#3a3128', 'bone')) for i in (-1, 0, 1)]
    for n in ('leg_r', 'leg_l'):
        k = 'shin' + n[3:]; r.limb(n, k, 0, -6.5, 0, 2, 7, 2, lambda s: s.base(S, 'skin').band(0, 3, '#5b4a35', 'cloth', None, ('bottom', 1)), 3); r.cube(k, 0, -3, 1.4, 3, 1, 5, hand)
    r.save()

keg(); zlyden()
