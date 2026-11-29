"""The Electrolyzing Array's GUI background, textures/gui/container/electrolyzing_array.png (256x256, the panel 220x176 at
its top left), drawn to ElectrolyzingArrayMenu's and ElectrolyzingArrayScreen's layout in the arrays' GUI style (the
Chemical Reactor Array's frame and recesses, as tools/arcforge_furnace_array_gui_gen.py draws them): the FE gauge and
the input tank on the left, the screen (its three lane tracks' grooves along its bottom), the liquid tank and the two
gas tanks on the right, and the player's inventory.

    python3 tools/electrolyzing_array_gui_gen.py
"""
import importlib.util
import os

from PIL import Image

HERE = os.path.dirname(__file__)
spec = importlib.util.spec_from_file_location('furnace_gui', os.path.join(HERE, 'arcforge_furnace_array_gui_gen.py'))
gui = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gui)

# Must match ElectrolyzingArrayMenu / ElectrolyzingArrayScreen.
W, H = 220, 176
INVENTORY_X, INVENTORY_Y = (W - 176) // 2 + 8, 94
TANKS = (24, 157, 176, 195)
TRACK_X, TRACK_Y, TRACK_W, TRACK_PITCH = 45, 62, 104, 4


def main():
    source = Image.open(os.path.join(gui.GUI, 'chemical_reactor_array.png')).convert('RGBA')
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    gui.W, gui.H = W, H
    gui.frame(im, source)
    px = im.load()
    gui.recess(px, 8, 18, 12, 52)
    for x in TANKS:
        gui.recess(px, x, 18, 14, 52)
    gui.recess(px, 41, 17, 113, 59)
    # The lane tracks' grooves (the screen draws their fill).
    for lane in range(3):
        gui.fill(px, TRACK_X - 1, TRACK_Y - 1 + lane * TRACK_PITCH, TRACK_W + 2, 3, (14, 14, 14))
    for row in range(3):
        for col in range(9):
            gui.slot(px, INVENTORY_X + col * 18, INVENTORY_Y + row * 18)
    for col in range(9):
        gui.slot(px, INVENTORY_X + col * 18, INVENTORY_Y + 58)
    im.save(os.path.join(gui.GUI, 'electrolyzing_array.png'))


if __name__ == '__main__':
    main()
