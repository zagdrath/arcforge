# Arcforge Texture Style Guide

This is the house style for every Arcforge block, item and GUI texture. The reference is the
**Distillation Array**, which follows vanilla Minecraft and Mekanism: flat tones, 1 px bevels and
light from the top left.
New textures must follow this guide, and older textures were brought in line with it by the
texture-unification drop.

---

## 1. Core rules

1. **Light from the top left.**
   - Top and left edges get the highlight.
   - Bottom and right edges get the shadow.
   - Recesses invert this: the shadow goes on the top/left lip and the light on the bottom/right lip.
2. **Flat faces.**
   - Use one or two tones per face.
   - Never use gradients, pillow shading, radial glows on metal, or dithering or checkerboards.
   - **Exception: broad shading on big UV-unwrapped faces.** On the large faces of a formed multiblock model (about
     16 px or more each way), a two-tone split reads as a flat fill. Those faces use *broad shading* instead: eight
     flat steel tones (`#5C626A` `#555B63` `#4F555D` `#494E56` `#43484F` `#3E4349` `#393D43` `#34383D`) in wide
     diagonal bands, lightest at the top left and darkest at the bottom right (tone index from
     0.55·x/w + 0.45·y/h). Each band is several px wide, with hard steps and no dithering. The face's bevel,
     rivets, straps and louvres sit on top unchanged. This is not pillow shading, which darkens every edge towards
     a lit middle. First used on the Industrial Water Intake. On a model whose faces are sized by its structure (the
     Steam Turbine Array) the bands are tone polygons laid over each big face, its corners and bevels from a panel round
     them; long round facets step along their length instead (see "Steam Turbine Array model").
   - **Large models no longer use it:** formed multiblock models and other large renderer models follow "Large model
     texturing (IE / Mekanism / Create style)" in section 5, which replaces this exception and the single light from
     the top left for them. The Pumpjack is the first; the models still on broad shading are listed there.
3. **No noise.**
   - Texture comes from *shapes*: straps, rivets, seams, slats and panels.
   - Never use random pixels or speckle.
   - Every isolated pixel must be intentional, for example a rivet, a glint or a pore.
   - Large models (section 5, "Large model texturing") may carry a controlled material grain in their plate
     modules: a few neighbouring steel tones in a deliberate brushed or mottled pattern that repeats with the tile.
     That isn't speckle; random isolated pixels are still out.
4. **Tight palettes.**
   - About 8 greys for casing.
   - 3–5 tones per accent colour.
   - A 16 px machine face should come in around 8–15 colours in total.
5. **1 px bevels.**
   - A bevel is 1 px lit plus 1 px mid on the top/left, and 1 px dark plus 1 px deepest on the
     bottom/right.
6. **Dark machine steel.**
   - Machines sit on the dark ramp below, with a grey median of about 66–68 luminance.
   - Do not drift lighter; the lighter greys used earlier were rejected.
7. **Keep what already works.**
   - Accent and I/O colours, tier colours and animation frame counts stay as they are.
   - UV layouts and texture sizes do not change unless the model changes.

---

## 2. Machine steel ramp (casing palette)

| Role | Hex |
|---|---|
| Deepest (outline, bottom/right outer bevel, recess shadow, slat shadow) | `#16181B` |
| Dark (bottom/right inner bevel, rivet shadow, recess floor) | `#2B2F34` |
| Shade (bevel corner where lit meets dark) | `#383C42` |
| Face, shade half (x ≥ 10 on a 16 px face) | `#40454C` |
| Face, lit half (x < 10) | `#474C53` |
| Mid (top/left inner bevel, strap lit row, slats) | `#575D65` |
| Lit (top/left outer bevel, recess lower lip, edge beams) | `#727982` |
| Rivet / spec highlight | `#959DA6` |

Block textures never use near-blacks or greys off this ramp (`#0C0D0F`, the item outline, is for items
only).

### Turbine enamel (painted large models)

A pale sage-grey enamel, like real turbine-hall paint, for the painted parts of the Nuclear Steam Turbine (its casings,
hoods, reheaters, crossovers and generator). Six tones from a mid sage-grey to a near-white sage; the two darker steps
under them are only for its plate seams and worn scuffs. Machine steel stays the deck, pedestals, railings and pipe
flanges round it.

| Role | Hex |
|---|---|
| Scuff core, seam shadow (never a face) | `#444C46`, `#5A635B` |
| Tone 0: mid sage-grey (plate seam) | `#727C73` |
| Tone 1 (plate's dark bottom/right edge, a ramp's edges) | `#858F86` |
| Tone 2 (a ramp's shade side) | `#98A299` |
| Tone 3: the enamel's field (grain 162–171 luminance, steps of 3) | `#ABB4AC` |
| Tone 4 (plate's lit top/left edge, a ramp's lit middle) | `#BEC6BE` |
| Tone 5: near-white sage (highlights only) | `#D1D8D0` |

---

## 3. Building blocks

### Single-block machine casing (16×16)

- **Face:** `#474C53` for x < 10 and `#40454C` for x ≥ 10. The split gives a soft cylindrical read.
- **Top-left bevel:** row and column 0 are `#727982`; row and column 1 are `#575D65`.
- **Bottom-right bevel:** row and column 15 are `#16181B`; row and column 14 are `#2B2F34`.
- **Bevel corners:** (0,15), (15,0), (1,14) and (14,1) are `#383C42`.
- **Rivets:** `#959DA6` at (2,2), (13,2), (2,13) and (13,13). Each has a `#2B2F34` shadow 1 px
  diagonally *inward*.
- **Centre art:** goes in the middle and is framed by a recess.
- **Grain (every machine on this casing):** the 42 machines with a `<name>_front` face are drawn flat as above, then
  grained by `tools/single_block_grain_gen.py --all`, which always reads the flat originals in
  `tools/single_block_sources/<machine>/`. The design is kept pixel for pixel, but the lit / shade split goes (the shade
  half `#40454C` is read as the field `#474C53`) and every steel pixel takes the large-model brushed grain at its own
  luminance: the field a full step, the bevel, lips and port frames a softer one. Coloured pixels (port chips and
  frames, windows, fluids, fire, status lights) are stepped as a coloured tone (`firebox_array_texture_gen.tone` at
  strength 2, so it shows on parts this small); port holes, rivet highlights and the dark edges at 1.2. Without `--all`
  only the steel is grained. Each face has its own grain window; an `_on` face and every animation frame share the idle
  face's, so the steel doesn't change or crawl when the machine runs. A new machine on this casing: draw it flat, save
  the flat faces in `tools/single_block_sources/<machine>/` and run the generator on it.

### Recess (windows, vents, sight glasses, ports)

- **Top and left lip:** `#16181B`.
- **Bottom and right lip:** `#727982`.
- **Lip corners:** the top-right and bottom-left corners are `#383C42`.
- **Floor:** `#2B2F34`, or content.

### Vent / grille

- Inside a recess, draw slats of `#575D65` with a `#16181B` shadow row directly below each slat.
- Use three slats in a 10 px recess.

### Riveted strap (3 px, tiles horizontally)

| Row | Colour |
|---|---|
| 1 | `#575D65` (lit) |
| 2 | Pattern repeating every 4 px: `#959DA6` rivet at x%4 = 1, `#2B2F34` shadow at x%4 = 2, `#383C42` elsewhere |
| 3 | `#16181B` |

### Wall plate (multiblocks)

- Use the same split face as the machine casing (`#474C53` / `#40454C` at x = 10).
- Add one strap per block on rows 13–15.

### Large plates (48 px array views)

- Snap the plate's tone to the ramp.
- Use the one-step-darker tone on the right ~38% of the plate.
- Give it a 1 px bevel and rivets along the edges.
- Never use pillow shading.

### Connected textures (CTM)

- **Outer edges only:** rims are drawn only on the outer edges of the structure; inner seams stay
  flat.
- **Carbonizer-style mask bits:** 1 = top, 2 = right, 4 = bottom, 8 = left.
  - `top_0` is a fully interior tile.
  - `top_15` is a lone block.
- **Rim colours:**
  - A top or left rim is `#727982`, then `#575D65`.
  - A bottom or right rim is `#16181B` (outer), then `#2B2F34`.
- **Rivets:** a rivet (with its shadow) sits where two outer rims meet.
- **Edge beams:** the Distillation edge beam is a lit row, a mid row, then a 1 px soft shadow
  (alpha about 70).
- **Unformed casings:** these show the beam on all four sides, so they read as single blocks.

---

## 4. Accent colours (unchanged across the mod)

| Use | Tones (light → dark) |
|---|---|
| FE port / power (red) | `#FF8577`, `#E5483C`, `#8E231C` |
| Fluid/heat output (orange) | `#F5B574`, `#E8913A`, `#C8782A`, `#9E5A1C` |
| Heat (hot orange): heat ports, flames, hot thermal conduit cores | `#FFB02E`, `#F26A16`, `#C73A0E`, `#7A1B0A` |
| Input (blue) | `#7FB3F0`, `#4A8FE0`, `#3A76C0`, `#22497E` |
| Status LED / arc (cyan) | `#B8F2EA`, `#5FD4C4`, `#2F6E68` |
| Link (purple, from the Iolite ramp): the Wired Machine Link port, the Link Conduit core, Wired Machine Link accents | `#636CD0`, `#4A3CB4`, `#3C298A`, `#2E1660` (glow highlight `#7C9CEC`, unlit glass `#1E0E3E`) |
| Hazard stripe | `#E0B020` / `#1A1A1A` |
| Furnace brick (firebox and furnace interiors) | `#553F34`, `#3A2C23`, `#2B211B` |

**Tier colours.** Each tier palette runs outline, end face, front, bevel, top, rim highlight.

| Tier | Palette |
|---|---|
| Wrought (gold) | `#3A2A0C #8A661E #AE8430 #C99C44 #E0BA60 #F6DE98` |
| Tempered (copper) | `#3C1C0C #8A4822 #AE6632 #C98244 #E0A062 #F6C898` |
| Hardened (purple) | `#1E0E36 #52307E #7042A4 #8A55C2 #A476DA #CEAAF2` |
| Arcforged (cyan) | `#0A2A38 #1E6A88 #2E96B6 #40B6D8 #6AD2EE #B4F2FF` |
| Creative (pink; creative-only blocks) | `#3A0A2E #882068 #B42E8C #D442AA #EC70C8 #FFB8EC` |

The creative storage blocks are their Arcforged textures with every cyan tier pixel moved to the same step of the
Creative ramp (`tools/creative_storage_gen.py`).

---

## 5. Family-specific rules

### Items

- **Outline:** vanilla-style dark outline `#0C0D0F`.
- **Tones:** 4–6 flat tones per item.
- **Shape:** straight, clean edges. No pointy tips, jagged steps, tails or stray pixels.
- **Tier alloys:** use Cody's reference chunk shape exactly: the `CHUNK` light map, 12×12 placed at
  (2,2), coloured through a 9-tone ramp built from the tier palette.
- **Portables** (Battery, Canister, Gas Cartridge, Thermal Capsule):
  - 5-tone steel in vertical column bands.
  - Adjacent columns differ by at most one step.
  - The tier colour appears as a flat band.
- **Upgrade cards and tool modules:** a flat card body, `#474C53` left of x = 10 and `#40454C` right of
  it, with a 1 px bevel, the accent strip and one glyph. No grain in the body.
- **Porous or fibrous materials** (coke, slag, wools):
  - Use 4 flat tone clusters.
  - Show porosity with a few deliberate 2 px pits: a dark pit with a lit lower lip.
- **Ingots:** a flat top face, one glint, a darker front face and a darkest end face, with no
  stripes.

### Cylinders / round parts

- Use vertical column bands with the highlight just left of centre.
- Profile for columns 0–15: `0 1 1 2 3 4 5 4 3 3 2 2 1 1 0 0`.
- Pressurized Cylinder steel: `#3E444B #4E545C #646A72 #7E848C #9AA0A8 #B4BAC0 #D6DADE`.
  Its tier band (body rows 5 and 6) takes the body's ramp across it in the tier's colour (darker to the edges, the
  highlight toward white, the top row a step lighter), drawn by `tools/CylinderBandGen.java`.
- Round caps are flat concentric rings, lit on the top-left half and one step darker on the
  bottom-right half.

### Cells (Energy/Heat)

- Flat bevelled rim.
- The core window keeps its level art (levels 0–4): flat bars of 3 tones from the FE or Heat row where it's
  charged, and the same bars in dim tones where it isn't (FE: `#8E231C` / `#5A1712` bars, `#3A100C` gaps;
  Heat: the cold `#7A1B0A` / `#3C1C0C`). The window's left lip stays `#16181B` at every level.
- Frame rails are flat: a lit row `#727982` and a shade row `#383C42`, with tier accents at the
  ends and middle.

### Fluids

- Fluids follow vanilla's fluid language, not the flat machine style: soft, irregular swells in many close tones and a
  seamless looping animation, like vanilla water and lava. See "Fluid textures" at the end for how they're made; it
  replaces the older notes below that describe a fluid as another fluid's frames re-toned (the colours they give are
  still each fluid's colours).
- Animation strips are 32 frames, interpolated.

### GUIs

- Dark panels: `#313131` face with a `#505050` highlight and a `#1A1A1A` shadow bevel. Use vanilla-style slots and dark machine screens.
- Keep text on screens short so it never overlaps.

### Glass (see-through multiblock windows)

- Glass is clear like vanilla glass: the pane is fully transparent (alpha 0) with two opaque 1 px
  diagonal glint streaks (`#DCE8EE`, `#A9BCC6`), so it stays cutout-safe.
- Whatever is behind the glass (fluids, vapour, rotors) is drawn by a renderer, not painted into the
  texture.
- In a 3D model the glass follows the part it's set in: on a round casing, one pane per facet, just inside the
  casing's outer surface (never a flat pane across several facets), with nothing (a shaft, a blade tip, a bolt, a pipe)
  passing through it. Check every part against the windows.

### Tiered blocks grain
The tiered storage blocks (Crate, Vault, Energy Cell, Heat Cell, Lithium Cell, Fluid Tank, Pressurized Cylinder, Power
Regulator; every tier and state) take the single-block machines' large model grain (`tools/tiered_block_grain_gen.py`,
originals in `tools/tiered_block_sources/<family>/`): every pixel stepped by the brushed grain at its own luminance, the
tier colours, bars, lamps and gauges as coloured tones, and the face's lit / shade split dropped on the flat casing
faces. The Energy and Heat Cells' frame sheets and the Fluid Tank's frame keep `#40454C` as their base tone (it's the
material there, not a shade half). A block's states share one grain window (a trailing `_0`…`_4` or `_on` is dropped from
the key), so the steel doesn't change as it charges, heats or forms. Left as they were: the Fluid Tank's glass and the
Vault's locked / void tags.

The conduits take it too (`tools/conduit_grain_gen.py`, originals in `tools/conduit_sources/`): every type and tier, off
and on, plain and `_dyed`, the dye cores, the port rings, the filter attachments, the facade's blank face, the Link
Conduit and the Heat Pipe, with no split remapped (a conduit sheet's `#40454C` is its steel). A conduit's states share a
window (the key drops `_off`, `_on` and `_dyed`). See-through pixels (the fluid, gas and item conduits' glass) keep their
tones, as everywhere this grain is used; left as they are: the thermal glow layers, the filter pip and the dyed glass.
Each square frame of a tall texture (the 32 px Heat Pipe, animation strips) takes its own rows of the grain.

### Distillation column band grammar

The unformed Distillation Array blocks keep this grammar; formed, the column is the refinery tower model (see
"Refinery tower model" below), so the old formed faces (`plate`, the `roof_*` corners, `tray_glass`, the formed
controller) are gone. Every face shares the same row layout, so lines run unbroken all the way round:

| Rows | Content |
|---|---|
| 0–9 | Content: glass, a screen or plain face |
| 10–12 | Tray sill: `#727982` on row 10, then face |
| 13–15 | The riveted strap |

The controller is a screen pane inside that band, not a boxed bezel.

### Interior skins

- Inside skins (`ctm/shell_liner`) are one step darker than the outside, with one riveted rib per block.
- Window openings get a 1/16 reveal (`ctm/shell_jamb`).
- Never put an interior plane in the same plane as an outer face.

### Ports: one design, two sizes

- **Layers, outside in:**
  - a steel collar with a 1 px bevel;
  - a 1 px coloured ring:
    - blue = in;
    - orange = out;
    - red = FE;
    - hot orange = heat (the Heat row);
    - purple = the Wired Machine Link (the Link row);
  - a dark bore;
  - a resource-colour chip.
  Everything outside the collar is transparent.
- **Multiblocks: 10×10 (`block/port/<mode>`).**
  - Collar at x3..12, bore 6×6 (x5..10), chip 4×4.
  - Drawn by PortOverlays on the faces set with the Wrench.
  - New structures start with **no ports**, except the Steam Turbine Array, which gets steam, energy and Exhaust ports
    on its model's fitted spots.
  - Nozzles use the same 10 px collar.
- **Single-block machines: 8×8, perfectly centred at x/y 4..11.**
  - This is the 10×10 plate with its chip shrunk to 2×2: rows and columns 0,1,2,3,6,7,8,9 of the 10×10.
  - The collar is the size of a conduit's output flange, and the 4×4 bore is the conduit input nub.
  - It's painted into the face textures at every face that the default side configuration
    (`new SideConfig(top, bottom, left, right, back, front)`) gives a mode.
  - For a north-facing block, LEFT is east.
  - Plain port faces (backs, bottoms, port tops) are clean casing with the four rivets and the plate.
  - Hopper and intake tops keep their art behind the port. Only the collar and ring are painted, and
    the hopper shows through the 4×4 bore.
  - When left and right have different defaults, the machine has separate `_left` / `_right` textures.
    It also gets its own top and bottom textures when those differ from the sides.
  - Faces set to NONE show no port marks.
- **3D machine models:** the 8×8 plate is centred on the face. When the body is inset, the port sits
  on an 8×8 socket that reaches the block edge, so a conduit meets it flush (Electric Pump back).
- **Storage blocks** (tanks, cylinders, crates, vaults, cells) get no port overlays.
- **Wired Machine Link port (`block/port/machine_link`):** the 10×10 plate (the Energy plate's layout) with the Link row:
  ring `#636CD0` lit / `#2E1660` dark, chip `#4A3CB4` round a `#2E1660` centre, and one `#7C9CEC` Iolite glint on the
  chip's lit corner. It is never set with the Wrench: it marks the face a Link Conduit is attached to. The cable carries it
  as the plate at its plugged end (raised 1.5 px off the machine's face, so it covers the port under it), and a Wired
  Machine Link shows it on its own cable face. Ports-tab / Sides-tab icon `face_machine_link`: the Link row as a face
  tile (`#636CD0` lit, `#2E1660` dark, `#4A3CB4` fill) with a `#1E0E3E` padlock (it's locked), its keyhole `#7C9CEC`.

### Conduits

- **UV layout:**
  - straight side (0,0,16,6): row 0 lit edge, rows 1–4 contents, row 5 dark edge;
  - the top and bottom faces use the same strip mirrored across the conduit, so the lit edge is on the north or west
    side. South and west arms use the `_s` models and up arms the `_u` models, which undo their 180° turn;
  - cap (0,6,6,12);
  - arm sides (6,6,14,12).
- **Tier colour:** the end flanges and the cap ring are flat tier tones:
  - dark = end face (tone 2);
  - mid = bevel (tone 4);
  - light = rim highlight (tone 6).
- **Steel:** body `#40454C`, hoops and clamps `#575D65` / `#727982` / `#959DA6`, all from the ramp.
- **Contents by type:**
  - **Energy (solid):** the running core is `#FF8577` / `#E5483C`; the idle core is `#8E231C` in both
    rows.
  - **Item and fluid (translucent):** glass with a `#DCE8EE` sheen row (alpha ~110–120), a `#DCE8EE`
    body (alpha ~40) and an `#A9BCC6` lower row (alpha ~60–70).
  - **Pressurized / gas (translucent):** the same glass, with opaque steel hoops every 4 px. The gas
    is drawn inside by ConduitRenderer across the whole bore, tinted to the gas, and its opacity
    follows how full the conduit is. There's no glow layer.
  - **Thermal (cutout):** a tempered-copper jacket (`#E0A062 #C98244 #AE6632 #8A4822`). Its core is
    `#7A1B0A` / `#3C1C0C` when cold, and the Heat row when hot.
- **Connectors:**
  - The output flange (8×8) is a steel lip round the orange ring with a `#16181B` centre.
  - The input nub (4×4) is blue ring tones with a `#16181B` pip.
- **Filter attachments:** allow is status cyan, deny is FE red, unset is steel.

### Tool modes

- A mode is shown by recolouring the item's grip with three tones:
  - Configure: cyan;
  - Rotate: green;
  - Port: orange;
  - Dismantle: red.
- The head stays unchanged.

### Natural blocks (asphalt, stone-like)

- 3 close dark tones in flat blotches 2–4 px across, plus a few 1–2 px lighter chips.
- No single-pixel noise, and the texture tiles seamlessly.

### 3D models (formed multiblocks, renderer models)

- **UV-unwrap every model** like Mekanism and Blockbench: one texture sheet per model, with every element
  face pointing at its own painted rectangle at 1 texel per px.
- **Never tile a 16 px block texture across model faces.** The seams, straps and bands then land at random
  on each part and read as stripes and noise. (Large models tile *plate modules* instead: tiles drawn as whole plates,
  laid on the block grid. See "Large model texturing" below.)
- **Paint each face flat, sized to that face:**
  - a 1 px lit top/left edge and a dark bottom/right edge;
  - rivets only on faces 9 px or larger;
  - tiny faces (1–2 px) get one or two flat tones.
- **Let geometry carry the detail:** legs, girders, recessed cores, stepped footings, collars. The
  game's face shading does the rest. Don't make a base one plain box.
- **Solar and mirror facets:** a solar panel face is deep blue cells (`#3E6A92`). Each cell has:
  - a lit top/left edge (`#6F9CC2`);
  - a shaded bottom/right edge (`#2F5478`);
  - dark grid lines (`#1C2E44`) on a fixed pitch, so the lines stay straight across neighbouring
    facets;
  - at most one glint per facet.

  Curvature comes from the facets' angles, never from painted gradients. Facet joints are sealed (they
  overlap under the neighbour) and draw no edge faces.
- **Parts tinted in code** (for example glowing receivers) use neutral greys so the tint multiplies
  cleanly.
- **Models whose size follows their structure** (the Steam Turbine Array) can't have a fixed unwrap. Their sheet holds
  panels cut into columns and rows: fixed ones (bevels, rivet corners, seam bands) are drawn at 1 texel per px on every
  face, and only bands of one tone stretch, sharing the rest of the face by weight (so a split face keeps its lit / shade
  split at about 10/16). Faces too small for a panel use its plain form, then a flat tone; riveted panels need 9 px.
  Round parts are banded like the 16 px cylinders: each facet gets one band tone (or a banded plate strip) for how it
  faces the light from the top left, stepping round the part, never blended; the game's face shading adds to it. Caps
  are flat concentric rings. A repeating surface (a grating, a strap, a louvre) is a small tile laid at 1:1.

### Large model texturing (IE / Mekanism / Create style)

For formed multiblock models and other large renderer models, after Immersive Engineering's multiblocks
(`multiblock_base`, `diesel_generator`, `crusher`, `excavator`), Mekanism's models (`digital_miner`,
`chemical_crystallizer`, the turbine casing) and Create's blocks (`andesite_casing`, `fluid_tank`,
`mechanical_press_side`, `flywheel`). It replaces rule 2's broad-shading exception and rule 1's single light for these
models; rule 3 allows their material grain. `tools/LargeModelTextureGen.java` paints what the plating samples (the grain
fields, edge strips and rivet heads) and the small parts' tiles into rows 96–233 of each large model's sheet (128×256,
the same layout on all of them); ModelMesh `modules` and `plating` lay them.

1. **No global light.** The texture never paints a light direction across a whole face or part: no broad diagonal
   shading. The game's own face shading lights the model. Every plate shades itself: a 1 px lighter top and left
   edge, a 1 px darker bottom and right edge, on that plate only, and a 1 px darkest seam between neighbouring plates.
   Recessed panels invert it (shadow on the top/left lip, light on the bottom/right).
2. **Never stretch; continuous plates, never a block grid.** Every face is drawn at exactly 16 texels per block; no
   panel, band or tone is ever stretched to fill a face. A large face is painted as **one continuous surface of a few
   big plates sized to the part**: as few as keep each within 4 blocks (64 px), or the whole face when it's smaller.
   Each plate has its own 1 px lit top and left edge and dark bottom and right edge; the darkest seam runs only where
   two of its plates meet: at the ends of a part, at flanges, at the tower's tray seams, at the pumpjack's structural
   joints. **Never a seam on every block line**, and no block-sized tile repeated across a big face. Rivets run in rows
   along the plate edges, square 2×2 heads, one in each corner and the rest spaced evenly between them about 4 px apart
   (so the side rows meet the top and bottom rows at the same heads), on riveted plates 9 px or more each way. A deck plate has a recessed
   panel inset 3 px with its lips inverted. A curved part's side (a horse head, a counterweight) is one plated surface
   across all its facets; a curved shell (the tower) is plated unrolled, its plates carrying on from facet to facet, as
   tall as each tray section; a domed head, being one pressed piece, is bare grain with no plate edges.
   Block-sized **tiles are only for small parts**, and even they carry no frame or seam on every block line: the
   seamless grating, the girder flange (a row of rivets every 4 px, laid along a face's longer side), the motor's
   ribbed plate, the hazard edge and a burner's fire (8×6, full-bright).
3. **Material grain.** Steel isn't a flat fill. Each plate's field has a low-contrast grain of 3–4 neighbouring tones
   from the machine steel ramp (luminance steps of 2–6) in a brushed pattern: about 60–75% of neighbouring pixels differ
   by a small step. The grain **doesn't repeat across a face**: the sheet holds one large non-repeating grain field per
   steel (116×64 machine, 116×32 generator), and each plate shows its own window of it at 1:1, picked by a seed from
   where the face is, so it's the same every frame and every load. Plate edges come from grained edge strips the same
   way. No harsh speckle, no isolated bright or dark pixel except rivets, glints and holes, and no checkerboards. Keep
   the dark machine steel (field median luminance 66–69; the generator steel sits lighter, at about 85).
4. **Round and curved parts** (rods, legs, the polished rod, bearings, half-round tops, curved faces, curved edges)
   carry a soft stepped ramp across their width: 5–7 close tones in 1–2 px steps, lightest just off centre, darkest at
   the edges, like Create's tanks and shafts and IE's cylinders. The ramp runs across the part, never along it, with
   no dithering. The faceted geometry stays; the ramp is painted per facet strip at 1:1. A facet 3 px or more round
   carries the whole ramp across itself. Narrower facets share one ramp that carries on round the part, repeating so
   it is never wider than 14 px. A band wider round than it is long (a flange, a ring) carries its ramp across its
   length instead, the same all the way round. A tile on a curved edge (the hazard stripe) carries on round the arc.
   The polished rod has its own bright steel ramp.
5. **No flat faces.** No face larger than about 4×4 px is a single flat tone. Faces under that get one or two tones.
   A thin strip in a steel tone longer than that shows a slice of a plate at 1:1; a thin part in a colour of its own (a
   blade, a cooling rib, the FE band) may stay one tone, which has nothing to stretch. Panels with stretching cuts
   (FE_BAND) aren't used on large models: they drop to their flat colour.
6. **Block models on a large model** (the Well Head) can't share its sheet, and a block model's UVs span a whole
   texture, so only 16×16 textures keep 1 texel per px. Each visible face gets its own region painted to its exact size
   (a grain plate with its edges, or the ramp across a round part), packed into 16×16 sheets, and the model's UVs point
   at them: `tools/WellHeadModelGen.java` writes both together.
7. **Glass** on a large model is laid at 1:1 too: the GLASS tile's 1 px frame (lit top and left, dark bottom and
   right) runs round the pane's edge in runs of up to 10 px, its glints sit once in the top-left corner (on a pane 8 px
   or more each way), and the clear middle isn't drawn at all. A window meant to read as a pane over what's behind it
   (the Fission Reactor's) adds one flat light grey tint pane (the rivet tone, about 35% opaque, drawn translucent) a
   hair behind the frame and glints: smoky, still clearly see-through, never a gradient.
8. **Round caps and discs** (pipe ends, flywheel faces, a casing's end rings) are plated as one surface across their
   wedges, never wedge by wedge.

Converted: the **Pumpjack**, the **Oil Derrick**, the **refinery tower** (Distillation Array), the **Steam Turbine
Array**, the **Nuclear Steam Turbine** (built that way, in the turbine enamel), and the refinery units' models (the
**Cracking Unit**, the **Steam Cracker**, the **Diesel Generator** and the **Flare Stack**'s stack). Their renderers shade
each face as a block face turned its way is, so the models sit in the light like the blocks round them. The **Gas Turbine
Array** is one now too (built that way, in a sand enamel: see "Gas Turbine Array model"), and so is the **Arcforge
Furnace Array** (see "Arcforge Furnace Array model") and the **Electrolyzing Array** (see "Electrolyzing Array model"). The **Carbonizer** follows the plating and grain rules too, in block models (see "Carbonizer"), and so do the connected **Firebox Array**, **Battery Array** and **Steam Boiler Array** casing (see their entries). Still to bring into line: the **Industrial Water Intake**.

### Natural materials: ores, raw items, raw blocks, crystals (VANILLA texture language)

Cody wants these to look like Minecraft's own textures, not like our machine style. The flat, no-noise
rules above are for machines, casings and GUIs. Natural materials follow vanilla's technique instead
(learned from the vanilla textures, never traced or copied).

- **Ore blocks:** Cody's own ore textures, recoloured per ore and used as overlays on the real vanilla
  stone / deepslate.
  - The overlay is every pixel where his texture differs from the stone base: the mineral pixels plus his
    dark stone bevels.
  - Mineral pixels are recoloured by brightness onto the ore's ramp. Bevels are kept on stone and
    darkened for deepslate.
  - Sources: silverish → silver and arcite; cream → nickel and tungsten (wolframite); green → fluorite
    (alternate clusters purple and green) and spodumene (mint); iridescent → bismuth (rainbow ramp); cream → halite
    (pinkish rock salt).
  - Iolite (the End's ore): cream → iolite, on **End Stone**: its grey bevels go to End Stone shadow tones
    (`#9C9D68 #AAAC73 #B8BA7D #C6C888` for source greys 83/93/102/114), as the Nether Sulfur ore's go to netherrack's.
  - Use the same method for any future ore.
- **Raw items:** Cody's own raw item textures, recoloured per ore by brightness onto the ore's 7-tone ramp,
  keeping every pixel and his outline shading.
  - Sources: blue → silver and arcite; light → nickel and bismuth (rainbow ramp); dark → tungsten
    (wolframite); green → fluorite (purple, with the lower-right lobe green) and spodumene (mint).
  - Use the same method for any future raw item.
- **Raw blocks:** Cody's own raw-block textures, recoloured per ore by brightness onto the ore's 7-tone ramp,
  keeping every pixel, lump and crease of his art. Sources: bluegrey → silver, grey → nickel and tungsten, green → spodumene,
  green → fluorite, teal → bismuth (rainbow ramp) and arcite (dimmed cyan). Use the same method for any
  future raw block.
- **Crystals and crystal blocks:** Cody's own crystal item and crystal block textures, recoloured per ore by
  brightness onto the ore's 7-tone ramp. Fluorite is purple with a green crystal / green patches; arcite is
  cyan. Use the same method for any future crystal block.
  - **Iolite Crystal** has its own shape (Cody's pick, after reference art): one long faceted shard leaning to the top
    left out of a chunky, clustered base, with a shorter point to the right and a stub on the left. Flat facets in the
    Iolite tones: the facet facing the top left lit, a pale ridge up each point, the facet facing the bottom right
    shadowed, the darkest tone as the outline. Block of Iolite and Iolite Dust use the usual crystal block and dust.
- **Metal storage blocks:** Cody's own block textures, recoloured per metal, then SMOOTHED.
  - Smoothing: blur the interior brightness (3×3, or horizontal-only for the banded texture), then flatten
    it to 4 tones. The 2 px frame and the corner rivets are kept from the source.
  - Sources: banded → silver, riveted copper-tone → nickel, riveted dark → tungsten and bismuth
    (pink-silver).
- **Dusts (every dust in the mod):** Cody's greyscale dust texture, recoloured by brightness.
  - New dusts use their ore ramp.
  - Existing dusts (iron, copper, gold, carbon, ancient debris, nether quartz) use their current tones,
    so their colours stay the same.
  - **Softer shadow side** (`tools/dust_shading_gen.py`, every item on the dust heap): the darkest tone inside the
    heap moves 65% of the way to the dust's next tone up, and on the bottom and right outline 30%, so the heap's
    shading steps into its shadow instead of dropping to near-black there. Each dust keeps its own colours.
- **Palettes are brighter and more saturated than the machine steel.**
  - Silver `#5E6C7C → #FFFFFF`; nickel `#6E6236 → #FFF9DC`; tungsten metal `#2E3338 → #B4BBC2`.
  - Wolframite (ore/raw) `#16100C → #A09080`.
  - Fluorite purple `#4A2275 → #F0E0FF` with green `#1F6B3A → #DCFFE6`.
  - Bismuth rainbow (blue, magenta, gold, cyan) on the ore/raw; bismuth metal pink-silver
    `#6E5E70 → #FFF4FA`.
  - Arcite `#1B6E8C → #E8FCFF`.
  - Iolite: deep violet through indigo to a pale icy blue, `#2E1660 #4A3CB4 #7C9CEC #E2F2FF` (7 tones
    `#1E0E3E #2E1660 #3C298A #4A3CB4 #636CD0 #7C9CEC #E2F2FF`), so it reads as an End material and apart from
    Arcite's cyan and Fluorite's purple.
- **Ingots:** Cody's reference ingot shape (exact 16×16, 8 light levels, tonal outline) for every ingot,
  including steel.
- **Coal Coke:** his reference lump shape, in its light grey.
- **Treated wood:** Cody's own wood textures (planks, trapdoor, door top/bottom, log side/top, stripped
  log side/top), recoloured by brightness onto the treated ramp `#120C07 → #725033`.
  - Bark sits in the darker part of the ramp and stripped wood one step lighter.
  - Grey hinge and handle pixels map onto the hardware greys `#5A5F66 #6A6F76 #7E848B #9AA0A7`.
  - The door item is redrawn to match the door.
- **Arcforge Furnace bricks:** Cody's own brick texture, its 7 tones recoloured by rank onto the
  fire-brick ramp `#2B211B #33271F #3A2C23 #47352C #553F34 #644B3F #74584A` (the two darkest are the mortar). Port textures are the
  bricks with the port opening laid over them.
- **Steel tools and armour:** Cody's own tool/armour textures and his two worn-armour layers, recoloured by
  brightness onto the steel-ingot ramp `#3C3F45 → #C4C9CF` (outline `#16181B`), topping out below white
  so steel reads darker and bluer than iron. Wooden handles are kept exactly. New tools of the family
  (Hammer, Excavator) are drawn in his style on his handle.

---

## 6. Workflow checklist for any new texture

1. **Draw from geometry.** Use straight edges and explicit tone maps, not filters.
2. **Palette check.**
   - Greys come only from the ramp above; accents come from their tables.
   - Count the colours: aim for 8–15 on a machine face and 4–8 on an item.
3. **Speckle check.** No isolated pixel unless it is a rivet, glint or pore.
4. **Port check.** Every single-machine face with a default side mode shows the 8×8 port; faces
   set to NONE show none.
5. **Preview it.**
   - At 6–8× next to the Distillation Array and an existing machine.
   - As an iso render of the model, to check UVs and that edges join.
6. **Before/after.** When a texture is replaced, keep the same size and UV region, and keep the
   same frame count for animations so the `.mcmeta` still applies.

## Jetpack & arc tools
- Jetpack tanks: column-banded portable steel with the flat tier band (like Gas Cartridges); harness and grips in dark polymer #1C1F24 #2A2E35 #3A3F47 with plastic buckles #F0ECE4 #DCD6CA.
- Arc Drill / Arc Saw: machine-steel body with the tier band, tungsten bit/bar (#1C1F24…#6A717B), a cyan arc glint at the tip and a small cyan charge LED.
- Tool module cards: the upgrade card with its accent recoloured amber (#F5D060 #E0B020 #8A6A10), one glyph each; machine upgrades keep the cyan accent.
- Worn jetpack: 3D pack model (32x32 texture, same tank banding) plus a strap layer on the humanoid equipment layer.

## Settings, security, Foundry Suit, Fermenter, dyed conduits, Gas Turbine
- Card family accents: machine upgrades cyan, tool modules amber, Settings Card violet (#D6B8FF #A47CE8 #5E3E96).
- Security icons: gold padlock (#F5D060 #E0B020 #8A6A10) with steel shackle; people figures cyan (own) / grey (others).
- Foundry Suit: the steel armour recoloured by brightness onto the rock-wool ochre ramp #2A2014 #4A3A22 #6E5630 #8E7040 #AE8C52 #CCAA6A #E2C688 #F2DEAA; gold visor on the worn helmet.
- Ethanol: pale straw, semi-transparent (alpha ~190): #D8C688 → #FCF8E6.
- Dyed conduits: no bands. The dye colours the conduit's own texture. Each tier texture has a `<tier>_<kind>_dyed` copy with the dye region cut out, plus a tier-independent greyscale mask in `block/conduit/dye/`, drawn at tint index 1 by each piece's `_dyed` model.
  - Energy and Thermodynamic: the mask is the core stripe. Idle is flat #90 (thermal #90/#60). Lit is #FF on the top row and #C8 below. A hot thermal conduit brightens from 55% to 100% of the dye between 100 °C and 1,200 °C.
  - Item, Fluid and Pressurized: the mask is the glass pixels. Greys are #FF and #C8, and alpha is the glass's own +0x58, so the glass reads as tinted but stays see-through.
  - Generated by conduit_dye_gen.py (shipped with the drop that added them). Re-run it if a conduit texture changes.
- Gas Turbine Array (Hardened): machine steel with vertical cooling fins and a purple heat-blued band; compressor blades light steel, turbine blades Hardened purple; combustor glow blue-white core fading to orange.

## GUI icons, tabs and buttons
- Tab/button icons: 16x16, one flat fill per shape with a 1 px hue-matched dark outline (never #0C0D0F black), glyph about 12 px centred; torches are copied from the redstone sprites. Padlock #E8B830 / #5A4410 with steel shackle #B4BAC0 / #3A3F47; people #5FD4C4 / #1F4E48 (own) and #A0A0A0 / #3A3A3A (others).
- Tabs are 22x20 (selected 24x20), cut from the original sprites; left-side tabs are the mirror. Left = machine readouts (Energy, Heat, Pressure), right = settings (Redstone, Sides/Ports, Upgrades, Security).
- Collapsed tabs use the panel's own greys: #313131 face, #505050 highlight, #1A1A1A shadow, #000 outline. Hover is one step lighter (#3B3B3B / #5E5E5E / #1E1E1E).
- Open panels fit their content (`SideTab.fitWidth`). The width is the larger of the header (22 + title + 6) and the widest line + 12, so a left tab never leaves a blank strip on its far side. Button rows keep the same margin on both sides.
- Screen text keeps 2 px inside the recess's inner edge. A value that can run long (a fuel, fluid or block name, or a status) is `clipped()` with an ellipsis, and a tooltip gives it in full.
- Buttons: only the widget/button nine-slice family (normal/hover/pressed/disabled); selected = pressed + 1 px ACCENT (#5FD4C4) outline outside. No custom button sprites.

## Mekanism-style block models
- Single-block machines may use UV-unwrapped element models (64x64 sheet, 1 px bevels per face) instead of cubes; emissive screens are separate animated textures with light_emission 15. First: Security Terminal (desk console, monitor tilted 22.5°).
- Gas Turbine Array rotor (retired: the array is a large model now, see "Gas Turbine Array model"; its part models and textures are no longer drawn): the combustor is a 16-sided can (8 crossed bands at ±22.5°/45°, r 14 px) with flat #3A3F47 end discs. A bearing sits at each end of the shaft on the inside: a 16-sided housing (r 6.5) with a r 9 flange that carries 4 bolt heads.
- Fermenter: the UV-unwrapped vat on a 64×64 sheet with no loose protrusions. Its default ports are part of the model: the input socket on top, the output port under the plinth, and the energy socket on the back.
- Gas Turbine Array skin (retired with the rotor: formed, its casings now draw nothing, see "Gas Turbine Array model"): the steam turbine's banded plates at double height with a thin Hardened-purple line; 3x3 end caps (48x48) drawn by the BER kept the outer 3 px clear for frame beams.
- Any 3D machine with default ports follows "Ports": 8×8 plates at its default faces, on a socket to the block edge when the body is inset.

## Meters, Chargepad, Conduit Facade, oxy-fuel
- Meters (Energy / Heat / Fluid / Gas): the standard casing on every face.
  - Front: a steel bezel at x2..13, y3..10 framing a 10×6 `#16181B` LCD at x3..12, y4..9. The LCD is centred on
    the block (x 8). The renderer centres the value and unit on it by their ink width (the font's width − 1), in
    status cyan at full brightness.
  - Under the screen: a 3 px type strip (FE red, Heat, input blue, gas `#DDF3FD` / `#7FC8F0`), a 4 px flow
    arrow (→, pointing at the output side) and a 1×2 redstone LED at x12 (`#8E231C` off, `#FF8577` / `#E5483C`
    on).
  - The left and right sides carry the 8×8 port of their mode:
    - Energy: FE red on both sides.
    - Heat: Heat on both sides.
    - Fluid: input blue on the left, output orange on the right.
    - Gas: blue in / orange out with a gas-white chip.
  - The back has a 3-slat vent.
- Chargepad: a 2 px pad (x/z 1..15) with an offset hazard checker on its edge.
  - Top: a recessed coil in `#2F6E68`, drawn emissive cyan (`#5FD4C4` / `#B8F2EA`) while charging.
  - A thin housing at the back (x3..13, y0..14, z13..16), so the standing area runs to z13:
    - a 4-segment charge gauge on its front, using the FE row lit and the cell dims unlit;
    - the 8×8 FE port on its back face at the block edge (the housing is the socket).
- Conduit Facade (blank, `block/conduit/facade_blank`): the single-block machine casing face with no centre art, so a
  wall of blank facades reads as riveted steel panels: the split face, 1 px bevels and four rivets. The 16×16×1 panel's
  edges take the matching strip of it. A dressed facade uses the sprites of its block's own model, side by side.
- Oxy-fuel GUI: no new frames. The flame sprite swaps to `flame_oxy` (orange edge, blue-white core `#BFE0FF` /
  `#F4FAFF`), the status reads "Oxy-fuel", and the oxygen level is a row in the Heat tab.
- Meter GUI (no player inventory, like the Security Terminal): a 176×124 panel with the standard frame.
  - The house screen recess (7,18)–(168,69):
    - Rate label/value on row y 23;
    - a 152×4 rate bar on a baked `#0E0E0E` track at (12,34), flat 3-tone in the kind's colour (FE cyan, Heat,
      input blue, gas), with a 1×6 `#E0E0E0` threshold tick;
    - the Threshold row on y 42;
    - the status LED + text on y 56.
  - Below the recess:
    - "Signal when" with two 20×20 house buttons carrying the `meter_above` / `meter_below` icons (selected =
      pressed + ACCENT outline);
    - a threshold field recess (66,100)–(168,117) holding the EditBox, with the unit right-aligned inside it.

## Farming
- Soil (Loam and its farmland) uses Cody's soil texture (his pink block), recoloured by brightness onto the loam
  browns `#2A1D14 #3B2A1D #4C3625 #5E432D #72533A #8A6A4C`, with every pixel kept.
- Farmland tops cut that texture into four 4-row furrows:
  - each band's top row is the ridge, every pixel two tones lighter on the texture's own palette;
  - its bottom row is the furrow (the darkest tone), bridged by a 2 px clod or two.
  - Moist farmland is the same texture on the darker ramp `#160F0A → #5C432E`. Only moisture 7 shows as moist,
    as in vanilla.
- Irrigated Loam Farmland:
  - The top is the moist top with a copper channel down the middle (x5..10). The channel has a lit lip, walls in shade
    and in light, two water rows (`#4A8FE0` / `#3A76C0`, a `#7FB3F0` glint every half block) and clamp bands at y0/y8.
  - The sides are Loam with a 3-row copper liner band and two rivets.
  - The copper is the Tempered row.
- Compost Bin: vanilla composter geometry, built from the treated-wood textures.
  - The sides are the treated planks with a `TREATED[0]` gap row under each 4 px slat, and a bark post at each edge
    (one step darker on the right).
  - The inside is the planks two steps darker, and the rim is stripped-log end grain.
  - The heap while composting is Cody's green block, recoloured by rank onto `#2E3A1A #42501F #5A6628 #727A30 #8A8A3C`.
    Ready compost is his soil texture on dark humus `#140E0A → #5E432D`.
- Fertilizer items:
  - Wood Ash and Basic Slag are the dust texture recoloured by brightness: ash grey `#242322 → #B3AEA7`, slag slate
    blue `#1A1E24 → #A2ABB5`.
  - Potash is Wood Ash's heap recoloured tone for tone onto a pale lilac-white `#8A8492 #A19AA8 #B4AEBB #C6C1CC #DCD8E1
    #F2F0F5` (`tools/potash_texture_gen.py`): the same pile and softened shadow, but brighter than the ash and cooler
    than it, and lighter and pinker than the slag, so the three read apart. The lilac is potassium's flame colour.
  - Compost is Cody's lump texture, recoloured by rank onto humus `#1C130D → #8A6A4C` (his own tonal outline, no black).
  - Mixed Fertilizer is a tied paper sack (`#6E5634 … #CCAE74`) with a `#0C0D0F` outline. It has a green label
    carrying three 2×2 chips in the compost, ash and slag colours.
- GUI: the Firebox and Combustion Plant have a fuel → flame → ash column that runs down the screen recess's height.
  The input frame is at y18..35, the flame at y37, and the output-orange ash frame at y52..69.

## Crops
- Crops are natural materials, so they use the vanilla plant language and Cody's own crop textures.
  - **Rapeseed:** his 8-stage plant, one texture per age, with its white flowers recoloured rapeseed yellow
    (`#EBC52C` / `#FFE66A`). His greens are `#204C1D #2C5E22 #40712B #5B8838 #779C43`. The last stage keeps its browned
    ripe pods. Rapeseeds are his dark seed cluster, and Wild Rapeseed is his small flowering bush.
  - **Flax:** his 5-stage sheet (spread over ages 0-7 as 0,0,1,1,2,2,3,4), with Flax Seeds, Flax Fibre (the green bundle)
    and Linen (the cloth) from the same sheet. That sheet was recovered from a resized screenshot and quantised to 10
    tones, so if the original PNGs turn up, drop them in over `flax_stage*` / `flax_stage*_top`.
  - Sorghum, Hops and the Trellis items are drawn to match, on his greens.
  - **Soybeans** (no source art) are drawn to match on his greens: 4 stages over ages 0-7 (0,0,1,1,2,2,2,3), one block
    tall throughout.
    - Leaves are broad oval leaflets (a 4×3 stamp: `#779C43` top, `#5B8838` body, `#40712B` underside) in trifoliate
      sets: a centre leaflet upright over one out to each side. Stems are `#2C5E22` / `#40712B`, fanning from one root.
    - Stage 0 is two seedlings with round seed leaves; stage 1 two young plants with their first trifoliate leaf and one
      side leaflet each, pointing outward; stage 2 the full bush with filling pods (pale fuzzy green `#BCCC74 #9AB050
      #6E8A30`, 2–3 px, lit at the top) hanging at the leaf joints.
    - Ripe (stage 3) the plant dries the way soybeans do: the leaves have nearly all dropped (a few yellowed leaflets,
      `#C8BE5C #A8A040 #7E8A34`), the stalk is dry brown (`#5A4424` / `#3E2E18`) and loaded with tan pods (`#E4D3A0
      #C2A86E #8E7444`), so a ripe field reads at a glance.
    - Wild Soybeans are the stage 2 bush with two of its pods already ripe.
    - The Soybeans item is a ripe three-bean pod lying corner to corner: three 6×6 round lobes (lit top-left, shaded
      bottom-right) in a tonal `#4A3820` outline (no black), each lower lobe's outline making the seam against the next,
      with a short dry stalk off the top.
- **Tall crops:** a crop stage 16×32 tall is split into `<crop>_stageN` (bottom) and `<crop>_stageN_top`, drawn by
  `block/tall_crop`. That model is vanilla's crop planes twice, the top set a block higher. Wild Flax uses
  `block/tall_cross` the same way.
  - Flax is tall from age 2 and Rapeseed from age 4. They only grow into those stages with air above them.
- **Trellis:**
  - four 2×2 corner posts and 1 px rails at y 5, 10 and 15, textured with the stripped treated log;
  - the hop vine is four outward planes just outside the frame (`hops_vine1-4`), so it wraps the lattice;
  - stage 4 carries pale green cones (`#D6EC9E #A8CC6A #7FA24A`).

## Rustic farming machines
- The Planter, Harvester, Fertilizer Spreader, Copper Sprinkler and Scarecrow are UV-unwrapped element models: one
  64×64 sheet per model (the Scarecrow's two halves share one), each face painted flat and sized to it, identical faces
  sharing one region. Geometry carries the detail, in the feel of Create and Immersive Engineering.
- Materials:
  - treated wood is cut from Cody's own treated textures, never flat tones: plank faces from the Treated Planks (its
    4 px boards and gap rows, turned to run along the face), posts and legs from the Stripped Treated Log, beams from
    that log on its side, end grain from the log's top. Each face keeps a lit first and shaded last pixel along its
    boards, a steel nail at each board end on faces 9 px or wider, and the grain is offset by the face's size and side,
    so identical faces still share one sheet region;
  - iron on the machine steel ramp (straps, angles, chutes, the reel, the spinner), rivets only on faces 9 px or wider;
  - copper on the Tempered row (seed drums, spouts, the whole Sprinkler);
  - linen on the Linen item's ramp `#4A3934 #9D7860 #D2B192 #EDCFB4 #FDE8D0` (Cody's cloth), with stitched seams and a
    sewn patch; the Scarecrow's sack head is one step darker (`#B89574`), with stitched X eyes and mouth;
  - straw `#5C4318 #8A6A26 #B48E36 #D4AE4A #ECD072` in 3 px strands.
- Planter and Harvester share one body: four log legs, a planks hopper with a stripped-log rim, an iron band and iron
  corner angles. The Planter has copper seed drums with iron hubs and an iron seed chute at the front; the Harvester has
  a reel (iron end plates, log axle, four slats), a toothed iron cutter bar and a copper outlet at the back.
- The Planter, Harvester and Fertilizer Spreader sheets and UVs are hand-cut from the treated textures as above.
  `tools/rustic_texture_gen.py` painted the earlier procedural version and would overwrite them: don't re-run it. The
  Planter's seed tray is the Compost Bin heap texture and the Fertilizer Spreader's top is Loam: their models
  point those faces at `compost_bin_compost` and `loam` themselves, not at copies on the sheets.
- The Sickles are Cody's hook sickle, cleaned (no guard nubs at the handle), with the blade on three tones: iron
  `#E6E6E6 #9A9A9A #5E5E5E`, steel `#C4C9CF #7D8289 #3C3F45`; the handle on the house wood `#291E0B #493615 #684E1E
  #896727` and a `#16181B` end cap.
- The Steel Scythe is Cody's scythe (a long snath with a hand grip), every pixel kept: its wood snapped to the house
  wood and its greys mapped by brightness onto the steel tool ramp (`#16181B … #C4C9CF`, `#DDE1E5` for the brightest
  glint).
- Wild crops use the grown crop's own model and textures (Wild Hops: the bearing vine as a cross); they have no art of
  their own.

## Farm processing
- The Mill, Oil Press, Seed Extractor and Grain Dryer are single-block machine casings (section 3) with the 8x8 ports
  at their default faces: input on top, output underneath, and energy (the Grain Dryer: heat) at the back. The sides are
  the casing with a 3-slat vent. The front is a recessed window (x3..12) showing the machine at work, with a 4-frame
  `_on` animation:
  - Mill: a buhrstone runner edge-on over its bed stone on a steel spindle; the dressing grooves move and flour falls.
  - Oil Press: a steel ram and platen over a seed bed in a trough, an amber oil pan; the platen presses down and drips.
  - Seed Extractor: a threshing drum with rasp bars over a sieve; the bars turn and seeds fall.
  - Electric Composter: a compost heap (the Compost item's browns, lit `#8A6A4C` top-left) on a perforated aeration floor;
    running, air shows through the floor holes in turn, the heap's specks shift as it's turned and two wisps of steam
    rise. Its sides, top, back and bottom are the Seed Extractor's (the same default ports).
  - Grain Dryer: three slatted racks of cones and grain over a heating element, `#3A2C23` off and heat orange on.
- Buhrstone (millstones) is a warm grit stone, not machine steel: `#4A4436 #6A614E #8A7F66 #A89C80 #C2B79B`.
- Millstone: a rustic UV-unwrapped model (see "Rustic farming machines") on one 64x64 sheet. A treated-wood table on
  log legs with an iron band and a spout at the front, a bed stone one step darker, and the runner stone (its top cut
  with four dressing furrows) with an iron rynd and a log handle peg. The runner is its own model, stepped a quarter
  turn per TURN by the blockstate.
- Items: Flour and Seed Meal are the dust texture recoloured (flour `#6E6454 -> #FBF8EE`, meal `#3E2E1A -> #D8BE88`);
  Dried Hops, Dried Sorghum and Dried Grain are Hop Cones, Sorghum Stalks and the Rapeseeds cluster recoloured to straw
  and wheat gold; Press Cake is drawn: a round cake with weave marks and a `#0C0D0F` outline.
- Seed Oil: Ethanol's fluid frames recoloured onto amber `#7A5010 -> #FFE08A`, a little more opaque. Carbon Dioxide
  uses the steam texture tinted `#B4BCC4`.
- The Gas Output port is the output ring round a gas-white chip; its Sides-tab face is the output face's orange bevel
  round `#DCE6F0`.

## Farm chemistry
- The Air Separator and Haber Reactor are single-block machine casings (section 3) with the 8x8 ports at their default
  faces and a recessed front window (x3..12) with a 4-frame `_on` animation. Left and right differ, so each has `_left`
  and `_right` textures (for a north-facing block LEFT is east).
  - Air Separator: an intake grille on top (four slats in a recess), a plain bottom, FE at the back, the Oxygen port on
    the left and the Gas Output port on the right. The window is a cold box: two slim steel columns joined by a pipe,
    a frost row on their caps, liquid Oxygen (`#9FD4F2`) and liquid Nitrogen (`#C4C0EC`) pooled at their feet; running,
    a bubble rises through each pool.
  - Haber Reactor: gas input ports (the input ring round a gas-white chip) on top and left, heat underneath, FE at the
    back, Gas Output on the right. The window is a sight glass onto the catalyst bed: 2x2 pellets in furnace brick
    (`#553F34 #3A2C23 #2B211B`) when cold, on the Heat row when running, with the lit pellets shifting frame to frame.
- Biogas Digester (connected, `ConnectedModel` "digester"): the side plate is the wall plate (the split face, the
  riveted strap on rows 13-15) with a Tempered-copper hoop band on rows 5-7 (`#E0A062 #C98244 #8A4822`); the lid is the
  plain split face with a seam round each block and four rivets. Edges use the Distillation Array's `ctm/column_beam`.
  The loose casing is the plate with that beam on all four sides. The controller is the plate without the band, with a
  recessed sight glass (x3..12, y2..9) onto the slurry (`#8A8A3C #727A30 #5A6628 #42501F`, gas space dark above) and a
  small cyan readout below it; running, bubbles rise through the slurry and the readout fills.
- Items: NPK Fertilizer is the Mixed Fertilizer sack as a white poly sack (`#F0ECE4 #DCD6CA #B8B2A6 #8E887E`, the
  plastic tones) with a blue tie and label (the Input row) and N/P/K chips (ammonia `#C8DC78`, slag, ash). Digestate is
  Cody's red lump, sampled off its screenshot's 9 px grid and quantised into 7 brightness levels, recoloured by level
  onto a wet olive-brown `#161408 #24200E #363018 #4A4424 #5E5830 #746E3E #8C8650` (his own tonal outline, no black).
- Fluids: Nutrient Solution (`#1E4A18 -> #B2E284`) and Biodiesel (a pale lemon-gold `#8C7E1E -> #F6F2B0`, paler than
  Seed Oil) are Ethanol's frames recoloured by brightness. The gases are the steam texture tinted: Nitrogen `#C4C0EC`,
  Ammonia `#E2F0A0`, Biogas `#A8B478`.

## Automated farms
- Glass Cloche, Grow Chamber and Hydroponic Cell are UV-unwrapped element models (one 64×64 sheet each, cutout). What
  grows inside is not in the model: `ClocheRenderer` draws the soil's own block, squashed into the bed, and the plant's
  own block model (its crop stage, or grown in size for saplings, flowers and cane), shrunk to fit under the glass.
- Their glass follows "Glass": each pane is a face painted fully transparent with two opaque 1 px diagonal glints
  (`#DCE8EE`, `#A9BCC6`) near its top left, sized to the face.
- **Glass Cloche** (rustic, see "Rustic farming machines"): a treated-planks planter (floor and 1 px board walls to
  y 3.5) with a stripped-log post at each corner, a glass bell (x/z 2.5..13.5, to y 13.5) with thin iron corner bars (standing on the planter floor, y 1.5), an
  iron lid and a log knob. Its faces are fixed and it has no port plates, like the other rustic machines; its underside
  has an iron drain grate (a recess with three slats) where the harvest drops out. Bed: x/z 2..14, y 1.5..3.
- **Grow Chamber / Hydroponic Cell:** machine steel. A 2 px plinth, a solid back wall, a 3 px cap and two front corner
  posts frame clear glass on the front and both sides. The default ports are painted on whole 16×16 casing faces split
  across the parts that make up the face: input on top, output underneath, FE on the back (left, right and front are
  NONE, so the glass stays clear). The cap's three open sides carry the tier band on their middle row: Wrought gold on
  the Grow Chamber, Tempered copper on the Hydroponic Cell. Inside, a 1 px steel tray rim (x/z 1.5..14.5, y 2..4).
  - Grow lamp: a 10×10 housing under the cap with its own texture (`lamp` / `lamp_on`): three tubes along x on a steel
    reflector, off `#5E4868 / #4E3A56`, on `#F7B8FF / #E27AF0` (with `#B04CC8`), `light_emission` 15 in the `_on` model.
  - Grow Chamber bed: the soil at x/z 2.5..13.5, y 2..3.5. Hydroponic Cell: a flat Nutrient Solution surface at y 3
    (`#44802E` with a `#2F6424` lit row and `#6FA850` sheen streaks) under a plastic raft (x/z 4..12, the NPK sack's
    plastic tones) with a dark 4×4 net pot in the middle, where the plant stands.
- GUIs (176×166): cut from the existing backgrounds. The tank on the left (x 8), the seed slot (29,19), soil (29,39) and
  fertilizer (49,39) in input blue (the Hydroponic Cell's fertilizer slot takes the soil's place), the arrow at (72,30),
  a 2×2 of output-orange slots from (99,20), and on the powered two the FE gauge at x 156 (the Hydroponic Cell's Carbon
  Dioxide tank at x 138). The status LED and text sit under the slots (y 60). Ghosts are the Infuser's style: white at
  alpha 55 with a 105 rim, a seed, a soil block and a tied sack.

## Greenhouse Array
- The walls and roof are ordinary Pressure Glass (its connected, see-through window look); the crops inside are drawn by
  `PlantingBedRenderer` from each bed (the soil's own block squashed into the bed's recess, the crop's own block model
  over it), never painted into a texture.
- Greenhouse Frame (connected, `ConnectedModel` "greenhouse"): the wall plate (the split face, a panel joint at rows
  7-8 in `#2B2F34` / `#575D65`, two top rivets, the riveted strap on rows 13-15) with the digester's plain lid on top.
  Formed, frames and the controller join into one surface with the Distillation `ctm/column_beam` along the outer edges;
  the glass counts the frames as part of the structure, so it draws no beam against them. Loose, the beam runs round
  every edge. Any frame on the outside can take a port plate.
- Greenhouse Controller: the plate with a recessed climate panel (x3..12, y2..9, `#16181B` floor): a leaf on the left
  (`#2C5E22 … #779C43`), a heat-row thermometer on the right, and a strip of three system LEDs below (water blue,
  nutrient green, lamp cyan), dim when idle. `controller_on` is 4 frames: the thermometer rises and the readout blinks.
- Planting Bed: a UV-unwrapped steel planter (64×64 sheet), a 12 px body and a 4 px rim 2 px thick. Its outer faces are
  whole-block faces split between body and rim (lit rim rows, the split face, the strap at the bottom; the north and
  south rims run the full width, so their ends are the corners of the east and west faces); inside is
  `#2B2F34`. The recess (x/z 2..14, y 12..15) is where the renderer puts the soil.
- Grow Lamp: a UV-unwrapped steel fixture hanging from the roof (a 6×6 mount, a 12×12 housing, every face drawn,
  undersides too, since it's seen from below) with the Grow Chamber's grow tubes underneath (`grow_lamp_tubes` / `_on`, `light_emission` 15 lit).
- GUI (176×206): the FE gauge and the water, Nutrient Solution and Carbon Dioxide tanks at x 8/24/40/56, the fertilizer
  slot at (75,19) in input blue, beds / speed / temperature text under it (x 76), a 3×3 of output-orange slots from
  (115,19), and the house screen recess (7,76)-(168,109) with the status line, a 1 px `#2A2A2A` divider at y 87, and two
  rows of system LEDs with labels in three columns (x 10, 60, 118).

## Salt and chlor-alkali
- Salt is the dust texture recoloured by brightness onto a cool white (`#6E747C #A4AAB2 #CDD2D8 #E9EDF0 #FFFFFF`),
  cooler than Flour. The Salt Block is the raw-block method: Cody's grey raw block (as used for Raw Nickel) mapped tone for
  tone onto `#7A828C #A8AFB8 #C8CED5 #DEE3E8 #EFF2F5 #FFFFFF`.
- Halite follows the ore method: Cody's cream ore (as for nickel) and light raw item, and his grey raw block (as for
  Raw Nickel), all mapped onto a pinkish rock-salt ramp `#7E5E62 #C29EA0 #E8CFCD #FFF7F4`. Halite
  Ore and Deepslate Halite Ore are overlays on vanilla stone and deepslate; Rock Salt is the raw item; Block of Rock Salt
  the raw block.
- Thermal Evaporator Array (`block/thermal_evaporator/`), on the machine steel ramp:
  - `plate`: the formed wall plate, the split face with one riveted strap on rows 13–15, so the tower reads as nine
    banded rings. Its outer edges get the shared `ctm/column_beam` (outer rims only, like the Distillation Array).
  - `top`: the riveted cap (the same as the Biogas Digester's). `inner`: the tower's interior skin, one step darker
    (`#3E4249` / `#383C42`) with a darker strap; the renderer lines the inside of the walls with it, 1/16 in.
  - `casing` (loose): the digester's beam frame on all four sides, with a riveted strap across rows 5–7 instead of the
    copper band. `casing_top` is the digester's.
  - `controller`: a sight-glass recess (x 3..12, y 2..9) holding a sea-blue level (`#7FC4D6 #3E8FA8 #2A6C84 #1F5468`)
    beside a thin red thermometer (`#F06A3C #B83A22`), a lamp recess under it, and the strap. `controller_on` is 4
    frames (frametime 5): the surface ripples, a bubble drifts, the thermometer reads high and the lamp glows amber.
    `controller_unformed` is the front inside the loose casing's beam frame.
  - Windows are done as on the steam and gas turbine arrays: the panes are plain Pressure Glass, and each casing face
    shows an 8×8 window quadrant (`ctm/pressure_glass_base`) wherever glass touches that corner of the face, so every
    window reaches half a block into the corners, the cap and the base, with a 1 px `ctm/window_lip` where a window
    quadrant meets plate. On the controller's side the base stays solid, so the controller's display is never cut. The
    formed models are translucent (the glass base is tinted), and the tower is a thin skin: no faces toward the glass or
    into the core.
  - The renderer draws the inside: the `inner` lining just inside the walls with `ctm/shell_jamb` reveals round each
    opening (cut away behind every window tile, as TiledBoxes.lining does for the steam arrays), the liquid from the
    fluid's own sprite and tint across the whole interior, and the salt bed from the Salt Block texture. Nothing is
    painted into glass.
- Ports `block/port/brine`, `salt` and `water`: the 10×10 output plate (orange ring), chip recoloured to pale teal
  (`#9FD9CF` / `#3F8C86`), salt white (`#F2F0EA` / `#B8B2A6`) and water blue (`#6E9EF0` / `#2C4FA6`).
- Seawater has no texture of its own: it uses vanilla water's `block/water_still`, `water_flow` and `water_overlay`,
  tinted a deep sea green-blue `#2A8C9E` (`ArcforgeClient.SEAWATER_TINT`; vanilla's default water is `#3F76E4`), so it
  moves and reads like water but is clearly greener. Its fog is the same colour.
- Fluids: Brine (`#5E7A8A -> #EEF6F8`), Lye (`#7C8078 -> #F6F8F2`) and Hydrochloric Acid (a pale yellow `#9C9450 ->
  #FAF8DA`) are Ethanol's frames recoloured by brightness, a little more opaque. Chlorine is the steam texture tinted
  `#BCD24A`, greener and deeper than Ammonia.
- The Electrolyzer's bottom is now an Output face by default, so it carries the 8×8 output port (cut from the Chemical
  Reactor's bottom).
- GUIs: the Chemical Reactor's is re-cut for three input tanks (frames at x 24, 39 and 54), the item slots at x 70, the
  arrow at 90 and the outputs at 112 and 132; the Electrolyzer's gains a liquid tank at x 122 (a copy of the gas tank
  frame) with the arrow moved to 98.

## Rubber and bio-plastics
- **Rubber Dandelion** (no source art) is drawn to match on Cody's greens (`#204C1D #2C5E22 #40712B #5B8838 #779C43`), one
  block tall, 4 stages over ages 0-7 (0,0,1,1,2,2,2,3):
  - a rosette of dandelion leaves fanning out low from the crown on both sides: each blade a lit top edge, a body and a
    shaded underside, its top edge cut into backward-pointing lobes every 3 px (the runcinate teeth), tapering to a tip;
  - stage 0 is a two-leaf seedling, stage 1 a small rosette, stage 2 the full rosette with two yellow heads on stalks
    (`#FFE66A #EBC52C #C8961E`: rays out, darker heart), stage 3 (ripe) the same with two white seed clocks
    (`#FFFFFF #E4E8E0 #B8BEB4`, 5×5 with the corners off, lit top-left), so a ripe field reads at a glance;
  - Wild Rubber Dandelion is the full rosette with one flower and one seed clock.
- Items (vanilla outline `#0C0D0F` unless a natural material keeps its own tonal one):
  - Rubber Dandelion Seeds: three dandelion achenes, each a fan of white pappus rays over a thin beak and a small brown
    seed, in a tonal `#3A2A1D` outline.
  - Rubber Dandelion Roots: two fat forked taproots (`#3A2414 → #C09A64`, lit on the left, root hairs), their cut crowns
    cream with a bead of latex, in their own darkest tone as outline.
  - Pine Resin: Cody's lump (as for Compost), recoloured by rank onto amber `#4A2406 → #FFF0B8`, with one glint.
  - Raw Rubber: a crepe sheet (`#6E4C1E #9A7034 #C09650 #DCB670 #F0D494`) with diagonal crepe ribs and a corner turned up.
  - Rubber: a cured slab on the ingot rule (flat top `#4A4E54` with a `#6A7078` edge and one glint, front `#34373C`, end
    `#26282C`). Rubber Gasket: a flat O-ring, lit top-left and a step darker bottom-right.
  - PVC Sheet: the Plastic Sheet recoloured to PVC grey (`#CED8E0 #A8B4BE #8C99A5 #6E7A86`).
  - Block of Rubber: four pressed 8×8 tiles, each with a 1 px bevel on the rubber tones and one moulded dot.
- Fluids: Latex is Ethanol's frames recoloured by brightness onto milky cream `#A89E88 → #FFFFFF`. Ethylene is the steam
  texture tinted a faint mint `#D2EADA`.
- **Resin Tap** (rustic, see "Rustic farming machines"): a UV-unwrapped element model on one 64×64 sheet. A treated-planks
  back board against the log and a shelf on two iron brackets, a slatted planks cup with an iron hoop and a dark interior
  floor, and a copper spout (the Tempered row) driven into the log with its nozzle turned down over the cup. What's in the
  cup is one face with its own 16×16 texture (`#c`): `resin_tap_empty` (clear, so the floor shows), `resin_tap_latex`
  (`#ECE8DC` with lit ripples and a glint) or `resin_tap_resin` (`#D08C22` the same way).
- **Vulcanizer** (single-block casing, see "Farm processing"): input on top, output underneath, heat at the back, vented
  sides. The front window is a heated press: an upper platen on its ram and a lower platen, each with a heating element
  (furnace brick `#3A2C23` / `#2B211B` off, the Heat row on), a Raw Rubber sheet with a pinch of sulfur on the lower
  platen. `_on` is 4 frames (frametime 3): the platen comes down, the elements glow and the sheet cures dark.
- GUIs (cut from existing backgrounds): the Chemical Reactor's output and by-product slots stack at x 112 (y 24 / 44),
  with the output tank frame copied to x 136 beside the by-product tank at x 154; the Infuser's wood slot moves to y 24
  with the additive slot copied under it at y 44; the Grain Dryer gains the Infuser's tank frame at x 24; the Vulcanizer
  is the Grain Dryer's background with its input slot copied to x 23.

## Reservoirs (Fluid, Gas, Item), Liquid Experience, Quantum Tunnel, Chunk Loader
- **Fluid Reservoir** (`block/fluid_reservoir/`, the Reservoir until it was renamed; unchanged): clear glass (alpha 0) with small glints like vanilla glass (a 3 px `#DCE8EE` streak
  and a 2 px `#A9BCC6` one beside it near the top left, a 2 px `#A9BCC6` one near the bottom right), inside a 2 px
  machine-steel frame round the face's edges, kept light so the corners don't go black: `#959DA6` then `#727982` on the top
  and left, `#575D65` then `#474C53` on the bottom and right, `#727982` where lit meets shaded. Connected like the other
  CTM blocks, by quadrant (ConnectedModel "reservoir", ReservoirModel): each 8×8 quadrant of a face comes from one of five
  textures by which of its two edges carry the frame: `frame` (both: an outer corner), `frame_h` (top or bottom only),
  `frame_v` (left or right only), `glass` (neither) or `frame_corners` (neither, but the frame turns there: the 2×2 corner
  of `frame`, closing an inner corner). An edge where two Fluid Reservoirs join drops its frame; a concave edge keeps it. Faces
  between Reservoirs aren't drawn; every outer face also has its back (the same piece, mirrored, facing into the tank),
  so the far walls' frame shows through the near glass. The liquid is ReservoirRenderer's: one body at the shared level, run to the block edge
  toward a neighbour with the same liquid, full-bright for glowing fluids. Nothing is painted into the glass.
- **Gas Reservoir** (`block/gas_reservoir/`): a pressure vessel in the Steam Boiler Array's steel, on the same five
  quadrant pieces and ConnectedModel "reservoir" (it joins only Gas Reservoirs). `frame` is a 6×6 heavy corner piece at each
  corner of the face (the boiler casing shrunk: `#727982` / `#575D65` bevel top-left, `#2B2F34` / `#16181B` bottom-right,
  `#383C42` where they meet and as its face, one `#959DA6` rivet at (2,2) with its `#2B2F34` shadow at (3,3)) joined by
  3 px edge beams: top and left beams `#727982`, `#575D65`, `#2B2F34` from the outside in; bottom and right beams
  `#16181B`, `#40454C`, `#575D65` from the outside in (lit on the edge facing the glass). `frame_h` / `frame_v` are the
  beams alone, `frame_corners` the 3×3 elbows where two beams meet at an inner corner. Only a quadrant whose two edges
  are both outer edges of the vessel gets the corner piece, so the pieces land on the vessel's outer corners and merged
  tanks show beams only round the outside. Glass is alpha 0 with the two glints moved off the corners and beams (a 3 px
  `#DCE8EE` streak (8,4)-(6,6) with a 2 px `#A9BCC6` one beside it, and a 2 px `#A9BCC6` one at (12,7)-(11,8)), so no
  piece clips a glint. The gas is ReservoirRenderer's: the gas's own still texture (the tinted steam vapour) filling each block
  to 0.01 inside its outer faces and to the edge toward the same gas, its alpha times 0.6 empty to 1.0 full, full-bright for
  glowing gases. Nothing is painted into the glass.
- **Item Reservoir** (`block/item_reservoir/`): fully solid, no glass. ConnectedModel "item_reservoir" (ReservoirModel's
  quadrant scheme on `panel` / `rim` / `rim_h` / `rim_v` / `rim_corners`), joined only between FORMED blocks, so a formed
  store's rims run round its outer edges and a block that isn't part of a box keeps all four. `panel` is the split face
  (`#474C53` x < 10, `#40454C` x ≥ 10) with a `#959DA6` rivet near each corner ((2,2), (13,2), (2,13), (13,13), each with
  its `#2B2F34` shadow 1 px diagonally inward): no seams, so a merged face reads as plates riveted at their corners. Rims
  follow the CTM rule (`#727982` / `#575D65` top and left, `#16181B` / `#2B2F34` bottom and right, `#383C42` where they
  meet). The ends along the store's length (AXIS; vertical for an unformed block) carry the riveted strap (3 px: `#575D65`;
  `#959DA6` rivets every 4 px with `#2B2F34` beside them on `#383C42`; `#16181B`) just inside the rim, as overlays
  0.02 out from the face: `band_top` (rows 2–4), `band_bottom` (rows 11–13), `band_left` (cols 2–4), `band_right` (cols
  11–13), one per edge so the strap stays lit on its top/left. Every face along the length gets a band at each end, so the
  bands wrap the store like an Item Vault's; the end faces are plain panels. The item model is a lone block (rims all
  round, bands top and bottom).
- **Item Reservoir GUI** (`gui/container/item_reservoir.png`): the scrolling Crate's panel (194×222, scroll track at
  x 175) with a search field recessed into the title row (x 96, y 4, 91×12: `#0E0E0E` top/left lip, `#1F1F1F` floor,
  `#5C5C5C` bottom/right lip, like a slot) and a 7×7 magnifier in `#8B8B8B` / `#5C5C5C` at its left; the text box starts
  at x 108.
- **Liquid Experience**: Ethanol's frames recoloured by brightness onto a pale XP green
  `#5E9A2C #7DBA3C #9CD24E #BDE86C #DCF89A #F4FFD2`, more opaque than Ethanol; it glows (light 10), fog `#B6F07A`. The
  Vacuum Collector's GUI gains the steam turbines' slim tank frame at x 160 for it (fallback fill recoloured the same).
- **XP Drain**: a UV-unwrapped grate 2 px tall: a 2 px steel rail round the edge and five 1 px bars over a spine, the
  bars' tops lit (`#727982` / `#575D65`), their sides `#2B2F34`, so it reads dark between the bars.
- **XP Shower**: a UV-unwrapped ceiling fixture: a 10×10 mounting plate whose top (against the ceiling, where conduits
  meet it) carries the 8×8 input port, a collar, a copper riser (the Tempered row), a collar, and a 10×10 shower head with
  a 1 px nozzle grid in `#16181B` on its underside.
- **Quantum Tunnel** (`block/quantum_tunnel`, one 64×64 sheet): a thin dark frame cube with colour only on its corners.
  The 8 corners are 3 px caps in the Arcforged tier palette, since it's made from Arcforged Alloy (`#2E96B6` face, a step
  darker `#1E6A88` right of 62%, `#6AD2EE` lit top/left, `#1E6A88` bottom/right with a `#0A2A38` outer corner) with a
  single `#B4F2FF` stud in the middle of each face. The 12 edge beams between them are 2 px dark steel (a `#40454C` lit
  row over a `#2B2F34` shaded row). On every face an 8×8 port sits on a hollow
  steel socket 2 px deep to the block edge, held by four 2×2 steel braces. A port's plate is the 8×8 plate (rows/columns
  0,1,2,3,6,7,8,9 of the 10×10) with its coloured ring in steel (`#575D65` lit side, `#2B2F34` shaded side) and its 4×4
  bore open through to the core, so an unconfigured face is a blank collar. QuantumTunnelRenderer lays the ring of the
  face's mode over it (`block/quantum_tunnel/ring_input`, blue; `ring_output`, orange; `ring_mixed`, the input ring's top
  and left halves with the output ring's bottom and right, for a face doing both) and draws the core: a 4 px cube
  (`block/quantum_tunnel/core`, a 4×4 face lit top-left in `#B4F2FF #B8F2EA #6AD2EE #5FD4C4 #40B6D8 #2E96B6 #1E6A88`),
  full-bright, turning slowly on two axes, greyed while the tunnel isn't on a frequency. The item model holds the core
  still at 45°.
- **Chunk Loader** (`block/chunk_loader`, `chunk_loader_on`): a slim, tall pedestal like a crystal ball stand: a 12×12
  footing 1 px tall, an 8×8 body 6 px tall, a 10×10 capital and a 3×3 stem, then a copper cradle (the Tempered row): a
  ring the globe sits in and four claws rising round it on the sides. The body's front is a recessed status screen (x 1..6,
  rows 1..4: a `#16181B` top/left lip and a `#727982` right/bottom lip round a 4×2 readout, dark teal `#2F6E68` off, a
  checker of status-cyan cells with one `#B8F2EA` on). The globe is ChunkLoaderRenderer's: a voxel ball 6 cells across,
  centred 12.5 px up, whose every outer face takes one texel of `block/chunk_loader/globe` (a 32×16 longitude × latitude
  map in flat tones: oceans `#3E6EC8`, land `#5A9E3C` and `#C8AE72`, poles `#F2F4F6`), its axis tilted 22.5°, turning only
  while the loader is active. The item model carries the globe still.
- **GUIs**: the Quantum Tunnel (176×230) and Chunk Loader (176×122) screens are the Security Terminal's panel stretched,
  with house recesses: the tunnel's name field, frequency list, buffer row (five `#0E0E0E` 28×4 bar tracks) and face grid
  (the side-config `face_none` / `face_input` / `face_output` tiles at 12×12); the loader's 5×5 chunk map and FE row.

## Firebox Array and the bigger steam arrays
- **Firebox Array** (`block/firebox_array/`, `tools/firebox_array_texture_gen.py`), connected like the Thermal Evaporator
  Array (ConnectedModel "firebox_array": a thin skin with window quadrants, its own grained `beam` on the outer edges only).
  Textured by "Large model texturing" as the Carbonizer is (its grain and helpers): the machine steel's brushed grain on
  every steel face, no lit / shade split, every lip, strap, rivet strip, brick and coal stepped by the same grain.
  - `plate` (walls): the original design kept: two rivets, the heat strap (a deep line on row 4, two courses of furnace
    brick `#553F34` / `#3A2C23` with a `#2B211B` joint every 4 px on rows 5–6, a lit lip on row 7) and the riveted bottom
    strap on rows 13–15 that sections the wall block by block.
  - `top`: the lid with four rivets. `casing` / `casing_top`: the same inside a bevelled frame, for loose casings.
  - `plate` and `top` come in four grain versions (`_v1`…`_v3`); the formed models list them as `base_v<k>` / `top_v<k>`
    and ConnectedModel picks one per block from a hash of its position, so the grain doesn't repeat block by block.
  - `beam`: the outer edges' 2 px beam (lit row over a mid row) in the grain, with the column beam's soft shadow
    (`beam_shadow`).
  - **The fire mouth** (`mouth`, `mouth_on`: 32×32, drawn by ConnectedModel centred on the formed controller, over its
    block and half of each of the eight blocks round it, under the beams; on a 3×3 wall it sits dead in the middle): a
    large semi-elliptical arch springing at row 14, 30 px wide (x 1–30) and 22 tall (rows 5–26, centred both ways), its
    opening 20 px wide and 16 tall, in a ring of brick voussoirs (a radial `#2B211B` joint every 15°, a joint every 3
    rows down the jambs, each stone lit on its outer side, shaded where it meets the opening) inside a deep outline; a
    two-course brick hearth under it (rows 25–26, the top course lit). Inside: the soot back wall, shadowed under the arch
    and down its left, over a bed of coals (rows 21–24, steel-dark lumps lit on top). `mouth_on` (8 frames, frametime 2,
    `width` / `height` 32): the coals glowing in the Heat row, the back wall red-hot (the Carbonizer's refractory reds)
    and two of the Firebox's flames side by side, three frames apart, their feet in the coals. Clear round the arch, so
    the wall's grain and straps show and run up to it.
  - `controller` / `controller_on`: the formed controller's own face, the plate (the mouth makes the opening).
    `controller_unformed`: a loose controller: a one-block arch of the same make (brick voussoirs, hearth, coals) inside
    the frame.
  - `lining` (the firebrick inside, drawn by the renderer): the original bricks (`tools/firebox_array_sources/lining.png`)
    stepped by the grain.
  - Each wall casing leaves out its face toward the inside (the `inward` state); FireboxArrayRenderer draws the inside:
    `lining` (16×16 firebrick, 4 px courses, 7×3 bricks: `#2B211B` mortar, `#553F34` face, `#3A2C23` bottom row), a coal
    bed (`coals`: steel-dark lumps on `#16181B`; `coals_lit`: Heat-row lumps on `#7A1B0A`, each a 3×2 block with a lit top
    row, no loose pixels) and, while it burns, a flame over every floor block (`flame`, 16×16, 8 frames, frametime 2: three
    flat tongues, `#C73A0E` edges, `#F26A16` body, `#FFB02E` core, on a `#7A1B0A` base row), full-bright, as two crossed
    planes.
  - GUI: the Fuel Burner's frame (tank at x 9, the screen recess, the heat buffer at x 157) with the bucket column
    replaced by one input-blue fuel slot at (31,19) and the Firebox's flame under it at (32,44).
- **Superheater and Condenser boxes** (bigger than 3×3×3): one connected skin (ConnectedModel "cube_box": the digester's
  solid skin, joined only with the same block's formed box casings, `ctm/column_beam` on the outer edges).
  - `superheater_array/box_side`: the wall plate (two rivets, strap) with a vent recess (x3..12, y3..11) whose floor is the
    dim coil `#7A1B0A` behind two `#575D65` slats with `#16181B` shadows.
  - `condenser_array/box_side`: the wall plate with a recess holding three Tempered-copper tubes (`#E0A062` lit column,
    `#AE6632` shade column) over the `#2B2F34` floor.
  - `box_top` (both): the lid with four rivets and a panel seam across rows 7–8 (`#2B2F34` / `#575D65`).
  - The 3×3×3 keeps its 48 px model.
- **Steam Boiler Array casing** (`block/steam_boiler_array/`), under "Large model texturing", painted by
  `tools/steam_boiler_array_texture_gen.py` from the original designs (kept in `tools/steam_boiler_array_sources/`):
  every steel pixel takes the machine steel's brushed grain at its own luminance (field tones a full step; edges, lips,
  straps and rivet strips a softer one; rivet highlights over 140 and the status LED keep their tones).
  - `formed_base` (the formed shell's plate, and the drum SteamBoilerArrayRenderer draws inside): the field with its
    welded seam (x 11-12, a step below the field) and the riveted bottom strap. Four grain versions (`formed_base`,
    `_v1`…`_v3`), listed by `casing_formed` as `base_v<k>`; ConnectedModel's "structure" model picks one per block by
    position (see `grainVariant`).
  - `beam`: the shell's own frame beam (lit row, rivet strip, deep row, rivets where `ctm/frame_beam` has them, so it
    meets the Pressure Glass's beam), grained. `casing`: the loose casing's two riveted panels in its frame, grained.
- **Bigger Steam Boiler Arrays** use the existing shell textures; nothing new is painted. A wall casing leaves
  out its face toward the hollow inside however big the shell is, so the liner and reveal (`ctm/shell_liner`,
  `ctm/shell_jamb`) still line the inside. The Steam Turbine Array is a model of its own now (see "Steam Turbine Array
  model").

## Steam Turbine Array model
- Formed, the array's casings and Pressure Glass draw nothing (`steam_turbine_array/hidden`, with the port plates);
  SteamTurbineArrayRenderer draws one turbine-generator set from TurbineLayout, built by TurbineMesh on one sheet,
  `block/steam_turbine_array/turbine` (128×256, positions in ModelMesh.Paint; rows 0–95 by its art script, rows 96–233
  the large-model plating by `tools/LargeModelTextureGen.java`). It's a large model: see "Large model texturing".
  - Row 0–3: 4×4 flat tones (the machine steel ramp, the generator steel `#3E444B #4E545C #646A72 #7E848C`, FE red, the
    blade steel `#B4BAC0` with its back `#7E848C`, as the Gas Turbine Array's compressor blades). Row 4: tiles: the
    grating (`#575D65` bar, `#40454C`, two `#16181B` gap rows), the riveted strap (4×3: `#575D65` / `#474C53` with a
    `#959DA6` rivet / `#2B2F34`) and a louvre (`#7E848C` lip, `#646A72` slat, `#3E444B` shadow, `#16181B` gap).
  - 16×16 panels in the single-block casing grammar (2 px bevel, split face at x 10, rivets with inward shadows):
    PLATE, PLAIN, GEN_PLATE / GEN_PLAIN (the generator steel lit half, `#474C53` shade half), FOOTING (`#383C42`),
    DECK (a deck plate with a recessed panel inset 4: `#2B2F34` top/left, `#575D65` lip bottom/right, `#40454C` floor),
    FE_BAND (`#E5483C`, `#FF8577` / `#8E231C` edges), GLASS (12×12: clear, a 1 px frame, the standard glints: two 1 px
    diagonal streaks in the top-left corner, `#DCE8EE` (4 px) and `#A9BCC6` (3 px) apart from each other; cut 7 / 1 / 4
    so the glints keep their size on any pane) and GLASS_SMALL (4×4: the frame alone, for windows under 11 px).
  - CASING_0…5 (8×12 each): the casings' shell plates in the band tones `#2B2F34 #383C42 #40454C #474C53 #575D65 #727982`,
    a seam band at each end (`#16181B` seam, a lip one band lighter / darker, a rivet on the facet's centre column with
    its shadow), so each shell section reads as riveted plates meeting at seams; the window frames sit in those seams.
  - Rows 64–87 hold the old broad-shading tones and panels; nothing draws them any more.
- **Plated faces** (PLATE, PLAIN, DECK, FOOTING, the band tones and the generator's: the plinth deck and footings, the
  pedestals, the steam chest, the generator and exciter housings) are continuous plates, as few as keep each within
  4 blocks, riveted where the paint is riveted; the deck is deck plates with recessed panels, with no seam across it
  every block. The generator steel plates in its own lighter grain.
- **The casings' shells** are riveted plates wrapped round them unrolled, as the refinery tower's shell is, their seams
  at the casing's ends, its tapers and its windows; the tapering ends are bare grain. **Round parts** (pipes, hoops,
  gland bosses, valve bodies, the shaft, couplings, hub drums and rotor discs) carry the ramp across them.
- **The casings**: 16-sided shells, each split by a bolted flange, with hoops where the ends taper, end rings with bolt
  circles and gland bosses; long sets get longer casings and up to three double-flow low-pressure casings, a pair of
  bearing pedestals and a coupling between each two, and an exciter (a smaller ribbed housing) beyond the generator.
  - **Windows** run along both upper sides (two facets each side) between the hoops: one GLASS pane per facet, 0.25 px
    inside the outer surface. Behind them a cavity: the inner wall `#2B2F34` 1.5 px in, `#16181B` end walls, and stage
    rings (`#575D65` lit / `#383C42` shade, 0.5 px) between the blade rows. What enters a casing (the chest, the valve
    pipes, the crossover) ends inside its wall, and a window never runs under one.
  - **Rotors** (drawn with the rotor, turning with it): a 12-sided hub drum and, per row, a disc and a ring of flat
    blades angled 35° to the axis, in the blade steel (front `#B4BAC0`, back `#7E848C`); more and longer blades toward
    low pressure (24 / 30 / 36 blades a row), the tips growing along each casing but always 1 px inside the
    inner wall's flats.
  - Flanges are plate slices; bolt heads `#959DA6`; elbows PLATE; the deck slab's edge the girder flange; louvred vents
    on both generator ends.
  - Port nozzles are PLAIN collars 10 px across (the port plate's collar) from the model to the face.
- **Hitbox** (not a texture, but it follows the model): formed, each block's shape is the model's parts in it,
  voxelized from TurbineMesh itself at 1 px (TurbineShapes), so a block's outline follows the parts a player sees.

## Nuclear Steam Turbine model
- **Loose casing** (`block/nuclear_steam_turbine/casing`, Hardened): the Gas Turbine Array casing's frame (its bevels and
  purple tier pips) with a square recess (`#16181B` top/left lip, `#727982` bottom/right, `#383C42` corners) onto a
  turbine-enamel panel: `#BEC6BE` lit top and left, `#ABB4AC` field, `#98A299` bottom and right, the casing's horizontal
  joint across its middle in `#727C73` with two `#D1D8D0` bolt heads.
- Formed, the casings draw nothing and NuclearTurbineMesh draws one turbine-generator set from NuclearTurbineLayout on its
  own sheet, `block/nuclear_steam_turbine/turbine` (128×384): rows 0–95 the Steam Turbine Array's, rows 96–255 the
  large-model plating as on every large model, and the turbine enamel below them (`tools/LargeModelTextureGen.java`). It's
  a large model ("Large model texturing"), and deliberately unlike the Steam Turbine Array: angular boxes and big arches
  instead of round casings, and a painted finish instead of bare steel.
  - Rows 256–319: the enamel's grain field (116×64; tones 162/165/168/171, about 70% of neighbours differing by one
    step, no checkers), its edge columns at x 122–124 (rows 128–191, beside the machine and generator steels') and edge
    rows at 234–236 (lit `#BEC6BE`-ish 186, dark 140, seam 118). Rows 320–351: the same grain with seven worn scuffs (a
    short smear 3–7 px long, one or two rows, its core about 145 with a rim at 154), laid on the casings' lower halves,
    which stand at handrail height above the walkway. Rows 352–359: the enamel's round-part ramps, 2 to 14 px across,
    laid out as row 112's (tones 140 to 188, lightest just off centre). Row 360: the enamel's flat tone (0, 360) for faces
    too small to plate, and the last-stage blades' blur (16, 360: 8×8 seamless streaks of the blade steel running up the
    tile, the way they sweep past a sight port).
- **Enamel parts** (EN_PLAIN plates, the ENAMEL ramp on round ones): the low-pressure cylinders, their hoods, flare and
  condenser necks, the high-pressure cylinder and its steam chests, stop valves and actuators, the reheaters and their
  crossovers, the generator, its hydrogen coolers, slip-ring housing and exciter. Every big face is a few continuous
  enamel plates with their own lit and dark edges and a seam only where two meet; a low-pressure cylinder's front wall is
  one plated surface with its sight port cut out of it. The lower halves (under the bolted horizontal joint) are EN_WORN.
  Domed heads (the reheaters' ends, the stator's end shields, the steam chests' tops) are bare enamel grain.
- **Machine steel**: the deck (DECK plates, the girder-flange edge), its stepped columns, the staircase (stringers,
  grating treads), the walkway grating and handrail, the front standard and every bearing pedestal (PLATE), the reheaters'
  saddles, the steam and drain pipes (the steel ramp), and every pipe flange and collar. **FE red** (`FE`, `FE_LIT`
  top, `FE_DARK` bottom) only on the generator's terminal box. Bolt heads `#959DA6`.
- **Shapes**: the low-pressure cylinders are square boxes (much wider than the 12-sided high-pressure cylinder), with
  1.5 px stiffening ribs down both sides every 16 px, a bolted joint flange 2.5 px proud, a two-step top cover, a
  rupture-disc hatch with a ring of ten bolts, and the hood flaring 3 px out to the deck. The crossovers are the set's
  signature: a cubic arch from each reheater's top, over the set's axis and down into the far half of a roof, 16 straight
  lengths swept as one tube (its rings shared at each joint, so nothing overlaps), a flanged joint at every fourth.
- **Sight ports**: a 6×6 opening in each low-pressure cylinder's front wall in a 1 px PLAIN frame, a `#16181B` (DEEP)
  recess 10 px deep behind it. Through it the last-stage blades (BLADE / BLADE_BACK, 20 to a row, at the axis's 35°)
  pass with their tip shrouds; at speed the renderer swaps them for the blur band.
- **Hitbox**: voxelized from NuclearTurbineMesh at 1 px (NuclearTurbineShapes), as the Steam Turbine Array's; the deck,
  the walkway along the front and the staircase are walkable, with the handrail on the deck's edge.

## Helium Gas Turbine model
- **Loose casing** (`block/helium_gas_turbine/casing`, Arcforged): the Nuclear Turbine Casing with its Hardened pips moved
  to the same steps of the Arcforged ramp and its enamel panel in the helium enamel (below).
- **Sheet** (`block/helium_gas_turbine/turbine`, 128×384): the Nuclear Steam Turbine's sheet with its enamel (rows
  234–236, columns 122–124 of rows 128–191, and rows 256 down) moved to a cold steel blue: hue about 211°, each pixel's
  value kept and its saturation raised (×1.5 + 0.06, at most 0.25), so the field reads about `#A6B2C0` and the grain,
  plate edges, ramps and scuffs carry over. Made by `tools/helium_turbine_sheet_gen.py` from the Nuclear Steam Turbine's
  textures; rerun it if those change.
- Formed, HeliumTurbineMesh draws one closed-cycle (Brayton) turbine-generator set from HeliumTurbineLayout, in the
  Nuclear Steam Turbine's manner on a 5×5 section: a deck (top at 22 px) on stepped columns, the walkway and handrail
  along the front, a six-step stair at the front end. The machine train is about 2.5 blocks across (shaft at x 36, y 46;
  a 20 px stator and turbine exhaust), clear of the walkway (x 69 on), the recuperator slim (6.5 px) behind it.
  Deliberately round where the Nuclear Steam Turbine is angular:
  - **Enamel**: the intake plenum (a square box with a bolted lid and two stiffeners), the compressor (a 12-sided drum
    narrowing from 16 to 11.5 px with a BANDED flange every 6 px), the power turbines (16-sided, flaring 15 → 20 px, an
    enamel inlet ring, a split flange with bolts, a flange at the exhaust end and an exhaust neck on top), the
    recuperator (one long vessel along the back on machine-steel saddles, domed ends, a girth flange at its middle), its
    crossover ducts (a cubic arch from each exhaust neck, 12 lengths swept as one tube, crown at 75 px), the precooler
    (a box along the front of the compressor), the generator, its single cooler, slip-ring housing and exciter.
  - **Vent tile**: the precooler's finned front, framed by enamel edges, and the exciter's grille.
  - **Machine steel**: the deck, columns, stair, walkway, front standard and pedestals, the insulated Hot Helium ducts
    (BANDED risers through the deck into each inlet ring), the discharge pipe, the precooler's water headers and every
    flange and collar. **FE red** only on the terminal box.
- **Hitbox**: voxelized from HeliumTurbineMesh by NuclearTurbineShapes, the same way.

## Gas Turbine Array model
- Formed, the array's casings and Pressure Glass draw nothing but their port plates (`gas_turbine_array/hidden`, the
  `arcforge:ported` loader); GasTurbineArrayRenderer draws one heavy-duty, cold-end-drive gas turbine-generator set from
  GasTurbineLayout, built by GasTurbineMesh, on its own sheet `block/gas_turbine_array/turbine` (128×384,
  `tools/gas_turbine_sheet_gen.py`). It's a large model ("Large model texturing") in the Helium Gas Turbine's and Nuclear
  Steam Turbine's manner, sized to the array: 3 to 7 blocks across and tall, 7 to 21 long, every part scaled from one
  reference radius (the generator's stator: half the machine's width beside the walkway, or what fits under the filter
  house, whichever is less).
- **Sheet:** the Nuclear Steam Turbine's, with the turbine enamel moved to a warm **sand** (hue 0.105, saturation up to
  0.24, value kept a step lower), so the plates, grain, ramps and scuffs carry over. Added on this sheet:
  - safety yellow flat tones at row 24 (x 48–59: `#F2C94C` lit, `#D9A21B` face, `#9A6F0E` shade), where the HRSG's sheet
    has them, so `Y_LIT`, `Y` and `Y_DARK` land on either;
  - the heat-blued Hardened ramps (`HARD_RAMPS`, rows 368–375), laid out as the steel `RAMPS` row (a ramp 2 to 14 px
    across at `rampX(p)`), in seven tones from `#2A2036` to `#A17ECC`: the Hardened purple drawn toward the machine steel,
    lightest just off centre. On a large model a `HARDENED` round part now carries these instead of the steel ramp;
  - safety yellow's ramps (`Y_RAMPS`, rows 88–95, the same layout, `#6E4F0A` to `#F2C94C`) for `Y_ROUND` round parts:
    the fuel manifold (a true ring, 32 segments) and its lines;
  - the **FE red steel** (`Steel.RED`, painted `RED_PLAIN`): the machine grain carried onto a red ramp keyed on its
    luminances (field `#A82C22`), a 116×14 field at rows 36–49, edge columns 125–127 (rows 128–191), edge rows 237–239,
    rivet at (6, 232). The terminal box and the fuel module's cap are plated in it, never flat red;
  - the **dark steel** (`Steel.DEEP`, painted `DEEP_PLAIN`): the machine grain on a near-black ramp (field `#181A1E`),
    x 8–123, rows 120–127 (on the HRSG's sheet too, for its stack's inset), bare grain with no plate edges: the exhaust
    collector's opening, which is never flat black.
- **Layout**, intake end (where the air is drawn in) to exhaust end (where the HRSG goes):
  - the exciter (a ribbed enamel housing) and the generator (a 16-sided enamel stator with domed end shields, girth bands,
    two steel feet, a finned cooler on top where there's room) with its terminal box (plated in the FE red steel, with a raised door
    panel and a lid) on its front, out to the walkway;
  - the load coupling between two bearing pedestals (steel PLATE), the shaft and coupling turning with the rotor;
  - the inlet plenum (an enamel box with stiffeners) carrying the **filter house** (an enamel box from the plenum to the
    top, reaching back over the coupling and the generator's far end on two steel legs with a cross brace): its face
    toward the intake end is a stack of weather hoods, each an enamel hood over a louvred `VENT` filter face, framed
    round, with stiffeners down its sides;
  - the compressor: a 16-sided enamel casing narrowing from its inlet to its discharge, a stage joint every ~6 px, and its
    horizontal split flange along both sides with bolt heads (`RIVET`) on top;
  - the combustion section: a steel wrapper with flanges, ringed by 8, 10 or 14 combustor cans (steel tubes leaning in
    toward the turbine, each with a cover flange), a **safety-yellow** fuel manifold ring with a pigtail to every cover,
    and the fuel module (a steel cabinet with a louvred side) on the front at the baseplate, its yellow feed rising to the
    ring with a red handwheel;
  - the turbine: a stepped casing (one straight stage casing each, so every facet carries the ramp) in the heat-blued
    Hardened ramp, a flange at every step and both ends, and its split flange;
  - the exhaust diffuser: a steel cone widening to the collector, two stiffener rings, on two legs at the exhaust frame;
  - the exhaust collector: a plated steel (PLATE) box across the whole exhaust end with stiffener angles, its end face a
    flanged frame round the dark (`DEEP`) opening the Hot Exhaust Gas leaves by.
- **Skid:** a baseplate (DECK plates, the girder-flange `STRAP` edge) under it all, 4 px tall; the walkway (a `GRATE` on
  girder stringers, 14 px wide so a player fits between the machine and the rail) along the front from the intake end
  to the collector, with a safety-yellow handrail (posts every block, top and knee rails, a toe board), open in front of
  the fuel module and the terminal box, where their ports go. A wide, low array (room of 10 px or more beside the
  generator) also gets the lube oil module on the back: an enamel cabinet with a louvred end, its reservoir tank on two
  saddles, two pumps and an oil line to the pedestals.
- **Ports:** the exhaust in the middle of the exhaust end, the fuel module and the terminal box on the front's bottom
  row; a nozzle (the PLAIN collar) runs from any port in to the model.
- **Hitbox:** formed, each casing and window collides as the model's pieces in it (NuclearTurbineShapes, voxelized from
  GasTurbineMesh), so the walkway is walked; deep-core parts on a 5×5 or bigger are kept clear by TurbineDeepCollision.
  It's picked as a full block, and the whole array outlines as one box (TurbineOutline).

## Arcforge Furnace Array model
- Formed, the array's 27 casings draw nothing but their port plates (`arcforge_furnace_array/hidden`, the `arcforge:ported`
  loader); collision stays full blocks. ArcforgeFurnaceArrayRenderer draws, from the centre, one compact electric arc
  furnace from ArcforgeFurnaceArrayLayout, built by ArcforgeFurnaceArrayMesh on its own sheet
  `block/arcforge_furnace_array/furnace` (128×736, `tools/arcforge_furnace_array_sheet_gen.py`). A large model ("Large
  model texturing"), a fixed 48 px cube turned with the array's front (u from the back to the front, `ModelFrame.toward`).
- **Sheet:** the Nuclear Steam Turbine's (machine and generator steel, the steel ramps and tones, FE red, the grating), with:
  - safety yellow flat tones at row 24 (x 48–59, as on the HRSG's and Gas Turbine Array's sheets);
  - rows 384–415: the Arcforge Furnace Bricks at 1:1 (`AF_BRICK`, 16×16 at x 0); flat tones at row 384 from x 16, 4 px
    apart: the arc's glow `ARC_WHITE` `#FFF3D6`, `ARC_CORE` `#FFB02E`, `ARC_HOT` `#F07A1A`, `ARC_DIM` `#A8441A`, then
    `REFRACTORY` `#6E4636`, `GRAPHITE_FACE` `#3B3E44`, `COPPER_FACE` `#B26638` and `SLOT_DARK` `#140F0D`;
  - the graphite ramps (`GRAPHITE_RAMPS`, rows 400–407, `#1B1C1F` to `#5A5D63`) and the warm copper ramps (`COPPER_RAMPS`,
    rows 408–415, `#5E2C16` to `#E5A46F`), laid out as the steel `RAMPS` row, for round parts marked `GRAPHITE` or
    `COPPER`. This model has none (its electrodes and copper are boxes in `GRAPHITE_FACE` / `COPPER_FACE`); they're there
    for later round parts;
  - rows 416–735: the grained materials, one 64-row block each (ModelMesh `Steel` COPPER, GRAPHITE, YELLOW, FE_RED, SOOT;
    paints `CU_PLAIN`, `GR_PLAIN`, `Y_PLAIN`, `FE_PLAIN`, `SOOT_PLAIN`): the machine steel's grain field (116×61), edge
    columns (x 116–118) and edge rows (the block's last three rows) recoloured by brightness onto each material's ramp.
- **No flat colours:** every face is plated in grain at 1:1, with its own edges where it's 4 px or more: steel in
  `PLAIN` / `PLATE` / `DECK` / `FOOTING`, the transformer in `GEN_PLAIN`, and copper, graphite, safety yellow, FE red and
  the dark of an opening in their grained materials. The bricks are the Arcforge Furnace Bricks at 1:1. Only the slot's
  glow is a flat tone.
- **Style:** built of a few boxes, as Immersive Engineering's and Mekanism's multiblocks are: no round parts and no small
  detail. Its depth comes from steps and insets (feet, a chamfered body, a proud band, a stepped roof, a recessed door),
  and the game's face shading lights each step.
- **Layout** (x across, the tapping side +x on your right as you face the front):
  - a riveted plinth with a DECK top and a FOOTING foot under each corner;
  - the vessel: a chamfered square (two crossed boxes, so its corners step in), the Arcforge Furnace Bricks at 1:1 below
    a proud steel band at the slag line, riveted PLATE panels above;
  - the roof: a stepped plated lid, and the refractory centre (bricks) across it;
  - three square graphite electrodes in a row across the roof, through copper clamps on a steel beam on two posts;
  - the transformer box (plain generator steel, a lid step, three louvre slats on its side) in the back corner at high x, its FE-red
    terminal box (a darker body and a brighter door) on its back, and a copper busbar up the back corner and over to the
    beam's end;
  - the front: the slag door (a frame of steel posts, a brick sill, the opening dark to its back, the door raised over it
    but for the slot) and the charging chute (a riveted hopper with its dark throat on a trunk into the roof) above it;
  - the tapping side: the spout from the vessel, a refractory-floored launder, and a box ladle with its rim and dark metal;
  - the oxygen side: the safety-yellow valve with a red handwheel, the lance into the band and the line down to the plinth;
  - the fume duct: a square duct up out of the roof at the back left, then back to the back's top edge, with a flange
    round its dark throat.
- **Glow:** only the slag door's slot, drawn full-bright while the arc burns (three flicker steps up close, steady further
  off, none past the still-parts distance). The casings give off no light, so the rest of the model keeps the world's
  light.
- **Ports:** Input at the chute, By-product at the slag door, Output at the ladle, Energy at the terminal box, an Oxygen
  spot at the valve; a nozzle (the PLAIN collar) runs from any port in to the model.
- **Loose casing** (`block/arcforge_furnace_array/casing`): the Arcforge Furnace Bricks framed in the array casings' steel
  edge (the Induction Furnace Array casing's frame and corner rivets), a 1 px shadow where the bricks meet it. The item
  uses the casing.

## Electrolyzing Array model
- Formed, the array's 27 casings draw nothing but their port plates (`electrolyzing_array/hidden`, the `arcforge:ported`
  loader); collision stays full blocks. ElectrolyzingArrayRenderer draws, from the centre, the model from
  ElectrolyzingArrayLayout, built by ElectrolyzingArrayMesh on its own sheet `block/electrolyzing_array/electrolyzer`
  (128×960, `tools/electrolyzing_array_sheet_gen.py`). A large model ("Large model texturing"), a fixed 48 px cube turned
  with the array's front (u from the back to the front, `ModelFrame.toward`).
- **Form: one solid machine filling its cube,** as Mekanism's large machines and Immersive Engineering's multiblocks are
  built. Its depth comes from stepped tiers, recesses and parts set into it, never from parts standing apart with empty
  space between them. Keep it calm: big plain plates and a handful of focal details. (A first version as a skid of
  separate vessels, pipes and a pump read as too busy and too empty, and was replaced.)
- **Sheet:** the Arcforge Furnace Array's (rows 0–735: machine and generator steel, the steel ramps and tones, the screen
  module, FE red, safety yellow, and its grained copper, graphite, yellow, FE red and soot), with:
  - rows 736–927: three more grained materials, one 64-row block each, made as the furnace's (ModelMesh `Steel` PORCELAIN,
    H2_BLUE, NEUTRAL; paints `PO_PLAIN`, `H2_PLAIN`, `MK_PLAIN`): porcelain `#5E5A52 … #F0EEE7` (the busbars' bushings),
    hydrogen's pale blue `#2F4A66 … #C6E2F1` (its holder's marker band) and a neutral pale grey `#5A5C60 … #E6E7E9` (the
    other holder's marker band, tinted in code by the gas its tank holds: rule "parts tinted in code use neutral greys");
  - rows 928–951: their ramps (`PO_RAMPS`, `H2_RAMPS`, `MK_RAMPS`), laid out as the steel `RAMPS` row (unused by this
    model, which has no round parts; kept for others);
  - row 952, x 0–15: their flat tones (fallbacks off a large model) and `BUBBLE` `#EEF6FA`.
- **No flat colours:** every face is plated in grain at 1:1, with its own edges where it's 4 px or more. Only the bubbles
  (1 px) are a flat tone. Rivets only where they mean something (the stack's end plates, the rectifier); the plinth,
  cell groups and holders are plain plates.
- **Layout** (x across, +x on your right as you face the front):
  - the toe (3 px in), and the plinth over the whole footprint, 14 px tall, 1 px in from the cube's faces, a DECK top; a
    raised access panel on its front right of the drain bay, and the Energy bay's FE-red terminal panel on its back;
  - the body on it, 2 px in from the cube's faces, in two rows;
  - the cell stack across the front, from the plinth to 38 px: riveted end plates 2 px wide at each side, a pixel proud
    on the front and top; three generator-steel ribs (1.5 px, half a pixel proud) splitting it into four cell groups, the
    middle one split round the window's frame; the inspection window in the middle of its front, a plain frame half a
    pixel proud round an opening recessed 2.5 px, its back `SOOT_PLAIN`, the glass at 1:1;
  - on the stack's top: two copper busbars across (`CU_PLAIN`) on porcelain bushings at each end, through the terminal
    box (riveted generator steel, an FE-red band round its top, a lid step);
  - at the back: the hydrogen holder (left, to 45 px), the secondary gas's holder (middle, to 43 px) and the rectifier
    cabinet (right, to 46 px), 2 px apart. Each holder: a plain box, a stepped cap (its gas bay sits on it), a marker
    band half a pixel proud all round near its top (seen over the stack from the front), and a sight strip down its back
    (a housing a pixel proud, an opening recessed 1.5 px, a dark back, the glass). The rectifier: riveted generator
    steel, a lid step, louvre slats down its outer side, a bezel round its status screen on its front over the stack.
- **Bays:** Input on the plinth's left side, Energy at the terminal panel (plinth, back), Hydrogen and the secondary gas
  on the holders' caps (top), Output on the plinth's front under the window. A bay with a port gets the PLAIN collar
  from the port in to the part; a bay without one shows its bare blind flange (a plain 8 px plate, up to 1 px proud).
- **Running (drawn by the renderer):** the screen full-bright (`M_SCREEN`); the electrolyte behind the window and both
  sight strips in the input fluid's own texture and tint, its level following the input tank (and sloshing a little up
  close); bubbles (`BUBBLE`, 1 px) rising through all three; a faint white wisp (cloud particles) from a holder's cap
  while its gas vents. Past the simple-parts distance the bubbles and the slosh stop; past the still-parts distance the
  screen isn't drawn.
- **Loose casing** (`block/electrolyzing_array/casing`): the Chemical Reactor Array casing's frame round its recess onto a
  small electrolysis cell: dark air over water (`#3F6FAE`, its surface line `#6F9CC2`), two copper electrodes standing in
  it (`#C67A3C` lit, `#92502A` in shade) and three `#DCE8EE` bubbles between them. The item uses the casing.

## Lithium and the Battery Array
- **Spodumene** follows the ore method: Cody's green ore (as for fluorite, without the alternate purple clusters), his green
  raw item and green raw block, and his dust, all mapped by brightness onto a pale mint "hiddenite" ramp
  `#3E5A48 #76A088 #B4D8C0 #EEFFF4`, so it reads apart from fluorite (purple) and halite (pinkish). Spodumene Ore and
  Deepslate Spodumene Ore are overlays on vanilla stone and deepslate.
- **Lithium Brine:** Ethanol's frames recoloured by brightness onto a pale mint-teal `#4E7C70 → #EAF6F0`, a little more
  opaque (as Brine); fog `#B8DCCC`.
- **Lithium Hydroxide:** the dust texture recoloured onto a lavender-tinted white `#6E6880 #A29CB4 #CAC6D8 #E8E6F0 #FFFFFF`
  (cooler than Salt). **Graphite:** Cody's coke lump recoloured by rank onto graphite grey `#0C0D0F → #BCC2CA`; the
  **Block of Graphite** is the Coal Coke Block mapped tone for tone onto `#2A2D33 #3A3E46 #4E535C #666C76`.
  **Cell Separator:** the Plastic Sheet recoloured onto a milky white `#8A96A2 → #FFFFFF`.
- **LFP Cathode / Graphite Anode:** an electrode sheet (x3..12, y4..14) with a bare-foil top row and a tab (x5..8) up to
  y1, in a `#0C0D0F` outline: the coating lit on its top row and left column, a step darker right of x9, a shade bottom
  row and right column, one glint. Cathode: slate LFP `#7A8496 #566074 #465064 #2E3646` on an aluminium tab; anode:
  graphite `#6A707A #3E434C #30343B #1E2126` on a copper tab (the Tempered row).
- **Battery Array** (`block/battery_array/`), connected (ConnectedModel "battery_array": the digester's solid skin, rims on
  the outer edges only). It's solid, not a skin: casings keep their faces and beams toward their windows, so the glass
  shows the cells inside and never the inside of a casing; the formed Pressure Glass counts the array as its structure
  and draws no beam against it. Under "Large model texturing", painted by `tools/battery_array_texture_gen.py` (which
  reuses the Firebox Array's and the Carbonizer's generators): the steel's brushed grain everywhere, no lit / shade split,
  every strap, lip, band and terminal stepped by the grain.
  - `plate` (walls) and `top` (roof and floor) come in four grain versions (`name`, `name_v1`…`_v3`), listed by the formed
    models as `base_v<k>` / `top_v<k>` and picked per block by position. `beam`: its own grained 2 px beam (rows 0 / 1 at
    120 / 92) with the column beam's soft shadow (`beam_shadow`).
  - `plate`: two 1 px rivets, the insulated FE busbar (row 4 deep; rows 5-6 the red sheath, `#8E231C` face over `#5A1712`
    shade; row 7 a lit lip) with a copper clamp every 8 px (x 3-4 and 11-12, the Tempered ramp, wrapping the deep row and
    the lip), and the Firebox Array's riveted bottom strap (rows 13-15).
  - `top`: the cells' tops: a copper series busbar (rows 7-8, `#E0A062` over `#AE6632`, a deep row over it and a shade row
    under it) right across, so it runs on from block to block; on it each cell's two 4x4 rounded terminal caps, + in FE
    red at x 3 and - in graphite at x 9, lit top and left, shaded bottom and right, each with a deep shadow pixel; corner
    rivets.
  - `gauge_0`…`gauge_4` (32x32): the controller's charge gauge, drawn by ConnectedModel centred on the formed controller
    (its block and half of each block round it, as the Firebox Array's mouth; picked by CHARGE). A square recess
    (x and rows 2-29, 28 px, centred on the controller both ways) with a deep outline, a 2 px hazard frame (`#E0B020` / `#1A1A1A` diagonal stripes), inverted lips and a dark
    steel floor; in it a battery (casing x 12-19, rows 8-24, lit top and left, a nub on row 7, `#3A100C` inside) whose four
    cells (3 rows each) light from the bottom (`#FF8577` top row and left column, `#E5483C`; unlit `#8E231C` / `#5A1712`),
    between two lightning bolts (safety yellow `#F2C94C` / `#E0B020` / `#9A6F0E`; `#4A3A14` when empty). Clear elsewhere.
  - `controller_0`…`controller_4`: the formed controller's own face behind the gauge, the plate. `controller_unformed`: a
    small dark battery in a recess on the plate, in the loose frame. `casing` / `casing_top`: the plate and the top in
    the Firebox Array's bevelled frame.
- **Lithium Cells** (`block/lithium_cell/<tier>_<0-4>`, `<tier>_top`): the single-block casing with a 2-row tier band (top /
  front tones, rim highlight at the left end) on rows 2–3, two side rivets, and a recessed window (x5..10, y5..13) of
  four bars lit from the bottom as above, all a formed array's cells showing its fill. The top is a tier plate with two
  3×3 terminals, FE red (+) and steel (−).
- **Power Regulators** (`block/power_regulator/<tier>`, `_on`, `_top`): the casing with a 3-slat vent recess (x3..12,
  y2..9), a 2×2 status lamp under it (dark teal `#2F6E68` loose, status cyan `#B8F2EA` / `#5FD4C4` in a formed array)
  and the tier band on rows 12–13; the top is a riveted casing with a 6×6 tier plate.
- Ports `block/port/energy_input` (the input plate) and `energy_output` (the output plate) carry the FE chip
  (`#E5483C` / `#8E231C`); `lithium_brine` is the output plate with a mint chip (`#B4D8C0` / `#5E8C78`).
- Ports-tab face icons (`widget/arcforge/face_<mode>`, as `face_gas_output`): the output frame (`#F5B574` lit /
  `#9E5A1C` dark) or the input frame (`#7FB3F0` / `#2A5A99`) round the resource's colour: Energy Input (input frame, FE
  red), Energy Output (output frame, FE red), Lithium Brine (mint), and Brine, Salt and Water, which had none.
- GUIs: the Battery Array's is the Energy Cell's panel stretched to 186 tall (the inventory 20 px lower), a 16×72 gauge
  recess at (8,17) holding the Energy Cell's FE bars (`container/battery_array/energy_fill`, 14×70) and the house screen
  recess (30,17)–(168,89). The Thermal Evaporator's gains a 43×4 `#0E0E0E` track at (76,46) for its by-product bar
  (`byproduct_fill`: flat mint `#CEE6DC` / `#8CB8A8` / `#4E7C70`). The Chemical Reactor's two input slots become three
  touching slots at y 16/34/52.

## Renewable coal
- **Bio-Coal:** Cody's coke lump (as Coal Coke) recoloured by rank onto a warm brown-black hydrochar ramp
  `#140E0A #22180F #2F2116 #3E2C1D #4D3726 #5E4430 #70523A #866448` (the ramp's top tone `#9C785A` left out so it stays
  dark and coal-like); the **Block of Bio-Coal** is the Coal Coke Block mapped tone for tone onto
  `#140E0A #22180F #2F2116 #4D3726`. Brown against coal's black and coke's grey.
- **Range Upgrade:** the upgrade card (Speed's) with its accent strip recoloured lime (`#2F6E2A #7CD45F #D4F7C2` for
  Speed's `#1F6E66 #5FD4C4 #B8F2EA`) and the glyph cleared to the card body and redrawn as four corner brackets
  (x4..11, y5..11, lit `#D4F7C2` on the top-left pixels) round a 2 px dot.
- **Tree Cutter** (single-block casing; input on top, output underneath, energy at the back): the Vulcanizer's top and
  bottom, the Block Breaker's energy back and side. The front is a 12×12 recess (x2..13, y2..13: `#16181B` top and left
  edge, `#727982` bottom and right, `#383C42` corners) holding a circular saw: a hub (r 1.2, `#383C42`, Heat-row orange
  `#F26A16` when on) in a rivet ring, a steel disc (r 3.6, `#9AA0A8` lit top-left / `#7E848C`) and 8 teeth to r 4.9
  (`#B4BAC0` / `#959DA6`), over a hazard stripe on row 12 (`#E0B020` / `#1A1A1A` in pairs). `_on` is 4 frames
  (frametime 1) with the blade turned 22.5° each (a tooth pitch is 45°, so it loops) and the hub lit.
- **Hydrothermal Carbonizer** (single-block casing; input on top, output underneath, heat at the back: all the
  Vulcanizer's faces). The front is a riveted pressure-vessel window (frame x2..13, y1..10, `#575D65` lit edge, `#2B2F34` shade,
  four rivets) holding water (`#7FB3F0` surface row, `#4A8FE0` body, `#3A76C0` right column) over a two-row biomass bed
  (`#3E2C1D` / `#2F2116` cold), and a 4×3 gauge recess (x6..9, y11..13, `#16181B`) with a white pivot and a needle.
  `_on` is 4 frames (frametime 5): the bed glows in the Heat row (`#C73A0E` / `#7A1B0A`, shifting a column a frame), two
  bubbles `#DCE8EE` rise through the water, and the needle swings up and turns orange.
- GUIs (cut from existing backgrounds):
  - **Tree Cutter:** the Block Breaker's with its progress track painted out, three touching blue input slots (the
    Chemical Reactor's slot frame) at (29,17), (47,17), (65,17) for saplings and one at (29,39) for Bone Meal; the 3×3
    output grid and energy gauge stay. Its sprites are the Block Breaker's (`energy_bar`, LEDs) plus two ghosts drawn
    like the others (white, alpha 0x37 body / 0x69 edge): `ghost_sapling` (a sapling's crown on a stem) and
    `ghost_bone_meal` (a heap).
  - **Hydrothermal Carbonizer:** the Grain Dryer's with its tank frame copied to x 138 for the returned water and the
    heat track cut short of it; the heat buffer, tank, heat bar, min-temperature tick and LED sprites are the Grain
    Dryer's.

## Carbon capture
- **Faces from parts.** The three machines' plain and port faces are built, not hand-painted: the single-block casing (split
  face, 1 px bevels, four rivets with their inward shadows) with the 8×8 port plate cut from `block/port/<mode>` (rows and
  columns 0,1,2,3,6,7,8,9 of the 10×10) at x/y 4..11 on each face the default side configuration gives a mode, its 2×2
  chip in the resource's tones (lit top-left, mid, mid, dark): Carbon Dioxide `#DCE2E8 #B4BCC4 #7E868E`, Carbon Dust
  `#5A5E64 #3A3D42 #1E2023`, fuel (the item input brown) `#8A7A64 #4E3018 #2B1A0E`, ash `#B3AEA7 #86817C #55524E`, Syngas
  `#F4E6CC #E2CCA4 #A8916A`, oils `#F2D27A #C8902A #7A5214`, FE `#FF8577 #E5483C #8E231C`. Plain sides are the Vulcanizer's
  vented side; heat backs and bottoms are the Vulcanizer's and the Haber Reactor's heat faces.
- **Carbon Reclaimer** (top input, bottom output, back FE, both sides vented): the front is a reaction window (recess
  x3..12, y2..11) of Carbon Dioxide haze (`#7E868E` top two rows, `#6E767E` below) with a zig-zag heating coil across rows
  5–6 (cold `#2B2F34` / `#16181B`) over a carbon bed (`#4A4E54` lit row, `#2A2C30` body, two `#1E2023` pits). `_on` is
  4 frames (frametime 4): the coil in the Heat row (`#F26A16`, a `#FFB02E` glint stepping along) and two motes of carbon
  falling onto the bed.
- **Gasifier** (top input, bottom output, right Syngas, back heat, left vented): a gauge recess (x5..10, y2..5) over a
  grated firebox door (recess x3..12, y6..12): furnace brick inside (`#2B211B` / `#3A2C23`), a cold fuel bed
  (`#3E3A36` / `#2B2826`) on its bottom two rows, and two `#2B2F34` grate bars at x6 and x9. `_on` is 4 frames
  (frametime 3): the box glows (`#7A1B0A` / `#C73A0E`), the bed burns (`#F26A16` with a `#FFB02E` ember stepping along),
  three flame tips rise and fall between the bars, and the gauge needle turns orange.
- **Fischer-Tropsch Reactor** (top input, bottom heat, left output, back FE, right vented): a tall window (recess x3..12,
  y2..12) of warm Syngas haze (`#8A7E68` / `#76694F`) over three strata (Naphtha `#E8D68A`, Light Oil `#C8902A`, Heavy
  Oil `#5A3A18`), with three 1 px catalyst tubes (x5, 8, 11) from a `#727982` cap down into them (`#959DA6` above the
  strata, `#575D65` in them). `_on` is 4 frames (frametime 4): the tubes a step lighter and two Syngas bubbles
  (`#F4E6CC`) rising between them.
- **Syngas** is a gas: the steam texture tinted a warm pale tan `#E2CCA4` (fog the same), set apart from the cool gases and
  Biogas's olive. No new item textures.
- GUIs (cut from existing backgrounds):
  - **Carbon Reclaimer:** the Hydrothermal Carbonizer's arrow and result frame, with the Haber Reactor's FE gauge and two
    tanks on the left and its last tank on the right; the heat track painted out.
  - **Gasifier:** the Hydrothermal Carbonizer's background as it is (steam tank, fuel slot, arrow, ash frame, Syngas tank,
    heat buffer, heat track). Sprites the Hydrothermal Carbonizer's, plus the Combustion Plant's ghost coal.
  - **Fischer-Tropsch Reactor:** 176×186 (inventory 104 down): the Haber Reactor's with its inventory moved 20 down and a
    plain row added; FE gauge and Syngas tank on the left, the catalyst slot (the Chemical Reactor's blue frame) at
    (43,34), the arrow at (63,34), four tank frames at x 88/104/120/136, the buffer frame at 156, and a 158 px heat track
    at (9,88) with ticks at both ends of the window. `ghost_dust`: a heap, drawn like the other ghosts (white, alpha 0x37
    body / 0x69 edge).

## Sifter, Diamond Press and biogas sulfur
- **Faces** are built like the carbon-capture machines' (casing + 8×8 port plates at the default modes, chips in the
  resource's tones): gravel `#9A948E #6E6A66 #45423F`, dust `#C9C4BE #8E8984 #5C5854`, Graphite `#7E858F #4E535C #2A2D33`,
  diamond `#D4FFF8 #6AD2EE #2E96B6`. Plain sides are the Vulcanizer's vented side; the Diamond Press's heat face (left) is
  the Vulcanizer's heat back.
- **Sifter** (top input, bottom output, back FE): a recess (x2..13, y2..12) holding a vibrating screen: a gravel bed of
  2 px pebbles in the three gravel tones (rows 4–6) riding on a steel rail with wire knots every other pixel (row 7,
  `#959DA6` / `#575D65`), and a dust tray on a lit lip (row 11) with two small heaps of finds (dust greys, a copper
  `#C98244` fleck). `_on` is 4 frames (frametime 2): the bed and the rail shake a pixel right, back, left, and dust
  falls through the mesh.
- **Diamond Press** (Hardened; top input, bottom output, left heat, back FE): a recess (x2..13, y2..11) with a tungsten
  ram (a shank and a wide head, `#1C1F24 → #B4BBC2`) over a Graphite puck and a bed anvil (face, waist, foot); under the
  recess the Hardened tier band (row 12 `#A476DA` with a `#CEAAF2` end, row 13 `#7042A4`). `_on` is 4 frames (frametime
  4): the ram comes down a pixel, both anvil faces glow in the Heat row while it presses, and the puck comes out as a
  diamond glint.
- **Sifter Meshes** (items, `#0C0D0F` outline): a 2 px square frame (lit top/left, dark bottom/right, lit corner rivets)
  round a wire grid every 3 px (x/y 5, 8, 11) with lit crossings and open (transparent) gaps, in the metal's ramp:
  Steel the Steel Rod's `#212427 → #A8AFB6`, Invar the Invar Ingot's `#343731 → #BCC2B4`, Tungsten metal
  `#1C1F24 → #B4BBC2`. Garnet is the same drawing on a muted pyrope, `#120A0C` outline and `#241016 #5A1E2A #7A2838
  #9C3A4A #C86A78` (the Garnet item's full ramp is too loud beside the other meshes; this keeps it in their family and
  still reads red).
- **Deepslate Gravel** (natural, vanilla texture language): wrap-around pebbles (a seeded Voronoi of 18 stones), each a
  flat tone of the deepslate ramp `#1C1C22 #29292F #35353C #42424A #505058 #5E5E67 #6E6E78` with a lit top/left rim two
  steps up and a bottom/right rim a step down, and dark `#1C1C22` gaps between stones. It tiles seamlessly.
- **Sulfur port** (`block/port/sulfur`) and Ports-tab icon (`face_sulfur`): the Salt ones with a sulfur chip
  (`#F2E46A` / `#D2BE3A`; the icon's fill `#E6D24E`).
- GUIs: the **Sifter** is the Metal Press's background with its result frame swapped for two rows of the Block Breaker's
  output grid at (101,25) (the die frame holds the mesh); ghosts `ghost_mesh` (a framed grid) and `ghost_gravel` (a heap).
  The **Diamond Press** is the Hydrothermal Carbonizer's with the Haber Reactor's FE gauge in place of the left tank and
  the right tank painted out; `ghost_graphite`. The **Biogas Digester** gains a sulfur slot (its Digestate frame) at
  (117,43).

## Plates, gears and rods
- Every plate and gear (steel, copper, silver, nickel, tungsten, invar) is Cody's plate or gear, with
  every pixel kept. His screenshots were sampled on their pixel grids (the plate a clean 24x, the gear a resampled ~7x),
  quantised into 6 brightness levels, and recoloured by level onto the metal's 5-tone item ramp, with a sixth tone
  (the darkest ×0.72) for his own tonal outline: no `#0C0D0F` black.
  - Plates are painted soft (the gears and rods keep the full ramp): levels 0-5 are outline, tone 1, tone 2, halfway
    from 2 to 3, tone 3, and 60% of the way from 3 to 4. The centre reads a step lighter than the rim, never the
    highlight tone.
  - Arcite-Tungsten Composite is the tungsten plate with two arcite fibres laid across it (slope 1/2): `#B8F0FF` with
    a `#E8FCFF` glint every third pixel, over a `#2E3338` groove row.
  - Steel `#2E3237 #484C54 #5C646C #747880 #A8AFB6`; copper `#8A4822 #AE6632 #C98244 #E0A062 #F6C898`;
    silver `#4B5663 #5E6C7C #98A8BA #CAD8E6 #FFFFFF`; nickel `#584E2B #6E6236 #AFA26A #DDD29C #FFF9DC`;
    tungsten `#25292D #2E3338 #545B63 #7C848D #B4BBC2`; invar `#4A4E46 #5C6258 #8E9588 #BCC2B4 #E6EADE`.
  - A new metal's plate or gear uses the same level maps (`plate_levels` / `gear_levels`) on its own ramp.
- Rods follow the plate and gear: a 6-level map (`rod_levels`) painted on the same tones, with no `#0C0D0F` black.
  A 4 px diagonal body (bottom-left to top-right) between a tonal outline: the upper-left edge on tone 1, the
  lower-right edge on the darker outline tone. Across the body: highlight (5/4), bright (4/3), mid (3/2), shade (2/1),
  varied row by row for the same grain as the plate. The top end is a lit cut face; the bottom end sits in shadow.
- Every metal with a plate also gets a gear and a rod.
- The Metal Press dies engrave the part they press, in the die's face (x/y 3..12): the plate's silhouette, a 10 px gear
  (eight teeth round a ring, a 2×2 hole) and the rod's diagonal, each a `#2E3237` floor with a `#0C0D0F` shadow along its
  top edge and a `#5C646C` lit lip under its bottom edge. The coloured strip at the bottom stays.

## Heat Pipe and the "Limited by connections" line
- **Heat Pipe** (`block/heat_pipe/`): a UV-unwrapped 32×32 sheet `pipe` (1 texel per px, UVs in half-units) and a
  tinted `core`. The model runs along Z (its negative end north) and the blockstate turns it for X (y 90/270) and Y
  (x 90/270): `body` (a 12×12 jacket, 2..14, and a 6×6 core, 5..11, end to end) and `cap` (a 16×16 plate 3 px thick at
  a pipe end, against the port). Only the ends are flanged: between the blocks of a pipe the jacket runs on unbroken, so
  a pipe reads as one length.
  - Jacket strip (x 0–15, y 0–11), along the pipe: `#727982` lit edge, `#575D65`, two rows of `#474C53` face, the window
    band as a recess (a `#16181B` top lip, 2 clear rows, a `#727982` lower lip), two rows of `#40454C`, then `#2B2F34`
    and `#16181B`. All four long faces share it (up and down turned 90°).
  - Cap ring (x 0–15, y 12–27), the cap's inner face: the house bevel 2 px wide round a hidden `#2B2F34` middle. Cap sides (x 16–18): `#727982`, `#474C53` with a `#959DA6` bolt head
    and its `#2B2F34` shadow every 4 px, `#2B2F34`.
  - Cap face (x 16–31, y 16–31): the single-block casing (bevel, split face at x 10, four rivets with inward shadows)
    with a recessed 4×4 plug in the middle.
  - `core` is neutral grey for the tint (rows 2–3, the ones the window shows: `#FFFFFF` over `#D2D2D2`; the rest
    `#B4B4B4`), full-bright (`block_light` 15) and unshaded. HeatPipeTint colours it by the temperature carried with the
    Thermodynamic Conduits' heat ramp (`#9A2A18` at 100°C, `#E0461A`, `#FF8A2A`, `#FFD35A`, `#FFF4D6` at 1,500°C) and
    `#2B2F34` while it carries nothing. The item shows it at `#E0461A`.
- **"Limited by connections"** (every heat, FE or steam producer's GUI): one line in warning yellow `#FFD24A` in place of
  the inventory label, scaled down to fit the 160 px between the margins (to 2/3 at most; past that the short form
  "Limited: ..." is used). Jade shows the same line in the same colour.

## Industrial Water Intake
- **Casing** (`block/water_intake/casing`): the single-block casing (broad shading, bevel, four rivets) with a recessed
  intake grille: two `#575D65` slats with `#16181B` shadows over water (`#2C4FA6` top, `#3A76C0` bottom) and one
  `#4A8FE0` glint.
- **Formed** (`block/water_intake/formed`, `formed_on`; models `formed` / `formed_active` on the centre block): one
  UV-unwrapped 128×128 sheet, 1 texel per px. Every
  large face (skid top, walls, lid, motor-housing top, junction-box top, and the faces between the housing's
  ribs) uses broad shading (see rule 2). A 48×4 skid (edges the 4-row strip,
  top the broad-shaded wall plate, underside the intake strainer: `#16181B` with a `#383C42` bar every 4 px in a bevel), a 42×28
  pump house set in 3 px (walls: the broad-shaded wall plate with a riveted strap across rows 5–7 and an intake louvre band near the
  bottom: a recess with a slat every 3 rows), a 44×44 lid with a seam, and low, flat roof equipment (nothing tall or
  round sticks up): a 32×6×14 motor housing lying along the front half (long sides broad-shaded between cooling ribs, a
  `#575D65` column and a `#16181B` column every 3 px, under a `#727982` top row; ends the edge strip; top the broad-shaded wall plate),
  a 6×6 discharge header across the full width behind it (lit-to-deepest rows, flange bands at the ends and middle) and
  a small 10×4×6 junction box. The front's sight glass (a 17×7 recess) shows still water
  (`#2C4FA6` / `#1C2E44`) idle and, in `formed_on`, `#4A8FE0` with a `#7FB3F0` top row and diagonal flow streaks on a
  fixed pitch, a `#3A76C0` right column, and a lit status lamp beside it.
- **GUI** (`gui/container/water_intake.png`): the Condenser Array's frame with the Electric Pump's 10-wide FE gauge on
  the left; its sprites are the Electric Pump's.

## Wired Machine Link and Link Conduit
- **Link Conduit** (`block/link_conduit/*`, multipart `link_conduit`): a thin 4×4 cable. A centre node (a 4×4 bevelled steel
  clamp: `#727982` top/left, `#474C53` face, `#16181B` bottom/right), an arm per joined side, and at a plugged end the
  Wired Machine Link port plate (10×10, 1.5 px thick, `#575D65` / `#2B2F34` / `#383C42` edges). The jacket (`jacket`, along the
  cable) is a `#727982` lit row, a 2 px slot open onto the core, and a `#2B2F34` dark row, with a steel clamp band
  (`#959DA6` / `#575D65` / `#383C42` / `#16181B`) every 8 px. The Iolite core (a 3×3 element inside) shows through the slot:
  unlit `#3C298A` / `#2E1660` / `#1E0E3E`; while the link is live (`arm_on`) `#4A3CB4` / `#7C9CEC` / `#3C298A` and emissive.
  Arms point north and are turned by the blockstate (y for sides, x 270 up, x 90 down).
- **Wired Machine Link** (`block/wired_machine_link/*`, models `wired_machine_link` / `_on`, `arcforge:ported`): the machine
  casing (split face, bevel, four rivets) with a Link-row Iolite inlay at the middle of each edge (`#636CD0` over
  `#4A3CB4` top and left, `#3C298A` over `#2E1660` bottom and right), outside the 10×10 port plate, so a set face shows
  the usual port plate for its mode in the middle. The front has a status screen: an 8×6 recess (deepest top/left lip,
  lit bottom/right lip) at x4–11, y4–9; off, `#1E0E3E` glass with a `#2E1660` line; linked, `#3C298A` glass, a `#4A3CB4`
  top row and a flat `#7C9CEC` pulse line, emissive (`screen_on`). A port set on the front draws over the screen.
- **GUI** (`gui/container/wired_machine_link.png`, 176×126): the house frame, one screen recess (7,17)-(168,60) for the
  read-out (machine name, cable face and length, status LED and line), and below it the face grid drawn from the
  `face_<mode>` icons in the Sides tab's cross, with a wrapped hint to its right.
- **Iolite** (`block/ore/iolite_ore`, `block/iolite_block`, `item/iolite_crystal`, `item/iolite_dust`): see Natural
  materials (the ore on End Stone, the crystal's own shape).

## Redstone filter and Redstone Link
- **Conduit Filter redstone pip** (`tools/redstone_filter_pip_gen.py`):
  - on the conduit, `block/conduit/filter_pip_open` / `_closed` (sheet `block/conduit/filter_pip`, 4×4): a 2×0.5×1 bump on
    the sleeve's top beside its LED (x 9.5–11.5, z 2.75–3.75 as built facing north), turned with the sleeve. Open: the FE
    red's `#FF8577` / `#E5483C` top over `#E5483C` / `#8E231C` sides, emissive; closed: `#8E231C` / `#4A120E`, dark.
    The LED keeps its grey / green / red meaning; a gate (no entries) shows the grey LED with the pip.
  - on the item, `item/conduit_filter_pip` as `layer1` over each look (`item/conduit_filter{,_allow,_deny}_redstone`,
    picked by the `arcforge:filter_redstone` property): a 2×1 LED at x 10–11, row 11 (`#FF8577` / `#8E231C`), the list
    LED's size, at the other end of the strip.
- **GUI:** the filter's fourth toggle uses the machines' redstone icons (`widget/redstone_ignore`, `_high`, `_low`); the
  summary beside the buttons is one setting a line.
- **Redstone Link** (`tools/redstone_link_gen.py`; sheet `block/redstone_link/link.png`, 32×32, UV-unwrapped at 1 texel
  per px, models `redstone_link/{receiver,sender}{,_on}`): built on the floor with its antenna toward +z and turned as a
  lever is (on a wall the antenna stands at the top).
  - A 10×10 steel plate, 2 px (`#575D65` over `#2B2F34` sides), and a 2 px rim on it, 1 px high, round a recessed 6×6
    face panel (3 px deep in all): the rim's top has the 1 px bevel (`#727982` top/left, `#2B2F34` / `#16181B`
    bottom/right), the split face and a `#959DA6` rivet in each corner; its inner walls are shadowed on the far and left
    sides and lit on the near and right (a recess).
  - The panel: the Link row's unlit glass `#1E0E3E` with a `#2E1660` line under its top and left lips, and an arrow in
    the Link purple (`#636CD0`, its top-left pixels `#7C9CEC`, its right column `#4A3CB4`): toward the antenna (outward)
    on a Sender, away from it (inward) on a Receiver.
  - The antenna: a 1 px rod (`#959DA6` lit faces, `#575D65` shaded) 5 px up from the rim's far edge, with a 2×2×2 tip:
    `#8E231C` / `#4A120E` while the signal is 0, lit redstone red `#FF8577` / `#E5483C` / `#8E231C` (emissive) while it
    sends or receives one.
  - The item is the Receiver, unlit.
- **Link GUI** (`gui/container/redstone_link.png`, 176×166, `tools/redstone_link_gui_gen.py`): the house frame (the
  Quantum Tunnel's rows) with three recesses: the name field (7,29)–(100,45), the channel list (7,51)–(169,108, five rows
  of 11) and a two-line read-out (7,112)–(169,137). The padlock toggle, Create, the mode button and Delete are house
  buttons; the signal reads in `#FF8577` when above 0.

## Carbonizer
Its block textures follow "Large model texturing" (`tools/carbonizer_texture_gen.py`), in block models, since each block of
a Carbonizer has its own model (CarbonizerBlock's row, half and depth):
- **Sides, back and roof** (`casing_<mask>`, `top_<mask>`): each face of the structure is one riveted plate. A block's mask
  (1 top, 2 right, 4 bottom, 8 left) says which of its edges are the face's outer edges; only those get the plate's 1 px
  lit top / left or dark bottom / right edge and its row of 2×2 rivets (every 4 px, carrying on from block to block, a
  corner head 2 px in at each end), so no seam runs along the block lines inside a face. The field is the machine steel's
  brushed grain (tones 63–72) with no lit / shade split.
  - The walls keep the original casing's ribs, which section them every 8 px: a 2 px groove (x 3–4, 11–12) and its lit
    crest (x 5, 13), a small bolt between them at (7, 3) and (7, 11). On a ribbed wall the rivets run only along its top
    and bottom edges, in the flat between the ribs (x 0 and 8).
  - Every roof block keeps its louvred vent, as the original did (x 4–11, y 4–11: shadowed top and left lips, lit bottom
    and right lips, three slats).
  - Nothing is a flat line: the ribs, the vents' lips and slats, the door jambs and lips and every steel tone of the door
    leaves carry a step of the same grain (0.6–1.2 of the field's). The back of a long Carbonizer is
  one plate wider than 64 px: splitting it every 4 chambers would need the slice index in the block state.
- **Chamber fronts** (`front<3>_<top|middle|bottom>_<idle|lit>`): each chamber's front is its own plate (lit left and top
  edges, dark right and bottom edges, the darkest seam to the next chamber) round the recessed door opening (x 4–11; its
  jamb and lintel deep, its right and bottom lips lit). Inside, idle: soot `#0E0A08 … #1A140F` in the grain, an ash bed
  (`#140C0B … #201712`) with two `#5A1E14` embers in the bottom block. Lit: the red-hot refractory `#4E0D05 #560F06
  #5E1107 #661308` in the grain, shadowed `#3C0904` down its left side and under the lintel, lit `#74190A` down its right
  side, under the original flames (`tools/carbonizer_sources/*_flames.png`, 8 frames, frametime 2); the right lip glows
  `#7A3A1A`.
- **Doors** (`door<3>_<piece>`, CarbonizerDoorRenderer): the original leaves (`tools/carbonizer_sources/door*.png`) with
  the grain laid over every steel pixel: a full step on their panels, a softer one on their edges, frames and bands; the
  highlights and the red viewport keep their tones.
- **No repeat:** every texture but the doors comes in four versions (`name`, `name_v1` … `_v3`), each a different window
  of the grain, with the models to match (`<model>_v<k>`). The blockstate's `"grain_variants": 4` has PortedModel pick
  one per block from a hash of its position, so it's the same every frame and every load.

## Crude oil and the oilfield
- **Fluids** (`block/fluid/<name>_still` / `_flow`, each keeping its source's `.mcmeta`): re-toned by rank from an
  existing fluid's frames, never repainted, so they move like their source.
  - Crude Oil: Heavy Oil's frames on a warm black with a faint brown-grey sheen (`#0D0C0B #131210 #1A1815 #2E2A25`; the
    flow adds `#0A0908` and the sheen up to `#4C443A`). Thick and slow: frametime 8 still, 5 flowing, since caverns
    and surface seeps show it as a block. Its fog is near-black.
  - Bitumen: Heavy Oil's frames on a cold blue-black (`#060607` to `#141418`; the flow up to `#30303A`).
  - Kerosene: Light Oil's frames (keeping its alpha) in a pale water-white straw (`#C8C6AA` to `#FBFAEE`).
  - Diesel: Light Oil's frames in amber (`#9C8418` to `#F6E6AA`).
  - Refinery Gas: the gas model, tinted `#C2CCDA`.
- **Ports** (`block/port/<mode>`, the Ports tab's `face_<mode>`): the 10×10 output plate (orange ring) with the
  product's chip in two tones: Refinery Gas `#E4E8EE` / `#B4BCC8`, Kerosene `#F2F0DC` / `#D4D2B6`, Diesel
  `#E8D27A` / `#C0A42C`, Bitumen `#3A3A40` / `#141418`. The face icons use the same pair with their mean between.
- **Oilfield blocks** (`block/oilfield/*`), all in the single-block casing grammar (2 px bevel, split face at x 10):
  - Derrick Casing: the wall plate with top rivets and the riveted strap on rows 11–13; its top (`derrick_casing_top`)
    a tread deck: a recessed panel with three lit grating bars, each with its shadow row, and corner rivets.
  - Derrick Frame: a cutout steel lattice: 2 px posts and rails round the edge (lit top/left, dark bottom/right), 1 px X
    bracing behind them with a shadow pixel under, rivets at the corners.
  - Controllers: the casing with a screen recess (`#1A1E22` floor) at x 3–12, y 2–9 and a status LED (`#B8F2EA` /
    `#5FD4C4`, `#2F6E68` when idle). The Derrick's screen adds an amber depth gauge (`#E8913A` / `#C8782A`) with scale
    ticks; the Pumpjack's a cyan nodding-beam glyph. `_on` frames light them.
  - Pumpjack Casing and Controller: the hazard stripe (`#E0B020` / `#1A1A1A`, 2 px diagonal bands) in place of the
    strap, between a `#575D65` lip and a `#16181B` shadow.
  - Well Head (`block/well_head`, its own model): a 64×32 sheet with one rectangle per element face (flange, spool,
    side outlet, gland), each painted to its size: 1 px lit top/left, dark bottom/right, flat between, rivets only on
    faces 9 px or larger.
- **Items:** Steel Pipe, a flanged pipe length on the diagonal (machine steel, a bore at the top end); Seismic Survey
  Tool, a thumper plate, a shaft with a T handle and a readout box with a cyan screen.
- **GUIs** (`gui/container/oil_derrick`, `pumpjack`): the Electric Pump's frame. The Derrick keeps the blue input slot
  (Steel Pipes, with a white Steel Pipe ghost at the pump's ghost alphas `0x69` rim / `0x37` body) and drops the arrow
  and output slot; the Pumpjack keeps both bucket slots. The tank fill falls back to a dark Crude Oil hatch
  (`#1A1613` / `#241E19`, `#2E2620` top row) when the fluid sprite isn't there.

## Oil caverns, sour crude and natural gas
- **Fluids** (re-toned by rank, keeping the source's alpha; see Fluids):
  - Sour Crude Oil: Crude Oil's frames and timing, its blacks pulled toward a yellowish brown
    (`#100E09 #17140D #1F1B11 #36301E`; the flow `#0C0A06` up to a `#58502E` sheen), so a sour cavern reads as
    crude with a sickly cast beside a sweet one. Both have still and flowing block textures; neither burns.
  - Sour Diesel and Sour Kerosene: their clean fuel's ramps on Light Oil's frames, each tone pulled half way toward an
    olive of its own lightness (hue 58°, 0.82 of its lightness, saturation 0.42), so they read as the same fuel gone
    off.
  - Natural Gas (`#C8E4F6`, a clear pale blue) and Hydrogen Sulfide (`#C4CC6A`, a sickly yellow-green): the gas model
    tinted (GasTints, matched by `gas_properties.json`).
- **Port chips:** Sour Diesel `#D4C76E` / `#A59532`, Sour Kerosene `#E5E4BF` / `#CECC98`, Hydrogen Sulfide `#D4DA80` /
  `#A4AC48`, Natural Gas `#DCEEFA` / `#A8C8E2`, Carbon Dioxide `#C8D0D8` / `#94A0AC`, Steam `#E4E8EE` / `#B4BCC8`,
  Sulfur `#F0E070` / `#C8B02C`.
- **Single-block units** (the machine casing, ports at their default faces with each fluid's chip, `_on` animated):
  - Hydrotreater: a reactor window of three catalyst beds (two-tone pellet rows `#B4A884` / `#7E7458` over `#5E5642`)
    between support grids. `_on` bubbles Hydrogen (`#EAF2FA`) up through them.
  - Sulfur Recovery Unit: a furnace with its burner at the back over a pit of molten sulfur (the Sulfur chip's tones
    with a `#FFF4A8` glint). `_on` lights the burner and moves the glint.
  - Steam Methane Reformer: a furnace box lined with firebrick (`#553F34 #3A2C23 #2B211B`), three reformer tubes
    hanging close-packed from a lit inlet header to an outlet collector. `_on` glows the tubes white-hot to orange with
    a bright band moving down each. It must never read as the Catalytic Reformer's tube window: the brick lining down
    both sides, the header and collector across, and no casing gaps between its tubes.
- **Gas Wellhead** (`block/gas_wellhead`, its own model by `tools/GasWellheadModelGen`, on the large-model rules like
  the Well Head): a flanged casing head, a spool, the master valve body, a swab cap with its flange and stem, a wing
  (round along its length) out to the flow line's flange, a choke on the wing with its stem and handwheel, and a
  pressure gauge on a stand-off.
  - Every element face is its own region, packed into 16×16 sheets (`block/gas_wellhead/sheet_N`) and painted to its
    size: round parts carry the steel ramp across them (on a band 2 px high or less, across its height), flat faces 1 px
    lit top/left and dark bottom/right.
  - The handwheel is the only red (`#5E1712` to `#D8573E`): the ramp round its rim on the sides, and from above a red
    rim (lit far edge, dark near edge) round dark gaps, with spokes in to a steel hub, so it reads as a wheel.
  - The flow line's flange carries the output port: the orange ring round a Natural Gas chip. The gauge's east face is
    a white dial in a steel bezel, its needle dark and a red mark low left.
  - Its hitbox is the elements, rotated with its facing.
- **Items:**
  - Sour buckets: the fluid bucket model with the fluid's still frame (`neoforge:fluid_container`).
  - Survey Record: a folded paper chart (`#F6F2E4` lit, `#E4DCC6` body, `#C8BEA2` shaded right leaf, `#A69C80` fold),
    the top right corner dog-eared, a seismograph trace (`#2B2F34`) across both leaves with spikes in the middle, and a
    red mark (`#C0392B`) where the oil lies.
- **Map markers** (`map/decorations/oil_<kind>.png`, 8×8): a small derrick outlined like vanilla's markers: two legs
  (`#8A6236`) splaying from a lit crown (`#C89A5C`) to the ground with girts between, a `#1A120A` outline, standing in
  a black pool. Taller for bigger deposits (Seep shortest, Giant the full height).
- **GUIs** (`gui/container/hydrotreater`, `sulfur_recovery_unit`, `steam_methane_reformer`): the refining machines'
  frame with a second feed tank recess beside the feed (Hydrogen, Oxygen or Steam), its tooltip naming that feed.
- **Surface seeps:** a small pit of the deposit's oil sunk in the ground with a coarse-dirt rim; no texture of its own.

## Steam Cracker, Propylene and Polypropylene
- **Steam Cracker Casing** (`block/refinery/steam_cracker_casing`, in the oilfield's casing grammar: 2 px bevel, split
  face at x 10, top rivets, the riveted strap): a peep hole in its upper half (a steel frame, a firebrick ring, the
  Heat row's fire in it). Its top is the tread deck. **Controller:** the screen recess with the status LED and a glyph
  of three furnace tubes over a flame; `_on` lights them. Formed, both hide their faces (`steam_cracker_hidden`, with
  the port plates).
- **Propylene:** the gas model tinted `#D8CCEC` (a pale lavender; GasTints, matched by `gas_properties.json`).
- **Port chips:** Ethylene `#E2F0E6` / `#A8C8B4`, Propylene `#ECE4F6` / `#B8A8D2`; the face icons use the same pair.
- **Polypropylene Sheet:** the Plastic Sheet's shape and outline, its four tones moved to a creamier off-white with a
  faint warm tint (`#CCBE9E #E2D6BA #F2EAD4 #FFF8E8`), so it reads apart from the Plastic Sheet's cooler white.
- **GUI** (`gui/container/steam_cracker`): the refining machines' frame with the feed and steam tanks on the left,
  four product tanks (x 89 + 16k) and the heat buffer.

- Formed, the Distillation Array's casings, tray levels and controller draw nothing (`distillation_array/hidden`, with
  the port plates); DistillationArrayRenderer draws a refinery column from RefineryLayout, built by RefineryMesh (on
  ModelMesh, as the turbines') on one sheet, `block/distillation_array/refinery` (128×256). Rows 0–95 are laid out as
  the Steam Turbine Array's (flat tones, tiles, panels, CASING strips, broad-shading rows 64–87) with, in rows 48–51, the
  fire glow: GLOW (4×7: `#7A1B0A #C73A0E #F26A16 #FFB02E #F26A16 #C73A0E #7A1B0A`), GLOW_CORE `#FFB02E` and
  GLOW_SMALL (`#C73A0E #FFB02E #C73A0E`), dark red at the ends stepping to an orange core; no blue (it's a fired heater,
  not a combustor). Rows 96–233 hold the large-model layout (`tools/LargeModelTextureGen.java`), as on the Pumpjack's
  sheet: the small parts' tiles, ramps, the burner fire, the grain fields, edge strips and rivet heads.
- **Textured as a large model** (section 5, "Large model texturing"): every face at exactly 1 texel per model px, nothing
  stretched, no broad shading, no face over 4.5×4.5 px in one flat tone; DistillationArrayRenderer shades each face as a
  block face turned its way is (the burners' fire and the vapour stay unshaded, being light).
  - The shell is plated unrolled: riveted plates as tall as each tray section and as few round it as keep each within
    4 blocks (two on a 2×2 or a 3×3), carrying on from facet to facet, rivet rows along their edges and seams only where
    they meet and at the tray seams. The elliptical head, one pressed piece, is bare grain (no plate edges on its facets).
  - The reboiler, headers and the other plated boxes are continuous plates sized to each face (seams only between
    plates, rivet rows along their edges); the decks and the condenser's top the seamless grating; the bundle's sides
    keep the VENT louvre tile at 1:1; discs (the fan shroud tops) are one plate each.
  - The base ring, flanges, fan shrouds and lips carry their ramp across their height, the same all the way round;
    pipes, the vapour line, the stack, the manways and the ladder's stiles, rungs and cage carry it round them.
  - The burner windows show the fire tile (8×6), drawn full-bright at the column's heat.
- **Sizing:** the shell's radius follows the cross-section (11.5 px for 2×2, 17.5 px for 3×3; 16 or 24 sides), and its
  tray sections are 32 px tall with the top section at least 20 px; taller columns get more sections, never stretched ones.
- **Reboiler:** a plated box over the footprint up to 13 px (riveted plates on its sides, deck plates on top), the base
  deck plate on it, its front left corner cut away for the ladder (11.5 px square on a 2×2, 15 px on a 3×3). Burner
  windows on all four sides: a 1 px steel frame half a px proud, a DEEP pane, and the fire drawn full-bright over it,
  its brightness (T − 100) / 500 of the column's temperature; cold, only the dark pane shows. A stack (a DEEP-capped
  lip) rises at the back left.
- **Shell:** riveted plates wrapped round it, a base ring, a bolted flange at each tray seam (1 px RIVET bolt heads on
  every facet) and an elliptical head.
- **Sight glasses** (rule "Glass"): on each section's front a flat boss (PLAIN sides, a 1 px frame lit top/right, shade
  bottom/left) with one 12×12 GLASS pane a quarter px inside its face. Behind it a shallow cavity (DARK back and top,
  DEEP underside, SHADE sides) where the renderer draws the tray's pool in its product's own fluid sprite and tint and
  the rising vapour, as the old tray windows did. Nothing passes in front of a pane: fittings sit at `fittingsY`, clear
  of the platform bands.
- **Manways** on each section's left: a banded nozzle with a bolted blind flange (eight bolt heads) and a davit arm.
- **Platforms** on every other flange: grating fans from the shell out to the footprint's edge, open at the ladder's
  corner; the top deck is grating over the head with a hatch at that corner. Railings on every deck edge: a 2 px kick
  plate, a hand rail, a 1 px knee rail and posts at most 8 px apart.
- **Caged ladder** up the front left corner, as wide as a ladder block: two 1 px stiles 11 px apart (`LADDER_HALF`
  either side of its middle, 3 px out from the shell) and a 1 px rung every 4 px, from the ground to above the top
  deck; from 24 px up, a cage of 1 px hoops every 10 px, bowing out round it a px wider than the ladder, joined by bars.
  The stiles are square bars closed at the top and the rungs thinner, ending inside them; each hoop has a knuckle at
  every bend and a bracket from each end back to its stile (no open pipe end shows anywhere on it).
- **Top:** the condenser bank on legs: the tube bundle in the VENT louvre tile with a GRATE top, PLATE headers at both
  ends, one or two fan shrouds (banded, a DARK inner wall so the opening reads as a well, two MID guard bars) with the
  fan blades in BLADE / BLADE_BACK turning while it runs. The vapour line (banded, PLAIN elbows) rises from the head
  into the left header; the reflux returns from the right header into the top section.
- **Draw-offs:** one banded pipe per liquid product it makes, out of its tray through a MID nozzle collar, then down the
  right side to the base deck. Port nozzles are PLAIN collars 10 px across, as the turbines'.
- **Hitbox:** formed, each block's shape is the model's still parts in it (RefineryHitbox, as the Steam Turbine Array's
  TurbineShapes), with the port plates added.

## Pumpjack model
- Formed, the Pumpjack's casings and controller hide their faces and PumpjackRenderer draws the unit from
  PumpjackLayout, built by PumpjackMesh on `block/pumpjack/pumpjack` (128×256). Rows 0–95 are the shared model sheet
  layout (flat tones and panels). Rows 96–233 hold the large-model layout: the furnace's refractory brick (`M_BRICK`,
  0, 96, 16×8: buff firebrick `#9C7A58 #927052 #8A684A` with a `#AE8C68` lit top row, staggered courses, `#4E3C2E`
  mortar), a control panel's lit screen (`M_SCREEN`, 16, 96, 8×6: cyan bars and readouts on `#10181C` glass, drawn
  full-bright), the small parts' tiles, the hazard edge (`#E0B020` / `#1A1A1A` in 2 px diagonal bands, its edge rows darker), the
  round parts' ramps 2 to 14 px across and the polished rod's bright ramp, the grain fields, edge strips and rivet
  heads. `tools/LargeModelTextureGen.java` paints them (run `java tools/LargeModelTextureGen.java` from the repository
  root).
- **Textured as a large model** (section 5, "Large model texturing"): every face at exactly 1 texel per model px, still
  and moving parts alike, so its pixels match the blocks round it; nothing stretched, no broad shading, no face over
  4.5×4.5 px in one flat tone. The game's face shading lights it.
  - Plated faces are continuous plates sized to the part, seams only where its plates meet: the plinth deck is one
    recessed deck plate, its sides one plate each; the reducer, guard and beam sides one plate per face; the
    reducer's riveted plates have rivet rows along their edges. A moving part's plates move with it.
  - The platform is the seamless grating; the skid rails and the beam's top and bottom flanges the girder flange, laid
    along them; the motor the ribbed motor plate in generator steel; the horse head's side plates one plain plate and
    each counterweight's side one riveted plate, laid out over its whole outline and cut by it; the plinth lip, flange
    edges, stiles and other thin strips a 1:1 slice of a plate. The reducer's and bearings' end caps are each one plate.
  - Round parts carry the ramp across them, per facet strip: the legs, braces, pitman arms, bridle wires, the bearings
    and split ring, the reducer's half-round top, and the horse head's curved face (a 9 px ramp across its width, the
    same down the whole arc); the polished rod its bright ramp, the only bright steel. The counterweights' curved edges
    carry the hazard edge, carried on round the arc.
  - **Well Head** (its own block model, `tools/WellHeadModelGen.java`, rule 6): a flanged casing head on the ground
    (a 12 px flange, the casing spool and its top flange), a short valve tree (a flanged body), a side outlet with its
    flange, a valve bonnet, stem and handwheel, and a stuffing box with a gland nut on top, where the polished rod goes
    in. Its round parts' sides carry the ramp across them (thin flanges across their height); its tops and ends are
    grain plates with their edges. All in the machine steel; the polished rod (the Pumpjack's) is the only bright part.
  - The FE band on the motor is red laid in 2×2 texel cells; the lightening holes are 2 px DEEP squares.
- In the house steel, from the ground up:
  - The skid rails running past the well, open at the well end (a real skid is slid over the well) with one cross
    member just behind the Well Head, never through its base plate.
  - The base: a deep plinth under everything but the well, with a lip round its top.
  - The Samson post: an A-frame of four legs (3.6 px), the front pair splayed wide, braced along both sides and across
    front and back low down (clear of the horse head's swing).
  - A grating platform round the saddle with railings along both sides, and a ladder up the far side from the rail,
    as wide as a ladder block (12 px between 1 px stiles, a 1 px rung every 4 px), the stiles running on past the deck.
  - The saddle with its bearing.
  - The gear reducer: a box with a half-round top about the crankshaft, a split ring and bearing caps at the shaft,
    and a footing lip.
  - The motor (with its FE band) behind the reducer, with a belt guard.
  - Faces nobody sees aren't drawn (the skid's undersides, the plinth lip's, the beam web's top and bottom inside the
    flanges, where they would z-fight).
- **Block shading:** PumpjackRenderer shades each face as a block face turned its way (top 1.0, N/S 0.8, E/W 0.6,
  bottom 0.5) and sends its normal up, so entity lighting doesn't darken it below the blocks beside it.
- Moving parts, drawn each frame at the crank's angle:
  - The walking beam: a 12 px deep girder with flanges top and bottom, running past the equalizer at the back.
  - The horse head: its curved face an arc about the saddle bearing (so the bridle always hangs over the well), 36°
    below the beam and 32° above (covering the beam's end), and its back a flat plate square to the beam's end,
    which runs 2 px into it. Over its bottom 14° the back rounds in to the face, a quarter circle in its depth, to a
    tip 2 px deep under the bridle. **28 facets** over the arc (about 2.4° each), so the face and the plates' outline
    read as one smooth sweep. Four lightening holes in each side plate. The bridle's wires lie over the face from its
    top down to where they leave it.
  - The equalizer: a crossbar out to the pitman arms on its own bearing.
  - The cranks: arms with big counterweights on the pin's side (a ring sector about the shaft, 17 px out, ±38°, in
    **24 facets**). Only the curved edge is hazard-striped; the sides stay unstriped (striping all of it was too loud).
  - The bridle wires, the carrier bar and the polished rod.
- The beam rocks from −0.42 to +0.35 rad, set by the crank geometry. The crank turns at 9° a tick scaled by the pump
  rate (at least a fifth of that), so a draining deposit visibly slows it.
- **Hitbox:** the still parts only (skid, plinth, A-frame steps, platform, ladder, reducer, motor, guard, saddle),
  in the unit's part blocks. The beam, head and cranks move, so they're left out.

## Oil Derrick model
- Formed, the rig's Derrick Casings, Derrick Frames and controller hide their faces (`block/oilfield/derrick_hidden`,
  the casings keeping their port plates) and OilDerrickRenderer draws a classic four-legged lattice derrick from
  DerrickLayout, built by DerrickMesh on the Pumpjack's sheet (it has the house steel and the FE band), in the rig's
  footprint, nine blocks tall. Unformed, the casings and frames keep their own textures.
- **A large model** ("Large model texturing"). The parts, from the ground up:
  - The rig floor: a DECK plate (recessed panels, one continuous surface) on short legs and girders in the girder
    flange, open over the hole, a two-step GRATE stair at its front between stringers, and a railing (1 px posts at
    most 8 px apart, a knee rail and a hand rail) round its edge, open at the stair and the ladder.
  - The rotary table: a round table (the ramp across each facet) on a plain base, a ring top and the master bushing's
    dark square socket.
  - The legs: square bars 3 px across, leaning in from the deck's corners to the crown platform's, their faces square
    to the tower's sides. All four faces are plain plates (each a long plate with its own lit and dark edges, so the
    corners read square); one row of rivet heads, every 8 px, runs down the middle of the face on the tower's front
    or back, and never round a corner.
  - Girts every 16 px up all four sides (2 px bars in the girder flange) and X-bracing in every bay (thin round rods
    with the ramp across them), the front's bottom bay left open over the stair, so the tower reads as an open lattice
    you see through.
  - The crown: a GRATE platform on a flanged frame with a railing (open at the ladder's top), the crown block's four
    sheaves (round, the ramp across their rims) between two beams, and a short gin pole leaning back with a sheave at
    its tip.
  - The drawworks at the back of the floor: a PLATE frame with side plates and bearing housings, the drum (the ramp
    across it, flanges either end with bolt heads, a few wraps of dark line standing proud) and a brake-band guard.
  - The engine house beside it: GEN_PLATE walls (riveted generator steel), a lipped roof, the FE band under the eaves,
    louvres (VENT) in its front and side, and a chain guard to the drum's shaft.
  - The ladder up the front left leg: two stiles on stand-offs and a 1 px rung every 4 px, its stiles running on past
    the crown deck as grab rails.
- **Moving parts**, every frame: the hoist lines (dark) from the crown block to the travelling block, which strokes
  down while it drills (a stroke every two seconds); the hook; the square kelly, turning 18° a tick through the rotary
  table; the fast line from the drum to the crown; and the drawworks drum, turning as the line pays out.
- **Hitbox:** the still parts in the rig's blocks: the deck and stair, the legs (in 4 px steps up their lean), the
  crown platform, the drawworks, the engine house and the ladder. The rig has no blocks between its legs above the
  floor, so the tops of the drawworks and engine house have none. The blocks the ladder runs through are climbable.

## Distillation Array GUI (seven products)
- 216×166, the inventory centred with 20 px of plain panel each side. The screen is shortened to y 18–52 (x 40–133)
  with the Pitch output slot frame under it at (40, 54); right of it, seven narrow product tanks (6 px inside, the
  turbines' lubricant gauge), at x 137 + 10k, lightest product on the left. The heat bar is the Firebox's (84×4).
  A product the column doesn't make at its height shows `product_locked`; the fallback fill is `#4E5258` with a `#6A6E74` top row.

## Refinery units, fuels and generators
- **Fluids** (re-toned by rank from Light Oil's still/flow frames, keeping its alpha and `.mcmeta`):
  - Gasoline: a pale straw-orange (`#B27428 #DDA044 #F2C678 #FBE6B8`). Its fog is `#E8A850`.
  - Lubricant: a clear golden amber (`#7A4E10 #B07418 #D89A2A #F2C25A`). Its fog is `#C88A28`.
- **Items:** Petroleum Coke is Coal Coke's lump re-toned by rank onto a darker blue-black, so the two read as kin. The
  Cracking Catalyst is a small heap of zeolite pellets: flat cream tones, each pellet with a lit top-left pixel and a
  shadow under it, inside the item outline.
- **Single-block units** (the machine casing, with the 8×8 ports at their default faces and each product's chip):
  - Catalytic Reformer: three catalyst tubes in a furnace window on its front. `_on` lights the window up the Heat row,
    with a bright band climbing each tube.
  - Coker: a coke drum's bolted door with a viewing slit. `_on` flickers fire in the slit.
  - Lubricant Blender: a vat of amber Lubricant with its mixer. `_on` turns the mixer.
  - Port chips: Naphtha `#F6E0AA` / `#D4AA5C`, Bitumen `#3A3A40` / `#141418`, Heavy Oil `#6A4A2A` / `#2A1A0C`,
    Refinery Gas `#E4E8EE` / `#B4BCC8`, Petroleum Coke `#5A5E66` / `#22252A`.
- **Plant casings and controllers** (`block/refinery/*`, in the oilfield's casing grammar: 2 px bevel, split face at
  x 10, top rivets, the tread deck on top):
  - Cracking Unit: the riveted strap and a small vent.
  - Diesel Generator: an FE band in place of the strap.
  - Controllers: the screen recess with the status LED and a glyph (a cracking column; a sine wave). `_on` lights them.
  - Formed, both hide their faces (`*_hidden`, with the port plates) and a renderer draws the plant (PlantRenderer, on
    ModelMesh like the turbines, shading each face as a block face, as PumpjackRenderer does).
- The three models below are **large models** ("Large model texturing"): their PLATE, PLAIN, DECK, FOOTING and band
  tone faces are continuous plates, CASING shells riveted plates wrapped round them, domed heads and cones bare grain,
  and their round parts carry the ramp across them. The names below are the paints each part is given.
- **Cracking Unit model** (CrackingUnitLayout and CrackingUnitMesh, on the refinery tower's sheet,
  `block/distillation_array/refinery`): a fluid catalytic cracker in the 3×3×5 box.
  - The base deck: deck plates over the footprint on a FOOTING, with a MID lip.
  - The regenerator, the big vessel at the back: a banded base ring, a riveted CASING shell in two courses with a
    bolted flange between, a banded elliptical head, and a flue stack with a lip rising past the top of the box.
  - The sight port on the regenerator's front: a steel frame standing proud, a DARK pane, and the catalyst bed's GLOW
    over it in the glow list, as bright as (T − 150) / 450 of the unit's temperature.
  - The reactor at the front right: a skirt, the stripper, a stepped cone up to the wider disengager and its head, with
    flanges at the joints.
  - The riser: a wye at its foot, the pipe up the front and its crossover into the disengager's side.
  - The standpipes and the hopper's feed line, each with a slide valve (a body and its actuator) halfway down.
  - The fresh-catalyst hopper: four braced legs, a body with a lid, and a three-step cone to its feed line.
  - The vapour line from the reactor's head across to the right edge and down to the deck, flanged at each turn.
  - Port nozzles are PLAIN collars 10 px across, as the turbines'.
  - **Hitbox:** each block's shape is the model's still parts in it (PlantHitbox), with the port plates added. Empty
    cells on the ground get the floor plate; empty cells above it are empty.
- **Diesel Generator model** (DieselGeneratorLayout and DieselGeneratorMesh, on the Pumpjack's sheet for its
  generator steel, FE band, louvres and lit screen): a large genset (a Cat or Cummins set) 3 wide and 3 tall, its length
  setting the engine (5 long a V8, 7 a V12, 9 a V16). Front to back:
  - The base: a sub-base fuel tank (plain plates, a seam band round its top, a filler neck and a level gauge) and the
    base frame's two rails in the girder flange, with the engine's mounts and the alternator's feet.
  - The radiator: the core's fins (GRATE, laid at 1:1) facing forward between plain side channels, header tanks across
    its top and bottom (round, the ramp across them), a filler cap; behind it the fan's shroud (plated outside, SHADE
    inside) and the guard: three rings and eight spokes of thin rod, so the fan shows through; stays to the engine.
  - The V engine: crankcase and oil pan with a pan-rail flange, a front cover, and two banks leaning 30° out of the V,
    each a plain plated box with a flange line at the head and a rocker cover per cylinder (4, 6 or 8 a side) with two
    bolts; the intake manifold down the V; an exhaust manifold along the outside of each bank (round) with a runner to
    each cylinder; the turbochargers over the banks at the flywheel end (two, four on the V16: a turbine scroll and a
    smaller compressor, round), piped into the aftercooler (a PLATE box across the V) and up through risers into the
    silencer (round, flanged bands near its ends) along the top, its outlet capped by a round rain flap hinged at its
    back, which flaps up and down on the exhaust pulses while it runs.
  - The flywheel housing (round, a tapered front, a bolt circle) and the coupling.
  - The alternator in the generator steel (GEN_PLATE, GEN_PLAIN) with two banks of louvres down each side, the FE
    band round its middle and lips round its ends, its end bell and bearing cap, a terminal box on top with three FE red
    cable glands, and at its right side the control panel on two arms: a generator-steel box with its door's frame,
    the lit screen (`M_SCREEN`, in the glow list, always lit) and three buttons.
  - Moving parts, drawn each frame about the shaft: the fan's six blades and hub (and the shaft to the engine's nose),
    and the coupling with its bolt heads. They turn at 30° a tick times the engine's speed, so spin-up and coast-down
    show.
  - **Hitbox:** the still parts only, as for the Pumpjack.
- **Steam Cracker model** (SteamCrackerLayout and SteamCrackerMesh, on the refinery tower's sheet), in its 3×3×3 box:
  - The deck: DECK plates on a FOOTING.
  - The furnace box: welded plain wall plates with a plinth lip and a cornice, buckstays (2 px columns in the girder
    flange, 1 px proud) up its walls, a tie band round them; peep holes along its front and left side (a steel frame
    standing proud, the refractory brick `M_BRICK` round the reveal, and the fire `M_FIRE` inside in the glow list,
    as bright as (T − 300) / 600 of the furnace's temperature); the burners' housings and fuel line along its foot.
  - On the roof: the radiant tubes (thin round rods with collars) rising into two banded headers along it, joined by a
    collector across their front ends, and at the back the convection hood (PLATE) with a short stack (round, banded,
    a lip at its top).
  - The transfer line from the collector across to the quench drum: a round pipe, each turn an elbow with a flanged
    ring either side.
  - The quench drum at the right: a skirt, a riveted CASING shell in two courses with a flange between, an elliptical
    head, and a level gauge on stand-offs.
  - **Hitbox:** the still parts only.
- **Flare Stack** (`block/flare_stack/side`, `top`, `bottom`): the base block, with Input ports (Refinery Gas chip) on
  its sides and bottom and the stack's seat (a recessed ring) on top.
  - FlareStackMesh (on the refinery sheet) draws the stack above it: a square base flange over the socket (bolted at
    its corners, covering the socket's square recess), a round seat on it, a banded pipe in three flanged lengths up to
    74 px, and the tip up to 80 px in a wind shield of plates.
  - The pilot line runs up the north side. A GRATE service platform at 62 px has a kick plate, railings and struts to
    its corners, with a ladder up the south side on stand-offs: two 0.8 px square stiles 9 px apart, closed at the top,
    and a thinner rung every 4 px, the railing open above it.
- **Flare flame** (`block/flare_stack/flame`, 8 frames): a tongue of fire in the Heat row with a pale core, on black.
  - It is drawn additively and full-bright on two crossed sheets (RenderTypes.eyes), from a 5 px pilot up to 32 px
    as the stack burns more.
  - Never use blue: it's a hydrocarbon flare.
- **GUIs:**
  - Refining machines (`gui/container/cracking_unit`, `catalytic_reformer`, `coker`, `lubricant_blender`): the
    Fischer-Tropsch Reactor's 176×186 frame, with the band above the inventory redrawn to hold only the parts each
    machine has:
    - the FE gauge (Blender only);
    - the feed tank;
    - the catalyst slot (Cracking Unit; a white pellet ghost at the ghost alphas `0x69` rim / `0x37` body);
    - the arrow;
    - one tank per product;
    - the Coker's coke slot (orange, an output);
    - the heat buffer and heat bar on the heated ones, with a tick at the recipe's least temperature.
  - Diesel Generator (`gui/container/diesel_generator`): the Pumpjack's frame without its bucket slots. The screen runs
    across to the fuel tank, with a speed bar under it in the accent colour. The tank fill falls back to an amber
    hatch (`fuel_fill`) when the fluid sprite isn't there.

## Hydrocracking, Synthetic Rubber and the Coker's Heavy Oil
- **Synthetic Rubber** (`item/synthetic_rubber`): Raw Rubber's crepe sheet (its diagonal ribs and turned-up corner) with
  its four tones moved by rank onto a cool slate (`#8C93A3 #636A79 #4E5462 #3A3F4B`) in the item outline, so it reads as
  the same uncured sheet, made rather than tapped, and apart from cured Rubber's grey slab.
- **Cracking Unit Mode tab** (GUI icons, 16×16: flat fills with a hue-matched 1 px outline, drawn on the widget/button
  nine-slice as the Redstone tab's, the selected one pressed with the ACCENT outline):
  - `icon_cracking_mode` (the tab): a steel cracking column (the Pressure icon's steel: `#9AA0A8` lit, `#646A72` body,
    `#3E444B` shade, `#16181B` outline) with a sight window in the Heat row (`#FFB02E` / `#F26A16`) and two draw-offs.
  - `cracking_catalytic`: three zeolite pellets as on the Cracking Catalyst (`#FFF6D8 #E8DDB8 #B8A878`, outline
    `#4A3E22`), each lit top-left with a shade step bottom-right.
  - `cracking_hydrocracking`: a hydrogen molecule, two 6×6 atoms (`#E2EEFF #A8CCF2 #6A9AD2`, outline `#1E3A66`) joined
    by a 2 px bond (`#4A78B2`).
- **GUIs** (cut from existing backgrounds): the Cracking Unit gains the Steam Cracker's second feed tank frame at x 25
  (Hydrogen) and a fourth product tank at x 137; the Coker gains a second product tank (Heavy Oil) at x 105, copied from
  its first, and its coke slot moves 16 px right to x 125 (a refining machine's item slot sits 4 px right of its last
  product tank).

## Nuclear tier
- **Natural materials** (the ore method, "Natural materials" above: Cody's ore, raw item, raw block, dust, crystal,
  ingot, plate and block textures recoloured by brightness onto each ramp). New ramps:
  - Uraninite (pitchblende): pitch black with a greasy dark green sheen, `#090B08 #151C12 #23301C #506440`.
    Keep it dark and green: browner, it reads olive; brighter, it reads as moss.
  - Galena: metallic blue-grey cubes, `#2A303A #5A6474 #94A0B2 #D8E0EC`.
  - Lead (metal): a dull blue-grey, `#2E3440 #4C5462 #717A8A #A2AAB8`; its block is the banded block smoothed.
  - Monazite honey-brown (`#5A2E10 … #F8D890`) and Zircon pale gold-brown (`#6A4A2A … #FFF0D0`). Their crystal items
    are the Iolite Crystal's own shape (`iolite_crystal.py`: the long shard, the short point and the clustered base),
    its seven tones on each one's ramp; not the shared crystal item.
  - Depleted Uranium: a dark green-tinted gunmetal, `#1C2620 #324236 #4E6854 #82A088`.
  - The uranium line's powders as dusts: Ammonium Diuranate orange-yellow, Yellowcake a green-leaning yellow
    (`#6A6008 … #F6FAA6`), Uranium Dioxide green-black (`#12160E … #687C52`), Uranium Tetrafluoride (green salt)
    green. Everything uranium leans green.
  - **Heavy Mineral Sand**: the ore method on sand. Cody's iridescent ore's clumps, the stone bevels dropped, each clump
    black, garnet-red or honey, laid over the real vanilla sand. Its particle is a dark sand of flat blotches.
- **Fluids**: Uranyl Sulfate Solution (a bright uranium yellow) and Hydrofluoric Acid (water-clear with a cold grey
  tint) are Hydrochloric Acid's frames re-toned by rank, keeping its alpha and `.mcmeta`. The gases are tints
  (GasTints): Fluorine a pale yellow, UF6 an off-white, depleted UF6 a grey.
- **Building blocks**: Lead Bricks are the Arcforge Furnace bricks recoloured by rank onto the lead ramp (the mortar
  its two darkest tones). Concrete Shielding is concrete in three close light greys as flat blotches, with the rebar
  ends showing on an 8 px grid (a rust square, lit top-left).
- **Items** (outline `#0C0D0F`, 4–6 flat tones): the Geiger Counter (a hazard-yellow case, its dial, the probe on its
  cord), the Dosimeter (a steel badge with a clip and a cyan readout), the Lead Box (a lead case with latches and a
  hazard label) and the Gas Centrifuge (a slim column on its foot with three connections).
- **Hazmat Suit**: Cody's steel armour items and worn layers recoloured onto a safety-orange rubber ramp of close,
  even steps (`#7A3E10 #94501A #AC6220 #C27426 #D4862E #E29A3C #EEAE52 #F6C470`), each colour placed by its
  brightness (not its rank), so the steel's soft shading carries over and no step jumps. No near-black: items take a
  dark-orange outline (`#4A2408`) and the worn layers the ramp from its second tone up. Never yellow-gold, or it reads
  as gold armour. The helmet item has a dark visor; the worn head layer is a full hood (top and four sides closed,
  flat, its lowest row a step darker) with the visor across the face.
  The chestplate fills the entire arm unwrap through row 31: orange sleeves through row 27, black rubber gloves in
  rows 28–31. Boots use black rubber in the humanoid leg unwrap (x0–15, y26–31), with the separate leggings atlas
  unchanged. Rubber uses `#16181B`, `#2B2F34`, `#383C42`; the boot item's brightest edge is `#575D65`.
- **Gas Centrifuge Cascade blocks**: the casing is the wall plate with a recessed louvre band (the plenum under the
  raised floor), its top the tread deck with perforations. The controller is the casing with a screen recess: the
  status LED and three cyan centrifuge columns. The loose Gas Centrifuge is a 16×16 sheet for its block model at 1:1
  (the casing's column bands in the round-part profile, a dark band near its foot, the cap, the foot's deck).
- **Port: Tails**: the output ring with the depleted gas's grey chip, and its Ports-tab face icon.
- **Gas Centrifuge Cascade model** (a large model, "Large model texturing", on the refinery sheet; CentrifugeCascadeMesh
  from CentrifugeCascadeLayout). Formed, the hall's blocks hide and the renderer draws:
  - the raised floor: a deep FOOTING plinth under a 2 px DECK, with a perforated grating tile under each centrifuge;
  - each centrifuge, a slim column: a square foot, the motor housing, a POLISHED rotor casing (radius 4 px) up to its
    cap, and a band round it low down (y 25–27) that shows a spinning glow mark while the cascade runs (45° a tick,
    each column a little out of step with the next);
  - header pipework along the top of each row: three pipes (feed, product, tails) at y 46 running across the row with
    capped ends, a riser from each cap up into each;
  - the control panel on the controller's block at the front edge: a GEN_PLAIN cabinet on a sill, VENT louvres low on
    its front and a lit screen (M_SCREEN, in the glow list) facing out of the hall;
  - the port nozzles on the casings set as ports.
  - Its sound is a faint, low hum while it runs.
- **GUIs**:
  - Gas Centrifuge Cascade (`gui/container/centrifuge_cascade`, 216×186, the inventory 104 down, centred with 20 px of
    plain panel each side): the Battery Array's frame, widened. The FE gauge on the left, the house screen in the
    middle (status, feed, target and tails with − / + buttons, the feed and SWU a mB takes), and the feed, product and
    tails tanks (12×72) on the right; the FE gauge is as tall as the tanks. Sprites: the Diesel Generator's energy bar
    carried up to 10×72 (its stripes repeated) and LEDs, a 72-tall tank gauge, a gas fill, and the 7×7 − / + buttons
    (hovered: a teal face with a cyan glyph).
  - Lead Box (`gui/container/lead_box`, 176×166): a 3×3 grid of slots in a lead-grey tray (`#3D4451`) over the player
    inventory.

## Fuel fabrication and the Fission Reactor
- **Natural materials** (the ore method): Zirconium Dust and Zirconium Tetrachloride as Cody's dust, Zirconium and Zircaloy
  ingots as his ingot. Zirconium a silvery grey with a faint warm cast (`#3E3C3A #6E6C68 #AAA8A2 #ECEAE4`); Zircaloy a
  step cooler (`#30363C #5A646C #929CA4 #D6DEE4`); the tetrachloride a white powder (`#8C8C86 … #FAFAF4`).
- **Rods** use the rod level map (`rod_levels`): the Zircaloy Tube on the Zircaloy item ramp (`#3A4046 #4E565E #6E7880
  #98A2AA #C8D0D6`) with a dark bore at its cut end; the Fuel Rod the same with a uranium-green band near its top and
  a dark end plug collar; the Control Rod on the silver ramp with two dark absorber bands.
- **Pellets**: three small cylinders (two standing, one in front), each lit on its top face and down its left, outline
  `#0C0D0F`. Green (pressed) pellets a dull green-grey (`#3E4A3A … #A8B6A0`); sintered Fuel Pellets a dark glossy
  green-black (`#121A12 … #7A9A62`). The **Pellet Die** is the plate die with four round pellet cavities engraved in its
  face (the die engraving rules) and its strip uranium green.
- **Blocks** (machine steel ramp, `oil.casing`): Reactor Casing has a recessed centre panel with a hazard-yellow plate and
  the black trefoil; its top is the plain recessed panel. Reactor Glass: the casing's 2 px bevel frame round a translucent
  cold blue-grey pane (alpha ~92) with an inner lip and glints top-left. Controllers are the casing with a screen recess
  (the cyan LED, then a k-meter bar, a power trace and a red SCRAM button; a drum level glass and a pressure dial; a
  tray column and assay bars) over a louvre band. Fuel and Control Rod Channels are an open lattice frame (2 px posts and
  rails, a spacer grid across the middle) round what stands in it: a Zircaloy tube, or a dark absorber rod with a band in
  its bank's colour (A red `#C83A2A`, B amber `#E0A020`, C green `#3AA058`, D blue `#3A78D0`); their tops a tube-sheet
  ring round the bore. Graphite Moderator: stacked bricks in three close near-black matte greys (`#26292C … #42474C`),
  each lit top-left; its top bored through. Steel Reflector: a machined face turned in concentric rings. Steam Generator
  Tubes: close pale Inconel tubes behind a support plate; their top a tube sheet of holes. Exchange Tray: a tray deck
  recess with its weir and downcomer slot; its top the perforated deck.
- **Fluids**: Heavy Water (a deeper, cooler blue than water), Hot Coolant (a pale steamy blue) and Hot Heavy Water are
  Hydrochloric Acid's frames re-toned by rank. Contaminated Steam is a gas tint, `#DCF0EC` (a faint green cast on white).
- **Port: Hot Leg**: the output ring with an orange-red chip (`#F49A6A` / `#C04A2A`) and its face icon.
- **Large models** ("Large model texturing", on the refinery sheet; VesselMesh). Formed, the vessels' walls and the blocks
  inside them hide and the renderer draws:
  - every vessel stands on a plinth (FOOTING under a 2 px DECK); the reactor and Steam Generator stand in a casing frame of
    4 px plain posts up the corners and beams along the top edges. Round shells are CASING (plated unrolled, riveted),
    tapering heads bare grain, flanges banded with a plated ring top. The controller's block carries a GEN_PLAIN control
    cabinet with VENT louvres and a lit M_SCREEN.
  - **Fission Reactor**: a skirt, the bottom head, the plated shell, a bolted flange pair, a 2:1 elliptical closure head
    and control-rod drive housings in a 6 px grid on it (slim banded housings, POLISHED latch housings with flat caps), a
    seismic support ring round them. Each pane of Reactor Glass in the side walls is a viewport in the shell facing it: a
    bolted boss with the core seen dark through it (M_CORE_DARK, 40..55×96: blue-black water between two fuel channels),
    and while the reactor is critical the Cherenkov glow over it (M_CORE_LIT, 24..39×96, full-bright: the water stepping
    up from the channels' edges to a pale blue middle, the channels a deeper blue, spacer grids a step lighter; both tiles
    seamless and never dithered). Roof and floor glass have no viewport.
  - **Steam Generator**: a skirt, a hemispherical channel head, the tubesheet flange, the tube-bundle shell, a conical
    transition out to the wider steam drum (with a manway boss facing front), a girth band, the elliptical top head and
    the steam outlet standing on its crown.
  - **Heavy Water Tower**: squat, filling most of its footprint: a skirt, the bottom head, the shell in plated sections a
    block tall with a flange at each tray seam, the top head and gas outlet, and the hydrogen sulfide loop pipe down its
    back left (seen from the front), in at the lowest and highest sections.
- **GUIs**: Fission Reactor (`gui/container/fission_reactor`, 176×254, the inventory 172 down): one big screen
  (6..169×15..119) and the nine rod input and nine output slots under it. Sprites: the bank fill (a steel bar with dark
  absorber lines) and target marker (cyan), the − / + buttons, SCRAM (red), RESET and the page arrow (each hovered, the
  cascade's button style), toggles on (teal) and off. Steam Generator (176×166): four 12×52 tank recesses and the screen
  between. Heavy Water Tower (176×166): the FE gauge, three input tanks, the screen with a progress track, the output
  tank. Tank gauges 52 tall, a water and a gas fill, the Diesel Generator's LEDs and energy bar.

## Containment, waste and reprocessing
- **Concrete**: Containment Concrete is poured concrete a step darker and cooler than Concrete Shielding (`#8E908C …
  #AEB0AC`, flat blotches), with the formwork's tie holes on an 8 px grid (a dark socket lit on its bottom-right lip) and a
  faint board-form joint across the middle; no rebar. The Containment Dome is stairs on it whose step is a quarter round
  (four 4 px bands rising 6, 11, 14, 16 px), plain geometry, no painted curve.
- **Steel faces** (`oil.casing`, the machine steel ramp). The Steel Liner is one stainless plate with a weld bead across
  it (a run of lit scallops over its shadow) and two leak-chase test points. The Airlock is a thick door slab: the lower
  half has a handwheel and a hazard band at its foot, the upper a bolted round porthole of amber lead glass with its glint.
  The Penetration's face is the sleeve plate with a flanged pipe through it (bolt circle, flange ring lit top-left, dark
  bore); its sides the liner with a raised collar band. Drain Tank and Geological Repository tops take the hazard casing.
- **Shaped blocks** paint each face to the region their element shows, so the block UVs lay it at 1:1 (Hydrogen
  Recombiner: a housing with catalyst plates in pale platinum greys over inlet louvres, its top an outlet grille; Relief
  Valve: a steel body under a red spring bonnet `#5A1A12 … #EC8A62` with its lever; ECCS Accumulator: a plated tank with
  a water sight glass and the ECCS green band `#1E5A34 #2E7A48 #46A060`; Decontamination Shower: a box with a green and
  white decon band, its underside a grid of nozzles; Low-Level Waste Drum: a painted drum on the round-part profile in
  `#6A5208 … #F0CC50` with two hoops and a label; Dry Cask: concrete with a steel lid band and inlet vents).
- **Core Catcher**: the furnace bricks re-toned by rank to a refractory cream (`#6A4A30 … #EED8BA`).
- **Corium and fallout** (natural materials, vanilla's language). Corium the fluid is Cody's lava texture pixel for pixel
  (the 16x16 under his reference), each pixel recoloured by a gradient map, not a tint: its brightness (normalised
  over the tile) picks a colour on a brown ramp warming as it brightens (`#4A2410 #663218 #80431E #9A5726 #B46E30
  #CE8C40 #EAB660`), so the pattern and its shading are exactly his. It
  animates by scrolling that exact tile down a px a frame (still: 16 frames, frametime 4, interpolated; flow: the tile
  2x2 at 32x32, 16 frames, frametime 2); the block's light falls as it cools. Solidified Corium is a dark glassy slag (`#16120F … #4A3A2C`) with dark
  cracks, three holding a dull ember. Fallout is grey ash in vanilla sand's grain (`#5C5C58 … #A3A39C`: a mid-grey field
  of single grains and small clumps, a few lighter and darker specks), laid as snow layers (2 px a layer, the full block
  at 8), the same texture on every face.
- **Radiation Poisoning icon** (18x18): Cody's pixel trefoil (a disc, three blades round a diamond hub, black outline) in
  green, the disc lit top-left (`#96E848`) and a step darker bottom-right (`#6CC832`), flat. The air over contaminated
  ground shows vanilla dust particles tinted radiation green (`#7CFF4A`, `#5FE03A`, `#A8FF7A`), and vanilla ash.
- **Spent Fuel Rack** model: a 2 px base plate and 1 px stainless walls round four cells, the walls' faces holding two
  dark neutron-absorber panel slots. The rods and their glow are SpentFuelRackRenderer's, laid at 1:1: `rack_rod` (columns
  0-2 the Zircaloy ramp across the rod, a darker end-plug collar and a spacer band; its top the plug) and `cherenkov`
  (columns 0-5 blue `#123A78 #2A64C0 #4C8EEA` brightest in the middle, its ends a step dimmer, drawn with the eyes type so
  black adds nothing).
- **Machines** (the Metal Press's front casing, its window repainted): the Waste Compactor's ram over a crushed yellow
  drum (running, the ram strokes down and up over 8 frames); the Vitrification Plant's refractory melter over a steel
  canister, its pour stream glowing (running, flickering). Their other faces are the Metal Press's and the Chemical
  Reactor's.
- **PUREX blocks**: Hot Cell Casing is the containment concrete in the casing's 2 px bevel frame with corner rivets; the
  Hot Cell Window a deep stepped steel frame (3 px) round a warm amber lead-glass pane (`#B08A3A`, alpha ~120) with its
  inner lip and glints; the controller the casing's screen recess with four cyan contactor columns and the split bars.
- **Salt reactor blocks**: the Freeze Plug is a pipe section wound with blue cooling coils (dark and its seam glowing
  orange when melted), its end the bore holding pale green frozen salt (`#5E7A5A … #E6F2DC`) or glowing orange; the
  Salt Processing Unit the strapped casing with a small amber viewing port; the Drain Tank the hazard casing with the
  trefoil.
- **Fluids** (Hydrochloric Acid's frames re-toned by rank): Nitric Acid a pale fuming yellow; High-Level Liquid Waste a
  dark brown liquor; Lead-Bismuth a molten blue-grey and hot, a dull red-orange; Fuel Salt a pale green and hot, a warm
  amber; the metals and the waste opaque. Nitrogen Dioxide is a gas tint, `#C8743C` (brown-orange).
- **Items** (outline `#0C0D0F`): MOX, Thorium Blanket and U-233 rods are the Fuel Rod with an olive-khaki band, two pale
  bands, or a teal band; pellets are the Fuel Pellet's shape in green-then-sintered pairs (MOX olive to near-black,
  thorium pale grey to ivory, U-233 grey-teal to dark teal). The powders are Cody's dust by the ore method (Recovered
  Uranium olive, Plutonium Oxide olive-khaki, Depleted UO2 dark gunmetal, MOX Blend olive, Thorium Dioxide and the
  fluorides near-white, Rare Earth Dust a pinkish grey, U-233 Oxide teal-green), Lead-Bismuth his ingot (`#2E3038 …
  #C4C2CE`). The HEPA Filter is pleated white media in a steel frame (used: grey-brown with a yellow tag); the Waste Drum a
  steel drum; the Vitrified Waste Log a tall stainless canister with a yellow label band and its dark glass at the fill
  port; the Airlock and Equipment Hatch flat icons of their doors.
- **Large models** ("Large model texturing"):
  - **Equipment Hatch** (on the refinery sheet, 3x3 across a block-thick wall): the plated steel sleeve round the
    opening, a banded flange ring proud of each face with a bolt circle outside, the hinge's knuckles on brackets; the
    door a thick round plate (PLATE face, banded edge) with a handwheel on its boss, swung open about its hinge.
  - **PUREX Plant**: its walls stay blocks; through its windows the cell is drawn full-bright: a deck floor, a lamp over
    every block of ceiling (M_LAMP, 16x8 at 96,96, in the glow list: two warm-white tubes, a bright core row over a
    softer one, between a light reflector, dark rims and tube holders, laid from the face's top-left), the plated
    dissolver with its domed head, a bank of banded contactors and three pipework lines on brackets along the back wall.
    At each window a master-slave manipulator: a banded tube through the wall above it, inside a polished slave arm with
    its tongs, outside the master arm and a generator-steel grip with a red trigger.
  - **Spent Fuel Pool racks**: the rack model above, its rods' Cherenkov glow full-bright while hot.
  - **Corium**: the fluid above, glowing orange-red with its dark crust.
- **GUIs**: Waste Compactor and Vitrification Plant (176x166) from the Metal Press's pieces (its FE recess, blue input and
  grey slots, the arrow and orange output); the Vitrification Plant adds a 12x50 tank. PUREX Plant (176x204, inventory 122
  down): FE gauge, acid and solvent tanks, the screen with its mode button (42x12, the reactor's button style) and progress
  track, the waste tank, 2x2 blue rod inputs and 3x2 orange outputs. Geological Repository (176x166): a screen and one
  blue slot. Ghost sprites (a drum, a glass pane) in the Metal Press's ghost tone; the reactor's Silence button amber.

## Chemical Reactor Array, silica, Electric Enchanter and banked experience

- **Silica line items** (outline `#0C0D0F`), existing Arcforge textures recoloured by brightness onto each material's
  ramp, so they keep their shape, outline and shading (snapped to 7–9 tones): Silica Dust and Silicon Carbide Blend are the Nether Quartz Dust heap (near-white `#5E5D58 … #F6F5F0`; charcoal
  `#18191B … #C8C6BE`); Ferrosilicon the Wrought Alloy chunk in a blue-grey steel (`#1C1E21 … #C9CDD2`); Metallurgical
  Silicon and Polysilicon the raw galena and raw silver lumps in slate blues (`#16191F … #B9C5D6`, `#262C36 … #E8EFF8`);
  Silicon Carbide the Arcite crystal in a dark sea-green (`#0C0F12 … #A6DCC4`), and its mesh the Tungsten Mesh in the
  same family. Silica Gel is drawn: eight 4x4 beads (lit top-left `#D4E6EE`, a white glint, `#A9C0CC` body, `#7B8E9A`
  shade) in a heap inside the dark outline.
- **Fluids** (Lye's frames re-toned): Sodium Silicate a cloudy off-white (`#A8A496 … #EEECE3`), Trichlorosilane a pale
  grey-green (`#8E9890 … #DCE4DE`).
- **Experience port and icons**: `block/port/experience` is the Tails port with its chip in the experience greens
  (`#B6F07A` lit, `#5E9A2E` shade); the Sides face `face_experience` the Tails face re-toned (`#C8F28C`, `#9CD45A`,
  `#6E9E36`); the tab icon an orb (rim `#1E3A0C`, body `#4E8E1E` / `#8CD43A`, core `#CDF57A`, a `#F6FFD0` glint top-left).
- **Electric Enchanter** (single block, Tempered): the section 3 casing on every face. Front: a recess holding a sight
  glass on its Liquid Experience (two thirds full, `#4E8E1E` with a `#8CD43A` meniscus; lit `#8CD43A` / `#CDF57A`, a
  cyan LED pixel), over a riveted strap in the Tempered copper tones. Sides: the 8x8 input port (chip in Lapis blues
  `#4C78DE` / `#2F52B8` / `#22388C`); back the FE port; bottom the output port (chip in the experience greens). Top: the
  enchanting plate, a recess with a copper ring (`#E0A062` lit, `#8A4822` dark) round a dark plate inlaid with a Lapis rune
  circle and a diamond rune at its middle, four copper studs at the cardinals; lit, the inlay steps up one Lapis tone.
  The floating **book** (`block/electric_enchanter/book`, 32x32, drawn by ElectricEnchanterRenderer from boxes) has its
  regions: outer cover (0,0,6,10) leather `#7A3C26` with a 1 px bevel, copper corner pips and a clasp line; inner cover
  (6,0,12,10) `#5E2C1E`; cover edge (12,0,13,10); page face (13,0,18,8) cream `#E3D4AA` with four ink lines `#8A7A5C` and a
  Lapis rune; page edge (18,0,19,8) and page end (19,0,24,1) in alternating cream rows; spine (0,10,3,20) with two copper
  bands; loose page (13,8,18,16).
- **Chemical Reactor Array** (Hardened): the loose casing is the section 3 casing with a recess onto a small reaction
  vessel behind glass (its shell lit left, shade right, Hardened purple bands top and bottom, a pale green liquid
  `#3E7A5C … #8FD0A8` filling its lower half, glass glints top-left). Formed, every casing hides and the model is a
  **large model** ("Large model texturing") on the refinery tower's sheet (ChemicalReactorArrayMesh), after a jacketed
  stirred-tank reactor: the plinth, a slim 3 px casing frame and a gantry beam across the back; three **stainless**
  vessels on four banded legs with foot pads, their dished bottom head, shell and dished top head in the POLISHED ramp
  (the bright rod ramp, carried across each facet and narrowing with the heads' tapering facets, so they read as
  polished stainless against the dark machine steel round them), two banded jacket rings round the lower shell and a
  body flange under the top head; a lug bracket out of each vessel's back onto the gantry; a flanged manway and two
  nozzles on each top head; a lantern of four posts round the agitator shaft under a generator-steel gearbox and a banded
  motor with its terminal box. A sight-glass housing on each vessel's front (MID bars, the glass laid at 1:1 by
  glassPane, a DARK back plate just proud of the shell; the liquid is drawn between them by the renderer in the lane's
  fluid colour). The feed header low behind the vessels on stands, with a valve (red FE-tone handle) on each branch into
  a bottom head; the vapour header hung from the back top beam, fed from a nozzle on each head; the control panel low on
  the front middle block. The agitators' shaft and coupling (POLISHED, banded) and the four-bladed motor fan are built
  apart and turned about each vessel's axis.
- **GUIs**: Electric Enchanter (176x222): FE gauge, a 6 px Liquid Experience tank (the Vacuum Collector's sprites), blue
  input and Lapis slots with ghost book and gem (white at alpha 70), the arrow, an orange output, and a 148x50 recessed
  list well with the crate's 12 px scroller. List rows are 146x12 flat strips (`#2C2C2C` face, `#3A3A3A` top, `#1E1E1E`
  bottom; hover one step lighter; a target row purple `#352A4A` with a 2 px `#8A55C2` bar at its left), and the - / +
  buttons 9x9 bevelled squares with a light glyph. Chemical Reactor Array (220x222, widened like the Distillation Array's,
  the inventory centred): FE gauge, three input tanks, a 110x52 screen (status, temperature, FE use, lanes), the output
  and by-product tanks, then a row per lane (three blue inputs, the arrow, two orange outputs and a 38x14 recess with the
  lane's LED and its progress or "Idle").

## Long Fall Boots

- Item sprites are authored directly on a **16x16** grid, with no resampling, antialiasing or mixed pixel sizes.
  Six opaque tones: outline `#0C0D0F`, harness shadow `#2B2F34`, steel `#727982`, shell `#D6D3C8`
  (armored shell `#575D65`), orange heel spring `#E8913A`, cyan charge indicator `#5FD4C4`.
- The silhouette is an open ankle harness over a broad toe guard with a separate rear spring blade. The armored
  version keeps that silhouette and adds worn shin guards; neither uses the Steel Boots item or armor appearance.
- Worn models use a standard **64x32** atlas, with each box unwrapped at **one texture pixel per model pixel**.
  Soles, toe guards, ankle straps, calf rails, side dampers and stepped heel blades are separate geometry. No
  stretched armor patches or single sampled pixels across detailed surfaces. Generated by
  `java tools/LandingEquipmentTextureGen.java`, which also repairs the hazmat arm/boot unwrap.

## Arcforged tools and armour

- **Made from the steel ones** by `tools/arcforged_gear_texture_gen.py`, so every sprite keeps the steel sprite's exact
  shape, outline and shading layout: each steel tone moves to the same step of the darker, bluer **Arcforged steel**
  ramp (`#16181B→#0C0D0F` outline, `#3C3F45→#1C2129`, `#44484E→#222830`, `#565A61→#2C333D`, `#6B7078→#39424E`,
  `#7D8289→#46515F`, `#9CA1A8→#5A6776`, `#C4C9CF→#7E8C9B`). Wooden handles are kept exactly.
- **Arcite inlay:** a 1 px line in the Arcforged tier cyan: along the cutting edge of the axe, shovel and hoe, the head of
  the pickaxe (across the head and down its arm), Hammer (along the head) and Excavator (the blade's rim), the sword's
  fuller (its blade is only three pixels wide, so a centre line reads as the inlay where an edge line would read as the
  blade's highlight), and the seams of the armour pieces (the helmet's brow over the visor, the chestplate's chest and
  shoulders, the leggings' waist, the boots' cuffs).
- **The inlay is shaded, never one flat cyan.** Each inlay pixel takes its tone from the steel tone it is painted over
  (its place on the steel ramp, dark to light, read along three steps of the tier palette), so the line carries the
  steel's own shading. Dull (painted into the sprite): along `#0A2A38 → #1E6A88 → #2E96B6`, mixed 70% toward the cyan
  over the Arcforged steel beneath, so it sits in the metal; a run's end pixels are mixed a little less, so the line
  fades into the plate. Where the steel under an inlay is one flat tone (the armour items' seams, any straight run of
  four or more), the run also carries its own light: a highlight a little left of centre falling to shadow at its right
  end (lit from the upper left), so it reads as a rounded inlay. Lit (`item/arcforged_<piece>_glow.png`, laid over as an emissive layer,
  `neoforge_data.light_emission` 15, while the piece holds FE; the item models switch on the `arcforge:energy`
  component): one step up, along `#1E6A88 → #2E96B6 → #40B6D8`. The lit inlay tops out at the bevel tone `#40B6D8`,
  never the palette's `#6AD2EE` or `#B4F2FF`, so a charged piece reads as a soft light in the seam, not a neon stripe.
- **Worn armour:** the steel armour's two layers on the same ramp, panel lines unchanged, with the seams in the shaded
  dull cyan: the visor line on the head's front, a line across the chest, and a line round both shoulder pads, each
  face's segment of a seam carrying the same run light as the items'.
  While charged, ArcforgedGlowLayer draws `entity/arcforged_glow.png` over them on the vanilla armour models,
  translucent and full-bright (NeoForge's unlit translucent entity type): the lit seams at alpha 215 (150 at a run's
  ends), and a 1 px spill of `#1E6A88` at alpha 55 on the rows above and below, so the light blends into the plate
  round it. Trims draw over the armour as on any vanilla armour.
- **Arcforged Upgrade Template:** a smithing template's plaque (16x16) in the dark Arcforged steel, a 1 px bevel lit
  top/left and dark bottom/right, an inset panel and a cyan zigzag glyph, `#2E96B6` with its top-left pixels `#40B6D8`.
- **Charge bar:** a 1 px bar in the tier's bevel tone `#40B6D8`, one row above the durability bar, its empty part black.

## Mercury line

Made by `tools/mercury_line_gen.py` (textures, and the lamp's models and blockstate).

- **Cinnabar Dust** (natural material, the dust method): Cody's dust (the Iron Dust heap), every pixel kept, its five
  tones moved by brightness rank onto a muted vermilion, `#5E2420 #8C3A30 #A4483A #BC5C48 #D48670` (saturation about
  0.5): a brick-red outline to a soft orange-red top, an earthy mineral powder rather than a dye, so it sits with the
  mod's other dusts.
- **Gold and Silver Amalgam** are Cody's lump (the Pine Resin lump) re-shaped: each has a silhouette of its own (Gold a
  wide, low lump with two knobs on top; Silver a tall, narrower lump with one knob), filled with the lump's own facets
  (its brightness ranks read off at the same place across the lump, scaled to the new outline) on the lump's outline
  rule (its lighter outline tone on the top and left edges, its darkest on the bottom and right), moved by rank onto a
  dull grey silver in close steps (`#26292D #363B40 #474D53 #575D63 #666C72 #747A7F #82878C #8F9499`), darker and
  flatter than any ingot, so the flecks are its only bright pixels. Five flecks each on lit grains, spread across the
  lump, each with its shadow pixel down-right: gold `#E8C04A` / `#B8892A`, silver `#F6F9FC` / `#D8DFE6`.
- **Mercury** (fluid, in the vanilla fluid language, drawn by the generator rather than re-toned from another fluid):
  soft, irregular swells like vanilla water's and lava's, many close tones, a seamless loop. A seeded value noise that
  tiles in x and y and loops in time (its lattice wraps on all three axes), two octaves (6 and 12 cells a tile), softened
  with a wrapping 3×3 blur so the lattice never shows. Still: 16×16, 32 frames, frametime 3, interpolated, the swells
  slowly changing shape. Flowing: 32×32, 32 frames, frametime 2, interpolated, the swells stretched four to one along the
  flow and carried down a whole tile per loop. Height is read along a mirror-steel gradient in 12 close steps,
  `#66707A #87919A #A5AFB8 #C2CAD1 #DCE2E7 #F4F7F9` (each frame normalised between its 2nd and 99th percentiles, then
  t^1.4 so near-white catches only the highest crests). Low contrast, as vanilla water; fog `#9CA4AC`, very short. The
  bucket is the fluid-container bucket.
- **Sulfur Dioxide** (gas): the steam texture tinted `#F2ECB8`, a clear pale yellow, paler and warmer than Fluorine.
- **Mercury Vapour Lamp** (a small UV-unwrapped model, 32×32 sheet `block/mercury_vapour_lamp`, every face painted to
  its size): a 10×10 mounting plate 2 px thick (bevelled, rivets under the holder), a 6×6 lamp holder a step darker, the
  bulb (4×4, 7 tall) in a cage of four 1 px corner bars on the machine steel ramp, 1 px rails round its foot (closing it
  onto the holder) and its middle, and an 8×8 cap with a vent ring. The bulb has its own 16×16 texture: shaded across its side (lit just left of centre) with a
  brighter arc-tube line down the middle and a rounded top; off `#3E4852 #56626E #6E7C89 #8896A2` (cool dull glass), on
  `#8EB8E0 #B8D6F2 #DCEEFF #F6FBFF` (blue-white) with `light_emission` 15 on the bulb element only. Modelled pointing up,
  turned as the End Rod is for walls and ceilings.
- **Induction Furnace GUI:** the Grain Dryer's tank frame copied to x 154 for the retorted Mercury (tank at 155,19,
  12×50), with its gauge marks (`tank_gauge`) and a `mercury_fill` fallback in 2 px diagonal mercury bands.

## Ore processing ladder

Made by `tools/ore_ladder_gen.py` and `tools/ore_ladder_textures.py` (the rung items' textures, with the recipes,
definitions, tags and lang). Natural materials, so the vanilla item language: a dark outline in the material's own hue,
light from the top left, and every colour taken from the material's own textures, never invented or pushed brighter.

- **Palettes** (`PALETTES` in the texture script; dark to light), sampled from each material's existing textures:
  - **ORE**: its raw item (vanilla's Raw Iron, Raw Copper and Raw Gold; the mod's Raw Silver, Nickel, Galena,
    Wolframite, Arcite, Fluorite, Spodumene, Uraninite, Rock Salt), or for an ore with none its gem or dust (Diamond,
    Emerald, Lapis, Redstone, Coal, Quartz, Netherite Scrap, Sulfur Dust). The unrefined rungs, Clump and Grit, use it.
  - **PURE**: what it refines into (its ingot, crystal or gem). The Concentrate uses it, and the Amalgam mixes it with
    Mercury.
  - **ACCENT**: a second mineral the raw item already shows (Raw Copper's patina, Raw Bismuth's rainbow, Raw Fluorite's
    green, Raw Uraninite's yellow), dotted into the Clump.
- **Clump** (3x): one of Cody's three clumps (`tools/ore_ladder_refs/clump_a`, `_b`, `_c`), handed out in turn so
  neighbouring ores differ, only its colours changed. They come from the dust the ore ends up as (`DUSTS`; Coal uses Carbon Dust, Redstone vanilla's Redstone Dust),
  so Clump, Grit and dust read as one material: its two outline tones become the dust's darkest shaded to 62% and 80%,
  and its others are spread evenly by brightness along the dust's ramp (blended between its tones), so the shading
  steps evenly. Diamond, Emerald and Lapis have no dust, so theirs is ORE muted to
  45% saturation (`CLUMP_SATURATION`).
- **Grit**: one of Cody's three grit heaps (`tools/ore_ladder_refs/grit_a`, `_b`, `_c`), handed out in turn, recoloured
  exactly as the Clump is (into the dust's colours), so Clump, Grit and dust read as one material.
- **Concentrate** (5x): Cody's crystal cluster (`tools/ore_ladder_refs/concentrate.png`), the same shape for every
  ore, recoloured exactly as the Clump and Grit are (into the dust's colours).
- **Amalgam** (4x): the mod's two original amalgams (Gold and Silver Amalgam as they were before the ladder, kept in
  `tools/ore_ladder_refs/amalgam_a` and `amalgam_b`), used in turn: a grey Mercury blob with specks of the metal. Each
  speck is grown into a 2x2 highlight in the material's refined tones (brightest top left, then two of the next, the
  shadow bottom right) where it fits inside the blob's outline, so the ore reads clearly through the Mercury.
- **Slurries** have no textures of their own: every Slurry and Dirty Slurry is the greyscale `block/fluid/slurry_*`
  tinted (`OreSlurry.tint()`; the Dirty Slurry halfway to a muddy `#5A564C`), and their buckets are the fluid
  container model.

## Fluid textures

Every liquid and the shared gas texture are drawn by `tools/fluid_texture_gen.py` (Corium, Cody's own lava texture
recoloured, and the vanilla-water fluids are left alone). It replaces the earlier re-tones of a few shared frame sets,
which made many fluids the same pattern in different colours.

- **One pattern per liquid.** A seeded value noise (the seed from the fluid's name) that tiles in x and y and loops in
  time (its lattice wraps on all three axes), two octaves, softened with a wrapping 3×3 blur so the lattice never shows.
  Each frame is normalised between its 2nd and 99th percentiles (no frame flashes brighter), raised to the kind's gamma,
  and read along the fluid's own colours (`PALETTES`: its old tones, darkest to lightest, kept as they were) in 12 close
  steps. Its alpha is kept too (translucent fluids stay translucent, at their old median).
- **Still** 16×16 and **flowing** 32×32, 32 frames each, interpolated. Flowing swells are stretched four to one along the
  flow and carried down a whole tile per loop.
- **Kinds** set how a liquid moves (octave cells per tile, the fine octave's weight, time-lattice turns per loop, gamma,
  frametimes still/flowing):
  - *thin* (acids, brines, solutions, Heavy Water, Ethanol, Naphtha): 6 / 12 cells, 0.5, 6 turns, gamma 1.3, 2 / 2;
  - *hot* (Hot Coolant, Hot Heavy Water): 8 / 16, 0.55, 10 turns, 1.3, 2 / 1: smaller, livelier;
  - *milky* (Latex, Sodium Silicate, Lye): 4 / 8, 0.35, 4 turns, gamma 0.9, 3 / 2: soft and flat;
  - *oil* (light fuels and oils): 4 / 10, 0.4, 4 turns, gamma 1.6, 3 / 2: broad swells, sheen on the crests;
  - *thick* (Heavy Oil, crudes, Bitumen, Creosote, High-Level Waste): 3 / 6, 0.3, 3 turns, gamma 1.8, 6 / 4: big, lazy;
  - *molten* (Lead-Bismuth, Lead-Lithium, Fuel Salt and their hot forms): 4 / 8 ridged (lava's crusted veins), 4 turns,
    1.1, 4 / 3;
  - *slurry* (the shared, tinted slurry texture): 5 / 16, 0.6: swells with a fine grain of ground ore through them;
  - *cryo* (Liquid Nitrogen, Liquid Helium): 6 / 14, 0.65, 12 turns, gamma 0.8, 2 / 1: pale and clear, a fast fine
    shimmer as they boil off, little sheen;
  - *glow* (Liquid Experience): 5 / 10, 0.5, 8 turns, 1.4, 2 / 1.
- **Gases** share one greyscale texture the game tints per gas (`block/fluid/steam_*`): near-white vapour (`#D8D8D8` to
  `#FAFAFA` in 12 steps) whose opacity carries the shape, 25 to 70% opaque, a broad slow octave domain-warped by a second
  so the wisps curl rather than blob, plus a fine one. Still 16×16 frametime 3; flowing 32×32 frametime 2, drifting up.
  Hot Helium (the fusion helium loop) is tinted `#F6DCC8`, a warm off-white next to Helium's `#F2F2EE`.
- New fluids get an entry in `LIQUIDS` (and `PALETTES`) and a kind, and the script is re-run. Mercury (the mercury
  line) is drawn the same way by its own generator, and is the reference for the look.

## Fusion tier
- **Accents**: plasma violet (`#2A1A4A #4A2E80 #7A52C8 #A884EC #D8C4FA`), superconducting tape copper-gold
  (`#3E2610 #6A4420 #9A6A30 #C69048 #E8BC70`), tungsten a warm pale grey (`#3A3936 … #BEB9AE`), Lead-Lithium a lilac
  silver (`#2E2A40 … #C0B8DA`), tritium its radioluminescent green (`#1C4424 #2E7A3C #4CB860 #9AF0A8`), the cold line a
  pale cyan (`#2E5A66 #4E8EA0 #7CC0D2 #B4E6F0`). `tools/fusion_texture_gen.py` paints everything here.
- **Tokamak blocks** (`block/fusion/`, the machine steel ramp): the Cryostat Casing is the casing with a riveted flange
  strap across it and a recessed plasma-violet name plate; its top a bolt circle round a recessed blind flange. The
  Vessel Port is a bolted octagonal flange (lit top-left) round a recessed bore. The coils show their winding pack of tape
  turns (a lit row, a shade row, an insulation line) in a recessed steel case: the Central Solenoid's turns run round
  it between collars (its top the turns end-on as rings round the bore), the Toroidal Field Coil's run up it, the Poloidal
  Field Coil's along it under two clamps, the Stellarator Coil's on the diagonal. The First Wall is castellated tungsten
  armour: 4 px tiles each lit top-left, offset 2 px row to row. The Divertor Cassette is four tungsten monoblocks, each
  bored for its cooling tube, over the cassette body and its clamped pipe; its top the targets end-on. The Breeding
  Blanket shows Lead-Lithium channels in a recess. The controller is the nuclear controller face with the plasma's
  violet D-shaped cross-section, power and density bars and the Run (green) and Fast Shutdown (red) buttons. Formed,
  every tokamak block hides (`block/fusion/tokamak_hidden`; the cryostat's ported blocks keep their port plates).
- **Plant casings**: the Cryogenic Plant's cold box is frost-white insulated cladding (`#5E6870 … #DCE4E8`, lit
  top-left, split at 10/16) in a steel frame with the cold line under it; its top a vent. The Cryogenic Distillation
  Column follows the distillation band grammar: frost cladding sheets in rows 0–8, the cold line on row 9, the tray sill
  and the riveted strap; its controller is a screen pane in that band (tray temperatures falling down the column). The
  Tritium Plant is lead (`#2E3440 … #A2AAB8`): a dark glovebox window with its glints over two glove ports, a tritium
  green tell-tale. Controllers are the casing with a screen recess; formed casings and controllers hide
  (`block/fusion/<plant>_hidden`, ported).
- **Single blocks**: the Quench Protection Unit is a dump-resistor cabinet (a louvred vent recess over a hazard
  high-voltage plate). The Lithium Isotope Separator's front is a vapour cell window, a violet laser line across it while
  it works (`_front_on`), over the magnet's tape band; its sides the magnet's turns. The Tritium Extraction Unit's front
  is the bake-out oven door: a target rod (its Li-6 band) standing in the oven, glowing hot while it bakes; its sides
  the heat line in and the tritium line out.
- **Port modules** (Mekanism-style element models, `block/fusion/module/<name>`, 64×64, every face its own painted
  rectangle at 1 texel per px; plates bevelled and riveted from 9 px, round parts octagonal prisms of two crossed pairs
  of boxes, the ramp across each facet, flat caps): each stands on the same riveted mount flange and collar against the
  Vessel Port (north when facing north). The Neutral Beam Injector is a beamline box with the neutraliser on top and the
  ion source at its back (a copper-gold bushing band). The Gyrotron is an upright tube in its frost-cold magnet with a
  tape-coloured collar, a waveguide to the port. The Pellet Injector is a gun barrel into the port with the breech and a
  frost-white pellet magazine. The Gas Puff Valve is a valve body with its piezo actuator (a cyan cap) and gas line. The
  Cryopump is a gate-valve plate and pump body with its cold head and Liquid Helium line on top. The Diagnostics Port is
  a sensor head with a cyan lens and its cable. The Direct Energy Converter is a plated vacuum tank with three
  copper-gold collector grids standing on top, each a step taller toward the back, a white ceramic high-voltage
  bushing (banded) with a violet cap at the back, and two dark feet.
- **Items** (outline `#0C0D0F`): Enriched Lithium Fluoride and Lithium-6 Fluoride are Lithium Fluoride re-toned by
  brightness with a faint teal and a faint violet cast, keeping the dusts' softened shadow side (their ramps' darkest
  tone lifted 30% on the outline and 65% inside, as `tools/dust_shading_gen.py` lifts it); the Lead-Lithium Ingot is
  the lead ingot in lilac silver; the Lithium Target Rod is the Fuel Rod with its band in Li-6 violet. The Arcite-Tungsten Wire is
  Arcforge: Transmission's wire coil (its `tools/wire_texture_gen.py` spool: two black plastic flanges, the winding
  between them lit left of the middle) wound with dark tungsten (`#22211F … #7E7A72`), its arcite core glinting cyan
  (`#7FDCEE`) on every other turn of the lit band. The Superconducting Tape is a round reel: a steel flange rim, the
  copper-gold tape stepping from lit at the top-left to shaded at the bottom-right with one layer line, a steel hub ring
  round an open hole 6 px across. The Superconducting Coil is a toroidal winding: a copper-gold ring (its edges a step
  darker) wound with twelve turns, each parted by a dark line, round an open middle. The Tritium Canister is the Hardened Canister
  with its accents tritium green and a second wall inside the outline. The Activated Component is a block of four
  castellated tungsten tiles, each bevelled (lit top-left, dark bottom-right, its face split lit/shade) and stepping
  darker from the top-left tile to the bottom-right, with a soot streak (its lower edge burnt brown) and a yellow
  radiation tag shaded like a plate.
- **GUIs** (`tools/fusion_gui_gen.py`, the machine panel's frame and recesses):
  - Fusion Reactor (`gui/container/fusion_reactor`, 300×270 on a 512 sheet): the control desk's screen inset across the
    top (7..292 × 15..148) with Page, Run and Fast Shutdown along its bottom (Run the Fission Reactor's Reset button,
    Fast Shutdown its SCRAM stretched to 66 px by its middle columns), four input tanks left of the player inventory, two
    output tanks and an 18×52 FE gauge (the Diesel Generator's stripes) right of it.
  - Remote Handling Arm (176×186): the FE gauge, a 3×3 grid of blue input slots, the arrow, a 3×3 grid of orange output
    slots, the status line, the inventory 104 down.
  - Cryogenic Plant, Cryogenic Distillation Column and Tritium Plant (176×166): the Heavy Water Tower's layout (every
    inset spanning y 16..69): the FE gauge, the input tank, the house screen and one, three or four output tanks.
  - Lithium Isotope Separator (the Induction Furnace's) and Tritium Extraction Unit (the Fiberizer's, its heat track
    shortened to make room for a second tank).

### Fusion Reactor model
- **A large model** ("Large model texturing"), TokamakMesh drawn by FusionReactorRenderer, on its own sheet
  `textures/block/fusion/tokamak_model.png`: the refinery tower's 128×256 large-model sheet copied whole, with the
  tokamak's three tiles in its free bottom row (`tools/tokamak_sheet_gen.py`; rerun when the refinery sheet changes):
  - (32, 240) **First Wall armour**: four castellated tungsten tiles 8×8 (two close greys of brushed grain, lit top/left
    edge `#7E858E`, dark bottom/right `#34383D`, a 1 px gap `#1E2023`);
  - (48, 240) **Divertor targets**: monoblock slats 4 px wide (lit left column, dark right), a dark joint every 8 px;
  - (64, 240) **plasma**: neutral greys only (176–246, lightest along the middle rows, two faint streaks), tinted in
    code so the tint multiplies cleanly.
- Formed, every block hides and the model is the whole machine: the **cryostat**, a plated faceted cylinder over the
  ring's footprint (a facet about a block wide, four-fold so the front falls on a facet's middle; riveted plates laid
  over the shell unrolled, ≤ 64 px, seams only where plates meet), on a skirt and base flange, closed by a bolted top
  flange and a shallow pressed head (bare grain) with the solenoid's access hub on its crown.
- On the wall: **coil ribs** (raised plain plates 6 px wide, 16 or 18 round it over the TF coils; a stellarator's are ten
  helical bands 9 px wide, each turning a fifth of the way round as it rises), two **girth bands** over the PF coil
  layers (3 px, standing 2 px out, so the ribs pass under them), each **Vessel Port** a riveted 14×14 flange with a
  10×10 collar, nozzles to the faces of ports set to a side and of modules, and the **control desk** at the controller
  (the GEN steel cabinet, louvres, a lit screen in a recess). Ribs and bands stop short of viewports, frames, flanges and
  the desk; every stop has an end face.
- **Viewports** follow the Fission Reactor's windows: the Reactor Glass in the wall opens the facets facing it at its row,
  touching glass makes one viewport with one raised 2 px frame, the glass tile's rim and glints (once, top left) over the
  light grey tint pane. Behind each a plated **port duct** runs in toward the axis: into the plasma chamber at its rows,
  else closed by a blanket module's riveted plate.
- **Inside** (built only when a viewport looks into it): the chamber's outer wall (facing in), the centre column and the
  roof in the First Wall tile, the floor in the Divertor tile, tiles at 1:1 on the block rows and carrying on round.
- **The plasma** (drawn only while it burns, full-bright): a D-shaped torus (κ 1.7, δ 0.33; a stellarator's an ellipse
  turning five half-turns round the ring) as a bright core in a halo at 40%, both tinted by temperature: deep pink-violet
  `#C745DB` cool to a pale pink-white `#FFD1F5` hot (D-He3 lilac `#9E80FF` to `#E6E0FF`), stronger as it heats. Its light
  falls on the walls of the ducts into the chamber (the tile's faint rows, drawn with the halo), so a lit viewport reads
  pink from a slant too.

### Fusion plant models and the Remote Handling Arm
- **Cryogenic Plant, Cryogenic Distillation Column and Tritium Plant models** (large models, "Large model texturing",
  on the refinery tower's sheet like the other vessels; FusionPlantMesh and its three meshes, drawn by
  FusionPlantRenderer). Formed, their walls' blocks hide and the model stands on the vessels' plinth, sized to the box,
  with the grating walkway along the front, the controller's panel and the port nozzles. Shared parts:
  - round vessels (skirt, plated CASING shell with a BANDED flange band at each section seam, elliptical head);
  - **vacuum-jacketed transfer lines**: a 1.5 px jacket with a wider bellows ring (2.1 px, 1.5 long, capped both ends)
    every 9 px, a plain flanged elbow block at each bend;
  - **sight glasses**: a steel boss with a dark window (M_CORE_DARK) whose lower 70% shows M_CORE_LIT, full-bright,
    only while the controller is lit (the running list);
  - **windows into a box** (the gloveboxes): a recess with a dark back and sides, a lamp along its top (M_LAMP, running
    list), the glass tile's frame and glints at the mouth (glassPane) and the rivet-tone tint pane a hair behind it, as
    the Fission Reactor's windows.
  - Cryogenic Plant: the cold box is the light generator steel, unriveted (GEN_PLAIN: an insulated casing reads smooth),
    angle posts up its edges, M_FLANGE girder bands every two blocks, a relief stack with a rain cap on its roof; its
    height is capped at 4.5 blocks so the expander column stands proud on a big plant. The expander column (plated, in
    16 px sections) carries the turbo-expander's drum lying on its crown; the compressor skid is a DECK footing, a BANDED
    barrel on saddles with a flanged end, a hazard-striped coupling guard and an M_MOTOR motor; a big plant adds a gas
    buffer vessel behind the skid. The Liquid Nitrogen dewar has a sight glass.
  - Cryogenic Distillation Column: the plated column (radius 18 px, 3 px in from the middle of each side) in 24 px
    tray sections, its head and the narrower condenser drum (radius 10) and vent on top, grating platforms every four
    blocks and a top deck over the head (decks with a well where the ladder comes up), a ladder a block wide up the
    left side (1 px stiles 14 px apart, rungs every 4 px, stand-off brackets every two blocks, no cage), three draw-off
    nozzles with jacketed lines down to the plinth, the reboiler kettle on saddles at its foot with its vapour and
    liquid lines and a sight glass on its end. Its bands are closed underneath, and a plant's control panel runs back
    to the part behind it.
  - Tritium Plant: the glovebox line in the light generator steel (riveted sides, plain front, a dark underside) on
    four-legged stands, each with its lit window and two glove ports (a BANDED ring, its dark glove disc); the line
    leaves the controller's panel clear (a narrower single box fills a short run). Behind: the palladium permeator
    (a POLISHED drum on saddles, BANDED flanged ends), rows of hydride storage beds with their headers, two getter beds,
    the slim isotope column with a sight glass, and a low shield wall of FOOTING along the back.
- **Remote Handling Arm** (block models with packed 16×16 sheets, rule 6, `tools/RemoteHandlingArmModelGen.java`,
  `textures/block/remote_handling_arm/sheet_N`): the mount is a frame against the cryostat wall round a 6 px opening,
  the cradle behind it, and four drive housings that carry the 8×8 single-block port plates at the block's edges (Input
  top and sides, Output underneath, Energy on the back). Flat faces are grain plates with a 1 px lit top/left and dark
  bottom/right edge; the status lamp is flat dark cyan (`#2F6E68`, rim `#1C3A38`) off and `#5FD4C4` with a `#B8F2EA`
  glint on (`remote_handling_arm_on`). The telescoping arm's standalone parts: stage 1 in hazard yellow plates
  (`#D0A41E … #E6B828`, lit `#F0CC50`, dark `#9A7614`) with a steel collar, stage 2 in bright machined steel, the gripper
  a steel wrist and two bright jaws. RemoteHandlingArmRenderer slides stage 1 out 14 px and stage 2 and the gripper
  22 px through the opening into the port (eased), pitching the gripper 20° nose down at full reach.

## Natural stones

Cody's own stone textures (his arc-stone set), recoloured per stone by `tools/stone_texture_gen.py` into `block/stone/`
(Limestone, Dolomite, Slate, Serpentine, Sylvinite, Kimberlite, Pumice, Scoria, Travertine), the same method as his ores
and raw blocks.

- **Sources:** `tools/stone_refs/arc_<kind>_<n>.png`, his 36 tiles: 4 natural, 5 cobble, 7 polished, 6 bricks, 3 small
  bricks, 3 pillars, 4 pillar ends and 4 chiseled. All but one (a true 16×16) were recovered from scaled screenshots:
  each image's texel grid fitted per axis (the screenshots aren't always scaled the same across and down), slivers of
  a neighbouring tile at the edges dropped, and each texel read as the most common colour in its middle. Two crops had
  lost a column, rebuilt from the tile's own pixels: pillar_3's last (its stripes repeat every 4 columns) and
  pillar_end_4's first (its frame's outer border).
- **Varied across the stones:** with 36 tiles for 9 stones × 8 faces, tiles are shared, but each stone's set mixes
  different ones, and two stones that look alike in colour (Limestone and Pumice) share none of their natural, cobble,
  polished, bricks or chiseled tiles. Every tile is used but natural_1 (Limestone took natural_3, as Dolomite, Slate
  and Travertine have, at Cody's pick). `PLAN` lists every face's tile.
- **Pillars:** his three pillar tiles are plain vertical stripes; each stone's pillar side takes one with the border
  cut into it (a capital band lit over shade at the top, a base band lit over darkest at the bottom, a lit left edge
  and shaded right edge, each step at least about two half tones), no extra flutes. pillar_3 is lit at its top and
  shaded at its bottom, which showed a band at every join, so its middle eight rows are laid twice down the face and
  each row brought to the tile's mean (`band:4:12:` then `level:`).
- **Joined pillars:** every pillar side comes in four textures for how it joins the same pillar on its axis
  (StonePillarBlock): `<stone>_pillar` alone (capital and base), `_upper` the capital end of a stack (capital only),
  `_lower` the base end (base only) and `_middle` the shaft (neither), so a stack reads as one column. All four are
  fitted to the ramp from the lone pillar's brightness range, so the capital or base of one doesn't shift its whole
  shaft lighter or darker than the next block's.
- **Worked tiles:** cobble_4 and cobble_5 (Dolomite, Sylvinite, Kimberlite, Pumice) get shading inside their mortar
  (`stones:`): each stone lit a half tone along its top and left edges, shaded along its bottom and right, and a fixed
  scatter of lighter and darker pixels. pillar_end_3 (Sylvinite, Scoria) has its dark grooves and centre raised two half
  tones (`lift:`). pillar_end_4 (Slate, Serpentine, Kimberlite) has its flat outer 2 px ring shaded (`rim:`): lit along
  the top and left, shaded along the bottom and right, with a fixed scatter.
- **Recolouring:** every pixel kept. Each brightness level goes onto the stone's ramp (stepped to 13 half tones),
  centred on the ramp's middle and keeping the tile's own contrast. Limestone's natural and cobbled faces use a greyer
  ramp `#4A4842 #67645C #827E75 #9B988C #B0AEA2 #C5C2B7 #DAD8CE`. natural_3's darkest specks are raised two half tones
  (`LIFT`) on all four stones that use it (Limestone, Dolomite, Slate, Travertine); `SHIFT` and `FLOOR` are empty.
- **Ramps** (7 tones, darkest to lightest): Limestone cream-grey `#4E4A3E → #E0DCC8`; Dolomite pinkish white
  `#5A4A48 → #EADFD8`; Slate blue-black `#14171D → #58626F`; Serpentine muted green
  `#17221B #202F24 #2A3D2F #364D3B #445E49 #57745A #738D6F`; Sylvinite deep red with no whites
  `#2A0F0F #3E1616 #531E1C #6A2824 #82332D #9A4037 #B04F43`; Kimberlite blue-green-black `#151B1C → #5F726D`; Pumice
  light grey `#5E5C58 → #DAD8D2`; Scoria near-black with a faint red cast `#0D0A09 #141010 #1B1615 #231C1A #2C2320 #372B27 #443430`;
  Travertine muted tan `#594A35 #746348 #8F7B5C #A79472 #BCAA8A #CEBEA2 #DFD3BB`.
- **Quicklime** (item): Cody's dust (as Salt) on a warm chalky white `#7A7466 #AEA796 #CFC9B8 #E6E1D2 #F4F1E6 #FCFAF2`,
  warmer and duller than Salt.

## Stone chemistry

The minerals and products made from the natural stones (`tools/stone_minerals_texture_gen.py`, plus
`tools/stone_texture_gen.py` for the two blocks and `tools/fluid_texture_gen.py` for the two liquids), all in the natural
materials' vanilla language.

- **Dusts:** the Iron Dust heap (Cody's dust, its shadow side already softened) with each tone placed by its brightness
  along the dust's own 6-anchor ramp, so every heap keeps the softened shadow; the generator lists them in
  `tools/dust_shading_done.txt` so they're never lifted twice. Each is chosen to read apart from Salt (cool white), Quicklime
  (warm chalk), Silica Dust (warm grey-white) and Wood Ash (warm dark grey):
  - Soda Ash `#C4C7CA → #FFFFFF`: pure white, faintly cool, flatter and brighter than Salt.
  - Calcium Chloride `#8696A8 → #F2F6FB`: off-white with a clear blue cast.
  - Slaked Lime `#B3AEA3 → #F6F5F1`: white, lower in contrast than Quicklime.
  - Gypsum `#A08E86 → #F8F3EF`: warm pearl, faintly pink.
  - Magnesia `#A6A7A7 → #F7F7F4`: chalk white with a hint of grey.
  - Magnesium Dust `#646A73 → #E0E3E7`: light silver-grey, a touch blue.
  - Potassium Hydroxide `#9A8EB2 → #F9F7FD`: white with a lilac tint, more saturated than Potash.
  - Magnesite `#A69A72 → #FAF6E6`: pale cream, yellower than Quicklime.
  - Chromite `#17110F → #A2948A`: near-black brown, its top tone a metallic sheen.
  - Volcanic Ash `#4A4D52 → #AAADB1`: mid grey, cooler than Wood Ash.
  - Agricultural Lime `#5E605A → #D9DBD4`: grey-white with five coarse grains (a darkest grain over a lit pixel).
  - Foundry Sand `#4C482C → #B8B48A`: olive-tan.
- **Magnesium:** the Silver Ingot and banded Silver Block, by rank onto `#4A4F55 #62686F #6E747B #7C828A #9CA2A9 #BEC3C9
  #E2E6EA #FFFFFF` (lighter than silver, none of its blue); the block's face sits in the top five.
- **Cody's picks** (`tools/stone_minerals_refs/`, sampled from his screenshots back onto their 16 px grid and cut from the
  background): each is put back on flat brightness levels (1-D k-means) and recoloured by rank.
  - Magnesium Nugget: his purple nugget, 6 levels onto the magnesium tones above.
  - Calcium Carbide: his grey wedge lump, 7 levels onto a dark grey-blue `#15181E → #737F8D`.
  - Mica: his green sheet, 6 levels onto pale bronze `#5A4426 → #F0DDB2`.
  - Olivine: his red twin gem (two rounded lumps on a diagonal), its 6 tones onto the darker six of bottle green
    `#0F2A12 #163B1A #1E4D22 #2A6430 #3B7D3E #5E9C55` (the palest, `#B8D9A0`, washed the broad faces out).
  - Garnet: his white twin crystal, 7 levels onto pyrope `#2A0610 #47091C #6A0F27 #8E1A33 #B32A43 #D2566A #F6C4CC`.
- **Sandpaper:** drawn: a sheet with a garnet-red grit face (an ordered grain of three reds), its top-right corner turned
  over to show the paper back, outlined.
- **Plaster** and **Magnesia Bricks** (`block/stone/`): Cody's picks, sampled from his screenshots onto their 16 px grid
  (`tools/stone_refs/pick_plaster.png`, `pick_bricks.png`) and recoloured as the stones are: Plaster his soft pink tile on
  warm pearl `#8E877C → #F8F6F1`; Magnesia Bricks his blue-green bricks on chalky grey-white `#6A6660 → #EAE8E2`.
- **Fluids:** Potash Brine *thin*, rosy `#8A6A70 → #EAD8D8`; Potassium Hydroxide Solution *milky*, Lye with a lilac
  cast `#807C88 → #EAE8EE`. Acetylene is a gas on the shared texture, tinted `#F2EEE4`.

## Heat Recovery Steam Generator model

A large model (see "Large model texturing"), built by `HrsgMesh` from `HrsgLayout` on
`block/heat_recovery_steam_generator/hrsg` (`tools/hrsg_texture_gen.py`), after a packaged horizontal HRSG: clad,
skid-mounted, with safety-yellow access steel and teal structural steel, not a bare steel box.

- **Sheet:** the Nuclear Steam Turbine's, with the turbine enamel turned to a heat-resistant aluminium paint. Each pixel
  keeps its value, and the hue goes to a warm 0.11 at under 5% saturation, so the plates, grain and ramps carry over as
  a pale silver. Machine steel stays machine steel. Added on this sheet only:
  - **Corrugated cladding** (`SIDING`, `Steel.SIDING`, rows 320–351 in place of the enamel's scuffed grain): the clean
    aluminium grain with vertical ribs on a 4 px pitch (luminance +14, +5, −3, −16 across it: the crest's lit face, the
    crest, the far flank, the trough's shadow). Plated with the aluminium's edges, so each panel is a few big sheets.
  - **Structural teal** (`TEAL_PLAIN`, `Steel.TEAL`): the machine steel's grain, edges and rivet carried step for step onto
    a teal ramp (field median `#3A736D`; `#10201F` to `#86C2B8`), its field at rows 40–63 (116×24), edge columns at x
    125–127 (rows 128–191), edge rows 237–239 and rivet at (6, 232).
  - **Flat tones** (row 24, 4×4 each, for thin parts only): safety yellow `#F2C94C` lit, `#D9A21B` face, `#9A6F0E` shade
    (`Y_LIT`, `Y`, `Y_DARK`), and teal `#4F918A`, `#3A736D`, `#24504B` (`TEAL_LIT`, `TEAL`, `TEAL_DARK`). A big teal face
    plates in `Steel.TEAL`; yellow only goes on rails, posts, rungs, cage hoops, toe boards, gas lines and the coupling
    guard, none over 4.5 px both ways.
- **Casing:** corrugated cladding (SIDING) on the long sides and ends, an aluminium roof (EN_PLAIN), a dark machine-steel
  base channel, an aluminium cap flashing round the roof edge, corner trims, battens down both sides every two blocks
  (a girt across them halfway up a casing over 44 px tall) and roof stiffeners every two blocks. It stands 4 px up on two
  teal I-beam skids (flanges TEAL_PLAIN, web TEAL_DARK) with cross beams. Bolted access doors (raised EN_PLAIN panels,
  steel hinges and handle) sit between the battens on the front, clear of the ladder, burner registers and feed port.
- **Inlet duct:** dark plated machine steel (PLATE). A straight neck from the turbine with a two-rib bellows expansion
  joint, flaring to the casing over the rest of its 24 px; the mouth is dark (DEEP) in a flanged frame, on teal legs and
  a cross beam. The feedwater pump skid sits under the flare: a teal frame, the pump casing (steel ramp), a yellow
  coupling guard and the motor (M_MOTOR), its discharge running into the casing's base.
- **Outlet section** (the last two blocks, three on a section 6 or 7 wide): clad as the casing, a little inside it, behind
  a dark expansion joint. Over it a **transition hood** of four PLATE faces tapers to a square round the stack's foot.
- **Stack:** dark machine steel (the steel ramp) with stiffening rings every 24 px, an aluminium band (ENAMEL) two fifths
  up, a lip and a dark open mouth. Its round **sampling platform** has a GRATE deck, a yellow toe board, eight yellow
  posts and two 16-sided yellow ring rails, on teal brackets; a grating landing over the hood (teal posts, yellow rails)
  is reached by a yellow ladder from the walkway, and another climbs the stack to the platform.
- **Drums:** two, end to end along the roof behind the walkway, in the aluminium (ENAMEL; dished heads bare grain), each
  with girth bands at its two steel saddles. Each one also has:
  - an insulated steam line (ENAMEL) from its top over to the back and down to the roof, with a stop valve and a red
    handwheel (FE red);
  - two safety valves with vents capped in red;
  - two downcomers (steel) down the back to the bottom header, clipped to the cladding.
  The high-pressure drum also has a manway on its hot head and a red water column on its front.
- **Walkway:** a GRATE strip along the front of the roof the whole length, with yellow posts, top and mid rails and a toe
  board (open where the ladder arrives) and end rails. A **caged ladder** in yellow climbs the front near the hot end:
  stringers, rungs every 3 px, steel stand-offs, and hoops every 7 px from head height with three straps.
- **Control cabinet:** a teal cabinet (TEAL_PLAIN) on the ground at the outlet section's front, with a door seam, hinges,
  a handle and a conduit into the section.
- **Duct Burners:** each one shows on the front as a register: a steel box with a VENT face, its gas line in safety
  yellow running up to the roof through a valve with a red handle.
- **Shimmer:** a faint shimmer of heat-haze particles rises from the stack while the HRSG runs.
- **Loose blocks:**
  - HRSG Casing: the Nuclear Steam Turbine's casing with its enamel in the aluminium, keeping its Hardened tier pips.
  - HRSG Tube Bank: the Steam Generator Tubes' faces, finned (every other row of each tube a step darker), with ends a
    step darker.
  - Duct Burner: the tube frame round a burner register: a recessed dark box with a ring flame holder, fuel spuds round
    it and a cross of bars through it. Its end is a plain face with the fuel header's pipe across it.
- **Hot Exhaust Gas:** the shared gas texture tinted `#C2B2A4`, a dusky warm grey. It is browner than Exhaust Steam and
  greyer than Syngas and Hot Helium.
