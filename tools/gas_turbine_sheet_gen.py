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
    im.save(os.path.join(ROOT, 'gas_turbine_array', 'turbine.png'))


if __name__ == '__main__':
    sheet()
