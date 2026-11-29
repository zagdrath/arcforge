"""The Heat Recovery Steam Generator's textures (docs/TEXTURE_STYLE.md, "Heat Recovery Steam Generator model"):

- block/heat_recovery_steam_generator/hrsg.png, the model sheet, and casing.png, the loose casing: the Nuclear Steam
  Turbine's, with its pale sage turbine enamel turned to a heat-resistant aluminium paint (each pixel keeps its value, so
  the grain, plates, ramps and scuffs carry over; only the hue goes and most of the colour with it). The casing keeps its
  Hardened tier pips (the HRSG is Hardened tier).
- block/hrsg_tube_bank.png (sides) and _top.png: the Steam Generator Tubes' faces, the tubes on the sides finned (every
  other row of each tube a step darker: the fins' edges seen side on) and the ends a step darker, so it reads apart.
- block/duct_burner.png (sides) and _top.png: the casing frame of the tube bank's end round a burner register: a recessed
  dark box with a ring flame holder, its fuel spuds round it and a cross of bars through it, on the machine steel ramp.

    python3 tools/hrsg_texture_gen.py
"""
import colorsys
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures', 'block')
OUT = os.path.join(ROOT, 'heat_recovery_steam_generator')
# The machine steel ramp (section 2).
DEEPEST, DARK, SHADE, FACE_SHADE, FACE, MID, LIT, RIVET = ('#16181B', '#2B2F34', '#383C42', '#40454C', '#474C53', '#575D65', '#727982',
                                                           '#959DA6')
STEEL = [DEEPEST, DARK, SHADE, FACE_SHADE, FACE, MID, LIT, RIVET]


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def is_enamel(p):
    r, g, b = p[:3]
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    return s > 0.015 and 0.22 < h < 0.47


def aluminium(p):
    r, g, b = p[:3]
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    r, g, b = colorsys.hsv_to_rgb(0.11, min(0.045, s * 0.35), v)
    return (round(r * 255), round(g * 255), round(b * 255)) + tuple(p[3:])


def enamel_region(x, y):
    # As tools/helium_turbine_sheet_gen.py: the enamel's edge rows and columns, and rows 256 down.
    return 234 <= y <= 236 or 122 <= x <= 124 and 128 <= y < 192 or y >= 256


def sheet():
    im = Image.open(os.path.join(ROOT, 'nuclear_steam_turbine', 'turbine.png')).convert('RGBA')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            if enamel_region(x, y) and px[x, y][3] and is_enamel(px[x, y]):
                px[x, y] = aluminium(px[x, y])
    siding(px)
    teal(px)
    flats(px)
    yellow_steel(px)
    red_grain(px)
    deep_steel(px)
    yellow_ramps(px)
    im.save(os.path.join(OUT, 'hrsg.png'))


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def ramp_colour(keys, value):
    """value (a luminance) through a ramp of (luminance, '#rrggbb') keys, blended between neighbours."""
    if value <= keys[0][0]:
        return rgb(keys[0][1])
    for (l0, c0), (l1, c1) in zip(keys, keys[1:]):
        if value <= l1:
            t = (value - l0) / (l1 - l0)
            a, b = rgb(c0), rgb(c1)
            return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3))
    return rgb(keys[-1][1])


# The corrugated cladding's profile across one 4 px pitch (luminance steps on the aluminium): the crest's lit face, the
# crest, the far flank and the trough's shadow. Vertical ribs, so it runs on unbroken up a panel.
CORRUGATION = (14, 5, -3, -16)


def siding(px):
    """Rows 320-351 (Steel.SIDING): the corrugated aluminium cladding, on the clean aluminium grain (rows 256 on, so the
    enamel's scuffs don't carry over), each column stepped by its place in the corrugation's pitch."""
    for y in range(32):
        for x in range(116):
            base = px[x, 256 + y]
            v = max(0, min(255, lum(base) + CORRUGATION[x % 4]))
            r, g, b = colorsys.hsv_to_rgb(0.11, 0.035, v / 255)
            px[x, 320 + y] = (round(r * 255), round(g * 255), round(b * 255), 255)


# The structural teal (skids, supports, the duct's legs, cabinets), keyed on the machine steel ramp's luminances so its
# grain, edges and rivet carry over step for step (its field median about #3A736D).
TEAL_RAMP = ((24, '#10201F'), (47, '#21423E'), (60, '#2D5A55'), (68, '#356A64'), (75, '#3A736D'), (92, '#478680'),
             (120, '#5FA197'), (156, '#86C2B8'))


def teal(px):
    """Steel.TEAL: the machine steel's grain field (rows 128 on) as a 116x24 teal field at rows 40-63, its edge columns
    (116-118) at 125-127, its edge rows (224-226) at 237-239 and its rivet head at (6, 232)."""
    def put(x, y, src):
        px[x, y] = ramp_colour(TEAL_RAMP, lum(src)) + (255,)
    for y in range(24):
        for x in range(116):
            put(x, 40 + y, px[x, 128 + y])
    for i in range(3):
        for y in range(64):
            put(125 + i, 128 + y, px[116 + i, 128 + y])
        for x in range(128):
            put(x, 237 + i, px[x, 224 + i])
    for dy in range(2):
        for dx in range(2):
            put(6 + dx, 232 + dy, px[dx, 232 + dy])


# Safety yellow's grain (Steel.YELLOW, rows 376-383, also on the Gas Turbine Array's sheet), the red's grain
# (Steel.RED_FIELD, rows 368-375) and safety yellow's ramps (Paint.Y_RAMPS, rows 88-95), keyed as the teal is.
YELLOW_GRAIN_RAMP = ((24, '#5A4007'), (47, '#9A6F0E'), (60, '#C99418'), (68, '#D9A21B'), (76, '#E3AE2A'), (120, '#F2C94C'),
                     (156, '#FFE08A'))
RED_RAMP = ((24, '#3A0D0A'), (36, '#561410'), (47, '#701B15'), (60, '#93261E'), (68, '#A82C22'), (75, '#B83328'), (92, '#CF4236'),
            (120, '#E8675A'), (156, '#FF8F80'))
YELLOW_RAMP = ('#6E4F0A', '#8A640D', '#9A6F0E', '#B8870F', '#D9A21B', '#E8B735', '#F2C94C')


def yellow_steel(px):
    for y in range(8):
        for x in range(116):
            px[x, 376 + y] = ramp_colour(YELLOW_GRAIN_RAMP, lum(px[x, 170 + y])) + (255,)


DEEP_RAMP = ((24, '#08090A'), (47, '#0F1113'), (60, '#131518'), (68, '#181A1E'), (76, '#1F2226'), (120, '#2E3238'), (156, '#3E434A'))


def deep_steel(px):
    """Steel.DEEP (as on the Gas Turbine Array's sheet): bare near-black grain at x 8-123, rows 120-127 (the stack's inset)."""
    for y in range(8):
        for x in range(116):
            px[8 + x, 120 + y] = ramp_colour(DEEP_RAMP, lum(px[x, 150 + y])) + (255,)


def red_grain(px):
    for y in range(8):
        for x in range(116):
            px[x, 368 + y] = ramp_colour(RED_RAMP, lum(px[x, 180 + y])) + (255,)


def yellow_ramps(px):
    for p in range(2, 15):
        x0 = (p - 1) * p // 2 - 1
        for c in range(p):
            t = (c + 0.5) / p
            k = 1.0 - min(1.0, abs(t - 0.42) / 0.58)
            colour = rgb(YELLOW_RAMP[1 + round(k * (len(YELLOW_RAMP) - 2))])
            for y in range(88, 96):
                px[x0 + c, y] = colour + (255,)


# Flat tones (row 24, 4x4 each): safety yellow lit, face and shade, then the teal's lit, face and shade.
FLATS = ((48, '#F2C94C'), (52, '#D9A21B'), (56, '#9A6F0E'), (60, '#4F918A'), (64, '#3A736D'), (68, '#24504B'))


def flats(px):
    for x0, colour in FLATS:
        for y in range(24, 28):
            for x in range(x0, x0 + 4):
                px[x, y] = rgb(colour) + (255,)


def casing():
    im = Image.open(os.path.join(ROOT, 'nuclear_steam_turbine', 'casing.png')).convert('RGBA')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            if px[x, y][3] and is_enamel(px[x, y]):
                px[x, y] = aluminium(px[x, y])
    im.save(os.path.join(OUT, 'casing.png'))


def step_down(p):
    """The next tone down the steel ramp (or the darker of the tube's own tones)."""
    c = p[:3]
    ramp = [rgb(h) for h in STEEL]
    if c in ramp:
        i = ramp.index(c)
        return ramp[max(0, i - 1)] + (p[3],)
    return tuple(max(0, round(v * 0.82)) for v in c) + (p[3],)


def tube_bank():
    side = Image.open(os.path.join(ROOT, 'nuclear', 'steam_generator_tubes.png')).convert('RGBA')
    px = side.load()
    w, h = side.size
    # The tubes are the light columns inside the frame: fin every other row of them.
    for y in range(h):
        if y % 2 == 1:
            for x in range(2, w - 2):
                p = px[x, y]
                if sum(p[:3]) > 3 * 120:
                    px[x, y] = step_down(p)
    side.save(os.path.join(ROOT, 'hrsg_tube_bank.png'))
    top = Image.open(os.path.join(ROOT, 'nuclear', 'steam_generator_tubes_top.png')).convert('RGBA')
    px = top.load()
    for y in range(2, top.height - 2):
        for x in range(2, top.width - 2):
            if sum(px[x, y][:3]) > 3 * 120:
                px[x, y] = step_down(px[x, y])
    top.save(os.path.join(ROOT, 'hrsg_tube_bank_top.png'))


def duct_burner():
    frame = Image.open(os.path.join(ROOT, 'nuclear', 'steam_generator_tubes_top.png')).convert('RGBA').crop((0, 0, 16, 16))
    px = frame.load()
    # The register: a recess x3..12, y3..12 (lip shadow top/left, light bottom/right), its floor dark.
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = rgb(DARK) + (255,)
    for i in range(3, 13):
        px[i, 3] = rgb(DEEPEST) + (255,)
        px[3, i] = rgb(DEEPEST) + (255,)
        px[i, 12] = rgb(LIT) + (255,)
        px[12, i] = rgb(LIT) + (255,)
    px[3, 12] = rgb(SHADE) + (255,)
    px[12, 3] = rgb(SHADE) + (255,)
    # The ring flame holder (a square ring 6x6 in the middle), lit top-left, shaded bottom-right.
    for i in range(5, 11):
        px[i, 5] = rgb(MID) + (255,)
        px[5, i] = rgb(MID) + (255,)
        px[i, 10] = rgb(SHADE) + (255,)
        px[10, i] = rgb(SHADE) + (255,)
    # The cross of bars through it.
    for i in range(6, 10):
        px[i, 7] = rgb(FACE) + (255,)
        px[i, 8] = rgb(FACE_SHADE) + (255,)
    # The fuel spuds round the ring.
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11), (7, 4), (4, 7)):
        px[x, y] = rgb(RIVET) + (255,)
    frame.save(os.path.join(ROOT, 'duct_burner.png'))
    top = Image.open(os.path.join(ROOT, 'nuclear', 'steam_generator_tubes_top.png')).convert('RGBA').crop((0, 0, 16, 16))
    tp = top.load()
    for y in range(2, 14):
        for x in range(2, 14):
            tp[x, y] = rgb(FACE if x < 10 else FACE_SHADE) + (255,)
    for i in range(2, 14):
        tp[i, 2] = rgb(MID) + (255,)
        tp[2, i] = rgb(MID) + (255,)
    # The fuel header's pipe across the top.
    for x in range(2, 14):
        tp[x, 7] = rgb(LIT) + (255,)
        tp[x, 8] = rgb(DARK) + (255,)
    top.save(os.path.join(ROOT, 'duct_burner_top.png'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    sheet()
    casing()
    tube_bank()
    duct_burner()
