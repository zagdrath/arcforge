#!/usr/bin/env python3
# The Battery Array's textures under the large model texturing rules (docs/TEXTURE_STYLE.md, "Large model texturing"
# and "Battery Array"), as the Firebox Array's (tools/firebox_array_texture_gen.py) and the Carbonizer's, whose grain
# and helpers this uses: the machine steel's brushed grain on every steel face, no lit / shade split, and every strap,
# lip, band and terminal carrying a step of the same grain, so nothing is a flat line.
#
# - plate (the walls, ConnectedModel "battery_array" "base"): two rivets, the insulated FE busbar (a deep line, the red
#   sheath with a copper clamp every 8 px, a lit lip) and the riveted bottom strap that sections the wall block by block.
# - top (roof and floor): the cells' tops: a copper series busbar across every block (it runs on unbroken from block to
#   block) carrying each cell's two terminals, + (red cap) and - (dark cap), and the four corner rivets.
# - beam (the outer edges' 2 px beam, grained, with the column beam's soft shadow); casing / casing_top (a loose casing:
#   the plate or the top inside a bevelled frame).
# - gauge_0 ... gauge_4 (32x32, ConnectedModel draws it centred on the formed controller, as the Firebox Array's mouth:
#   its block and half of each block round it, so on a 3x3 wall it sits dead in the middle): a recessed charge panel in
#   a hazard-striped frame: a big battery with four cells lit from the bottom by the controller's CHARGE, between two
#   lightning bolts that light once there's any charge. Clear elsewhere, so the wall shows round it.
# - controller_0 ... controller_4: the formed controller's own face behind the gauge (the plate); controller_unformed: a
#   loose controller, a small dark battery in the frame.
#
# Grain never repeats block by block: plate and top come in GRAIN_VARIANTS versions (name, name_v1 ...), which the
# formed models list as base_v<k> / top_v<k> and ConnectedModel picks by position.
#
# Run from the repository root: python3 tools/battery_array_texture_gen.py
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import carbonizer_texture_gen as cz  # noqa: E402  (its grain, ramp and helpers)
import firebox_array_texture_gen as fb  # noqa: E402  (tone, field, rivets, straps, beam, frame)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/battery_array')
CTM = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/ctm')
MODELS = os.path.join(ROOT, 'src/main/resources/assets/arcforge/models/block/battery_array')
GRAIN_VARIANTS = 4

steel, grained, window, FIELD, STEEL_FIELD = cz.steel, cz.grained, cz.window, cz.FIELD, cz.STEEL_FIELD
tone, field, small_rivet, strap_rows, framed = fb.tone, fb.field, fb.small_rivet, fb.strap_rows, fb.framed


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


# FE red (TEXTURE_STYLE accent row) and its dark display floor; copper (the Tempered tier ramp); hazard stripe; the
# minus terminal's dark cap (the graphite ramp).
FE_LIT, FE, FE_FACE, FE_SHADE, FE_FLOOR = rgb('#FF8577'), rgb('#E5483C'), rgb('#8E231C'), rgb('#5A1712'), rgb('#3A100C')
CU = [rgb(h) for h in ('#3C1C0C', '#8A4822', '#AE6632', '#C98244', '#E0A062', '#F6C898')]
HAZARD, HAZARD_DARK = rgb('#E0B020'), rgb('#1A1A1A')
BOLT_LIT, BOLT, BOLT_SHADE, BOLT_OFF = rgb('#F2C94C'), rgb('#E0B020'), rgb('#9A6F0E'), rgb('#4A3A14')
MINUS = [rgb(h) for h in ('#1E2126', '#30343B', '#4E535C', '#666C76')]


def busbar(img, g, x_range=range(16)):
    # The insulated FE busbar (rows 4-7): a deep line over the red sheath (face row, shade row) with a copper clamp every
    # 8 px (x 3-4 and 11-12: a lit column, a darker one, each with its own lit top), and the bar's lit lip under it.
    for x in x_range:
        img.putpixel((x, 4), steel(grained(cz.DEEP + 4, g(x, 4), 1.2)))
        img.putpixel((x, 7), steel(grained(120, g(x, 7))))
        clamp = x % 8 in (3, 4)
        for y in (5, 6):
            if clamp:
                colour = CU[4 if y == 5 else 3] if x % 8 == 3 else CU[3 if y == 5 else 2]
            else:
                colour = FE_FACE if y == 5 else FE_SHADE
            img.putpixel((x, y), tone(colour, g(x, y)))
        if clamp:
            # the clamp wraps the bar: its ends stand proud of the deep line and the lip
            img.putpixel((x, 4), tone(CU[2] if x % 8 == 3 else CU[1], g(x, 4)))
            img.putpixel((x, 7), tone(CU[2] if x % 8 == 3 else CU[1], g(x, 7)))


def plate(variant):
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'ba_plate', variant)
    small_rivet(img, 2, 2, g)
    small_rivet(img, 13, 2, g)
    busbar(img, g)
    strap_rows(img, g)
    return img


def terminal(img, x0, y0, positive, g):
    # A 4x4 terminal cap standing on the busbar: lit top row and left column, shaded bottom row and right column,
    # with a deep shadow pixel to its lower right on the bar.
    ramp = [FE_SHADE, FE_FACE, FE, FE_LIT] if positive else MINUS
    for dy in range(4):
        for dx in range(4):
            if (dx, dy) in ((0, 0), (3, 0), (0, 3), (3, 3)):
                continue  # rounded cap
            if dy == 0 or dx == 0:
                c = ramp[3]
            elif dy == 3 or dx == 3:
                c = ramp[0]
            else:
                c = ramp[2] if (dx, dy) == (1, 1) else ramp[1]
            img.putpixel((x0 + dx, y0 + dy), tone(c, g(x0 + dx, y0 + dy), 0.6))
    img.putpixel((x0 + 3, y0 + 3), steel(grained(cz.DEEP + 4, g(x0 + 3, y0 + 3), 1.2)))  # its shadow on the bar


def top(variant):
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'ba_top', variant)
    for x, y in ((2, 2), (13, 2)):
        small_rivet(img, x, y, g)
    for x, y in ((2, 13), (13, 13)):
        img.putpixel((x, y), steel(grained(156, g(x, y), 0.5)))
        img.putpixel((x + (1 if x < 8 else -1), y - 1), steel(grained(47, g(x, y - 1))))
    # The series busbar: copper rows 7-8 right across (it meets the next block's), a deep shadow row under it.
    for x in range(16):
        img.putpixel((x, 6), steel(grained(cz.DEEP + 4, g(x, 6), 1.2)))
        img.putpixel((x, 7), tone(CU[4], g(x, 7)))
        img.putpixel((x, 8), tone(CU[2], g(x, 8)))
        img.putpixel((x, 9), steel(grained(47, g(x, 9))))
    terminal(img, 3, 6, True, g)
    terminal(img, 9, 6, False, g)
    return img


def beam():
    img = Image.new('RGBA', (16, 16))
    for x, lum in enumerate(cz.edge_strip('ba_beam0', 0, 16, 120)):
        img.putpixel((x, 0), steel(lum))
    for x, lum in enumerate(cz.edge_strip('ba_beam1', 0, 16, 92)):
        img.putpixel((x, 1), steel(lum))
    return img


# --- The controller's charge gauge (32 x 32, centred on the controller both ways) ---
GW = 32
PANEL = (2, 2, 29, 29)          # the recess's outline (x0, y0, x1, y1): 28 px square, centred both ways
FLOOR = (6, 6, 25, 25)          # inside the hazard frame and the lips: 20 px square
BODY = (12, 8, 19, 24)          # the battery's casing; its nub is x 14-17, row 7 (nub to foot: rows 7-24, centred)
CELL_ROWS = [(21, 23), (17, 19), (13, 15), (9, 11)]  # bottom cell first, 3 rows each
BOLT_SHAPE = ['...#', '..##', '.##.', '####', '####', '.##.', '##..', '#...']
BOLT_Y = 12  # rows 12-19, centred


def bolt(img, x0, mirror, lit, g):
    for dy, row in enumerate(BOLT_SHAPE):
        for dx, c in enumerate(row):
            if c != '#':
                continue
            x = x0 + (3 - dx if mirror else dx)
            y = BOLT_Y + dy
            above = dy > 0 and BOLT_SHAPE[dy - 1][dx] == '#'
            if lit:
                colour = BOLT if above else BOLT_LIT
                if dy == len(BOLT_SHAPE) - 1:
                    colour = BOLT_SHADE
            else:
                colour = BOLT_OFF
            img.putpixel((x, y), tone(colour, g(x, y), 0.5))


def gauge(charge, size=GW, panel=PANEL, floor=FLOOR, body=BODY, cell_rows=CELL_ROWS, bolts=True, name='ba_gauge'):
    img = Image.new('RGBA', (size, size))
    ox, oy = window(STEEL_FIELD, name, 0)

    def g(x, y):
        return STEEL_FIELD[oy + y][ox + x]
    px0, py0, px1, py1 = panel
    fx0, fy0, fx1, fy1 = floor
    for y in range(py0, py1 + 1):
        for x in range(px0, px1 + 1):
            if x in (px0, px1) or y in (py0, py1):
                # the recess's edge into the plate
                img.putpixel((x, y), steel(grained(cz.DEEP + 4, g(x, y), 1.2)))
            elif fx0 - 1 <= x <= fx1 + 1 and fy0 - 1 <= y <= fy1 + 1:
                if fx0 <= x <= fx1 and fy0 <= y <= fy1:
                    # the floor: dark steel, darker under the top lip and down the left
                    shadow = x == fx0 or y == fy0
                    img.putpixel((x, y), steel(grained(26 if shadow else 34, g(x, y), 0.6)))
                else:
                    # the inner lips, inverted (it's a recess): top and left shaded, bottom and right lit
                    lit = x == fx1 + 1 or y == fy1 + 1
                    img.putpixel((x, y), steel(grained(120 if lit else 47, g(x, y))))
            else:
                # the hazard frame: diagonal stripes, 2 px
                stripe = ((x + y) // 2) % 2 == 0
                img.putpixel((x, y), tone(HAZARD if stripe else HAZARD_DARK, g(x, y), 0.6))
    # The battery: a steel casing (lit top and left, dark bottom and right), its nub, four cells inside.
    bx0, by0, bx1, by1 = body
    nub = range(bx0 + 2, bx1 - 1)
    for x in nub:
        img.putpixel((x, by0 - 1), steel(grained(156 if x == nub[0] else 120, g(x, by0 - 1), 0.5)))
    for y in range(by0, by1 + 1):
        for x in range(bx0, bx1 + 1):
            if y == by0 or x == bx0:
                lum = 120
            elif y == by1 or x == bx1:
                lum = 60
            else:
                lum = None
            if lum is not None:
                img.putpixel((x, y), steel(grained(lum, g(x, y))))
            else:
                img.putpixel((x, y), tone(FE_FLOOR, g(x, y), 0.5))
    for i, (r0, r1) in enumerate(cell_rows):
        on = i < charge
        for y in range(r0, r1 + 1):
            for x in range(bx0 + 1, bx1):
                if on:
                    colour = FE_LIT if (y == r0 or x == bx0 + 1) else FE
                else:
                    colour = FE_FACE if y == r0 else FE_SHADE
                img.putpixel((x, y), tone(colour, g(x, y), 0.4))
    if bolts:
        bolt(img, fx0 + 1, False, charge > 0, g)
        bolt(img, fx1 - 4, False, charge > 0, g)
    return img


def controller_unformed():
    # A loose controller: a small dark battery in a recess on the plate, inside the frame.
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'ba_controller', 0)
    small_rivet(img, 2, 2, g)
    small_rivet(img, 13, 2, g)
    strap_rows(img, g)
    pic = gauge(0, size=16, panel=(3, 2, 12, 12), floor=(5, 4, 10, 10), body=(6, 5, 9, 10),
                cell_rows=[(9, 9), (8, 8), (7, 7), (6, 6)], bolts=False, name='ba_controller_gauge')
    img.alpha_composite(pic)
    return framed(img, 'ba_controller')


def main():
    for variant in range(GRAIN_VARIANTS):
        s = cz.suffix(variant)
        plate(variant).save(os.path.join(TEX, 'plate' + s + '.png'))
        top(variant).save(os.path.join(TEX, 'top' + s + '.png'))
    beam().save(os.path.join(TEX, 'beam.png'))
    Image.open(os.path.join(CTM, 'column_beam_shadow.png')).save(os.path.join(TEX, 'beam_shadow.png'))
    framed(plate(0), 'ba_casing').save(os.path.join(TEX, 'casing.png'))
    framed(top(0), 'ba_casing_top').save(os.path.join(TEX, 'casing_top.png'))
    for charge in range(5):
        # The formed controller's own face is the plate: the gauge (drawn over it and its neighbours) is the display.
        plate(0).save(os.path.join(TEX, 'controller_%d.png' % charge))
        gauge(charge).save(os.path.join(TEX, 'gauge_%d.png' % charge))
    controller_unformed().save(os.path.join(TEX, 'controller_unformed.png'))
    # The formed models list the grain versions, the grained beam and the gauge.
    for name in ['casing_formed'] + ['controller_formed_%d' % c for c in range(5)]:
        path = os.path.join(MODELS, name + '.json')
        with open(path) as f:
            model = json.load(f)
        textures = model['textures']
        textures['beam'] = 'arcforge:block/battery_array/beam'
        for variant in range(1, GRAIN_VARIANTS):
            textures['base' + cz.suffix(variant)] = 'arcforge:block/battery_array/plate' + cz.suffix(variant)
            textures['top' + cz.suffix(variant)] = 'arcforge:block/battery_array/top' + cz.suffix(variant)
        for charge in range(5):
            textures['gauge_%d' % charge] = 'arcforge:block/battery_array/gauge_%d' % charge
        with open(path, 'w') as f:
            json.dump(model, f, indent=2)
            f.write('\n')


if __name__ == '__main__':
    main()
