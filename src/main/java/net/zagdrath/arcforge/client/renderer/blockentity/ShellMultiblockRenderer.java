/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.renderer.blockentity;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.zagdrath.arcforge.blockentity.multiblock.ShellMultiblockBlockEntity;

// A renderer that draws a whole shell structure from its master (drawn globally, see StructureRenderer); only the
// master draws.
public interface ShellMultiblockRenderer<T extends ShellMultiblockBlockEntity, S extends BlockEntityRenderState> extends StructureRenderer<T, S> {
    @Override
    default boolean shouldRender(T blockEntity, Vec3 cameraPosition) {
        return blockEntity.isMaster() && StructureRenderer.super.shouldRender(blockEntity, cameraPosition);
    }

    @Override
    default AABB getRenderBoundingBox(T blockEntity) {
        return blockEntity.getRenderBox();
    }

    // One light value for a model that covers the whole shell: the brightest of its centre and a block just outside the
    // middle of each face (block light and skylight each). The centre alone is dark when the core is solid (an HRSG's
    // tube banks) or sealed air; seven samples are cheap enough to take every frame.
    static int modelLight(net.minecraft.world.level.Level level, net.zagdrath.arcforge.multiblock.ShellStructure.Shell shell) {
        net.minecraft.core.BlockPos min = shell.min(), max = shell.max(), centre = shell.centre();
        int light = net.minecraft.util.LightCoordsUtil.getLightCoords(level, centre);
        net.minecraft.core.BlockPos[] outside = { centre.atY(max.getY() + 1), centre.atY(min.getY() - 1),
                new net.minecraft.core.BlockPos(min.getX() - 1, centre.getY(), centre.getZ()),
                new net.minecraft.core.BlockPos(max.getX() + 1, centre.getY(), centre.getZ()),
                new net.minecraft.core.BlockPos(centre.getX(), centre.getY(), min.getZ() - 1),
                new net.minecraft.core.BlockPos(centre.getX(), centre.getY(), max.getZ() + 1) };
        for (net.minecraft.core.BlockPos pos : outside) {
            light = net.minecraft.util.LightCoordsUtil.max(light, net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos));
        }
        return light;
    }
}
