#!/usr/bin/env python3
"""Власні текстури для моделей квестів: textures/block/pix/*.png, 16x16, усе намальоване кодом.

Назва — та сама, якою матеріал кличуть сцени (Pix.m). Новий матеріал — рядок у ALL, потім запустити цей файл.
Перевіряє, що кожна назва, яку вживають сцени, тут є.
"""
import os, re, sys, glob, random, colorsys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src/main/resources/assets/rasy/textures/block/pix')
SCENES = os.path.join(ROOT, 'src/main/java/ua/rasy/client/scene')

# назва: (візерунок, від темного до світлого)
ALL = {
    'cloth': ('weave', 'd4d4d4 e2e2e2 f0f0f0 fbfbfb'), 'skin': ('skin', 'cfcfcf e0e0e0 f0f0f0 ffffff'), 'fur': ('fur', 'b4b4b4 d0d0d0 e8e8e8 ffffff'), 'scale': ('scale', 'a8a8a8 cacaca e6e6e6 ffffff'), 'membrane': ('vein', 'b0b0b0 d2d2d2 ebebeb ffffff'),
    'oak_log': ('bark', '3d2a18 54391f 6d4c2a 866038'), 'oak_log_top': ('rings', '6d4c2a 93703f b48d54 c9a468'), 'oak_planks': ('plank', '6f4c28 8f6535 a97c45 c29758'), 'dark_oak_planks': ('plank', '20120a 33200f 472d17 5c3d22'), 'spruce_planks': ('plank', '3a2412 543619 6d4a26 836037'),
    'mangrove_planks': ('plank', '4a1b17 6a2a24 843a30 9d4e40'), 'moss_block': ('moss', '33471d 4a6428 638237 82a34b'), 'mushroom_stem': ('fibre', 'a89d88 c4baa4 d9d1bd ece6d6'), 'honeycomb_block': ('hex', '9c5a10 c97c1a e8a02e ffc75a'), 'honey_block_side': ('drip', 'b86a10 dd8e1c f5b038 ffd777'),
    'red_mushroom_block': ('spots', '7a1712 a3241b c4362a f0e6d8'), 'brown_mushroom_block': ('spots', '5a3f2a 755338 8d6847 b48a63'), 'hay_block_side': ('fibre', '8a6a14 b08a1e cfa82e ecca54'), 'dirt': ('earth', '4d3322 65452e 7c573a 946a48'),
    'gold_block': ('gild', '8f5c10 c98f1e f0bd38 fff0a0'), 'iron_block': ('plate', '6f737c 9298a2 b6bcc6 dfe4ea'), 'copper_block': ('plate', '7a3a24 a4543a c9735a e89c7c'), 'oxidized_copper': ('plate', '2c5e54 3f8172 57a58f 84ccb0'), 'raw_copper_block': ('ore', '6a3a26 95553a bd7650 e09b6c'), 'netherite_block': ('plate', '221d22 352e34 494047 645a60'), 'anvil': ('plate', '26262b 38383f 4c4c55 666672'), 'chain': ('plate', '2c3340 424c5e 5c687e 8290a8'), 'gilded_blackstone': ('nugget', '1c181f 2c262f 40373f f0bd38'),
    'stone_bricks': ('brick', '4c4e54 666a72 81868f a0a6ae'), 'cobblestone': ('cobble', '45474d 5f626a 7a7e87 999da6'), 'stone': ('rock', '5b5e65 70747c 858992 9a9ea6'), 'deepslate': ('rock', '2b2c33 3a3c44 4b4d57 5e606c'), 'deepslate_tiles': ('tile', '1e1f26 2d2f38 3c3e49 50535f'), 'cobbled_deepslate': ('cobble', '26272e 383a43 4a4d58 5f6370'), 'polished_andesite': ('tile', '64686d 7d8287 959a9e afb4b7'), 'smooth_stone': ('tile', '77797f 909299 a6a8af bbbdc3'), 'tuff': ('rock', '45483f 5a5d53 6e7166 85887b'),
    'polished_blackstone_bricks': ('brick', '17131b 28222d 3a323f 524857'), 'polished_blackstone': ('tile', '1d1821 2e2733 40374a 584d63'), 'blackstone': ('rock', '17141a 26212a 37303b 4a4250'), 'basalt': ('strata', '2a2a30 3e3e46 53535c 6b6b75'), 'basalt_side': ('strata', '2a2a30 3e3e46 53535c 6b6b75'), 'netherrack': ('ore', '3e1216 5c1d20 7c2b2b 9e403a'), 'nether_bricks': ('brick', '1c0a0e 2f1218 431b22 5a2830'), 'bricks': ('brick', '5a2a20 7c3d2e 9a5140 b86c58'), 'magma': ('lava', '2a0c08 5a1a0c e2580f ffc64a'), 'obsidian': ('glass', '0c0814 1a1129 2b1c44 5a3d8c'),
    'end_stone': ('rock', 'a39b74 c0b98e d8d2a8 ece8c6'), 'end_stone_bricks': ('brick', '8e8862 b0a97f cdc79c e4dfba'), 'purpur_block': ('tile', '6d4470 8d5f90 aa7dad c8a1ca'), 'amethyst_block': ('crystal', '4c2c7c 7448b0 a176dd dcc0ff'), 'calcite': ('rock', 'b4b6b4 cbcdca dfe0dd f1f2ef'), 'sandstone': ('strata', 'a8925c c6b27a dccb98 ece0b8'), 'red_sandstone': ('strata', '7c3a14 a35322 c06d34 d98b50'), 'prismarine_bricks': ('brick', '2f6a62 468a80 63aa9d 8accbc'), 'dark_prismarine': ('tile', '15362f 235046 326a5d 4a8a79'), 'lapis_block': ('ore', '0f2a72 1a43a6 2b62d4 5f92f5'), 'sculk': ('spots', '04161c 08242c 0d343f 1fb8b0'), 'coal_block': ('crystal', '0c0c10 17171d 25252d 3a3a45'),
    'packed_ice': ('glass', '6a94d6 8bb0ec a8c8fa dcecff'), 'blue_ice': ('glass', '2f66c4 4b86e2 6ea5f6 aed0ff'), 'snow': ('snow', 'cfdcec e0e9f4 eff5fb ffffff'), 'bone_block_side': ('fibre', '9d9270 bfb591 d9d1b1 efe9d2'),
    'white_wool': ('fur', 'bfbfc4 d5d5d9 e8e8eb fafafc'), 'light_gray_wool': ('fur', '74757c 8d8f96 a5a7ae bcbec4'), 'gray_wool': ('fur', '2c2f36 3e424a 51555f 686d78'), 'black_wool': ('fur', '0e0e13 1a1a21 282831 3a3a45'), 'red_wool': ('fur', '5a1014 80191e a4262a c43c3c'), 'orange_wool': ('fur', '8f4410 bb5e17 de7d26 f59c48'), 'yellow_wool': ('fur', '9c7610 c89b1c e9bf34 ffdd68'), 'green_wool': ('fur', '2a4314 3c5f1d 517c2a 6c9c3e'), 'blue_wool': ('fur', '161f66 222f8e 3345b2 5067d2'), 'light_blue_wool': ('fur', '2478a2 3a98c4 5ab6de 8ad4f2'), 'cyan_wool': ('fur', '0d5660 167580 2394a0 42b6c0'),
    'terracotta': ('clay', '6d3a28 8a4e38 a5644a bd7d60'), 'orange_terracotta': ('clay', '7a3c18 994f22 b66530 cf8048'), 'white_terracotta': ('clay', 'a48872 bfa38c d4bba6 e8d4c2'), 'brown_terracotta': ('clay', '34200f 4a2f1c 60402a 78543a'), 'blue_glazed_terracotta': ('tile', '1c2f86 2f4cb4 4c74da e8d8a0'), 'gray_concrete_powder': ('earth', '3a3e44 4d5258 60666d 757b82'),
    'barrel_side': ('hoop', '3f2814 5e3e20 7c5530 9e7044'), 'barrel_top': ('rings', '3f2814 5e3e20 7c5530 9e7044'), 'tnt_side': ('hoop', '7a1a12 a62a1c cc3e2a f0e4d0'), 'purple_stained_glass': ('glass', '4a1f72 6a35a0 8c55c8 c49cf0'), 'white_stained_glass': ('glass', 'bcc8d4 d2dde8 e6eff7 ffffff'),
}

def paint(name, kind, pal):
    r = random.Random(name)
    c = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in pal.split()]
    n = [[r.random() for _ in range(16)] for _ in range(16)]
    soft = [[(n[y][x] * 2 + n[(y + 1) % 16][x] + n[y][(x + 1) % 16] + n[y - 1][x] + n[y][x - 1]) / 6 for x in range(16)] for y in range(16)]
    im = Image.new('RGB', (16, 16)); px = im.load()
    cells = [(r.randrange(16), r.randrange(16)) for _ in range({'cobble': 9, 'crystal': 8, 'lava': 8, 'glass': 5, 'ore': 11, 'spots': 6, 'nugget': 4}.get(kind, 6))]
    def near(x, y):
        d = sorted((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2, i) for i, (a, b) in enumerate(cells))
        return d[0][0] ** .5, d[1][0] ** .5, d[0][1]
    def tone(v): return max(0, min(3, int(v)))
    for y in range(16):
        for x in range(16):
            s = soft[y][x]; v = 1.1 + s * 1.7
            if kind == 'plank':
                row, off = y // 4, [0, 7, 3, 11][y // 4]
                v = .9 + s * 1.5 + (.5 if y % 4 == 0 else 0) + (.35 if (x * 3 + y * 7 + row * 5) % 13 < 3 else 0)
                if y % 4 == 3: v = 0
                if (x + off) % 16 == 0: v = 0
                if (x + off) % 16 == 2 and y % 4 == 1: v = 0
            elif kind == 'bark':
                g = (x + (1 if (y // 5) % 2 and x % 5 == 2 else 0)) % 5
                v = 0 if g == 0 and n[y][x] < .85 else (3 if g == 2 and n[y][x] > .35 else 1 + s * 1.6)
                if (x, y) in ((6, 5), (7, 5), (6, 6), (7, 6)): v = 0
            elif kind == 'fibre': v = (0 if (x + (y // 6)) % 4 == 0 else 1.2 + n[y // 3][x] * 1.9)
            elif kind == 'rings':
                q = max(abs(x - 7.5), abs(y - 7.5)); v = 0 if q > 7 else [2.4, 1.2, 3, 1.6][int(q) % 4] + s * .6
            elif kind == 'plate':
                v = 1.5 + s * 1.1
                if x == 0 or y == 0: v = 3
                if x == 15 or y == 15: v = 0
                if (x in (2, 13)) and (y in (2, 13)): v = 3
                if (x in (3, 14)) and (y in (3, 14)): v = 0
                if (x + y * 2) % 17 == 0 and n[y][x] > .5: v = 1
                if abs(x + y - 13) == 0 and 4 < x < 9: v = 3
            elif kind == 'gild':
                v = 1.6 + s * .9
                if x in (0, 15) or y in (0, 15): v = 0
                elif x in (1, 14) or y in (1, 14): v = 3
                d = abs(x - 7.5) + abs(y - 7.5)
                if 3.5 < d < 5.5: v = 0 if x + y > 15 else 3
                if d < 1.5: v = 3
            elif kind == 'brick':
                row = y // 4; mortar = y % 4 == 3 or (x + (row % 2) * 4) % 8 == 7
                v = 0 if mortar else 1.1 + s + (.8 if y % 4 == 0 else 0) + ((row * 5 + ((x + (row % 2) * 4) // 8) * 3) % 4) * .22
            elif kind == 'tile':
                a, b = x % 8, y % 8; v = 0 if a == 7 or b == 7 else 3 if a == 0 or b == 0 else 1.2 + s + ((x // 8 + y // 8) % 2) * .5
            elif kind == 'cobble':
                a, b, i = near(x, y); v = 0 if b - a < .9 else 1 + (i % 3) * .6 + (1 if n[y][x] > .8 else 0) + (.6 if y < cells[i][1] else 0)
            elif kind == 'rock': v = .7 + s * 2.6 if n[y][x] < .9 else 3
            elif kind == 'strata': v = .6 + n[y // 2][0] * 1.7 + s * .8 + (.6 if n[y][x // 4] > .7 else 0)
            elif kind == 'earth': v = n[y][x] * 2.3 + s * 1.2
            elif kind == 'clay': v = 1.1 + s * 1.4 + (.5 if y % 7 == 2 else 0)
            elif kind == 'moss': v = n[y][x] * 1.7 + s * 2
            elif kind == 'snow': v = 2.2 + s * 1.2 - (1.4 if n[y][x] > .93 else 0)
            elif kind == 'ore':
                a, b, i = near(x, y); v = 3 if a < 1 else 2 if a < 2 else s * 2
            elif kind == 'nugget':
                a, b, i = near(x, y); v = 3 if a < 1.3 else .2 + s * 2
            elif kind == 'spots':
                a, b, i = near(x, y); v = 3 if a < 1.7 else .6 + s * 2
            elif kind == 'crystal':
                a, b, i = near(x, y); v = 3 if b - a < .7 else (i * 7 % 3) + s * .8
            elif kind == 'glass':
                v = 1.2 + s; q = (x + y) % 16
                if q in (4, 5, 9): v = 3 if q != 5 else 2.4
                if x in (0, 15) or y in (0, 15): v = 0
            elif kind == 'lava':
                a, b, i = near(x, y); g = b - a; v = 3 if g < .6 else 2 if g < 1.4 else s * 1.9
            elif kind == 'hex':
                q = (x + (y // 4 % 2) * 4) % 8; v = 0 if q == 0 or (y % 4 == 0 and q not in (3, 4, 5)) else 3 if q == 1 else 1.4 + s
            elif kind == 'drip': v = 3 if y < 3 + (x * 5 % 7) and y > 1 + (x * 5 % 7) else 2.2 if y < 3 + (x * 5 % 7) else .7 + s * 1.6
            elif kind == 'hoop': v = (3 if y in (2, 12) else 0) if y in (2, 3, 12, 13) else (0 if x % 4 == 3 else 1.1 + s * 1.5)
            elif kind == 'weave': v = 1.5 + s * 1.5 - (.5 if (x + y) % 2 else 0)
            elif kind == 'skin': v = 2 + s * 1.3
            elif kind == 'fur': v = 1 + n[y][(x + y // 5) % 16] * 1.4 + (1 if (x * 7 + y * 3) % 11 == 0 else 0) - (1 if (x * 5 + y * 2) % 9 == 0 else 0)
            elif kind == 'scale':
                q = (x + (y // 4 % 2) * 2) % 4; v = 0 if y % 4 == 3 and q in (0, 3) else 3 if y % 4 == 0 else 1.6 + s
            elif kind == 'vein': v = 0 if (x * 2 + y) % 13 == 0 or (x - y * 2) % 17 == 0 else 1.6 + s * 1.4
            q = c[tone(v)]; f = 1 + (n[y][x] - .5) * .05
            px[x, y] = tuple(max(0, min(255, int(k * f))) for k in q)
    return im

def used():
    t = open(os.path.join(SCENES, 'Pix.java'), encoding='utf8').read()
    short = dict(re.findall(r'Map\.entry\("(\w+)", "(\w+)"\)', t)); found = set(short.values())
    for f in glob.glob(SCENES + '/*.java'):
        for w in re.findall(r'"([a-z][a-z_]+)"', open(f, encoding='utf8').read()):
            if w in short: found.add(short[w])
            elif w in ALL: found.add(w)
            elif re.search(r'(_wool|_planks|_block|_bricks|stone|_terracotta|_ice|_glass|copper|basalt|_side|_top|_powder|magma|snow|tuff)$', w): found.add(w)
    return found

if __name__ == '__main__':
    missing = sorted(used() - set(ALL))
    if missing: sys.exit('немає текстури: ' + ', '.join(missing))
    os.makedirs(OUT, exist_ok=True)
    for k, (kind, pal) in ALL.items(): paint(k, kind, pal).save(os.path.join(OUT, k + '.png'))
    print(len(ALL), 'текстур')
