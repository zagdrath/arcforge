/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client;

import org.jspecify.annotations.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.HrsgLayout;

// A formed Heat Recovery Steam Generator's model stands over its roof, where it has no blocks: the hood and stack, the
// step and landing up to the stack's ladder, and the round sampling platform. After each tick (players move on their own
// client, so this runs there), near one:
// - a player falling onto (or walking up to, at most STEP higher) the step, the landing or the platform stands on it;
// - a player who has moved into the hood or the stack, or off the platform past its rail (but for the ladder's opening),
//   is put back where they last stood clear, and stops, as TurbineDeepCollision does.
// Spectators and flying players pass through as they do everything else. The ladders are DerrickLadders'.
@EventBusSubscriber(modid = Arcforge.MODID, value = Dist.CLIENT)
public final class HrsgWalkways {
    // The most a floor catches a player below its top (blocks): a step up, as walking up a slab.
    private static final double STEP = 0.6;
    // How far (blocks) a last clear spot may be and still be gone back to.
    private static final double RETURN_DISTANCE = 4.0;
    private static final float PX = HrsgLayout.PX;

    private static @Nullable Vec3 clear;
    private static @Nullable Level clearLevel;

    private HrsgWalkways() {}

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.getAbilities().flying) {
            clear = null;
            return;
        }
        Level level = player.level();
        HeatRecoverySteamGeneratorBlockEntity hrsg = HeatRecoverySteamGeneratorBlockEntity.near(level, player.blockPosition());
        ShellStructure.Shell shell = hrsg != null ? hrsg.getShell() : null;
        HrsgLayout layout = hrsg != null ? hrsg.layout() : null;
        if (shell == null || layout == null) {
            clear = null;
            return;
        }
        AABB opening = layout.climbBoxes(shell).get(1);
        stand(player, layout, shell, opening);
        pushOffStack(player, layout, shell);
        if (!blocked(player.getBoundingBox(), layout, shell, opening)) {
            clear = player.position();
            clearLevel = level;
            return;
        }
        Vec3 back = clear;
        if (back != null && clearLevel == level && back.distanceToSqr(player.position()) < RETURN_DISTANCE * RETURN_DISTANCE) {
            player.setPos(back);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    // Puts a player who has sunk into a floor (not rising, not more than STEP below its top) on top of it.
    private static void stand(LocalPlayer player, HrsgLayout layout, ShellStructure.Shell shell, AABB opening) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.y > 0.0) {
            return;
        }
        AABB box = player.getBoundingBox();
        java.util.List<AABB> floors = layout.floors(shell);
        for (int i = 0; i < floors.size(); i++) {
            AABB floor = floors.get(i);
            boolean over = box.maxX > floor.minX && box.minX < floor.maxX && box.maxZ > floor.minZ && box.minZ < floor.maxZ;
            // Where its ladder comes up through the platform, the deck lets a player down who crouches or looks down.
            if (i == 2 && opening.contains(player.getX(), opening.minY + 0.01, player.getZ())
                    && (player.isShiftKeyDown() || player.getXRot() > 50.0F)) {
                continue;
            }
            if (over && box.minY < floor.maxY && box.minY > floor.maxY - STEP) {
                player.setPos(player.getX(), floor.maxY, player.getZ());
                player.setDeltaMovement(motion.x, 0.0, motion.z);
                player.setOnGround(true);
                player.resetFallDistance();
                return;
            }
        }
    }

    // A player against the stack is pushed straight out from its axis (keeping their climb or fall), so it's solid to walk
    // into and climbing its ladder isn't stopped every time they touch it.
    private static void pushOffStack(LocalPlayer player, HrsgLayout layout, ShellStructure.Shell shell) {
        AABB box = player.getBoundingBox();
        Vec3 axis = layout.stackAxis(shell);
        double top = shell.min().getY() + layout.stackTop() / PX;
        if (box.maxY <= axis.y || box.minY >= top) {
            return;
        }
        double half = (box.maxX - box.minX) / 2.0, dx = player.getX() - axis.x, dz = player.getZ() - axis.z;
        double from = Math.sqrt(dx * dx + dz * dz), least = layout.stackRadius() / PX + half;
        if (from >= least) {
            return;
        }
        if (from < 1.0E-4) {
            dx = 1.0;
            dz = 0.0;
            from = 1.0;
        }
        double nx = dx / from, nz = dz / from;
        player.setPos(axis.x + nx * least, player.getY(), axis.z + nz * least);
        Vec3 motion = player.getDeltaMovement();
        double inward = motion.x * nx + motion.z * nz;
        if (inward < 0.0) {
            player.setDeltaMovement(motion.x - inward * nx, motion.y, motion.z - inward * nz);
        }
        player.horizontalCollision = true;
    }

    // Whether box is inside the hood, or on the platform past its rail.
    private static boolean blocked(AABB box, HrsgLayout layout, ShellStructure.Shell shell, AABB opening) {
        AABB inset = box.deflate(0.02);
        if (inset.intersects(layout.hoodBox(shell))) {
            return true;
        }
        Vec3 axis = layout.stackAxis(shell);
        double cx = (box.minX + box.maxX) / 2.0, cz = (box.minZ + box.maxZ) / 2.0, half = (box.maxX - box.minX) / 2.0;
        double dx = cx - axis.x, dz = cz - axis.z, from = Math.sqrt(dx * dx + dz * dz);
        // On the platform (feet at its deck, up to a rail's height): kept inside its rail, but for the ladder's opening.
        double deck = shell.min().getY() + layout.platformY() / PX;
        if (box.minY >= deck - 0.05 && box.minY < deck + 0.8 && from < layout.platformRadius() / PX + 0.5
                && !opening.contains(cx, opening.minY + 0.01, cz)) {
            return from > (layout.platformRadius() - 1.0F) / PX - half;
        }
        return false;
    }
}
