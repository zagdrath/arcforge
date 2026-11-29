/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.renderer.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.block.multiblock.CubeCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.client.renderer.ArcforgeRenderTypes;
import net.zagdrath.arcforge.client.renderer.ChunkMeshes;
import net.zagdrath.arcforge.client.renderer.LargeModels;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayMesh;
import net.zagdrath.arcforge.steam.ModelMesh;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;

// Draws a formed Electrolyzing Array from its centre as one compact alkaline water electrolysis plant
// (ElectrolyzingArrayMesh, on the sheet block/electrolyzing_array/electrolyzer), turned with the cube's front; its casings
// draw nothing but their port plates. The still model, with a nozzle out to each port (or a blind flange on an empty
// bay), is built once (and again when the ports change, checked every second, or the front turns) and baked into the
// chunk mesh (ChunkMeshes). Each frame this draws:
// - the secondary holder's marker band, tinted with the gas in its tank (its tank's colour; untinted when empty);
// - the electrolyte behind the window and the two sight strips, in the input's colour, its level following the input
//   tank (and sloshing a little while it runs, up close);
// - while it runs (the centre is lit): the rectifier's screen full-bright and, up close, bubbles rising through the
//   window and the sight glasses. Past simpleMovingPartsFrom the bubbles and the slosh stop; past stillPartsOnlyFrom the
//   screen isn't drawn either (see LargeModels).
public class ElectrolyzingArrayRenderer implements StructureRenderer<ElectrolyzingArrayBlockEntity, ElectrolyzingArrayRenderer.State> {
    public static final Identifier SHEET = Identifier.fromNamespaceAndPath(Arcforge.MODID, "block/electrolyzing_array/electrolyzer");
    private static final int PORT_SCAN_INTERVAL = 20;
    private static final float[] EMPTY = new float[0];
    // The electrolyte's level behind the glasses: this much of each with an empty input tank, this much more when full.
    private static final float LEVEL_EMPTY = 0.25F, LEVEL_SPAN = 0.6F;

    private final Map<ElectrolyzingArrayBlockEntity, Built> built = new WeakHashMap<>();

    private static final class Built {
        final Direction front;
        final ModelFrame frame;
        final ElectrolyzingArrayMesh mesh;
        final float[] glow, marker;
        // The bubbles' frames for the levels they were built at (rebuilt when the levels move).
        final float[][] bubbles = new float[ElectrolyzingArrayMesh.BUBBLE_FRAMES][];
        int bubbleLevels = -1;
        List<ModelMesh.Port> ports;
        float[] solid = EMPTY, cutout = EMPTY;
        long scanned;

        Built(Direction front, List<ModelMesh.Port> ports) {
            this.front = front;
            this.frame = ModelFrame.toward(front, 3, 3, 3);
            this.mesh = new ElectrolyzingArrayMesh(frame.alongX(), frame.flip());
            this.ports = ports;
            this.glow = mesh.buildGlow();
            this.marker = mesh.buildMarker();
            rebuild();
        }

        void rebuild() {
            float[][] parts = mesh.buildStatic(ports);
            solid = parts[0];
            cutout = parts[1];
        }

        float[] bubbles(int frame, float level) {
            int key = Math.round(level * 64);
            if (key != bubbleLevels) {
                java.util.Arrays.fill(bubbles, null);
                bubbleLevels = key;
            }
            int i = Math.floorMod(frame, bubbles.length);
            if (bubbles[i] == null) {
                bubbles[i] = mesh.buildBubbles(i, level, level, level);
            }
            return bubbles[i];
        }
    }

    public static class State extends BlockEntityRenderState {
        public boolean formed;
        public float[] glow = EMPTY, marker = EMPTY, bubbles = EMPTY;
        public int markerColor = 0xFFFFFFFF;
        public float[][] liquids = new float[0][];
        public @Nullable TextureAtlasSprite liquidSprite;
        public int liquidColor = 0xFFFFFFFF, liquidLight;
        public @Nullable TextureAtlasSprite sheet;
        public int light;
    }

    public ElectrolyzingArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean bakes() {
        return true;
    }

    @Override
    public boolean bakesStill(ElectrolyzingArrayBlockEntity array) {
        return ChunkMeshes.isBaked(array, MeshRendering.SOLID, MeshRendering.GLASS);
    }

    @Override
    public void extractRenderState(ElectrolyzingArrayBlockEntity array, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        StructureRenderer.super.extractRenderState(array, state, partialTicks, cameraPosition, breakProgress);
        Level level = array.getLevel();
        state.formed = level != null && array.isFormed();
        state.glow = EMPTY;
        state.bubbles = EMPTY;
        state.liquids = new float[0][];
        if (level == null || !state.formed) {
            built.remove(array);
            ChunkMeshes.remove(array);
            return;
        }
        Direction front = array.getBlockState().getValue(CubeCasingBlock.FACING);
        BlockPos min = array.getBlockPos().offset(-1, -1, -1);
        long time = level.getGameTime();
        Built model = built.get(array);
        if (model == null || model.front != front) {
            model = new Built(front, ports(level, min, ModelFrame.toward(front, 3, 3, 3)));
            model.scanned = time;
            built.put(array, model);
        } else if (Math.abs(time - model.scanned) >= PORT_SCAN_INTERVAL) {
            model.scanned = time;
            List<ModelMesh.Port> ports = ports(level, min, model.frame);
            if (!ports.equals(model.ports)) {
                model.ports = ports;
                model.rebuild();
            }
        }
        TextureAtlasSprite sheet = SteamBoilerArrayRenderer.sprite(SHEET);
        int light = LightCoordsUtil.getLightCoords(level, array.getBlockPos().above(2));
        state.sheet = sheet;
        state.light = light;
        Built bakedModel = model;
        java.util.function.BooleanSupplier stands = () -> array.isFormed() && array.getBlockState().getValue(CubeCasingBlock.FACING) == front
                && built.get(array) == bakedModel;
        MeshRendering.bake(array, MeshRendering.SOLID, min, ChunkSectionLayer.SOLID, model.solid, sheet, light, stands);
        MeshRendering.bake(array, MeshRendering.GLASS, min, ChunkSectionLayer.CUTOUT, model.cutout, sheet, light, stands);

        // The secondary holder's band, in its gas's colour.
        state.marker = model.marker;
        state.markerColor = tint(ElectrolyzingArrayBlockEntity.fluidOf(array.getSecondary()));

        boolean running = array.getBlockState().getValue(CubeCasingBlock.LIT);
        LargeModels.Detail detail = LargeModels.detail(getRenderBoundingBox(array), cameraPosition);
        float now = time + partialTicks;

        // The electrolyte: the input's fluid (water when it's empty: the cell's own), its level following the input tank.
        FilteredFluidTank input = array.getInput();
        Fluid fluid = input.getAmount() > 0 ? input.getResource(0).getFluid() : Fluids.WATER;
        float fill = input.getCapacity() > 0 ? (float) input.getAmount() / input.getCapacity() : 0.0F;
        float slosh = running && detail == LargeModels.Detail.FULL ? Mth.sin(now * 0.3F) * 0.02F : 0.0F;
        float level0 = Mth.clamp(LEVEL_EMPTY + LEVEL_SPAN * fill + slosh, 0.05F, 0.95F);
        var fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        state.liquidSprite = fluidModel.stillMaterial().sprite();
        FluidStack stack = new FluidStack(fluid, 1000);
        state.liquidColor = (fluidModel.fluidTintSource() != null ? fluidModel.fluidTintSource().colorAsStack(stack) : -1) | 0xFF000000;
        state.liquidLight = LightCoordsUtil.lightCoordsWithEmission(light, stack.getFluidType().getLightLevel(stack));
        state.liquids = model.mesh.liquidBoxes(level0, level0, level0);

        if (running) {
            if (detail != LargeModels.Detail.STILL) {
                state.glow = model.glow;
            }
            if (detail == LargeModels.Detail.FULL) {
                // A step every two ticks, offset by the position so arrays don't bubble in step.
                int step = (int) Math.floorMod((time + array.getBlockPos().asLong()) / 2, (long) ElectrolyzingArrayMesh.BUBBLE_FRAMES);
                state.bubbles = model.bubbles(step, Math.round(level0 * 16) / 16.0F);
            }
        }
    }

    // A fluid's colour as its model tints it (white for none or untinted).
    private static int tint(Fluid fluid) {
        if (fluid == Fluids.EMPTY) {
            return 0xFFFFFFFF;
        }
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        return (model.fluidTintSource() != null ? model.fluidTintSource().colorAsStack(new FluidStack(fluid, 1000)) : -1) | 0xFF000000;
    }

    // The ports on the cube's outer faces, in the model's frame.
    private static List<ModelMesh.Port> ports(Level level, BlockPos min, ModelFrame frame) {
        List<BlockPos> parts = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(2, 2, 2))) {
            parts.add(pos.immutable());
        }
        BlockPos max = min.offset(2, 2, 2);
        return MeshRendering.ports(level, parts, pos -> pos.getX() >= min.getX() && pos.getY() >= min.getY() && pos.getZ() >= min.getZ()
                && pos.getX() <= max.getX() && pos.getY() <= max.getY() && pos.getZ() <= max.getZ(), min, frame);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        ChunkMeshes.submitHeld(state, poseStack, collector);
        TextureAtlasSprite sheet = state.sheet;
        if (!state.formed || sheet == null) {
            return;
        }
        poseStack.pushPose();
        // From the centre to the cube's minimum corner, where the model is laid out.
        poseStack.translate(-1.0F, -1.0F, -1.0F);
        int light = state.light;
        float[] marker = state.marker;
        int markerColor = state.markerColor;
        if (marker.length > 0) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(sheet.atlasLocation()),
                    (pose, buffer) -> emitTinted(pose, buffer, marker, sheet, light, markerColor));
        }
        TextureAtlasSprite liquid = state.liquidSprite;
        if (liquid != null) {
            int color = state.liquidColor, liquidLight = state.liquidLight;
            for (float[] box : state.liquids) {
                collector.submitCustomGeometry(poseStack, ArcforgeRenderTypes.fluid(liquid, color),
                        (pose, buffer) -> FluidBoxes.box(pose, buffer, liquid, color, liquidLight, box[0], box[1], box[2], box[3], box[4], box[5]));
            }
        }
        float[] bubbles = state.bubbles;
        if (bubbles.length > 0) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(sheet.atlasLocation()),
                    (pose, buffer) -> MeshRendering.emit(pose, buffer, bubbles, sheet, light));
        }
        float[] glow = state.glow;
        if (glow.length > 0) {
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(sheet.atlasLocation()),
                    (pose, buffer) -> MeshRendering.emit(pose, buffer, glow, sheet, LightCoordsUtil.FULL_BRIGHT));
        }
        poseStack.popPose();
    }

    // As MeshRendering.emit, each face's block shade multiplied by a colour.
    private static void emitTinted(PoseStack.Pose pose, VertexConsumer buffer, float[] data, TextureAtlasSprite sheet, int light, int color) {
        int r = color >> 16 & 0xFF, g = color >> 8 & 0xFF, b = color & 0xFF;
        for (int i = 0; i + 7 < data.length; i += 8) {
            float nx = data[i + 5], ny = data[i + 6], nz = data[i + 7];
            float shade = nx * nx * 0.6F + ny * ny * (ny > 0.0F ? 1.0F : 0.5F) + nz * nz * 0.8F;
            buffer.addVertex(pose, data[i], data[i + 1], data[i + 2])
                    .setColor(Math.round(r * shade), Math.round(g * shade), Math.round(b * shade), 255)
                    .setUv(sheet.getU(data[i + 3]), sheet.getV(data[i + 4]))
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    @Override
    public AABB getRenderBoundingBox(ElectrolyzingArrayBlockEntity array) {
        return new AABB(array.getBlockPos()).inflate(1.0);
    }
}
