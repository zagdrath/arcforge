"""The Electrolyzing Array's model sheet and its loose casing (docs/TEXTURE_STYLE.md, "Electrolyzing Array model").

- block/electrolyzing_array/electrolyzer.png (128x960): the Arcforge Furnace Array's sheet (rows 0-735: the machine and
  generator steel, the steel ramps and tones, the screen, FE red, safety yellow, and its grained copper, graphite, yellow,
  FE red and soot; see tools/arcforge_furnace_array_sheet_gen.py), with:
  - rows 736-927 (ModelMesh.Steel PORCELAIN, H2_BLUE, NEUTRAL), a block of 64 rows each, as the furnace's materials: the
    machine steel's grain field (116 x 61), edge columns (x 116-118) and edge rows (its last three rows) recoloured by
    brightness onto porcelain (the busbars' insulators), hydrogen's pale blue (its separator's marker band) and a neutral
    pale grey (the other separator's band, tinted in code by the gas it holds);
  - rows 928-951 (PO_RAMPS, H2_RAMPS, MK_RAMPS): their ramps for round parts, laid out as the steel RAMPS row (a ramp 2 to
    14 px across at x = rampX(p), 8 tall, lightest just off centre, darkest at the edges, in 1-2 px steps, no dithering);
  - row 952, x 0-15 (PO_PLAIN, H2_PLAIN, MK_PLAIN, BUBBLE): their flat tones (fallbacks off a large model) and a bubble's
    white.
- block/electrolyzing_array/casing.png (16x16): the loose casing, the Chemical Reactor Array casing's frame round its
  recess onto a small electrolysis cell: two copper electrodes standing in water, a few bubbles rising between them.

    python3 tools/electrolyzing_array_sheet_gen.py
"""
import importlib.util
import os

from PIL import Image

HERE = os.path.dirname(__file__)
spec = importlib.util.spec_from_file_location('furnace', os.path.join(HERE, 'arcforge_furnace_array_sheet_gen.py'))
furnace = importlib.util.module_from_spec(spec)
spec.loader.exec_module(furnace)

ROOT = furnace.ROOT
HEIGHT = 960
# Darkest to lightest, as the furnace's materials.
PORCELAIN = ('#5E5A52', '#7A766C', '#958F84', '#ADA89C', '#C4BFB3', '#D6D2C7', '#E5E2D9', '#F0EEE7')
HYDROGEN = ('#2F4A66', '#3F6386', '#5079A0', '#6390B6', '#79A7CA', '#93BDDA', '#ADD1E7', '#C6E2F1')
NEUTRAL = ('#5A5C60', '#717378', '#888A8F', '#9EA0A5', '#B3B5BA', '#C6C8CC', '#D7D9DC', '#E6E7E9')
BUBBLE = '#EEF6FA'


def materials(px, blocks):
    # As the furnace's: the machine steel's field, edge columns and edge rows recoloured by brightness onto each ramp.
    src = [(x, y) for y in range(128, 192) for x in range(0, 119)] + [(x, y) for y in range(224, 227) for x in range(128)]
    ls = [furnace.lum(px[x, y]) for x, y in src]
    lo, hi = min(ls), max(ls)
    for y0, tones in blocks:
        for y in range(61):
            for x in range(119):
                p = px[x, 128 + y]
                px[x, y0 + y] = furnace.ramp(tones, (furnace.lum(p) - lo) / (hi - lo)) + (255,)
        for r in range(3):
            for x in range(128):
                p = px[x, 224 + r]
                px[x, y0 + 61 + r] = furnace.ramp(tones, (furnace.lum(p) - lo) / (hi - lo)) + (255,)


def sheet():
    base = Image.open(os.path.join(ROOT, 'arcforge_furnace_array', 'furnace.png')).convert('RGBA')
    im = Image.new('RGBA', (base.width, HEIGHT), (0, 0, 0, 0))
    im.paste(base, (0, 0))
    px = im.load()
    materials(px, ((736, PORCELAIN), (800, HYDROGEN), (864, NEUTRAL)))
    # Seven close ramp tones from each material (its lighter end: round parts read lighter than their plates).
    furnace.ramps(px, 928, PORCELAIN[1:])
    furnace.ramps(px, 936, HYDROGEN[1:])
    furnace.ramps(px, 944, NEUTRAL[1:])
    for i, colour in enumerate((PORCELAIN[5], HYDROGEN[5], NEUTRAL[5], BUBBLE)):
        furnace.flat(px, 4 * i, 952, colour)
    os.makedirs(os.path.join(ROOT, 'electrolyzing_array'), exist_ok=True)
    im.save(os.path.join(ROOT, 'electrolyzing_array', 'electrolyzer.png'))


# The cell in the casing's recess (x 5-10, y 4-11): dark air above the water, the water's lit surface line, two copper
# electrodes (the left lit, the right in shade) standing in it, and three bubbles between them.
AIR, WATER, SURFACE = '#16181B', '#3F6FAE', '#6F9CC2'
CU_LIT, CU_SHADE, BUBBLE_PX = '#C67A3C', '#92502A', '#DCE8EE'


def casing():
    out = Image.open(os.path.join(ROOT, 'chemical_reactor_array', 'casing.png')).convert('RGBA')
    px = out.load()
    for y in range(4, 12):
        for x in range(5, 11):
            colour = AIR if y < 6 else SURFACE if y == 6 else WATER
            if x == 6:
                colour = CU_LIT
            elif x == 9:
                colour = CU_SHADE
            px[x, y] = furnace.rgb(colour) + (255,)
    for x, y in ((7, 10), (8, 8), (7, 7)):
        px[x, y] = furnace.rgb(BUBBLE_PX) + (255,)
    out.save(os.path.join(ROOT, 'electrolyzing_array', 'casing.png'))


if __name__ == '__main__':
    sheet()
    casing()
