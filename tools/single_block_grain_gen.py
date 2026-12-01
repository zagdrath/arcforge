#!/usr/bin/env python3
# The large model texturing grain on every single-block machine (docs/TEXTURE_STYLE.md, "Single-block machine casing",
# Grain): each machine's design is kept pixel for pixel, but
# - the face's lit / shade split goes (the shade half of the field, #40454C, is read as the field, #474C53), since the
#   grain gives the face its variation instead, and
# - every steel pixel takes the machine steel's brushed grain (tools/carbonizer_texture_gen.py) at its own luminance:
#   the field a full step, the bevel, lips and port frames a softer one. Rivet highlights (over 140), the port holes and
#   bottom edge (under 30) and every coloured pixel (port chips, windows, fire) keep their tones.
# With --all (as the committed textures are made) the grain goes on everything else too: the coloured pixels (port
# chips and frames, windows, fluids, fire, lights) each stepped as a coloured tone (firebox_array_texture_gen.tone, at
# strength 2 so it shows on the small parts), and the port holes, rivet highlights and bottom edge at 1.2.
# Each face picks its own window of the grain, so no two faces match. An _on face shares its idle face's window, and an
# animated face (16 x 16n) uses the same window for every frame, so the steel doesn't change or flicker.
#
# The flat originals are kept in tools/single_block_sources/<machine>/ and are always what this reads, so re-running
# never grains twice. A new machine: put its flat faces there (or run it once on the flat faces in block/, which copies
# them there first). Run from the repository root: python3 tools/single_block_grain_gen.py [machine ...] --all
# (no machine: every one with a <name>_front.png face)
import os
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import carbonizer_texture_gen as cz  # noqa: E402
import firebox_array_texture_gen as fb  # noqa: E402  (tone)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block')
FIELD, SHADE_FIELD = (0x47, 0x4C, 0x53), (0x40, 0x45, 0x4C)


def grain_face(src, key, everything=False, remap=True):
    # remap: read the shade half of a split face as the field (off for textures whose base tone is #40454C)
    out = src.copy()
    ox, oy = cz.window(cz.STEEL_FIELD, key, 0)
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            p = src.getpixel((x, y))
            if p[3] < 255:
                continue  # clear and see-through pixels (glass) keep their tone
            g = cz.STEEL_FIELD[oy + y % src.size[0]][ox + x]  # frames are square: each frame takes the same rows
            if max(p[:3]) - min(p[:3]) > 24:
                if everything:
                    out.putpixel((x, y), fb.tone(p[:3], g, 2.0)[:3] + (p[3],))
                continue
            rgb = FIELD if remap and p[:3] == SHADE_FIELD else p[:3]
            lum = cz.lum_of(rgb)
            if lum > 140 or lum < 30:
                if everything:
                    out.putpixel((x, y), fb.tone(rgb, g, 1.2)[:3] + (p[3],))
                continue
            strength = 1.0 if 60 <= lum <= 80 else 0.6
            out.putpixel((x, y), cz.steel(cz.grained(lum, g, strength)))
    return out


def machines():
    # Every single-block machine on the machine casing template: each one with a <name>_front.png face in block/.
    return sorted(f[:-len('_front.png')] for f in os.listdir(TEX) if f.endswith('_front.png'))


def faces(machine):
    # The machine's faces: block/<machine>_<face>.png (front, front_on, side, side_on, top, ...).
    names = []
    for f in sorted(os.listdir(TEX)):
        if f.startswith(machine + '_') and f.endswith('.png'):
            face = f[len(machine) + 1:-4]
            if '_' not in face.replace('_on', '') or face in ('front_on',):
                names.append(face)
    return names


def main(machine, everything=False):
    sources = os.path.join(ROOT, 'tools/single_block_sources', machine)
    os.makedirs(sources, exist_ok=True)
    for face in faces(machine) if not os.listdir(sources) else [f[len(machine) + 1:-4] for f in sorted(os.listdir(sources))]:
        name = machine + '_' + face + '.png'
        if not os.path.exists(os.path.join(sources, name)):
            shutil.copy(os.path.join(TEX, name), os.path.join(sources, name))
        src = Image.open(os.path.join(sources, name)).convert('RGBA')
        # an _on face shares its idle face's window, so the casing is the same lit or not
        key = machine + '_' + face.replace('_on', '')
        grain_face(src, key, everything).save(os.path.join(TEX, name))


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    for m in (args or machines()):
        main(m, '--all' in sys.argv)
