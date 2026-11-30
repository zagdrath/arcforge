#!/usr/bin/env python3
# The Carbonizer's block textures under the large model texturing rules (docs/TEXTURE_STYLE.md, "Large model texturing"
# and "Carbonizer"): no global light, every plate shading itself, and the machine steel's brushed grain at 1:1.
#
# The Carbonizer is made of block models (one per position in the structure, see CarbonizerBlock), so each face is a
# 16x16 window of a larger surface:
# - casing_<mask> (the sides and back) and top_<mask> (roof and underside): one riveted plate over the whole face of the
#   structure. A block's mask says which of its edges are the face's outer edges (1 top, 2 right, 4 bottom, 8 left);
#   only those carry the plate's 1 px lit top / left edge or dark bottom / right edge and its row of 2x2 rivets, so no
#   seam runs along the block lines inside the face. The walls keep the original casing's ribs (two to a block: a
#   two-pixel groove and a lit crest, sectioning the wall every 8 px, with a small bolt between them), and every roof
#   block keeps its louvred vent, as the original textures had; both in the grain.
# - front<3>_<top|middle|bottom>_<idle|lit>: each chamber's front is its own plate (a lit left edge, a dark right edge
#   and the darkest seam to the next chamber) round the recessed door opening (its lips inverted: shadow top and
#   left, light bottom and right). Inside, the chamber: cold soot with an ash bed and two embers (idle), or the
#   red-hot walls (lit), both a grain of their own with the recess's shading, the lit one under the flames
#   (tools/carbonizer_sources/*_flames.png, the original fire, 8 frames).
# - door<3>_<piece>: the swinging leaves (CarbonizerDoorRenderer), the original art with the grain laid over its
#   steel panels (tools/carbonizer_sources/door*.png).
#
# Grain never repeats block by block: every texture but the doors comes in GRAIN_VARIANTS versions (name, name_v1,
# ...), each a different window of the grain, and PortedModel picks one per block by its position (the models'
# "grain_variants"; this also writes the _v<k> models).
#
# Run from the repository root: python3 tools/carbonizer_texture_gen.py
import json
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/carbonizer')
MODELS = os.path.join(ROOT, 'src/main/resources/assets/arcforge/models/block/carbonizer')
BLOCKSTATE = os.path.join(ROOT, 'src/main/resources/assets/arcforge/blockstates/carbonizer.json')
SOURCES = os.path.join(ROOT, 'tools/carbonizer_sources')
GRAIN_VARIANTS = 4

# The machine steel ramp (luminance, colour), its grain tones and its edges (lit, dark, seam), as LargeModelTextureGen.
STEEL = [(24, 0x16181B), (47, 0x2B2F34), (60, 0x383C42), (68, 0x40454C), (75, 0x474C53), (92, 0x575D65), (120, 0x727982),
         (156, 0x959DA6)]
FIELD = [63, 66, 69, 72]
LIT, DARK, SEAM, DEEP = 84, 54, 37, 24
# The chamber inside: soot (idle) and red-hot refractory (lit), each four close tones from dark to light, its recess
# shadow (top and left lips) and its light (bottom and right lips).
SOOT = ['#0E0A08', '#120E0B', '#16110D', '#1A140F']
SOOT_SHADOW, SOOT_LIGHT = '#0A0706', '#221A13'
ASH = ['#140C0B', '#180F0D', '#1C1410', '#201712']
EMBER = '#5A1E14'
RED = ['#4E0D05', '#560F06', '#5E1107', '#661308']
RED_SHADOW, RED_LIGHT = '#3C0904', '#74190A'
LIP_GLOW = '#7A3A1A'


def hexrgb(h):
    return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16), 255)


def steel(lum):
    if lum <= STEEL[0][0]:
        c = STEEL[0][1]
    elif lum >= STEEL[-1][0]:
        c = STEEL[-1][1]
    else:
        for (l0, c0), (l1, c1) in zip(STEEL, STEEL[1:]):
            if lum <= l1:
                t = (lum - l0) / (l1 - l0)
                c = tuple(round(((c0 >> s) & 255) * (1 - t) + ((c1 >> s) & 255) * t) for s in (16, 8, 0))
                return c + (255,)
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, 255)


def lum_of(rgb):
    return 0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]


# --- The brushed grain (LargeModelTextureGen.grain, ported): indices 0-3 in short runs along each row, stepping one
# tone at a time, no pixel more than two steps from the one above, no lone pixel lighter or darker than all its
# neighbours, no 2x2 checkers, 68-75% of neighbouring pixels differing. ---

def brushed(seed, w, h):
    rnd = random.Random(seed)
    g = [[0] * w for _ in range(h)]
    for y in range(h):
        tone, run = 1 + rnd.randrange(2), 0
        for x in range(w):
            if run <= 0:
                tone = max(0, min(3, tone + (1 if rnd.random() < 0.5 else -1)))
                run = 1 + rnd.randrange(2)
            g[y][x] = tone
            run -= 1
    for y in range(h):
        for x in range(w):
            above = g[(y - 1) % h][x]
            g[y][x] = max(above - 2, min(above + 2, g[y][x]))
    for _ in range(3):
        for y in range(h):
            for x in range(w):
                n = (g[(y - 1) % h][x], g[(y + 1) % h][x], g[y][(x - 1) % w], g[y][(x + 1) % w])
                g[y][x] = max(min(n), min(max(n), g[y][x]))
    return g


def checkered(g):
    for y in range(len(g) - 1):
        for x in range(len(g[0]) - 1):
            if g[y][x] == g[y + 1][x + 1] and g[y][x + 1] == g[y + 1][x] and g[y][x] != g[y][x + 1]:
                return True
    return False


def differ(g):
    h, w = len(g), len(g[0])
    d = sum((g[y][x] != g[y][(x + 1) % w]) + (g[y][x] != g[(y + 1) % h][x]) for y in range(h) for x in range(w))
    return d / (2.0 * w * h)


def grain(seed, w, h):
    best, miss = None, 9.0
    for s in range(seed, seed + 400):
        g = brushed(s, w, h)
        if checkered(g):
            continue
        d = differ(g)
        if 0.68 <= d <= 0.75:
            return g
        if abs(d - 0.715) < miss:
            best, miss = g, abs(d - 0.715)
    return best or brushed(seed, w, h)


# One big field per material; each texture shows its own 16x16 window of it, picked by name and variant.
STEEL_FIELD = grain(4101, 192, 192)
SOOT_FIELD = grain(4202, 96, 96)
RED_FIELD = grain(4303, 96, 96)


def window(field, key, variant):
    rnd = random.Random(hash_str(key) * 31 + variant * 7919)
    size = len(field)
    return rnd.randrange(size - 16), rnd.randrange(size - 16)


def hash_str(s):
    h = 0
    for ch in s:
        h = (h * 131 + ord(ch)) & 0xFFFFFFF
    return h


def edge_strip(key, variant, length, lum):
    # An edge with a faint grain of its own: a step either side of its tone, in runs of 1-3 px.
    rnd = random.Random(hash_str(key) * 17 + variant)
    out, step, run = [], 0, 0
    for _ in range(length):
        if run <= 0:
            step, run = rnd.randrange(3) - 1, 1 + rnd.randrange(3)
        out.append(lum + step * 2)
        run -= 1
    return out


def rivet(img, x, y):
    img.putpixel((x, y), steel(128))
    img.putpixel((x + 1, y), steel(96))
    img.putpixel((x, y + 1), steel(96))
    img.putpixel((x + 1, y + 1), steel(47))


def rivet_positions(far_edge):
    # Heads every 4 px along an edge (2, 6, 10, 14, carrying on into the next block); a block at the plate's far end
    # ends with a corner head 2 px in from that end (2, 7, 12).
    return (2, 7, 12) if far_edge else (2, 6, 10, 14)


# The walls' ribs (the original casing's): per 8 px, a groove at x 3-4 and its lit crest at x 5; a bolt at (7, 3) / (7, 11).
RIB_TONES = {3: 60, 4: 60, 5: 92, 11: 60, 12: 60, 13: 92}


def plate(name, mask, variant, rivets=True, ribs=False):
    """A 16x16 window of a riveted plate: grain, and the plate's edges and rivets where mask says the face ends."""
    img = Image.new('RGBA', (16, 16))
    ox, oy = window(STEEL_FIELD, name, variant)
    for y in range(16):
        for x in range(16):
            lum = FIELD[STEEL_FIELD[oy + y][ox + x]]
            if ribs and x in RIB_TONES:
                # the rib's tone, carrying a softer step of the grain so it isn't a flat line
                lum = RIB_TONES[x] + round((lum - 67.5) * 0.8)
            img.putpixel((x, y), steel(lum))
    if ribs:
        for by in (3, 11):
            img.putpixel((7, by), steel(92))
            img.putpixel((8, by + 1), steel(47))
    top, right, bottom, left = mask & 1, mask & 2, mask & 4, mask & 8
    if top:
        for x, lum in enumerate(edge_strip(name + 't', variant, 16, LIT)):
            img.putpixel((x, 0), steel(lum))
    if left:
        for y, lum in enumerate(edge_strip(name + 'l', variant, 16, LIT)):
            img.putpixel((0, y), steel(lum))
    if bottom:
        for x, lum in enumerate(edge_strip(name + 'b', variant, 16, DARK)):
            img.putpixel((x, 15), steel(lum))
    if right:
        for y, lum in enumerate(edge_strip(name + 'r', variant, 16, DARK)):
            img.putpixel((15, y), steel(lum))
    # The corners where a lit edge meets a dark one take the shade between them.
    if top and right:
        img.putpixel((15, 0), steel(60))
    if bottom and left:
        img.putpixel((0, 15), steel(60))
    if rivets and ribs:
        # On a ribbed wall the rivets run only along the top and bottom edges, in the flat between the ribs (x 0 and 8;
        # 2 px in from a left end).
        for row, on in ((2, top), (12, bottom)):
            if on:
                for x in ((2, 8) if left else (0, 8)):
                    rivet(img, x, row)
    elif rivets:
        if top:
            for x in rivet_positions(right):
                rivet(img, x, 2)
        if bottom:
            for x in rivet_positions(right):
                rivet(img, x, 12)
        if left:
            for y in rivet_positions(bottom):
                rivet(img, 2, y)
        if right:
            for y in rivet_positions(bottom):
                rivet(img, 12, y)
    return img


def grained(lum, g, strength=0.6):
    # A tone that isn't the plate's field (a rib, a slat, a lip, a recess) carrying a softer step of the grain, so no
    # part of the steel is a flat line.
    return lum + round((FIELD[g] - 67.5) * strength)


def vent(img, name, variant):
    # A louvred vent recessed into the roof (x 4-11, y 4-11): its top and left lips in shadow, its bottom and right lips
    # lit, three slats inside, each a lit row over a deep row; all in the grain.
    ox, oy = window(STEEL_FIELD, name + 'vent', variant)
    for y in range(4, 12):
        for x in range(4, 12):
            if y == 4 or x == 4:
                lum = DEEP + 4
            elif y == 11 or x == 11:
                lum = LIT
            else:
                lum = 92 if (y - 5) % 2 == 0 else DEEP + 4
            img.putpixel((x, y), steel(grained(lum, STEEL_FIELD[oy + y][ox + x], 1.2)))


# --- Fronts ---

def front(name, piece, tall, lit, variant, flames=None):
    """One block of a chamber's front: its plate round the recessed opening, and the chamber inside."""
    img = Image.new('RGBA', (16, 16))
    ox, oy = window(STEEL_FIELD, 'front' + piece + ('3' if tall else ''), variant)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), steel(FIELD[STEEL_FIELD[oy + y][ox + x]]))
    is_top, is_bottom = piece == 'top', piece == 'bottom'
    # The opening: inside x 4-11; from row 4 in the top block, to row 11 in the bottom block. Its jamb (x 2-3 and 12)
    # and lintel / sill are the recess's deep sides, the right lip (x 13) and the bottom lip (row 13) lit.
    y0 = 4 if is_top else 0
    y1 = 11 if is_bottom else 15
    def g(x, y):
        return STEEL_FIELD[oy + y][ox + x]
    for y in range(2 if is_top else 0, 13 if is_bottom else 16):
        for x in range(2, 13):
            img.putpixel((x, y), steel(grained(DEEP + 4, g(x, y), 0.8)))
        img.putpixel((13, y), hexrgb(LIP_GLOW) if lit and y >= y0 else steel(grained(92, g(13, y))))
    if is_bottom:
        for x in range(2, 14):
            img.putpixel((x, 13), steel(grained(92, g(x, 13))))
    # The latch keeper on the jamb.
    ky = 6 if is_bottom else 7
    img.putpixel((2, ky), steel(120))
    img.putpixel((3, ky), steel(75))
    img.putpixel((2, ky + 1), steel(75))
    img.putpixel((3, ky + 1), steel(75))
    # The chamber.
    field = RED_FIELD if lit else SOOT_FIELD
    tones = RED if lit else SOOT
    wx, wy = window(field, 'chamber' + piece + ('3' if tall else ''), variant)
    for y in range(y0, y1 + 1):
        for x in range(4, 12):
            g = field[wy + y][wx + x]
            if not lit and is_bottom and y >= 7:
                # the ash bed, lighter on its top row
                colour = ASH[min(3, g + (1 if y == 7 else 0))]
            else:
                colour = tones[g]
            if x == 4 or (is_top and y == y0):
                colour = RED_SHADOW if lit else SOOT_SHADOW
            elif x == 11:
                colour = RED_LIGHT if lit else SOOT_LIGHT
            img.putpixel((x, y), hexrgb(colour))
    if not lit and is_bottom:
        img.putpixel((9, 9), hexrgb(EMBER))
        img.putpixel((6, 10), hexrgb(EMBER))
    # The plate's edges: lit left (and top, on the top block), dark right and bottom, the seam to the next chamber.
    for y, lum in enumerate(edge_strip('fl' + piece, variant, 16, LIT)):
        img.putpixel((0, y), steel(lum))
    for y, lum in enumerate(edge_strip('fr' + piece, variant, 16, DARK)):
        img.putpixel((14, y), steel(lum))
    for y in range(16):
        img.putpixel((15, y), steel(SEAM))
    if is_top:
        for x, lum in enumerate(edge_strip('ft', variant, 14, LIT)):
            img.putpixel((x, 0), steel(lum))
    if is_bottom:
        for x, lum in enumerate(edge_strip('fb', variant, 15, DARK)):
            img.putpixel((x, 15), steel(lum))
    if flames is None:
        return img
    # Lit: one frame per flames frame, the fire over the grain.
    frames = flames.size[1] // 16
    sheet = Image.new('RGBA', (16, 16 * frames))
    for f in range(frames):
        frame = img.copy()
        frame.alpha_composite(flames.crop((0, f * 16, 16, f * 16 + 16)))
        sheet.paste(frame, (0, f * 16))
    return sheet


# --- Doors: the original leaves with the grain laid over their steel panels ---

def door(name):
    # Every steel pixel of the leaf (face, edges, panels, frames) takes the grain: its panels' field tones a full step,
    # its edges, lips and bands a softer one. The rivet / handle highlights and the red viewport keep their tones.
    src = Image.open(os.path.join(SOURCES, name + '.png')).convert('RGBA')
    out = src.copy()
    ox, oy = window(STEEL_FIELD, name, 0)
    for y in range(16):
        for x in range(10):
            p = src.getpixel((x, y))
            if p[3] == 0 or max(p[:3]) - min(p[:3]) > 24 or lum_of(p) > 140:
                continue
            lum = lum_of(p)
            strength = 1.0 if 40 <= lum <= 72 else 0.6
            out.putpixel((x, y), steel(grained(lum, STEEL_FIELD[oy + y][ox + x], strength)))
    return out


def suffix(variant):
    return '' if variant == 0 else '_v%d' % variant


def save(img, name):
    img.save(os.path.join(TEX, name + '.png'))


def main():
    for variant in range(GRAIN_VARIANTS):
        s = suffix(variant)
        for mask in range(16):
            save(plate('casing_%d' % mask, mask, variant, ribs=True), 'casing_%d%s' % (mask, s))
            roof = plate('top_%d' % mask, mask, variant)
            vent(roof, 'top_%d' % mask, variant)
            save(roof, 'top_%d%s' % (mask, s))
        for tall, pieces in ((True, ('top', 'middle', 'bottom')), (False, ('top', 'bottom'))):
            prefix = 'front3_' if tall else 'front_'
            for piece in pieces:
                save(front(prefix + piece, piece, tall, False, variant), prefix + piece + '_idle' + s)
                flames = Image.open(os.path.join(SOURCES, prefix + piece + '_flames.png')).convert('RGBA')
                save(front(prefix + piece, piece, tall, True, variant, flames), prefix + piece + '_lit' + s)
                with open(os.path.join(TEX, prefix + piece + '_lit' + s + '.png.mcmeta'), 'w') as f:
                    json.dump({'animation': {'frametime': 2, 'interpolate': False}}, f, indent=2)
    # The unformed casing: one plate with all four edges.
    save(plate('casing', 15, 0, ribs=True), 'casing')
    for name in ('door3_top', 'door3_middle', 'door3_bottom', 'door_top', 'door_bottom'):
        save(door(name), name)
    write_models()


def write_models():
    # Each formed block model gets its grain variants (the same model, its textures' _v<k> versions), and the blockstate
    # asks PortedModel for them.
    base = [f[:-5] for f in sorted(os.listdir(MODELS)) if f.endswith('.json') and '_v' not in f and f != 'unformed.json']
    for name in base:
        with open(os.path.join(MODELS, name + '.json')) as f:
            model = json.load(f)
        for variant in range(1, GRAIN_VARIANTS):
            copy = json.loads(json.dumps(model))
            for key, tex in copy['textures'].items():
                if key != 'particle' and not tex.endswith('/casing') and '/door' not in tex:
                    copy['textures'][key] = tex + suffix(variant)
            with open(os.path.join(MODELS, name + suffix(variant) + '.json'), 'w') as f:
                json.dump(copy, f, indent=2)
    with open(BLOCKSTATE) as f:
        state = json.load(f)
    for key, value in state['variants'].items():
        if value.get('type') == 'arcforge:ported' and not value['model'].endswith('/unformed'):
            value['grain_variants'] = GRAIN_VARIANTS
    with open(BLOCKSTATE, 'w') as f:
        json.dump(state, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    main()
