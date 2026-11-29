"""The Arcforge Furnace Array's model sheet and its loose casing (docs/TEXTURE_STYLE.md, "Arcforge Furnace Array model").

- block/arcforge_furnace_array/furnace.png (128x736): the Nuclear Steam Turbine's sheet (its machine and generator steel,
  the steel ramps, tones, FE red, gratings), with:
  - safety yellow flat tones at row 24 (x 48-59, as on the HRSG's and Gas Turbine Array's sheets: Y_LIT, Y, Y_DARK);
  - rows 384-415 (ModelMesh Paint):
    - AF_BRICK (0, 384, 16x16): the Arcforge Furnace Bricks at 1:1, laid on the hearth and the roof's centre;
    - flat tones at row 384, x 16-47: the arc's glow (ARC_WHITE, ARC_CORE #FFB02E, ARC_HOT, ARC_DIM), REFRACTORY,
      GRAPHITE_FACE, COPPER_FACE and SLOT_DARK;
    - GRAPHITE_RAMPS (rows 400-407) and COPPER_RAMPS (rows 408-415), laid out as the steel RAMPS row: a ramp 2 to 14 px
      across at x = rampX(p), 8 tall, lightest just off centre, darkest at the edges, in 1-2 px steps, no dithering;
  - rows 416-735: the grained materials (ModelMesh.Steel COPPER, GRAPHITE, YELLOW, FE_RED, SOOT), a block of 64 rows each:
    the machine steel's grain field (116 x 61), edge columns (x 116-118) and edge rows (its last three rows) recoloured
    by brightness onto the material's ramp, so every part of the model is plated in grain, never a flat colour.
- block/arcforge_furnace_array/casing.png (16x16): the loose casing, the Arcforge Furnace Bricks framed in the array
  casings' steel edge (the Induction Furnace Array casing's frame, rows and columns 0-1 and 14-15 with its rivets).

    python3 tools/arcforge_furnace_array_sheet_gen.py
"""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures', 'block')
HEIGHT = 736
# Safety yellow: lit, face, shade.
YELLOW = ('#F2C94C', '#D9A21B', '#9A6F0E')
# Flat tones at row 384 from x 16, 4 px apart (ModelMesh's ARC_WHITE .. SLOT_DARK).
FLATS = ('#FFF3D6', '#FFB02E', '#F07A1A', '#A8441A', '#6E4636', '#3B3E44', '#B26638', '#140F0D')
# The graphite and copper ramps, darkest first (seven tones, close steps).
GRAPHITE = ('#1B1C1F', '#232428', '#2C2E32', '#36383D', '#414448', '#4D5055', '#5A5D63')
COPPER = ('#5E2C16', '#7A3B1D', '#944C27', '#AD5F33', '#C27341', '#D58A55', '#E5A46F')


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def ramp_x(period):
    # ModelMesh.rampX: where the ramp period px across starts on its row.
    return (period - 1) * period // 2 - 1


def ramps(px, y0, tones):
    for p in range(2, 15):
        x0 = ramp_x(p)
        for c in range(p):
            t = (c + 0.5) / p
            # Lightest just off centre (toward the lit side), darkest at the edges, in close steps.
            k = 1.0 - min(1.0, abs(t - 0.42) / 0.58)
            colour = rgb(tones[1 + round(k * (len(tones) - 2))])
            for y in range(y0, y0 + 8):
                px[x0 + c, y] = colour + (255,)


def flat(px, x0, y0, colour):
    for y in range(y0, y0 + 4):
        for x in range(x0, x0 + 4):
            px[x, y] = rgb(colour) + (255,)


# The grained materials (ModelMesh.Steel COPPER .. SOOT), one block of 64 rows each from row 416, darkest to lightest: the
# machine steel's grain field, edge columns and edge rows recoloured by their brightness onto each ramp.
MATERIALS = (
    ('#3E1B0C', '#5E2C16', '#7A3B1D', '#944C27', '#AD5F33', '#C27341', '#D58A55', '#E5A46F'),  # copper
    ('#141518', '#1B1C1F', '#232428', '#2C2E32', '#36383D', '#414448', '#4D5055', '#5A5D63'),  # graphite
    ('#6E4E08', '#9A6F0E', '#B7860F', '#D9A21B', '#E5B331', '#F2C94C', '#F7D873', '#FBE49A'),  # safety yellow
    ('#4A0F0F', '#6B1616', '#87201E', '#A12A26', '#B9362F', '#CC4A3E', '#DB6152', '#E57A69'),  # FE red
    ('#060504', '#0C0908', '#120E0C', '#18130F', '#1E1813', '#241D17', '#2A221B', '#30271F'),  # soot
)


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def ramp(tones, t):
    # A colour t (0-1) along the tones, blended between neighbours.
    t = min(1.0, max(0.0, t)) * (len(tones) - 1)
    i = min(len(tones) - 2, int(t))
    f = t - i
    a, b = rgb(tones[i]), rgb(tones[i + 1])
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3))


def materials(px):
    # The machine steel's samples: its field (0, 128, 116 x 64), edge columns (x 116-118, rows 128-191) and edge rows
    # (x 0-127, rows 224-226). Their brightness range sets the mapping.
    src = [(x, y) for y in range(128, 192) for x in range(0, 119)] + [(x, y) for y in range(224, 227) for x in range(128)]
    ls = [lum(px[x, y]) for x, y in src]
    lo, hi = min(ls), max(ls)
    for k, tones in enumerate(MATERIALS):
        y0 = 416 + 64 * k
        for y in range(61):
            for x in range(119):
                p = px[x, 128 + y]
                px[x, y0 + y] = ramp(tones, (lum(p) - lo) / (hi - lo)) + (255,)
        for r in range(3):
            for x in range(128):
                p = px[x, 224 + r]
                px[x, y0 + 61 + r] = ramp(tones, (lum(p) - lo) / (hi - lo)) + (255,)


def sheet():
    base = Image.open(os.path.join(ROOT, 'nuclear_steam_turbine', 'turbine.png')).convert('RGBA')
    im = Image.new('RGBA', (base.width, HEIGHT), (0, 0, 0, 0))
    im.paste(base, (0, 0))
    px = im.load()
    for i, colour in enumerate(YELLOW):
        flat(px, 48 + 4 * i, 24, colour)
    bricks = Image.open(os.path.join(ROOT, 'arcforge_furnace_bricks.png')).convert('RGBA')
    im.paste(bricks, (0, 384))
    for i, colour in enumerate(FLATS):
        flat(px, 16 + 4 * i, 384, colour)
    ramps(px, 400, GRAPHITE)
    ramps(px, 408, COPPER)
    materials(px)
    os.makedirs(os.path.join(ROOT, 'arcforge_furnace_array'), exist_ok=True)
    im.save(os.path.join(ROOT, 'arcforge_furnace_array', 'furnace.png'))


def casing():
    frame = Image.open(os.path.join(ROOT, 'induction_furnace_array', 'casing.png')).convert('RGBA')
    bricks = Image.open(os.path.join(ROOT, 'arcforge_furnace_bricks.png')).convert('RGBA')
    out = bricks.copy()
    f, o = frame.load(), out.load()
    for y in range(16):
        for x in range(16):
            # The frame: the two outer rows and columns, and the rivets just inside its corners.
            edge = x < 2 or x > 13 or y < 2 or y > 13 or (x in (2, 13) and y in (2, 13))
            if edge:
                o[x, y] = f[x, y]
    # The bricks meet the frame in a 1 px shadow along its inner top and left edges.
    for i in range(2, 14):
        for x, y in ((i, 2), (2, i)):
            if (x, y) not in ((2, 2), (13, 2), (2, 13)):
                r, g, b, a = o[x, y]
                o[x, y] = (r * 3 // 5, g * 3 // 5, b * 3 // 5, a)
    out.save(os.path.join(ROOT, 'arcforge_furnace_array', 'casing.png'))


if __name__ == '__main__':
    sheet()
    casing()
