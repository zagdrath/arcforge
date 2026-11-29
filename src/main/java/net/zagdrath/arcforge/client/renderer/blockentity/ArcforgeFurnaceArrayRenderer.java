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

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.block.multiblock.CubeCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.client.renderer.ChunkMeshes;
import net.zagdrath.arcforge.client.renderer.LargeModels;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayMesh;
import net.zagdrath.arcforge.steam.ModelMesh;

// Draws a formed Arcforge Furnace Array from its centre as one compact electric arc furnace (ArcforgeFurnaceArrayMesh,
// on the sheet block/arcforge_furnace_array/furnace), turned with the cube's front; its casings draw nothing but their port
// plates. The still model, with a nozzle out to each port, is built once (and again when the ports change, checked every
// second, or the front turns) and baked into the chunk mesh (ChunkMeshes). While the arc burns (the centre is lit) this
// draws the glow full-bright: the door's slot, the electrodes' glands, the tapping stream and the duct's throat, flickering
// up close; past simpleMovingPartsFrom it holds steady, past stillPartsOnlyFrom it isn't drawn (see LargeModels).
public class ArcforgeFurnaceArrayRenderer implements StructureRenderer<ArcforgeFurnaceArrayBlockEntity, ArcforgeFurnaceArrayRenderer.State> {
    public static final Identifier SHEET = Identifier.fromNamespaceAndPath(Arcforge.MODID, "block/arcforge_furnace_array/furnace");
    private static final int PORT_SCAN_INTERVAL = 20;
    private static final float[] EMPTY = new float[0];

    private final Map<ArcforgeFurnaceArrayBlockEntity, Built> built = new WeakHashMap<>();

    private static final class Built {
        final Direction front;
        final ModelFrame frame;
        final ArcforgeFurnaceArrayMesh mesh;
        final float[][] glow = new float[ArcforgeFurnaceArrayMesh.GLOW_VARIANTS][];
        List<ModelMesh.Port> ports;
        float[] solid = EMPTY, cutout = EMPTY;
        long scanned;

        Built(Direction front, List<ModelMesh.Port> ports) {
            this.front = front;
            this.frame = ModelFrame.toward(front, 3, 3, 3);
            this.mesh = new ArcforgeFurnaceArrayMesh(frame.alongX(), frame.flip());
            this.ports = ports;
            for (int i = 0; i < glow.length; i++) {
                glow[i] = mesh.buildGlow(i);
            }
            rebuild();
        }

        void rebuild() {
            float[][] parts = mesh.buildStatic(ports);
            solid = parts[0];
            cutout = parts[1];
        }
    }

    public static class State extends BlockEntityRenderState {
        public boolean formed;
        public float[] glow = EMPTY;
        public @Nullable TextureAtlasSprite sheet;
    }

    public ArcforgeFurnaceArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean bakes() {
        return true;
    }

    @Override
    public boolean bakesStill(ArcforgeFurnaceArrayBlockEntity array) {
        return ChunkMeshes.isBaked(array, MeshRendering.SOLID, MeshRendering.GLASS);
    }

    @Override
    public void extractRenderState(ArcforgeFurnaceArrayBlockEntity array, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        StructureRenderer.super.extractRenderState(array, state, partialTicks, cameraPosition, breakProgress);
        Level level = array.getLevel();
        state.formed = level != null && array.isFormed();
        state.glow = EMPTY;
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
        Built bakedModel = model;
        java.util.function.BooleanSupplier stands = () -> array.isFormed() && array.getBlockState().getValue(CubeCasingBlock.FACING) == front
                && built.get(array) == bakedModel;
        MeshRendering.bake(array, MeshRendering.SOLID, min, ChunkSectionLayer.SOLID, model.solid, sheet, light, stands);
        MeshRendering.bake(array, MeshRendering.GLASS, min, ChunkSectionLayer.CUTOUT, model.cutout, sheet, light, stands);
        if (!array.getBlockState().getValue(CubeCasingBlock.LIT)) {
            return;
        }
        switch (LargeModels.detail(getRenderBoundingBox(array), cameraPosition)) {
            case FULL -> {
                // The arc's flicker: a step every two ticks, picked from the time and the position so arrays don't pulse together.
                long step = (time + array.getBlockPos().asLong()) / 2;
                int variant = (int) Math.floorMod(step * 0x9E3779B97F4A7C15L >>> 33, (long) ArcforgeFurnaceArrayMesh.GLOW_VARIANTS);
                state.glow = model.glow[variant];
            }
            case SIMPLE -> state.glow = model.glow[0];
            case STILL -> {}
        }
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
        if (!state.formed || sheet == null || state.glow.length == 0) {
            return;
        }
        poseStack.pushPose();
        // From the centre to the cube's minimum corner, where the model is laid out.
        poseStack.translate(-1.0F, -1.0F, -1.0F);
        float[] glow = state.glow;
        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(sheet.atlasLocation()),
                (pose, buffer) -> MeshRendering.emit(pose, buffer, glow, sheet, LightCoordsUtil.FULL_BRIGHT));
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(ArcforgeFurnaceArrayBlockEntity array) {
        return new AABB(array.getBlockPos()).inflate(1.0);
    }
}
