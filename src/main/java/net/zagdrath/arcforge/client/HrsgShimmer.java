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

// The plume over a running Heat Recovery Steam Generator's stack: heat haze and a light smoke rising out of the inset in
// its open mouth, HrsgLayout.STACK_INSET down (HeatRecoverySteamGeneratorBlockEntity.clientHook, called by the formed
// master every client tick).
public final class HrsgShimmer {
    // Heat-haze particles a tick, and the chance of a puff of smoke.
    private static final int HAZE_PER_TICK = 2;
    private static final float SMOKE_PER_TICK = 0.35F;
    private static final double RISE = 0.04, SMOKE_RISE = 0.06;

    private HrsgShimmer() {}

    public static void clientTick(HeatRecoverySteamGeneratorBlockEntity hrsg) {
        Level level = hrsg.getLevel();
        ShellStructure.Shell shell = hrsg.getShell();
        if (level == null || shell == null || !hrsg.isSyncedRunning() || Minecraft.getInstance().isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        HrsgLayout layout = HrsgLayout.of(shell, hrsg.getHotEnd(), hrsg.getFacing());
        Vec3 top = layout.stackTopInWorld(shell);
        double spread = layout.stackRadius() / 16.0 * 0.7;
        double from = top.y - HrsgLayout.STACK_INSET / 16.0 + 0.05;
        for (int i = 0; i < HAZE_PER_TICK; i++) {
            level.addParticle(ModParticleTypes.HEAT_HAZE.get(), top.x + (random.nextDouble() - 0.5) * 2.0 * spread, from,
                    top.z + (random.nextDouble() - 0.5) * 2.0 * spread, 0.0, RISE, 0.0);
        }
        if (random.nextFloat() < SMOKE_PER_TICK) {
            level.addAlwaysVisibleParticle(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                    top.x + (random.nextDouble() - 0.5) * spread, from, top.z + (random.nextDouble() - 0.5) * spread, 0.0, SMOKE_RISE, 0.0);
        }
    }
}
