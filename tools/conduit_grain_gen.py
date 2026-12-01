#!/usr/bin/env python3
# Trial: the large model grain on the conduits (docs/TEXTURE_STYLE.md, "Conduits"), as on the single-block machines and
# the tiered blocks (tools/single_block_grain_gen.py, whose grain_face this uses): every pixel stepped by the machine
# steel's brushed grain at its own luminance, the coloured ones (tier collars, the energy, thermal and gas cores, the
# port rings) as coloured tones. No lit / shade split is remapped: a conduit sheet's #40454C is its steel, not a half.
#
# Textures: block/conduit/ (every type and tier, off / on, plain and _dyed, the port rings, the filter attachments, the
# facade's blank face), block/conduit/dye/ (the dyed cores), block/link_conduit/, block/heat_pipe/.
# See-through pixels (the fluid, gas and item conduits' glass) keep their tones.
# Left as they are: the thermal conduits' emissive glow layers (_glow), the filter pip and the dyed glass layers.
# A conduit's states share a grain window (the key drops _off, _on and _dyed), so it doesn't change as it carries.
#
# The originals are kept in tools/conduit_sources/ so this can be re-run.
# Run from the repository root: python3 tools/conduit_grain_gen.py
import os
import re
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import single_block_grain_gen as sb  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block')
SOURCES = os.path.join(ROOT, 'tools/conduit_sources')
DIRS = ('conduit', 'conduit/dye', 'link_conduit', 'heat_pipe')


def skip(name):
    return name.endswith('_glow') or name == 'filter_pip' or name.startswith('glass_')


def main():
    for d in DIRS:
        src_dir = os.path.join(SOURCES, d)
        os.makedirs(src_dir, exist_ok=True)
        for f in sorted(os.listdir(os.path.join(TEX, d))):
            name = f[:-4]
            if not f.endswith('.png') or skip(name):
                continue
            if not os.path.exists(os.path.join(src_dir, f)):
                shutil.copy(os.path.join(TEX, d, f), os.path.join(src_dir, f))
            src = Image.open(os.path.join(src_dir, f)).convert('RGBA')
            key = d.replace('/', '_') + '_' + re.sub(r'_(off|on)$', '', re.sub(r'_dyed$', '', name))
            sb.grain_face(src, key, everything=True, remap=False).save(os.path.join(TEX, d, f))


if __name__ == '__main__':
    main()
