/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.event;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.chunkloading.ChunkLoaders;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.quantum.FrequencyListMenu;
import net.zagdrath.arcforge.redstone.RedstoneChannels;

// Quantum Tunnel and Redstone Link screens get their frequency or channel list when they open and while they stay open;
// once a tick the Redstone Link channels that changed tell their receivers (RedstoneChannels.flush); with
// logistics.chunkLoader.requireOwnerOnline, a player's Chunk Loaders let their chunks go when they log out and start again
// when they log back in.
@EventBusSubscriber(modid = Arcforge.MODID)
public final class LogisticsEvents {
    private LogisticsEvents() {}

    @SubscribeEvent
    static void onMenuOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getContainer() instanceof FrequencyListMenu menu) {
            menu.sendState(player, "");
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.containerMenu instanceof FrequencyListMenu menu) {
            menu.tickState(player);
        }
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        RedstoneChannels.get(event.getServer()).flush(event.getServer());
    }

    @SubscribeEvent
    static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ArcforgeConfig.CHUNK_LOADER_REQUIRE_ONLINE.getAsBoolean()) {
            ChunkLoaders.get(player.level().getServer()).wake(player.level().getServer(), player.getUUID());
        }
    }

    @SubscribeEvent
    static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ArcforgeConfig.CHUNK_LOADER_REQUIRE_ONLINE.getAsBoolean()) {
            ChunkLoaders.get(player.level().getServer()).release(player.level().getServer(), player.getUUID());
        }
    }
}
