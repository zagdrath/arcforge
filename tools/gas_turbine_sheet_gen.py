"""The Gas Turbine Array's model sheet (docs/TEXTURE_STYLE.md, "Gas Turbine Array model"), derived from the Nuclear Steam
Turbine's as the Helium Gas Turbine's and the HRSG's are:

- block/gas_turbine_array/turbine.png: the Nuclear Steam Turbine's sheet with its pale sage turbine enamel moved to a warm
  sand (each pixel keeps its value, so the grain, plates, ramps and scuffs carry over), plus:
  - safety yellow flat tones at row 24 (x 48-59, as on the HRSG's sheet, so Paint.Y_LIT, Y and Y_DARK land on them);
  - the heat-blued Hardened ramps at rows 368-375 (Paint.HARD_RAMPS), laid out as the steel RAMPS row: a ramp 2 to 14 px
    across at x = rampX(p), 8 tall, lightest just off centre, darkest at the edges, in 1-2 px steps, no dithering.

    python3 tools/gas_turbine_sheet_gen.py
"""
import colorsys
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures', 'block')
HUE = 0.105  # the enamel's new hue (a warm sand, about 38 degrees)
# Safety yellow: lit, face, shade.
YELLOW = ('#F2C94C', '#D9A21B', '#9A6F0E')
# The heat-blued Hardened ramp, darkest first: the Hardened purple drawn toward the machine steel, as hot steel colours.
HEAT = ('#2A2036', '#3B2A55', '#4E3672', '#62448C', '#7654A4', '#8C68BA', '#A17ECC')


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def is_enamel(p):
    r, g, b = p[:3]
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    return s > 0.015 and 0.22 < h < 0.47


def sand(p):
    r, g, b = p[:3]
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    s = min(0.24, s * 1.4 + 0.08)
    r, g, b = colorsys.hsv_to_rgb(HUE, s, v * 0.97)
    return (round(r * 255), round(g * 255), round(b * 255)) + tuple(p[3:])


def enamel_region(x, y):
    # As tools/helium_turbine_sheet_gen.py: the enamel's edge rows and columns, and rows 256 down.
    return 234 <= y <= 236 or 122 <= x <= 124 and 128 <= y < 192 or y >= 256


def ramp_x(period):
    # ModelMesh.rampX: where the ramp period px across starts on its row.
    return (period - 1) * period // 2 - 1


def heat_ramps(px):
    for p in range(2, 15):
        x0 = ramp_x(p)
        for c in range(p):
            t = (c + 0.5) / p
            # Lightest just off centre (toward the lit side), darkest at the edges, in close steps.
            k = 1.0 - min(1.0, abs(t - 0.42) / 0.58)
            index = 1 + round(k * (len(HEAT) - 2))
            colour = rgb(HEAT[index])
            for y in range(368, 376):
                px[x0 + c, y] = colour + (255,)


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def ramp_colour(keys, value):
    """value (a luminance) through a ramp of (luminance, '#rrggbb') keys, blended between neighbours (as the HRSG's)."""
    if value <= keys[0][0]:
        return rgb(keys[0][1])
    for (l0, c0), (l1, c1) in zip(keys, keys[1:]):
        if value <= l1:
            t = (value - l0) / (l1 - l0)
            a, b = rgb(c0), rgb(c1)
            return tuple(round(a[i] * (1 - t) + b[i] * t) for i in range(3))
    return rgb(keys[-1][1])


# The FE red steel (the terminal box) and the dark steel (the exhaust opening), keyed on the machine steel ramp's
# luminances so the grain (and the red's edges and rivet) carry over step for step.
RED_RAMP = ((24, '#3A0D0A'), (36, '#561410'), (47, '#701B15'), (60, '#93261E'), (68, '#A82C22'), (75, '#B83328'), (92, '#CF4236'),
            (120, '#E8675A'), (156, '#FF8F80'))
DEEP_RAMP = ((24, '#08090A'), (47, '#0F1113'), (60, '#131518'), (68, '#181A1E'), (76, '#1F2226'), (120, '#2E3238'), (156, '#3E434A'))
# Safety yellow's ramp for round parts, darkest first.
YELLOW_RAMP = ('#6E4F0A', '#8A640D', '#9A6F0E', '#B8870F', '#D9A21B', '#E8B735', '#F2C94C')


def red_steel(px):
    """Steel.RED: the machine grain (rows 128-141) as a 116x14 red field at rows 36-49, its edge columns (116-118) at
    125-127, its edge rows (224-226) at 237-239 and its rivet head at (6, 232)."""
    def put(x, y, src):
        px[x, y] = ramp_colour(RED_RAMP, lum(src)) + (255,)
    for y in range(14):
        for x in range(116):
            put(x, 36 + y, px[x, 128 + y])
    for i in range(3):
        for y in range(64):
            put(125 + i, 128 + y, px[116 + i, 128 + y])
        for x in range(128):
            put(x, 237 + i, px[x, 224 + i])
    for dy in range(2):
        for dx in range(2):
            put(6 + dx, 232 + dy, px[dx, 232 + dy])


def deep_steel(px):
    """Steel.DEEP (this sheet and the HRSG's): the machine grain (rows 150-157) as a 116x8 near-black field at x 8-123,
    rows 120-127 (bare grain, no edges)."""
    for y in range(8):
        for x in range(116):
            px[8 + x, 120 + y] = ramp_colour(DEEP_RAMP, lum(px[x, 150 + y])) + (255,)


def yellow_ramps(px):
    """Paint.Y_RAMPS: safety yellow's ramps at rows 88-95, laid out as the heat-blued ones."""
    for p in range(2, 15):
        x0 = ramp_x(p)
        for c in range(p):
            t = (c + 0.5) / p
            k = 1.0 - min(1.0, abs(t - 0.42) / 0.58)
            colour = rgb(YELLOW_RAMP[1 + round(k * (len(YELLOW_RAMP) - 2))])
            for y in range(88, 96):
                px[x0 + c, y] = colour + (255,)


YELLOW_GRAIN_RAMP = ((24, '#5A4007'), (47, '#9A6F0E'), (60, '#C99418'), (68, '#D9A21B'), (76, '#E3AE2A'), (120, '#F2C94C'),
                     (156, '#FFE08A'))


def yellow_steel(px):
    """Steel.YELLOW (this sheet and the HRSG's): the machine grain (rows 170-177) as a 116x8 safety-yellow field at rows
    376-383, bare (no edges): every flat yellow face (rails, ladders, the walkway's handrail) is plated in it."""
    for y in range(8):
        for x in range(116):
            px[x, 376 + y] = ramp_colour(YELLOW_GRAIN_RAMP, lum(px[x, 170 + y])) + (255,)


def flats(px):
    for x0, colour in zip((48, 52, 56), YELLOW):
        for y in range(24, 28):
            for x in range(x0, x0 + 4):
                px[x, y] = rgb(colour) + (255,)


def sheet():
    im = Image.open(os.path.join(ROOT, 'nuclear_steam_turbine', 'turbine.png')).convert('RGBA')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            if enamel_region(x, y) and px[x, y][3] and is_enamel(px[x, y]):
                px[x, y] = sand(px[x, y])
    flats(px)
    heat_ramps(px)
    red_steel(px)
    deep_steel(px)
    yellow_ramps(px)
    yellow_steel(px)
    im.save(os.path.join(ROOT, 'gas_turbine_array', 'turbine.png'))


if __name__ == '__main__':
    sheet()
