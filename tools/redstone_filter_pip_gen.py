#!/usr/bin/env python3
# The Conduit Filter's redstone pip (docs/TEXTURE_STYLE.md, "Redstone filter and Redstone Link"):
# - block/conduit/filter_pip.png (4x4): the pip bump on the filter sleeve. Columns 0-1 open (lit redstone red), 2-3
#   closed (dark); row 0 its top (lit, shade), rows 1-3 its sides.
# - item/conduit_filter_pip.png (16x16): the overlay on the filter item: a 2x1 LED beside the list LED, lit red over
#   a dark socket, the same size and place pattern as the list LED (x 4-5, row 11), at x 10-11.
from PIL import Image
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures')
LIT, MID, DARK, DEEP = (0xFF, 0x85, 0x77, 255), (0xE5, 0x48, 0x3C, 255), (0x8E, 0x23, 0x1C, 255), (0x4A, 0x12, 0x0E, 255)

pip = Image.new('RGBA', (4, 4))
for y in range(4):
    # open: top lit / shade, sides mid / dark; closed: top dark / deep, sides deep
    pip.putpixel((0, y), LIT if y == 0 else MID)
    pip.putpixel((1, y), MID if y == 0 else DARK)
    pip.putpixel((2, y), DARK if y == 0 else DEEP)
    pip.putpixel((3, y), DEEP)
pip.save(os.path.join(ROOT, 'block', 'conduit', 'filter_pip.png'))

item = Image.new('RGBA', (16, 16))
item.putpixel((10, 11), LIT)
item.putpixel((11, 11), DARK)
item.save(os.path.join(ROOT, 'item', 'conduit_filter_pip.png'))
