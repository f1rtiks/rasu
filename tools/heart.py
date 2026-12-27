"""Серце перевтілення: робить з іконки 16×16 об'ємну модель і пише рецепти. Запуск з кореня проєкту."""
import itertools, json, os
from PIL import Image
R = 'src/main/resources/'
def w(p, o):
    os.makedirs(os.path.dirname(R + p), exist_ok=True)
    open(R + p, 'w', encoding='utf-8').write(json.dumps(o, ensure_ascii=False, indent=1) + '\n')

# ── модель: що далі піксель від краю, то товще серце; світле ядро найвище ──
im = Image.open(R + 'assets/rasy/textures/item/heart_of_rebirth.png').convert('RGBA')
solid = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
def edge(p):
    d = 1
    while all((p[0] + i, p[1] + j) in solid for i in range(-d, d + 1) for j in range(-d, d + 1) if abs(i) + abs(j) <= d): d += 1
    return d
CORE = {(x, y) for x, y in solid if im.getpixel((x, y))[:3] == (0xff, 0xf9, 0xc4)}
HALF = {1: 1.25, 2: 2, 3: 2.75}
half = {p: 3.75 if p in CORE else HALF[min(3, edge(p))] for p in solid}
elements = []
for z in sorted(set(half.values())):
    left = {p for p in solid if half[p] == z}
    while left:
        x, y = min(left, key=lambda p: (p[1], p[0])); x2 = x
        while (x2 + 1, y) in left: x2 += 1
        y2 = y
        while all((i, y2 + 1) in left for i in range(x, x2 + 1)): y2 += 1
        left -= {(i, j) for i in range(x, x2 + 1) for j in range(y, y2 + 1)}
        a, b, c, d = x, y, x2 + 1, y2 + 1
        hidden = lambda ps: all(half.get(p, 0) >= z for p in ps)
        f = {'south': [a, b, c, d], 'north': [c, b, a, d]}
        if not hidden([(i, y - 1) for i in range(a, c)]): f['up'] = [a, b, c, b + 1]
        if not hidden([(i, d) for i in range(a, c)]): f['down'] = [a, d - 1, c, d]
        if not hidden([(x - 1, j) for j in range(b, d)]): f['west'] = [a, b, a + 1, d]
        if not hidden([(c, j) for j in range(b, d)]): f['east'] = [c - 1, b, c, d]
        e = {'from': [a, 16 - d, 8 - z], 'to': [c, 16 - b, 8 + z], 'faces': {k: {'uv': v, 'texture': '#h'} for k, v in f.items()}}
        if (x, y) in CORE: e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
        elements.append(e)
hand = lambda r, t, s: {'rotation': r, 'translation': t, 'scale': [s] * 3}
w('assets/rasy/models/item/heart_of_rebirth.json', {
    'textures': {'h': 'rasy:item/heart_of_rebirth', 'particle': 'rasy:item/heart_of_rebirth'}, 'gui_light': 'front', 'elements': elements,
    'display': {'gui': hand([12, -24, 0], [0, 0, 0], 1), 'ground': hand([0, 0, 0], [0, 2, 0], .5), 'fixed': hand([0, 180, 0], [0, 0, 0], 1),
                'head': hand([0, 180, 0], [0, 13, 7], 1),
                'thirdperson_righthand': hand([75, 0, 0], [0, 3, 2], .5), 'thirdperson_lefthand': hand([75, 0, 0], [0, 3, 2], .5),
                'firstperson_righthand': hand([0, -12, 0], [-1.5, 3, 0], .36), 'firstperson_lefthand': hand([0, -12, 0], [-1.5, 3, 0], .36)}})
print('блоків у моделі:', len(elements))

# ── рецепти: ресурси модів, яких немає, замінює незеритовий блок ──
OPT = {'cataclysm': {'I': 'cataclysm:ignitium_ingot', 'C': 'cataclysm:cursium_ingot'},
       'twilightforest': {'F': 'twilightforest:fiery_ingot'}, 'create': {'P': 'create:precision_mechanism'}}
for have in itertools.product((True, False), repeat=3):
    key = {'N': 'minecraft:nether_star', 'S': 'irons_spellbooks:divine_soulshard', 'M': 'irons_spellbooks:mithril_ingot'}
    cond, name = [], 'heart_of_rebirth'
    for (mod, items), h in zip(OPT.items(), have):
        loaded = {'type': 'neoforge:mod_loaded', 'modid': mod}
        cond.append(loaded if h else {'type': 'neoforge:not', 'value': loaded})
        if not h: name += '_no_' + mod
        for k, i in items.items(): key[k] = i if h else 'minecraft:netherite_block'
    w(f'data/rasy/recipe/{name}.json', {'neoforge:conditions': cond, 'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['INC', 'FSF', 'MPM'], 'key': {k: {'item': v} for k, v in key.items()}, 'result': {'id': 'rasy:heart_of_rebirth', 'count': 1}})
# Дешева сфера NeoOrigins більше не крафтиться
w('data/neoorigins/recipe/orb_of_origin.json', {'neoforge:conditions': [{'type': 'neoforge:false'}], 'type': 'minecraft:crafting_shapeless',
    'ingredients': [{'item': 'minecraft:barrier'}], 'result': {'id': 'minecraft:barrier', 'count': 1}})
