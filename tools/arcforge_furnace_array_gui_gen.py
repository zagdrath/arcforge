"""The Arcforge Furnace Array's GUI background, textures/gui/container/arcforge_furnace_array.png (256x256, the panel
220x230 at its top left), drawn to ArcforgeFurnaceArrayMenu's and ArcforgeFurnaceArrayScreen's layout in the arrays' GUI
style (the Chemical Reactor Array's): the frame, recesses (dark top/left, light bottom/right), blue input slots, orange
output slots, plain inventory slots and the dark progress arrows (copied from the Chemical Reactor Array's).

    python3 tools/arcforge_furnace_array_gui_gen.py
"""
import os

from PIL import Image

GUI = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'arcforge', 'textures', 'gui', 'container')
W, H = 220, 230
PANEL = (49, 49, 49)
RECESS = ((14, 14, 14), (31, 31, 31), (92, 92, 92))
BLUE = ((30, 63, 110), (23, 34, 48), (94, 155, 232))
ORANGE = ((122, 66, 16), (42, 31, 22), (240, 168, 96))
# Must match ArcforgeFurnaceArrayMenu / ArcforgeFurnaceArrayScreen.
METAL_X, ADDITIVE_X, ADDITIVE_2_X, RESULT_X, SLAG_X = 30, 48, 66, 114, 132
FIRST_LANE_Y, LANE_PITCH = 78, 20
COKE_X, COKE_Y = 8, FIRST_LANE_Y + LANE_PITCH
INVENTORY_X, INVENTORY_Y = (W - 176) // 2 + 8, 148
PROGRESS_X = 88


def fill(px, x0, y0, w, h, colour):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            px[x, y] = colour + (255,)


def recess(px, x0, y0, w, h, tones=RECESS):
    # Dark top and left edge, fill, light bottom and right edge.
    dark, mid, light = tones
    fill(px, x0, y0, w, h, mid)
    for x in range(x0, x0 + w):
        px[x, y0] = dark + (255,)
        px[x, y0 + h - 1] = light + (255,)
    for y in range(y0, y0 + h):
        px[x0, y] = dark + (255,)
        px[x0 + w - 1, y] = light + (255,)
    px[x0 + w - 1, y0] = mid + (255,)
    px[x0, y0 + h - 1] = mid + (255,)


def slot(px, x, y, tones=RECESS):
    # A slot's item sits at (x, y); its frame is the 18x18 round it.
    recess(px, x - 1, y - 1, 18, 18, tones)


def frame(im, source):
    # The outer frame: the Chemical Reactor Array's corners (4x4) and edges, carried round this size.
    src = source.load()
    px = im.load()
    sw, sh = 220, 234
    for y in range(H):
        for x in range(W):
            sx = x if x < 4 else (sw - (W - x) if x >= W - 4 else 10)
            sy = y if y < 4 else (sh - (H - y) if y >= H - 4 else 10)
            px[x, y] = src[sx, sy]
    for y in range(4, H - 4):
        for x in range(4, W - 4):
            px[x, y] = PANEL + (255,)


def main():
    source = Image.open(os.path.join(GUI, 'chemical_reactor_array.png')).convert('RGBA')
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    frame(im, source)
    px = im.load()
    # Top: the FE gauge, the oxygen tank, the screen (the temperature track's groove in it), the experience tank.
    recess(px, 8, 18, 12, 52)
    recess(px, 24, 18, 14, 52)
    recess(px, 41, 18, 154, 52)
    fill(px, 42, 60, 152, 6, (14, 14, 14))
    recess(px, 198, 18, 14, 52)
    # The lanes, the coke slot, the arrows (the Chemical Reactor Array's, from its first lane).
    arrow = source.crop((90, 74, 111, 89))
    for lane in range(3):
        y = FIRST_LANE_Y + lane * LANE_PITCH
        for x in (METAL_X, ADDITIVE_X, ADDITIVE_2_X):
            slot(px, x, y, BLUE)
        for x in (RESULT_X, SLAG_X):
            slot(px, x, y, ORANGE)
        im.paste(arrow, (PROGRESS_X, y + 1))
        recess(px, 152, y + 1, 62, 14)
    slot(px, COKE_X, COKE_Y, BLUE)
    # The player's inventory and hotbar.
    for row in range(3):
        for col in range(9):
            slot(px, INVENTORY_X + col * 18, INVENTORY_Y + row * 18)
    for col in range(9):
        slot(px, INVENTORY_X + col * 18, INVENTORY_Y + 58)
    im.save(os.path.join(GUI, 'arcforge_furnace_array.png'))


if __name__ == '__main__':
    main()
