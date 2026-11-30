#!/usr/bin/env python3
# The Steam Boiler Array's casing textures under the large model texturing rules (docs/TEXTURE_STYLE.md, "Large model
# texturing" and "Steam Boiler Array"), as the Carbonizer's and the Firebox Array's (whose grain this uses): the machine
# steel's brushed grain on every steel pixel, so no face, strap, lip or rivet strip is a flat line. The designs are kept
# as they were (tools/steam_boiler_array_sources/ holds the originals, so this can be re-run):
#
# - formed_base (the formed shell's plate, ConnectedModel "structure" "base"; also the drum the renderer draws inside):
#   the field with its welded seam and the riveted bottom strap. It comes in GRAIN_VARIANTS versions (formed_base,
#   formed_base_v1 ...), which the formed model lists as base_v<k> and ConnectedModel picks by position, so the grain
#   doesn't repeat block by block. The old field's darker right-hand seam is kept as a seam, a step below the field.
# - casing (a loose casing): its two riveted panels in the frame, grained; the status LED keeps its tone.
# - beam (the formed shell's outer edges): the frame beam's lit row, rivet strip and deep row, grained, its rivets where
#   the shared ctm/frame_beam has them so it meets the Pressure Glass's beam.
#
# Run from the repository root: python3 tools/steam_boiler_array_texture_gen.py
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import carbonizer_texture_gen as cz  # noqa: E402  (its grain, ramp and helpers)

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block/steam_boiler_array')
MODELS = os.path.join(ROOT, 'src/main/resources/assets/arcforge/models/block/steam_boiler_array')
SOURCES = os.path.join(ROOT, 'tools/steam_boiler_array_sources')
GRAIN_VARIANTS = 4


def grain_all(name, key, variant):
    # Every steel pixel takes the grain at its own luminance: field tones a full step, edges, lips, straps and rivet
    # strips a softer one. Rivet highlights (over 140) and coloured pixels (the LED) keep their tones.
    src = Image.open(os.path.join(SOURCES, name + '.png')).convert('RGBA')
    out = src.copy()
    ox, oy = cz.window(cz.STEEL_FIELD, key, variant)
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            p = src.getpixel((x, y))
            if p[3] == 0 or max(p[:3]) - min(p[:3]) > 24:
                continue
            lum = cz.lum_of(p)
            if lum > 140:
                continue
            strength = 1.0 if 40 <= lum <= 80 else 0.6
            out.putpixel((x, y), cz.steel(cz.grained(lum, cz.STEEL_FIELD[oy + y][ox + x], strength)))
    return out


def main():
    for variant in range(GRAIN_VARIANTS):
        grain_all('formed_base', 'sb_base', variant).save(os.path.join(TEX, 'formed_base' + cz.suffix(variant) + '.png'))
    grain_all('casing', 'sb_casing', 0).save(os.path.join(TEX, 'casing.png'))
    grain_all('beam', 'sb_beam', 0).save(os.path.join(TEX, 'beam.png'))
    path = os.path.join(MODELS, 'casing_formed.json')
    with open(path) as f:
        model = json.load(f)
    textures = model['textures']
    textures['beam'] = 'arcforge:block/steam_boiler_array/beam'
    for variant in range(1, GRAIN_VARIANTS):
        textures['base' + cz.suffix(variant)] = 'arcforge:block/steam_boiler_array/formed_base' + cz.suffix(variant)
    with open(path, 'w') as f:
        json.dump(model, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    main()
