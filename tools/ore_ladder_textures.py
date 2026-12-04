#!/usr/bin/env python3
# The ore ladder's rung item textures (called by tools/ore_ladder_gen.py; docs/TEXTURE_STYLE.md, "Ore processing ladder").
# Natural materials, in the vanilla item language: Cody's own textures (tools/ore_ladder_refs/), only recoloured.
# - Concentrate, Clump and Grit: his crystal cluster, three clumps and three grit heaps (the clumps and grits handed out
#   in turn), in the colours of the dust the ore ends up as (DUSTS; in_dust), so the rungs read as one material with
#   the dust. Diamond, Emerald and Lapis have no dust, so theirs is their raw palette (ORE in PALETTES) muted.
# - Amalgam: the mod's two original amalgams, in turn, with their metal specks grown into 2x2 highlights in the ore's
#   refined tones (PURE in PALETTES).
import os
import colorsys
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ITEMS = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/item')
REFS = os.path.join(ROOT, 'tools/ore_ladder_refs')

# name: (ORE, PURE, ACCENT), dark to light. Each sampled from the textures named.
PALETTES = {
    # Raw Iron / Iron Ingot
    'iron': ('3b3429 574d39 887455 af8e77 d8af93 e9c8b1 fedec8', '353535 585858 727272 828282 a8a8a8 d8d8d8 ffffff', ''),
    # Raw Copper (its orange) / Copper Ingot; Raw Copper's patina
    'copper': ('6d3421 883f26 a54926 c95e35 e97a52 fc9982 fec3b6', '6d3421 8a4129 9c4529 c15a36 e77c56 fc9982 fbc3b6',
               '2a5447 3a7463 4d8d79 84e2c5'),
    # Raw Gold / Gold Ingot
    'gold': ('6d4718 b26411 e29104 f7c431 faea2e fff79d', '752802 b26411 dc9613 e9b115 fad64a fdf55f fffde0', ''),
    # Raw Silver / Silver Ingot
    'silver': ('3f4954 576473 5c6a7a 7a899a a6b6c6 afbece f2f6f9', '343c45 4b5663 5e6c7c 7b8a9b 98a8ba cad8e6 ffffff', ''),
    # Raw Nickel / Nickel Ingot
    'nickel': ('484023 5c522d 625830 887c4c b8ab74 c8bc85 e9dfb2', '3e371e 584e2b 6e6236 8e8250 afa26a ddd29c fff9dc', ''),
    # Raw Wolframite / Tungsten Ingot
    'tungsten': ('1a130e 261c15 36271e 433228 594638 9b8b7b', '1a1d20 2e3338 41474e 545b63 7c848d b4bbc2 dde2e7', ''),
    # Bismuth Ingot (the raw ore's rainbow as the accent)
    'bismuth': ('3e343f 584b5a 6e5e70 8b7b8b a898a6 d6c8d4 fff4fa', '3e343f 584b5a 6e5e70 8b7b8b a898a6 d6c8d4 fff4fa',
                '3950b5 c657b0 f2cf4c'),
    # Raw Galena / Lead Ingot
    'lead': ('1c2028 282e37 343b46 454d5b 6e7889 788394 c8d1de', '15181d 2e3440 4c5462 5e6776 717a8a a2aab8 d0d6de', ''),
    # Raw Uraninite: its pitch black, and its yellow-green as the accent and the refined colour
    'uraninite': ('060705 0e120c 171e13 202c1a 2f3c26 506440', '202c1a 453e05 605707 867c0c a49c11 c9c626 f6faa6',
                  '867c0c c9c626 f6faa6'),
    # Raw Arcite / Arcite Crystal
    'arcite': ('0f3c4c 145268 16566e 1d748d 379db6 42a5bc a5c6cc', '175a72 1b6d86 1f7c96 319ab3 43a6bd 70bccc bacacc', ''),
    # Netherite Scrap
    'ancient_debris': ('24110b 411e15 4a281d 5d342c 654740 7e6059 95867e', '24110b 411e15 5d342c 654740 7e6059 95867e b8aaa2', ''),
    # Raw Fluorite (its purple, its green as the accent) / Fluorite Crystal
    'fluorite': ('331751 401d65 52277f 5d2f8e 8045bb a26dd9 eddbfe', '4d2478 613193 723ca9 945acf a36eda c59def f0e0ff',
                 '22723e 3ead61 5dc57c'),
    # Iolite Crystal
    'iolite': ('1e0e3e 2e1660 3c298a 4a3cb4 636cd0 7c9cec e2f2ff', '1e0e3e 2e1660 3c298a 4a3cb4 636cd0 7c9cec e2f2ff', ''),
    # Quartz
    'nether_quartz': ('6f5d5a 897b73 b3a091 d4caba e5dfd6 f7f5f2', '6f5d5a 897b73 b3a091 d4caba e5dfd6 f7f5f2 ffffff', ''),
    # Diamond
    'diamond': ('145e53 11727a 1aaaa7 20c5b5 4aedd9 a1fbe8', '145e53 11727a 1aaaa7 20c5b5 4aedd9 a1fbe8 ffffff', ''),
    # Emerald
    'emerald': ('002d00 005300 007b18 00aa2c 17dd62 41f384', '002d00 005300 007b18 00aa2c 17dd62 82f6ad dbffeb', ''),
    # Lapis Lazuli
    'lapis': ('052463 12408b 1c53a8 345ec3 5a82e2 7497ea', '052463 12408b 1c53a8 345ec3 5a82e2 7497ea 9db6f2', ''),
    # Redstone Dust
    'redstone': ('2d0000 410500 5c0700 720000 aa0f01 ff0000', '2d0000 410500 5c0700 720000 aa0f01 ff0000 ff5a4a', ''),
    # Coal
    'coal': ('101015 1c1c1e 252525 2e2e2e 363636 393e46 4a4f57', '101015 1f1721 252525 2e2e2e 363636 393e46 5a5f68', ''),
    # Rock Salt / Salt
    'salt': ('523d40 715458 937275 b89497 cbaaab dfc4c3 fff7f4', '6e7278 9ea2a9 b2b6bc c9cdd3 e0e4e9 f4f6f7 ffffff', ''),
    # Raw Spodumene
    'spodumene': ('2a3c31 354e3e 466451 52735f 7da78f 97bda5 eafcf0', '2a3c31 354e3e 466451 52735f 7da78f 97bda5 eafcf0', ''),
    # Sulfur Dust
    'sulfur': ('4f4418 81702b 907e31 9e8b38 b3a042 ddcc67 e4da96', '4f4418 81702b 9e8b38 b3a042 ddcc67 e4da96 fff6c8', ''),
}
# Mercury's tones (the Mercury fluid), for the Amalgam.
MERCURY = '23262c 3a3f48 545a64 707782 939aa4 bcc2ca f4f7fa'
LUMPS = ['lump1', 'lump7', 'lump3', 'lump9', 'lump2', 'lump11', 'lump6', 'lump4', 'lump10', 'lump8']


def colours(text):
    return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in text.split()]


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def neighbours(x, y):
    return ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))


def solid(img):
    return {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3] > 0}


def inner(cells, x, y):
    return all(n in cells for n in neighbours(x, y))


def recolour(ref, palette, top=None):
    # The reference's tones ranked by brightness, spread over the palette (tone 2 to `top`), and its outline redrawn in
    # the palette's two darkest tones: 1 along the top and left, 0 along the bottom and right.
    tones = sorted({ref.getpixel((x, y))[:3] for y in range(16) for x in range(16) if ref.getpixel((x, y))[3] > 0}, key=lum)
    last = (len(palette) - 1) if top is None else top
    cells = solid(ref)
    img = Image.new('RGBA', (16, 16))
    for x, y in cells:
        r = tones.index(ref.getpixel((x, y))[:3]) / max(1, len(tones) - 1)
        img.putpixel((x, y), palette[2 + round(r * (last - 2))] + (255,))
    for x, y in cells:
        if (x + 1, y) not in cells or (x, y + 1) not in cells:
            img.putpixel((x, y), palette[0] + (255,))
        elif (x - 1, y) not in cells or (x, y - 1) not in cells:
            img.putpixel((x, y), palette[1] + (255,))
    return img


def lump(name, flip):
    ref = Image.open(os.path.join(REFS, name + '.png')).convert('RGBA')
    return ref.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if flip else ref


# The Clump's colours, sampled from the dust each ore ends up as (dark to light), so Clump, Grit and dust read as one
# material. Coal's is Carbon Dust and Redstone's is vanilla's Redstone Dust. Diamond, Emerald and Lapis have no dust:
# theirs is the raw palette (ORE) muted to CLUMP_SATURATION.
DUSTS = {
    'iron': '6c6560 7c756f 8c847d 9a938b bcb5ac d4cec6',  # Iron Dust
    'copper': '7a4833 8d543c a06044 b36c4c d78e65 e4a784',  # Copper Dust
    'gold': '8b6d2d 9f7e33 b38e3a c8a042 ebca62 ecd688',  # Gold Dust
    'silver': '6f7a86 7c8895 8a97a5 9aa7b5 bdcad7 dce0e5',  # Silver Dust
    'nickel': '7a714e 887e58 968c62 a89e70 ccc294 e1dabb',  # Nickel Dust
    'tungsten': '393d42 41454a 484d53 52585e 6e757b 9da3a9',  # Tungsten Dust
    'bismuth': '786c78 867986 948694 a496a3 c6b9c4 dfd4dc',  # Bismuth Dust
    'lead': '383d45 3e444e 454c56 4d545f 666d7a 9097a3',  # Lead Dust
    'uraninite': '0e100c 0f120d 11140f 151912 1f261a 424f38',  # Uraninite Dust
    'arcite': '2c697a 327589 378297 3d92a7 5eb0c4 9bc1c9',  # Arcite Dust
    'ancient_debris': '3a2a26 43302c 4c3732 553e38 70544a 8a6a5a',  # Ancient Debris Dust
    'fluorite': '623e86 6e4797 7b50a8 8e5dbe b487e0 d0b6e8',  # Fluorite Dust
    'iolite': '403173 483983 504092 5b4ca8 7c81d5 b7bae1',  # Iolite Dust
    'nether_quartz': '968885 a99c97 bcafaa ccbeb9 e9deda ede6e2',  # Nether Quartz Dust
    'salt': '9ea2a9 b2b6bc c9cdd3 e0e4e9 f4f6f7',  # Salt
    'spodumene': '51695b 5c7766 668472 769784 a0c1ac c6dbce',  # Spodumene Dust
    'sulfur': '81702b 907e31 9e8b38 b3a042 ddcc67 e4da96',  # Sulfur Dust
    'coal': '131314 17171a 1b1c1f 202124 2e3033 404245',  # Carbon Dust
    'redstone': '2d0000 340605 410500 5c0700 720000 aa0f01 ff0000',  # Redstone Dust
}
CLUMP_SATURATION = 0.45
# Cody's clump textures (tools/ore_ladder_refs/), handed out in turn.
CLUMPS = ['clump_a', 'clump_b', 'clump_c']
# Cody's grit textures (tools/ore_ladder_refs/), handed out in turn.
GRITS = ['grit_a', 'grit_b', 'grit_c']


def shade(c, f):
    return tuple(round(v * f) for v in c)


def along(ramp, f):
    # The colour a fraction f of the way up the ramp by brightness, blended between the two tones either side, so the
    # steps between neighbouring tones come out even and the shading runs smoothly.
    target = lum(ramp[0]) + f * (lum(ramp[-1]) - lum(ramp[0]))
    for a, b in zip(ramp, ramp[1:]):
        if lum(b) >= target:
            t = 0 if lum(b) == lum(a) else (target - lum(a)) / (lum(b) - lum(a))
            return tuple(round(x + (y - x) * t) for x, y in zip(a, b))
    return ramp[-1]


def in_dust(ref, name, ore):
    # The reference with only its colours changed. Its two darkest tones (the outline) become the dust's darkest shaded
    # down, to 62% and 80%; its other tones are spread evenly by brightness along the dust's ramp (blended between its
    # tones), so the body is the dust's colours with even steps. An ore with no dust (DUSTS) uses its raw palette,
    # muted to CLUMP_SATURATION.
    tones = sorted({ref.getpixel((x, y))[:3] for y in range(16) for x in range(16) if ref.getpixel((x, y))[3]}, key=lum)
    if name in DUSTS:
        dust = colours(DUSTS[name])
        palette = [shade(dust[0], 0.62), shade(dust[0], 0.8)]
        palette += [along(dust, k / (len(tones) - 3)) for k in range(len(tones) - 2)]
    else:
        palette = []
        for i in range(len(tones)):
            h, l, sat = colorsys.rgb_to_hls(*(v / 255 for v in along(ore, i / (len(tones) - 1))))
            palette.append(tuple(round(v * 255) for v in colorsys.hls_to_rgb(h, l, sat * CLUMP_SATURATION)))
    img = Image.new('RGBA', (16, 16))
    for x, y in solid(ref):
        img.putpixel((x, y), palette[tones.index(ref.getpixel((x, y))[:3])] + (255,))
    return img


def clump(name, index, ore, pure, accent):
    # One of Cody's three clumps (CLUMPS), in turn so neighbouring ores differ, in the dust's colours.
    return in_dust(Image.open(os.path.join(REFS, CLUMPS[index % len(CLUMPS)] + '.png')).convert('RGBA'), name, ore)


def grit(name, index, ore, pure, accent):
    # One of Cody's three grit heaps (GRITS), in turn so neighbouring ores differ, in the dust's colours.
    return in_dust(Image.open(os.path.join(REFS, GRITS[index % len(GRITS)] + '.png')).convert('RGBA'), name, ore)


def concentrate(name, index, ore, pure, accent):
    # Cody's crystal cluster (tools/ore_ladder_refs/concentrate.png), the same for every ore, in the dust's colours.
    return in_dust(Image.open(os.path.join(REFS, 'concentrate.png')).convert('RGBA'), name, ore)


# The mod's two original amalgams (Gold and Silver Amalgam, before the ladder): a grey Mercury blob with specks of the
# metal. Their speck colours, which are swapped for each material's.
AMALGAMS = [('amalgam_a', {'e8c04a', 'b8892a'}), ('amalgam_b', {'f6f9fc', 'd8dfe6'})]
MERCURY_OUTLINE = {'26292d', '363b40'}


def amalgam(name, index, ore, pure, accent):
    # The original amalgam, shape by shape in turn, with its metal specks grown into 2x2 highlights of the material's
    # refined tones (lit top left), so the ore reads clearly through the Mercury.
    ref, specks = AMALGAMS[index % len(AMALGAMS)]
    img = Image.open(os.path.join(REFS, ref + '.png')).convert('RGBA')
    hexof = lambda xy: '%02x%02x%02x' % img.getpixel(xy)[:3]
    anchors = [(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3] and hexof((x, y)) in specks]
    for xy in anchors:
        img.putpixel(xy, (0x66, 0x6c, 0x72, 255))
    cells = solid(img)
    body = {xy for xy in cells if hexof(xy) not in MERCURY_OUTLINE}
    tones = [pure[-1], pure[-2], pure[-2], pure[-4]]
    placed = []
    for x, y in anchors:
        if any(abs(x - px) <= 2 and abs(y - py) <= 2 for px, py in placed):
            continue
        # Grow from the speck to whichever 2x2 around it sits inside the blob.
        for ox, oy in ((0, 0), (-1, 0), (0, -1), (-1, -1)):
            square = [(x + ox, y + oy), (x + ox + 1, y + oy), (x + ox, y + oy + 1), (x + ox + 1, y + oy + 1)]
            if all(p in body for p in square):
                placed.append((x + ox, y + oy))
                for p, t in zip(square, tones):
                    img.putpixel(p, t + (255,))
                break
        else:
            if (x, y) in body:
                img.putpixel((x, y), pure[-1] + (255,))
    return img


def main(materials):
    drawn = {'concentrate': concentrate, 'amalgam': amalgam, 'clump': clump, 'grit': grit}
    for index, material in enumerate(materials):
        ore, pure, accent = (colours(text) for text in PALETTES[material['name']])
        for form, draw in drawn.items():
            draw(material['name'], index, ore, pure, accent).save(os.path.join(ITEMS, '%s_%s.png' % (material['name'], form)))
