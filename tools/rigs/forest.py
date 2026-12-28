"""Ліс Чугайстра: гнилодерев і моховий павук."""
BARK, MOSS, ROT = '#5d4630', '#5f7a2e', '#c9b07a'
SPORE = {'a': '#9dff5c', 'b': '#5fd03a', 'c': '#2c6a22', 'k': '#120e0a', 'd': '#241a12', 'e': '#e6ffb0'}

def shroom(r, part, x, y, z, w, c='#c0392b'):
    r.cube(part, x, y, z, 1, 2, 1, lambda s: s.base('#d8cdb4', 'bone'))
    def cap(s): s.base(c, 'skin'); s.specks(max(2, w), '#f1e8dc', ('side', 'top')); s.bottom[..., :3] = (200, 180, 150)
    r.cube(part, x, y + 2, z, w, 2 if w > 3 else 1, w, cap)

def rotwood():
    r = Rig('rotwood'); r.part('root'); r.part('body', 'root', (0, 10, 0), (.16, 0, 0)); r.part('head', 'body', (0, 15, 2.4), (-.1, 0, 0)); r.part('arm_r', 'body', (-7.5, 13, .5)); r.part('arm_l', 'body', (7, 13, .5)); r.part('leg_r', 'root', (-3, 10, 0)); r.part('leg_l', 'root', (3, 10, 0))
    def trunk(s):
        s.base(BARK, 'bark', 'rings', 1.1, .75); s.patches(MOSS, 'moss', .3, ('side', 'top'), True)
        s.art('front', 2, 4, ['..dddd..', '.dkkkkd.', 'dkkcckkd', 'dkcbbckd', 'dkcabckd', 'dkkbakkd', '.dkcbkd.', '.dkkkkd.', '..dkkd..', '...dd...'], SPORE, 'abce')                          # дупло зі спорами
        s.art('front', 1, 4, ['..r....r..', '.r......r.', 'r........r', 'r........r', 'r........r', 'r........r', '.r......r.', '.r......r.', '..r....r..', '...r..r...'], {'r': '#9a7850'})
    r.cube('body', 0, 0, 0, 12, 16, 9, trunk)
    r.cube('body', 0, 11, -.3, 14, 5, 11, lambda s: s.base(MOSS, 'moss', shade=1.2).ragged(4).clear('bottom'), .1)                                                               # мохова накидка
    r.part('sway_vine', 'body', (0, 11, 5.3), (.05, 0, 0)); r.cube('sway_vine', 0, -9, 0, 12, 9, 1, lambda s: s.base('#4c6426', 'moss').clear('right', 'left', 'top', 'bottom').cut('front', ['.._.__.._._.', '.._.__.._._.', '_._.__.._.__', '_.____._.__'+'_', '_.____._.___', '_.____.____'+'_', '_.________._'[:12], '___________.', '____________']).cut('back', ['.._.__.._._.', '.._.__.._._.', '_._.__.._.__', '_.____._.___', '_.____._.___', '_.____._____', '____________', '____________', '____________']))
    def head(s):
        s.base(BARK, 'bark', 'rings', .9, .75); s.patches(MOSS, 'moss', .22, ('side', 'top'), True)
        s.art('front', 0, 2, ['.ll...ll.', 'ldd...ddl', 'dkkd.dkkd', 'dkakdkakd', '.dd.l.dd.', '...lkl...', '.kdkkkdk.', '..kkkkk..'], {**SPORE, 'l': '#8a6b48'}, 'a')
    r.cube('head', 0, 0, 0, 9, 9, 8, head)
    r.part('blink', 'head'); r.cube('blink', 0, 5, 3.58, 7, 2, 1, lambda s: s.base(BARK, 'bark').cut('front', ['..._...', '..._...']).clear('top', 'bottom', 'back'))
    r.part('jaw', 'head', (0, 1, 2)); r.cube('jaw', 0, -2, .4, 7, 2, 5, lambda s: s.base('#4c3826', 'bark').art('front', 0, 0, ['w.w.w.w'], {'w': '#c9b07a'}))
    r.cube('head', 0, 9, 0, 9, 3, 8, lambda s: s.base(BARK, 'bark').cut('front', ['_.__._.__', '..__..._.', '...._....']).cut('back', ['__.___._.', '_..._...'+'.', '.........']).cut('right', ['.__._.__', '..___.._', '........']).cut('left', ['_._.__._', '...__...', '........']).clear('top', 'bottom'))  # зламана крона
    AN = ['....#.........', '.#..#....#....', '.##.##..##....', '..#..#.##.....', '..##.###...#..', '...####...##..', '.....##..##...', '......####....', '.......##.....']
    for e in (-1, 1):
        p = 'antler%d' % e; r.part(p, 'head', (4 * e, 7, 0), (0, -.25 * e, 0))
        def ant(s, e=e):
            s.clear('side', 'top', 'bottom')
            for f, flip in (('front', e > 0), ('back', e < 0)):
                rows = [x[::-1] if flip else x for x in AN]; s.art(f, 0, 0, rows, {'#': '#6e5438'}); s.art(f, 0, 1, rows, {'#': '#4a3724'}); s.art(f, 0, 0, rows, {'#': '#7d6142'})
                for y, row in enumerate(rows):
                    for x, c in enumerate(row):
                        if c == '#' and (x * 7 + y * 5) % 6 == 0: s.art(f, x, y, ['m'], {'m': '#7f9c3e'})
        r.cube(p, 7 * e, 0, 0, 14, 9, 1, ant)
    def big(s):
        s.base(BARK, 'bark', 'rings', 1, .75); s.patches(MOSS, 'moss', .2, ('side', 'top'), True)
    r.cube('arm_r', -1, -8, 0, 6, 11, 6, big); r.part('fore_r', 'arm_r', (-1, -7.5, .2)); r.cube('fore_r', 0, -9.5, .2, 5, 10, 5, lambda s: s.base('#6b5238', 'bark', shade=1.2)); r.part('hand_r', 'fore_r', (0, -8, .2)); r.cube('hand_r', 0, -3.5, .2, 7, 4, 7, lambda s: s.base(BARK, 'bark', 'rings'))
    for i, (x, z) in enumerate(((-3.5, 3), (-1, 4), (1.5, 3), (1.5, -1))): r.cube('hand_r', x + 1, -7.5, z - .4, 2, 5, 2, lambda s: s.base('#7a6044', 'bark', shade=1.6))
    r.cube('arm_l', .5, -8, 0, 4, 10, 4, big); r.part('fore_l', 'arm_l', (.5, -7.5, .2)); r.cube('fore_l', 0, -6.5, .1, 3, 7, 3, lambda s: s.base('#6b5238', 'bark')); [r.cube('fore_l', i * 1.2, -9.5, .1 + (i & 1), 1, 3, 1, lambda s: s.base('#7a6044', 'bark')) for i in (-1, 0, 1)]
    shroom(r, 'arm_r', -2, 3, 1, 5); shroom(r, 'arm_r', .6, 3, -1.8, 3); shroom(r, 'body', 4, 16, -2, 4, '#b8862e'); shroom(r, 'head', 3, 8, 3, 3)
    def shelf(s): s.base('#c98d4a', 'skin'); s.band(1, 2, '#f0dcb4', 'bone', shade=.1)
    r.cube('body', 6.4, 5, 0, 3, 2, 5, shelf); r.cube('body', 6.2, 9, 1, 2, 2, 4, shelf); r.cube('body', -2, 4, -5, 5, 2, 2, shelf); r.cube('body', 2, 7, -5, 4, 2, 2, shelf)
    for e, n in ((-1, 'leg_r'), (1, 'leg_l')):
        k = 'shin' + n[3:]; r.limb(n, k, 0, -10, 0, 5, 10, 5, big, 5)
        for x, z, w, d in ((0, 3, 2, 3), (2.6 * e, 1, 2, 2), (-2 * e, 2.6, 1, 2), (1 * e, -3, 2, 2)): r.cube(k, x, -5, z, w, 2, d, lambda s: s.base('#6b5238', 'bark'))
    r.save()

def moss_spider():
    r = Rig('moss_spider'); FUR = '#3f3a2c'; r.part('root', None, (0, 9, 0)); r.part('head', 'root', (0, 0, 3)); r.part('abdomen', 'root', (0, 0, -3))
    r.cube('root', 0, -3, 0, 6, 6, 6, lambda s: s.base(FUR, 'fur'))
    def head(s):
        s.base(FUR, 'fur', shade=.7); s.patches(MOSS, 'moss', .25, ('top',))
        s.art('front', 0, 1, ['.r....r.', 'rh....hr', '..rr.rr.'[:8], '.rhr.rhr'[:8], '..d..d..', '.dkkkkd.'], {'r': '#9c1f16', 'h': '#ff5a3c', 'd': '#6b6248', 'k': '#120e0a'}, 'rh')
    r.cube('head', 0, -4, 4, 8, 8, 8, head)
    for e in (-1, 1): r.part('fang%d' % e, 'head', (2 * e, -3, 8), (.2, 0, .1 * e)); r.cube('fang%d' % e, 0, -4, 0, 2, 5, 2, lambda s: s.base('#5b4a34', 'leather').band(3, 5, '#d8cdb4', 'bone'))
    def ab(s): s.base(FUR, 'fur', shade=.9); s.art('back', 3, 3, ['.y..', 'yy.y', '.yy.'], {'y': '#8a7a3e'})
    r.cube('abdomen', 0, -4, -6, 10, 8, 12, ab)
    def shell(s): s.base(BARK, 'bark', 'rings', 1, .75); s.patches(MOSS, 'moss', .45, ('side', 'top'), True); s.ragged(1); s.clear('bottom')
    r.cube('abdomen', 0, 2, -6, 12, 4, 13, shell); r.cube('abdomen', 0, 6, -6, 8, 2, 9, lambda s: s.base(MOSS, 'moss').ragged(1))
    r.part('sway_moss', 'abdomen', (0, 3, -12.6), (-.15, 0, 0)); r.cube('sway_moss', 0, -7, 0, 10, 7, 1, lambda s: s.base('#4c6426', 'moss').ragged(5))
    shroom(r, 'abdomen', -2, 8, -4, 5); shroom(r, 'abdomen', 2.4, 8, -7, 3, '#b8862e'); shroom(r, 'abdomen', 3, 6, -2, 3)
    LEAF = ['..g...', '.gGg..', 'gGgGg.', '.gGgGg', '..gGg.', '...g..']
    r.part('sway_leaf', 'abdomen', (-3, 6, -9), (.5, .6, 0)); r.cube('sway_leaf', 0, 0, 0, 6, 6, 1, lambda s: s.clear('side', 'top', 'bottom').art('front', 0, 0, LEAF, {'g': '#6f9a35', 'G': '#91bd48'}).art('back', 0, 0, LEAF, {'g': '#5a7f2b', 'G': '#6f9a35'}))
    def leg(s):
        s.base('#4a4231', 'fur', shade=.4)
        for x in (3, 9): s.side[:, x:x + 2, :3] = (s.side[:, x:x + 2, :3] * .62).astype('uint8')
        s.art('front', 6, 0, ['m.m'], {'m': '#7f9c3e'})
    for e, q in ((-1, 'r'), (1, 'l')):
        for i in range(4):
            n = f'spider_{q}{i}'; r.part(n, 'root', (3 * e, 0, 2.6 - i * 1.8), (0, 0, 0)); r.cube(n, 4 * e, -1, 0, 9, 2, 2, leg, mirror=e < 0)
            k = f'tip_{q}{i}'; r.part(k, n, (8 * e, 0, 0)); r.cube(k, 4 * e, -1, 0, 9, 2, 2, leg, -.12, mirror=e < 0); r.cube(k, 9 * e, -1, 0, 2, 2, 2, lambda s: s.base('#d8cdb4', 'bone'), -.3)
    r.save()

rotwood(); moss_spider()
