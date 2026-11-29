/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.renderer.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Matrix4f;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.multiblock.SteamTurbineArrayBlockEntity;
import net.zagdrath.arcforge.client.renderer.ChunkMeshes;
import net.zagdrath.arcforge.client.renderer.LargeModels;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortFaces;
import net.zagdrath.arcforge.multiblock.PortHolder;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.TurbineLayout;
import net.zagdrath.arcforge.steam.TurbineMesh;

// Draws a formed Steam Turbine Array as one turbine-generator set along its axis (its blocks draw nothing but their port
// plates): the plinth, the casings, pedestals, crossover and generator from its TurbineLayout, built by TurbineMesh on
// the model sheet block/steam_turbine_array/turbine, with a nozzle from the model out to each port. The still parts are
// built once (and again when the ports change, checked every second) and baked into the chunk mesh (ChunkMeshes), so
// this renderer only draws the rotor (shaft, couplings and the blades seen through each casing's windows): built once
// at rest and drawn turned to the rotor's angle (see SteamTurbineArrayBlockEntity.advanceAngle), so the spin-up and
// coast-down show on it. Past simpleMovingPartsFrom the rotor is a few plain discs standing still, and past
// stillPartsOnlyFrom it isn't drawn at all (see LargeModels).
public class SteamTurbineArrayRenderer implements ShellMultiblockRenderer<SteamTurbineArrayBlockEntity, SteamTurbineArrayRenderer.State> {
    public static final Identifier SHEET = Identifier.fromNamespaceAndPath(Arcforge.MODID, "block/steam_turbine_array/turbine");
    // How often (ticks) the ports are looked at again.
    private static final int PORT_SCAN_INTERVAL = 20;
    private static final float[] EMPTY = new float[0];

    // The built model of each turbine, kept until its shape, front or ports change.
    private final Map<SteamTurbineArrayBlockEntity, Built> built = new WeakHashMap<>();

    private static final class Built {
        final ShellStructure.Shell shell;
        final Direction front;
        final boolean generatorLow;
        final TurbineMesh mesh;
        final float[] rotor, rotorLod;
        final float[] axis;
        final AABB rotorBox;
        List<TurbineMesh.Port> ports;
        float[] solid = EMPTY, glass = EMPTY;
        long scanned;

        Built(ShellStructure.Shell shell, Direction front, boolean generatorLow, List<TurbineMesh.Port> ports) {
            this.shell = shell;
            this.front = front;
            this.generatorLow = generatorLow;
            this.mesh = new TurbineMesh(TurbineLayout.of(shell, front, generatorLow), shell.axis() == Direction.Axis.X);
            this.ports = ports;
            this.rotor = mesh.buildRotor(0.0F);
            this.rotorLod = mesh.buildRotorLod();
            this.axis = mesh.rotorAxis();
            this.rotorBox = MeshRendering.bounds(shell.min(), rotor, rotorLod).inflate(0.5);
            rebuild();
        }

        void rebuild() {
            float[][] parts = mesh.buildStatic(ports);
            solid = parts[0];
            glass = parts[1];
        }
    }

    public static class State extends BlockEntityRenderState {
        public boolean formed;
        public float[] rotor = EMPTY;
        public @Nullable Matrix4f turn;
        public @Nullable TextureAtlasSprite sheet;
        public int light;
    }

    public SteamTurbineArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean bakes() {
        return true;
    }

    @Override
    public boolean bakesStill(SteamTurbineArrayBlockEntity turbine) {
        return ChunkMeshes.isBaked(turbine, MeshRendering.SOLID, MeshRendering.GLASS);
    }

    // Only the rotor is drawn here; the rest is in the chunk mesh.
    @Override
    public AABB getRenderBoundingBox(SteamTurbineArrayBlockEntity turbine) {
        Built model = built.get(turbine);
        return model != null && model.shell.equals(turbine.getShell()) ? model.rotorBox : turbine.getRenderBox();
    }

    @Override
    public void extractRenderState(SteamTurbineArrayBlockEntity turbine, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        ShellMultiblockRenderer.super.extractRenderState(turbine, state, partialTicks, cameraPosition, breakProgress);
        ShellStructure.Shell shell = turbine.getShell();
        Level level = turbine.getLevel();
        state.formed = turbine.isMaster() && shell != null && level != null;
        state.rotor = EMPTY;
        if (!state.formed || shell == null || level == null) {
            built.remove(turbine);
            ChunkMeshes.remove(turbine);
            return;
        }
        Direction front = turbine.getFacing();
        boolean generatorLow = turbine.isGeneratorLow();
        Built model = built.get(turbine);
        long time = level.getGameTime();
        if (model == null || !model.shell.equals(shell) || model.front != front || model.generatorLow != generatorLow) {
            model = new Built(shell, front, generatorLow, ports(level, shell, generatorLow));
            model.scanned = time;
            built.put(turbine, model);
        } else if (Math.abs(time - model.scanned) >= PORT_SCAN_INTERVAL) {
            model.scanned = time;
            List<TurbineMesh.Port> ports = ports(level, shell, generatorLow);
            if (!ports.equals(model.ports)) {
                model.ports = ports;
                model.rebuild();
            }
        }
        TextureAtlasSprite sheet = SteamBoilerArrayRenderer.sprite(SHEET);
        int light = LightCoordsUtil.getLightCoords(level, shell.centre());
        state.sheet = sheet;
        state.light = light;
        // The still parts into the chunk mesh (nothing happens while they're as last baked).
        ShellStructure.Shell builtShell = model.shell;
        java.util.function.BooleanSupplier stands = () -> turbine.isMaster() && builtShell.equals(turbine.getShell()) && turbine.getFacing() == front
                && turbine.isGeneratorLow() == generatorLow;
        MeshRendering.bake(turbine, MeshRendering.SOLID, shell.min(), ChunkSectionLayer.SOLID, model.solid, sheet, light, stands);
        MeshRendering.bake(turbine, MeshRendering.GLASS, shell.min(), ChunkSectionLayer.CUTOUT, model.glass, sheet, light, stands);
        float angle = turbine.advanceAngle(time + partialTicks);
        switch (LargeModels.detail(model.rotorBox, cameraPosition)) {
            case FULL -> {
                state.rotor = model.rotor;
                state.turn = MeshRendering.turn(model.axis, angle);
            }
            case SIMPLE -> {
                state.rotor = model.rotorLod;
                state.turn = null;
            }
            case STILL -> {}
        }
    }

    // The ports on the shell's outer faces, in the turbine's frame (turned end for end with it when the generator is at
    // the negative end).
    private static List<TurbineMesh.Port> ports(Level level, ShellStructure.Shell shell, boolean turned) {
        List<TurbineMesh.Port> ports = new ArrayList<>();
        boolean alongX = shell.axis() == Direction.Axis.X;
        for (BlockPos pos : shell.positions()) {
            if (shell.boundaries(pos) == 0) {
                continue;
            }
            PortFaces faces = MultiblockPorts.faces(level, pos);
            if (faces.isEmpty()) {
                continue;
            }
            // Only blocks that hold ports (a port left on a casing since replaced by glass doesn't count).
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof PortHolder holder) || !holder.holdsPorts(state)) {
                continue;
            }
            for (Direction face : Direction.values()) {
                if (faces.get(face) == SideMode.NONE || shell.contains(pos.relative(face))) {
                    continue;
                }
                int nx = alongX ? -face.getStepZ() : face.getStepX();
                int nu = alongX ? face.getStepX() : face.getStepZ();
                int u = TurbineLayout.blockU(shell, pos), x = TurbineLayout.blockX(shell, pos);
                if (turned) {
                    u = shell.length() - 1 - u;
                    x = (alongX ? shell.size(Direction.Axis.Z) : shell.size(Direction.Axis.X)) - 1 - x;
                    nx = -nx;
                    nu = -nu;
                }
                ports.add(new TurbineMesh.Port(u, shell.offset(pos, Direction.Axis.Y), x, nx, face.getStepY(), nu));
            }
        }
        return ports;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        ChunkMeshes.submitHeld(state, poseStack, collector);
        TextureAtlasSprite sheet = state.sheet;
        if (!state.formed || sheet == null || state.rotor.length == 0) {
            return;
        }
        Matrix4f turn = state.turn;
        if (turn != null) {
            MeshRendering.submitMoving(collector, poseStack, RenderTypes.entitySolid(sheet.atlasLocation()), state.rotor, sheet, state.light, turn);
        } else {
            MeshRendering.submitStill(collector, poseStack, RenderTypes.entitySolid(sheet.atlasLocation()), state.rotor, sheet, state.light);
        }
    }
}
