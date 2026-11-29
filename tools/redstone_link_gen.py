#!/usr/bin/env python3
# The Redstone Link (docs/TEXTURE_STYLE.md, "Redstone filter and Redstone Link"): its UV-unwrapped sheet
# block/redstone_link/link.png (32x32), its four models (sender / receiver x unlit / lit), the blockstate (face x
# facing x mode x lit, turned as a lever's) and the item model (the receiver, unlit).
#
# Built standing on the floor with its antenna toward +z (south), as vanilla builds a lever: the blockstate turns it
# (y for facing; x 90 on a wall, where +z becomes up, so the antenna stands at the top; x 180 on a ceiling).
# - a 10x10 steel plate, 2 px, on the face;
# - a 2 px rim on it, 1 px high, round a recessed 6x6 face panel (so the whole is 3 px deep): bevel lit top left and dark
#   bottom right, a rivet in each corner;
# - the panel: the Link row's unlit glass with an arrow in the Link purple: toward the antenna (outward) on a sender,
#   away from it (inward) on a receiver;
# - a 1 px antenna rod on the rim's far edge, up 5 px, with a 2x2x2 tip: dark red at 0, lit redstone red (emissive)
#   while it sends or receives a signal.
import json
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'arcforge')


def rgb(h):
    return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16), 255)


DEEP, DARK, SHADE, FACE_SHADE, FACE, MID, LIT, RIVET = map(rgb, ['#16181B', '#2B2F34', '#383C42', '#40454C', '#474C53', '#575D65', '#727982', '#959DA6'])
GLASS, P_DARK, P_MID, P, P_HI = map(rgb, ['#1E0E3E', '#2E1660', '#4A3CB4', '#636CD0', '#7C9CEC'])
R_LIT, R_MID, R_DARK, R_DEEP = map(rgb, ['#FF8577', '#E5483C', '#8E231C', '#4A120E'])

sheet = Image.new('RGBA', (32, 32))


def fill(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            sheet.putpixel((x, y), c)


# Plate tops (10x10, only the middle 6x6 shows, the panel): sender at (0,0), receiver at (10,0). Texture top = toward
# the antenna (the models flip the up face's v so it does).
UP_ARROW = ['..##..', '.####.', '######', '..##..', '..##..', '......']
DOWN_ARROW = ['......', '..##..', '..##..', '######', '.####.', '..##..']
for ox, arrow in ((0, UP_ARROW), (10, DOWN_ARROW)):
    fill(ox, 0, ox + 10, 10, GLASS)
    # the panel's floor: a darker line under its top lip and down its left side (recessed)
    for i in range(10):
        sheet.putpixel((ox + i, 2), P_DARK)
        sheet.putpixel((ox + 2, i), P_DARK)
    for r, row in enumerate(arrow):
        for c, ch in enumerate(row):
            if ch == '#':
                # lit on its top-left pixels, shaded on its right column
                above = r == 0 or arrow[r - 1][c] != '#'
                left = c == 0 or row[c - 1] != '#'
                right = c == 5 or row[c + 1] != '#'
                col = P_HI if (above and left) else P_MID if right else P
                sheet.putpixel((ox + 2 + c, 2 + r), col)

# The rim's top (10x10 frame, 2 px wide): bevel, face, rivets.
for y in range(10):
    for x in range(10):
        if x in (2, 3, 4, 5, 6, 7) and y in (2, 3, 4, 5, 6, 7):
            continue
        if y == 0 or x == 0:
            c = LIT
        elif y == 9 or x == 9:
            c = DEEP
        elif y == 8 or x == 8:
            c = DARK
        else:
            c = FACE if x < 6 else FACE_SHADE
        sheet.putpixel((x, 10 + y), c)
for (x, y) in ((1, 1), (8, 1), (1, 8), (8, 8)):
    sheet.putpixel((x, 10 + y), RIVET)
sheet.putpixel((0, 19), SHADE)
sheet.putpixel((9, 10), SHADE)
# Plate sides (10x2) at (20,0): mid over dark. Rim sides (10x1) at (20,2): lit. The rim's inner faces (6x1): the far and
# left walls of the recess in shadow (20,3), the near and right walls lit (20,4).
fill(20, 0, 30, 1, MID)
fill(20, 1, 30, 2, DARK)
fill(20, 2, 30, 3, LIT)
fill(20, 3, 26, 4, DEEP)
fill(20, 4, 26, 5, LIT)
# The plate's underside (10x10) at (10,10): dark.
fill(10, 10, 20, 20, DARK)
# Antenna rod (1x5): lit column (30,0), shaded column (31,0); its top (30,5).
fill(30, 0, 31, 5, RIVET)
fill(31, 0, 32, 5, MID)
sheet.putpixel((30, 5), LIT)
# Tip (2x2 faces): unlit at (20,8) top / (20,10) side; lit at (22,8) / (22,10).
for ox, top, side in ((20, (R_DARK, R_DEEP), (R_DEEP, R_DEEP)), (22, (R_LIT, R_MID), (R_MID, R_DARK))):
    sheet.putpixel((ox, 8), top[0]); sheet.putpixel((ox + 1, 8), top[1])
    sheet.putpixel((ox, 9), top[1]); sheet.putpixel((ox + 1, 9), top[1])
    sheet.putpixel((ox, 10), side[0]); sheet.putpixel((ox + 1, 10), side[0])
    sheet.putpixel((ox, 11), side[1]); sheet.putpixel((ox + 1, 11), side[1])

os.makedirs(os.path.join(ASSETS, 'textures', 'block', 'redstone_link'), exist_ok=True)
sheet.save(os.path.join(ASSETS, 'textures', 'block', 'redstone_link', 'link.png'))


def faces(up=None, down=None, side=None, ns=None, ew=None, inner=None):
    f = {}
    if up: f['up'] = {'texture': '#link', 'uv': up}
    if down: f['down'] = {'texture': '#link', 'uv': down}
    for k, v in (('north', ns or side), ('south', ns or side), ('east', ew or side), ('west', ew or side)):
        if v:
            f[k] = {'texture': '#link', 'uv': v}
    return f


def model(sender, lit):
    px = 0 if sender else 10
    els = []
    # the plate (its up face turned 180 degrees, so the texture's top is toward the antenna at +z and its left toward +x:
    # on a wall, where +z is up, the texture reads upright with its lit edges at the top left)
    els.append({'from': [3, 0, 3], 'to': [13, 2, 13], 'faces': {
        'up': {'texture': '#link', 'uv': [px + 10, 10, px, 0]},
        'down': {'texture': '#link', 'uv': [10, 10, 20, 20], 'cullface': 'down'},
        'north': {'texture': '#link', 'uv': [20, 0, 30, 2]}, 'south': {'texture': '#link', 'uv': [20, 0, 30, 2]},
        'east': {'texture': '#link', 'uv': [20, 0, 30, 2]}, 'west': {'texture': '#link', 'uv': [20, 0, 30, 2]}}})
    # the rim: four bars round the 6x6 panel (x 5-11, z 5-11); up faces cut from the rim's 10x10 top (turned too)
    def rim(x0, z0, x1, z1, inner_face, inner_uv):
        u0, u1 = 13 - x1, 13 - x0
        v0, v1 = 10 + (13 - z1), 10 + (13 - z0)
        f = {'up': {'texture': '#link', 'uv': [u1, v1, u0, v0]}}
        for side in ('north', 'south', 'east', 'west'):
            f[side] = {'texture': '#link', 'uv': [20, 2, 20 + (x1 - x0 if side in ('north', 'south') else z1 - z0), 3]}
        if inner_face:
            f[inner_face] = {'texture': '#link', 'uv': inner_uv}
        return {'from': [x0, 2, z0], 'to': [x1, 3, z1], 'faces': f}
    # the far bar (+z, by the antenna) faces the panel toward north: the recess's far wall, in shadow (as a top lip);
    # the near bar's wall is lit; the +x bar's wall (the left one, seen on a wall) in shadow, the -x bar's lit.
    els.append(rim(3, 11, 13, 13, 'north', [20, 3, 26, 4]))
    els.append(rim(3, 3, 13, 5, 'south', [20, 4, 26, 5]))
    els.append(rim(3, 5, 5, 11, 'east', [20, 4, 26, 5]))
    els.append(rim(11, 5, 13, 11, 'west', [20, 3, 26, 4]))
    # the antenna rod, on the far bar
    els.append({'from': [10.5, 3, 11.5], 'to': [11.5, 8, 12.5], 'faces': {
        'north': {'texture': '#link', 'uv': [30, 0, 31, 5]}, 'west': {'texture': '#link', 'uv': [30, 0, 31, 5]},
        'south': {'texture': '#link', 'uv': [31, 0, 32, 5]}, 'east': {'texture': '#link', 'uv': [31, 0, 32, 5]}}})
    # the tip
    tx = 22 if lit else 20
    tip = {'from': [10, 8, 11], 'to': [12, 10, 13], 'faces': {
        'up': {'texture': '#link', 'uv': [tx, 8, tx + 2, 10]}, 'down': {'texture': '#link', 'uv': [tx, 10, tx + 2, 12]},
        'north': {'texture': '#link', 'uv': [tx, 10, tx + 2, 12]}, 'south': {'texture': '#link', 'uv': [tx, 10, tx + 2, 12]},
        'east': {'texture': '#link', 'uv': [tx, 10, tx + 2, 12]}, 'west': {'texture': '#link', 'uv': [tx, 10, tx + 2, 12]}}}
    if lit:
        tip['light_emission'] = 15
    els.append(tip)
    return {'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'link': 'arcforge:block/redstone_link/link', 'particle': 'arcforge:block/redstone_link/link'}, 'elements': els}


mdir = os.path.join(ASSETS, 'models', 'block', 'redstone_link')
os.makedirs(mdir, exist_ok=True)
for sender in (False, True):
    for lit in (False, True):
        name = ('sender' if sender else 'receiver') + ('_on' if lit else '')
        with open(os.path.join(mdir, name + '.json'), 'w') as f:
            json.dump(model(sender, lit), f, indent=2)

# Blockstate: power 0 unlit, 1-15 lit, as multipart cases (so the 16 powers don't each need a variant).
YS = {'south': 0, 'west': 90, 'north': 180, 'east': 270}
XS = {'floor': 0, 'wall': 90, 'ceiling': 180}
parts = []
for face, x in XS.items():
    for facing, y in YS.items():
        # On a wall, +z turns to up whatever the facing; the y turn faces it out of the wall (as the lever's: wall facing
        # north is x 90 with no y).
        yy = y if face != 'wall' else (YS[facing] + 180) % 360
        if face == 'ceiling':
            yy = (YS[facing] + 180) % 360
        for sender in ('false', 'true'):
            for lit in (False, True):
                name = ('sender' if sender == 'true' else 'receiver') + ('_on' if lit else '')
                apply = {'model': 'arcforge:block/redstone_link/' + name}
                if x:
                    apply['x'] = x
                if yy:
                    apply['y'] = yy
                parts.append({'when': {'face': face, 'facing': facing, 'sender': sender,
                                       'power': '|'.join(str(p) for p in range(1, 16)) if lit else '0'}, 'apply': apply})
with open(os.path.join(ASSETS, 'blockstates', 'redstone_link.json'), 'w') as f:
    json.dump({'multipart': parts}, f, indent=2)
with open(os.path.join(ASSETS, 'items', 'redstone_link.json'), 'w') as f:
    json.dump({'model': {'type': 'minecraft:model', 'model': 'arcforge:block/redstone_link/receiver'}}, f, indent=2)
