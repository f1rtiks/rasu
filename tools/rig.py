#!/usr/bin/env python3
"""Моделі істот квестів у манері самого Майнкрафту: коробки в цілих пікселях і намальована для кожної шкіра.

Пише assets/rasy/rigs/<назва>.json (частини, суглоби, розгортка) і textures/entity/rig/<назва>.png, _glow.png.
Осі: y вгору, z уперед, нуль — підлога під істотою, одиниця — піксель. Істоти описані в tools/rigs/*.py, тут лише пензель.
"""
import colorsys, glob, json, math, os, random, runpy, sys
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src/main/resources/assets/rasy')
OUT = os.environ.get('RIG_OUT', RES)

# ── фарба ───────────────────────────────────────────────────────────────

def rgb(h): h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def ramp(mid, n=6, spread=.62, shift=.05):
    """Шість тонів навколо кольору: тіні холодніші й густіші, світло тепліше."""
    r, g, b = [v / 255 for v in rgb(mid)]
    h, l, s = colorsys.rgb_to_hls(r, g, b); out = []
    for i in range(n):
        k = (i - (n - 1) / 2) / ((n - 1) / 2)
        L = l * (1 + k * spread * (.8 if k < 0 else .52)); S = min(1, s * (1 + (-k) * .16))
        to = .68 if k < 0 else .12; d = ((to - h + .5) % 1) - .5
        out.append(tuple(int(v * 255) for v in colorsys.hls_to_rgb((h + d * abs(k) * shift * 2) % 1, min(.97, L), S)))
    return out

class Skin:
    """Шкіра однієї коробки: стрічка довкола (перед, +x, зад, -x) і дві кришки."""
    def __init__(s, w, h, d, seed):
        s.w, s.h, s.d = w, h, d; s.W = 2 * (w + d); s.r = np.random.RandomState(seed)
        s.side = np.zeros((h, s.W, 4), np.uint8); s.top = np.zeros((d, w, 4), np.uint8); s.bottom = np.zeros((d, w, 4), np.uint8)
        s.glow = {k: np.zeros(getattr(s, k).shape, np.uint8) for k in ('side', 'top', 'bottom')}
        s.at = {'front': 0, 'right': w, 'back': w + d, 'left': 2 * w + d}

    def face(s, f, glow=False):
        src = s.glow if glow else {'side': s.side, 'top': s.top, 'bottom': s.bottom}
        if f in ('top', 'bottom', 'side'): return src[f]
        return src['side'][:, s.at[f]:s.at[f] + (s.w if f in ('front', 'back') else s.d)]

    def noise(s, shape, sx, sy):
        h, w = shape; gx, gy = max(1, math.ceil(w / sx)), max(2, math.ceil(h / sy) + 1); g = s.r.rand(gy + 1, gx); out = np.zeros(shape)
        for y in range(h):
            for x in range(w):
                fx, fy = x / w * gx, y / sy; ix, iy = int(fx), int(fy); a, b = fx - ix, fy - iy; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b)
                out[y, x] = (g[iy, ix] * (1 - a) + g[iy, (ix + 1) % gx] * a) * (1 - b) + (g[iy + 1, ix] * (1 - a) + g[iy + 1, (ix + 1) % gx] * a) * b
        return out

    def tones(s, shape, kind, top=False):
        h, w = shape; n = s.r.rand(h, w); f = s.noise
        if kind == 'skin': t = 2.5 + (f(shape, 3, 3) - .5) * 2.2 + (n - .5) * .7
        elif kind == 'cloth': t = 2.6 + (f(shape, 1.6, 7) - .5) * 3 + (f(shape, 4, 4) - .5) * 1.4 + (n - .5) * .5
        elif kind == 'leather': t = 2.5 + (f(shape, 3, 2) - .5) * 2.6 + (n - .5) * 1
        elif kind == 'fur': t = 2.5 + (f(shape, 1, 3) - .5) * 4.2 + (n - .5) * .8
        elif kind == 'bark':
            t = 2.5 + (f(shape, 1.1, 8) - .5) * 5 + (n - .5) * .7
            for i in range(max(1, w * h // 70)):
                x, y = s.r.randint(w), s.r.randint(h)
                for dx, dy, v in ((0, 0, 0), (1, 0, .4), (0, 1, .4), (1, 1, 1), (0, -1, 3.6), (1, -1, 3.6), (-1, 0, 3.4), (-1, 1, 3.2)):
                    if 0 <= y + dy < h: t[y + dy, (x + dx) % w] = v
        elif kind == 'metal': t = 2.4 + (f(shape, 5, 5) - .5) * 2 + (n - .5) * .6; t[0] += 1.2; t[-1] -= 1.3
        elif kind == 'plank':
            t = 2.6 + (f(shape, 1.2, 9) - .5) * 2.6 + (n - .5) * .5
            for x in range(0, w, 4): t[:, x] -= 1.7; t[:, (x + 1) % w] += .7
        elif kind == 'moss': t = 2.6 + (f(shape, 2, 2) - .5) * 3 + (n - .5) * 2
        elif kind == 'bone': t = 3 + (f(shape, 1.4, 5) - .5) * 2.6 + (n - .5) * .7
        elif kind == 'rings':
            t = np.zeros(shape)
            for y in range(h):
                for x in range(w): q = max(abs(x - (w - 1) / 2), abs(y - (h - 1) / 2)); t[y, x] = 1 if q > max(w, h) / 2 - 1.2 else 2.4 + (int(q) % 2) * 1.5 + (n[y, x] - .5)
        else: t = np.full(shape, 2.5) + (n - .5) * .4
        return t

    @staticmethod
    def put(a, t, r, mask=None):
        i = np.clip(np.floor(t + .5), 0, len(r) - 1).astype(int); c = np.array([(*v, 255) for v in r], np.uint8)[i]
        if mask is None: a[...] = c
        else: a[mask] = c[mask]

    def base(s, color, kind='cloth', cap=None, shade=1.0, spread=.62):
        """Заливає всю коробку; cap — інший візерунок кришок."""
        r = color if isinstance(color, list) else ramp(color, spread=spread); s.r0 = r
        t = s.tones(s.side.shape[:2], kind); H = s.h
        for y in range(H): t[y] += shade * (.55 - 1.2 * (y / max(1, H - 1)) ** 1.5)
        # грані: перша колонка кожної сторони світліша, остання темніша, як тінь у ванільних шкурах
        for f in ('front', 'right', 'back', 'left'):
            x = s.at[f]; n = s.w if f in ('front', 'back') else s.d
            if n > 2: t[:, x + n - 1] -= .55 * shade; t[:, x] -= .3 * shade
            if f == 'back': t[:, x:x + n] -= .35 * shade
        s.put(s.side, t, r); s.put(s.top, s.tones(s.top.shape[:2], cap or kind) + .7 * shade, r); s.put(s.bottom, s.tones(s.bottom.shape[:2], cap or kind) - 1.4 * shade, r)
        return s

    def band(s, y0, y1, color, kind='cloth', faces=None, wave=None, shade=.6):
        """Смуга стрічки від рядка y0 до y1 (не включно); wave — нерівний низ чи верх: ('top'|'bottom', розмах)."""
        r = color if isinstance(color, list) else ramp(color); t = s.tones(s.side.shape[:2], kind); m = np.zeros(s.side.shape[:2], bool); m[max(0, y0):y1] = True
        for y in range(max(0, y0), min(s.h, y1)): t[y] += shade * (.6 - 1.2 * (y - y0) / max(1, y1 - y0 - 1))
        if wave:
            f = s.noise((1, s.W), 1.6, 1)[0]
            for x in range(s.W):
                k = int(f[x] * (wave[1] + 1))
                if wave[0] == 'bottom': m[max(0, y1 - k):y1, x] = False
                else: m[y0:y0 + k, x] = False
        if faces:
            k = np.zeros(s.W, bool)
            for f in faces: k[s.at[f]:s.at[f] + (s.w if f in ('front', 'back') else s.d)] = True
            m &= k[None]
        s.put(s.side, t, r, m)
        for x in range(s.W):                                   # тінь під смугою
            ys = np.where(m[:, x])[0]
            if len(ys) and ys[-1] + 1 < s.h and s.side[ys[-1] + 1, x, 3]: s.side[ys[-1] + 1, x, :3] = (s.side[ys[-1] + 1, x, :3] * .74).astype(np.uint8)
        return s

    def art(s, f, x, y, rows, pal, glow=''):
        """Малюнок рядками: крапка — нічого, решта — колір із pal; літери glow ще й світяться."""
        a = s.face(f); g = s.face(f, True)
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in '. ' or not (0 <= y + j < a.shape[0] and 0 <= x + i < a.shape[1]): continue
                if ch == '_': a[y + j, x + i] = 0; continue
                c = (*rgb(pal[ch]), 255); a[y + j, x + i] = c
                if ch in glow: g[y + j, x + i] = c
        return s

    def cut(s, f, rows):
        a = s.face(f)
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == '_' and j < a.shape[0] and i < a.shape[1]: a[j, i] = 0
        return s

    def ragged(s, n, end='bottom', keep=0):
        """Рваний край по всій стрічці."""
        f = s.noise((1, s.W), 1.3, 1)[0]
        for x in range(s.W):
            k = min(s.h - keep, int(f[x] * (n + 1)))
            if k: s.side[(s.h - k if end == 'bottom' else 0):(s.h if end == 'bottom' else k), x] = 0
        return s

    def specks(s, n, color, kind=('side',), size=1):
        for f in kind:
            a = s.face(f)
            for _ in range(n):
                y, x = s.r.randint(a.shape[0]), s.r.randint(a.shape[1])
                for i in range(size):
                    if a[y, min(x + i, a.shape[1] - 1), 3]: a[y, min(x + i, a.shape[1] - 1), :3] = rgb(color)
        return s

    def patches(s, color, kind, share, faces=('side', 'top'), hang=False):
        """Плями іншого матеріалу; hang — густіші згори."""
        r = color if isinstance(color, list) else ramp(color)
        for f in faces:
            a = s.face(f); sh = a.shape[:2]; k = s.noise(sh, 2.4, 2.4)
            if hang and f == 'side': k = k + (.5 - np.arange(sh[0])[:, None] / sh[0]) * .9
            m = (k > np.quantile(k, 1 - share)) & (a[..., 3] > 0); s.put(a, s.tones(sh, kind) + .4, r, m)
            for y in range(sh[0] - 1):
                for x in range(sh[1]):
                    if m[y, x] and not m[y + 1, x] and a[y + 1, x, 3]: a[y + 1, x, :3] = (a[y + 1, x, :3] * .66).astype(np.uint8)
        return s

    def clear(s, *faces):
        for f in faces: s.face(f)[...] = 0
        return s

class Rig:
    def __init__(s, name, size=128): s.name, s.size, s.parts, s.seed = name, size, [], sum(map(ord, name)) * 131; s.quads = []

    def part(s, name, parent=None, at=(0, 0, 0), rot=(0, 0, 0)): s.parts.append({'name': name, 'parent': parent, 'at': list(at), 'rot': list(rot), 'cubes': []}); return name

    def cube(s, part, x, y, z, w, h, d, paint, grow=0.0, seed=None, mirror=False):
        """Коробка відносно суглоба частини: x, z — середина, y — низ. paint(skin) її малює."""
        s.seed += 1; sk = Skin(w, h, d, (seed if seed is not None else s.seed) % (2 ** 31)); paint(sk)
        if mirror:
            f = {k: sk.face(k)[:, ::-1].copy() for k in ('front', 'back', 'right', 'left')}; g = {k: sk.face(k, True)[:, ::-1].copy() for k in f}
            for k, o in (('front', 'front'), ('back', 'back'), ('right', 'left'), ('left', 'right')): sk.face(k)[...] = f[o]; sk.face(k, True)[...] = g[o]
            sk.top = sk.top[:, ::-1].copy(); sk.bottom = sk.bottom[:, ::-1].copy()
        s.quads.append((part, (x - w / 2, y, z - d / 2, w, h, d), grow, sk)); return sk

    def limb(s, part, child, x, y, z, w, h, d, paint, low, grow=0.0, mirror=False):
        """Рука чи нога із суглобом: малюється цілою, а тоді ділиться; нижні low пікселів ідуть у частину child."""
        sk = s.cube(part, x, y, z, w, h, d, paint, grow, None, mirror); s.quads.pop(); up = h - low
        a, b = Skin(w, up, d, 1), Skin(w, low + 1, d, 2)                         # нижня заходить на піксель угору, щоб у згині не було щілини
        a.side, b.side = sk.side[:up].copy(), sk.side[up - 1:].copy(); a.glow['side'], b.glow['side'] = sk.glow['side'][:up].copy(), sk.glow['side'][up - 1:].copy()
        a.top, b.bottom = sk.top, sk.bottom; a.bottom, b.top = sk.top.copy(), sk.top.copy()
        for c, row in ((a.bottom, up - 1), (b.top, up)): c[..., :3] = (sk.side[min(row, h - 1), :, :3].mean(0) * .8).astype(np.uint8); c[..., 3] = 255
        s.part(child, part, (x, y + low, z)); s.quads.append((part, (x - w / 2, y + low, z - d / 2, w, up, d), grow, a)); s.quads.append((child, (-w / 2, -low, -d / 2, w, low + 1, d), grow - .03, b))

    def sprite(s, part, rows, pal, at=(0, 0, 0), turn=(0, 0, 0), glow='', k=1.0, name=None):
        """Річ у руці: малюнок, витягнутий на піксель, як предмети гри. Стоїть у площині zy: рядок угору, колонка вперед."""
        n = name or f'item{len(s.parts)}'; s.part(n, part, at, turn); s.parts[-1]['scale'] = k
        s.quads.append((n, None, 0, (rows, pal, glow))); return n

    def save(s):
        img = np.zeros((s.size, s.size, 4), np.uint8); gl = img.copy(); boxes = []
        for i, q in enumerate(s.quads):
            if q[1] is None: boxes.append((len(q[3][0]) + 1, max(map(len, q[3][0])) + 1, i))
            else: boxes.append((q[3].d + q[3].h, q[3].W, i))
        x = y = row = 0; by = {p['name']: p for p in s.parts}
        for h, w, i in sorted(boxes, key=lambda b: (-b[0], -b[1])):
            if x + w > s.size: x, y, row = 0, y + row, 0
            assert y + h <= s.size, (s.name, 'шкіра не вмістилася')
            part, box, grow, sk = s.quads[i]
            if box is None:
                rows, pal, glow = sk
                for j, r in enumerate(rows):
                    k = 0
                    while k < len(r):
                        if r[k] == '.': k += 1; continue
                        e = k
                        while e < len(r) and r[e] != '.':
                            c = (*rgb(pal[r[e]]), 255); img[y + j, x + e] = c
                            if r[e] in glow: gl[y + j, x + e] = c
                            e += 1
                        H = len(rows); u0, u1, v0 = x + k, x + e, y + j
                        by[part]['cubes'].append({'o': [-.5, H - 1 - j, k], 's': [1, 1, e - k], 'g': 0, 'uv': {'right': [u1, v0, u0, v0 + 1], 'left': [u0, v0, u1, v0 + 1], 'front': [u1 - 1, v0, u1, v0 + 1], 'back': [u0, v0, u0 + 1, v0 + 1],
                                                  'top': [u0, v0, u1, v0 + 1, 1], 'bottom': [u0, v0, u1, v0 + 1, 1]}})
                        k = e
            else:
                d, W = sk.d, sk.w; img[y:y + d, x + d:x + d + W] = sk.top; img[y:y + d, x + d + W:x + d + 2 * W] = sk.bottom; img[y + d:y + d + sk.h, x:x + sk.W] = sk.side
                gl[y + d:y + d + sk.h, x:x + sk.W] = sk.glow['side']; gl[y:y + d, x + d:x + d + W] = sk.glow['top']
                uv = {f: [x + sk.at[f], y + d, x + sk.at[f] + (W if f in ('front', 'back') else d), y + d + sk.h] for f in sk.at}
                uv['top'] = [x + d, y, x + d + W, y + d]; uv['bottom'] = [x + d + W, y, x + d + 2 * W, y + d]
                for f in list(uv):
                    if not sk.face(f)[..., 3].any(): del uv[f]
                by[part]['cubes'].append({'o': [round(v, 3) for v in box[:3]], 's': list(box[3:]), 'g': grow, 'uv': uv})
            x += w; row = max(row, h)
        os.makedirs(OUT + '/rigs', exist_ok=True); os.makedirs(OUT + '/textures/entity/rig', exist_ok=True)
        json.dump({'size': s.size, 'glow': bool(gl[..., 3].any()), 'parts': s.parts}, open(f'{OUT}/rigs/{s.name}.json', 'w'), separators=(',', ':'))
        Image.fromarray(img).save(f'{OUT}/textures/entity/rig/{s.name}.png')
        if gl[..., 3].any(): Image.fromarray(gl).save(f'{OUT}/textures/entity/rig/{s.name}_glow.png')
        print(s.name, sum(len(p['cubes']) for p in s.parts), 'коробок')

if __name__ == '__main__':
    for f in sorted(glob.glob(os.path.join(ROOT, 'tools/rigs/*.py'))):
        if len(sys.argv) < 2 or any(a in f for a in sys.argv[1:]): runpy.run_path(f, {'Rig': Rig, 'Skin': Skin, 'ramp': ramp, 'rgb': rgb})
