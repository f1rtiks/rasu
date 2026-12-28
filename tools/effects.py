"""Значки ефектів 18×18: textures/mob_effect. Запуск з кореня проєкту."""
import os
from PIL import Image
OUT = 'src/main/resources/assets/rasy/textures/mob_effect/'
ART = {'loose_armor': ({'#': (122, 128, 144), 'o': (196, 204, 220), 'x': (40, 38, 52), 'g': (255, 204, 74), 'r': (184, 92, 40)}, """
..................
..xxxx......xxxx..
.x##oox....xo###x.
.x#ooo#x..x#oo##x.
.x#oo##xxxx#o###x.
.x#o###o#xg#####x.
..x####o#gx####x..
...x###o#xg###x...
...x###o#gx###x...
...x####xg.x##x...
...x###xg..x##x...
...x###o#x..x#x...
...x###o##x.xxx...
....x##o##x....r..
.....xx##x...rgr..
.......xx...rggr..
.............rr...
..................""")}
os.makedirs(OUT, exist_ok=True)
for name, (pal, art) in ART.items():
    im = Image.new('RGBA', (18, 18))
    for y, row in enumerate(art.strip('\n').split('\n')):
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), pal[c] + (255,))
    im.save(OUT + name + '.png')
