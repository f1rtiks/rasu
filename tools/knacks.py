"""Навички без закляття в колі Iron's Spells: значок 16×16 з піктограми дерева й назва. Запуск з кореня проєкту після kins.py."""
import json, math, os
from PIL import Image
R = 'src/main/resources/assets/rasy/'
KNACKS = {'upyr': {'bat': 'bat_form'}, 'molfar': {'weather': 'weather'}, 'vovkulaka': {'form': 'form', 'howl': 'howl'},
          'chuhaister': {'thump': 'thump'}, 'moroznyk': {'blizzard': 'blizzard'}, 'chort': {'deal': 'deal', 'gate': 'gate'}, 'avtomat': {'slot': 'slot', 'slot2': 'slot2', 'overload': 'overload'}, 'hremlin': {'bomb': 'bomb', 'mine': 'mine', 'jam': 'jam'},
          'domovyk': {'path': 'path', 'pantry': 'pantry'}, 'koval': {'sledge': 'sledge', 'vein': 'vein'}, 'parovyk': {'steam': 'steam', 'jet': 'jet', 'boiler': 'boiler', 'blast': 'blast'}, 'korsar': {'hook': 'hook', 'aboard': 'aboard'}, 'hryfon': {'flap': 'flap', 'tail': 'tail', 'flight': 'flight', 'scream': 'scream'},
          'hromovyk': {'friend': 'friend'}, 'levitan': {'hover': 'hover', 'shove': 'shove', 'own': 'own'},
          'selenit': {'form': 'form'}, 'porozhniak': {'jump': 'jump', 'ghost': 'ghost'}, 'magmar': {'volcano': 'volcano'}}
INDEX = {'upyr': 0, 'molfar': 2, 'vovkulaka': 3}
ORDER = {'chuhaister': 4, 'moroznyk': 5, 'chort': 6, 'avtomat': 7, 'hremlin': 8, 'domovyk': 9, 'koval': 10, 'parovyk': 11, 'korsar': 12, 'hryfon': 13, 'hromovyk': 14, 'levitan': 15, 'zorianyn': 16, 'selenit': 17, 'porozhniak': 18, 'magmar': 19}
races = json.load(open(R + 'ui/races.json', encoding='utf-8'))['races']
langs = {l: json.load(open(R + f'lang/{l}.json', encoding='utf-8')) for l in ('uk_ua', 'en_us')}
mix = lambda a, b, k: tuple(round(x + (y - x) * k) for x, y in zip(a, b))
DARK, WHITE = (9, 9, 15), (255, 255, 255)
os.makedirs(R + 'textures/gui/spell_icons', exist_ok=True)
for kin, skills in KNACKS.items():
    for skill, power in skills.items():
        race = next(r for r in races if any(n["id"] == skill for n in r["nodes"]) and (kin in INDEX or races.index(r) == ORDER.get(kin, races.index(r))))
        assert kin not in INDEX or race is races[INDEX[kin]], (kin, skill)
        h = race['c'].lstrip('#'); h = ''.join(q * 2 for q in h) if len(h) == 3 else h
        c = tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
        im = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16): im.putpixel((x, y), mix(mix(c, DARK, .72), c, max(0, .5 - math.hypot(x - 7.5, y - 7.5) * .055)) + (255,))
        rows = [s + s[::-1] if len(s) == 6 else s for s in next(n for n in race['nodes'] if n['id'] == skill)['i']]
        for dy, shade in ((3, True), (2, False)):
            for j, row in enumerate(rows):
                for i, ch in enumerate(row):
                    if ch == '.': continue
                    p = (i + 2, j + dy)
                    im.putpixel(p, (mix(im.getpixel(p)[:3], (0, 0, 0), .6) if shade else WHITE if ch == 'o' else mix(c, DARK, .8) if ch in 'xr' else mix(c, WHITE, .55)) + (255,))
        im.save(R + f'textures/gui/spell_icons/{kin}_{skill}.png')
        for l in langs.values(): l[f'spell.rasy.{kin}_{skill}'] = l[f'power.rasy.{kin}.{power}.name']
for l, o in langs.items(): open(R + f'lang/{l}.json', 'w', encoding='utf-8').write(json.dumps(o, ensure_ascii=False, indent=2))
