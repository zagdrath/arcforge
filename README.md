<p align="center">
  <img src=".github/assets/banner.png" alt="Arcforge" width="1005">
</p>

<p align="center">
  A Forge Energy technology mod for Minecraft 26.3 on NeoForge.
</p>

## About

Arcforge adds machines that generate and use Forge Energy (FE). All machines expose energy, fluids
and items through NeoForge's standard capabilities, so they connect to cables, pipes and machines
from any other NeoForge mod that uses FE. Other mods can also monitor and control Arcforge machines, and
store and move its gases, through its API; see [docs/API.md](docs/API.md).

Requires NeoForge **26.3.0.37-beta or newer**. Curios API is included in the mod jar and supplies a dedicated Jetpack
accessory slot, so a jetpack can be worn alongside a chestplate. Flight modes, controls and the fuel HUD work in either
slot; an armored jetpack's armor attributes apply when worn in the chest slot.

Every Arcforge machine, fluid tank and energy cell appears in the **Arcforge: Machines** creative tab, along with
the creative-only [Creative Fluid Tank, Pressurized Cylinder and Energy Cell](#creative-storage). The Creative Vault is in
**Arcforge: Logistics**.

## Questline

With [Hibiscus Quests](https://github.com/hibiscus-software/hibiscus-quests) installed (optional), its quest book has
Arcforge's questline: 21 chapters in seven groups under an Arcforge heading (Foundations, Power Generation, Petroleum, Chemistry, Agriculture,
Nuclear and Fusion) and 300 quests that follow the recipes from the Wrench to molten salt reactors, covering every item you can
get in survival. Every chapter shows its whole map from the start; quests stay greyed out until what they need is
done, and a chapter's first quests wait for the alloy or part it starts from. Every quest is listed in
[docs/QUESTLINE.md](docs/QUESTLINE.md). A modpack can change or replace the chapters in its own Hibiscus Quests files,
or hide them with `disabled_sources: ["arcforge"]`.

The chapters ship as data in `data/arcforge/hibiscusquests/`, generated from `tools/hibiscusquests/` (one Python
module per chapter): edit a module, then run `python tools/hibiscusquests/export_hibiscus.py .`, which checks every
item, dependency and gate and that every survival item is covered (`--check-only` to just check). Quest tasks use
Arcforge's triggers: `arcforge:multiblock_formed` (`multiblock`, optional `min_length`), `arcforge:machine_produced`
(optional `item`, `fluid`, `recipe_category`), `arcforge:turbine_full_speed` (`multiblock`, optional `min_length`,
`min_signal`), `arcforge:oxy_fuel` (`min_temperature`) and `arcforge:machine_linked` (optional `multiblock`,
`min_distance`).

## Machines

### Power and heat

```
coal / charcoal / coal block --[Combustion Plant]--> FE      (simple, least FE per coal)
coal / charcoal / coal block --[Firebox]--> heat (HU)            (up to 1,100°C)
coal, Coal Coke, burner fuels --[Firebox Array]--> heat (HU)     (up to 50,400 HU/t, 1,300°C; 1,400°C on Hydrogen)
lava (tank, pipes, nearby blocks) --[Geothermal Plant]--> heat   (up to 1,400°C)
heat --[Thermoelectric Plant]--> FE                              (hotter heat = more FE)
```

**Heat.** Heat machines store heat (HU) in a buffer. Their temperature rises from 20°C when the
buffer is empty to the machine's maximum when it's full. Heat leaves through faces set to **Heat**,
either into a touching machine's heat face (up to 100 HU/t, or a Solar Thermal Array's whole output) or
through thermodynamic conduits.
It only ever flows from a hotter machine into a colder one.

| Machine | Makes | Buffer | Max temp | Notes |
|---|---|---|---|---|
| Combustion Plant | 40 FE/t | 50,000 FE | — | Fuel burns at 2× furnace speed: 32,000 FE per coal |
| Firebox | 80 HU/t | 40,000 HU | 1,100°C | Fuel burns at 2× furnace speed: 64,000 HU per coal |
| Geothermal Plant | 80 HU/t from lava, plus passive | 60,000 HU | 1,400°C | 1 mB/t of lava: 80,000 HU per bucket |
| Thermoelectric Plant | FE from heat | 20,000 HU + 50,000 FE | 1,100°C | Takes up to 80 HU/t |

- **Fuel** for the Combustion Plant and Firebox is `#arcforge:combustion_fuel` (coal,
  charcoal, blocks of coal, Bio-Coal and its block). A Flue Gas face collects their Carbon Dioxide (see Carbon
  capture). Both pause while their buffer is full, keeping the rest of the burning item.
- **Geothermal Plant:** fill its 8,000 mB lava tank with lava buckets in the slot, by right-clicking
  with a bucket, or by piping lava into an input face. Touching lava source blocks add 40 HU/t each and
  magma blocks 16 HU/t each (all six sides count), even with an empty tank; they're never used up. It makes
  no FE itself.
  - **Self-sufficient power:** a plant with lava on five sides makes 200 HU/t at 1,400°C forever, with
    no fuel and no pumping. About 25 of them run a full 9-long Steam Turbine Array (Boiler plus
    Superheater). Move the heat with Tempered (200 HU/t) or Hardened (800 HU/t) thermodynamic
    conduits; a touching machine only takes 100 HU/t.
- **Thermoelectric Plant:** heat passes through it in proportion to how full its buffer is (up to
  80 HU/t when full), and becomes FE at an efficiency set by its temperature: 0% at 100°C,
  50% at 600°C and 100% at 1,100°C. It can't get hotter than what feeds it, so a Firebox gets it close to 100% (about 64,000 FE
  per coal), while a Geothermal Plant at 1,400°C drives it past 100%, up to 115%.
  It takes a few minutes to warm up.
- The Combustion and Thermoelectric Plants push up to 200 FE/t out of their energy faces.
- **Power multiplier.** `power.generationMultiplier` (default 1.0, 0.1 to 100) multiplies the FE every generator makes,
  where it makes it: the Combustion Plant, Thermoelectric Plant, Steam Turbine Array and Gas Turbine Array. Heat and
  steam aren't multiplied, so a heat → steam → FE chain is multiplied once. Output caps and FE buffers grow with it, the
  GUIs, Jade and the Handbook show the multiplied numbers, and the Electrolyzer's energy floor follows it (hydrogen
  never becomes free power).

**Firebox Array.** A hollow box of Firebox Array Casings with one Firebox Array Controller in a side wall (not on an
edge), facing out: 3 to 7 by 3 to 7 across and 3 to 7 tall. The twelve edges are casings; the
walls, floor and roof may be Pressure Glass, and through them you see the fire on its firebrick-lined floor.

- The largest (7×7×7) makes `power.burners.fireboxArray.heatPerTickAtMaxSize` (50,400) HU/t, all the largest
  (7×7×16) Steam Boiler Array takes; a smaller one makes its share by volume (× volume ÷ 343): 3,967 HU/t for a 3×3×3.
  Its heat buffer (10,000 HU per block, full at 1,400°C), fuel tank (1,000 mB per block) and oxygen tank (200 mB per
  block) scale with it.
- Solid fuels (`#arcforge:combustion_fuel`) give a Firebox's heat per item (64,000 HU a coal) at 1,100°C; Coal Coke
  gives 1.5× a coal's (its block 1.5× a coal block's) at 1,300°C. Liquid and gas fuels (`arcforge:burner_fuels`) give
  the Fuel Burner's HU per mB at their own burn temperature.
- It finishes the item it started, then burns its tank before the next item, and pauses while it's as hot as its fuel
  burns. Oxygen through an Oxygen port gives oxy-fuel: +300°C (up to 1,600°C), 1.25× heat per fuel, 3.125 mB of oxygen
  per 1,000 HU.
- Ports (set with the Wrench): Input (fuel items, liquids and gases), Oxygen, Heat (out, as fast as it burns). A held
  bucket of fuel fills it through the controller.

**Solar Thermal Array** (Tempered tier). A 2x2 tower exactly 4 tall: three layers of Solar Thermal Array
Casings with one controller in the bottom layer, facing out of the tower, and four Solar Collectors on
top. Formed, it becomes one model: a tower base, a mast and a parabolic trough mirror whose receiver tube
glows from grey through dull red to orange as it heats. The trough follows the sun (and stows face down at
night and in thunderstorms), and the receiver takes in heat by it:

| Condition | Effect |
|---|---|
| Sun | sin(time of day): nothing at night, about 70% at 9:00, 100% at noon |
| Weather | rain or snow ×0.3, thunderstorm ×0.1 (stowed) |
| Tracking axis | the controller's facing: north or south ×1.0, east or west ×0.7 |
| Biome | hot (desert, badlands, savanna) ×1.2, cold ×0.85 |
| Collectors | each one that can't see the sky loses a quarter |

At clear noon on the north-south axis it makes 600 HU/t at 1,100°C. The temperature follows the same factors,
up to 1,100°C: in clear weather it's above 500°C (High-Pressure Steam) from about 7:45 to 16:15, and above
900°C (a Superheater Array, or Superheated Steam) from about 9:40 to 14:20. On the east-west axis (×0.7) it
tops out at about 780°C, too cool to superheat.
It holds 16,000 HU and gives heat out of its heat ports (a new tower has one on the bottom block behind
the controller), at its whole output even into a touching machine. A boiler it feeds climbs toward the
receiver's temperature (see the Steam Boiler Array); set to High-Pressure, it stays at 500°C or more in the rain and
overnight rather than cooling into plain Steam. A buffer hotter than the sun now allows cools off over a few seconds. No sky, no heat:
it does nothing in the Nether or the End. Everything is configurable (`power.generators.solarThermalArray`).

### Steelmaking and alloys

```
coal        --[Carbonizer]--> coal coke + 250 mB creosote   (600 ticks)
carbon dust --[Carbonizer]--> coal coke                     (300 ticks, no creosote)
log         --[Carbonizer]--> charcoal + 100 mB creosote    (400 ticks; any log that burns)
metal + additive(s) + coal coke --[Arcforge Furnace]--> result + slag
```

The Carbonizer takes Speed Upgrades (its Upgrades tab, up to 8): each batch bakes 2^(n/2) times as fast, ×16 at 8,
so its coke and creosote keep up with a maxed Firebox Array.

**Arcforge Furnace.** Four inputs: the metal, two additive slots and coal coke, which is both its fuel and
its reagent (it keeps back what each smelt uses; a coke block counts as nine). Burning coke heats it towards
1,600°C, and a smelt only progresses above its recipe's minimum. A recipe's two additives can sit in either
additive slot, and an additive a recipe doesn't have needs its slot empty, so an alloy's metal never makes
steel by accident. Input ports send metals to the metal slot, coke to the coke slot and additives to the
additive slot already holding them (else the first empty one). Recipes are data-driven
(`arcforge:arcforge_smelting`: `metal`, optional `additive` and `additive_2`, `coke`, `result`, `byproduct`,
`time`, `min_temp`).

| Makes | Metal | Additives | Coke | Time | From |
|---|---|---|---|---|---|
| 1 Steel Ingot | 1 iron | — | 1 | 400 | 1,200°C |
| 4 Steel Ingot (+6 slag) | 4 iron | 1 fluorite crystal | 4 | 1,000 | 1,200°C |
| 2 Wrought Alloy | 2 iron | 1 gold | 1 | 400 | 1,200°C |
| 2 Tempered Alloy | 2 steel | 2 copper | 1 | 500 | 1,300°C |
| 2 Hardened Alloy | 2 steel | 2 amethyst shards + 1 nickel plate | 2 | 600 | 1,400°C |
| 2 Arcforged Alloy | 2 Hardened Alloy | 2 Carbon Fiber + 1 Arcite-Tungsten Composite | 2 | 800 | 1,500°C |

Each also gives 1 slag unless noted. **Tier alloys** are the material of every tiered block and item: conduits, cells,
tanks, cylinders and the portables are crafted from their tier's alloy, and each tier upgrades into the next
(the `arcforge:tier_upgrade` recipe keeps what it holds). The machine array casings need Tempered Alloy.
Crushing coal ore (2 carbon dust + a chance of a third) and carbonizing the dust is the high-yield coke route.
Carbon Fiber comes from the Distillation Array's pitch, so the top tier needs distillation.

**Arcforge Furnace Array.** A solid 3x3x3 cube of Arcforge Furnace Array Casings (crafted from Arcforge Furnace Bricks,
steel plates, Tungsten Heating Coils and Tempered Alloy, 4 at a time) forms an electric arc furnace that runs every
`arcforge:arcforge_smelting` recipe by the same rules, in three lanes at once, on FE alone:

- **Heat:** the arc heats the bath toward 1,600°C at 4°C a tick, drawing 512 FE/t while it heats; it holds there while it
  has work, and cools 2°C a tick with no FE or no work. A lane smelts only above its recipe's minimum.
- **Coke** is only a reagent: one shared coke slot gives each recipe its coke (a block counts as nine). It never burns.
- **Lanes:** each has a metal slot, two additive slots, a result slot and a slag slot, and runs at half the recipe's time
  for 256 FE/t. Input ports route items as the furnace's do, across the lanes. Speed and Energy upgrades fit.
- **Oxygen** (or Oxy-Acetylene) boosts each smelt as in the furnace, and the recipes' experience is banked as Liquid
  Experience, given out of Experience ports.
- **Recycling** (`arcforge:recycling`, the array only): worn steel, iron, gold and Arcforged tools, weapons and armour,
  Foundry armour, chainmail and horse armour melt back into their metal, scaled by the durability left (`count` ×
  remaining ÷ max: whole ingots, the rest as nuggets where `nugget` is set; nothing left gives 1 Slag). Enchantments are
  lost. Fields: `ingredient`, `result`, `count`, optional `nugget`, `min_temp`, `time`, optional `byproduct`.
- **Model:** formed, it's drawn as a compact, blocky electric arc furnace on a plinth: a chamfered vessel (refractory
  brick below, riveted panels above), a stepped roof with three graphite electrodes clamped to a beam, the transformer
  and its copper busbar, the slag door, charging chute, tapping spout over a ladle, oxygen valve and a square fume duct.
  While it runs only the slag door's slot glows; the casings give off no light. Its ports start on those spots: Input at the chute, Output
  at the spout, By-product at the slag door, Energy at the transformer's terminal box.

Steel through it costs 1 coke and 51,200 FE an ingot (plus the warm-up), against the coke furnace's 1 coke reagent and about
half a coke of fuel; it makes 18 a minute to the furnace's 3.

### Steel tools and armour

Steel sits between iron and diamond, and mines at iron level (obsidian, ancient debris and Arcite still need
diamond). All of it repairs with Steel Ingots.

- **Tools** (sword, pickaxe, axe, shovel, hoe): vanilla recipes with Steel Ingots and sticks. 500 uses,
  7.0 mining speed.
- **Armour:** 2 / 7 / 5 / 2 armour and 1.0 toughness per piece.
- **Steel Hammer** (a pickaxe) and **Steel Excavator** (a shovel): three Steel Blocks on two Steel Rods (the
  Excavator takes one block). They break a 3×3 facing the side you hit, 1 durability per block, 1,500 uses, at
  70% of the speed.
  - The other 8 only break if the tool is good against them and they're no harder than the block you hit.
    Chests and other block entities, and unbreakable blocks, are skipped.
  - Each block fires its own break event, so claims and protection mods can stop it.
  - Sneak to break a single block. An outline shows what will break.

### Foundry Suit

Armour from Rock Wool, Slag Wool and Steel Plates, repaired with Rock Wool. Each piece cuts fire, campfire and
magma damage by 25%; the full set makes you immune to it and gives an 8-second **lava shield** (a bar over the
hotbar) that refills a minute after you leave the lava.

### Jetpacks

Worn in the chest slot or the included Curios Jetpack slot, in Tempered, Hardened and Arcforged tiers (16,000 / 64,000 / 256,000 mB tanks). A
jetpack holds one gas at a time, filled in a Pressurized Cylinder's slots or by clicking a Gas Cartridge onto it
in your inventory.

| Fuel | Thrust | mB/t | Exhaust |
|---|---|---|---|
| Steam | 0.10 | 10 | steam puffs |
| High-Pressure Steam | 0.13 | 8 | steam puffs |
| Superheated Steam | 0.16 | 6 | steam puffs |
| Hydrogen | 0.20 | 4 | blue flame |

- **Modes** (the Jetpack Mode key, H by default): Normal thrusts while you hold jump and steers with the movement
  keys; Hover holds your height in the air (jump climbs, sneak sinks, both together hold it so
  you can shift-click) for 1.5x the fuel; Distance thrusts forward while jump is held (sneak descends), with higher
  tiers travelling faster; Off doesn't fire.
- A gauge left of the hotbar shows the fuel and mode. Flying clears fall damage, and the server won't kick you
  for it.
- **Armored Jetpack:** craft a jetpack beside a Steel Chestplate to make the matching armored item, preserving fuel
  and settings. It provides 7 armor and 1 toughness when worn in the chest slot, and has its own tier-upgrade recipes.
- **Long Fall Boots:** cancel all fall damage for 1,000 FE per damaging landing, storing 256,000 FE. Craft beside
  Steel Boots to make Armored Long Fall Boots (2 armor, 1 toughness), preserving stored charge and the custom name.
- Fuels are the data map `arcforge:jetpack_fuels`; tank sizes, climb speed and hover cost are in the config.

### Arc Drill and Arc Saw

FE-powered tools that never break, in three tiers: charge them in an Energy Cell or a Battery slot.

| | Tempered | Hardened | Arcforged |
|---|---|---|---|
| FE | 100,000 | 400,000 | 1,600,000 |
| Charge rate | 2,000 FE/t | 8,000 FE/t | 32,000 FE/t |
| Speed | 8 | 10 | 14 |
| Mines | diamond level | netherite level | netherite level |
| Module slots | 2 | 3 | 4 |

- The **Arc Drill** is a pickaxe and shovel (and makes paths); the **Arc Saw** is an axe (and strips logs), and
  fells whole trunks (sneak + right-click toggles Felling).
- **FE per block:** 50 x (1 + 0.25 x hardness), plus each active module's share: stone 69 FE, deepslate 88,
  obsidian 675. With too little FE they don't dig.
- **Modules** (right-click in the air to install; sneak + scroll to switch one on or off):
  - Area: a 3x3 (5x5 on Arcforged), with the Steel Hammer's rules, +25% FE;
  - Silk Touch (+100%) or Fortune I / II / III (+50% per level), never both on;
  - Vein Mining: up to 64 connected ore blocks (the Saw fells up to 256 logs), +25%;
  - Speed: digs 50% faster, +50%.
- They whir and buzz while cutting, and the drill's auger spins and the saw's chain runs in your hand.

### Ores

Ten ores generate in stone and deepslate (Silver, Nickel, Tungsten as wolframite ore, Fluorite, Bismuth,
Arcite, Halite, Spodumene, and the nuclear tier's Uraninite and Galena). Each drops its raw item (Fortune works; Silk Touch drops the ore), and has a raw block and a storage
block. Raw items, ores and dusts smelt into the ingot or crystal (twice as fast in a blast furnace, and in the
Induction Furnace), and the Arc Crusher gives 2 dust per ore (+25%), 1 per raw item (+25%), 9 per raw block
and 1 per ingot. Arcite needs a diamond pickaxe and glows (ores 5, raw block 9, block 12). Every recipe
takes the common tags (`c:ingots/silver`, `c:gems/arcite`, ...), so other mods' silver works too.

| Ore | Veins / chunk | Vein size | Height | Used for |
|---|---|---|---|---|
| Silver | 8 | 9 | -32 to 64 (peaks mid) | batteries, trough mirrors |
| Nickel | 6 | 8 | -64 to 16 (peaks mid) | Invar, Hardened Alloy, turbine casings |
| Fluorite | 8 | 8 | -16 to 48 | Pressure Glass, steel flux |
| Bismuth | 8 | 8 | 0 to 56 | thermocouples |
| Tungsten | 6 | 6 | -64 to -16 | heating coils, the Arcforged composite |
| Arcite | 4 | 5 | -64 to -40 | Arcforged conduits and upgrades |
| Halite | 1 bed in 4 chunks | flat beds, radius 11 | -32 to 40 | Salt (Rock Salt crushes into 2) |
| Spodumene | 3 (+6 pegmatite veins of 10 under mountains and badlands, Y 0 to 160) | 7 | -48 to 48 | lithium, for the Battery Array |
| Uraninite | 2 | 4 | -64 to 24 (mostly below 0) | uranium (see Nuclear) |
| Galena | 8 | 9 | -16 to 64 | lead, and a little silver |

**Spodumene** (lithium) doesn't smelt: the Arc Crusher grinds it into Spodumene Dust for the Chemical Reactor (see
Lithium and batteries). A stone pickaxe mines it.

**Iolite** is the End's ore, in End Stone only: 3 veins of 6 per chunk on the main island and 8 veins of 7 on the outer
islands, Y 0 to 80 (`world.ores.iolite`, `world.ores.ioliteOuter`). It needs an iron pickaxe and drops Iolite Crystals straight
away (Fortune works; Silk Touch drops the ore); the Arc Crusher gives 2 Iolite Dust per ore. It makes the Link Conduit
and the Wired Machine Link.

**Halite** is different: it forms wide, flat beds rather than veins, one layer thick, and three layers thick under
deserts and oceans (`haliteBeds`). It drops Rock Salt, which doesn't smelt; the Arc Crusher grinds it into Salt.

**Invar**: 2 iron dust + 1 nickel dust make 3 invar dust, which smelts into invar ingots. **Plates** (silver,
nickel, tungsten, invar) come from the Metal Press. **Components**: the Tungsten Heating Coil (Induction
Furnace and its array), the Thermocouple (Thermoelectric Plant and its upgrade) and the Arcite-Tungsten
Composite (1 tungsten plate + 2 arcite crystals, for Arcforged Alloy). Each ore's generation is set in the
`ores` config (and all but arcite can be turned off); turning one off keeps its items and recipes.

### Crushing

**Arc Crusher.** Crushes ores and materials into dusts with FE: 20 FE/t for 200 ticks (4,000 FE an
operation), with a bonus output rolled once per operation. It stores 20,000 FE and takes up to
200 FE/t. Raw iron gives 1 iron dust (plus a 25% bonus), iron ore 2, ingots 1, and raw-ore blocks 9.
Coal and charcoal give carbon dust, a furnace fuel (half a coal). Iron, copper, gold, ancient debris
and quartz dust smelt back (twice as fast in a blast furnace). Flint crushes into 2 Silica Dust and Quartz into 4
(see Silica and silicon). Recipes are data-driven (`arcforge:crushing`).

**Arc Crushing Array.** Place 27 Arc Crushing Array Casings as a solid 3x3x3 cube. It forms into one
machine facing the player who completed it (turn it with the wrench), and any casing opens its GUI.
Three lanes crush in parallel, twice as fast as the Arc Crusher and for 60% less FE an operation
(16 FE/t per working lane), and ore recipes give **double** the main output (raw iron gives 2 dust, iron
ore 4); ingots, gems and blocks are not doubled. It stores 100,000 FE and takes up to 1,000 FE/t.
It does IO through its ports (see Multiblock ports): a new one has an input in the middle of the top,
an output in the middle of the bottom and energy in the middle of the back; input ports feed the lane
holding the fewest items. Breaking any casing reverts it to loose casings; the contents stay in the centre casing.

### Sifting

```
Gravel --[Sifter + mesh]--> flint 25%, iron dust 8%, copper dust 10%, gold dust 2%, silver dust 2.5%, nickel dust 3%
Sand / red sand --[Sifter]--> gold dust 2%, Nether Quartz 5%, fluorite dust 3%, bismuth dust 2%
Cobbled deepslate --[Arc Crusher]--> Deepslate Gravel --[Sifter]--> tungsten dust 5%, iron 3%, gold 1.5%, silver 1.5%
```

**Sifter** (Wrought). Sieves a block every 5 seconds at 20 FE/t (`machines.processing.sifter`), rolling each find on its own
(`arcforge:sifting`: `ingredient`, `outputs` of `item` and `chance`, optional `time` and `energy_per_tick`). It needs a
**Sifter Mesh** in its mesh slot: Steel (base), Invar (chances x1.25, 1.5x as fast), Tungsten (x1.5, 2x as fast) or Silicon
Carbide (x1.75, 2.5x as fast), worn a point a block (`meshWearChance`) until it breaks after 256, 512, 1,024 or 2,048 blocks; Unbreaking makes it last longer, as it
does a tool. Arcite never sifts. Blocks and meshes in
on top, finds out underneath (six slots), FE at the back; Speed and Energy upgrades.

### Pressing

**Dies.** A Plate Die, Gear Die or Rod Die goes in a press's die slot and decides what it makes. Dies
don't stack and are never used up, and only players can put them in or take them out: hoppers and
pipes never touch the die slot.

**Metal Press.** Presses steel ingots into parts with FE: 20 FE/t for 100 ticks (2,000 FE an
operation). A plate die makes 1 Steel Plate from 1 ingot, a gear die 1 Steel Gear from 4, a rod die 2
Steel Rods from 1. With no die it reads "No die"; taking the die out mid-operation starts it over. It
stores 20,000 FE and takes up to 200 FE/t. Automation only feeds it what its die presses. Recipes are
data-driven (`arcforge:pressing`), so other metals can add their own.

**Metal Pressing Array.** Place 27 Metal Pressing Array Casings as a solid 3x3x3 cube; it forms like
the Arc Crushing Array. Three lanes press in parallel, each with its own die, so plates, gears and rods
can run side by side. Each lane is twice as fast as the Metal Press and uses 60% less FE an operation
(16 FE/t per working lane). It stores 100,000 FE and takes up to 1,000 FE/t. Input faces feed a lane
whose die presses the item (the one holding the fewest first) and refuse anything no lane can use.

**Diamond Press** (Hardened). Presses 4 Graphite into a Diamond (`arcforge:diamond_pressing`) for 2,000,000 FE and
240,000 HU over 60 seconds, and only at 1,400°C or hotter, so its heat has to come from something hotter still (oxy-fuel,
or a Firebox Array burning Coal Coke with oxygen). All of it is in `machines.processing.diamondPress`. Graphite in on top, Diamonds
out underneath, heat into the left, FE into the back; Speed, Energy and Heat upgrades.

**Electron Beam Accelerator.** Irradiates items with FE alone (`arcforge:irradiating`): Synthetic Quartz into an
Amethyst Shard for 80,000 FE over 10 seconds, and Raw Rubber into Rubber without Sulfur. Synthetic Quartz is grown in
the Hydrothermal Carbonizer from Iron-Doped Silica (8 Silica Dust and an Iron Dust). The FE and time are in
`machines.processing.electronBeamAccelerator`. Items in on top, out underneath, FE into the back; Speed and Energy
upgrades. Budding Amethyst comes from the Infuser (an Amethyst Block in 1,000 mB of Sodium Silicate).

### Steam

**Gases.** Steam comes in three grades, each its own gas: Steam, High-Pressure Steam and Superheated
Steam. Exhaust Steam, Hydrogen and Oxygen are gases too. Gases are fluids lighter than air (or tagged `#arcforge:gases`). They travel only in Pressurized
Conduits and Pressurized Cylinders, which carry nothing else; Fluid Conduits and Fluid Tanks refuse
them. A tank or network holds one gas at a time.

**Pressurized Conduits** move 400 / 1,600 / 6,400 / 25,600 mB/t (twice a fluid conduit) and hold
2,000 mB each; they glow in the colour of the gas while they hold or move it. **Pressurized Cylinders** hold 64,000 / 256,000 / 1,024,000 /
4,096,000 mB, keep their gas when broken, and show their fill on a gauge (and to comparators). Their GUI's
top slot empties a Gas Cartridge into the cylinder and the bottom one fills it.

**Electric Pump.** Pumps the fluid source directly below it: a bucket every 20 ticks for 10 FE/t. The
source is removed, except water with two or more water sources beside it, which is infinite. It
pushes up to 1,000 mB/t out of its top. Takes Speed and Energy upgrades. On water in an ocean or beach
biome it pumps Seawater instead (for the Thermal Evaporator Array).

**Steam Boiler Array.** Boils water into steam with heat. It is a hollow box of Steam Boiler Array Casings
and Pressure Glass on a footprint 3 to 7 by 3 to 7, 3 to 16 blocks tall.

- In a 3×3 tower only the 8 corners must be casings, so whole walls can be windows; in a bigger one all
  twelve edges must be casings. The water and steam show through the glass.
- It forms from the casings and glass joined to the block you place last, so keep other loose casings and
  glass from touching it (or it forms only as a 3×3, if it can).
- The steam grade depends on its temperature. Each grade's band runs up to the next one's temperature:
  - Steam from 100°C (8 HU/mB in a 3×3×3);
  - High-Pressure from 500°C (12 HU/mB);
  - Superheated from 900°C (16 HU/mB).
- **Bigger is cheaper.** Heat per mB is multiplied by (sections ÷ 3)^-0.2: a 3×3×12 pays 76% of a 3×3×3's, a
  7×7×16 51% (`sizeEfficiency`).
- **Hotter is cheaper.** Running at the top of a grade's band saves another 20% (`hotSaving`), less lower in the
  band: a 7×7×16 at 499°C boils Steam for 3.3 HU/mB.
- Per section (width × depth ÷ 9 × height: 3 for a 3×3×3, 87.1 for a 7×7×16) it holds 100,000 HU and has 16,000 mB
  tanks.
- The largest (7×7×16) boils with up to `power.steam.steamBoilerArray.maxHeatPerTickAtMaxSize` (50,400) HU/t. A
  smaller one gets its share by sections (about 579 HU/t each): 1,736 HU/t for a 3×3×3.

It **climbs**: from 100°C it boils with half the heat coming in and heats up on the rest, until it reaches the top
of its band. There it boils all its heat. If its heat source is no hotter than it, it settles there and boils nearly
all of it. If the heat stops, it keeps boiling from what it holds at the rate heat had been coming in, cooling as it
goes.

Its **pressure** (a tab in its GUI) picks the band:
- **Auto** climbs as hot as its heat allows (up to 1,390°C), making whatever grade it's hot enough for.
- **Steam**, **High-Pressure** or **Superheated** climbs to the top of that grade's band (499°C, 899°C or
  1,390°C) and holds there. Below the grade's temperature it makes the grade it's hot enough for, so it never
  stops boiling. Once there, it never boils itself back below it, so a slow source such as a Solar Thermal Array
  can still make High-Pressure Steam.

**Overpressure.** With its steam tank full it vents what it boils instead of stopping (steam blows from its roof,
with a hiss). Heat that pushes it past the top of its band (more than it can boil, or after its pressure was
turned down) is vented too. Either way its status reads Venting.

Cooling into a lower grade turns the steam it holds into that grade.

**Steam Turbine Array.** A hollow tube along either horizontal axis, built the same way: 3 to 27 long, its
cross-section 3 to 7 wide and 3 to 7 tall. It takes up to 60 mB/t per section (width × height ÷ 9 × length:
3 for a 3×3×3, 147 for a 7×7×27) at 20 / 36 / 56 FE per mB (a 7×7×27 takes 8,820 mB/t and on Superheated makes
493,920 FE/t before its bonuses, about 553,200 with lubricant: more than two Arcforged Energy Conduits' 262,144, so
give it three energy ports). Its output cap is a full flow of Superheated Steam with both bonuses (no fixed cap), its
FE buffer 400 ticks of that, and its energy ports share the cap. Its rotor spins up over a few seconds when steam flows, and output rises with it; it
coasts down when the steam stops. Its speed follows the power in the steam (flow times FE per mB), so a
higher grade spins it faster: full speed is a full flow of Superheated Steam. A new one starts with a steam, an energy and an Exhaust port on its fitted spots (below); move or clear them with the Wrench. Heavy Oil in its 4,000 mB lubricant tank adds 8% to its output and doubles its spin-up, using 1 mB every 20 ticks per 3
sections (width × height ÷ 9 × length).

Spent steam vents, unless it has an **Exhaust** port (a new one does; clear it with the Wrench to vent). With an Exhaust port, spent
steam leaves as **Exhaust Steam**, a gas only a Condenser Array can use. While the exhaust drains (its
tank isn't full), the turbine makes 10% more FE, on top of the lubricant bonus.

Formed, the turbine hides its blocks and is drawn as one **turbine-generator set** along its axis, on a steel plinth
with stepped footings (columns when the structure is taller than it needs): from the steam end, turbine casings on
one shaft (each split along the middle by a bolted flange, with a pair of bearing pedestals and a coupling between
each two), then the generator (cooling ribs, terminal box, FE-red accents) at the positive end, with an exciter beyond
it on a long set. 3 to 5 long it has one turbine casing, 6 to 9 a small high-pressure and a large low-pressure casing,
10 to 27 high- and intermediate-pressure casings and one to three double-flow low-pressure casings (as many as the
length has room for), with a crossover pipe dropping into each. Casings fill the cross-section's shorter side; a
cross-section wider than tall gets a walkway with railings along its front. Glazed windows along each casing's upper
sides show its bladed rotor (discs of angled blades, more and longer toward low pressure) turning with the
rotor. Its blocks take the shape of the parts in them, so you walk on the plinth and walkway and round the casings, and a
block's outline follows the parts in it (parts in the hollow core are carried by the shell block beside them; deep
inside the biggest cross-sections, where no block's shape can reach, a lid and walls just inside the shell stand in
for the parts there). Ports fit best on top over the high-pressure steam chest (steam), on the generator end (energy) and
underneath the low-pressure exhaust neck (Exhaust, where a Condenser Array can sit), and a new turbine starts with a
port on each; a port anywhere else gets a pipe
from the machine out to it. Jade names the section and these spots.

**Gas Turbine Array** (Hardened). A tube 3 to 7 blocks wide and tall (each on its own) and 7 to 21 long along
either horizontal axis, the Heat Recovery Steam Generator's sizes, built like the Steam Turbine Array (Pressure Glass
windows allowed on its faces, but its edges and the middle of each end must be casings). It burns fuel straight to FE.
Its rating counts each block of length of a 3x3 as one section and a wider one as width x height / 9 (a 5x5x9 is 25
sections, a 7x7x21 114.3).

- **Model.** Formed, it's drawn as one cold-end-drive gas turbine-generator set on a skid, sized to the array: the
  exciter and generator (its red terminal box on the front) at the intake end, the inlet filter house standing on the
  inlet plenum with its weather hoods facing the intake, the compressor, the combustion section ringed with combustor
  cans and their yellow fuel manifold (the fuel module on the front), the heat-blued turbine, the exhaust diffuser and
  the exhaust collector filling the exhaust end. A walkway with a yellow handrail runs along the front, and the casings
  collide as the model, so you can walk it. Jade names the part you're looking at and the fitted port spots: the
  exhaust collector (Exhaust), the fuel module (fuel input) and the generator terminals (energy), on the front's bottom
  row.

- **Intake and exhaust.** When it forms, the end against a Heat Recovery Steam Generator's casing is the exhaust;
  else the end with air in front of its middle is the intake; else it keeps the ends it had (the west or north end
  is the intake of a new one). Block the intake and it shuts down. The intake's middle can't hold a port.
- **Turning it round.** The Wrench in Rotate mode swaps the ends (sneak: moves the walkway to the other long side).
  It's kept as your choice when the turbine forms again, and the ports on the end faces (for the front, all of them)
  move with it.
- **Fuel.** Any `arcforge:burner_fuels` fuel not marked `"gas_turbine": false`: Naphtha, Light Oil, Kerosene,
  Diesel, Gasoline, Ethanol, Biodiesel, Hydrogen, Refinery Gas, Biogas, Syngas, Acetylene and Natural Gas (Helium-Rich too); Heavy Oil, Creosote and the sour fuels are refused. 32,000 mB of tank per section, one fuel at a time;
  liquids through fluid conduits, Hydrogen through Pressurized Conduits.
- **Output.** It burns up to 2,500 HU/t per section, at 7 FE per HU (a real gas turbine's 35-40%) times the
  fuel's burn temperature over 1,200°C (at most 1). Its output cap is its full-throttle lubricated output, and its FE
  buffer 400 ticks of that:

  | Fuel | FE/mB | 3x3x9 max FE/t | mB/t (3x3x9) |
  |---|---|---|---|
  | Naphtha | 2,800 | 157,500 | 56.3 |
  | Light Oil | 1,458 | 131,250 | 90 |
  | Ethanol | 1,575 | 118,125 | 75 |
  | Hydrogen | 420 | 157,500 | 375 |
  | Natural Gas | 385 | 157,500 | 409.1 |

- **Throttle.** In the **Throttle** redstone mode the signal strength sets the fuel burned (signal 5 burns a
  third); the other modes run it flat out.
- **Starting and stopping.** It ignites for a second before it burns. Running out of fuel is a flameout, and
  it waits a second before it relights. The rotor spools up in about 1.5 s (faster with Heavy Oil
  lubricant, which also adds 8%) and coasts down over about 4 s; output follows the rotor.
- **Exhaust.** Six tenths of the fuel's heat leaves at half its burn temperature (Naphtha: 600°C) as **Hot Exhaust
  Gas** out of Exhaust ports (a new array has one in the middle of its exhaust end), through Pressurized Conduits or
  straight into a Heat Recovery Steam Generator. The gas carries its temperature (0.1 HU a mB for each °C over the
  HRSG's 120°C stack) and a carbon fuel's Carbon Dioxide. With nowhere to go, it vents as a heat haze (its Carbon
  Dioxide out of a Flue Gas port, if there is one).
- A new one has an Exhaust port in the middle of its exhaust end; add the fuel and energy ports where you want them.

**Heat Recovery Steam Generator** (Hardened). A box of HRSG Casings 3-7 wide, 3-7 tall and 7-21 long along either
horizontal axis, filled with HRSG Tube Banks (Duct Burners and air also allowed inside); no windows. Its hot end is the
end a Gas Turbine Array stands against when it forms (else the end with an Exhaust port, else the end it had). Built in
either order, the turbine and the HRSG turn to meet. The Wrench in Rotate mode swaps its ends (sneak: moves its ladder
to the other long side), and the end faces' ports go with them.

- **Recovery.** Each tube bank takes up to 400 HU/t from the gas, which it cools to the 120°C stack: the heat above
  260°C boils High-Pressure Steam (6 HU a mB; Superheated at 9.33 from gas at 900°C or hotter), the heat below it Steam
  (3.33 HU a mB), each worth about 6 FE per HU in a Steam Turbine Array. With no Output (Low-Pressure Steam) port, or nothing on it, it
  runs single-pressure, everything as High-Pressure Steam. A mB of feedwater per mB of steam.
- **Duct firing.** Each Duct Burner fires a Fuel Burner fuel (Input port) into the gas, up to 5,000 HU/t, into tube
  capacity the exhaust leaves spare, never past the fuel's burn temperature or 1,000°C. Heat Upgrades (its Upgrades
  tab, up to 8) get more heat from each mB of fuel, ×(1 + n/8) as a Fuel Burner's: ×2 with all 8
  (`ductBurnerHeatUpgradeBonus`). They don't raise the 5,000 HU/t a burner fires.
- **Ports.** Exhaust (gas in), Input (feedwater and duct burner fuel), Steam (High-Pressure or Superheated out),
  Output (Steam out), Gas Output (the stack's Carbon Dioxide). A new one gets them on its model's fitted spots: Exhaust
  in the middle of the hot end, Input low on the front, Steam and Output on the top row of the back where each drum's
  steam line comes down, Gas Output on the top row of the cold end under the stack.
- **Combined cycle.** Per HU of fuel: a Firebox Array, large Steam Boiler Array and Steam Turbine Array make about
  8.6 FE, a Gas Turbine Array alone 7, and a Gas Turbine Array with an HRSG and Steam Turbine Arrays about 10.6. Config:
  the `heatRecoverySteamGenerator` section (beside `gasTurbineArray`).
- **Model.** Formed, it's one packaged boiler: the inlet duct with its expansion joint and the feed pump skid under it,
  the casing clad in corrugated aluminium on teal skids with access doors, two steam drums end to end along the roof
  with their steam lines, safety valves and downcomers, a grating walkway with safety-yellow rails and a caged ladder,
  a teal control cabinet, and the stack over a tapering hood with its sampling platform.

**Superheater Array.** A solid box of Superheater Array Casings (Hardened tier), 3 to 7 blocks each way. A
3×3×3 forms like the Arc Crushing Array; a bigger box forms as one connected casing, run from its minimum corner.
Its flow, heat and tanks scale with its volume ÷ 27.

- It takes steam and heat in, and sends the next grade out.
- **Cost per mB:**
  - Steam → High-Pressure: 3 HU;
  - High-Pressure → Superheated: 3 HU;
  - Steam → Superheated: 6 HU.
- **Why use one:** only the superheater needs 900°C heat, so the boiler can run on any heat above 100°C. In a
  3×3×3 boiler, plain Steam at 100°C (8 HU per mB) superheated (6) costs 14 HU per mB of Superheated Steam,
  against 16 to boil it directly at 900°C. Bigger and hotter boilers pay less to boil, so the saving shrinks.
  The biggest, running hot, boil Superheated Steam directly for less.
- Its own heat must be at least the target grade's temperature (500°C / 900°C). Below that, steam
  passes through unchanged.
- **Pressure tab:**
  - **Auto** makes the best grade its heat allows.
  - **High-Pressure** and **Superheated** make only that grade.
- Per 27 blocks it moves up to 1,000 mB/t, uses up to 2,000 HU/t, holds 200,000 HU and has separate 16,000 mB
  tanks for steam in and steam out (a 7×7×7: 12,700 mB/t, enough for the biggest turbine).
- A new one has a steam-in, a steam-out and a heat port.

**Condenser Array.** A solid box of Condenser Array Casings (Tempered tier), 3 to 7 blocks each way, formed
like the Superheater Array. It turns Exhaust Steam back into water, 1:1.

- It condenses 400 mB/t in open air per 27 blocks of its volume (a 7×7×7: 5,081 mB/t), with 16,000 mB tanks per 27 blocks.
- Blocks touching its outer faces add to that:
  - each water source: 20;
  - each ice: 30;
  - each packed ice: 40;
  - each blue ice: 60.
- Cold biomes condense ×1.25 and the Nether ×0.5, up to 800 mB/t per 27 blocks (a 7×7×7: 10,163 mB/t). A
  7×7×7 in open air takes 5,081 of a full-size Steam Turbine Array's 8,820 mB/t of exhaust; some water or ice
  against it makes up the rest. A full-size Nuclear Steam Turbine's 58,800 mB/t takes six well-cooled 7×7×7s.
- A new one has an exhaust-in and a water-out port.
- Boiler → turbine → condenser → back to the boiler's water port is a closed loop. The ports push on
  their own, as fast as it condenses, so it runs without a pump.

**Industrial Water Intake.** A 3×3×3 cube of Industrial Water Intake Casings that stands in water: a pump house
with a long motor housing, a discharge header and a junction box low on its roof, and a sight glass that shows water racing past while it pumps.

- Its intake is the middle of its bottom face: the block under it must be a water source in a body of at least
  `power.steam.waterIntake.minWaterBlocks` (400) connected water sources. The water isn't used up.
- With FE (`energyPerMb`, 0.25) it pumps `waterPerTick` (8,000) mB/t, ×1.25 in rivers and oceans: enough for a
  full-size Steam Boiler Array (~7,700 mB/t). Its Output ports push the water out on their own, as fast as it pumps.
- A new one has two water-out ports and an energy port.

### Crude oil

```
Seismic Survey Tool --> finds a deposit
Oil Derrick (FE, Water, Steel Pipes) --> drills down to it --> Well Head
Pumpjack on the Well Head (FE) --> Crude Oil --[Distillation Array]--> refinery products
```

**Oil deposits.** Deep underground, the world is split into regions (`world.oilDeposits.regionSize`, 8 chunks across),
and each has a 30% chance of an oil deposit: a round patch of chunks between Y −48 and 8. A region whose middle is in
a desert, ocean, badlands or plains biome (the tag `arcforge:oil_rich`) has a 65% chance, and its deposits run bigger.
There are four kinds: Oil Seep (4,000–12,000 buckets), Oil Pocket (16,000–40,000), Oil Field (48,000–120,000) and
Giant Oil Field (160,000–400,000): each kind's range times `world.oilDeposits.oilScale` (4). A cavern stays the size
of the unscaled range (about a source block per bucket of it), so each of its source blocks stands for four buckets of
the deposit, and taking one out with a bucket takes four buckets' worth off it. Giant Oil Fields are the rarest
everywhere; elsewhere Oil Seeps are the most common, and in oil-rich regions Oil Pockets. Deposits follow from the
world seed, so existing worlds have them too, and every well over a deposit draws from the same oil. A drained deposit
never runs dry: each Pumpjack on it still gets a trickle (`multiblocks.pumpjack.tricklePerSecond`, 40 mB a second).

**Gas caps.** Some deposits (`world.oilDeposits.gasCapChance`) have a gas cap: the dome at the top of the cavern holds
125,000 mB of Natural Gas a block (`gasPerBlock`). The gas comes first: while the cap holds gas,
every well on the deposit gives the gas and no oil, wherever it was drilled. A **Gas Wellhead** on a well (or a
Pumpjack round it, beam still and using no FE) flows it under the cap's own pressure: 2,000 mB/t from a full cap (`multiblocks.gasWellhead.flowPerTick`),
slowing in a straight line to 15% of that as it empties. Once the cap is spent a Pumpjack pumps the oil (a Gas Wellhead
keeps a trickle of 40 mB a second). Don't want the gas? Send it to a Flare Stack (1,000 mB/t) to get to the oil sooner. The
Seismic Survey Tool and Jade on a Well Head say when the gas comes first, and how much is left. About three full wells (five as the cap drains) feed a
7×7×21 Gas Turbine Array (285,833 HU/t at 55 HU a mB).

**Seismic Survey Tool.** Use it on the ground: it tells you whether there's oil under the chunk, its kind, roughly how
many buckets are left and its depth, or that it's drained.

**Oil Derrick.** A 3×3 rig nine blocks tall over a deposit: a floor ring of eight blocks round an open bore (seven
Derrick Casings and the Oil Derrick Controller, facing out), Derrick Frame legs seven blocks tall on its corners, and a
full 3×3 of Derrick Frames on top. Formed, it's drawn as a lattice derrick with a walkable rig floor, drawworks and a
ladder you can climb to the crown. The bore and the column above it must be open. With 120 FE/t, 10 mB/t of water and a
Steel Pipe for every 4 blocks of hole, it drills a block every 2 seconds down to the deposit's depth. There it strikes
oil: the rig comes down, a Well Head caps the hole, and the rig's blocks and spare pipes drop there. Broken and rebuilt
over the same hole, it carries on where it was. Its ports take Input (water and Steel Pipes) and Energy.

**Pumpjack.** A 3×5 skid of Pumpjack Casings round a Well Head (the middle of one end), three more casings stacked on
the middle as its post, and the Pumpjack Controller in the middle of the far end. With 60 FE/t it pumps Crude Oil: 60
mB/t from a full deposit, slowing in a straight line to a quarter of that as the deposit drains, then the trickle.
Speed Upgrades (its Upgrades tab, up to 8) multiply the rate and the FE/t by 1 + 0.375 per upgrade
(`speedUpgradeBonus`): 240 mB/t for 240 FE/t with all 8 (the trickle isn't sped up). About four fully upgraded
Pumpjacks feed one 3×3×16 Distillation Array with Speed Upgrades and, through it, a 7×7×21 Gas Turbine Array. It
fills buckets, and its ports take Output (Crude Oil, pushed out on its own) and Energy. Formed, it's a beam pump whose
walking beam nods on its post, slower as the pumping slows.

### Distillation

```
creosote + heat (+ steam) --[Distillation Array]--> Naphtha, Light Oil, Heavy Oil, Pitch
Crude Oil + heat (+ steam) --[Distillation Array, 6+ tall]--> Refinery Gas, Naphtha, Kerosene, Light Oil, Diesel, Heavy Oil, Bitumen
pitch --[Fiberizer, 1,000°C]--> Carbon Fiber --> Arcforged Alloy
8 gravel + 1 pitch --> 8 Asphalt
```

**Distillation Array.** A solid column 2x2 or 3x3 across and 4 to 16 tall of Distillation Array Casings and Tray
Level Casings with one Distillation Array Controller (Hardened tier). The controller and the trays can't
be in the top or bottom layer, and the controller needs a side on the outside (not the middle of a 3x3); its display is
the front. Formed, it becomes a refinery tower: a round shell in flanged tray sections with a sight glass on each tray
(showing the fraction pooled on it and vapour rising while it runs), platforms, a caged ladder, a draw-off pipe for each
product, and a condenser bank whose fans turn while it runs over a reboiler whose burners glow with its heat.

Its feed rate and heat buffer scale with its cross-section (a 3x3 ×2.25) and height (per 4 blocks): 10 mB/t and
40,000 HU (up to 1,400°C) for a 2x2 4 tall, 20 mB/t for a 2x2x8, 90 mB/t for a 3x3x16. Its heat use scales the same way,
since each batch takes the same heat. Its tanks hold 16,000 mB of feed, 8,000 mB of steam and 8,000 mB of each product
at 2x2x8, scaled by its volume. Speed Upgrades feed it 2^(n/2) times as fast (heat as fast, so a batch's heat doesn't
change), and Heat Upgrades cut a batch's heat to 0.8^n. It distils 1,000 mB batches, and what it makes depends on its
height. Creosote takes 4,000 HU a batch at 350°C or hotter:

| Height | Per 1,000 mB of creosote |
|---|---|
| 4–5 | 250 Naphtha, 2 Pitch |
| 6–7 | 250 Naphtha, 450 Heavy Oil, 1 Pitch |
| 8–16 | 250 Naphtha, 300 Light Oil, 300 Heavy Oil, 1 Pitch |

Crude Oil takes 5,000 HU a batch at 380°C or hotter, and a column under 6 tall can't distil it (it makes no Pitch):

| Height | Refinery Gas | Naphtha | Kerosene | Light Oil | Diesel | Heavy Oil | Bitumen |
|---|---|---|---|---|---|---|---|
| 6–9 | 100 | 200 | – | – | 350 | – | 250 |
| 10–13 | 100 | 200 | 150 | 80 | 190 | 130 | 100 |
| 14–16 | 130 | 270 | 190 | 100 | 155 | 65 | 60 |

Sour Crude Oil splits the same way, its Kerosene and Diesel coming out sour. It stops when a product it makes is full. **Steam stripping:** steam in its steam tank raises each batch's Naphtha by
the grade (Steam +15%, High-Pressure +30%, Superheated +50%), out of the Heavy Oil on creosote (a straight bonus at 4
high) and out of the Bitumen on Crude Oil, using 100 mB a batch. Its ports take the modes Input (creosote or Crude
Oil), Steam, Heat, Refinery Gas, Naphtha, Kerosene, Light Oil, Diesel, Heavy Oil, Bitumen and Pitch, with auto-eject; a
new column has heat underneath, feed on the left, Naphtha on top, Heavy Oil on the right and Pitch at the back. Recipes
are data-driven (`arcforge:distilling`: `input`, `heat`, `min_temp`, `by_height`, `item_output`, `steam_stripping`).

**Fuel Burner.** Burns liquid fuels into heat, but never hotter than the fuel's burn temperature (the
optional `burn_temperature` of the `arcforge:burner_fuels` data map; without it, the burner's 1,400°C):

| Fuel | HU/mB | mB/t | HU/t | Burns at |
|---|---|---|---|---|
| Creosote | 120 | 0.5 | 60 | 850°C |
| Naphtha | 400 | 0.5 | 200 | 1,200°C |
| Light Oil | 250 | 0.5 | 125 | 1,000°C |
| Heavy Oil | 200 | 0.25 | 50 | 750°C |
| Kerosene | 380 | 0.5 | 190 | 1,150°C |
| Diesel | 350 | 0.5 | 175 | 1,050°C |
| Refinery Gas (gas) | 55 | 1.0 | 55 | 1,150°C |
| Hydrogen (gas) | 60 | 1.0 | 60 | 1,400°C |
| Ethanol | 300 | 0.5 | 150 | 900°C |
| Gasoline | 450 | 0.5 | 225 | 1,250°C |
| Diesel | 420 | 0.5 | 210 | 1,150°C |
| Kerosene | 380 | 0.5 | 190 | 1,150°C |
| Refinery Gas (gas) | 300 | 0.5 | 150 | 1,200°C |

Superheated Steam needs a 900°C boiler, so Naphtha is the fuel that makes it without a Geothermal Plant.
Naphtha, Kerosene and Diesel also catch fire in the world. Hydrogen comes through Pressurized Conduits (they connect to the burner's
input faces), Cylinders or Gas Cartridges. **Pitch** is a long-burning furnace fuel (12 items) and spins into
Carbon Fiber. **Asphalt** (and its slab and stairs) speeds up walking, running and riding by about 30%.

### Refinery units

```
100 Heavy Oil + heat + Cracking Catalyst --[Cracking Unit, catalytic]--> 40 Naphtha, 40 Diesel, 55 Refinery Gas, 10 Light Oil
100 Heavy Oil + 30 Hydrogen + heat --[Cracking Unit, hydrocracking]--> 10 Naphtha, 50 Diesel, 30 Kerosene, 10 Light Oil
Naphtha + heat --[Catalytic Reformer]--> Gasoline + Hydrogen
250 Bitumen + heat --[Coker]--> Petroleum Coke + 50 Refinery Gas + 50 Heavy Oil
Heavy Oil + FE --[Lubricant Blender]--> Lubricant
100 Sour Diesel or Sour Kerosene + 30 Hydrogen + heat + FE --[Hydrotreater]--> 100 Diesel or Kerosene + 30 Hydrogen Sulfide
100 Hydrogen Sulfide + 50 Oxygen + heat --[Sulfur Recovery Unit]--> Sulfur Dust + 100 Steam
Naphtha or Refinery Gas + Steam + heat (800°C+) --[Steam Cracker]--> Ethylene, Propylene, Hydrogen, a little Heavy Oil
100 Natural Gas + 50 Steam + heat (800°C+) --[Steam Cracker]--> 35 Ethylene, 5 Propylene, 30 Hydrogen
Propylene --[Chemical Reactor]--> Polypropylene Sheet (arcforge:plastics)
60 Ethylene + 40 Propylene + Cracking Catalyst (used now and then) --[Chemical Reactor]--> Synthetic Rubber
8 gravel + Bitumen bucket --> 8 Asphalt
```

They take what the Distillation Array draws off Crude Oil. The **Cracking Unit** is a fixed 3×3×5 multiblock
(Cracking Unit Casings round a controller in the middle of the bottom of one side), drawn as a fluid catalytic cracker.
It runs in the mode set in its GUI's Mode tab (shown in Jade too), saved with it and never taken from what's in its
tanks: **catalytic** cracking wears its Cracking Catalyst slowly (one lasts 50 batches) and makes more Naphtha and
Refinery Gas; **hydrocracking** takes Hydrogen instead (a Hydrogen tank, and Hydrogen or Input ports), needs 520°C and
36 HU/t, and makes mostly Diesel and Kerosene. Its third tank holds Refinery Gas or Kerosene by mode. The **Steam
Cracker** is a fixed 3×3×3 multiblock drawn as a cracking furnace with glowing peep holes, headers, a quench drum and a
stack (`arcforge:steam_cracking` recipes, with steam as their `second_input`). The others are single blocks.
**Petroleum Coke** works as Coal Coke everywhere (`#c:coal_coke`), and **Lubricant** lubricates the turbine arrays at
+12% instead of Heavy Oil's +8%. Recipes are data-driven (`arcforge:cracking`, `arcforge:reforming`, `arcforge:coking`,
`arcforge:lubricant_blending`, `arcforge:hydrotreating`, `arcforge:sulfur_recovery`: `input`, optional `second_input`,
`fluids`, `item`, `time`, `heat_per_tick`, `min_temp`, `energy_per_tick`, `catalyst`, `catalyst_uses`, and for
cracking `mode`: `catalytic` or `hydrocracking`).

**Sour crude and sulfur.** Hydrotreating both sour cuts of 1,000 mB of Sour Crude Oil (14 high: 190 Sour Kerosene and
155 Sour Diesel) gives off about 104 mB of Hydrogen Sulfide, which the Sulfur Recovery Unit turns into about one Sulfur
Dust.

**Diesel Generator** (3 wide, 3 tall and 5, 7 or 9 long: a V8, V12 or V16, drawn as a large genset with its radiator,
V engine, turbochargers and alternator, its fan and coupling turning). Burns Diesel, Gasoline, Kerosene, Biodiesel or
Refinery Gas straight to FE (the `arcforge:engine_fuels` data map, `fe_per_mb`: 420, 400, 360, 340 and 240 by default;
the V12 gets 5% and the V16 10% more from each mB), up to 3,000, 8,000 or 15,000 FE/t after a 3-second spin-up, and
throttles back when full. Its fuel tank and FE buffer grow with it. A bucket of Crude Oil distilled 14 high, its Heavy
Oil cracked (catalytic), its Bitumen coked and its Naphtha reformed, gives about 322,000 FE in a V16, so a V16 at full
power takes about 47 mB/t of crude: a little under one full-rate Pumpjack.

**Flare Stack.** A block with a tall stack drawn above it: gas pushed into it burns off, up to 1,000 mB/t, with a
flame at the top as big as what it burns, so a refinery never stalls on a full gas tank.

### Electrolysis

```
100 mB water --[Electrolyzer]--> 200 mB Hydrogen + 100 mB Oxygen   (120,000 FE)
100 mB Brine --[Electrolyzer]--> 50 mB Hydrogen + 50 mB Chlorine + 100 mB Lye   (60,000 FE)
100 mB Light Oil + 50 mB Hydrogen --[Chemical Reactor]--> 2 Plastic Sheet
100 mB Ethanol + 5 mB Sulfuric Acid --[Chemical Reactor]--> 40 mB Ethylene + 60 mB Water (by-product tank)
120 mB Ethylene --[Chemical Reactor]--> 2 Plastic Sheet (bio-polyethylene)
60 mB Ethylene + 60 mB Chlorine --[Chemical Reactor]--> 2 PVC Sheet
```

**Electrolyzer** (Tempered). Splits water into Hydrogen and Oxygen with FE: by default 1,416 FE per mB of water
(the energy-balance floor below; the recipe asks 1,200) at 400 FE/t. Water goes in through Input faces (the top by default); Hydrogen and Oxygen
leave through their own face modes (left and right by default), pushed every tick into Pressurized Conduits,
Cylinders or anything else that takes gas. A Gas Cartridge fills from its hydrogen first, then its oxygen. It
has 8,000 mB of water and 16,000 mB of each gas, and takes Speed and Energy upgrades. A full gas tank stops
it; switch on the vent under that tank in its GUI and the gas that doesn't fit is released instead. Recipes are data-driven
(`arcforge:electrolyzing`: `input` with `fluid` or `tag` and `amount`, `primary`, optional `secondary` and
`energy`, optional liquid `tertiary`); the primary output fills the hydrogen tank, the secondary the oxygen tank (it
carries Chlorine too) and the tertiary its 8,000 mB liquid tank, which empties through Output faces (the bottom by
default).

**Electrolyzing Array** (Hardened). The Electrolyzer in bulk: a solid 3×3×3 cube of Electrolyzing Array Casings (four from
copper plates, glass, Hardened Alloy and an Electrolyzer) that runs every `arcforge:electrolyzing` recipe in three lanes.
Formed, it's one solid machine filling its cube: a plinth, the cell stack across the front with a window into it and
copper busbars on porcelain over its top, and at the back the hydrogen and oxygen holders (a sight strip down each one's
back, a band in its gas's colour) and the rectifier cabinet with its screen.

- **Lanes:** three, sharing one input tank (32,000 mB), one Hydrogen tank and one tank for the second gas (64,000 mB each)
  and one liquid tank (16,000 mB). All three split what the input tank holds, each claiming a batch as it starts.
- **Speed and cost:** each lane pays its batch at up to 8,192 FE/t (`energyPerTickPerLane`), about 24,600 FE/t in all.
  A batch costs what the Electrolyzer charges for it, never below the floor (below), even with 8 Energy upgrades: on
  water about 15.7 mB/t of Hydrogen and 7.8 of Oxygen, at about 1,570 FE per mB of Hydrogen. It's faster, never cheaper.
  Speed upgrades make each lane draw 2^(n/2) as fast; its Energy bay takes in whatever the three lanes draw (393,216 FE/t
  with 8 Speed upgrades), and its buffer grows to two ticks of that, so only your supply limits it. Short of FE, the lanes
  run slower instead of stopping.
- **Bays:** ports go only where the model has a flange for one, each in its own mode, and a new array has one in every
  bay: Input on the plinth's left side, Energy at the red terminal panel on the plinth's back, Hydrogen and the second
  gas on the holders' caps (top), Output (Lye) on the plinth's front. A bay without a port shows a blind
  flange; the Wrench sets or clears a bay's port and refuses a port anywhere else. Its products always push out.
- **Vents:** a full gas tank stops it unless the vent under that tank is on, which releases the overflow (a wisp from
  the holder's cap). The liquid can't be vented.
- Config: `electrolyzingArray`.

**Hydrogen is a battery, not a power source.** Burnt in a Fuel Burner it gives 60 HU per mB at up to 1,400°C.
The Electrolyzer never charges less than 1.25× (`balanceSafetyFactor`) the most FE the best heat-to-FE setup
could get back from what it makes, worked out from the live config and data maps (every Heat upgrade in the
burner, then the better of a fully carded Thermoelectric Plant and a Superheated boiler into a lubricated,
exhausting turbine, times `power.generationMultiplier`; the boiler counted is the biggest, at the top of its
band). By default that floor is 1,570 FE per mB of hydrogen (314,087 FE per 100 mB of water), above the water recipe's 1,200 FE per mB, so splitting water costs the floor and
Energy upgrades don't lower it.

**Oxygen** (from the Electrolyzer or the Air Separator) speeds up the Arcforge Furnace: give it an Oxygen port with the Wrench and pipe oxygen in. A smelt
that starts with 50 mB in the furnace's 4,000 mB tank uses it and runs 1.5× as fast (config
`multiblocks.arcforgeFurnace`).

**Graphite** is baked in the Arcforge Furnace too, from 1,500°C: 1 Coal Coke (or 2 Carbon Dust) in the metal slot gives 1
Graphite. Coal Coke coming in through a port goes to the fuel slot unless the metal slot already holds Coal Coke, so a
Graphite line starts with one coke put in the metal slot by hand.

**Plastic Sheet**, **PVC Sheet** and **Polypropylene Sheet** (`#arcforge:plastics`) go into Conduit Filters, Storage
Upgrades, the crafted crate and vault upgrades, the Settings Card, the Security Terminal, the Fermenter, dyed conduits,
the modules and the Gas Turbine Array Casing; up to the Hardened tier any of them does. The **Arcforged tier** wants a
particular sheet: PVC for its Fluid Conduit and Fluid Tank, Polypropylene (from the Steam Cracker's Propylene, so it
needs a refinery) for its crate, vault, Storage Upgrade and Jetpack, and Plastic Sheet for its Arc Drill and Arc Saw.
Plastic Sheet comes from Light Oil and Hydrogen, or from Ethylene (bio-plastic); **Ethylene** is a gas, from the Steam
Cracker or, slowly, from Ethanol over a little Sulfuric Acid, with its Water going to the reactor's by-product tank
(By-product faces). **PVC Sheet** (Ethylene and Chlorine) also lines the Hardened Fluid Conduit.

**Chemical Reactor Array** (Hardened). Place 27 Chemical Reactor Array Casings (Hardened Alloy, nickel plates, glass and a
Chemical Reactor make four) as a solid 3x3x3 cube; it forms as the other arrays do, and any casing opens its GUI. It runs
every `arcforge:chemical_reacting` recipe in **three lanes** at once, each twice as fast as a Chemical Reactor
(`timeMultiplier` 0.5) at 1.6x the recipe's FE/t, so 80% of the FE an operation. Each lane has three input slots, an
output and a by-product slot; the lanes share three input tanks, an output tank and a by-product tank of 32,000 mB each,
a 200,000 FE buffer and a heat buffer. Heated recipes (`heat_per_tick`, `min_temperature`) take HU through **Heat** ports
and run only when it's hot enough. Ports (set with the Wrench): Input (items to the lane holding the fewest, fluids to the
tanks as the reactor sorts them), Output, By-product, Energy and Heat. Speed and Energy upgrades. Its model is three upright
reaction vessels in a steel frame, each with a sight glass showing its lane's liquid and an agitator that turns while
the lane runs. Config `machines.chemistry.chemicalReactorArray`.

The single **Chemical Reactor** takes heat too now: recipes with a `heat_per_tick` draw HU through its Heat faces (none
by default) and wait, *Too cold*, under their `min_temperature`.

### Silica and silicon

```
Flint --[Arc Crusher]--> 2 Silica Dust          Quartz --[Arc Crusher]--> 4 Silica Dust
Silica Dust --[furnace]--> Glass
Iron + 2 Silica + Coal Coke --[Arcforge Furnace, 1,300°C]--> 2 Ferrosilicon + Slag
Silica + 250 mB Lye --[Chemical Reactor]--> 250 mB Sodium Silicate
250 mB Sodium Silicate + 100 mB Sulfuric Acid --[Chemical Reactor]--> 2 Silica Gel + 150 mB Water
2 Silica + Coal Coke --[crafting]--> 2 Silicon Carbide Blend --[Induction Furnace]--> Silicon Carbide
2 Silica + 2 Coal Coke --[Arcforge Furnace, 1,500°C]--> Metallurgical Silicon + Slag
Metallurgical Silicon + 300 mB Hydrochloric Acid --[Chemical Reactor]--> 250 mB Trichlorosilane + 100 mB Hydrogen
250 mB Trichlorosilane + 100 mB Hydrogen --[Chemical Reactor, 40 HU/t, 1,000°C]--> Polysilicon + 250 mB Hydrochloric Acid
```

**Ferrosilicon** is a steel flux: the four-ingot steel smelt takes it or a Fluorite Crystal (`#arcforge:steel_fluxes`).
**Silica Gel** stands in for Sand in the Cracking Catalyst. **Silicon Carbide** ringed with Tungsten Rods makes the
Silicon Carbide Mesh, the best Sifter Mesh, which takes Unbreaking and Mending. Tags: `c:dusts/silica`, `c:silicon`,
`c:gems/silicon_carbide`, `c:ingots/ferrosilicon`, `c:sodium_silicate`, `c:trichlorosilane`. Nether Quartz Dust still comes
from quartz ore.

### Carbon capture and Syngas

```
burner + Flue Gas face --> 4 mB Carbon Dioxide per 1,000 HU from carbon fuels (none from Hydrogen)
250 mB Carbon Dioxide + 500 mB Hydrogen --[Carbon Reclaimer, 800,000 FE or more]--> Carbon Dust + 250 mB Water
coal / charcoal / Bio-Coal + 500 mB Steam --[Gasifier, 800°C+, 16,000 HU]--> 1,000 mB Syngas (+ Wood Ash 50%)
Coal Coke --> 1,500 mB Syngas; 4 biomass --> 250 mB Syngas
1,000 mB Syngas --[Fischer-Tropsch Reactor, 200-350°C, iron/nickel catalyst]--> 30 Naphtha + 50 Light Oil + 50 Heavy Oil + 200 Water (mB)
```

**Flue gas.** The Combustion Plant, Firebox and Fuel Burner have a Flue Gas side mode (the Gas Output mode), and the
Firebox Array and Gas Turbine Array a Gas Output port. While one is set and the burner burns a carbon fuel
(`#arcforge:carbon_fuels`, items and fluids), Carbon Dioxide comes out of it in proportion to the heat made
(`power.burners.flueGas.carbonDioxidePerThousandHu`, 4; the Combustion Plant counts `combustionPlantHuPerFe`, 2, HU per FE).
What nothing takes is vented, and with no such face the burner works as it always did.

**Carbon Reclaimer.** Carbon Dioxide and Hydrogen back into Carbon Dust and Water with FE (`arcforge:carbon_reclaiming`;
amounts and energy default to `machines.chemistry.carbonReclaimer`). Like the Electrolyzer it never charges less than
`balanceSafetyFactor` (1.25) times the most FE what it makes could give back: the Carbon Dust burnt in a fully upgraded
burner on oxy-fuel, or baked into Coal Coke, or gasified into Syngas, and that turned into FE by the best route. It renews
carbon, never energy. Gases in on top, dust and Water out underneath, FE at the back; Speed and Energy upgrades.

**Gasifier.** A single-block heat machine (HU, no FE), only at 800°C or hotter: a fuel and Steam into Syngas, with a
chance of Wood Ash (`arcforge:gasifying`; steam, heat, time and ash chance default to `machines.chemistry.gasifier`). Fuel and
Steam in on top, ash out underneath, Syngas out of the right, heat at the back; Speed and Heat upgrades. **Syngas** burns
in the Fuel Burner, Firebox Array and Gas Turbine Array: 50 HU per mB, up to 1,150°C.

**Fischer-Tropsch Reactor.** Syngas into Naphtha, Light Oil, Heavy Oil and Water with FE and heat
(`arcforge:fischer_tropsch`), only between `minTemperature` (200°C) and `maxOperatingTemperature` (350°C). With
`thermostat` on its heat faces stop taking heat at 350°C; hotter, it stops and sheds `coolingPerTick` HU/t until it's
back in its window. Iron Dust in the catalyst slot lasts `ironCatalystOperations` (16) batches, Nickel Dust
`nickelCatalystOperations` (32). Syngas and the catalyst in on top, heat underneath, every product out of the left, FE at
the back; each product also has its own side mode. Speed and Energy upgrades.

### Salt and chlor-alkali

```
Halite --[mine]--> Rock Salt --[Arc Crusher]--> 2 Salt (4 in the Arc Crushing Array)
ocean water --[Electric Pump]--> Seawater
1,000 mB Seawater --[Thermal Evaporator Array, heat]--> 250 mB Brine + 675 mB water
250 mB Brine --[Thermal Evaporator Array, heat]--> 1 Salt + 200 mB water
1 Salt + 250 mB water --[Chemical Reactor]--> 250 mB Brine
100 mB Brine --[Electrolyzer]--> 50 mB Hydrogen + 50 mB Chlorine + 100 mB Lye
50 mB Chlorine + 50 mB Hydrogen --[Chemical Reactor]--> 100 mB Hydrochloric Acid
100 mB Seed Oil + 25 mB Ethanol + 10 mB Lye --[Chemical Reactor]--> 150 mB Biodiesel
```

**Thermal Evaporator Array.** A fixed 3×3×9 tower. The bottom layer is a solid 3×3 of **Thermal Evaporator
Casings** with the **Thermal Evaporator Controller** in the middle of one side, facing out. Layers 2 to 8 are a ring of
8 round a hollow 1×1 core (keep it empty); the middle block of each side may be **Pressure Glass**, so a window can run
up any side. The top layer is a solid 3×3 cap. As on the steam and gas turbine arrays, each window reaches half a block
into the casings round it: into the corners either side, the cap above and the base below (except on the controller's
side, where the base stays solid round the controller), so a window column is two blocks wide and its edges stop half a
block in from the tower's corners. It evaporates with heat, only at 100°C or hotter: 20% speed at 100°C,
rising to full speed (25 mB/t) at 400°C, and holds up to 1,000°C in a 200,000 HU buffer. Seawater boils down to Brine
and Brine to Salt (see above), leaving a little Lithium Brine in a by-product tank; most of the evaporated water comes back out. Through the windows you see the inside of the
tower, lined, with the liquid rising and falling with the input tank (a full tank fills the tower), and a white salt bed while it makes Salt. Ports (Wrench, Port mode): Input,
Heat, Brine, Salt, Water and Lithium Brine. Config `multiblocks.thermalEvaporator`; recipes `arcforge:evaporating` (`input`,
`fluid_result` and/or `item_result`, `water`, `heat`).

**Seawater.** An Electric Pump on water in an ocean or beach biome (`machines.automation.electricPump.seawaterBiomeTags`) pumps
Seawater instead of Water.

**Hydrochloric Acid** leaches ore exactly as Sulfuric Acid does: every leaching recipe takes `#arcforge:leaching_acids`.
The Chemical Reactor has three input tanks, so the **Lye biodiesel** fits in one machine.

### Lithium and batteries

```
Spodumene --[mine]--> Raw Spodumene --[Arc Crusher]--> Spodumene Dust (2 per ore, 4 in the Arc Crushing Array)
1 Spodumene Dust + 250 mB Sulfuric Acid --[Chemical Reactor]--> 250 mB Lithium Brine
250 mB Brine --[Thermal Evaporator Array]--> 1 Salt + 200 mB water + 25 mB Lithium Brine (Lithium Brine port)
250 mB Lithium Brine + 100 mB Lye --[Chemical Reactor]--> 1 Lithium Hydroxide + 100 mB Brine
1 Lithium Hydroxide + 1 iron dust + 1 Basic Slag --[Chemical Reactor, three item slots]--> 1 LFP Cathode
1 Coal Coke (or 2 Carbon Dust) --[Arcforge Furnace, 1,500°C]--> 1 Graphite
1 Graphite --[Metal Press, Plate Die]--> 1 Graphite Anode
2 Plastic Sheet --[crafting]--> 2 Cell Separators
```

**Battery Array.** A box of **Battery Array Casings** 3 to 5 blocks along each side (any mix, so it needn't be a cube)
with one **Battery Array Controller** in a side face (not on an edge), facing out. The twelve edges are casings; the faces
are casings or **Pressure Glass**. The inside (1 to 27 blocks) is filled entirely with **Lithium Cells** and **Power
Regulators** in any mix, with at least one cell.

| Tier | Lithium Cell | Power Regulator |
|---|---|---|
| Wrought | 64,000,000 FE | 65,536 FE/t |
| Tempered | 512,000,000 FE | 262,144 FE/t |
| Hardened | 4,000,000,000 FE | 1,048,576 FE/t |
| Arcforged | 32,000,000,000 FE | 4,194,304 FE/t |

The cells add up to its capacity (held as a long, so it can pass 2.1 billion FE); the regulators add up to how much it
takes in and gives out each tick, each way (16,384 FE/t with none). Each tick it takes FE in through its **Energy Input**
ports and pushes it out of its **Energy Output** ports (Wrench, Port mode). The energy is shared between the cells in
proportion to their capacity: a cell broken out keeps its share on the item, and a new array starts from what its cells
hold. Breaking any block un-forms it. Through the glass the cells' windows light up level by level at the array's fill;
the controller's display shows it too and glows brighter the fuller it is, and a comparator on the controller reads it.
Redstone control pauses the output. Cells are crafted from an LFP Cathode, a Cell Separator, a Graphite Anode, Steel
Plates and Wrought Alloy, regulators the same with a block of redstone; each tier upgrades into the next keeping its
charge. Config `power.batteryArray`.

### Nuclear

The nuclear tier is for **civil power only**: nothing in it makes a weapon, and enrichment stops at 20% U-235. It covers
the ores, radiation, uranium chemistry and enrichment, fuel fabrication, the Fission Reactor and its advanced cores,
failures and containment, spent fuel, reprocessing, waste and thorium. Everything is in the **Arcforge: Nuclear**
creative tab and the Handbook's Nuclear chapter.

**Ores.** *Uraninite* (pitchblende) is rare, in small veins mostly below Y 0, and needs an iron pickaxe. It drops Raw
Uraninite (Fortune works); the Arc Crusher gives 2 Uraninite Dust an ore (the Arc Crushing Array 4), 1 a raw (+25%) and
9 a raw block. *Galena* is common at mid depths and goes the way of the other metals into **Lead** (raw block, dust,
ingot, storage block, plate, and the leach-and-precipitate chain), with a 10% chance of Silver Dust when crushed.
*Heavy Mineral Sand* lies in patches in the sand and gravel of beaches, rivers and deserts (Y 40 to 90, a shovel mines
it); the Sifter separates it into sand, Monazite (30%), Zircon (40%) and iron dust (15%), and the Arc Crusher turns
Monazite and Zircon into dust (for thorium and zirconium). Everything has its `c:` tags.

**Radiation.** Radioactive items, blocks and fluids have a dose rate in mSv/h at one block, from the
`arcforge:radioactivity` data maps (Raw Uraninite 0.1, Uraninite Ore 0.2, a Raw Uraninite block 0.9, UF6 0.4 a bucket, a
Depleted Uranium block 0.045, ...). The rate at a player is the sum of every source within 16 blocks
(`nuclear.radiation.sourceRadius`) times the inverse square of the distance times what each solid block on the line
lets through (`arcforge:radiation_shielding`): Lead 0.1, Depleted Uranium 0.05, concrete 0.3, Concrete Shielding 0.25,
iron and steel 0.4, water 0.5, stone and deepslate 0.6, any other solid block 0.8. Chests and tanks of radioactive
things count, as do items on the ground and in other players' inventories; what you carry counts as half a block
away. Sources are looked up per chunk and kept for 2 seconds.

The dose (mSv) builds up while you're exposed and slowly recovers (10 mSv an in-game hour), and it brings **Radiation
Poisoning**, which hurts through armour: I from 50 mSv (half a heart every 30 seconds), II from 500 (every 10 seconds,
and Hunger), III from 2,000 (every 4 seconds, Hunger and Weakness) and IV from 4,000 (a heart every 2 seconds, with
Nausea) until you recover or die. Standing in a field of 100 mSv/h or more (`acuteRate`) makes it a level worse at once,
at least I, so any strong source hurts. Dying resets the dose. The levels are config values (`poisoningDose1` to
`poisoningDose4`, `poisoningDamage`), `playerEffects` turns the effects off, and `affectMobs` (off by default) gives
mobs a dose too.

- **Geiger Counter**: held, it clicks faster as the rate rises and shows the rate in mSv/h; with a Dosimeter in the other
  hand it shows your dose too.
- **Dosimeter**: shows your accumulated dose and warns as you pass each threshold.
- **Hazmat Suit**: four lead-lined pieces. A full set lets 5% of outside radiation through (`hazmatTransmission`); fewer
  pieces protect in proportion. It doesn't shield what you carry.
- **Lead Box**: nine slots that let nothing out. Carry ore in one.
- **Lead Block**, **Lead Bricks** and **Concrete Shielding** (concrete with steel rebar) for walls.

**Uranium chemistry** (Chemical Reactor unless noted):

```
Uraninite Dust + Sulfuric Acid --> Uranyl Sulfate Solution
Uranyl Sulfate Solution + Ammonia --> Ammonium Diuranate --[Induction Furnace / furnace]--> Yellowcake
Fluorite Dust + Sulfuric Acid --> Hydrofluoric Acid --[Electrolyzer]--> Hydrogen + Fluorine
Yellowcake + Hydrogen --> Uranium Dioxide;  + Hydrofluoric Acid --> Uranium Tetrafluoride;  + Fluorine --> UF6 (a gas)
```

**UF6** (natural, enriched and depleted) is toxic and corrosive (`arcforge:corrosive_gases`): Gas Reservoirs, Gas Cartridges, the Flare Stack
and Quantum Tunnels refuse it. It goes through Pressurized Conduits and into **PVC-lined** Pressurized Cylinders: use
4 PVC Sheets (`pvcLining.sheets`) on a cylinder to line it, which it keeps when broken.

**Gas Centrifuge Cascade.** A hall on a raised floor: a 3x3 to 7x7 floor of Centrifuge Cascade Casings with the
controller in the middle of its front edge, and two-tall Gas Centrifuges standing on it (anywhere but over the
controller), the rest open. It enriches natural UF6 (0.711%) into UF6 at the target you set (1% to 20%) and depleted UF6
tails (0.25% by default, 0.1% to 0.5%), by the real separative-work formula: each centrifuge does 0.02 SWU a tick
(`swuPerCentrifuge`) for 40 FE/t. A mB of 5% UF6 takes about 10.3 mB of feed and 7.9 SWU; 3% takes 6.0 and 3.8; 20%
takes 42.8 and 41.6. UF6 carries its enrichment as a component, shown on tooltips and in Jade; tanks and conduits only
mix UF6 of the same enrichment. Its ports (Input, Output, Tails, Energy) are any casing of the floor. The GUI shows the
feed, target and tails with the feed and SWU each mB of product takes.

**Depleted Uranium.** Depleted UF6 + Hydrogen + Steam give Depleted Uranium Dust (and Hydrofluoric Acid back), which
smelts into ingots and blocks: the best shield (0.05), a little radioactive, and it can stand in for lead in the
shielding recipes (`arcforge:shielding_metals`).

**Fuel fabrication** (every step keeps the uranium's enrichment):

```
UF6 + Steam + Hydrogen --[Chemical Reactor]--> Uranium Dioxide (+ Hydrofluoric Acid)
Uranium Dioxide --[Metal Press, Pellet Die]--> 2 Green Fuel Pellets --[Induction Furnace]--> Fuel Pellet
Zircon Dust + Coal Coke + Chlorine --> Zirconium Tetrachloride;  + Hydrogen (160 FE/t) --> Zirconium Dust (+ HCl)
4 Zirconium + Nickel --[Arcforge Furnace]--> 4 Zircaloy --[Metal Press, Rod Die]--> Zircaloy Tube
Zircaloy Tube + 8 Fuel Pellets of one enrichment --[crafting]--> Fuel Rod
```

A **Fuel Rod** records its fuel (uranium oxide, MOX, thorium or U-233), enrichment, burnup, the fissile and fission
products it has built up, and its decay heat when it comes out. Fresh rods are mildly radioactive (0.05 mSv/h); spent
ones up to 60 and too hot to hold until their decay heat fades. **Control Rods** are silver between steel rods.
**Graphite Moderator** and **Steel Reflectors** fill cells of a core; **Heavy Water** comes from the **Heavy Water
Tower**: a square box of casing 3 to 5 across and 4 to 8 tall with Exchange Trays inside, each tray taking 1,000 mB of
Water, 10 mB of Hydrogen Sulfide and 100 mB of Steam every 2 seconds for 5 mB of Heavy Water at 30 FE/t (the Girdler
sulfide process).

**Fission Reactor.** Walls of Reactor Casing (Reactor Glass allowed), 3 to 7 across and 3 to 9 tall, the controller in
a wall, any casing a port. Inside, each block is a cell: a **Fuel Channel** (holds a rod), a **Control Rod Channel**
(holds a Control Rod; one of four banks, wrench to change), Graphite Moderator, a Steel Reflector, or nothing (coolant).
Light or Heavy Water fills every empty cell and channel.

- **Physics.** Each second a one-group neutron diffusion over the grid gives each channel's flux and the core's
  k-effective: moderators (water, Heavy Water, graphite) slow neutrons for more fission in U-235; control rods, fission
  products, xenon and a little water absorb; reflectors return neutrons at the edges. Delayed neutrons (β 1%,
  game-scaled) give a smooth reactor period up to k = 1.01; above it the core is prompt critical. Fuel temperature
  always lowers reactivity (Doppler); boiling lowers it in a water-moderated core and raises it in a graphite-moderated,
  water-cooled one. Iodine-135 decays into Xenon-135 (half-lives scaled in config), which builds up after power drops.
  Decay heat is 6.5% of the last power, fading over in-game hours. Fuel burns up its U-235 in proportion to the power
  it gives: a 5% rod lasts about 120 real hours of full power (one Minecraft year, one refuelling cycle), in proportion
  to its enrichment (9% about 1.8 times as long, 3% 0.6 times), and plutonium and fission products build up with its
  burnup.
- **Heat and steam.** Fuel, cladding and coolant temperatures and vessel pressure are tracked. A **Hot Leg** port
  makes it a pressurized core: its coolant stays liquid at 155 bar and leaves as Hot Coolant (60 HU a mB) for a
  **Steam Generator** (a square box 3 to 7 across and 4 to 12 tall with Steam Generator Tubes inside; each tube block
  cools 200 mB a tick into 2,000 mB/t of High-Pressure Steam at 6 HU a mB, the cooled water going back out; a Superheater
  Array can take it on to Superheated). With Steam ports alone it's a boiling core at 70 bar sending **Contaminated
  Steam** straight to the turbines, which run on it as High-Pressure Steam and turn slightly radioactive. A channel gives
  4,000 HU/t at full power, about 6 FE per HU through the turbines: a 5×5×5 core (about 10,000 mB/t) runs two
  full-size Steam Turbine Arrays for about 425,000 FE/t, a 7×7×7 (about 56,700 mB/t) one Nuclear Steam Turbine for
  about 2.3 million, a 7×7×9 (about 79,300 mB/t) two for about 3.2 million.
- **Nuclear Steam Turbine.** A hollow 7×7 tube of Nuclear Turbine Casings (Hardened tier) 21 to 45 long: a reactor's
  turbine-generator on High-Pressure or Contaminated Steam only, up to 240 mB/t a section (a 7×7×45 takes 58,800 mB/t)
  at 40 FE a mB, its shaft at its synchronous 1,800 RPM. Below a quarter of its rated flow for two seconds it trips and
  coasts down (its bypass dumps the steam to the condensers), and it rolls up again once the steam holds over its
  minimum for five; Jade and the GUI say why. Exhaust ports under each low-pressure cylinder send its spent steam to
  Condenser Arrays, and while it drains to them it makes 10% more (the condenser's vacuum, `vacuumBonus`). A
  lubricant tank (200 mB a section, through Lubricant ports) adds 8% on Heavy or Seed Oil and 12% on Lubricant, as on
  the Steam Turbine Array: with both, 48.8 FE a mB, 11% more than a Steam Turbine Array with the same bonuses on the
  same High-Pressure Steam (43.9). Formed, it's a nuclear turbine-generator set on a raised deck in a sage-grey enamel, with crossover
  arches from its moisture separator reheaters and a sight port onto each low-pressure cylinder's last-stage blades.
- **Control.** The GUI shows thermal power, k-effective, reactivity, period, the four banks, temperatures, pressure,
  xenon and decay heat, trends of the last minute, and the protection page. Banks move from the GUI, by redstone (a
  stop signal SCRAMs it; *Redstone drives rods* holds every bank at least signal/15 in) and by the machine control API
  (`bank_a`..`bank_d` 0-100, `scram`; switched off, every bank drives in). Trips on high power, short period, high fuel
  temperature, high pressure and low coolant flow SCRAM it (every rod in within two seconds); RESET clears a trip.
  Rods load from the nine input slots (from the middle of the core out) and spent ones come out to the nine output
  slots only while it's shut down. The Fuel page's core map shows each channel's burnup, outlines the most-burned third
  to replace, and brings out the rods you pick at the next shutdown, for refuelling by thirds.
- **Radiation.** A running core is a strong source through its vessel (`runningDoseRate` scaled by power and decay
  heat): build concrete, lead or water round it.

**Failures.** Every failure warns first: an alarm list on the reactor GUI's Safety page, on Jade, and a klaxon (Silence
stops it until a new alarm sounds).

- **Cladding failure** above about 1,200 °C (`claddingFailureTemperature`): zirconium reacts with steam, making Hydrogen
  (`zirconiumHydrogen`) and letting fission products into the coolant, so the coolant and the containment's air turn
  radioactive.
- **Hydrogen** builds up in the containment's air; above 4% (`hydrogenIgnition`) a spark or heat source (fire, lava,
  torches, a lit machine, Corium) ignites it in an explosion.
- **Meltdown** above about 2,800 °C (`fuelMeltTemperature`): the core becomes **Corium**, a glowing, intensely
  radioactive molten fluid that pours out and melts down through blocks (up to `coriumMeltDepth`), but not obsidian,
  Containment Concrete or a Core Catcher (`arcforge:corium_resistant`). It slowly cools, faster beside water, into
  **Solidified Corium**, still radioactive.
- **Overpressure**: past 130% of the vessel's pressure (`vesselBurstFactor`) a steam explosion ruptures it.
- **Prompt-critical excursion**: a power spike in seconds (`excursionPower`) ends in an explosion that destroys the
  vessel.
- Explosion size grows with the energy and pressure stored (`explosionScale`, `hydrogenExplosionScale`) up to
  `explosionMaxRadius`. `explosionsBreakBlocks`, `meltdownMeltsBlocks`, `fallout`, `falloutBlocks` and `falloutSpreads`
  turn each kind of damage off.
- **Fallout.** Without a sealed containment, failures release radioactive ash that settles over the chunks round the
  reactor like snow, in layers drifted to different heights. Every minute a share of each contaminated chunk's fallout
  (`falloutSpreadRate`, 2%) spreads to the four chunks round it, most downwind (the wind turns each in-game day),
  settling there too; Corium and Solidified Corium loose in the world seep into their chunk's ground (`coriumSeep`).
  Contaminated chunks glow: green motes hang in their air, more the worse it is, with ash falling where it's heavy
  (`falloutParticles`). The dose is full under open sky and a tenth under cover. It decays over in-game days: most with
  a 2-day half-life, a fifth with 30 (`falloutShortHalfLife`, `falloutLongHalfLife`, `falloutLongShare`), and the ash
  weathers away as it does. Players and what they hold pick up contamination (a hazmat suit takes most of it); the
  **Decontamination Shower** (mounted overhead, with water and a HEPA Filter) washes the players under it and what they
  carry.

**Containment and safety.**

- **Containment Building**: any sealed room built of **Containment Concrete** with **Steel Liner** on its inside face
  (the lined **Containment Dome** for a domed roof), round the reactor and its steam generators, found by flood fill
  from the vessel up to 32,768 blocks of air (`containmentMaxVolume`). **Airlocks** are interlocked doors for people
  (build them in pairs: an open one with no shut partner breaks the seal); the **Equipment Hatch** is a 3x3 bolted round
  door for machines (open, the containment isn't sealed); rows of **Penetrations** carry pipes, conduits and cables
  through the wall. Sealed, its walls absorb explosions up to `containmentStrength` (a bigger blast breaches the nearest
  wall) and fallout stays in its air.
- **Emergency Core Cooling**: **ECCS Accumulators** (64,000 mB of water) and powered **ECCS Pumps** touching the vessel
  inject water when coolant falls below 75%; pumps draw from tanks beside them or the Suppression Pool.
- **Relief Valves** touching the vessel let more steam out before it bursts, into the **Suppression Pool** (water inside
  the containment) when there is one.
- **Hydrogen Recombiners** in the containment remove Hydrogen without a flame; a **Core Catcher** under the vessel stops
  Corium.

**Spent fuel.** **Spent Fuel Racks** hold four rods and must stand under at least 3 blocks of water (`poolDepth`): the
water cools and shields them, and hot rods glow Cherenkov blue. A rack takes the pool's water in on its own (a water
source over it, or two beside it), so racks can be placed before the pool is filled. Item Conduits and hoppers can feed
it rods (from the Fission Reactor's Output port, say); they come out by hand. Conduits don't take water, so run them
through the pool's floor or wall. A drained rack heats up until its rods' cladding fails.
Once a rod's decay heat is below 3 (`dryCaskMaxHeat`), a **Dry Cask** (concrete over steel) holds seven and shields them
anywhere, keeping them when broken.

**Reprocessing and waste** (Chemical Reactor unless noted):

```
100 Ammonia + 200 Oxygen --> 100 Nitrogen Dioxide;  150 Nitrogen Dioxide + 50 Water --> 100 Nitric Acid
spent rod + 500 Nitric Acid + 100 Kerosene --[PUREX Plant]--> 4 Recovered Uranium + Plutonium Oxide + HLW
Recovered Uranium + 400 Hydrofluoric Acid + 100 Fluorine --> 100 UF6 (at its enrichment)
Depleted Uranium Dust + 100 Oxygen --> Depleted Uranium Dioxide
5 Plutonium Oxide + 3 Depleted Uranium Dioxide --[crafting]--> 2 MOX Blend
MOX Blend --[Metal Press, Pellet Die]--> 2 Green MOX Pellets --[Induction Furnace]--> MOX Fuel Pellet
Zircaloy Tube + 8 MOX Fuel Pellets --[crafting]--> MOX Fuel Rod
1,000 High-Level Liquid Waste + 4 glass --[Vitrification Plant]--> Vitrified Waste Log
4 used HEPA Filters / a hazmat piece / 16 contaminated items + Waste Drum --[Waste Compactor]--> Low-Level Waste Drum
```

The **PUREX Plant** is an empty hot cell of **Hot Cell Casing** with lead-glass **Hot Cell Windows**, 3 to 9 across and
3 to 6 tall (200 FE/t). Rods must have cooled first. Plutonium Oxide comes from the plutonium a rod bred (fractions
carried between rods) and has no use but MOX; a MOX rod holds ten. **High-Level Liquid Waste** (HLW) goes to the
**Vitrification Plant**: **Vitrified Waste Logs** are radioactive and warm, their activity halving every 30 in-game days
(`wasteLogHalfLife`). The **Geological Repository**, placed below Y -40 (`repositoryMaxY`) with deepslate round it,
takes logs and Dry Casks and stores them safely. Low-Level Waste Drums can be stored anywhere shielded.

**Thorium.** Monazite Dust + 250 mB Lye gives **Thorium Dioxide** (75% Rare Earth Dust too), pressed and sintered into
Thorium Pellets for **Thorium Blanket Rods**, which breed U-233 in the core. Switched to **THOREX**, the PUREX Plant
gives back Thorium Dioxide and **Uranium-233 Oxide**; one U-233 Oxide and three Thorium Dioxide make four **U-233 Fuel
Blend** for **U-233 Fuel Rods**.

**Advanced cores** (in the same vessel, by the coolant you fill it with):

- **Lead-bismuth fast reactor**: two Lead and two Bismuth ingots in the Arcforge Furnace give four **Lead-Bismuth
  Ingots**, melted in the Arc Melter into **Lead-Bismuth Eutectic**. No moderator; 15-20% fuel or MOX; thorium blankets
  round it breed. It runs at 900 °C and more at low pressure, and the Steam Generator makes **Superheated Steam** from
  its hot metal. It freezes below 125 °C.
- **Molten salt reactor**: **Fuel Salt** (one Uranium Tetrafluoride, four **Lithium Fluoride** and two **Thorium
  Tetrafluoride** for 1,000 mB, the uranium's enrichment carried in) fills the core, with Control Rod Channels only:
  build enough of them (about one cell in three) to hold it subcritical with every rod in before filling it. **Salt
  Processing Units** touching the vessel remove fission products online as High-Level Liquid Waste. A **Freeze Plug**
  under the floor, with a shielded **Drain Tank** below it, stays frozen while powered and cool; if the salt overheats
  (780 °C, `freezePlugMelt`) or power is lost it melts and the salt drains, so the core can't melt down, and even a
  prompt-critical spike only melts the plug. It runs at about 700 °C, and the Steam Generator makes High-Pressure Steam
  from it.

### Fusion

The fusion tier sits above the Fission Reactor. It is in the **Arcforge: Fusion** creative tab and the Handbook's Fusion
chapter, and its quest chapter opens after Nuclear Power.

**Fuels.**

- **Deuterium**: the Electrolyzer splits Heavy Water into it.
- **Tritium**: **Lithium Target Rods** (a Zircaloy Tube and two Lithium-6 Fluoride) breed it in a Fission Reactor,
  and the **Tritium Extraction Unit** bakes it out with heat. A D-T reactor's **Breeding Blanket** breeds more.
- **Helium-3**: stored tritium decays into it.
- **Lithium-6**: the **Lithium Isotope Separator** enriches Lithium Fluoride a step at a time. Lead and Lithium-6
  Fluoride make **Lead-Lithium**.
- **Helium**: some gas caps are helium-rich (`world.oilDeposits.heliumRichChance`), and the **Cryogenic Distillation
  Column** (always 3×3, 6–16 tall) separates it from their gas. With no feed and its air intake on (the button
  under its feed tank; a new column starts with it off), the column distils air into Nitrogen, Oxygen and Argon instead.

**Cryogenics.** The **Cryogenic Plant** (a cold box 3–7 across) liquefies Nitrogen and Helium; the bigger its inside,
the faster it runs. Liquid Nitrogen and Liquid Helium boil off out of any tank except a **Cryogenic Tank**
(`fusion.cryogenics.boilOffPerMinute`).

**Magnets.** Arcite-Tungsten Composite is pressed into wire and sintered into **Superconducting Tape**, which is wound
into coils. The coils make the Toroidal Field, Poloidal Field and Central Solenoid blocks, or Stellarator Coils.

**The tokamak.** A compact ring round a vertical axis, of major radius R from 3 to 7 (9×9×9 up to 17×17×13). From the
axis outwards it has these layers:

1. the Central Solenoid, one column;
2. the plasma chamber, its inner wall and roof **First Wall** and its floor **Divertor Cassettes**;
3. the **Breeding Blanket** as the chamber's outer wall, and over and under it;
4. the Toroidal Field Coils closing the ring top and bottom, with the Poloidal Field Coils set into those layers;
5. a cylindrical **Cryostat** wall of Cryostat Casing.

The cryostat wall takes the controller, **Vessel Ports** and Reactor Glass windows. The Handbook has a blueprint for
every layer.

Port modules go on Vessel Ports, and Quench Protection Units go against the cryostat:

- the **Neutral Beam Injector** and **Gyrotron** heat the plasma;
- the **Pellet Injector** and **Gas Puff Valve** fuel it;
- the **Cryopump** holds the vacuum and pumps out the exhaust;
- the **Diagnostics Port** gives exact readings;
- the **Direct Energy Converter** turns the charged particles streaming out of the plasma straight into FE (up to
  250 MW each, at 15,000 FE/t a MW, half again the thermal route), which matters most on D-He3.

Formed, it draws as a plated cryostat. While it burns, the plasma glows pink through its windows. With Stellarator
Coils in place of the solenoid and toroidal coils it is a **Stellarator**: steady, with no current to drive and nothing
to disrupt, but it confines less well.

**Running it.** The controller's desk shows the plasma, the plant and the controls. The start-up checklist must be
complete before Run starts a pulse:

1. the vessel pumped down;
2. the magnets cold (Liquid Helium for the full field, Liquid Nitrogen for 40% of it);
3. the field up;
4. the solenoid charged;
5. heating ready;
6. fuelling ready.

The plasma is a 0-D model stepped once a second: confinement from IPB98(y,2), fusion from the D-T and D-He3
reactivities, and the Greenwald density, beta and q95 limits. A pulse lasts as long as the solenoid's flux. Its heat
leaves as Hot Coolant and Hot Lead-Lithium for Steam Generators (High-Pressure Steam, for Nuclear Steam Turbines): about
3.5M FE/t at R3 (two full-size turbines) and 23.5M FE/t at R7 (ten), on 50 MW of heating (`fusion.reactor.huPerMegawatt`).

**The helium loop.** Fill the coolant tank with Helium instead of Water and the wall comes out as **Hot Helium** (100 HU
a mB), which also takes the blanket heat the Lead-Lithium can't. A **Helium Gas Turbine** runs on it straight: a hollow
5×5 tube of Helium Turbine Casings (Arcforged tier), 15 to 31 long, taking up to 116 mB/t a section at 800 FE a mB
(about 8M FE/t at full size) and sending the Helium back out of its Output ports. The largest reactor runs on four.

Repeat restarts a pulse when the last one ends. **Fast Shutdown** ends the plasma at once. Redstone and the machine
control API (docs/API.md) can drive it too.

**What goes wrong.**

- **Disruptions** from too much density, beta or current, or from vertical drift. They wear the First Wall and
  Divertor, and runaway electrons can open a vacuum leak.
- **Quenches** if the coils warm up. Quench Protection Units spare the coils.
- **Overheating** when the coolant runs short.
- **Tritium release**, which lands as fallout.
- **Neutrons**, a radiation channel of their own. Water, concrete and the blanket stop them, lead hardly does, and no
  Hazmat Suit does.
- **Activation**: worn parts become radioactive.

The **Remote Handling Arm**, mounted facing a Vessel Port, swaps worn parts for spares while the reactor is shut down.
It returns **Activated Components** for the Geological Repository.

**The Tritium Plant** (3–7 across, 3–5 tall) separates the Cryopumps' **Fusion Exhaust** back into Deuterium, Tritium,
Helium-3 and Helium. Tritium permeates out of ordinary tanks and cylinders; the **Tritium Canister** keeps it.

Damage, quench damage and contamination can each be switched off under `fusion.reactor`.

### Fermenting

**Fermenter** (Tempered). Ferments a crop with 100 mB of water into 100 mB of **Ethanol** in 5 seconds at 10
FE/t, with a 10% chance of bone meal (wheat, potatoes, carrots, beetroot, sugar cane, melon slices and sweet
berries; recipes are data-driven, `arcforge:fermenting`). Crops go in on top, bone meal comes out the bottom,
energy at the back; 8,000 mB tanks of water and ethanol; Speed and Energy upgrades. Ethanol burns in the Fuel
Burner and the Gas Turbine Array, and catches fire in the world like Naphtha.

Dried Hops (from the Grain Dryer) in its additive slot add 20% Ethanol, one lasting 4 operations, and Dried Grain
and Dried Sorghum ferment in half the time. Fermenting gives off **Carbon Dioxide** (a gas, 1 mB per mB of Ethanol)
out of any face set to Gas Output; with none, or with its 4,000 mB tank full, it goes into the air.

**Slime culture.** With a Slimeball in the additive slot as a starter culture, a Sugar and a Kelp (in its two input slots,
either way round) and 250 mB of water grow a new Slimeball into the output slot in 60 seconds, six times as long as a
batch of Ethanol (`arcforge:culturing`: `ingredients`, `fluid_input`, `culture`, `result`, `time`, optional `energy`).
The starter is never used up; a culture makes no Ethanol or Carbon Dioxide, and Dried Hops don't change it.

**Slimeballs** also come from 2 Pine Resin and a Kelp at a crafting table, and from 250 mB of Latex and a Lime Dye in
the Chemical Reactor (2 Slimeballs).

### Farm chemistry

**Air Separator** (FE). Separates the air round it into 80 mB of **Nitrogen** and 20 mB of Oxygen every 2 seconds at
80 FE/t, anywhere but the End. Oxygen goes out of Oxygen faces, Nitrogen out of Gas Output faces; when one tank is
full, that gas goes back into the air.

**Haber Reactor** (FE and heat). 60 mB of Hydrogen and 20 mB of Nitrogen make 40 mB of **Ammonia** every second at
60 FE/t and 10 HU/t, only at 450°C or hotter (heat through its heat face, e.g. from a Fuel Burner).

The **Chemical Reactor** (now with three item slots) makes **NPK Fertilizer** (Basic Slag, Wood Ash or Potash and 100 mB
of Ammonia make two; so do 3 Bone Meal, Wood Ash or Potash and 100 mB of Ammonia; 4 Digestate and 50 mB of Ammonia make
one; +15 nutrients, and crops on the enriched Loam Farmland grow twice as fast until those run out), **Nutrient
Solution** (one NPK Fertilizer in 4,000 mB of water makes 4,000 mB, for the Hydroponic Cell and Greenhouse) and
**Biodiesel** (Seed Oil and Ethanol; a Fuel Burner and Gas Turbine Array fuel, 320 HU per mB up to 1,000°C).

**Biogas Digester.** A solid 3×3×3 of Biogas Digester Casings with a controller in the middle of one side. Plant matter (crops,
seeds, leaves, Press Cake, Compost) and water go in through ports, four items digesting at once, and come out as
**Biogas** (burns in the Fuel Burner and the Gas Turbine Array) and **Digestate** (+4 nutrients). It only works at 35°C
or hotter. It also scrubs its Biogas: `sulfurPerThousandMb` (0.5) Sulfur Dust for every 1,000 mB, into a sulfur slot
(a stack at most) given out of **Sulfur** ports. Recipes are data-driven (`arcforge:air_separating`,
`arcforge:synthesizing`, `arcforge:digesting`).

### Soybeans and crop rotation

**Soybeans** are their own seed; Wild Soybeans grow (rarely) in plains and forests, and grass drops them. They press into 150 mB
of Seed Oil (the most of any seed) and compost. As a legume (`#arcforge:legumes`) they put a nutrient back into Loam
Farmland every growth stage instead of using one. Loam Farmland remembers whether its last harvested crop was a legume,
and a non-legume planted after one grows 1.25× as fast until it's harvested (Jade shows it). In the automated farms and
the Greenhouse Array, legumes need no fertilizer or Nutrient Solution and grow as fast as if they had it. Config
`farming.growing.loamFarmland`.

### Rubber

```
Rubber Dandelion Roots --[Oil Press]--> 100 mB Latex
Resin Tap on a living jungle tree --> 25 mB Latex every 10 s
250 mB Latex --[Grain Dryer, heat]--> Raw Rubber
2 Raw Rubber + 1 Sulfur Dust --[Vulcanizer, 140°C+]--> 2 Rubber
60 mB Ethylene + 40 mB Propylene + Cracking Catalyst --[Chemical Reactor]--> Synthetic Rubber (cures as Raw Rubber)
4 Rubber --[crafting]--> 8 Rubber Gaskets
```

**Rubber Dandelion.** A low crop (yellow flowers, then white seed clocks when ripe) that drops Rubber Dandelion Roots and
seeds. Wild ones grow in meadows, plains and taiga; grass drops the seeds; every automated farm grows it.

**Resin Tap.** Hang it on the side of a log with natural leaves above it (a living tree). Every 10 seconds it drips: on a
jungle log, 25 mB of Latex into its 1,000 mB tank; on a spruce log, a 50% chance of a Pine Resin; on any other log, a
15% chance (it holds 16). Buckets, an empty hand, a hopper under it or a conduit empty it. Pine Resin goes in the
Infuser's additive slot in place of Creosote (one per plank, four per log or wood). Config `farming.cropProcessing.resinTap`.

**Vulcanizer.** A single-block heat machine (HU, no FE) that only works at 140°C or hotter: 2 Raw Rubber (or Synthetic
Rubber: both are `#arcforge:raw_rubber`) + 1 Sulfur Dust cure into 2 Rubber at 12 HU/t (`arcforge:vulcanizing`).
**Synthetic Rubber** (EPDM) comes from the Chemical Reactor, its Cracking Catalyst used up only one time in 50 (an item
input's `consume_chance`). Input on top, output underneath and heat at the back by
default; Speed and Heat upgrades. Config `farming.cropProcessing.vulcanizer`.

**Rubber Gaskets** seal Tempered and better Pressurized Conduits, Pressurized Cylinders and Gas Cartridges, the Hardened
Fluid Tank, and the Jetpacks. Nine Rubber make a Block of Rubber.

### Renewable coal

```
Tree Cutter --> logs, leaves, saplings, sticks, apples (replants itself)
8 biomass + 500 mB Water --[Hydrothermal Carbonizer, 200°C+, 6,000 HU]--> 1 Bio-Coal + 300 mB Water back
Bio-Coal --> fuel like coal / [Carbonizer] Coal Coke + 250 mB Creosote / [Arc Crusher] Carbon Dust
```

**Tree Cutter** (Wrought). Plants saplings from its three sapling slots in a 5×5 area in front of it (on its own level,
starting one block out) and fells every fully grown tree there with FE.

- Saplings go in 2×2 patches with a one-block gap, so spruce, jungle and dark oak grow into big trees and neighbours
  don't merge.
- It takes the whole tree: every log, the leaves (`collectLeaves`) and what they drop. Saplings refill its sapling slots
  first, so it replants; the rest goes to 9 output slots.
- One action every 2 seconds: fell one grown tree (200 FE per log) or plant one sapling (20 FE). Bone Meal in its
  fertilizer slot goes onto a sapling every 2 seconds.
- A tree needs natural leaves (log buildings are safe); one over `maxLogsPerTree` (256) logs is left standing. It fells
  as a fake player, so protection mods can refuse.
- Input on top, output underneath, energy at the back by default. Speed, Energy and Range upgrades. Config
  `machines.automation.treeCutter`.

**Hydrothermal Carbonizer.** A single-block heat machine (HU, no FE) that only works at 200°C or hotter: biomass and
Water cook into Bio-Coal, and some of the water comes back into a second tank (`arcforge:hydrothermal_carbonizing`;
the biomass count, heat and time default to `biomassPerBioCoal`, `heatPerOperation` and `time` in
`machines.chemistry.hydrothermalCarbonizer`). Input (items and Water) on top, output (Bio-Coal and returned water) underneath, heat
at the back by default; Speed and Heat upgrades (Heat: HU per operation x 0.8^n).

**Biomass** is `#arcforge:biomass`: crops, seeds, leaves, saplings, sticks, vines, glow lichen, kelp, Press Cake and
Compost. **Bio-Coal** works as coal everywhere: furnace and combustion fuel for as long as coal, Coal Coke and Creosote
in the Carbonizer, Carbon Dust in the Arc Crusher. Nine make a Block of Bio-Coal.

### Automated farms

Single blocks that grow one crop over and over, drawn growing inside behind the glass. The seed and soil stay; each
harvest takes water (or Nutrient Solution) as it starts, and fertilizer (or bone meal) in the fertilizer slot makes it
1.5x faster (2x with NPK Fertilizer) for as many harvests as it has nutrients.

| Farm | Needs | Speed | Grows |
|---|---|---|---|
| **Glass Cloche** | a soil, 100 mB water a harvest | 1x (about 2 min a crop) | crops, cane, bamboo, cactus, nether wart |
| **Grow Chamber** | a soil, 100 mB water a harvest, 24 FE/t | 3x | the same |
| **Hydroponic Cell** | 50 mB Nutrient Solution a harvest, 48 FE/t | 6x (7.5x with Carbon Dioxide) | the same, plus saplings, flowers and Hops |

Soils: dirt and its kin, Loam (1.25x), sand, and soul sand. The Glass Cloche drops its harvest into what's under it
and has fixed faces; the other two have side configuration, auto-eject, and Speed and Energy upgrades. Recipes are
data-driven (`arcforge:cloche`, with the `arcforge:cloche_soils` data map), and any ordinary crop from another mod
grows in dirt or Loam without one.

### Greenhouse Array

A glass building, 5x5 to 11x11 and 4 to 8 tall: Greenhouse Frame edges, Pressure Glass walls and roof, a Greenhouse
Controller in one wall, **Planting Beds** in the floor and **Grow Lamps** under the roof. Put a soil and a seed in each
bed; the greenhouse grows, harvests and replants them all, sending the harvest out of its output ports.

Water is required (50 mB a harvest); everything else makes every bed faster:

| System | Through | Effect |
|---|---|---|
| Nutrients | Nutrient Solution or fertilizer | x2 (plain fertilizer x1.5) |
| Carbon Dioxide | a gas port | x1.3 |
| Heat | HU through a heat port | keeps the air at 24°C |
| Grow Lamps | FE | growth at night, underground and in the Nether |

The air starts at the biome's temperature (cold without a sky), and crops grow at full speed from 18 to 30°C. The GUI
shows the temperature, each system's state and the growth speed.

### Automation

**Assembler** (Tempered). An automatic crafting table.

- Set a crafting recipe in its 3×3 pattern: click a cell with an item to copy it there (the item isn't used), or
  press JEI's + on the recipe.
- Ingredients go into its 18-slot buffer, which only takes items the pattern uses.
- Each craft takes 400 FE over 20 ticks. The result goes to the output slot, and leftovers such as empty buckets
  go to the two slots beside it.
- A craft whose result or leftovers wouldn't fit waits, and uses nothing.
- Output faces send out results and leftovers.

**Block Breaker** (Wrought). Breaks the block in front of it with FE, keeping the drops in its 9 slots.

- No tool is needed: it drops what the right tool would, without enchantments.
- It takes `max(4, hardness × 4)` ticks at 40 FE/t: stone 6 ticks, iron ore 12, obsidian 200.
- It never breaks unbreakable blocks, fluids, Arcforge multiblock parts, or anything in
  `#arcforge:breaker_blacklist` (spawners, vaults, reinforced deepslate and end portal frames).
- It breaks as a fake player, so protection mods can refuse.

**Block Placer** (Wrought). Places the first block it can from its 9 slots into the block in front of it (air,
water or anything replaceable), for 20 FE each, every 4 ticks. Items that aren't blocks, or blocks that can't
stand there, are skipped.

The Breaker and Placer can face any of the six directions. Facing up or down, their other faces are fixed: top
north, bottom south, left west and right east. Their redstone setting has a fourth mode, **Pulse**: one break or
placement per redstone pulse.

**Vacuum Collector** (Tempered). Pulls dropped items into its 18-slot buffer, for 10 FE per item entity.

- It reaches 5 blocks out on every axis; set 1 to 9 with the − and + buttons.
- Items must have been on the ground for 10 ticks.
- A Conduit Filter in its filter slot limits what it takes. An unset filter takes everything, and the filter's
  direction is ignored.
- The range shows as an outline while you hold a Vacuum Collector, or with the eye button in its GUI.
- It also gathers experience orbs into a Liquid Experience tank that fluid conduits drain from its Output faces.

**Electric Enchanter** (Tempered). Enchants items and books with FE, Lapis Lazuli and Liquid Experience, fully automated.

- **Target:** its GUI lists every enchantment the item in it supports (by the enchantment's supported items, as the anvil
  checks; all of them with no item, or for a Book), each with a level up to its maximum. Click a name for its top level
  or to clear it, - and + for a level at a time. Picking one drops any target it clashes with. Treasure enchantments
  (Mending, Frost Walker, the curses) are only offered with `allowTreasure` on. The Settings Card copies the target.
- **Each operation** gives the item every target enchantment it supports and doesn't clash with, up to the target
  level; a Book becomes an Enchanted Book. An item that already has it all passes straight to the output.
- **Cost per level gained:** Lapis equal to the level, and Liquid Experience worth the vanilla enchanting cost of that
  level (its minimum cost in XP levels, as points from level 0, at 20 mB a point; `experienceCostMultiplier`). A top-up
  pays only for the levels it gains. Costs are drawn as they're needed, so no cost is too big for its 32,000 mB tank.
  Plus 10,000 FE an operation over 100 ticks (`energyPerOperation`, `ticksPerOperation`).
- Sides: input (items, Lapis and Liquid Experience), output, energy. Speed and Energy upgrades. Its book floats over an
  enchanting plate on top, turning its pages while it works. Config `machines.processing.electricEnchanter`.

All four take Speed and Energy upgrades. Config: `machines.automation.assembler`, `machines.automation.blockBreaker`,
`machines.automation.blockPlacer` and `machines.automation.vacuumCollector`.

**Arc Quarry** (Hardened). A 3×3×3 digital miner. Its item places the whole machine in a clear 3×3 space, 3 blocks
tall; the parts around the centre all act as the Quarry (using, breaking, the Wrench, conduits on any outer face).

- **Area:** a square around the Quarry, radius 10 by default (up to `maxRadius`, 32), from Y 0 to 60 by default.
  It mines from the top layer down.
- **Filter:** 18 cells, like a Conduit Filter's but for blocks. Click a cell with a block, click its chip to cycle
  the block's tags, or type a block tag (with suggestions) to add it. Allowlist or Denylist. **Scan** counts what
  matches, with the most common blocks.
- **Cost:** 200 FE a block at 1 block a second, with Speed and Energy upgrades. **Silk Touch** costs 5×.
- **Replace** (on by default) fills each mined space from its replace slot (any block), and pauses when it runs out.
- It skips air, fluids and waterlogged blocks, unbreakable blocks, anything with a block entity, multiblock parts
  and `#arcforge:breaker_blacklist`. Each block is checked again just before it's mined, and it mines as a fake
  player, so protection mods can refuse.
- Drops go to a 27-slot buffer and out of the cube's Output faces. It pauses, saying why, when full, out of power,
  out of replace blocks, or (without chunk loading) waiting for an unloaded chunk.
- Its area shows as an outline while you hold a Quarry, while its settings are open, or always with its eye button.
- Config `machines.automation.arcQuarry`, including `chunkLoading` (off by default), which keeps its own chunk and the one
  it's working in loaded.

### Upgrades

Speed, Energy, Heat, Thermoelectric Efficiency and Range upgrade cards go in a machine's Upgrades tab, up to 8 of each.

| Upgrade | Effect (n installed) | Machines |
|---|---|---|
| Speed | Works 2^(n/2) times as fast (16x at 8), using power or fuel just as fast, so the cost per operation doesn't change | All with an Upgrades tab |
| Energy | FE per operation x 0.8^n (17% at 8); Combustion Plant: FE per fuel x (1 + n/8) | Arc Crusher, Arc Crushing Array, Metal Press, Metal Pressing Array, Electric Pump, Combustion Plant, Tree Cutter, Carbon Reclaimer, Fischer-Tropsch Reactor |
| Heat | Heat per fuel or lava (and from nearby lava and magma) x (1 + n/8); Thermoelectric Plant: efficiency / 0.8^n, up to 100% | Firebox, Geothermal Plant, Thermoelectric Plant |
| Thermoelectric Efficiency | FE per HU x (1 + 0.0625 n) (+50% at 8), on top of Heat upgrades | Thermoelectric Plant |
| Range | Area radius + n (5×5 becomes 21×21 at 8) | Tree Cutter |

### Pipette

A Pipette (a glass pane, an iron nugget and Raw Rubber or Rubber, on a diagonal) empties a machine's tank. Pick it up
in the machine's GUI and hover a tank gauge: it lights up and its tooltip says "Click to empty". A click destroys
everything in that tank, input or output, gas or liquid. It works on every machine and multiblock GUI with tank gauges,
not on Fluid Tanks or Reservoirs.

## Logistics

### Conduits

Thin pipes that connect automatically to other conduits of the same type and to machines.

**Dyed conduits.** Craft 1 to 7 conduits of one kind with a Plastic Sheet and a dye to sheathe them in that
colour (a sheathed conduit on its own in the grid strips it). Sheathed conduits join only their own colour or
plain conduits, so two lines of the same type can run side by side without merging.
 A side
touching a machine starts on **Auto**: it follows the machine's own side configuration, so an
Arcforge machine's output faces are pulled from and its input faces are pushed into. Other mods'
blocks are pushed into (energy and heat blocks that can only give are pulled from). Use the wrench
to force a side to **Input** (push into the machine) or **Output** (pull from it) regardless, or to
**Disabled**. Conduits of different tiers connect, and a network runs at the rate of its lowest tier.

| Type | Wrought | Tempered | Hardened | Arcforged |
|---|---|---|---|---|
| Energy (FE/t) | 256 | 1,024 | 8,192 | 262,144 |
| Item (items per transfer) | 8 every 1.0s | 16 every 0.5s | 32 every 0.25s | 64 every 0.1s |
| Fluid (mB/t) | 200 | 800 | 3,200 | 12,800 |
| Thermodynamic (HU/t) | 50 | 200 | 800 | 51,200 |

Conduits store what they pull, so they keep pulling from machines even when nothing will take it yet:

The Thermodynamic rates are in config (`power.heat.thermodynamicConduits`); the Arcforged one carries a big multiblock's
heat. Heat Cells and Thermal Capsules keep their own rates (up to 3,200 HU/t).

- **Energy** and **Thermodynamic** conduits each hold one tick's worth of their tier's rate
  (e.g. 256 FE per wrought energy conduit), and glow while they hold or move energy or heat (thermodynamic conduits from dull red to white-hot with the temperature).
- **Fluid** conduits are glass and show the fluid inside. Each holds 1,000 mB, and a network
  carries one fluid at a time.
- **Item** conduits are glass and show items travelling through. Each stores up to 4 stacks,
  shown resting in its centre, and sends them on once a destination has room. Items that can't
  be delivered are rerouted or stored; they are only dropped when the conduit is broken.

**Conduit Facades** (6 from 3 Iron Nuggets and a Steel Plate) hide conduits. A facade is a 16×16×1 panel over one side of
a conduit, connected or not; the conduit keeps connecting and working through it, its arm coming through a hole in the
panel (an output's flange shows through it like a port). A ghost panel shows where one will go.
- Right-click a facade with a full, non-translucent block (no block entity) to dress it in that block's look; one block
  is used and the old one comes back. Facades of the same block tile like the real block, tinted blocks (grass, leaves)
  keep their colours, and a solid facade hides the face of the block behind it.
- Sneak-right-click with an empty hand to take its block back, then again to take the facade off; mining it or the
  Wrench (Dismantle) takes it off too. Six facades make the conduit a full block to walk on.
- `logistics.conduitFacades.blocklist` lists blocks a facade can't copy.

**Conduit Filters** go on an item, fluid or pressurized conduit's connection to a machine and decide what passes: nine
slots, allowlist or denylist, exact or by tag, components or not, and which way (Insert, Extract or Both).
- **Redstone:** a filter can follow a redstone signal on the conduit itself (a lever, a powered block, a comparator or a
  Redstone Link receiver touching it): **Ignore** (the default), **Open when powered** or **Open when unpowered**.
  Closed, the connection does nothing in the direction the filter covers: a closed Insert filter stops the network
  putting things in there but still lets it take things out. Items already moving wait or go elsewhere, as for a full
  machine. The conduit reads its signal when a neighbour changes, never every tick.
- **Gates:** a filter with no slots set but a redstone mode passes everything while it's open, so it works as a valve.
- A red pip beside the filter's LED (on the conduit and on the item) shows a redstone mode: lit while open, dark while
  closed. Jade shows the mode and whether it's open; the Settings Card copies it with the rest.
- Energy and thermodynamic conduits take no filters, so they can't be gated this way.

### Fluid Tanks

A slim glass tank that shows the liquid inside, and glows with lava or any other glowing fluid.

| | Wrought | Tempered | Hardened | Arcforged |
|---|---|---|---|---|
| Capacity (mB) | 16,000 | 64,000 | 256,000 | 1,024,000 |
| I/O per operation (mB) | 500 | 2,000 | 8,000 | 32,000 |

- Right-click with a filled bucket to pour it in, or with an empty bucket to take a bucket out.
- In the GUI, a filled bucket (or any fluid container) in the top slot empties into the tank and the
  empty container drops into the slot below. An empty bucket there is filled from the tank instead.
- A Canister in the top slot empties into the tank, and one in the bottom slot fills from it, at the
  canister's rate; either way it stays in its slot.
- Pick the tank up with the wrench (Dismantle mode, sneak-use) to keep its fluid on the item; the item shows the
  fluid inside. Breaking it any other way spills a source block of the fluid (if it held at least
  a bucket) and drops the tank empty. A comparator reads how full it is.
- Sides: fill from every side and drain from the bottom by default. Output faces push fluid into
  the block beside them, so stacked tanks drain downwards into the lowest one.

### Reservoirs

Three connected storage blocks. Touching blocks of the same one join and are drawn as one.

**Fluid Reservoir** (the Reservoir until it was renamed). A 32,000 mB glass tank in a thin steel frame for liquids; it
refuses gases. Fluid Reservoirs that touch merge into one tank of any shape and size: the frame runs only round its
outer edges and the liquid is one body at its level.

- The tank shares one liquid and fills from the bottom up: the lowest layer first, spread evenly.
- Any block takes and gives the liquid (buckets, conduits, pipes, an XP Drain on top), and a comparator on any
  block reads the whole tank.
- A broken block keeps its share of the liquid on the item and rejoins whatever it's placed against.
- Tanks of different liquids stay apart. Up to `logistics.reservoir.maxBlocks` (4,096) blocks make one tank.

**Gas Reservoir**. A 64,000 mB pressure vessel for gases: heavy steel corner pieces at the vessel's outer corners, steel
beams along its outer edges, clear glass between. It refuses liquids and connects only to Pressurized Conduits.
Touching ones merge into one vessel of any shape; the gas fills it evenly and shows as a tint through the glass,
stronger the fuller it is (glowing gases glow). A Gas Cartridge fills or empties it by hand, a comparator reads the
whole vessel, and a broken block keeps its share.

**Item Reservoir**. Bulk item storage, like Create's Item Vault: riveted steel, 20 slots a block. Blocks that make a
solid box (a cross-section 1 to 3 blocks wide and tall, a length up to 3 times its width, along any axis) form one store
with rims round its outside and a band at each end; others stay stores of their own. Any block opens the whole store
(a scrolling grid with a search box, `@mod` for a mod), takes and gives items through hoppers and conduits, and gives a
comparator its fill. Broken, a block spills its share; the Wrench's Dismantle keeps it. Sizes and capacities are in the
`logistics.reservoir` and `logistics.itemReservoir` config sections.

### Liquid Experience

Experience as a glowing liquid, 20 mB per point, in `c:experience` (other mods' liquid experience works with it).

- **XP Drain:** a grate on top of any fluid container. Orbs that land on it run into the container; a player
  sneaking on it is drained a level at a time.
- **XP Shower:** hung under a block and fed by conduit or from a tank above it. A player sneaking under it (up
  to 3 blocks down) gains experience a level at a time; a redstone signal turns it off.
- The **Vacuum Collector** also gathers orbs into a 16,000 mB Liquid Experience tank.
- **Without mobs:** the Induction Furnace (8,000 mB), the Induction Furnace Array (16,000 mB) and the Arcforge Furnace
  (16,000 mB) bank the experience of what they smelt and sinter, and the Block Breaker (8,000 mB) what the blocks it
  breaks drop. Set a face (or a port) to **Experience** to draw it off, or let auto-eject push it (`experienceOutputRate`,
  1,000 mB/t). A full tank only stops the banking: the machine never stalls, and the rest goes out the old way. The
  Experience tab shows what's banked. Arcforge Furnace recipes (`arcforge:arcforge_smelting`) take an optional
  `experience`, as sintering ones do.
- The **Electric Enchanter** spends it (see Automation).

### Heat Pipe

A late-game block for moving large amounts of heat between multiblocks: a thick insulated steel jacket running unbroken
from end to end, flanged end caps, and a thin window band along it showing a core that glows from dull red to white-hot with the heat it
carries.

- Heat Pipes in a straight line form one pipe, up to `heatPipe.maxLength` (32) blocks. It connects only at its two ends,
  to heat ports or heat faces (flanged end caps there), never along its sides.
- It carries heat from the hotter end to the colder one, never the other way, up to `heatPipe.ratePerTick`
  (262,144 HU/t), and loses `heatPipe.lossPercentPerBlock` (0.5%) of it per block of length: a 32-block pipe delivers
  about 85%.
- A longer straight line splits into pipes of 32 that don't pass heat to each other.
- Jade shows its length, loss, rate and temperature. Made from Arcforged Alloy, Tungsten plates, Rock Wool and an
  Arcforged Thermodynamic Conduit.

### Limited by connections

Every machine and multiblock that gives out heat, FE or steam (Firebox, Fuel Burner, Geothermal Plant, Combustion and
Thermoelectric Plants, Firebox Array, Solar Thermal Array, Steam Boiler Array, Steam and Gas Turbine Arrays) watches
whether what's connected holds it back. When its buffer stays nearly full while it gives out less than it could, for a
few seconds, its GUI and Jade show a yellow line such as "Limited by connections: 3,200 / 50,400 HU/t" (FE/t, or mB/t
of steam). It clears as soon as output catches up, and never shows while the machine is idle or has nothing connected
to take its output. The thresholds are in config (`power.outputLimit`).

### Quantum Tunnel

Every tunnel on a frequency, in any dimension, shares one buffer: 4,000,000 FE, 400,000 HU, 64,000 mB of
liquid, 64,000 mB of gas and 9 item slots (config `quantumTunnel`).

- Name frequencies in its GUI: public (anyone) or private (you and the players you trust at a Security
  Terminal). Up to 32 per player; the maker may delete one (and its contents).
- Each face is set per resource (FE, heat, liquid, gas, items) to none, input or output. Output faces push
  into what they touch: up to 4,194,304 FE/t per face (configurable), with Arcforged rates for the other resources.
  A face's port shows its mode's ring.

### Chunk Loader

Keeps chunks loaded for the player who placed it: its own, 3x3 or 5x5 (radius 0 to 2, set in the GUI, which
maps them and outlines them in the world).

- Each player may keep 128 chunks loaded in all (`logistics.chunkLoader.chunksPerPlayer`).
- Optional: only while its owner is online (`requireOwnerOnline`), and FE per chunk per tick (`energyPerChunk`,
  0 by default).
- It stops when broken, when a redstone signal turns it off, or when it runs out of FE.


### Wired Machine Link

A Link Conduit (a thin Iolite-cored cable, up to 64 blocks, `logistics.machineLink.maxCableLength`) runs from one machine, or any
outer face of a formed multiblock, to a Wired Machine Link. Each of the link's other faces can then be set to any port
mode that machine has, and works as that port would: items, fluids, gases, FE and heat go straight to and from the
machine, with no limit of its own, and output faces push with the machine's auto-eject. The face the cable is on becomes
a locked purple Wired Machine Link port (shown in the machine's Sides or Ports tab and in Jade) until the cable comes
off; then it's back to what it was. One link per machine. The cable carries nothing itself, never branches, and glows
while the link is live. The link's GUI shows the machine (e.g. "Steam Boiler Array 7×7×16"), the face the cable is on
and its length, or "Not linked" and why.

### Redstone Link

A small plate (2 from a Steel Plate, a Redstone Torch, Redstone Dust and an Ender Pearl) placed on any face of a block,
like a button, that carries a redstone signal over the air on a named **channel**.
- **Sender:** reads the strongest signal going into the block it's on, or into itself (0–15), and sends it.
- **Receiver:** puts out the strongest signal from the senders on its channel in range, weakly round it and strongly
  into the block it's on, as a lever does.
- A placed Link is a Receiver; place it sneaking for a Sender. Sneak-right-click with an empty hand, or the Wrench in
  Configure mode, switches it (the action bar says which). The arrow on its face points to the antenna on a Sender and
  away from it on a Receiver; the antenna's tip lights red while it carries a signal.
- **Channels:** right-click it for the channel list, the Quantum Tunnel's in miniature: create a channel (public, or
  private to you and the players you trust at a Security Terminal), pick one, or delete one you made. It shows the
  channel's strength, the Link's own signal and how many senders and receivers are on it. Any number of Links can share
  a channel; a Link on none does nothing.
- **Range:** a receiver hears loaded senders within `logistics.redstoneLink.range` (256 blocks; 0 for the whole
  dimension) in the same dimension, or in any dimension with `crossDimension`. Nothing loads chunks: a sender whose
  chunk unloads drops out. Jade shows a Link's mode, channel and signal, and "Out of range" on a receiver no sender
  reaches.
- Updates follow events, never polling, and each channel updates at most once a tick, so a receiver that feeds a
  sender on its own channel settles (holding its signal) instead of flickering.
- The Settings Card copies its channel and mode.
### Energy Cells

A full-block FE store. Its side windows light up segment by segment as it charges, and it gives
off more light the fuller it is.

| | Wrought | Tempered | Hardened | Arcforged |
|---|---|---|---|---|
| Capacity (FE) | 500,000 | 4,000,000 | 32,000,000 | 256,000,000 |
| I/O (FE/t) | 512 | 2,048 | 16,384 | 262,144 |

- Output faces push FE into neighbouring machines every tick. By default the front (the side
  facing you when you placed it) is the output and every other face is an input.
- GUI: the top slot drains a Battery (or any FE item) into the cell; the bottom slot charges one from
  the cell, at up to the item's rate. The screen shows live input and output rates.
- Redstone control pauses pushing and charging.

### Heat Cells

A full-block heat (HU) store, built like the Energy Cell in orange. Its window segments, glowing
core and light level rise with its temperature (20°C empty, 1,100°C full). Heat always leaks away,
a share of what it holds every second, so an idle cell cools back towards 20°C; better tiers are
better insulated.

| | Wrought | Tempered | Hardened | Arcforged |
|---|---|---|---|---|
| Capacity (HU) | 50,000 | 200,000 | 800,000 | 3,200,000 |
| I/O (HU/t) | 50 | 200 | 800 | 3,200 |
| Leak | 10% / min | 4% / min | 1.5% / min | 0.5% / min |
| Idle half-life | ~7 min | ~17 min | ~46 min | ~2.3 h |

- Faces work like the Energy Cell's: the front outputs, every other face is an input. Heat only
  flows from hotter to colder, so a Geothermal Plant (600°C) fills a cell to about half; a Firebox
  fills it completely.
- Output faces push heat into colder neighbours every tick; thermodynamic conduits can also pull
  from them. Redstone control pauses pushing, but not leaking.
- Breaking a cell keeps its heat on the item (it doesn't leak while it's an item).
- GUI: Thermal Capsule slots (the top one empties a capsule into the cell, the bottom one fills one, only
  ever from hotter to colder), stored heat, temperature, live in/out rates, the current leak, and
  insulation pips for the tier.
- Breaking the cell keeps its energy on the item, which lights up to show its charge. A comparator
  reads how full it is.

### Creative storage

Creative-only versions of the Arcforged Fluid Tank, Pressurized Cylinder, Energy Cell and Vault, trimmed in pink. They
have no recipe, and broken they drop nothing (the Wrench still picks them up, keeping what they're set to).

- **Creative Fluid Tank, Pressurized Cylinder and Vault:** the first liquid, gas or stackable item put in (any amount, by
  hand, bucket, slot or conduit) sets it for good. Taking from it never runs it down, and more of the same is accepted and
  destroyed, so it is both an endless source and a sink. Anything else is refused. The tank never spills when broken.
- **Creative Energy Cell:** always full. It gives any FE it's asked for, charges items in its slot, and destroys any FE
  put in.
- Their faces, auto-eject and redstone control work like the Arcforged blocks', with no limit on how fast they move
  things. Their GUIs read Infinite.
- **Clearing:** sneak-use one with an empty hand, or press Clear in its GUI's Creative tab, to empty it ready for
  something else.

### Portable storage

Carry FE, liquids, gases and heat. Each is filled and emptied in the item slots of its storage block
(top slot: emptied into the block; bottom slot: filled from it), shows a fill bar, and keeps its contents
when upgraded to the next tier. Automation can put them in through input faces and take full ones out
through output faces.

| | Wrought | Tempered | Hardened | Arcforged | Rate per tick | Filled at |
|---|---|---|---|---|---|---|
| Battery (FE) | 250,000 | 1,000,000 | 4,000,000 | 16,000,000 | 1k / 4k / 16k / 64k | Energy Cell |
| Canister (mB, liquids) | 16,000 | 64,000 | 256,000 | 1,024,000 | 1k / 4k / 16k / 64k | Fluid Tank |
| Gas Cartridge (mB, gases) | 32,000 | 128,000 | 512,000 | 2,048,000 | 2k / 8k / 32k / 128k | Pressurized Cylinder |
| Thermal Capsule (HU) | 50,000 | 200,000 | 800,000 | 3,200,000 | 50 / 200 / 800 / 3,200 | Heat Cell |

A Canister also works like a bucket: use it on a source block to pick up a bucket of it, or anywhere else to place a
bucket of what it holds (sneak to place even when looking at water). On a tank or a fluid machine it pours in what it
holds, or fills from it, up to its rate a click (sneak-click a machine that opens its GUI).

Thermal Capsules get as hot as the Heat Cell of their tier (1,100 / 1,100 / 1,300 / 1,400°C), only give
heat to something colder, and leak like that Heat Cell while carried.

### Wrench

Shift + mouse wheel with the wrench in hand changes its mode (shown in the action bar, on its tooltip and
by the colour of its grip). Where a mode does nothing with a block, the click goes through to it.

- **Configure**: use on a conduit side facing a machine to cycle Auto, Input, Output, Disabled (sneak to
  cycle backwards); on a joint between two conduits it disconnects or reconnects them. Use on a
  multiblock to check its structure (sneaking does nothing).
- **Rotate**: use on a machine to turn it clockwise, sneak-use to turn it back. On a formed turbine (Steam Turbine
  Array, Nuclear Steam Turbine, Helium Gas Turbine, Gas Turbine Array) or Heat Recovery Steam Generator it swaps the
  ends, the generator (or intake) going to the other end (sneak-use: moves the front to the other long side). A formed
  cube array (the Arcforge Furnace Array, the Chemical Reactor Array and the other cubes) turns a quarter round
  (sneak-use: the other way). Ports go with the parts they were on, and the choice stays when the structure forms again.
- **Port**: use on a multiblock's block or a machine's face to see its port or side mode, sneak-use to
  cycle it. Conduits work as in Configure.
- **Dismantle**: sneak-use to pick up a machine (its fluid, energy, settings and upgrades kept; the other items
  in its slots drop beside it), a conduit, or a block of a multiblock.

### Multiblock ports

Multiblocks do IO only through their **ports**: blocks on the outside of the structure set to a mode,
marked with a plate (a blue ring takes in, an orange one gives out, red is energy, hot orange is heat, grey is exhaust).
Each outer face of a block is its own port, so a corner can take things in on one side and give them out on another. Ports stay where they were set, even if their block is broken and put back. On the cube arrays, the Solar Thermal Array, the
Distillation Array and the Pumpjack, whose formed model isn't a cube, a port is a steel nozzle from the model out to
the block face. Set them with
the wrench in Port mode; each structure cycles only through its own modes. A new structure gets a few in
the middle of its sides (as listed with each machine), and ports come back when the structure breaks
and forms again. Worlds from before ports get ports where their side configuration had faces.

## Machine settings

Tabs on the sides of each machine's screen: readouts (Energy, Heat, Pressure) on the left, settings on the
right. One tab can be open on each side.

- **Energy** / **Heat**: stored FE or HU and the current rate (the Geothermal Plant also shows the
  lava and magma touching it).
- **Redstone**: ignore redstone, run only with a signal, or run only without one (the Gas Turbine Array
  also has **Throttle**: the signal strength sets how hard it runs).
- **Sides**: choose what each face does, including the front. Left-click to cycle, right-click to
  cycle back, shift-click to clear one face, or use the clear button to reset every face to none.
  - Combustion Plant: none, input, energy. Top is input, back is energy.
  - Firebox and Geothermal Plant: none, input, heat. Top is input, back is heat.
  - Thermoelectric Plant: none, heat, energy. Top and bottom are heat, back is energy.
  - Arc Crusher and Metal Press: none, input, output, energy. Top is input, bottom is output, back is
    energy.
  - Tanks and cells: none, input or output.
- **Ports** (multiblocks, in place of Sides): the structure's ports, with where each one is, and the
  auto-eject toggle. Set ports with the wrench in Port mode.
- **Upgrades**: one slot per supported type, with a faded placeholder icon showing what belongs there. Each accepts
  only its designated type, up to 8 (see Upgrades below). Machines with no supported types have no Upgrades tab.
- **Security**: the machine's owner and mode (see Security below). The owner can override their default
  here.

**Settings Card.** Sneak-use it on a machine, conduit, Vault or multiblock to copy its setup, then use it on
another of the same kind (and, for multiblocks, the same size) to paste it: sides or ports, redstone mode,
auto-eject and the machine's own options (vents, quarry area and filter, boiler pressure, the Assembler's
pattern and so on). Ports are kept relative to the structure, so they fit however the other one is turned.
Conduit filter settings paste only onto sides that already have a filter. It never moves items, fluids or
upgrades. Sneak-use it in the air to clear it.

### Security

Every machine, storage block and multiblock remembers who placed it. At a **Security Terminal** each player
sets their default mode and the players they trust:

- **Public**: anyone can use it.
- **Trusted**: you and the players you trust.
- **Private**: only you.

The Security tab overrides the mode for one machine. Others can't open, break, wrench, fill by hand or paste
settings onto a machine they can't access, or extend a multiblock that isn't theirs. Automation (conduits,
hoppers, other mods' pipes) always works, and the Block Breaker and Block Placer act as their owner. Ops
bypass it; Jade shows the owner. Blocks placed before security was added have no owner and stay public.

## Configuration

All balance values (heat and FE rates, buffer sizes, temperatures, burn speeds, efficiency, output rates)
can be changed in `config/arcforge-common.toml`, or in game from the Mods screen. They're grouped into eight
categories, most with subcategories and a page per machine:

| Category | Inside |
|---|---|
| **Heat & Power** (`power`) | Heat, Burners, Generators, Battery Array, Steam |
| **Machines** (`machines`) | Processing, Chemistry, Automation |
| **Multiblocks** (`multiblocks`) | one page per array |
| **Farming** (`farming`) | Soil & Crops, Crop Processing, Farm Chemistry, Automated Farms |
| **Logistics** (`logistics`) | Meters, Chargepad, Reservoir, Liquid Experience, Quantum Tunnel, Redstone Link, Chunk Loader |
| **World Generation** (`world`) | Ores, Halite Beds |
| **Equipment** (`equipment`) | Tools, Foundry Suit |
| **Security** (`security`) | |

**Reset All**, at the bottom of the first page, puts every value back to its default.

On a server, admins (permission level 3) can read, set and reset the server's `arcforge-common.toml` with a command,
in game or from the console, without editing the file:

- `/arcforge config get` lists the top sections. Click one (or `/arcforge config get <section>`) to see its
  subsections and settings with their values, changed ones in gold; click a setting to fill in its set command.
- `/arcforge config get <setting>` shows its value, default, what it takes (a range, true or false, a list) and its
  description.
- `/arcforge config set <setting> <value>` sets it, for example `/arcforge config set logistics.chunkLoader.chunksPerPlayer
  128`. Numbers may use `_` or `,` (`1_000`); lists are comma separated (`c:is_desert, minecraft:is_savanna`).
- `/arcforge config reset all` lists the settings that differ from their defaults; nothing changes yet.
- `/arcforge config reset all confirm` resets every one of them.
- `/arcforge config reset <path>` resets one setting (`power.steam.steamBoilerArray.hotSaving`) or a whole section
  (`power.steam`) at once. Tab completes the paths.

The file is saved straight away and most values apply at once; a few (block sizes, world generation) apply only to
blocks placed or loaded, or chunks generated, afterwards.

Each player's own settings are in `config/arcforge-client.toml` (**Arcforge Client** on the same screen): for now
`notifications.arcQuarryFinished`, the toast an Arc Quarry's owner gets when it finishes (on by default).

## Changelog

What changed in each version, and what to redo when upgrading, is in [CHANGELOG.md](CHANGELOG.md).

## License

Arcforge is released under the [MIT License](LICENSE). Copyright (c) 2026 Zagdrath.
