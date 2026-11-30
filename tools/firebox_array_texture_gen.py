#!/usr/bin/env python3
# The Firebox Array's textures under the large model texturing rules (docs/TEXTURE_STYLE.md, "Large model texturing"
# and "Firebox Array"), as the Carbonizer's (tools/carbonizer_texture_gen.py, whose grain this uses): the machine
# steel's brushed grain on every steel face, no lit / shade split, and every strap, lip, rivet strip and brick carrying a
# step of the same grain, so nothing is a flat line.
#
# - plate (the walls, ConnectedModel "firebox_array" "base"): the original design kept: a field with two rivets, the
#   heat strap (a deep line, two courses of furnace brick, a lit lip) and the riveted bottom strap that sections the
#   wall block by block.
# - top (roof and floor), beam (the outer edges' 2 px beam, with the column beam's soft shadow), casing / casing_top
#   (a loose casing: the plate or the top inside a bevelled frame), lining (the firebrick inside, drawn by the renderer).
# - mouth / mouth_on (32x32, ConnectedModel draws it centred on the formed controller: its block and half of each block
#   round it, so on a 3x3 wall it sits dead in the middle): a large arched fire mouth set into the wall: a ring of brick voussoirs in a
#   deep outline over a brick hearth, the firebox inside with a bed of coals and its soot back wall (idle), or (on, 8
#   frames) the coals glowing, the back wall red-hot and two of the Firebox's flames rising inside it. Clear elsewhere,
#   so the wall's grain and straps show round it.
# - controller / controller_on: the formed controller's own face behind the mouth (the plate); controller_unformed: a
#   loose controller, a one-block arch of the same make inside the frame.
#
# Grain never repeats block by block: plate and top come in GRAIN_VARIANTS versions (name, name_v1 ...), which the
# formed models list as base_v<k> / top_v<k> and ConnectedModel picks by position.
#
# Run from the repository root: python3 tools/firebox_array_texture_gen.py
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import carbonizer_texture_gen as cz  # noqa: E402  (its grain, ramp and helpers)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/firebox_array')
CTM = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/ctm')
MODELS = os.path.join(ROOT, 'src/main/resources/assets/arcforge/models/block/firebox_array')
GRAIN_VARIANTS = 4

steel, grained, window, FIELD, STEEL_FIELD = cz.steel, cz.grained, cz.window, cz.FIELD, cz.STEEL_FIELD
# The furnace brick (TEXTURE_STYLE accent row): face, shade, mortar; and the bricks' lit top edge.
BRICK, BRICK_SHADE, MORTAR, BRICK_LIT = (0x55, 0x3F, 0x34), (0x3A, 0x2C, 0x23), (0x2B, 0x21, 0x1B), (0x6A, 0x50, 0x42)
# The fire: coals (dark and glowing), the red-hot back wall (the Carbonizer's), soot.
COAL = [(0x1A, 0x1C, 0x1F), (0x2B, 0x2F, 0x34), (0x3A, 0x3D, 0x42)]
COAL_LIT = [(0x7A, 0x1B, 0x0A), (0xC7, 0x3A, 0x0E), (0xF2, 0x6A, 0x16), (0xFF, 0xB0, 0x2E)]


def tone(rgb, g, strength=1.0):
    # A coloured tone (brick, coal, fire wall) stepped by the grain, as grained() steps a steel luminance.
    step = (FIELD[g] - 67.5) * strength * 0.8
    return tuple(max(0, min(255, round(c + step))) for c in rgb) + (255,)


def field(img, name, variant, rows=range(16), cols=range(16)):
    ox, oy = window(STEEL_FIELD, name, variant)
    for y in rows:
        for x in cols:
            img.putpixel((x, y), steel(FIELD[STEEL_FIELD[oy + y][ox + x]]))
    return lambda x, y: STEEL_FIELD[oy + y][ox + x]


def small_rivet(img, x, y, g):
    # The plate's own 1 px rivet heads with their shadow, as the original.
    img.putpixel((x, y), steel(grained(156, g(x, y), 0.5)))
    img.putpixel((x + (1 if x < 8 else -1), y + 1), steel(grained(47, g(x, y + 1))))


def brick_course(img, y, g, offset):
    # One course of furnace brick, 4 px bricks with a mortar joint, offset by half a brick on alternate courses.
    for x in range(16):
        joint = (x + offset) % 4 == 0
        colour = MORTAR if joint else (BRICK if y % 2 == 1 else BRICK_SHADE)
        img.putpixel((x, y), tone(colour, g(x, y)))


def strap_rows(img, g, x_range=range(16)):
    # The bottom strap that sections the wall: a lit lip, the rivet strip, the deep seam.
    for x in x_range:
        img.putpixel((x, 13), steel(grained(92, g(x, 13))))
        phase = x % 4
        lum = 156 if phase == 1 else 47 if phase == 2 else 60
        img.putpixel((x, 14), steel(grained(lum, g(x, 14), 0.4 if phase == 1 else 0.8)))
        img.putpixel((x, 15), steel(grained(cz.DEEP + 4, g(x, 15), 1.2)))


def heat_strap(img, g, x_range=range(16)):
    for x in x_range:
        img.putpixel((x, 4), steel(grained(cz.DEEP + 4, g(x, 4), 1.2)))
        img.putpixel((x, 7), steel(grained(120, g(x, 7))))
    for x in x_range:
        for y, offset in ((5, 0), (6, 2)):
            joint = (x + offset) % 4 == 0
            colour = MORTAR if joint else (BRICK if y == 5 else BRICK_SHADE)
            img.putpixel((x, y), tone(colour, g(x, y)))


def plate(variant):
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'fb_plate', variant)
    small_rivet(img, 2, 2, g)
    small_rivet(img, 13, 2, g)
    heat_strap(img, g)
    strap_rows(img, g)
    return img


def top(variant):
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'fb_top', variant)
    for x, y in ((2, 2), (13, 2)):
        small_rivet(img, x, y, g)
    for x, y in ((2, 13), (13, 13)):
        img.putpixel((x, y), steel(grained(156, g(x, y), 0.5)))
        img.putpixel((x + (1 if x < 8 else -1), y - 1), steel(grained(47, g(x, y - 1))))
    return img


def beam():
    # The outer edges' beam: a lit row over a mid row, both in the grain (the rest clear, as the column beam).
    img = Image.new('RGBA', (16, 16))
    for x, lum in enumerate(cz.edge_strip('fb_beam0', 0, 16, 120)):
        img.putpixel((x, 0), steel(lum))
    for x, lum in enumerate(cz.edge_strip('fb_beam1', 0, 16, 92)):
        img.putpixel((x, 1), steel(lum))
    return img


def framed(img, name):
    # A loose block's frame: lit top and left (two rows), dark bottom and right, shaded corners; edges with a faint
    # grain of their own.
    out = img.copy()
    for i, lum in enumerate(cz.edge_strip(name + 't', 0, 16, 120)):
        out.putpixel((i, 0), steel(lum))
        out.putpixel((0, i), steel(lum))
    for i, lum in enumerate(cz.edge_strip(name + 'm', 0, 15, 92)):
        out.putpixel((i + 1, 1), steel(lum))
        out.putpixel((1, i + 1), steel(lum))
    for i, lum in enumerate(cz.edge_strip(name + 'd', 0, 15, 47)):
        out.putpixel((i + 1, 14), steel(lum))
        out.putpixel((14, i + 1), steel(lum))
    for i in range(16):
        out.putpixel((i, 15), steel(cz.DEEP))
        out.putpixel((15, i), steel(cz.DEEP))
    out.putpixel((15, 0), steel(60))
    out.putpixel((0, 15), steel(60))
    return out


def lining():
    # The firebrick inside: the original bricks, each pixel stepped by the grain.
    src = Image.open(os.path.join(TEX, 'lining.png')).convert('RGBA') if not os.path.exists(os.path.join(SOURCES, 'lining.png')) \
        else Image.open(os.path.join(SOURCES, 'lining.png')).convert('RGBA')
    out = src.copy()
    ox, oy = window(STEEL_FIELD, 'fb_lining', 0)
    for y in range(16):
        for x in range(16):
            p = src.getpixel((x, y))
            out.putpixel((x, y), tone(p[:3], STEEL_FIELD[oy + y][ox + x], 1.2))
    return out


SOURCES = os.path.join(ROOT, 'tools/firebox_array_sources')

# --- The controller's fire mouth ---

# The mouth (inside the arch) and the arch's outer edge, as row spans (x from, to inclusive).
MOUTH = {3: (6, 9), 4: (5, 10)} | {y: (4, 11) for y in range(5, 12)}
ARCH = {1: (4, 11), 2: (2, 13), 3: (2, 13)} | {y: (1, 14) for y in range(4, 12)}
HEARTH = 12  # the brick sill across the mouth's foot
CENTRE = (7.5, 9.0)


def in_span(spans, x, y):
    return y in spans and spans[y][0] <= x <= spans[y][1]


def controller(lit, frame_flames=None):
    img = Image.new('RGBA', (16, 16))
    g = field(img, 'fb_controller', 0)
    # The wall's straps carry on up to the arch on both sides, so the mouth is set into the wall.
    heat_strap(img, g, x_range=(0, 15))
    strap_rows(img, g)
    for y in range(1, HEARTH + 1):
        for x in range(16):
            if y < HEARTH and not in_span(ARCH, x, y):
                continue
            if y == HEARTH:
                if not 1 <= x <= 14:
                    continue
                # The hearth: one course of brick, its top lit.
                joint = x % 4 == 2
                img.putpixel((x, y), tone(MORTAR if joint else BRICK_LIT, g(x, y)))
                continue
            if in_span(MOUTH, x, y):
                continue
            # The voussoirs: a mortar joint every 30 degrees round the mouth's centre, the ring's outer pixel deep (the
            # recess into the plate), its inner pixel lit below and shaded above (the mouth's lips).
            outer = not in_span(ARCH, x - 1, y) or not in_span(ARCH, x + 1, y) or not in_span(ARCH, x, y - 1)
            angle = math.degrees(math.atan2(CENTRE[1] - y, x - CENTRE[0])) % 180
            joint = abs((angle + 15) % 30 - 15) < 4.5 and y < 10
            if outer:
                img.putpixel((x, y), steel(grained(cz.DEEP + 4, g(x, y), 1.2)))
            elif joint:
                img.putpixel((x, y), tone(MORTAR, g(x, y)))
            else:
                lit_edge = not in_span(ARCH, x, y - 1) or not in_span(ARCH, x - 1, y)
                img.putpixel((x, y), tone(BRICK_LIT if lit_edge else BRICK, g(x, y)))
    # Inside the mouth: the back wall (soot, or red-hot while it burns), shadowed under the arch and down its left; the
    # bed of coals on the hearth (rows 9-11).
    fx, fy = window(cz.RED_FIELD if lit else cz.SOOT_FIELD, 'fb_mouth', 0)
    wall_field = cz.RED_FIELD if lit else cz.SOOT_FIELD
    wall_tones = cz.RED if lit else cz.SOOT
    for y, (x0, x1) in MOUTH.items():
        for x in range(x0, x1 + 1):
            gi = wall_field[fy + y][fx + x]
            if y >= 9:
                # coals: lumps lit on top, every other one in the deeper tone
                lump = ((x + (y % 2) * 2) // 2) % 2
                if lit:
                    colour = COAL_LIT[min(3, 1 + lump + (1 if y == 9 else 0))] if y < 11 else COAL_LIT[lump]
                else:
                    colour = COAL[min(2, lump + (1 if y == 9 else 0))]
                img.putpixel((x, y), tone(colour, gi, 0.8))
                continue
            shadow = x == x0 or not in_span(MOUTH, x, y - 1)
            colour = (cz.RED_SHADOW if lit else cz.SOOT_SHADOW) if shadow else wall_tones[gi]
            img.putpixel((x, y), cz.hexrgb(colour))
    if frame_flames is not None:
        # The Firebox's flame, its foot on the coals: rows 7-15 of the flame frame land on rows 3-11 of the mouth.
        for y, (x0, x1) in MOUTH.items():
            for x in range(x0, x1 + 1):
                p = frame_flames.getpixel((x, y + 4))
                if p[3] > 0:
                    img.putpixel((x, y), p)
    return img


# The big mouth (32 x 32 px, its centre the controller's centre): the opening's and the arch's half-widths by row round
# the centre line x 16; the arches spring at row 14 (semi-elliptical above it); the hearth (rows 25-26) under them. The
# whole (x 1-30, rows 5-26) is centred on the picture both ways.
MW, MH = 32, 32
SPRING, HEARTH_TOP = 14, 25
INNER_W, INNER_TOP, OUTER_W, OUTER_TOP = 10.0, 9, 15.0, 5


def half_width(y, w, top):
    if y < top:
        return -1.0
    if y >= SPRING:
        return w
    t = (SPRING - y) / (SPRING - top + 0.5)
    return w * math.sqrt(max(0.0, 1 - t * t))


def in_opening(x, y):
    return y < HEARTH_TOP and abs(x + 0.5 - 16) <= half_width(y, INNER_W, INNER_TOP)


def in_arch(x, y):
    return y < HEARTH_TOP and abs(x + 0.5 - 16) <= half_width(y, OUTER_W, OUTER_TOP)


def mouth(lit, flames=None, frame=0):
    img = Image.new('RGBA', (MW, MH))
    ox, oy = window(STEEL_FIELD, 'fb_mouth_ring', 0)

    def g(x, y):
        return STEEL_FIELD[oy + y][ox + x]
    for y in range(MH):
        for x in range(MW):
            if y in (HEARTH_TOP, HEARTH_TOP + 1) and 16 - OUTER_W <= x < 16 + OUTER_W:
                # The hearth: two courses of brick, the top one lit.
                joint = (x + (0 if y == HEARTH_TOP else 2)) % 4 == 0
                img.putpixel((x, y), tone(MORTAR if joint else (BRICK_LIT if y == HEARTH_TOP else BRICK_SHADE), g(x, y)))
                continue
            if not in_arch(x, y) or in_opening(x, y):
                continue
            outer = not in_arch(x - 1, y) or not in_arch(x + 1, y) or not in_arch(x, y - 1)
            if outer:
                img.putpixel((x, y), steel(grained(cz.DEEP + 4, g(x, y), 1.2)))
                continue
            # Voussoirs: a mortar joint every 15 degrees round the mouth's centre (radial), and on the jambs below the
            # spring line a joint every 3 rows; each stone lit along its outer (upper-left) side.
            if y < SPRING:
                angle = math.degrees(math.atan2(SPRING - y, x + 0.5 - 16)) % 180
                joint = abs((angle + 7.5) % 15 - 7.5) < 2.2
            else:
                joint = (y - SPRING) % 3 == 2
            inner = in_opening(x - 1, y) or in_opening(x + 1, y) or in_opening(x, y + 1)
            if joint:
                colour = MORTAR
            elif inner:
                colour = BRICK_SHADE
            else:
                colour = BRICK_LIT if (not in_arch(x, y - 2) or not in_arch(x - 2, y)) else BRICK
            img.putpixel((x, y), tone(colour, g(x, y)))
    # Inside: the back wall (soot, or red-hot while it burns), shadowed under the arch and down its left side; the bed
    # of coals on the hearth (rows 21-24).
    field_ = cz.RED_FIELD if lit else cz.SOOT_FIELD
    wall_tones = cz.RED if lit else cz.SOOT
    fx, fy = window(field_, 'fb_mouth_wall', 0)
    for y in range(MH):
        for x in range(MW):
            if not in_opening(x, y):
                continue
            gi = field_[fy + y][fx + x]
            if y >= 21:
                lump = ((x + (y % 2) * 2) // 3) % 2
                if lit:
                    colour = COAL_LIT[min(3, 1 + lump + (1 if y == 21 else 0))] if y < 24 else COAL_LIT[lump]
                else:
                    colour = COAL[min(2, lump + (1 if y == 21 else 0))]
                img.putpixel((x, y), tone(colour, gi, 0.8))
                continue
            shadow = not in_opening(x, y - 1) or not in_opening(x - 1, y)
            colour = (cz.RED_SHADOW if lit else cz.SOOT_SHADOW) if shadow else wall_tones[gi]
            img.putpixel((x, y), cz.hexrgb(colour))
    if flames is not None:
        # Two of the Firebox's flames side by side, a few frames apart, their feet in the coals (flame row 15 at row 23).
        frames = flames.size[1] // 16
        for x_off, f in ((5, frame), (12, frame + 3)):
            src = flames.crop((0, (f % frames) * 16, 16, (f % frames) * 16 + 16))
            for fy_ in range(16):
                for fx_ in range(16):
                    p = src.getpixel((fx_, fy_))
                    x, y = x_off + fx_, fy_ + 8
                    if p[3] > 0 and 0 <= x < MW and 0 <= y < MH and in_opening(x, y):
                        img.putpixel((x, y), p)
    return img


def main():
    os.makedirs(SOURCES, exist_ok=True)
    if not os.path.exists(os.path.join(SOURCES, 'lining.png')):
        Image.open(os.path.join(TEX, 'lining.png')).save(os.path.join(SOURCES, 'lining.png'))
    for variant in range(GRAIN_VARIANTS):
        s = cz.suffix(variant)
        plate(variant).save(os.path.join(TEX, 'plate' + s + '.png'))
        top(variant).save(os.path.join(TEX, 'top' + s + '.png'))
    beam().save(os.path.join(TEX, 'beam.png'))
    Image.open(os.path.join(CTM, 'column_beam_shadow.png')).save(os.path.join(TEX, 'beam_shadow.png'))
    framed(plate(0), 'fb_casing').save(os.path.join(TEX, 'casing.png'))
    framed(top(0), 'fb_casing_top').save(os.path.join(TEX, 'casing_top.png'))
    lining().save(os.path.join(TEX, 'lining.png'))
    # The formed controller's own face is the plate: the mouth (drawn over it and its neighbours) makes the opening.
    plate(0).save(os.path.join(TEX, 'controller.png'))
    plate(0).save(os.path.join(TEX, 'controller_on.png'))
    with open(os.path.join(TEX, 'controller_on.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 2}}, f, indent=2)
        f.write('\n')
    framed(controller(False), 'fb_controller').save(os.path.join(TEX, 'controller_unformed.png'))
    flames = Image.open(os.path.join(TEX, 'flame.png')).convert('RGBA')
    mouth(False).save(os.path.join(TEX, 'mouth.png'))
    frames = flames.size[1] // 16
    sheet = Image.new('RGBA', (MW, MH * frames))
    for f in range(frames):
        sheet.paste(mouth(True, flames, f), (0, f * MH))
    sheet.save(os.path.join(TEX, 'mouth_on.png'))
    with open(os.path.join(TEX, 'mouth_on.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 2, 'width': MW, 'height': MH}}, f, indent=2)
        f.write('\n')
    # The formed models list the grain versions and the grained beam.
    for name in ('casing_formed', 'controller_formed', 'controller_formed_on'):
        path = os.path.join(MODELS, name + '.json')
        with open(path) as f:
            model = json.load(f)
        textures = model['textures']
        textures['beam'] = 'arcforge:block/firebox_array/beam'
        textures['mouth'] = 'arcforge:block/firebox_array/mouth'
        textures['mouth_on'] = 'arcforge:block/firebox_array/mouth_on'
        for variant in range(1, GRAIN_VARIANTS):
            textures['base' + cz.suffix(variant)] = 'arcforge:block/firebox_array/plate' + cz.suffix(variant)
            textures['top' + cz.suffix(variant)] = 'arcforge:block/firebox_array/top' + cz.suffix(variant)
        with open(path, 'w') as f:
            json.dump(model, f, indent=2)
            f.write('\n')


if __name__ == '__main__':
    main()
