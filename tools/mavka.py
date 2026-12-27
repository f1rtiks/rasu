"""Ресурси Мавки: сила, ступені, здобутки, моделі, текстури й тексти дерева. Запуск з кореня проєкту: python3 tools/mavka.py"""
import json, os
from PIL import Image

RES = 'src/main/resources/'

def put(path, o):
    os.makedirs(os.path.dirname(RES + path), exist_ok=True)
    with open(RES + path, 'w', encoding='utf-8') as f:
        json.dump(o, f, ensure_ascii=False, indent=2)
        f.write('\n')

# ── сили NeoOrigins ───────────────────────────────────────────────────────
P = 'data/rasy/origins/powers/mavka/'
for name, spell, icon in (('root', 'root', 'hanging_roots'), ('blessing', 'blessing_of_life', 'glistering_melon_slice'), ('oakskin', 'oakskin', 'oak_wood')):
    put(P + name + '.json', {'type': 'neoorigins:active_ability', 'cooldown_ticks': 10, 'cooldown_icon': 'minecraft:' + icon, 'cooldown_countdown': False,
        'entity_action': {'type': 'rasy:cast', 'spell': 'irons_spellbooks:' + spell},
        'name': f'power.rasy.mavka.{name}.name', 'description': f'power.rasy.mavka.{name}.description'})
for name in 'green home peace crown aura fire fire_weak nether'.split():
    put(P + name + '.json', {'type': 'neoorigins:simple', 'name': f'power.rasy.mavka.{name}.name', 'description': f'power.rasy.mavka.{name}.description'})

new = [['root'], ['green', 'home'], ['blessing', 'peace'], ['oakskin', 'crown'], ['aura']]
have = []
for i in range(5):
    have += new[i]
    o = {'name': f'origin.rasy.mavka_{i+1}.name', 'description': f'origin.rasy.mavka_{i+1}.description', 'icon': 'rasy:forest_chronicle',
         'impact': ['low', 'low', 'medium', 'high', 'high'][i], 'order': -9,
         'powers': ['rasy:mavka/' + x for x in [have[0], 'fire_weak' if i == 4 else 'fire', 'nether'] + have[1:]]}
    if i: o['unchoosable'] = True
    put(f'data/rasy/origins/origins/mavka_{i+1}.json', o)
    a = {'display': {'icon': {'id': 'minecraft:' + ['oak_sapling', 'note_block', 'apple', 'oak_log', 'flowering_azalea'][i]},
         'title': {'translate': f'advancement.rasy.mavka_{i+1}.title'}, 'description': {'translate': f'advancement.rasy.mavka_{i+1}.description'},
         'frame': 'challenge' if i == 4 else 'task', 'announce_to_chat': False}, 'criteria': {'evolved': {'trigger': 'minecraft:impossible'}}}
    if i: a['parent'] = f'rasy:mavka/tier_{i}'
    else: a['display']['background'] = 'minecraft:textures/block/moss_block.png'
    put(f'data/rasy/advancement/mavka/tier_{i+1}.json', a)
put('data/neoorigins/origins/origin_layers/origin.json', {'replace': True, 'origins': [f'rasy:{r}_{i}' for r in ('upyr', 'mavka') for i in range(1, 6)]})

# ── шкода й ліс ───────────────────────────────────────────────────────────
put('data/rasy/damage_type/withering.json', {'message_id': 'rasy.withering', 'exhaustion': 0.0, 'scaling': 'never'})
T = 'data/minecraft/tags/damage_type/'
for f in sorted(os.listdir(RES + T)):
    v = json.load(open(RES + T + f))
    if 'rasy:withering' not in v['values']: v['values'].append('rasy:withering')
    put(T + f, v)
opt = lambda ns, names: [{'id': f'{ns}:{n}', 'required': False} for n in names.split()]
put('data/rasy/tags/worldgen/biome/forest.json', {'values': ['#minecraft:is_forest', '#minecraft:is_jungle', '#minecraft:is_taiga', 'minecraft:cherry_grove']
    + opt('terralith', 'alpine_grove amethyst_rainforest birch_taiga cloud_forest forested_highlands jungle_mountains lavender_forest moonlight_grove moonlight_valley orchid_swamp '
          'rocky_jungle sakura_grove sakura_valley siberian_grove siberian_taiga snowy_cherry_grove snowy_maple_forest tropical_jungle wintry_forest '
          'skylands_autumn skylands_spring skylands_summer skylands_winter temperate_highlands yosemite_lowlands')
    + opt('twilightforest', 'forest dense_forest firefly_forest clearing oak_savannah mushroom_forest dense_mushroom_forest enchanted_forest spooky_forest dark_forest dark_forest_center snowy_forest')})

# ── моделі ────────────────────────────────────────────────────────────────
for i in ('forest_chronicle', 'forest_seed'): put(f'assets/rasy/models/item/{i}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'rasy:item/{i}'}})
put('assets/rasy/blockstates/sprout.json', {'variants': {f'age={i}': {'model': f'rasy:block/sprout_{i}'} for i in range(4)}})
for i in range(4): put(f'assets/rasy/models/block/sprout_{i}.json', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': f'rasy:block/sprout_{i}'}})
put('assets/rasy/blockstates/burning_leaves.json', {'variants': {'': {'model': 'rasy:block/burning_leaves'}}})
sides = ('north', 'south', 'west', 'east')
put('assets/rasy/models/block/burning_leaves.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
    'textures': {'leaf': 'rasy:block/scorched_leaves', 'fire': 'minecraft:block/fire_0', 'particle': 'rasy:block/scorched_leaves'},
    'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {s: {'texture': '#leaf', 'uv': [0, 0, 16, 16]} for s in sides + ('up', 'down')}},
                 {'from': [-.3, 0, -.3], 'to': [16.3, 16, 16.3], 'shade': False, 'faces': {s: {'texture': '#fire', 'uv': [0, 0, 16, 16]} for s in sides}}]})

# ── текстури ──────────────────────────────────────────────────────────────
C = {'g': '#4fb35a', 'G': '#8fdc6a', 'd': '#2f7a3c', 'D': '#1c4a26', 'b': '#6b4526', 'B': '#4a2e18', 'o': '#a9763e', 'y': '#ffe08a', 'w': '#fff6d0', 'r': '#e07a2c', 'R': '#8a3416', 'k': '#2a1a12', 'f': '#ffb13d'}
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5)) + (255,)
def paint(path, rows):
    im = Image.new('RGBA', (16, 16))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c != '.': im.putpixel((x, y), rgb(C[c]))
    os.makedirs(os.path.dirname(RES + path), exist_ok=True)
    im.save(RES + path)
I, K = 'assets/rasy/textures/item/', 'assets/rasy/textures/block/'
paint(I + 'forest_seed.png', ['................', '.........GG.....', '.......GGgG.....', '......Ggggd.....', '......gdd.......', '.......d........', '.....kkdkk......', '....kobdobk.....',
    '...koyoooobk....', '...koyoooobk....', '...kooooobbk....', '...kooooobbk....', '....kooobbk.....', '.....kobbk......', '......kkk.......', '................'])
paint(K + 'sprout_0.png', ['.' * 16] * 10 + ['.....GG..GG.....', '.....gGd.gg.....', '......gddg......', '.......dd.......', '.......dd.......', '.......dD.......'])
paint(K + 'sprout_1.png', ['.' * 16] * 6 + ['.......GG.......', '......GgGg......', '...GG.ggdg......', '...gGG.dd..GG...', '....ggddd.GGg...', '......dddggg....', '.......ddd......', '.......bD.......', '.......bD.......', '.......bB.......'])
paint(K + 'sprout_2.png', ['.' * 16] * 2 + ['......GGG.......', '.....GggGG......', '..GG.gggdgG.....', '.GggG.gddg.GG...', '.gggdG.dd.GggG..', '..gddgddgGgggd..', '....ddgdddggd...', '..GG..bddd......', '.GggGdbD...GG...', '..gdddbDddGgg...', '......bB..gg....', '......bB........', '......bB........', '.....bbBB.......'])
paint(K + 'sprout_3.png', ['.....yGGG.......', '...GGgggGGG.....', '..GgggdgggGGG...', '.GgygggddgggGg..', '.ggggdgggdgygg..', 'GgdggGGgggddggG.', 'gggddggygGgggdg.', '.gdDgdddggGgyg..', '..ddgyggdddggd..', '...dDdbdDgddd...', '.....DbbDd......', '......bbB.......', '......bbB.......', '......boB.......', '.....bbbB.......', '....bbbBBB......'])
seed = 7
leaf = []
for y in range(16):
    row = ''
    for x in range(16):
        seed = seed * 1103515245 + 12345 & 0x7fffffff
        row += 'RrRkRfr.Rkrr'[(seed >> 16) % 12]
    leaf.append(row)
paint(K + 'scorched_leaves.png', leaf)
# літопис лісу: та сама книга, що й в Упиря, лише зелена, з листком замість краплі крові
im = Image.open(RES + I + 'blood_chronicle.png').convert('RGBA')
for x in range(im.width):
    for y in range(im.height):
        r, g, b, a = im.getpixel((x, y))
        if a and r > g * 1.35 and r > b * 1.15: im.putpixel((x, y), (int(g * .9 + r * .12), min(255, int(r * .78)), int(b * .7), a))
im.save(RES + I + 'forest_chronicle.png')

# ── дерево навичок і квести ───────────────────────────────────────────────
UI = RES + 'assets/rasy/ui/races.json'
D = json.load(open(UI, encoding='utf-8'))
spell = lambda what: ['Закляття 1 рівня'] + [f'Закляття {i} рівня, {what}' for i in range(2, 6)]
HOUSE = ['............', '.....##.....', '....####....', '...######...', '..########..', '.##########.', '..#oooooo#..', '..#oo##oo#..', '..#oo##oo#..', '..#oo##oo#..', '............', '............']
RING = ['............', '....####....', '..##....##..', '.#...##...#.', '.#..####..#.', '#..######..#', '#...####...#', '.#...oo...#.', '.#...oo...#.', '..##....##..', '....####....', '............']
NODES = [('root', 'Корені', 'Коріння виривається з землі й тримає ворога на місці. Витрачає ману.', spell('тримає довше'), None),
    ('green', 'Корені', 'Рослини поруч із тобою ростуть швидше.', ['Удвічі швидше за 4 блоки', 'Утричі швидше за 6 блоків', 'Учетверо швидше за 8 блоків'], None),
    ('home', 'Корені', 'У лісі рани гояться самі, якщо ти не гориш.', ['Пів серця за 5 секунд', 'Пів серця за 4 секунди', 'Пів серця за 3 секунди'], HOUSE),
    ('bless', 'Стовбур', 'Лікує союзника, на якого дивишся. Витрачає ману.', spell('лікує більше'), None),
    ('peace', 'Стовбур', 'Звірі й нейтральні істоти не нападають першими. На твій удар відповідають.', ['Ніхто з них не нападає'], None),
    ('oak', 'Віти', 'Шкіра вкривається корою й приймає удари. Витрачає ману.', spell('кора міцніша'), None),
    ('crown', 'Віти', 'Ліс ділиться з тобою силою. Після виходу з лісу тримається ще 10 секунд.', ['+3 серця в лісі', '+4 серця в лісі', '+5 сердець у лісі'], None),
    ('aura', 'Віти', 'За 16 блоків від тебе друзі лікуються, а вороги ледве йдуть.', ['Пів серця друзям за 4 секунди', 'Пів серця друзям за 3 секунди', 'За 2 секунди, вороги ще повільніші'], RING)]
m = D['races'][1]
for n, (id, branch, text, lv, icon) in zip(m['nodes'], NODES):
    n.update(id=id, b=branch, d=text, lv=lv)
    if icon: n['i'] = icon
m['labels'] = [['Корені', 160, 600], ['Стовбур', 832, 392], ['Віти', 450, 200]]
D['races'][0]['labels'] = [['Кров', 48, 392], ['Ніч', 336, 296], ['Плоть', 944, 624], ['Кажан', 616, 32]]
m['p'] = 'Сковує ворогів корінням|I;Рослини поруч ростуть швидше|II;Лікується в лісі|II;Мирні й нейтральні моби не нападають|III;Лікує союзників навколо|V'
q = lambda n, d, s, r: {'n': n, 'd': d, 's': s, 'r': r}
m['quests'] = [
    q('Украдена насінина', 'Лисиця поцупила насінину твого дерева. Відбери її, але не скривдь злодійку.',
      ['Зупини лисицю Корінням і тисни по ній ПКМ', 'Посади насінину на землі чи траві', 'Борони паросток від нечисті 3 хвилини'], 'Літопис лісу'),
    q('Зниклі вогники', 'Три духи дерев загубилися в різних лісах. Іди на їхню пісню. Кожен загадає загадку про дар, якого хоче.',
      ['Віддай дар першому духу', 'Віддай дар другому духу', 'Віддай дар третьому духу'], 'Ступінь II'),
    q('Проводи', 'Поранений олень-дух іде за тобою лише вночі. Світло його лякає, а хижаки чатують на дорозі.',
      ['Проведи оленя 1500 блоків до сяйливого ставка', 'Не тримай у руках смолоскипа', 'Борони його й лікуй яблуками чи ягодами'], 'Ступінь III'),
    q('Серце пущі', 'Священне дерево проросте біля тебе, і вогонь прийде по нього. Помічників не буде, а смерть провалює квест.',
      ['Не дай згоріти третині крони', 'Гаси гілки рукою або відром води', 'Протримайся 10 хвилин і здолай трьох ватажків'], 'Ступінь IV'),
    q('Чотири пори року', 'Кожна пора має свого володаря. Бий їх без помічників і без металевої броні, а тоді вирости Дерево світу.',
      ['Весна: здолай Нагу', 'Літо: здолай Умвуті', 'Осінь: здолай Ліча', 'Зима: здолай Фростмо'], 'Ступінь V')]
with open(UI, 'w', encoding='utf-8') as f: json.dump(D, f, ensure_ascii=False, separators=(',', ':'))
