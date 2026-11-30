/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.zagdrath.arcforge.block.multiblock.BatteryArrayControllerBlock;
import net.zagdrath.arcforge.block.multiblock.BiogasDigesterControllerBlock;
import net.zagdrath.arcforge.block.multiblock.CubeCasingBlock;
import net.zagdrath.arcforge.block.multiblock.FireboxArrayControllerBlock;
import net.zagdrath.arcforge.block.multiblock.FireboxArrayPart;
import net.zagdrath.arcforge.block.multiblock.DistillationArrayControllerBlock;
import net.zagdrath.arcforge.block.multiblock.PressureGlassBlock;
import net.zagdrath.arcforge.block.multiblock.ShellCasingBlock;
import net.zagdrath.arcforge.block.multiblock.TrayLevelCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ShellMultiblockBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamTurbineArrayBlockEntity;
import net.zagdrath.arcforge.multiblock.BiogasDigesterStructure;
import net.zagdrath.arcforge.multiblock.DistillationStructure;
import net.zagdrath.arcforge.multiblock.BatteryArrayStructure;
import net.zagdrath.arcforge.multiblock.FireboxArrayStructure;
import net.zagdrath.arcforge.multiblock.GreenhouseStructure;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.multiblock.ThermalEvaporatorStructure;

// Connected textures for the steam arrays and Pressure Glass: a formed structure reads as one surface.
// Formed casings that are ports (see MultiblockPorts) show their port plate on their outer faces.
//
// Model JSON (loader "arcforge:connected"): "connect" is "structure" (a casing) or "glass", "textures"
// names base / beam / lip / window, and "fallback" is a
// plain cube used wherever the model is baked on its own. Blockstates use it through the block state model
// type "arcforge:connected" ({"type": "arcforge:connected", "model": <that model>}), which is what sees
// the neighbouring blocks.
//
// Each visible face is built from pieces baked once: the seamless base tile; for casings, 8x8 window
// quadrants wherever glass touches that corner of the face (so every window reaches half a block into
// the casings around it), with a 1px lip where a window quadrant meets a plate quadrant; and a 3px beam
// along each side that is on the structure's outer edge. A formed block draws only its faces on the
// outside of the structure (not toward other parts, nor into the hollow core), so the whole thing is a
// thin skin the machine's renderer can be seen through. Loose casings use their plain model; a loose pane
// shows its base with a lip on all four sides. A formed pane of a Steam Turbine Array draws nothing: that array hides its
// blocks and its renderer draws the whole turbine-generator set.
//
// The Distillation Array's solid column uses two more modes (see ColumnBaked): "column_2x2" for its casings
// and controller (base / beam / roof_nw / roof_ne / roof_sw / roof_se, and front for the controller) and
// "tray_window" for its tray level casings (base / frame / top / bottom). The Biogas Digester's solid tank uses
// "digester" (base / beam / top, and front for the controller; see DigesterBaked), and the Greenhouse Array's frame
// "greenhouse" (the same pieces, joined with the greenhouse's frames and controller instead). The Thermal Evaporator Array's
// tower uses "thermal_evaporator": the same again, joined with its casings, controller and Pressure Glass, drawn as a thin
// skin like the steam arrays (no faces toward the glass or into the hollow core), with "window" and "lip" textures for
// window quadrants: each window reaches half a block into the casings round it, as on the steam and gas turbine arrays
// (see WindowQuadrants.windowedEvaporator). Its renderer draws the inside of that skin. The Firebox Array uses
// "firebox_array", the same skin, joined with its casings, controller and Pressure Glass; each wall casing leaves out the
// face toward the inside of the box (FireboxArrayPart.INWARD), where its renderer draws the firebrick lining. A
// Superheater or Condenser Array larger than 3x3x3 uses "cube_box": the digester's solid skin, joined only with casings
// of the same block in a formed box (box=true). The Battery Array uses "battery_array": the digester's solid skin, joined
// with its casings, controller, cells and regulators; its Pressure Glass counts them as part of it (no beam against them),
// while the casings keep their faces and beams toward the glass, as the Greenhouse Array's frames do. Reservoirs use "reservoir" (glass /
// frame / frame_h / frame_v / frame_corners; see ReservoirModel): touching Reservoirs share one steel frame round their
// outer edges. The Item Reservoir uses "item_reservoir" (panel / rim / rim_h / rim_v / rim_corners and four band_*
// overlays; also ReservoirModel): the blocks of one formed store share rims round its outer edges and a band at each end.
public final class ConnectedModel {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("arcforge", "connected");
    private static final String COLUMN = "column_2x2", TRAY = "tray_window", DIGESTER = "digester", GREENHOUSE = "greenhouse",
            EVAPORATOR = "thermal_evaporator", RESERVOIR = "reservoir", ITEM_RESERVOIR = "item_reservoir", CUBE_BOX = "cube_box", FIREBOX_ARRAY = "firebox_array",
            BATTERY_ARRAY = "battery_array";
    // The tray band's glass: the top 10 px of a side face (the sill and strap are below it).
    private static final int BAND = 10;
    private static final Identifier TRAY_FRAME = Identifier.fromNamespaceAndPath("arcforge", "block/ctm/tray_window_frame");

    // Overlays sit just outside the face they decorate, so they never z-fight with it.
    private static final float WINDOW_OFFSET = 0.0F, LIP_OFFSET = 0.02F, BEAM_OFFSET = 0.04F;
    // A controller's big face picture (the Firebox Array's fire mouth, the Battery Array's charge gauge), over the plate
    // and under the beams.
    private static final float MOUTH_OFFSET = 0.01F;
    // Where a face's overlays for two sides meet (a frame's corners), the left and right ones stand this much further
    // out, so they cover the top and bottom ones instead of z-fighting with them: the corner posts run unbroken.
    private static final float SIDE_STEP = 0.01F;

    // An overlay's offset for one side of a face: left and right a step in front of top and bottom.
    private static float offset(float base, Side side) {
        return side == Side.LEFT || side == Side.RIGHT ? base + SIDE_STEP : base;
    }

    private ConnectedModel() {}

    // Which of a model's n grain versions a block shows: a hash of its position, the same every frame and every load.
    static int grainVariant(BlockPos pos, int n) {
        if (n <= 1) {
            return 0;
        }
        long h = pos.asLong() * 0x9E3779B97F4A7C15L;
        return (int) Math.floorMod(h ^ (h >>> 29), (long) n);
    }

    // --- The model JSON ---

    public record JsonModel(String connect, Map<String, Identifier> textures, Identifier fallback) implements UnbakedModel {
        public boolean glass() {
            return connect.equals("glass");
        }

        public boolean column() {
            return connect.equals(COLUMN) || connect.equals(TRAY);
        }

        public boolean digester() {
            return connect.equals(DIGESTER) || connect.equals(GREENHOUSE) || connect.equals(EVAPORATOR) || connect.equals(CUBE_BOX)
                    || connect.equals(FIREBOX_ARRAY) || connect.equals(BATTERY_ARRAY);
        }

        // Anything that bakes this as an ordinary model gets the plain fallback cube.
        @Override
        public Identifier parent() {
            return fallback;
        }
    }

    public static final class Loader implements UnbakedModelLoader<JsonModel> {
        public static final Loader INSTANCE = new Loader();

        @Override
        public JsonModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            String connect = GsonHelper.getAsString(json, "connect", "structure");
            Map<String, Identifier> textures = new HashMap<>();
            JsonObject textureJson = GsonHelper.getAsJsonObject(json, "textures");
            for (var entry : textureJson.entrySet()) {
                textures.put(entry.getKey(), Identifier.parse(entry.getValue().getAsString()));
            }
            String[] needed = switch (connect) {
                case "glass" -> new String[] { "base", "beam", "lip" };
                case COLUMN -> new String[] { "base", "beam", "roof_nw", "roof_ne", "roof_sw", "roof_se" };
                case TRAY -> new String[] { "base", "frame", "top", "bottom" };
                case DIGESTER, GREENHOUSE, CUBE_BOX, BATTERY_ARRAY -> new String[] { "base", "beam", "top" };
                case EVAPORATOR, FIREBOX_ARRAY -> new String[] { "base", "beam", "top", "window", "lip" };
                case RESERVOIR -> ReservoirModel.FLUID_TEXTURES;
                case ITEM_RESERVOIR -> ReservoirModel.STORE_TEXTURES;
                default -> new String[] { "base", "beam", "lip", "window" };
            };
            for (String required : needed) {
                if (!textures.containsKey(required)) {
                    throw new JsonParseException("Connected model is missing texture '" + required + "'");
                }
            }
            return new JsonModel(connect, textures, Identifier.parse(GsonHelper.getAsString(json, "fallback")));
        }
    }

    // --- The block state model ---

    public record BlockStateUnbaked(Identifier model) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<BlockStateUnbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("model").forGetter(BlockStateUnbaked::model))
                .apply(instance, BlockStateUnbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            ResolvedModel resolved = baker.getModel(model);
            if (!(resolved.wrapped() instanceof JsonModel unbaked)) {
                throw new IllegalStateException("Model " + model + " is not an arcforge:connected model");
            }
            if (unbaked.connect().equals(RESERVOIR) || unbaked.connect().equals(ITEM_RESERVOIR)) {
                return new ReservoirModel(baker, unbaked, model, unbaked.connect().equals(ITEM_RESERVOIR));
            }
            return unbaked.digester() ? new DigesterBaked(baker, unbaked, model)
                    : unbaked.column() ? new ColumnBaked(baker, unbaked, model) : new Baked(baker, unbaked, model);
        }
    }

    // Quadrants of a face, in texture orientation.
    private enum Quad {
        TOP_LEFT(true, false), TOP_RIGHT(true, true), BOTTOM_LEFT(false, false), BOTTOM_RIGHT(false, true);

        final boolean top;
        final boolean right;

        Quad(boolean top, boolean right) {
            this.top = top;
            this.right = right;
        }

        float u0() {
            return right ? 8 : 0;
        }

        float v0() {
            return top ? 0 : 8;
        }

        Quad horizontalNeighbour() {
            return values()[ordinal() ^ 1];
        }

        Quad verticalNeighbour() {
            return values()[ordinal() ^ 2];
        }
    }

    // Sides of a face, in texture orientation; the rotation turns a texture's top edge onto that side.
    private enum Side {
        TOP(Quadrant.R0), RIGHT(Quadrant.R90), BOTTOM(Quadrant.R180), LEFT(Quadrant.R270);

        final Quadrant rotation;

        Side(Quadrant rotation) {
            this.rotation = rotation;
        }
    }

    static final class Baked implements DynamicBlockStateModel {
        private final boolean glass;
        private final Material.Baked particle;
        private final Map<Direction, List<BakedQuad>[]> base;
        // The base's quadrants in each of the model's grain versions ("base", "base_v1" ...; see grainVariant), the first
        // the model's own: a formed block picks one by its position, so a big shell's grain doesn't repeat block by block.
        private final List<Map<Direction, List<BakedQuad>[]>> baseVersions = new ArrayList<>();
        private final Map<Direction, List<BakedQuad>[]> window = new EnumMap<>(Direction.class);
        // Lips of a window quadrant toward its horizontal / vertical neighbour.
        private final Map<Direction, List<BakedQuad>[]> lipAcross = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> lipUpDown = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> beam = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> edgeLip = new EnumMap<>(Direction.class);
        private final PortOverlays ports;
        private final int materialFlags;

        @SuppressWarnings("unchecked")
        Baked(ModelBaker baker, JsonModel unbaked, Identifier name) {
            this.glass = unbaked.glass();
            Identifier particleId = unbaked.textures().getOrDefault("particle", unbaked.textures().get("base"));
            this.particle = material(baker, particleId, name);
            Material.Baked baseTexture = material(baker, unbaked.textures().get("base"), name);
            List<Material.Baked> baseTextures = new ArrayList<>(List.of(baseTexture));
            while (unbaked.textures().containsKey("base_v" + baseTextures.size())) {
                baseTextures.add(material(baker, unbaked.textures().get("base_v" + baseTextures.size()), name));
            }
            for (int k = 0; k < baseTextures.size(); k++) {
                baseVersions.add(new EnumMap<>(Direction.class));
            }
            this.base = baseVersions.getFirst();
            Material.Baked beamTexture = material(baker, unbaked.textures().get("beam"), name);
            Material.Baked beamShadow = shadow(baker, unbaked.textures().get("beam"), name);
            Material.Baked lipTexture = material(baker, unbaked.textures().get("lip"), name);
            Material.Baked lipShadow = shadow(baker, unbaked.textures().get("lip"), name);
            Material.Baked windowTexture = glass ? baseTexture : material(baker, unbaked.textures().get("window"), name);
            this.ports = new PortOverlays(baker, name);
            int flags = ports.materialFlags();
            for (Direction face : Direction.values()) {
                List<BakedQuad>[] baseQuads = new List[4];
                List<BakedQuad>[] windowQuads = new List[4];
                List<BakedQuad>[] across = new List[4];
                List<BakedQuad>[] upDown = new List[4];
                for (Quad quad : Quad.values()) {
                    float u0 = quad.u0(), v0 = quad.v0();
                    baseQuads[quad.ordinal()] = List.of(bake(baker, face, u0, v0, u0 + 8, v0 + 8, 0, baseTexture, u0, v0, u0 + 8, v0 + 8, Quadrant.R0));
                    windowQuads[quad.ordinal()] = List.of(bake(baker, face, u0, v0, u0 + 8, v0 + 8, WINDOW_OFFSET, windowTexture, u0, v0, u0 + 8, v0 + 8, Quadrant.R0));
                    // The lip runs along the quadrant's inner edges (the face's centre lines): the first
                    // 8px of the lip texture, its top edge turned onto that side.
                    Side acrossSide = quad.right ? Side.LEFT : Side.RIGHT;
                    Side upDownSide = quad.top ? Side.BOTTOM : Side.TOP;
                    across[quad.ordinal()] = bakeShadowed(baker, face, u0, v0, u0 + 8, v0 + 8, offset(LIP_OFFSET, acrossSide), lipTexture, lipShadow, 0, 0, 8, 8, acrossSide.rotation);
                    upDown[quad.ordinal()] = bakeShadowed(baker, face, u0, v0, u0 + 8, v0 + 8, LIP_OFFSET, lipTexture, lipShadow, 0, 0, 8, 8, upDownSide.rotation);
                }
                List<BakedQuad>[] beams = new List[4];
                List<BakedQuad>[] edges = new List[4];
                for (Side side : Side.values()) {
                    beams[side.ordinal()] = bakeShadowed(baker, face, 0, 0, 16, 16, offset(BEAM_OFFSET, side), beamTexture, beamShadow, 0, 0, 16, 16, side.rotation);
                    edges[side.ordinal()] = bakeShadowed(baker, face, 0, 0, 16, 16, offset(LIP_OFFSET, side), lipTexture, lipShadow, 0, 0, 16, 16, side.rotation);
                }
                base.put(face, baseQuads);
                for (int k = 1; k < baseTextures.size(); k++) {
                    List<BakedQuad>[] versionQuads = new List[4];
                    for (Quad quad : Quad.values()) {
                        float u0 = quad.u0(), v0 = quad.v0();
                        versionQuads[quad.ordinal()] = List.of(bake(baker, face, u0, v0, u0 + 8, v0 + 8, 0, baseTextures.get(k), u0, v0, u0 + 8, v0 + 8, Quadrant.R0));
                        flags |= versionQuads[quad.ordinal()].getFirst().materialInfo().flags();
                    }
                    baseVersions.get(k).put(face, versionQuads);
                }
                window.put(face, windowQuads);
                lipAcross.put(face, across);
                lipUpDown.put(face, upDown);
                beam.put(face, beams);
                edgeLip.put(face, edges);
                for (List<BakedQuad>[] set : List.of(baseQuads, windowQuads, across, upDown, beams, edges)) {
                    for (List<BakedQuad> quads : set) {
                        for (BakedQuad quad : quads) {
                            flags |= quad.materialInfo().flags();
                        }
                    }
                }
            }
            this.materialFlags = flags;
        }

        static Material.Baked material(ModelBaker baker, Identifier id, Identifier name) {
            return baker.materials().get(new Material(id), () -> name.toString());
        }

        // The beam and lip textures are solid rows with a 1px soft shadow cast onto the glass beside them. A quad goes in
        // the translucent layer if any pixel it shows is part-transparent, and translucent blocks draw after the clear
        // fluids block entities draw (which don't write depth, see ArcforgeRenderTypes), so a beam baked as one quad
        // painted its solid rows over the fluid in a tank or Reservoir behind it. The shadow rows are their own texture
        // ("<texture>_shadow"), drawn as a second quad over the same rectangle, so the solid rows stay cutout.
        private static final Set<String> SHADOWED = Set.of("arcforge:block/ctm/column_beam", "arcforge:block/ctm/window_lip",
                "arcforge:block/firebox_array/beam", "arcforge:block/battery_array/beam");

        static Material.@Nullable Baked shadow(ModelBaker baker, @Nullable Identifier id, Identifier name) {
            return id != null && SHADOWED.contains(id.toString()) ? material(baker, id.withSuffix("_shadow"), name) : null;
        }

        // bake, plus the same rectangle in shadow (if there is one).
        static List<BakedQuad> bakeShadowed(ModelBaker baker, Direction face, float u0, float v0, float u1, float v1, float offset,
                Material.Baked texture, Material.@Nullable Baked shadow, float tu0, float tv0, float tu1, float tv1, Quadrant rotation) {
            BakedQuad solid = bake(baker, face, u0, v0, u1, v1, offset, texture, tu0, tv0, tu1, tv1, rotation);
            return shadow == null ? List.of(solid) : List.of(solid, bake(baker, face, u0, v0, u1, v1, offset, shadow, tu0, tv0, tu1, tv1, rotation));
        }

        // A zero-thickness quad on one face: the face-local rectangle (u right, v down, in pixels) offset
        // outwards, showing the texture region (tu0, tv0)-(tu1, tv1) turned by rotation.
        static BakedQuad bake(ModelBaker baker, Direction face, float u0, float v0, float u1, float v1, float offset,
                Material.Baked texture, float tu0, float tv0, float tu1, float tv1, Quadrant rotation) {
            Vector3f from = new Vector3f();
            Vector3f to = new Vector3f();
            // Inverse of the default face UVs, so the rectangle shows the matching part of the texture.
            switch (face) {
                case DOWN -> { from.set(u0, -offset, 16 - v1); to.set(u1, -offset, 16 - v0); }
                case UP -> { from.set(u0, 16 + offset, v0); to.set(u1, 16 + offset, v1); }
                case NORTH -> { from.set(16 - u1, 16 - v1, -offset); to.set(16 - u0, 16 - v0, -offset); }
                case SOUTH -> { from.set(u0, 16 - v1, 16 + offset); to.set(u1, 16 - v0, 16 + offset); }
                case WEST -> { from.set(-offset, 16 - v1, u0); to.set(-offset, 16 - v0, u1); }
                case EAST -> { from.set(16 + offset, 16 - v1, 16 - u1); to.set(16 + offset, 16 - v0, 16 - u0); }
            }
            CuboidFace cuboidFace = new CuboidFace(null, CuboidFace.NO_TINT, "", new CuboidFace.UVs(tu0, tv0, tu1, tv1), rotation);
            return FaceBakery.bakeQuad(baker, from, to, cuboidFace, texture, face, BlockModelRotation.IDENTITY, null, null, 0);
        }

        // --- Picking the pieces ---

        private static boolean isPart(BlockState state) {
            return ShellCasingBlock.isFormed(state) || PressureGlassBlock.isFormed(state) || GreenhouseStructure.isFormedPart(state)
                    || ThermalEvaporatorStructure.isFormedPart(state) || BatteryArrayStructure.isFormedPart(state);
        }

        // Air enclosed by the structure on two axes: the hollow core.
        private static boolean isCore(BlockAndTintGetter level, BlockPos pos) {
            if (!level.getBlockState(pos).isAir()) {
                return false;
            }
            int enclosed = 0;
            for (Direction.Axis axis : Direction.Axis.values()) {
                Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
                if (isPart(level.getBlockState(pos.relative(positive))) && isPart(level.getBlockState(pos.relative(positive.getOpposite())))) {
                    enclosed++;
                }
            }
            return enclosed >= 2;
        }

        // The shell the casing or pane at pos is part of: a casing's own, or for a pane the first casing found by walking out
        // across the panes beside it (a window can fill a wall). Null if none is found (or it hasn't reached the client).
        private static ShellStructure.@Nullable Shell shellAt(BlockAndTintGetter level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof ShellMultiblockBlockEntity part) {
                return part.getShell();
            }
            for (Direction direction : Direction.values()) {
                BlockPos.MutableBlockPos at = pos.mutable();
                for (int step = 0; step < 16; step++) {
                    at.move(direction);
                    if (level.getBlockEntity(at) instanceof ShellMultiblockBlockEntity part) {
                        ShellStructure.Shell shell = part.getShell();
                        if (shell != null && shell.contains(pos)) {
                            return shell;
                        }
                        break;
                    }
                    if (!PressureGlassBlock.isFormed(level.getBlockState(at))) {
                        break;
                    }
                }
            }
            return null;
        }

        // Whether the formed pane at pos is a window of a Steam Turbine Array or a Gas Turbine Array, which hide their
        // blocks (their renderers draw the whole turbine-generator set, windows and all): the first casing found walking out across the panes beside it.
        private static boolean inSteamTurbine(BlockAndTintGetter level, BlockPos pos) {
            for (Direction direction : Direction.values()) {
                BlockPos.MutableBlockPos at = pos.mutable();
                for (int step = 0; step < 16; step++) {
                    at.move(direction);
                    if (level.getBlockEntity(at) instanceof ShellMultiblockBlockEntity part) {
                        ShellStructure.Shell shell = part.getShell();
                        if (shell != null && shell.contains(pos)) {
                            return part instanceof SteamTurbineArrayBlockEntity
                                    || part instanceof net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
                        }
                        break;
                    }
                    if (!PressureGlassBlock.isFormed(level.getBlockState(at))) {
                        break;
                    }
                }
            }
            return false;
        }

        private static Direction sideDirection(Direction face, Side side) {
            return switch (side) {
                case TOP -> WindowQuadrants.up(face);
                case BOTTOM -> WindowQuadrants.up(face).getOpposite();
                case RIGHT -> WindowQuadrants.right(face);
                case LEFT -> WindowQuadrants.right(face).getOpposite();
            };
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            QuadCollection.Builder quads = new QuadCollection.Builder();
            boolean formed = isPart(state);
            if (glass && formed && inSteamTurbine(level, pos)) {
                return;
            }
            // A casing knows its shell, so it leaves out every face into the hollow inside, however big the shell is.
            ShellStructure.Shell shell = formed ? shellAt(level, pos) : null;
            for (Direction face : Direction.values()) {
                if (!formed) {
                    // A loose pane: its base and a lip all round, culled like glass.
                    for (List<BakedQuad> piece : base.get(face)) {
                        piece.forEach(quad -> quads.addCulledFace(face, quad));
                    }
                    for (List<BakedQuad> piece : edgeLip.get(face)) {
                        piece.forEach(quad -> quads.addCulledFace(face, quad));
                    }
                    continue;
                }
                BlockPos across = pos.relative(face);
                if (isPart(level.getBlockState(across)) || isCore(level, across) || shell != null && shell.isCore(across)) {
                    continue;
                }
                List<BakedQuad> faceQuads = new ArrayList<>();
                pickFace(level, pos, state, face, faceQuads);
                BakedQuad port = ports.get(MultiblockPorts.get(level, pos, face), face);
                if (port != null) {
                    faceQuads.add(port);
                }
                faceQuads.forEach(quads::addUnculledFace);
            }
            parts.add(new SimpleModelWrapper(quads.build(), true, particle));
        }

        private void pickFace(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face, List<BakedQuad> out) {
            if (glass) {
                for (List<BakedQuad> piece : base.get(face)) {
                    out.addAll(piece);
                }
            } else {
                boolean[] windowed = new boolean[4];
                for (Quad quad : Quad.values()) {
                    windowed[quad.ordinal()] = WindowQuadrants.windowed(level, pos, face, quad.top, quad.right);
                }
                List<BakedQuad>[] bases = baseVersions.get(grainVariant(pos, baseVersions.size())).get(face);
                for (Quad quad : Quad.values()) {
                    int i = quad.ordinal();
                    out.addAll(windowed[i] ? window.get(face)[i] : bases[i]);
                    if (windowed[i] && !windowed[quad.horizontalNeighbour().ordinal()]) {
                        out.addAll(lipAcross.get(face)[i]);
                    }
                    if (windowed[i] && !windowed[quad.verticalNeighbour().ordinal()]) {
                        out.addAll(lipUpDown.get(face)[i]);
                    }
                }
            }
            for (Side side : Side.values()) {
                if (!isPart(level.getBlockState(pos.relative(sideDirection(face, side))))) {
                    out.addAll(beam.get(face)[side.ordinal()]);
                }
            }
        }

        @Override
        public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return null;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        @BakedQuad.MaterialFlags
        public int materialFlags() {
            return materialFlags;
        }
    }

    // The Biogas Digester's solid 3x3x3 tank: a formed block draws each face that isn't against another block of the tank
    // (culled like any block). Side faces show the banded plate ("base") and the top face the lid ("top"), each with a 2px
    // beam along every edge of the face whose neighbour that way isn't part of the tank, so beams run round the tank's
    // edges and corners only. The controller shows its "front" (sight glass and gauge) on the side it faces instead of the
    // plate. Formed ports show their plate.
    private static final class DigesterBaked implements DynamicBlockStateModel {
        private final Material.Baked particle;
        // The plate and lid, and (skins) their quadrants, in each of the model's grain versions ("base", "base_v1" ...;
        // see grainVariant): one per version, the first the model's own.
        private final List<Map<Direction, List<BakedQuad>>> baseVersions = new ArrayList<>();
        private final List<Map<Direction, List<BakedQuad>[]>> baseQuadVersions = new ArrayList<>();
        private final Map<Direction, List<BakedQuad>> base;
        private final Map<Direction, List<BakedQuad>> front = new EnumMap<>(Direction.class);
        // The Thermal Evaporator Array's thin skin with window quadrants (null for the others): each face's base and
        // window in 8x8 quadrants, and the lips of a window quadrant toward its horizontal / vertical neighbour.
        private final boolean skin;
        private final Map<Direction, List<BakedQuad>[]> baseQuads;
        private final Map<Direction, List<BakedQuad>[]> windowQuads = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> lipAcross = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> lipUpDown = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>[]> beams = new EnumMap<>(Direction.class);
        private final PortOverlays ports;
        private final int materialFlags;
        // A controller's big face picture (one 32x32 picture, 2 blocks square), centred on the controller: its block and
        // half of each block round it. The Firebox Array's fire mouth ("mouth", "mouth_on", by LIT) or the Battery
        // Array's charge gauge ("gauge_0" ... "gauge_4", by CHARGE); see overlayState. By [face][state][piece], piece =
        // (a + 1) + 3 * (b + 1) for the block a to the right of the controller and b above it (each -1, 0 or 1); null
        // without one.
        private final List<BakedQuad> @Nullable [][][] mouth;

        @SuppressWarnings("unchecked")
        DigesterBaked(ModelBaker baker, JsonModel unbaked, Identifier name) {
            Map<String, Identifier> textures = unbaked.textures();
            this.sameBlock = unbaked.connect().equals(CUBE_BOX);
            this.firebox = unbaked.connect().equals(FIREBOX_ARRAY);
            this.part = switch (unbaked.connect()) {
                case GREENHOUSE -> GreenhouseStructure::isFormedPart;
                case CUBE_BOX -> CubeCasingBlock::isBox;
                case FIREBOX_ARRAY -> state -> FireboxArrayStructure.isFormedPart(state) || PressureGlassBlock.isFormed(state);
                // A solid box: it joins its casings, controller, cells and regulators, and draws its faces toward its
                // windows (with a beam round each), so the glass shows the cells inside, never the inside of a casing.
                case BATTERY_ARRAY -> BatteryArrayStructure::isFormedPart;
                // The tower's glass counts as part of it: no faces or beams toward a pane, so its windows run on into
                // the casings' window quadrants.
                case EVAPORATOR -> state -> ThermalEvaporatorStructure.isFormedPart(state) || PressureGlassBlock.isFormed(state);
                default -> BiogasDigesterStructure::isFormedPart;
            };
            this.skin = unbaked.connect().equals(EVAPORATOR) || firebox;
            this.particle = Baked.material(baker, textures.getOrDefault("particle", textures.get("base")), name);
            // Grain versions: "base_v1", "base_v2" ... (and "top_v<k>", else the lid stays "top"), so a big face's steel
            // grain doesn't repeat block by block (the Firebox Array's; see tools/firebox_array_texture_gen.py).
            int versions = 1;
            while (textures.containsKey("base_v" + versions)) {
                versions++;
            }
            for (int k = 0; k < versions; k++) {
                baseVersions.add(new EnumMap<>(Direction.class));
                baseQuadVersions.add(new EnumMap<>(Direction.class));
            }
            this.base = baseVersions.getFirst();
            this.baseQuads = baseQuadVersions.getFirst();
            Material.Baked[] sideTextures = new Material.Baked[versions], tops = new Material.Baked[versions], bottoms = new Material.Baked[versions];
            for (int k = 0; k < versions; k++) {
                String suffix = k == 0 ? "" : "_v" + k;
                sideTextures[k] = Baked.material(baker, textures.get("base" + suffix), name);
                Identifier topId = textures.getOrDefault("top" + suffix, textures.get("top"));
                tops[k] = Baked.material(baker, topId, name);
                bottoms[k] = Baked.material(baker, textures.getOrDefault("bottom" + suffix, textures.getOrDefault("bottom", topId)), name);
            }
            Material.Baked beam = Baked.material(baker, textures.get("beam"), name);
            Material.Baked beamShadow = Baked.shadow(baker, textures.get("beam"), name);
            Material.Baked lipShadow = skin ? Baked.shadow(baker, textures.get("lip"), name) : null;
            Material.Baked frontTexture = textures.containsKey("front") ? Baked.material(baker, textures.get("front"), name) : null;
            Material.Baked windowTexture = skin ? Baked.material(baker, textures.get("window"), name) : null;
            Material.Baked lipTexture = skin ? Baked.material(baker, textures.get("lip"), name) : null;
            this.ports = new PortOverlays(baker, name);
            int flags = ports.materialFlags();
            List<Identifier> overlayIds = new ArrayList<>();
            if (textures.containsKey("mouth") && textures.containsKey("mouth_on")) {
                overlayIds.add(textures.get("mouth"));
                overlayIds.add(textures.get("mouth_on"));
            } else {
                for (int n = 0; textures.containsKey("gauge_" + n); n++) {
                    overlayIds.add(textures.get("gauge_" + n));
                }
            }
            if (!overlayIds.isEmpty()) {
                Material.Baked[] mouthTextures = new Material.Baked[overlayIds.size()];
                for (int k = 0; k < mouthTextures.length; k++) {
                    mouthTextures[k] = Baked.material(baker, overlayIds.get(k), name);
                }
                this.mouth = new List[6][mouthTextures.length][9];
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    for (int lit = 0; lit < mouthTextures.length; lit++) {
                        for (int b = -1; b <= 1; b++) {
                            for (int a = -1; a <= 1; a++) {
                                // The block's share of the mouth (block px, texture orientation; the mouth runs from 8 px
                                // before the controller's block to 8 px past it both ways), and where that is in the
                                // picture (sprite units, 16 across its 32 px each way).
                                float x0 = Math.max(0, -8 - 16 * a), x1 = Math.min(16, 24 - 16 * a);
                                float y0 = Math.max(0, -8 + 16 * b), y1 = Math.min(16, 24 + 16 * b);
                                float u0 = (x0 + 16 * a + 8) / 2.0F, u1 = (x1 + 16 * a + 8) / 2.0F;
                                float v0 = (y0 - 16 * b + 8) / 2.0F, v1 = (y1 - 16 * b + 8) / 2.0F;
                                BakedQuad quad = Baked.bake(baker, face, x0, y0, x1, y1, MOUTH_OFFSET, mouthTextures[lit], u0, v0, u1, v1, Quadrant.R0);
                                mouth[face.ordinal()][lit][(a + 1) + 3 * (b + 1)] = List.of(quad);
                                flags |= quad.materialInfo().flags();
                            }
                        }
                    }
                }
            } else {
                this.mouth = null;
            }
            for (Direction face : Direction.values()) {
                for (int k = 0; k < versions; k++) {
                    Material.Baked version = face == Direction.UP ? tops[k] : face == Direction.DOWN ? bottoms[k] : sideTextures[k];
                    baseVersions.get(k).put(face, List.of(Baked.bake(baker, face, 0, 0, 16, 16, 0, version, 0, 0, 16, 16, Quadrant.R0)));
                    if (windowTexture != null && lipTexture != null) {
                        List<BakedQuad>[] bases = new List[4];
                        for (Quad quad : Quad.values()) {
                            float u0 = quad.u0(), v0 = quad.v0();
                            bases[quad.ordinal()] = List.of(Baked.bake(baker, face, u0, v0, u0 + 8, v0 + 8, 0, version, u0, v0, u0 + 8, v0 + 8, Quadrant.R0));
                        }
                        baseQuadVersions.get(k).put(face, bases);
                    }
                }
                if (frontTexture != null && face.getAxis().isHorizontal()) {
                    front.put(face, List.of(Baked.bake(baker, face, 0, 0, 16, 16, 0, frontTexture, 0, 0, 16, 16, Quadrant.R0)));
                }
                if (windowTexture != null && lipTexture != null) {
                    List<BakedQuad>[] windows = new List[4];
                    List<BakedQuad>[] across = new List[4];
                    List<BakedQuad>[] upDown = new List[4];
                    for (Quad quad : Quad.values()) {
                        float u0 = quad.u0(), v0 = quad.v0();
                        windows[quad.ordinal()] = List.of(Baked.bake(baker, face, u0, v0, u0 + 8, v0 + 8, WINDOW_OFFSET, windowTexture, u0, v0, u0 + 8, v0 + 8, Quadrant.R0));
                        Side acrossSide = quad.right ? Side.LEFT : Side.RIGHT;
                        Side upDownSide = quad.top ? Side.BOTTOM : Side.TOP;
                        across[quad.ordinal()] = Baked.bakeShadowed(baker, face, u0, v0, u0 + 8, v0 + 8, offset(LIP_OFFSET, acrossSide), lipTexture, lipShadow, 0, 0, 8, 8, acrossSide.rotation);
                        upDown[quad.ordinal()] = Baked.bakeShadowed(baker, face, u0, v0, u0 + 8, v0 + 8, LIP_OFFSET, lipTexture, lipShadow, 0, 0, 8, 8, upDownSide.rotation);
                    }
                    windowQuads.put(face, windows);
                    lipAcross.put(face, across);
                    lipUpDown.put(face, upDown);
                }
                List<BakedQuad>[] sides = new List[4];
                for (Side edge : Side.values()) {
                    sides[edge.ordinal()] = Baked.bakeShadowed(baker, face, 0, 0, 16, 16, offset(BEAM_OFFSET, edge), beam, beamShadow, 0, 0, 16, 16, edge.rotation);
                }
                beams.put(face, sides);
            }
            List<Map<Direction, List<BakedQuad>>> faceSets = new ArrayList<>(baseVersions);
            faceSets.add(front);
            for (Map<Direction, List<BakedQuad>> set : faceSets) {
                for (List<BakedQuad> quads : set.values()) {
                    for (BakedQuad quad : quads) {
                        flags |= quad.materialInfo().flags();
                    }
                }
            }
            List<List<BakedQuad>[]> pieces = new ArrayList<>(beams.values());
            for (Map<Direction, List<BakedQuad>[]> set : List.of(windowQuads, lipAcross, lipUpDown)) {
                pieces.addAll(set.values());
            }
            for (Map<Direction, List<BakedQuad>[]> set : baseQuadVersions) {
                pieces.addAll(set.values());
            }
            for (List<BakedQuad>[] sides : pieces) {
                for (List<BakedQuad> quads : sides) {
                    for (BakedQuad quad : quads) {
                        flags |= quad.materialInfo().flags();
                    }
                }
            }
            this.materialFlags = flags;
        }

        // Which blocks count as the same structure: the digester's parts, or the greenhouse's frames and controller.
        private final Predicate<BlockState> part;
        // A box joins only casings of its own block (a Superheater box beside a Condenser box keeps its edges).
        private final boolean sameBlock;
        // The Firebox Array: windows by WindowQuadrants.windowed, and no face toward the inside of the box.
        private final boolean firebox;

        private boolean joins(BlockState self, BlockState other) {
            return isPart(other) && (!sameBlock || other.getBlock() == self.getBlock());
        }

        private boolean isPart(BlockState state) {
            return part.test(state);
        }

        // Air walled in on all four sides by the structure (or its formed Pressure Glass): a hollow core.
        private boolean isCore(BlockAndTintGetter level, BlockPos pos) {
            if (!level.getBlockState(pos).isAir()) {
                return false;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState wall = level.getBlockState(pos.relative(side));
                if (!isPart(wall) && !PressureGlassBlock.isFormed(wall)) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            QuadCollection.Builder quads = new QuadCollection.Builder();
            boolean formed = isPart(state);
            Direction facing = state.hasProperty(BiogasDigesterControllerBlock.FACING) ? state.getValue(BiogasDigesterControllerBlock.FACING) : null;
            Direction inward = formed && firebox ? FireboxArrayPart.inward(state) : null;
            int version = grainVariant(pos, baseVersions.size());
            for (Direction face : Direction.values()) {
                if (formed && joins(state, level.getBlockState(pos.relative(face)))) {
                    continue;
                }
                // A skin draws nothing into the hollow core: its renderer draws the inside of the walls.
                if (formed && skin && (face == inward || isCore(level, pos.relative(face)))) {
                    continue;
                }
                List<BakedQuad> faceQuads = new ArrayList<>();
                if (face == facing && front.containsKey(face)) {
                    faceQuads.addAll(front.get(face));
                } else if (formed && skin) {
                    addWindowed(level, pos, face, faceQuads, baseQuadVersions.get(version));
                } else {
                    faceQuads.addAll(baseVersions.get(version).get(face));
                }
                if (formed && mouth != null && face.getAxis().isHorizontal()) {
                    addMouth(level, pos, face, faceQuads);
                }
                for (Side edge : Side.values()) {
                    if (!formed || !joins(state, level.getBlockState(pos.relative(Baked.sideDirection(face, edge))))) {
                        faceQuads.addAll(beams.get(face)[edge.ordinal()]);
                    }
                }
                BakedQuad port = formed ? ports.get(MultiblockPorts.get(level, pos, face), face) : null;
                if (port != null) {
                    faceQuads.add(port);
                }
                faceQuads.forEach(quad -> quads.addCulledFace(face, quad));
            }
            parts.add(new SimpleModelWrapper(quads.build(), true, particle));
        }

        // The controller's picture on this face (the fire mouth or the charge gauge), if this block is the controller or
        // round it (see mouth): the controller facing out of this face, in this block or one of the eight round it.
        private void addMouth(BlockAndTintGetter level, BlockPos pos, Direction face, List<BakedQuad> out) {
            Direction right = Baked.sideDirection(face, Side.RIGHT), up = Baked.sideDirection(face, Side.TOP);
            for (int b = -1; b <= 1; b++) {
                for (int a = -1; a <= 1; a++) {
                    BlockState controller = level.getBlockState(pos.relative(right, -a).relative(up, -b));
                    int shown = overlayState(controller, face);
                    if (shown >= 0) {
                        if (shown < mouth[face.ordinal()].length) {
                            out.addAll(mouth[face.ordinal()][shown][(a + 1) + 3 * (b + 1)]);
                        }
                        return;
                    }
                }
            }
        }

        // Which picture a formed controller facing out of this face shows (-1 if this isn't one): the Firebox Array's
        // mouth lit or idle, or the Battery Array's gauge at its CHARGE.
        private static int overlayState(BlockState state, Direction face) {
            if (state.getBlock() instanceof FireboxArrayControllerBlock && state.getValue(FireboxArrayControllerBlock.FORMED)
                    && state.getValue(FireboxArrayControllerBlock.FACING) == face) {
                return state.getValue(FireboxArrayControllerBlock.LIT) ? 1 : 0;
            }
            if (state.getBlock() instanceof BatteryArrayControllerBlock && state.getValue(BatteryArrayControllerBlock.FORMED)
                    && state.getValue(BatteryArrayControllerBlock.FACING) == face) {
                return state.getValue(BatteryArrayControllerBlock.CHARGE);
            }
            return -1;
        }

        // A skin face in quadrants: window wherever Pressure Glass touches that corner of the face, with a lip where a
        // window quadrant meets a plate quadrant (as Baked does for the steam arrays).
        private void addWindowed(BlockAndTintGetter level, BlockPos pos, Direction face, List<BakedQuad> out,
                Map<Direction, List<BakedQuad>[]> baseQuads) {
            boolean[] windowed = new boolean[4];
            for (Quad quad : Quad.values()) {
                windowed[quad.ordinal()] = firebox ? WindowQuadrants.windowed(level, pos, face, quad.top, quad.right)
                        : WindowQuadrants.windowedEvaporator(level, pos, face, quad.top, quad.right);
            }
            for (Quad quad : Quad.values()) {
                int i = quad.ordinal();
                out.addAll(windowed[i] ? windowQuads.get(face)[i] : baseQuads.get(face)[i]);
                if (windowed[i] && !windowed[quad.horizontalNeighbour().ordinal()]) {
                    out.addAll(lipAcross.get(face)[i]);
                }
                if (windowed[i] && !windowed[quad.verticalNeighbour().ordinal()]) {
                    out.addAll(lipUpDown.get(face)[i]);
                }
            }
        }

        @Override
        public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return null;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        @BakedQuad.MaterialFlags
        public int materialFlags() {
            return materialFlags;
        }
    }

    // The Distillation Array's column: a formed block draws each face that isn't against another block of
    // the column (culled like any block). Casings show the plate, with a 2px beam along every edge of the
    // face whose neighbour in that direction isn't part of the column (so beams only run up the four
    // vertical edges and round the top and bottom); the top shows its quarter of the roof hatch. Tray level
    // casings show their glass, with a frame wherever the neighbour on that side isn't a tray, so the
    // windows of one layer merge. The controller is set into the tray band the same way on each of its side
    // faces: its display on the front, a louvred panel (the "side" texture) on the others, each with the
    // frame wherever its neighbour isn't a tray, and trays leave out their frame toward it. On a side face
    // the band's frame closes the glass only: none along the bottom (the sill does that), and the left and
    // right run down the top BAND px, stopping at the sill. Arrays built against each other don't join: each
    // column keeps its own beams, frames and roof hatch (see sameColumn).
    private static final class ColumnBaked implements DynamicBlockStateModel {
        private final boolean tray;
        private final Material.Baked particle;
        private final Map<Direction, List<BakedQuad>> base = new EnumMap<>(Direction.class);
        private final Map<Direction, List<BakedQuad>> front = new EnumMap<>(Direction.class);
        // The controller's other side faces: a panel in the tray band.
        private final Map<Direction, List<BakedQuad>> panel = new EnumMap<>(Direction.class);
        // Beams (casings) or the window frame (trays), by side of the face.
        private final Map<Direction, List<BakedQuad>[]> edges = new EnumMap<>(Direction.class);
        // The controller's display: the window frame round it, by side.
        private final Map<Direction, List<BakedQuad>[]> frontFrame = new EnumMap<>(Direction.class);
        // The roof quarters, by [east][south].
        private final List<BakedQuad>[][] roof;
        private final PortOverlays ports;
        private final int materialFlags;

        @SuppressWarnings("unchecked")
        ColumnBaked(ModelBaker baker, JsonModel unbaked, Identifier name) {
            this.tray = unbaked.connect().equals(TRAY);
            Map<String, Identifier> textures = unbaked.textures();
            this.particle = Baked.material(baker, textures.getOrDefault("particle", textures.get("base")), name);
            Material.Baked baseTexture = Baked.material(baker, textures.get("base"), name);
            Material.Baked edgeTexture = Baked.material(baker, textures.get(tray ? "frame" : "beam"), name);
            Material.Baked frontTexture = textures.containsKey("front") ? Baked.material(baker, textures.get("front"), name) : null;
            Material.Baked innerTexture = textures.containsKey("inner") ? Baked.material(baker, textures.get("inner"), name) : null;
            Material.Baked frameTexture = frontTexture != null ? Baked.material(baker, textures.getOrDefault("frame", TRAY_FRAME), name) : null;
            Material.Baked sideTexture = textures.containsKey("side") ? Baked.material(baker, textures.get("side"), name) : null;
            this.ports = new PortOverlays(baker, name);
            int flags = ports.materialFlags();
            for (Direction face : Direction.values()) {
                Material.Baked texture = baseTexture;
                if (tray && face.getAxis().isVertical()) {
                    texture = Baked.material(baker, textures.get(face == Direction.UP ? "top" : "bottom"), name);
                }
                base.put(face, List.of(Baked.bake(baker, face, 0, 0, 16, 16, 0, texture, 0, 0, 16, 16, Quadrant.R0)));
                if (frontTexture != null) {
                    front.put(face, List.of(Baked.bake(baker, face, 0, 0, 16, 16, 0, frontTexture, 0, 0, 16, 16, Quadrant.R0)));
                }
                if (sideTexture != null && face.getAxis().isHorizontal()) {
                    panel.put(face, List.of(Baked.bake(baker, face, 0, 0, 16, 16, 0, sideTexture, 0, 0, 16, 16, Quadrant.R0)));
                }
                List<BakedQuad>[] sides = new List[4];
                for (Side side : Side.values()) {
                    sides[side.ordinal()] = tray ? bandFrame(baker, face, side, edgeTexture)
                            : List.of(Baked.bake(baker, face, 0, 0, 16, 16, offset(BEAM_OFFSET, side), edgeTexture, 0, 0, 16, 16, side.rotation));
                }
                edges.put(face, sides);
                if (frameTexture != null) {
                    List<BakedQuad>[] frames = new List[4];
                    for (Side side : Side.values()) {
                        frames[side.ordinal()] = bandFrame(baker, face, side, frameTexture);
                    }
                    frontFrame.put(face, frames);
                }
            }
            this.roof = new List[2][2];
            if (!tray) {
                String[][] names = { { "roof_nw", "roof_sw" }, { "roof_ne", "roof_se" } };
                for (int east = 0; east < 2; east++) {
                    for (int south = 0; south < 2; south++) {
                        roof[east][south] = List.of(Baked.bake(baker, Direction.UP, 0, 0, 16, 16, 0,
                                Baked.material(baker, textures.get(names[east][south]), name), 0, 0, 16, 16, Quadrant.R0));
                    }
                }
            }
            for (Map<Direction, List<BakedQuad>> set : List.of(base, front, panel)) {
                for (List<BakedQuad> quads : set.values()) {
                    for (BakedQuad quad : quads) {
                        flags |= quad.materialInfo().flags();
                    }
                }
            }
            for (List<BakedQuad>[] sides : frontFrame.values()) {
                for (List<BakedQuad> quads : sides) {
                    for (BakedQuad quad : quads) {
                        flags |= quad.materialInfo().flags();
                    }
                }
            }
            for (List<BakedQuad>[] sides : edges.values()) {
                for (List<BakedQuad> quads : sides) {
                    for (BakedQuad quad : quads) {
                        flags |= quad.materialInfo().flags();
                    }
                }
            }
            this.materialFlags = flags;
        }

        private static boolean isPart(BlockState state) {
            return DistillationStructure.isFormedPart(state);
        }

        // How far partner looks back along a row of formed parts (as far as shellAt walks across panes).
        private static final int ROW = 16;

        // The side, on a horizontal axis, of the block pos pairs with in its column. Columns are exactly 2 across and
        // never overlap, so along a row of formed parts (arrays side by side) the parts pair off from the row's start.
        private static Direction partner(BlockAndTintGetter level, BlockPos pos, Direction.Axis axis) {
            Direction back = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
            BlockPos.MutableBlockPos at = pos.mutable();
            int behind = 0;
            while (behind < ROW && isPart(level.getBlockState(at.move(back)))) {
                behind++;
            }
            return behind % 2 == 0 ? back.getOpposite() : back;
        }

        // Whether the block beside pos that way is part of the same column, not of an array built against it. Above or
        // below, a formed part is in the same column if it pairs the same way (a column can't form on top of another).
        private static boolean sameColumn(BlockAndTintGetter level, BlockPos pos, Direction direction) {
            BlockPos other = pos.relative(direction);
            if (!isPart(level.getBlockState(other))) {
                return false;
            }
            if (direction.getAxis().isHorizontal()) {
                return partner(level, pos, direction.getAxis()) == direction;
            }
            return partner(level, pos, Direction.Axis.X) == partner(level, other, Direction.Axis.X)
                    && partner(level, pos, Direction.Axis.Z) == partner(level, other, Direction.Axis.Z);
        }

        // The glass band's frame on one side of a face. On a side face it closes the glass only: nothing along
        // the bottom (the sill closes it), and the left and right frames cover just the top BAND px, so they
        // stop at the sill instead of running down over it and the strap. The top and bottom faces keep a
        // frame all round. (The frame texture is the same all along its length, so the clipped quads take
        // any BAND px of it, turned like the full ones.)
        private static List<BakedQuad> bandFrame(ModelBaker baker, Direction face, Side side, Material.Baked texture) {
            if (face.getAxis().isVertical()) {
                return List.of(Baked.bake(baker, face, 0, 0, 16, 16, offset(BEAM_OFFSET, side), texture, 0, 0, 16, 16, side.rotation));
            }
            return switch (side) {
                case TOP -> List.of(Baked.bake(baker, face, 0, 0, 16, 16, BEAM_OFFSET, texture, 0, 0, 16, 16, side.rotation));
                case LEFT, RIGHT -> List.of(Baked.bake(baker, face, 0, 0, 16, BAND, offset(BEAM_OFFSET, side), texture, 0, 0, BAND, 16, side.rotation));
                case BOTTOM -> List.of();
            };
        }

        // A formed port shows its plate on its face (if that's drawn, i.e. on the outside).
        private void addPort(BlockAndTintGetter level, BlockPos pos, boolean formed, Direction face, List<BakedQuad> out) {
            BakedQuad port = formed ? ports.get(MultiblockPorts.get(level, pos, face), face) : null;
            if (port != null) {
                out.add(port);
            }
        }

        // Whether a neighbour's face on this side of the column is glass-banded: a tray, or any side face of the
        // controller (its display or its panel).
        private static boolean isTray(BlockState state, Direction face) {
            if (!isPart(state)) {
                return false;
            }
            return state.getBlock() instanceof TrayLevelCasingBlock
                    || state.getBlock() instanceof DistillationArrayControllerBlock && face.getAxis().isHorizontal();
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            QuadCollection.Builder quads = new QuadCollection.Builder();
            boolean formed = isPart(state);
            Direction facing = state.hasProperty(DistillationArrayControllerBlock.FACING) ? state.getValue(DistillationArrayControllerBlock.FACING) : null;
            for (Direction face : Direction.values()) {
                if (formed && isPart(level.getBlockState(pos.relative(face)))) {
                    continue;
                }
                List<BakedQuad> faceQuads = new ArrayList<>();
                // The controller's banded faces: its display on the front, its panel on the other sides.
                List<BakedQuad> banded = face == facing ? front.get(face) : formed ? panel.get(face) : null;
                if (banded != null) {
                    faceQuads.addAll(banded);
                    for (Side side : Side.values()) {
                        Direction toward = Baked.sideDirection(face, side);
                        if (formed && !(isTray(level.getBlockState(pos.relative(toward)), face) && sameColumn(level, pos, toward))) {
                            faceQuads.addAll(frontFrame.get(face)[side.ordinal()]);
                        }
                    }
                    addPort(level, pos, formed, face, faceQuads);
                    faceQuads.forEach(quad -> quads.addCulledFace(face, quad));
                    continue;
                } else if (face == Direction.UP && !tray && formed) {
                    int east = partner(level, pos, Direction.Axis.X) == Direction.WEST ? 1 : 0;
                    int south = partner(level, pos, Direction.Axis.Z) == Direction.NORTH ? 1 : 0;
                    faceQuads.addAll(roof[east][south]);
                } else {
                    faceQuads.addAll(base.get(face));
                }
                for (Side side : Side.values()) {
                    Direction toward = Baked.sideDirection(face, side);
                    boolean joined = sameColumn(level, pos, toward) && (!tray || isTray(level.getBlockState(pos.relative(toward)), face));
                    if (formed && !joined) {
                        faceQuads.addAll(edges.get(face)[side.ordinal()]);
                    }
                }
                addPort(level, pos, formed, face, faceQuads);
                faceQuads.forEach(quad -> quads.addCulledFace(face, quad));
            }
            parts.add(new SimpleModelWrapper(quads.build(), true, particle));
        }

        @Override
        public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return null;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        @BakedQuad.MaterialFlags
        public int materialFlags() {
            return materialFlags;
        }
    }
}
