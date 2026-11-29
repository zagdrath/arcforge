#!/usr/bin/env python3
# The Redstone Link's GUI background, textures/gui/container/redstone_link.png (176x166 on a 256x256 sheet): the house
# frame (its rows copied from the Quantum Tunnel's), the name field's recess, the channel list's recess and the read-out's
# recess. Buttons, the list's rows and the text are drawn by RedstoneLinkScreen.
from PIL import Image
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures', 'gui', 'container')
W, H = 176, 166
LIP_DARK, FILL, LIP_LIT = (0x0E, 0x0E, 0x0E, 255), (0x1F, 0x1F, 0x1F, 255), (0x5C, 0x5C, 0x5C, 255)

src = Image.open(os.path.join(ROOT, 'quantum_tunnel.png')).convert('RGBA')
out = Image.new('RGBA', (256, 256))
# The frame: its top rows, a body row repeated, its bottom rows.
for y in range(4):
    out.paste(src.crop((0, y, W, y + 1)), (0, y))
for y in range(4, H - 5):
    out.paste(src.crop((0, 46, W, 47)), (0, y))
for i in range(5):
    out.paste(src.crop((0, 225 + i, W, 226 + i)), (0, H - 5 + i))


def recess(x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if y == y0 and x < x1 or x == x0 and y < y1:
                c = LIP_DARK
            elif y == y1 or x == x1:
                c = LIP_LIT
            else:
                c = FILL
            out.putpixel((x, y), c)


recess(7, 29, 100, 45)     # the name field
recess(7, 51, 169, 108)    # the channel list (5 rows of 11)
recess(7, 112, 169, 137)   # the read-out (two lines)
out.save(os.path.join(ROOT, 'redstone_link.png'))
