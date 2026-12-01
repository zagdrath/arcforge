#!/usr/bin/env python3
# The large model grain on the tiered storage blocks (docs/TEXTURE_STYLE.md, "Tiered blocks grain"), as on the
# single-block machines (tools/single_block_grain_gen.py, whose grain_face this uses): every pixel stepped by the
# machine steel's brushed grain at its own luminance, the coloured ones (tier bands and corners, charge and heat bars,
# lamps, gauges) as coloured tones, and the face's lit / shade split dropped on the flat casing faces.
#
# Families (textures/block/<family>/): crate, vault, energy_cell, heat_cell, lithium_cell, fluid_tank,
# pressurized_cylinder, power_regulator: every tier (Wrought, Tempered, Hardened, Arcforged, Creative) and every state.
# Left as they are: the Fluid Tank's glass (see-through) and the Vault's locked / void overlay tags.
#
# - The split is kept as the base tone where #40454C *is* the material, not a shade half: the Energy and Heat Cells'
#   frame sheets and the Fluid Tank's frame (NO_REMAP).
# - A block's states share a grain window, so its steel doesn't change as it charges, heats or switches on: the window
#   key drops a trailing _0 ... _4 or _on (side_3 and side_0, wrought_2 and wrought_4, gauge_1 and gauge_4, wrought_on
#   and wrought share theirs). Each tier and each face otherwise has its own.
#
# The originals are kept in tools/tiered_block_sources/<family>/ so this can be re-run.
# Run from the repository root: python3 tools/tiered_block_grain_gen.py
import os
import re
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import single_block_grain_gen as sb  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/arcforge/textures/block')
SOURCES = os.path.join(ROOT, 'tools/tiered_block_sources')
FAMILIES = ('crate', 'vault', 'energy_cell', 'heat_cell', 'lithium_cell', 'fluid_tank', 'pressurized_cylinder',
            'power_regulator')
SKIP = {('fluid_tank', 'glass'), ('vault', 'overlay_locked'), ('vault', 'overlay_void')}


def no_remap(family, name):
    return family in ('energy_cell', 'heat_cell') and name.startswith('frame_') or family == 'fluid_tank'


def main():
    for family in FAMILIES:
        src_dir = os.path.join(SOURCES, family)
        os.makedirs(src_dir, exist_ok=True)
        for f in sorted(os.listdir(os.path.join(TEX, family))):
            if not f.endswith('.png'):
                continue
            name = f[:-4]
            if (family, name) in SKIP:
                continue
            if not os.path.exists(os.path.join(src_dir, f)):
                shutil.copy(os.path.join(TEX, family, f), os.path.join(src_dir, f))
            src = Image.open(os.path.join(src_dir, f)).convert('RGBA')
            key = family + '_' + re.sub(r'(_[0-4]|_on)$', '', name)
            sb.grain_face(src, key, everything=True, remap=not no_remap(family, name)).save(os.path.join(TEX, family, f))


if __name__ == '__main__':
    main()
