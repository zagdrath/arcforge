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
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.client.renderer.ChunkMeshes;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortFaces;
import net.zagdrath.arcforge.multiblock.PortHolder;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.steam.HrsgLayout;
import net.zagdrath.arcforge.steam.HrsgMesh;
import net.zagdrath.arcforge.steam.ModelMesh;
import net.zagdrath.arcforge.steam.TurbineLayout;

// Draws a formed Heat Recovery Steam Generator as one heat recovery boiler (its blocks draw nothing but their port plates):
// the housing, inlet duct, drums, downcomers, walkway, ladders and stack from its HrsgLayout, built by HrsgMesh on the
// sheet block/heat_recovery_steam_generator/hrsg, with a nozzle out to each port and a register on the front for each
// Duct Burner inside. All of it is still: built once (and again when the ports or burners change, checked every second)
// and baked into the chunk mesh (ChunkMeshes). The heat shimmer over the stack is particles (see HrsgShimmer).
public class HrsgRenderer implements ShellMultiblockRenderer<HeatRecoverySteamGeneratorBlockEntity, HrsgRenderer.State> {
    public static final Identifier SHEET = Identifier.fromNamespaceAndPath(Arcforge.MODID, "block/heat_recovery_steam_generator/hrsg");
    private static final int SCAN_INTERVAL = 20;
    private static final float[] EMPTY = new float[0];

    private final Map<HeatRecoverySteamGeneratorBlockEntity, Built> built = new WeakHashMap<>();

    private static final class Built {
        final ShellStructure.Shell shell;
        final Direction front;
        final Direction.AxisDirection hot;
        final HrsgLayout layout;
        final HrsgMesh mesh;
        final AABB drawn;
        List<ModelMesh.Port> ports;
        List<HrsgMesh.Burner> burners;
        float[] solid = EMPTY, cutout = EMPTY;
        long scanned;

        Built(ShellStructure.Shell shell, Direction front, Direction.AxisDirection hot, List<ModelMesh.Port> ports, List<HrsgMesh.Burner> burners) {
            this.shell = shell;
            this.front = front;
            this.hot = hot;
            this.layout = HrsgLayout.of(shell, hot, front);
            this.mesh = new HrsgMesh(layout, shell.axis() == Direction.Axis.X);
            this.ports = ports;
            this.burners = burners;
            // The stack and drums stand well over the box, and the ladder and duct reach out past it.
            this.drawn = new AABB(Vec3.atLowerCornerOf(shell.min()), Vec3.atLowerCornerOf(shell.max()).add(1, 1, 1))
                    .expandTowards(0, layout.stackTop() / 16.0F - layout.height() + 1.0, 0).inflate(1.0);
            rebuild();
        }

        void rebuild() {
            float[][] parts = mesh.buildStatic(ports, burners);
            solid = parts[0];
            cutout = parts.length > 1 ? parts[1] : EMPTY;
        }
    }

    public static class State extends BlockEntityRenderState {
        public boolean formed;
    }

    public HrsgRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean bakes() {
        return true;
    }

    @Override
    public boolean bakesStill(HeatRecoverySteamGeneratorBlockEntity hrsg) {
        return ChunkMeshes.isBaked(hrsg, MeshRendering.SOLID, MeshRendering.GLASS);
    }

    @Override
    public AABB getRenderBoundingBox(HeatRecoverySteamGeneratorBlockEntity hrsg) {
        Built model = built.get(hrsg);
        return model != null && model.shell.equals(hrsg.getShell()) ? model.drawn : hrsg.getRenderBox();
    }

    @Override
    public void extractRenderState(HeatRecoverySteamGeneratorBlockEntity hrsg, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        ShellMultiblockRenderer.super.extractRenderState(hrsg, state, partialTicks, cameraPosition, breakProgress);
        ShellStructure.Shell shell = hrsg.getShell();
        Level level = hrsg.getLevel();
        state.formed = hrsg.isMaster() && shell != null && level != null;
        if (!state.formed || shell == null || level == null) {
            built.remove(hrsg);
            ChunkMeshes.remove(hrsg);
            return;
        }
        Direction front = hrsg.getFacing();
        Direction.AxisDirection hot = hrsg.getHotEnd();
        Built model = built.get(hrsg);
        long time = level.getGameTime();
        if (model == null || !model.shell.equals(shell) || model.front != front || model.hot != hot) {
            HrsgLayout layout = HrsgLayout.of(shell, hot, front);
            model = new Built(shell, front, hot, ports(level, shell, layout), burners(level, shell, layout));
            model.scanned = time;
            built.put(hrsg, model);
        } else if (Math.abs(time - model.scanned) >= SCAN_INTERVAL) {
            model.scanned = time;
            List<ModelMesh.Port> ports = ports(level, shell, model.layout);
            List<HrsgMesh.Burner> burners = burners(level, shell, model.layout);
            if (!ports.equals(model.ports) || !burners.equals(model.burners)) {
                model.ports = ports;
                model.burners = burners;
                model.rebuild();
            }
        }
        TextureAtlasSprite sheet = SteamBoilerArrayRenderer.sprite(SHEET);
        int light = LightCoordsUtil.getLightCoords(level, shell.centre());
        ShellStructure.Shell builtShell = model.shell;
        Built current = model;
        java.util.function.BooleanSupplier stands = () -> hrsg.isMaster() && builtShell.equals(hrsg.getShell()) && hrsg.getFacing() == current.front
                && hrsg.getHotEnd() == current.hot;
        MeshRendering.bake(hrsg, MeshRendering.SOLID, shell.min(), ChunkSectionLayer.SOLID, model.solid, sheet, light, stands);
        MeshRendering.bake(hrsg, MeshRendering.GLASS, shell.min(), ChunkSectionLayer.CUTOUT, model.cutout, sheet, light, stands);
    }

    // The ports on the shell's outer faces, in the model's unturned frame (turned end for end with it when the hot end is
    // the structure's positive end).
    private static List<ModelMesh.Port> ports(Level level, ShellStructure.Shell shell, HrsgLayout layout) {
        List<ModelMesh.Port> ports = new ArrayList<>();
        boolean alongX = shell.axis() == Direction.Axis.X;
        boolean turned = !layout.hotLow();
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

    // The Duct Burners inside, each as its register's place on the front (canonical u, height).
    private static List<HrsgMesh.Burner> burners(Level level, ShellStructure.Shell shell, HrsgLayout layout) {
        List<HrsgMesh.Burner> burners = new ArrayList<>();
        for (BlockPos pos : shell.positions()) {
            if (shell.isCore(pos) && level.getBlockState(pos).is(ModBlocks.DUCT_BURNER.get())) {
                HrsgMesh.Burner burner = new HrsgMesh.Burner(layout.canonicalBlockU(shell, pos) * 16.0F + 8.0F, shell.offset(pos, Direction.Axis.Y) * 16.0F + 8.0F);
                if (!burners.contains(burner)) {
                    burners.add(burner);
                }
            }
        }
        return burners;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        ChunkMeshes.submitHeld(state, poseStack, collector);
    }
}
