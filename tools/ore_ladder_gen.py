#!/usr/bin/env python3
# The ore processing ladder (1x to 5x; chemistry/OreSlurry.java lists the same materials, in the same order): this writes
# everything data-driven about it from one table, so a new ore is one row here and one constant there.
#
# The rungs below the raw ore, highest first, and the machine that turns each into the next:
#   T5  Leaching      Chemical Reactor         raw + 250 mB leaching acid -> 500 mB Dirty Slurry
#       Washing       Chemical Reactor         100 mB Dirty Slurry + 100 mB Water -> 100 mB Slurry (5% Slag)
#       Crystallising Thermal Evaporator Array 100 mB Slurry -> 1 Concentrate
#   T4  Amalgamating  Chemical Reactor         raw + 400 mB Mercury -> 4 Amalgams; Concentrate + 100 mB -> 1
#       Retorting     Induction Furnace        Amalgam -> Clump + 90 mB Mercury
#   T3  Roasting      Chemical Reactor         raw + 300 mB Oxygen (20 HU/t at 400 C) -> 3 Clumps
#       Crushing      Arc Crusher              Clump -> Grit
#       Sifting       Sifter                   Grit -> the product (x unit) and a chance of the byproduct
#   T2  Crushing      Arc Crusher              raw -> 2 x unit of the product
# An ore block of a material with a raw item counts as 2 raw ores at every rung and its raw block as 9; a material with no
# raw item (the gem ores, sulfur, ancient debris, and nether gold ore for gold) takes its ore block as 1.
#
# It writes: the recipes (recipe/*/ore_ladder/, replacing the old leaching, precipitating, amalgam and ore crushing
# recipes), the rung items' definitions, models and textures, the slurries' blockstates, models, bucket items and tags,
# and the lang entries. Textures: see docs/TEXTURE_STYLE.md, "Ore processing ladder" (Cody's lumps, heap and shard in
# tools/ore_ladder_refs/, recoloured by brightness rank onto each material's ramp, mirrored and nudged so every one is
# its own).
#
# Run from the repository root: python3 tools/ore_ladder_gen.py
import collections
import json
import os
import shutil

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/arcforge')
DATA = os.path.join(RES, 'data/arcforge')
RECIPES = os.path.join(DATA, 'recipe')
REFS = os.path.join(ROOT, 'tools/ore_ladder_refs')
FORMS = ('concentrate', 'amalgam', 'clump', 'grit')

GOLD_ORES = {'neoforge:ingredient_type': 'neoforge:difference', 'base': '#c:ores/gold', 'subtracted': 'minecraft:nether_gold_ore'}


def M(name, label, product, product_label, by, by_label, chance, ramp, raw=None, ore=None, block=None, blocks=(), unit=1,
      crush_bonus=None):
    return dict(name=name, label=label, product=product, product_label=product_label, by=by, by_label=by_label, chance=chance,
                ramp=ramp.split(), raw=raw, ore=ore, block=block, blocks=list(blocks), unit=unit, crush_bonus=crush_bonus)


# name, label, product, byproduct and its chance at the Sifter, the six-tone ramp (dark to light; the product's own
# tones), then its inputs: raw (1 unit), ore (2) and block (9) for a material with a raw item, or blocks (1 unit each) for
# one without. unit: how many of the product one unit comes to at 1x. Keep the order of OreSlurry.
MATERIALS = [
    M('iron', 'Iron', 'arcforge:iron_dust', 'Iron Dust', 'arcforge:nickel_dust', 'Nickel Dust', 0.10,
      '6c6560 7c756f 8c847d 9a938b bcb5ac d4cec6', '#c:raw_materials/iron', '#c:ores/iron', '#c:storage_blocks/raw_iron'),
    M('copper', 'Copper', 'arcforge:copper_dust', 'Copper Dust', 'arcforge:gold_dust', 'Gold Dust', 0.05,
      '7a4833 8d543c a06044 b36c4c d78e65 e4a784', '#c:raw_materials/copper', '#c:ores/copper', '#c:storage_blocks/raw_copper'),
    M('gold', 'Gold', 'arcforge:gold_dust', 'Gold Dust', 'arcforge:silver_dust', 'Silver Dust', 0.10,
      '8b6d2d 9f7e33 b38e3a c8a042 ebca62 ecd688', '#c:raw_materials/gold', GOLD_ORES, '#c:storage_blocks/raw_gold',
      blocks=['minecraft:nether_gold_ore']),
    M('silver', 'Silver', 'arcforge:silver_dust', 'Silver Dust', 'arcforge:lead_dust', 'Lead Dust', 0.10,
      '6f7a86 7c8895 8a97a5 9aa7b5 bdcad7 dce0e5', '#c:raw_materials/silver', '#c:ores/silver', '#c:storage_blocks/raw_silver'),
    M('nickel', 'Nickel', 'arcforge:nickel_dust', 'Nickel Dust', 'arcforge:iron_dust', 'Iron Dust', 0.10,
      '7a714e 887e58 968c62 a89e70 ccc294 e1dabb', '#c:raw_materials/nickel', '#c:ores/nickel', '#c:storage_blocks/raw_nickel'),
    M('tungsten', 'Tungsten', 'arcforge:tungsten_dust', 'Tungsten Dust', 'arcforge:iron_dust', 'Iron Dust', 0.15,
      '393d42 41454a 484d53 52585e 6e757b 9da3a9', '#c:raw_materials/tungsten', '#c:ores/tungsten', '#c:storage_blocks/raw_tungsten'),
    M('bismuth', 'Bismuth', 'arcforge:bismuth_dust', 'Bismuth Dust', 'arcforge:lead_dust', 'Lead Dust', 0.10,
      '786c78 867986 948694 a496a3 c6b9c4 dfd4dc', '#c:raw_materials/bismuth', '#c:ores/bismuth', '#c:storage_blocks/raw_bismuth'),
    M('lead', 'Lead', 'arcforge:lead_dust', 'Lead Dust', 'arcforge:silver_dust', 'Silver Dust', 0.20,
      '383d45 3e444e 454c56 4d545f 666d7a 9097a3', '#c:raw_materials/lead', '#c:ores/lead', '#c:storage_blocks/raw_lead',
      crush_bonus=('arcforge:silver_dust', 0.1)),
    M('uraninite', 'Uraninite', 'arcforge:uraninite_dust', 'Uraninite Dust', 'arcforge:lead_dust', 'Lead Dust', 0.05,
      '141a10 1f2a18 2c3b22 3d5230 587544 86a66a', '#c:raw_materials/uranium', '#c:ores/uranium', '#c:storage_blocks/raw_uranium'),
    M('arcite', 'Arcite', 'arcforge:arcite_dust', 'Arcite Dust', 'arcforge:nether_quartz_dust', 'Nether Quartz Dust', 0.10,
      '2c697a 327589 378297 3d92a7 5eb0c4 9bc1c9', '#c:raw_materials/arcite', '#c:ores/arcite', '#c:storage_blocks/raw_arcite'),
    M('ancient_debris', 'Ancient Debris', 'arcforge:ancient_debris_dust', 'Ancient Debris Dust', 'arcforge:gold_dust', 'Gold Dust',
      0.10, '3a2a26 43302c 4c3732 553e38 70544a 8a6a5a', blocks=['minecraft:ancient_debris']),
    M('fluorite', 'Fluorite', 'arcforge:fluorite_dust', 'Fluorite Dust', 'arcforge:lead_dust', 'Lead Dust', 0.05,
      '623e86 6e4797 7b50a8 8e5dbe b487e0 d0b6e8', '#c:raw_materials/fluorite', '#c:ores/fluorite', '#c:storage_blocks/raw_fluorite'),
    M('iolite', 'Iolite', 'arcforge:iolite_dust', 'Iolite Dust', 'arcforge:silica_dust', 'Silica Dust', 0.15,
      '403173 483983 504092 5b4ca8 7c81d5 b7bae1', blocks=['#c:ores/iolite']),
    M('nether_quartz', 'Nether Quartz', 'arcforge:nether_quartz_dust', 'Nether Quartz Dust', 'arcforge:gold_dust', 'Gold Dust', 0.05,
      '968885 a99c97 bcafaa ccbeb9 e9deda ede6e2', blocks=['#c:ores/quartz']),
    M('diamond', 'Diamond', 'minecraft:diamond', 'Diamond', 'arcforge:carbon_dust', 'Carbon Dust', 0.25,
      '0f5a50 1a8a80 27b29a 4aedd9 8ff5e6 dcfff8', blocks=['#c:ores/diamond']),
    M('emerald', 'Emerald', 'minecraft:emerald', 'Emerald', 'arcforge:silica_dust', 'Silica Dust', 0.25,
      '0a5a24 0f8a3a 17b552 41f384 82f6ad d9ffeb', blocks=['#c:ores/emerald']),
    M('lapis', 'Lapis', 'minecraft:lapis_lazuli', 'Lapis Lazuli', 'arcforge:sulfur_dust', 'Sulfur Dust', 0.10,
      '12306e 1c4a9c 2458b8 345ec3 5a82e2 9cb8f4', blocks=['#c:ores/lapis'], unit=6),
    M('redstone', 'Redstone', 'minecraft:redstone', 'Redstone Dust', 'arcforge:cinnabar_dust', 'Cinnabar Dust', 0.10,
      '5a0600 8a0a00 b01008 d81c10 ff3a2a ff8a78', blocks=['#c:ores/redstone'], unit=4),
    M('coal', 'Coal', 'minecraft:coal', 'Coal', 'arcforge:sulfur_dust', 'Sulfur Dust', 0.10,
      '101012 18181b 222226 2e2e33 414147 5c5c64', blocks=['#c:ores/coal']),
    M('salt', 'Salt', 'arcforge:salt', 'Salt', 'arcforge:potash', 'Potash', 0.10,
      '9ea2a9 b2b6bc c9cdd3 e0e4e9 f4f6f7 ffffff', '#c:raw_materials/rock_salt', '#c:ores/halite', '#c:storage_blocks/raw_rock_salt'),
    M('spodumene', 'Spodumene', 'arcforge:spodumene_dust', 'Spodumene Dust', 'arcforge:silica_dust', 'Silica Dust', 0.15,
      '51695b 5c7766 668472 769784 a0c1ac c6dbce', '#c:raw_materials/spodumene', '#c:ores/spodumene', '#c:storage_blocks/raw_spodumene'),
    M('sulfur', 'Sulfur', 'arcforge:sulfur_dust', 'Sulfur Dust', 'arcforge:nether_quartz_dust', 'Nether Quartz Dust', 0.10,
      '81702b 907e31 9e8b38 b3a042 ddcc67 e4da96', blocks=['#c:ores/sulfur'], unit=2),
]

# The slurries that existed before the ladder (their blockstates, models, buckets, tags and lang are already there).
OLD_SLURRIES = {'iron', 'copper', 'gold', 'silver', 'nickel', 'tungsten', 'bismuth', 'lead'}
# The mercury line's amalgams: their definitions, models and textures are already there and are kept.
OLD_AMALGAMS = {'gold', 'silver'}


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path):
        with open(path) as f:
            if json.load(f) == value:
                return  # already says this: left byte for byte as it is
    with open(path, 'w') as f:
        json.dump(value, f, indent=2)
        f.write('\n')


def item_id(material, form):
    return 'arcforge:%s_%s' % (material['name'], form)


def inputs(material):
    # (key, ingredient, units): what goes in at the top of each rung.
    found = []
    if material['raw']:
        found += [('raw', material['raw'], 1), ('ore', material['ore'], 2), ('raw_block', material['block'], 9)]
    for i, block in enumerate(material['blocks']):
        found.append(('ore' if not material['raw'] and i == 0 else block.split(':')[-1].split('/')[-1], block, 1))
    return found


# --- Recipes ---

def ingredient_key(value):
    return json.dumps(value, sort_keys=True)


def remove_old_recipes():
    # The routes the ladder replaces: leaching and precipitating, the gold and silver amalgams, and every crushing
    # recipe of a ladder ore, raw ore or raw block.
    for folder in ('chemical_reacting/ore_ladder', 'crushing/ore_ladder', 'retorting/ore_ladder', 'evaporating/ore_ladder',
                   'sifting/ore_ladder'):
        shutil.rmtree(os.path.join(RECIPES, folder), ignore_errors=True)
    # The old metal slurry recipes only: the uranium line's leaching and precipitating stay.
    for folder, marker in (('chemical_reacting/leaching', '_slurry_from_'), ('chemical_reacting/precipitating', '_dust_from_slurry')):
        for name in sorted(os.listdir(os.path.join(RECIPES, folder))):
            if marker in name:
                os.remove(os.path.join(RECIPES, folder, name))
    for name in ('chemical_reacting/gold_amalgam.json', 'chemical_reacting/silver_amalgam.json',
                 'retorting/gold_dust_from_gold_amalgam.json', 'retorting/silver_dust_from_silver_amalgam.json'):
        if os.path.exists(os.path.join(RECIPES, name)):
            os.remove(os.path.join(RECIPES, name))
    ladder = {ingredient_key(ingredient) for material in MATERIALS for _, ingredient, _ in inputs(material)}
    folder = os.path.join(RECIPES, 'crushing')
    for name in sorted(os.listdir(folder)):
        path = os.path.join(folder, name)
        if name.endswith('.json'):
            with open(path) as f:
                recipe = json.load(f)
            if ingredient_key(recipe.get('ingredient')) in ladder:
                os.remove(path)


def reacting(category, item, fluids, time, **more):
    recipe = {'type': 'arcforge:chemical_reacting', 'category': category}
    if item is not None:
        recipe['item_input'] = {'ingredient': item, 'count': 1}
    recipe['fluid_inputs'] = fluids
    recipe.update(more)
    recipe['time'] = time
    return recipe


def write_recipes():
    remove_old_recipes()
    for material in MATERIALS:
        name, unit = material['name'], material['unit']
        concentrate, amalgam, clump, grit = (item_id(material, form) for form in FORMS)
        slurry, dirty = 'arcforge:%s_slurry' % name, 'arcforge:dirty_%s_slurry' % name
        for key, ingredient, units in inputs(material):
            # T2: the Arc Crusher, straight to the product. Raw blocks aren't "ore" recipes, as before.
            crushing = {'type': 'arcforge:crushing', 'ingredient': ingredient,
                        'result': {'count': 2 * unit * units, 'id': material['product']}}
            if material['crush_bonus'] and key != 'raw_block':
                crushing['bonus'] = {'count': 1, 'id': material['crush_bonus'][0]}
                crushing['bonus_chance'] = material['crush_bonus'][1]
            crushing.update({'time': 200, 'ore': key != 'raw_block'})
            write_json(os.path.join(RECIPES, 'crushing/ore_ladder/%s_from_%s.json' % (name, key)), crushing)
            time = 1200 if units == 9 else 240 if units == 2 else 160
            # T3: roasting with Oxygen, heated.
            write_json(os.path.join(RECIPES, 'chemical_reacting/ore_ladder/roasting/%s_clump_from_%s.json' % (name, key)),
                       reacting('roasting', ingredient, [{'tag': 'c:oxygen', 'amount': 300 * units}], time,
                                item_output={'id': clump, 'count': 3 * units}, heat_per_tick=20, min_temperature=400))
            # T4: amalgamating with Mercury.
            write_json(os.path.join(RECIPES, 'chemical_reacting/ore_ladder/amalgamating/%s_amalgam_from_%s.json' % (name, key)),
                       reacting('amalgamating', ingredient, [{'tag': 'c:mercury', 'amount': 400 * units}], time,
                                item_output={'id': amalgam, 'count': 4 * units}))
            # T5: leaching in acid.
            write_json(os.path.join(RECIPES, 'chemical_reacting/ore_ladder/leaching/dirty_%s_slurry_from_%s.json' % (name, key)),
                       reacting('leaching', ingredient, [{'tag': 'arcforge:leaching_acids', 'amount': 250 * units}], time,
                                fluid_output={'id': dirty, 'amount': 500 * units}))
        write_json(os.path.join(RECIPES, 'chemical_reacting/ore_ladder/washing/%s_slurry.json' % name),
                   reacting('washing', None, [{'fluid': dirty, 'amount': 100}, {'tag': 'minecraft:water', 'amount': 100}], 40,
                            fluid_output={'id': slurry, 'amount': 100}, byproduct={'id': 'arcforge:slag', 'count': 1},
                            byproduct_chance=0.05))
        write_json(os.path.join(RECIPES, 'evaporating/ore_ladder/%s_concentrate.json' % name),
                   {'type': 'arcforge:evaporating', 'input': {'fluid': slurry, 'amount': 100}, 'item_result': {'id': concentrate},
                    'water': 60, 'heat': 600})
        write_json(os.path.join(RECIPES, 'chemical_reacting/ore_ladder/amalgamating/%s_amalgam_from_concentrate.json' % name),
                   reacting('amalgamating', concentrate, [{'tag': 'c:mercury', 'amount': 100}], 100,
                            item_output={'id': amalgam, 'count': 1}))
        write_json(os.path.join(RECIPES, 'retorting/ore_ladder/%s_clump_from_amalgam.json' % name),
                   {'type': 'arcforge:retorting', 'ingredient': amalgam, 'result': {'id': clump, 'count': 1},
                    'fluid_output': {'id': 'arcforge:mercury', 'amount': 90}, 'time': 200, 'experience': 0.1})
        write_json(os.path.join(RECIPES, 'crushing/ore_ladder/%s_grit_from_clump.json' % name),
                   {'type': 'arcforge:crushing', 'ingredient': clump, 'result': {'count': 1, 'id': grit}, 'time': 200, 'ore': False})
        write_json(os.path.join(RECIPES, 'sifting/ore_ladder/%s_grit.json' % name),
                   {'type': 'arcforge:sifting', 'ingredient': grit,
                    'outputs': [{'item': {'id': material['product'], 'count': unit}, 'chance': 1.0},
                                {'item': {'id': material['by']}, 'chance': material['chance']}]})


# --- Resources: definitions, models, blockstates, tags ---

def write_resources():
    for material in MATERIALS:
        name = material['name']
        for form in FORMS:
            if form == 'amalgam' and name in OLD_AMALGAMS:
                continue
            item = '%s_%s' % (name, form)
            write_json(os.path.join(ASSETS, 'items/%s.json' % item), {'model': {'type': 'minecraft:model', 'model': 'arcforge:item/' + item}})
            write_json(os.path.join(ASSETS, 'models/item/%s.json' % item),
                       {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'arcforge:item/' + item}})
        for fluid in ['dirty_%s_slurry' % name] + ([] if name in OLD_SLURRIES else ['%s_slurry' % name]):
            write_json(os.path.join(ASSETS, 'blockstates/%s.json' % fluid), {'variants': {'': {'model': 'arcforge:block/' + fluid}}})
            write_json(os.path.join(ASSETS, 'models/block/%s.json' % fluid), {'textures': {'particle': 'arcforge:block/fluid/slurry_still'}})
            write_json(os.path.join(ASSETS, 'items/%s_bucket.json' % fluid),
                       {'model': {'type': 'neoforge:fluid_container', 'fluid': 'arcforge:' + fluid,
                                  'textures': {'base': 'minecraft:item/bucket', 'fluid': 'neoforge:item/mask/bucket_fluid_drip'}}})
        if name not in OLD_SLURRIES:
            write_json(os.path.join(RES, 'data/c/tags/fluid/slurries/%s.json' % name), {'values': ['arcforge:%s_slurry' % name]})
        write_json(os.path.join(RES, 'data/c/tags/fluid/dirty_slurries/%s.json' % name), {'values': ['arcforge:dirty_%s_slurry' % name]})
    write_json(os.path.join(RES, 'data/c/tags/fluid/slurries.json'), {'values': ['#c:slurries/' + m['name'] for m in MATERIALS]})
    write_json(os.path.join(RES, 'data/c/tags/fluid/dirty_slurries.json'), {'values': ['#c:dirty_slurries/' + m['name'] for m in MATERIALS]})
    # The rung items, one tag a rung, for packs and filters.
    for form in FORMS:
        write_json(os.path.join(DATA, 'tags/item/ore_%ss.json' % form), {'values': [item_id(m, form) for m in MATERIALS]})


# --- Lang ---

def percent(chance):
    return '%d%%' % round(chance * 100)


def write_lang():
    path = os.path.join(ASSETS, 'lang/en_us.json')
    with open(path) as f:
        lang = json.load(f, object_pairs_hook=collections.OrderedDict)
    for material in MATERIALS:
        name, label = material['name'], material['label']
        product = material['product_label'] if material['unit'] == 1 else '%d %s' % (material['unit'], material['product_label'])
        lang['item.arcforge.%s_concentrate' % name] = label + ' Concentrate'
        lang['item.arcforge.%s_amalgam' % name] = label + ' Amalgam'
        lang['item.arcforge.%s_clump' % name] = label + ' Clump'
        lang['item.arcforge.%s_grit' % name] = label + ' Grit'
        lang['tooltip.arcforge.info.%s_concentrate' % name] = (
            'Crystallised out of %s Slurry in the Thermal Evaporator Array: the top rung of the ore ladder, 5 from one raw ore. '
            'Dissolve it in Mercury in the Chemical Reactor for %s Amalgam.' % (label, label))
        lang['tooltip.arcforge.info.%s_amalgam' % name] = (
            '%s ore or %s Concentrate dissolved in Mercury in the Chemical Reactor: 4 from one raw ore. The Induction Furnace retorts '
            'it into a %s Clump and gives back 90%% of the Mercury.' % (label, label, label))
        lang['tooltip.arcforge.info.%s_clump' % name] = (
            '%s ore roasted with Oxygen in a heated Chemical Reactor (400°C), 3 from one raw ore, or a retorted %s Amalgam. '
            'Crush it into %s Grit in the Arc Crusher.' % (label, label, label))
        lang['tooltip.arcforge.info.%s_grit' % name] = (
            'A crushed %s Clump. Sift it in the Sifter for %s, and %s %s of the time (more with a better mesh).'
            % (label, product, material['by_label'], percent(material['chance'])))
        for fluid, title in (('dirty_%s_slurry' % name, 'Dirty %s Slurry' % label), ('%s_slurry' % name, '%s Slurry' % label)):
            lang['block.arcforge.' + fluid] = title
            lang['item.arcforge.%s_bucket' % fluid] = title + ' Bucket'
            lang['fluid_type.arcforge.' + fluid] = title
        lang['tooltip.arcforge.info.dirty_%s_slurry_bucket' % name] = (
            '%s ore leached in Sulfuric or Hydrochloric Acid in the Chemical Reactor, 500 mB from one raw ore. Wash it with Water '
            'there into %s Slurry.' % (label, label))
        lang['tooltip.arcforge.info.%s_slurry_bucket' % name] = (
            'Washed Dirty %s Slurry. The Thermal Evaporator Array crystallises every 100 mB into a %s Concentrate.' % (label, label))
    # The machines' and reagents' descriptions, which named the old leach-and-precipitate route.
    for key, old, new in (
            ('tooltip.arcforge.info.chemical_reactor', 'leaches raw ore into slurry, precipitates slurry into dust,',
             'roasts, amalgamates and leaches ore for the ore ladder and washes its slurry,'),
            ('tooltip.arcforge.info.sulfuric_acid_bucket', 'Leaches raw ore into slurry in the Chemical Reactor',
             'Leaches ore into Dirty Slurry in the Chemical Reactor, the top of the ore ladder'),
            ('tooltip.arcforge.info.hydrochloric_acid_bucket', 'Leaches raw ore into slurry as Sulfuric Acid does.',
             'Leaches ore into Dirty Slurry as Sulfuric Acid does.'),
            ('tooltip.arcforge.info.arc_crusher', 'with a chance of a bonus output. Raw ores give extra dust.',
             '2 from a raw ore: the 2x rung of the ore ladder. Crushes the ladder\'s Clumps into Grit.'),
            ('tooltip.arcforge.info.arc_crushing_array_casing', 'for a three-lane crusher that doubles ores.',
             'for a three-lane crusher, each lane twice as fast as an Arc Crusher.'),
            ('tooltip.arcforge.info.induction_furnace', 'Retorts Gold and Silver Amalgam, giving',
             'Retorts the ore ladder\'s Amalgams into Clumps, giving'),
            ('tooltip.arcforge.info.sifter', 'and all of them wear out.',
             'and all of them wear out. Sifts the ore ladder\'s Grit into its dust or gem and a byproduct.')):
        if old in lang[key] and new not in lang[key]:
            lang[key] = lang[key].replace(old, new)
    lang['jei.arcforge.crushing.ore'] = 'Array: ×%s'
    lang['gui.arcforge.array.yield_value'] = 'x%s'
    lang['gui.arcforge.array.yield_hint'] = 'Ore recipes give x%s (multiblocks.arcCrushingArray.oreYield)'
    lang['jei.arcforge.chemical_reacting.leaching_yield'] = '%s Concentrates once washed and crystallised'
    lang.pop('jei.arcforge.yield', None)
    lang['jei.arcforge.chemical_reacting.roasting'] = 'Roasting'
    lang['jei.arcforge.chemical_reacting.amalgamating'] = 'Amalgamating'
    lang['jei.arcforge.chemical_reacting.washing'] = 'Washing'
    with open(path, 'w') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')


# --- The Engineer's Handbook ---

HANDBOOK = os.path.join(ASSETS, 'engineers_handbook')

LADDER_PAGES = [
    "Every ore climbs the same ladder, from 1x to 5x. Each rung turns one form into the next, so a higher rung always runs "
    "through every machine below it.\n"
    "| Rung | From one raw ore | Made in |\n"
    "| 1x | 1 ingot | a furnace |\n"
    "| 2x | 2 dust | Arc Crusher |\n"
    "| 3x | 3 Clumps | Chemical Reactor, with Oxygen and heat |\n"
    "| 4x | 4 Amalgams | Chemical Reactor, with Mercury |\n"
    "| 5x | 5 Concentrates | Chemical Reactor with acid, then the Thermal Evaporator Array |\n"
    "# The forms\n"
    "Concentrate → Amalgam → Clump → Grit → the dust or gem.\n"
    "- A Concentrate dissolves in Mercury into an Amalgam.\n"
    "- An Induction Furnace (or its Array) retorts an Amalgam into a Clump.\n"
    "- The Arc Crusher crushes a Clump into Grit.\n"
    "- The Sifter sifts Grit into the dust or gem, and sometimes a byproduct.\n"
    "# What counts as one\n"
    "An ore block counts as 2 raw ores at every rung and a raw ore block as 9, so Silk Touch is worth about what Fortune III "
    "is. Ores with no raw item (diamond, emerald, lapis, redstone, coal, Nether Quartz, Iolite, Nether Sulfur, Nether Gold "
    "and Ancient Debris) go in as the ore block and count as 1.",
    "# 2x: crushing\n"
    "The Arc Crusher makes 2 dust from a raw ore, 4 from an ore block and 18 from a raw ore block. Gem ores give twice their "
    "drop: 2 Diamonds, 12 Lapis, 8 Redstone.\n"
    "# 3x: roasting\n"
    "Raw ore and 300 mB of Oxygen in a Chemical Reactor heated to 400°C or more (20 HU/t through its Heat faces) make 3 "
    "Clumps. Crush each into Grit and sift it.\n"
    "# 4x: amalgamating\n"
    "Raw ore and 400 mB of Mercury in the Chemical Reactor make 4 Amalgams. An Induction Furnace retorts each into a Clump "
    "and gives 90 mB of the Mercury back into its by-product tank, so a raw ore costs 40 mB of Mercury. Then as 3x.",
    "# 5x: leaching\n"
    "- Raw ore and 250 mB of Sulfuric or Hydrochloric Acid in the Chemical Reactor make 500 mB of Dirty Slurry.\n"
    "- 100 mB of Dirty Slurry and 100 mB of Water wash into 100 mB of Slurry, with a small chance of Slag.\n"
    "- The Thermal Evaporator Array crystallises every 100 mB of Slurry into a Concentrate (600 HU, 60 mB of Water back).\n"
    "- A Concentrate and 100 mB of Mercury make an Amalgam. Then as 4x.\n"
    "# Byproducts\n"
    "Sifting Grit sometimes gives a second dust, more often with a better mesh: Nickel from Iron, Gold from Copper, Silver "
    "from Gold and Lead (Galena, 20%), Lead from Silver and Bismuth, Iron from Nickel and Tungsten, Cinnabar from Redstone, "
    "Sulfur from Lapis and Coal, Carbon Dust from Diamond. Each Grit's tooltip names its own.",
]


def edit_entry(name, edits=(), items=(), pages=()):
    path = os.path.join(HANDBOOK, 'entries/%s.json' % name)
    with open(path) as f:
        entry = json.load(f, object_pairs_hook=collections.OrderedDict)
    for old, new in edits:
        if not any(old in page.get('text', '') or new in page.get('text', '') for page in entry['pages']):
            raise ValueError('%s: the Handbook no longer says: %s' % (name, old))
        for page in entry['pages']:
            if old in page.get('text', '') and new not in page.get('text', ''):
                page['text'] = page['text'].replace(old, new)
    for item in items:
        if item not in entry['items']:
            entry['items'].append(item)
    for page in pages:
        if not any(page == existing.get('text') for existing in entry['pages']):
            entry['pages'].append(collections.OrderedDict(type='text', text=page))
    with open(path, 'w') as f:
        f.write(json.dumps(entry, indent=2, ensure_ascii=False) + '\n')


def write_handbook():
    show = ['iron', 'gold', 'lead', 'diamond', 'redstone']
    items = ['arcforge:arc_crusher', 'arcforge:sifter', 'arcforge:chemical_reactor', 'arcforge:induction_furnace', 'arcforge:mercury_bucket']
    for name in show:
        items += ['arcforge:%s_%s' % (name, form) for form in FORMS] + ['arcforge:dirty_%s_slurry_bucket' % name]
    entry = collections.OrderedDict(title='Ore Processing', icon='arcforge:iron_clump', items=items,
                                    pages=[collections.OrderedDict(type='text', text=text) for text in LADDER_PAGES])
    with open(os.path.join(HANDBOOK, 'entries/ore_processing.json'), 'w') as f:
        f.write(json.dumps(entry, indent=2, ensure_ascii=False) + '\n')
    path = os.path.join(HANDBOOK, 'book.json')
    with open(path) as f:
        book = json.load(f, object_pairs_hook=collections.OrderedDict)
    processing = next(chapter for chapter in book['chapters'] if chapter['id'] == 'processing')
    if 'ore_processing' not in processing['entries']:
        processing['entries'].insert(processing['entries'].index('sifter') + 1, 'ore_processing')
    with open(path, 'w') as f:
        f.write(json.dumps(book, indent=2, ensure_ascii=False))
    edit_entry('arc_crusher', [
        ('Raw ores give a dust and a 25% chance of another; ore blocks give two.',
         'A raw ore gives 2 dust and an ore block 4: the 2x rung of the ore ladder (see Ore Processing). It also crushes the '
         "ladder's Clumps into Grit."),
        ('Vanilla ores give extra: 6 redstone, 8 lapis, 2 diamonds or 2 emeralds.',
         'Gem ores give twice their drop: 8 redstone, 12 lapis, 2 diamonds or 2 emeralds.')])
    edit_entry('arc_crushing_array', [
        ('60% less FE per operation, and ores give double.',
         '60% less FE per operation. It crushes what the Arc Crusher does, for the same yield (a pack can set '
         'multiblocks.arcCrushingArray.oreYield to multiply ores).')])
    edit_entry('induction_furnace', [
        ('It also retorts Gold and Silver Amalgam into 4 Dust each, giving the Mercury back',
         "It also retorts the ore ladder's Amalgams into Clumps (see Ore Processing), giving 90% of the Mercury back")])
    edit_entry('induction_furnace_array', [
        ('blast furnace recipes for what has no furnace recipe.',
         'blast furnace recipes for what has no furnace recipe. It retorts Amalgams too: the Mercury collects in one '
         'by-product tank (shown on the read-out) and leaves by By-product ports.')])
    edit_entry('ores', [
        ('crushing gives two dust per ore, so crush first.',
         'crushing gives two dust per raw ore, and the ore ladder up to five (see Ore Processing).'),
        ('Drops Rock Salt, which crushes into 2 Salt (it doesn\'t smelt).', 'Drops Rock Salt, which crushes into 2 Salt (it doesn\'t smelt).')])
    edit_entry('galena_and_lead', [
        ('crush it into Lead Dust (with a 10% chance of Silver Dust), leach it in the Chemical Reactor into Lead Slurry,',
         'crush it into Lead Dust (with a 10% chance of Silver Dust), take it up the ore ladder (its Grit sifts out Silver '
         'Dust 20% of the time),')])
    edit_entry('uraninite', [
        ('The Arc Crusher makes 2 Uraninite Dust from the ore, 1 (and a 25% chance of another) from Raw Uraninite; the Arc '
         'Crushing Array doubles the ore.',
         'The Arc Crusher makes 2 Uraninite Dust from Raw Uraninite and 4 from the ore; the ore ladder takes it up to 5 a raw '
         'ore (see Ore Processing).')])
    edit_entry('chlor_alkali', [
        ('the Arc Crusher grinds each into 2 Salt (4 in the Arc Crushing Array).',
         'the Arc Crusher grinds each into 2 Salt, and the ore ladder gets up to 5.')])
    edit_entry('chemical_processing', [
        ('# Leaching (×3)\n- Raw ore + 250 mB Sulfuric Acid (or Hydrochloric Acid) makes 300 mB of that metal\'s Slurry. An ore '
         'block takes 500 mB and makes 600 mB; a raw ore block, 2,250 and 2,700.\n- Works for iron, copper, gold, silver, nickel, '
         'tungsten and bismuth. Fluorite and arcite are gems and aren\'t leached.\n# Precipitating\n- 100 mB Slurry + 100 mB Water '
         'makes one dust, with a small chance of Slag.\n- So a raw ore gives 3 dust and an ore block 6, against 2 and 4 from the '
         'Arc Crushing Array.',
         '# The ore ladder\nThe reactor does four of the ore ladder\'s steps (see Ore Processing), for every ore:\n- Roasting: raw '
         'ore + 300 mB Oxygen, heated to 400°C, makes 3 Clumps.\n- Amalgamating: raw ore + 400 mB Mercury makes 4 Amalgams; a '
         'Concentrate + 100 mB makes 1.\n- Leaching: raw ore + 250 mB Sulfuric Acid (or Hydrochloric Acid) makes 500 mB of '
         'Dirty Slurry.\n- Washing: 100 mB Dirty Slurry + 100 mB Water makes 100 mB of Slurry, with a small chance of Slag.\nAn ore '
         'block counts as 2 raw ores and a raw ore block as 9.'),
        ('Run one reactor for acid, one for leaching and one for precipitating, joined with fluid conduits.',
         'Run one reactor for acid, one for leaching and one for washing, joined with fluid conduits.')],
        items=['arcforge:dirty_iron_slurry_bucket'])
    edit_entry('mercury', [
        ('# Amalgamation\nRaw Gold or Raw Silver dissolved in 100 mB of Mercury in the Chemical Reactor gives Gold or Silver '
         'Amalgam.\nThe Induction Furnace (not its Array) retorts an amalgam into 4 of that metal\'s Dust, one more than '
         'leaching, and gives 90 mB of the Mercury back into its by-product tank. Drain it through By-product faces.',
         '# Amalgamation\nAny raw ore dissolved in 400 mB of Mercury in the Chemical Reactor gives 4 of its Amalgams: the 4x '
         'rung of the ore ladder (see Ore Processing). A Concentrate takes 100 mB for one.\nThe Induction Furnace or its Array '
         'retorts an Amalgam into a Clump and gives 90 mB of the Mercury back into its by-product tank. Drain it through '
         'By-product faces.')])
    edit_entry('sifter', [
        ('Arcite never turns up in a sieve.',
         'Arcite never turns up in a sieve.\nIt also sifts the ore ladder\'s Grit into its dust or gem, every time, with a '
         'chance of a byproduct that a better mesh raises (see Ore Processing).')])
    edit_entry('thermal_evaporator', [
        ('| 250 mB Brine | 1 Salt + 25 mB Lithium Brine | 200 mB | 1,800 HU |',
         '| 250 mB Brine | 1 Salt + 25 mB Lithium Brine | 200 mB | 1,800 HU |\n| 100 mB of an ore\'s Slurry | 1 Concentrate | 60 mB '
         '| 600 HU |')])


def main():
    write_recipes()
    write_handbook()
    write_resources()
    write_lang()
    import ore_ladder_textures
    ore_ladder_textures.main(MATERIALS)


if __name__ == '__main__':
    main()
