/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.logistics;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zagdrath.arcforge.block.redstone.RedstoneLinkBlock;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.menu.common.MenuReach;
import net.zagdrath.arcforge.network.QuantumFrequencyPayload;
import net.zagdrath.arcforge.network.QuantumStatePayload;
import net.zagdrath.arcforge.quantum.Frequency;
import net.zagdrath.arcforge.quantum.FrequencyListMenu;
import net.zagdrath.arcforge.redstone.RedstoneChannels;
import net.zagdrath.arcforge.registry.ModMenuTypes;
import net.zagdrath.arcforge.security.SecurityRules;

// A Redstone Link's screen: no slots. Its mode, power and channel's numbers come through the container data; the channel
// list (and which one the Link is on) through QuantumStatePayload, as the Quantum Tunnel's frequency list does (see
// FrequencyListMenu). Picking, creating and deleting channels are QuantumFrequencyPayloads; BUTTON_MODE switches it
// between sender and receiver.
public class RedstoneLinkMenu extends AbstractContainerMenu implements FrequencyListMenu {
    public static final int DATA_SENDER = 0, DATA_POWER = 1, DATA_STRENGTH = 2, DATA_SENDERS = 3, DATA_RECEIVERS = 4, DATA_LINKED = 5;
    public static final int DATA_VALUES = 6;
    public static final int BUTTON_MODE = 0;
    private static final int STATE_INTERVAL = 20;

    private final BlockPos pos;
    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final Block block;
    private int stateTimer;
    private @Nullable QuantumStatePayload lastSent;

    // Client constructor, called with the Link's position written by the server.
    public RedstoneLinkMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(), new SimpleContainerData(DATA_VALUES));
    }

    public RedstoneLinkMenu(int containerId, Inventory inventory, BlockPos pos, ContainerData data) {
        super(ModMenuTypes.REDSTONE_LINK.get(), containerId);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.data = data;
        Block here = inventory.player.level().getBlockState(pos).getBlock();
        this.block = here instanceof RedstoneLinkBlock ? here : Blocks.AIR;
        addDataSlots(data);
    }

    public BlockPos getPos() {
        return pos;
    }

    public int value(int index) {
        return data.get(index);
    }

    public boolean isSender() {
        return value(DATA_SENDER) != 0;
    }

    public boolean isLinked() {
        return value(DATA_LINKED) != 0;
    }

    public @Nullable RedstoneLinkBlockEntity link(Player player) {
        return player.level().getBlockEntity(pos) instanceof RedstoneLinkBlockEntity link ? link : null;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == BUTTON_MODE) {
            var state = player.level().getBlockState(pos);
            if (state.getBlock() instanceof RedstoneLinkBlock linkBlock) {
                linkBlock.toggle(state, player.level(), pos, null);
            }
            return true;
        }
        return false;
    }

    // --- The channel list ---

    @Override
    public String apply(ServerPlayer player, QuantumFrequencyPayload request) {
        RedstoneLinkBlockEntity link = link(player);
        MinecraftServer server = player.level().getServer();
        if (link == null || server == null) {
            return "";
        }
        RedstoneChannels channels = RedstoneChannels.get(server);
        String name = request.name().trim();
        switch (request.action()) {
            case CLEAR -> link.setKey(null);
            case SELECT -> {
                RedstoneChannels.Channel channel = channels.get(new Frequency.Key(name, request.owner()));
                if (channel == null || !channel.canUse(player.getUUID(), server)) {
                    return "gui.arcforge.redstone_link.error.not_found";
                }
                link.setKey(channel.key());
            }
            case CREATE -> {
                if (name.isEmpty() || name.length() > Frequency.MAX_NAME_LENGTH) {
                    return "gui.arcforge.redstone_link.error.name";
                }
                Frequency.Key key = request.owner().isPresent() ? Frequency.Key.ofPrivate(name, player.getUUID()) : Frequency.Key.ofPublic(name);
                RedstoneChannels.Channel existing = channels.get(key);
                if (existing == null) {
                    if (channels.countCreatedBy(player.getUUID()) >= ArcforgeConfig.REDSTONE_LINK_CHANNELS_PER_PLAYER.getAsInt()) {
                        return "gui.arcforge.redstone_link.error.limit";
                    }
                    existing = channels.create(key, player.getUUID(), player.getGameProfile().name());
                } else if (!existing.canUse(player.getUUID(), server)) {
                    return "gui.arcforge.redstone_link.error.not_found";
                }
                link.setKey(existing.key());
            }
            case DELETE -> {
                Frequency.Key key = new Frequency.Key(name, request.owner());
                RedstoneChannels.Channel channel = channels.get(key);
                if (channel == null) {
                    return "gui.arcforge.redstone_link.error.not_found";
                }
                if (!channel.creator().equals(player.getUUID()) && !SecurityRules.isOp(player)) {
                    return "gui.arcforge.redstone_link.error.not_yours";
                }
                channels.remove(key);
            }
        }
        return "";
    }

    // The player's view of the channels: those they may use, and the one the Link is on.
    public QuantumStatePayload state(ServerPlayer player, String error) {
        RedstoneLinkBlockEntity link = link(player);
        MinecraftServer server = player.level().getServer();
        List<QuantumStatePayload.Entry> entries = new ArrayList<>();
        Optional<QuantumStatePayload.Entry> current = Optional.empty();
        if (server != null) {
            RedstoneChannels channels = RedstoneChannels.get(server);
            for (RedstoneChannels.Channel channel : channels.usableBy(player.getUUID(), server)) {
                entries.add(entry(channel, player));
            }
            if (link != null && link.getKey().isPresent()) {
                RedstoneChannels.Channel channel = channels.get(link.getKey().get());
                if (channel != null) {
                    current = Optional.of(entry(channel, player));
                }
            }
        }
        return new QuantumStatePayload(containerId, current, entries, error);
    }

    private static QuantumStatePayload.Entry entry(RedstoneChannels.Channel channel, ServerPlayer viewer) {
        return new QuantumStatePayload.Entry(channel.key().name(), channel.key().owner(), channel.creatorName(),
                channel.creator().equals(viewer.getUUID()) || SecurityRules.isOp(viewer));
    }

    @Override
    public void sendState(ServerPlayer player, String error) {
        QuantumStatePayload payload = state(player, error);
        lastSent = payload;
        if (player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    @Override
    public void tickState(ServerPlayer player) {
        if (++stateTimer < STATE_INTERVAL) {
            return;
        }
        stateTimer = 0;
        QuantumStatePayload payload = state(player, "");
        if (lastSent == null || !payload.sameAs(lastSent)) {
            lastSent = payload;
            if (player.connection.hasChannel(payload)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return MenuReach.stillValid(access, player, block);
    }
}
