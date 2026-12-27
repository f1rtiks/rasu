"""Ресурси рас, описаних у tools/kins_data: сили, ступені, здобутки, книги, реліквії, тексти й дерево навичок.
Ступінь, кількість рівнів і закляття навички береться з класу раси, щоб не писати їх двічі. Запуск з кореня проєкту: python3 tools/kins.py"""
import glob, json, os, re, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from kins_data import common
from kins_data.icons import ICONS

RES = 'src/main/resources/'
RACES = []
for m in ('magic', 'craft', 'sky', 'space'):
    if os.path.exists(os.path.join(os.path.dirname(__file__), 'kins_data', m + '.py')): RACES += getattr(__import__('kins_data.' + m, fromlist=['RACES']), 'RACES')

def put(path, o, tight=False):
    os.makedirs(os.path.dirname(RES + path), exist_ok=True)
    with open(RES + path, 'w', encoding='utf-8') as f:
        json.dump(o, f, ensure_ascii=False, **(dict(separators=(',', ':')) if tight else dict(indent=2)))
        if not tight: f.write('\n')

def java(race):
    """Навички з класу: id → (ступінь, рівнів, закляття)."""
    src = open(glob.glob(f'src/main/java/ua/rasy/folk/*/{race["id"].capitalize()}.java')[0], encoding='utf-8').read()
    out = {}
    for kind, name, tier, rest in re.findall(r'= (spell|skill|action)\("([A-Z_0-9]+)", (\d), ("?\w+"?)\)', src):
        out[name.lower()] = (int(tier), 5, 'irons_spellbooks:' + rest.strip('"')) if kind == 'spell' else (int(tier), int(rest), '')
    return out

UI = 'assets/rasy/ui/races.json'
D = json.load(open(RES + UI, encoding='utf-8'))
text = {f'rasy.{k}': v for k, v in common.TEXT.items()}
ROMAN = ('I', 'II', 'III', 'IV', 'V')
red = Image.open(RES + 'assets/rasy/textures/item/blood_chronicle.png').convert('RGBA')

for r in RACES:
    id, j, m = r['id'], java(r), D['races'][r['index']]
    P = lambda n: f'data/rasy/origins/powers/{id}/{n}.json'
    assert [s['id'] for s in r['skills']] == list(j), (id, list(j))
    assert len(m['nodes']) == len(j), (id, len(m['nodes']), len(j))
    # ── сили ──
    def label(n, name, about, **o):
        put(P(n), {**(o or {'type': 'neoorigins:simple'}), 'name': f'power.rasy.{id}.{n}.name', 'description': f'power.rasy.{id}.{n}.description'})
        text[f'power.rasy.{id}.{n}.name'], text[f'power.rasy.{id}.{n}.description'] = name, about
    for s, n in zip(r['skills'], m['nodes']):
        tier, levels, spell = j[s['id']]
        assert len(s['lv']) == levels and bool(spell) == s['spell'] and n['t'] == tier, (id, s['id'], tier, n['t'], levels, spell)
        if s['icon']:
            act = {'type': 'rasy:cast', 'spell': spell} if spell else {'type': 'rasy:use', 'skill': s['id']}
            label(s['id'], s['n'], s['d'], type='neoorigins:active_ability', cooldown_ticks=10, cooldown_icon='minecraft:' + s['icon'], cooldown_countdown=False, entity_action=act)
        else: label(s['id'], s['n'], s['d'])
        n.update(id=s['id'], n=s['n'], b=s['b'], d=s['d'], lv=s['lv'], k=1 if s['icon'] else 0)
        if s['pic']: n['i'] = ICONS[s['pic']]
    was = {f'n{i}': s['id'] for i, s in enumerate(r['skills'])}
    for n in m['nodes']: n['upn'] = was.get(n['upn'], n['upn'])
    for n, (name, about) in r['flaws'].items(): label(n, name, about)
    for n, o in r.get('extra', {}).items(): label(n, r['name'], r['name'], **o)
    # ── ступені й здобутки ──
    for i in range(5):
        o = {'name': f'origin.rasy.{id}_{i+1}.name', 'description': f'origin.rasy.{id}_{i+1}.description', 'icon': f'rasy:chronicle_{id}', 'impact': ('low', 'low', 'medium', 'high', 'high')[i],
             'order': -10 + r['index'], 'powers': [f'rasy:{id}/{s["id"]}' for s in r['skills'] if j[s['id']][0] <= i + 1] + [f'rasy:{id}/{f}' for f in r['flaws']]}
        if i: o['unchoosable'] = True
        put(f'data/rasy/origins/origins/{id}_{i+1}.json', o)
        a = {'display': {'icon': {'id': f'rasy:chronicle_{id}'}, 'title': {'translate': f'advancement.rasy.{id}_{i+1}.title'}, 'description': {'translate': f'advancement.rasy.{id}_{i+1}.description'},
             'frame': 'challenge' if i == 4 else 'task', 'announce_to_chat': False}, 'criteria': {'evolved': {'trigger': 'minecraft:impossible'}}}
        if i: a['parent'] = f'rasy:{id}/tier_{i}'
        else: a['display']['background'] = 'minecraft:textures/block/stone.png'
        put(f'data/rasy/advancement/{id}/tier_{i+1}.json', a)
        text[f'origin.rasy.{id}_{i+1}.name'] = r['name'] + (' ' + ROMAN[i] if i else '')
        text[f'origin.rasy.{id}_{i+1}.description'] = r['ranks'][i - 1] if i else m['d']
        q = r['quests'][i]
        text[f'advancement.rasy.{id}_{i+1}.title'] = text[f'rasy.{id}.quest.{i+1}'] = q['n']
        text[f'advancement.rasy.{id}_{i+1}.description'] = f'Досягни {ROMAN[i]} ступеня {r["gen"]}' if i else f'Виконай перший квест {r["gen"]}'
        k = f'rasy.{id}.q{i+1}.'
        text[k + 'go'] = q['go']
        for n, s in enumerate(q['s']): text[f'{k}s{n}'] = s
        for n, s in enumerate(q['h']):
            if s: text[f'{k}h{n}'] = s
        for n, s in q['x'].items(): text[k + n] = s
    # ── решта текстів ──
    text.update({f'item.rasy.chronicle_{id}': r['book'], f'rasy.{id}.welcome': f'Твоя раса: {r["name"]}', f'rasy.{id}.welcome.text': r['welcome'], f'rasy.{id}.evolved': f'{r["name"]}: %s',
                 f'rasy.{id}.returned': r['returned'], f'rasy.{id}.first.reward': f'{r["book"]} тепер у тебе'})
    for n, s in r.get('text', {}).items(): text[f'rasy.{id}.{n}'] = s
    # ── дерево ──
    m['labels'] = []
    for k in ('t', 'p', 'm'):
        if k in r: m[k] = r[k]
    m['quests'] = [{k: q[k] for k in 'ndsr'} for q in r['quests']]
    # ── книга: та сама, що в Упиря, у барві раси ──
    c = tuple(int(m['c'][i:i + 2], 16) for i in (1, 3, 5))
    im = red.copy()
    for x in range(im.width):
        for y in range(im.height):
            R, G, B, A = im.getpixel((x, y))
            if A and R > G * 1.35 and R > B * 1.15: im.putpixel((x, y), tuple(min(255, int(v * R / 190 + G * .25)) for v in c) + (A,))
    im.save(RES + f'assets/rasy/textures/item/chronicle_{id}.png')
    put(f'assets/rasy/models/item/chronicle_{id}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'rasy:item/chronicle_{id}'}})

for n, (name, model) in common.RELICS.items():
    put(f'assets/rasy/models/item/relic_{n}.json', {'parent': model})
    text[f'item.rasy.relic_{n}'] = text[f'rasy.relic.{n}'] = name

put(UI, D, tight=True)
put('data/neoorigins/origins/origin_layers/origin.json', {'replace': True, 'origins': [f'rasy:{r}_{i}' for r in ['upyr', 'mavka'] + [r['id'] for r in RACES] for i in range(1, 6)]})

# ── юшки для Чорта ──
put('data/rasy/tags/item/soup.json', {'values': [f'minecraft:{i}' for i in 'mushroom_stew beetroot_soup rabbit_stew suspicious_stew'.split()]
    + [{'id': f'farmersdelight:{i}', 'required': False} for i in 'bone_broth beef_stew chicken_soup vegetable_soup fish_stew pumpkin_soup baked_cod_stew noodle_soup'.split()]})

# ── страви гостей Домовика: спершу звичайні, далі Farmer's Delight ──
for n, own, fd in (('bakery', 'bread', 'dumplings egg_sandwich chicken_sandwich bacon_sandwich hamburger mutton_wrap'), ('fish_dish', 'cooked_cod cooked_salmon', 'cooked_cod_slice cooked_salmon_slice grilled_salmon cod_roll salmon_roll'),
                   ('meat_dish', 'cooked_beef cooked_porkchop cooked_chicken cooked_mutton cooked_rabbit', 'beef_patty cooked_bacon smoked_ham roast_chicken steak_and_potatoes roasted_mutton_chops honey_glazed_ham barbecue_stick'),
                   ('sweet', 'cookie pumpkin_pie cake honey_bottle', 'apple_pie apple_pie_slice chocolate_pie chocolate_pie_slice sweet_berry_cheesecake sweet_berry_cheesecake_slice honey_cookie sweet_berry_cookie cake_slice pumpkin_pie_slice glow_berry_custard')):
    put(f'data/rasy/tags/item/{n}.json', {'values': [f'minecraft:{i}' for i in own.split()] + [{'id': f'farmersdelight:{i}', 'required': False} for i in fd.split()]})

# ── світи квестів ──
def world(name, biome, mountain, **o):
    put(f'data/rasy/dimension_type/{name}.json', {'ultrawarm': False, 'natural': False, 'coordinate_scale': 1.0, 'has_skylight': True, 'has_ceiling': False, 'ambient_light': 0.0, 'piglin_safe': True, 'bed_works': False,
        'respawn_anchor_works': False, 'has_raids': False, 'min_y': 0, 'infiniburn': '#minecraft:infiniburn_overworld', 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0, **o})
    put(f'data/rasy/dimension/{name}.json', {'type': f'rasy:{name}', 'generator': {'type': 'rasy:trials', 'biome_source': {'type': 'minecraft:fixed', 'biome': biome}, 'mountain': mountain}})
world('mountain', 'minecraft:windswept_hills', True, height=2032, logical_height=2032, fixed_time=5000, effects='minecraft:overworld')
world('void', 'minecraft:the_void', False, height=384, logical_height=384, fixed_time=18000, effects='minecraft:the_end', ambient_light=.3)

# ── мови: англійською ці тексти ще не перекладено, тож там теж українська ──
for lang in ('uk_ua', 'en_us'):
    L = json.load(open(RES + f'assets/rasy/lang/{lang}.json', encoding='utf-8'))
    L.update(text)
    put(f'assets/rasy/lang/{lang}.json', L)
print(len(RACES), 'рас,', len(text), 'текстів')
