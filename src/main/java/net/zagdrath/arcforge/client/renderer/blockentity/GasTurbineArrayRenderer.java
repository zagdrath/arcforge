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
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.client.renderer.ChunkMeshes;
import net.zagdrath.arcforge.client.renderer.LargeModels;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortFaces;
import net.zagdrath.arcforge.multiblock.PortHolder;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.GasTurbineLayout;
import net.zagdrath.arcforge.steam.GasTurbineMesh;
import net.zagdrath.arcforge.steam.ModelMesh;
import net.zagdrath.arcforge.steam.TurbineLayout;

// Draws a formed Gas Turbine Array as one cold-end-drive gas turbine-generator set on its skid (its casings and windows
// draw nothing but their port plates), as HeliumGasTurbineRenderer draws the Helium Gas Turbine: the exciter and
// generator, the filter house on the inlet plenum, the compressor, the combustor cans, the heat-blued turbine, the exhaust
// diffuser and collector, from its GasTurbineLayout, built by GasTurbineMesh on the sheet block/gas_turbine_array/turbine,
// with a nozzle from the model out to each port. All of that is still: built once (and again when the ports change,
// checked every second, or the intake end or front does) and baked into the chunk mesh (ChunkMeshes). This draws only what
// turns: the shaft and the load coupling, built once at rest and drawn turned to the rotor's angle (see
// GasTurbineArrayBlockEntity.advanceAngle). Past simpleMovingPartsFrom it's a few plain shapes standing still, past
// stillPartsOnlyFrom nothing (see LargeModels).
public class GasTurbineArrayRenderer implements ShellMultiblockRenderer<GasTurbineArrayBlockEntity, GasTurbineArrayRenderer.State> {
    public static final Identifier SHEET = Identifier.fromNamespaceAndPath(Arcforge.MODID, "block/gas_turbine_array/turbine");
    private static final int PORT_SCAN_INTERVAL = 20;
    private static final float[] EMPTY = new float[0];

    private final Map<GasTurbineArrayBlockEntity, Built> built = new WeakHashMap<>();

    private static final class Built {
        final ShellStructure.Shell shell;
        final Direction front;
        final Direction.AxisDirection intake;
        final GasTurbineLayout layout;
        final GasTurbineMesh mesh;
        final float[] rotor, lod, axis;
        final AABB drawn;
        List<ModelMesh.Port> ports;
        float[] solid = EMPTY, cutout = EMPTY;
        long scanned;

        Built(ShellStructure.Shell shell, Direction front, Direction.AxisDirection intake, GasTurbineLayout layout, List<ModelMesh.Port> ports) {
            this.shell = shell;
            this.front = front;
            this.intake = intake;
            this.layout = layout;
            this.mesh = new GasTurbineMesh(layout, shell.axis() == Direction.Axis.X);
            this.ports = ports;
            this.rotor = mesh.buildRotor();
            this.lod = mesh.buildRotorLod();
            this.axis = mesh.rotorAxis();
            this.drawn = MeshRendering.bounds(shell.min(), rotor, lod).inflate(0.5);
            rebuild();
        }

        void rebuild() {
            float[][] parts = mesh.buildStatic(ports);
            solid = parts[0];
            cutout = parts.length > 1 ? parts[1] : EMPTY;
        }
    }

    public static class State extends BlockEntityRenderState {
        public boolean formed;
        public float[] rotor = EMPTY;
        public @Nullable Matrix4f turn;
        public @Nullable TextureAtlasSprite sheet;
        public int light;
    }

    public GasTurbineArrayRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean bakes() {
        return true;
    }

    @Override
    public boolean bakesStill(GasTurbineArrayBlockEntity turbine) {
        return ChunkMeshes.isBaked(turbine, MeshRendering.SOLID, MeshRendering.GLASS);
    }

    // Only what turns is drawn here; the rest is in the chunk mesh.
    @Override
    public AABB getRenderBoundingBox(GasTurbineArrayBlockEntity turbine) {
        Built model = built.get(turbine);
        return model != null && model.shell.equals(turbine.getShell()) ? model.drawn : turbine.getRenderBox();
    }

    @Override
    public void extractRenderState(GasTurbineArrayBlockEntity turbine, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        ShellMultiblockRenderer.super.extractRenderState(turbine, state, partialTicks, cameraPosition, breakProgress);
        ShellStructure.Shell shell = turbine.getShell();
        Level level = turbine.getLevel();
        state.formed = turbine.isMaster() && shell != null && level != null;
        state.rotor = EMPTY;
        state.turn = null;
        if (!state.formed || shell == null || level == null) {
            built.remove(turbine);
            ChunkMeshes.remove(turbine);
            return;
        }
        Direction front = turbine.getFacing();
        Direction.AxisDirection intake = turbine.getIntakeEnd();
        Built model = built.get(turbine);
        long time = level.getGameTime();
        if (model == null || !model.shell.equals(shell) || model.front != front || model.intake != intake) {
            GasTurbineLayout layout = GasTurbineLayout.of(shell, intake, front);
            model = new Built(shell, front, intake, layout, ports(level, shell, layout));
            model.scanned = time;
            built.put(turbine, model);
        } else if (Math.abs(time - model.scanned) >= PORT_SCAN_INTERVAL) {
            model.scanned = time;
            List<ModelMesh.Port> ports = ports(level, shell, model.layout);
            if (!ports.equals(model.ports)) {
                model.ports = ports;
                model.rebuild();
            }
        }
        TextureAtlasSprite sheet = SteamBoilerArrayRenderer.sprite(SHEET);
        int light = LightCoordsUtil.getLightCoords(level, shell.centre());
        state.sheet = sheet;
        state.light = light;
        ShellStructure.Shell builtShell = model.shell;
        java.util.function.BooleanSupplier stands = () -> turbine.isMaster() && builtShell.equals(turbine.getShell()) && turbine.getFacing() == front
                && turbine.getIntakeEnd() == intake;
        MeshRendering.bake(turbine, MeshRendering.SOLID, shell.min(), ChunkSectionLayer.SOLID, model.solid, sheet, light, stands);
        MeshRendering.bake(turbine, MeshRendering.GLASS, shell.min(), ChunkSectionLayer.CUTOUT, model.cutout, sheet, light, stands);
        float angle = turbine.advanceAngle(time + partialTicks);
        switch (LargeModels.detail(model.drawn, cameraPosition)) {
            case FULL -> {
                state.rotor = model.rotor;
                state.turn = MeshRendering.turn(model.axis, angle);
            }
            case SIMPLE -> state.rotor = model.lod;
            case STILL -> {}
        }
    }

    // The ports on the shell's outer faces, in the model's unturned frame (turned end for end with it when the intake is
    // the structure's positive end), as HrsgRenderer finds them.
    private static List<ModelMesh.Port> ports(Level level, ShellStructure.Shell shell, GasTurbineLayout layout) {
        List<ModelMesh.Port> ports = new ArrayList<>();
        boolean alongX = shell.axis() == Direction.Axis.X;
        boolean turned = !layout.intakeLow();
        for (BlockPos pos : shell.positions()) {
            if (shell.boundaries(pos) == 0) {
                continue;
            }
            PortFaces faces = MultiblockPorts.faces(level, pos);
            if (faces.isEmpty()) {
                continue;
            }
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
                    u = layout.length() - 1 - u;
                    x = layout.width() - 1 - x;
                    nx = -nx;
                    nu = -nu;
                }
                ports.add(new ModelMesh.Port(u, shell.offset(pos, Direction.Axis.Y), x, nx, face.getStepY(), nu));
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
        var solid = RenderTypes.entitySolid(sheet.atlasLocation());
        Matrix4f turn = state.turn;
        if (turn != null) {
            MeshRendering.submitMoving(collector, poseStack, solid, state.rotor, sheet, state.light, turn);
        } else {
            MeshRendering.submitStill(collector, poseStack, solid, state.rotor, sheet, state.light);
        }
    }
}
