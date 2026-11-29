"""Electron Beam Accelerator block faces and the synthetic amethyst items (docs/TEXTURE_STYLE.md: flat tones, 1 px
bevels, light from the top left, the machine steel ramp).

Writes, under src/main/resources/assets/arcforge/textures:
  block/electron_beam_accelerator_front.png     the beam window, dark
  block/electron_beam_accelerator_front_on.png  4 frames: the beam glowing blue down the window (+ .mcmeta)
  block/electron_beam_accelerator_side.png      the beam tube with three copper RF cavities
  block/electron_beam_accelerator_{top,bottom,back}.png  copied from the Diamond Press (same default port layout)
  item/iron_doped_silica.png, item/synthetic_quartz.png
  gui/container/electron_beam_accelerator.png and its sprites (from the Diamond Press GUI, heat removed)

Run from the repo root: python tools/electron_beam_texture_gen.py
"""
import json
import os
import shutil

from PIL import Image

ROOT = os.path.join("src", "main", "resources", "assets", "arcforge", "textures")

# Machine steel ramp.
DEEPEST = "#16181B"
DARK = "#2B2F34"
SHADE = "#383C42"
FACE_SHADE = "#40454C"
FACE_LIT = "#474C53"
MID = "#575D65"
LIT = "#727982"
RIVET = "#959DA6"

# Copper (the Arc Crusher's).
CU_DARK, CU_MID, CU_LIT = "#A46438", "#DC9458", "#E8A874"
# Beam blue (the Electrolyzer's), darkest to hottest.
BEAM = ["#22497E", "#3A76C0", "#4A8FE0", "#7FB3F0", "#C8D4E0"]


def rgba(hex_colour, alpha=255):
    h = hex_colour.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def casing():
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = rgba(FACE_LIT if x < 10 else FACE_SHADE)
    for i in range(16):
        px[i, 0] = px[0, i] = rgba(LIT)
        px[i, 15] = px[15, i] = rgba(DEEPEST)
    for i in range(1, 15):
        px[i, 1] = px[1, i] = rgba(MID)
        px[i, 14] = px[14, i] = rgba(DARK)
    for x, y in [(0, 15), (15, 0), (1, 14), (14, 1)]:
        px[x, y] = rgba(SHADE)
    for x, y, sx, sy in [(2, 2, 3, 3), (13, 2, 12, 3), (2, 13, 3, 12), (13, 13, 12, 12)]:
        px[x, y] = rgba(RIVET)
        px[sx, sy] = rgba(DARK)
    return im


def recess(im, x0, y0, x1, y1, floor=DARK):
    """A recess from (x0, y0) to (x1, y1) inclusive: shadow lip top/left, lit lip bottom/right."""
    px = im.load()
    for x in range(x0, x1 + 1):
        px[x, y0] = rgba(DEEPEST)
        px[x, y1] = rgba(LIT)
    for y in range(y0, y1 + 1):
        px[x0, y] = rgba(DEEPEST)
        px[x1, y] = rgba(LIT)
    px[x1, y0] = rgba(SHADE)
    px[x0, y1] = rgba(SHADE)
    for y in range(y0 + 1, y1):
        for x in range(x0 + 1, x1):
            px[x, y] = rgba(floor)


# The window: a recess at (4, 3)-(11, 12); the cathode (a copper cap) at its top, the beam fanning down from it.
WIN = (4, 3, 11, 12)


def front(frame=None):
    im = casing()
    recess(im, *WIN)
    px = im.load()
    x0, y0, x1, y1 = WIN
    # Copper cathode cap across the top of the window.
    for x in range(6, 10):
        px[x, y0 + 1] = rgba(CU_MID if x < 8 else CU_DARK)
    px[6, y0 + 1] = rgba(CU_LIT)
    if frame is None:
        # Dark: a faint tube outline down the middle.
        for y in range(y0 + 2, y1):
            px[7, y] = rgba(SHADE)
            px[8, y] = rgba(SHADE)
        return im
    # On: the beam fans out from the cathode, widening by a pixel every three rows, with hot spots that move down
    # a row a frame.
    for y in range(y0 + 2, y1):
        depth = y - (y0 + 2)
        half = 1 + depth // 3
        for x in range(x0 + 1, x1):
            d = abs(x - 7.5) - 0.5
            if d < half - 1:
                px[x, y] = rgba(BEAM[3])
            elif d < half:
                px[x, y] = rgba(BEAM[2])
            elif d < half + 1:
                px[x, y] = rgba(BEAM[1])
            else:
                px[x, y] = rgba(BEAM[0])
        if (depth - frame) % 4 == 0:
            px[7, y] = rgba(BEAM[4])
            px[8, y] = rgba(BEAM[4])
    return im


def side():
    im = casing()
    px = im.load()
    # The beam tube along rows 6-9, bevelled like a strap.
    for x in range(2, 14):
        px[x, 6] = rgba(MID)
        px[x, 7] = rgba(FACE_LIT)
        px[x, 8] = rgba(FACE_SHADE)
        px[x, 9] = rgba(DEEPEST)
    # Three copper RF cavities: 2 px rings standing a pixel proud of the tube above and below.
    for cx in (3, 7, 11):
        for y in range(5, 11):
            px[cx, y] = rgba(CU_LIT if y < 8 else CU_MID)
            px[cx + 1, y] = rgba(CU_MID if y < 8 else CU_DARK)
        px[cx, 5] = rgba(CU_LIT)
        px[cx + 1, 10] = rgba(DEEPEST)
        px[cx, 10] = rgba(CU_DARK)
    return im


# Two crystals pointing up and to the right, item style (the #0C0D0F outline is for items). o outline, w glint,
# l lit facet, f face, d shade facet.
CRYSTAL = [
    "................",
    "..........oo....",
    ".........owlo...",
    "........owlfo...",
    ".......owlffo...",
    "......owlffdo...",
    ".....owlffdo.oo.",
    "....owlffdo.owlo",
    "...owlffdo.owfdo",
    "..owlffdo.owlfdo",
    "..olffdo.owlfdo.",
    "..offdo..olfdo..",
    "..oddo...ofddo..",
    "...oo.....oddo..",
    "...........oo...",
    "................",
]


def crystal(fill, lit, dark, outline, glint):
    colours = {"o": outline, "w": glint, "l": lit, "f": fill, "d": dark}
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y, row in enumerate(CRYSTAL):
        for x, c in enumerate(row):
            if c in colours:
                px[x, y] = rgba(colours[c])
    return im


def dust(base, lit, dark, flecks):
    """A dust pile like Silica Dust, with a few iron flecks."""
    src = Image.open(os.path.join(ROOT, "item", "silica_dust.png")).convert("RGBA")
    px = src.load()
    # Map Silica Dust's tones onto this ramp by brightness.
    tones = sorted({px[x, y][:3] for y in range(16) for x in range(16) if px[x, y][3]}, key=sum)
    ramp = [dark, base, lit]
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    o = out.load()
    for y in range(16):
        for x in range(16):
            p = px[x, y]
            if not p[3]:
                continue
            i = tones.index(p[:3])
            if i == 0:
                o[x, y] = p  # keep the outline
            else:
                step = min(len(ramp) - 1, (i - 1) * len(ramp) // max(1, len(tones) - 1))
                o[x, y] = rgba(ramp[step])
    for x, y in flecks:
        if o[x, y][3]:
            o[x, y] = rgba("#8A4A2A")
    return out


def save(im, *parts):
    path = os.path.join(ROOT, *parts)
    im.save(path)
    print("wrote", path)


def main():
    name = "electron_beam_accelerator"
    save(front(), "block", name + "_front.png")
    sheet = Image.new("RGBA", (16, 64))
    for f in range(4):
        sheet.paste(front(f), (0, 16 * f))
    save(sheet, "block", name + "_front_on.png")
    with open(os.path.join(ROOT, "block", name + "_front_on.png.mcmeta"), "w", newline="\n") as fh:
        fh.write(json.dumps({"animation": {"frametime": 3, "interpolate": False}}, indent=2) + "\n")
    save(side(), "block", name + "_side.png")
    for face in ("top", "bottom", "back"):
        shutil.copyfile(os.path.join(ROOT, "block", "diamond_press_" + face + ".png"), os.path.join(ROOT, "block", name + "_" + face + ".png"))

    # Synthetic Quartz: clear, faintly warm (the iron); Iron-Doped Silica: Silica Dust with rust flecks.
    save(crystal("#D8D4CC", "#F2F0EA", "#A8A296", "#0C0D0F", "#FFFFFF"), "item", "synthetic_quartz.png")
    save(dust("#CFC8BC", "#E6E1D8", "#A89F90", [(6, 10), (9, 12), (11, 9), (5, 13)]), "item", "iron_doped_silica.png")

    # GUI: the Diamond Press's, with its heat buffer and heat bar painted out.
    gui = Image.open(os.path.join(ROOT, "gui", "container", "diamond_press.png")).convert("RGBA")
    g = gui.load()
    bg = g[5, 5]
    for y in range(18, 70):
        for x in range(156, 168):
            g[x, y] = bg
    for y in range(66, 70):
        for x in range(43, 136):
            g[x, y] = bg
    save(gui, "gui", "container", name + ".png")
    sprites_from = os.path.join(ROOT, "gui", "sprites", "container", "diamond_press")
    sprites_to = os.path.join(ROOT, "gui", "sprites", "container", name)
    os.makedirs(sprites_to, exist_ok=True)
    for sprite in ("energy_bar", "progress", "led_blocked", "led_idle", "led_off", "led_running"):
        shutil.copyfile(os.path.join(sprites_from, sprite + ".png"), os.path.join(sprites_to, sprite + ".png"))
    # Ghost of the Synthetic Quartz in the input slot, as the Diamond Press's ghost Graphite: white at two alphas.
    quartz = Image.open(os.path.join(ROOT, "item", "synthetic_quartz.png")).convert("RGBA")
    ghost = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    q, gp = quartz.load(), ghost.load()
    for y in range(16):
        for x in range(16):
            p = q[x, y]
            if p[3]:
                gp[x, y] = (255, 255, 255, 105 if sum(p[:3]) < 60 else 55)
    save(ghost, "gui", "sprites", "container", name, "ghost_quartz.png")


if __name__ == "__main__":
    main()
