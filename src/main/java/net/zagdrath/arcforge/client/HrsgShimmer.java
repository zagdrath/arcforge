/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModParticleTypes;
import net.zagdrath.arcforge.steam.HrsgLayout;

// A faint heat shimmer over a running Heat Recovery Steam Generator's stack: now and then a heat-haze particle rising
// from its mouth (HeatRecoverySteamGeneratorBlockEntity.clientHook, called by the formed master every client tick).
public final class HrsgShimmer {
    private static final float PER_TICK = 0.6F;
    private static final double RISE = 0.04;

    private HrsgShimmer() {}

    public static void clientTick(HeatRecoverySteamGeneratorBlockEntity hrsg) {
        Level level = hrsg.getLevel();
        ShellStructure.Shell shell = hrsg.getShell();
        if (level == null || shell == null || !hrsg.isSyncedRunning() || Minecraft.getInstance().isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        if (random.nextFloat() >= PER_TICK) {
            return;
        }
        HrsgLayout layout = HrsgLayout.of(shell, hrsg.getHotEnd(), hrsg.getFacing());
        Vec3 top = layout.stackTopInWorld(shell);
        double spread = layout.stackRadius() / 16.0 * 0.7;
        level.addParticle(ModParticleTypes.HEAT_HAZE.get(), top.x + (random.nextDouble() - 0.5) * 2.0 * spread, top.y + 0.1,
                top.z + (random.nextDouble() - 0.5) * 2.0 * spread, 0.0, RISE, 0.0);
    }
}
