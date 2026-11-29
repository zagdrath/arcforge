/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.redstone;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.zagdrath.arcforge.block.redstone.RedstoneLinkBlock;
import net.zagdrath.arcforge.item.tool.MachineSettings;
import net.zagdrath.arcforge.item.tool.SettingsCopyable;
import net.zagdrath.arcforge.menu.logistics.RedstoneLinkMenu;
import net.zagdrath.arcforge.quantum.Frequency;
import net.zagdrath.arcforge.redstone.RedstoneChannels;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.security.Owned;
import net.zagdrath.arcforge.security.Ownership;

// A Redstone Link: which channel it's on (a Frequency.Key, see RedstoneChannels) and who owns it. Whether it sends or
// receives, and the strength it sends or puts out, live in the block state (RedstoneLinkBlock.SENDER, POWER).
//
// The Link acts for its owner (the player who placed it): on a private channel the owner must be the channel's owner
// or trusted by them, or the Link does nothing. While loaded it is on its channel's live list (RedstoneChannels.join):
// it joins when it loads, leaves when it unloads or is broken, and moves when switched or set to another channel.
// - Sender: readInput (on neighbour changes, see RedstoneLinkBlock) reads the strongest signal into the block it's on
//   and into itself, keeps it as POWER (lighting its tip) and sends it.
// - Receiver: receive (from RedstoneChannels.flush) puts out what its channel gives it as POWER, which the block emits
//   weakly round it and strongly into the block it's on, as a lever does.
public class RedstoneLinkBlockEntity extends BlockEntity implements Owned, MenuProvider, SettingsCopyable {
    private final Ownership ownership = new Ownership(this::setChanged);
    private Frequency.@Nullable Key key;
    // The key it joined under (null if it's on no live list), so it leaves the right one.
    private Frequency.@Nullable Key joined;

    public RedstoneLinkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.REDSTONE_LINK.get(), pos, state);
    }

    @Override
    public Ownership ownership() {
        return ownership;
    }

    public Optional<Frequency.Key> getKey() {
        return Optional.ofNullable(key);
    }

    public boolean isSender() {
        return getBlockState().getValue(RedstoneLinkBlock.SENDER);
    }

    public int getPower() {
        return getBlockState().getValue(RedstoneLinkBlock.POWER);
    }

    private GlobalPos globalPos() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    private @Nullable RedstoneChannels channels() {
        MinecraftServer server = level instanceof ServerLevel serverLevel ? serverLevel.getServer() : null;
        return server == null ? null : RedstoneChannels.get(server);
    }

    // Its channel, if it still exists and its owner may use it. Server side only.
    public RedstoneChannels.@Nullable Channel channel() {
        RedstoneChannels channels = channels();
        if (channels == null || key == null) {
            return null;
        }
        RedstoneChannels.Channel channel = channels.get(key);
        if (channel == null) {
            return null;
        }
        return owner() == null || channel.canUse(owner(), level.getServer()) ? channel : null;
    }

    // Puts it on a channel (null: none), moving it between the live lists.
    public void setKey(Frequency.@Nullable Key key) {
        this.key = key;
        setChanged();
        rejoin();
        if (key == null && !isSender()) {
            receive(0);
        }
    }

    // --- Live lists ---

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            rejoin();
            if (isSender()) {
                // Read the input once the world round it is settled.
                serverLevel.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        leave();
    }

    private void leave() {
        RedstoneChannels channels = channels();
        if (channels != null && joined != null) {
            channels.leave(joined, globalPos());
        }
        joined = null;
    }

    // Leaves the list it's on and joins its channel's as what it is now (none if its owner may not use the channel).
    public void rejoin() {
        RedstoneChannels channels = channels();
        if (channels == null || isRemoved()) {
            return;
        }
        leave();
        if (key != null && (owner() == null || Frequency.canUse(key, owner(), level.getServer()))) {
            channels.join(key, globalPos(), isSender(), isSender() ? getPower() : 0);
            joined = key;
        }
    }

    // Sender: the strongest signal going into the block it's on and into itself (0-15).
    public void readInput() {
        if (!(level instanceof ServerLevel serverLevel) || !isSender()) {
            return;
        }
        BlockState state = getBlockState();
        BlockPos on = worldPosition.relative(RedstoneLinkBlock.attachedTo(state));
        int input = Math.max(serverLevel.getBestNeighborSignal(worldPosition), serverLevel.getBestNeighborSignal(on));
        if (input != state.getValue(RedstoneLinkBlock.POWER)) {
            serverLevel.setBlock(worldPosition, state.setValue(RedstoneLinkBlock.POWER, input), 2);
        }
        RedstoneChannels channels = channels();
        if (channels != null && joined != null) {
            channels.send(joined, globalPos(), input);
        }
    }

    // Receiver: what its channel gives it now.
    public void receive(int strength) {
        BlockState state = getBlockState();
        if (isRemoved() || isSender() || !(state.getBlock() instanceof RedstoneLinkBlock block) || state.getValue(RedstoneLinkBlock.POWER) == strength) {
            return;
        }
        block.setPower(state, level, worldPosition, strength);
    }

    // Switched between sender and receiver (the block state has changed already).
    public void onModeChanged() {
        rejoin();
        if (isSender()) {
            readInput();
        } else if (level instanceof ServerLevel) {
            RedstoneChannels channels = channels();
            receive(channels != null && joined != null ? channels.strengthFor(joined, globalPos()) : 0);
        }
    }

    // What a receiver hears now, and whether any sender on its channel is in range (for Jade and the GUI).
    public boolean anySenderInRange() {
        RedstoneChannels channels = channels();
        return channels != null && joined != null && channels.anySenderInRange(joined, globalPos());
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ownership.load(input);
        key = input.read("channel", Frequency.Key.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ownership.save(output);
        if (key != null) {
            output.store("channel", Frequency.Key.CODEC, key);
        }
    }

    // --- GUI ---

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.arcforge.redstone_link");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new RedstoneLinkMenu(containerId, inventory, worldPosition, data());
    }

    // What the screen shows: sender (1) or receiver (0), its own power, and its channel's strength, senders and receivers.
    private ContainerData data() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                RedstoneChannels channels = channels();
                RedstoneChannels.Channel channel = channel();
                return switch (index) {
                    case RedstoneLinkMenu.DATA_SENDER -> isSender() ? 1 : 0;
                    case RedstoneLinkMenu.DATA_POWER -> getPower();
                    case RedstoneLinkMenu.DATA_STRENGTH -> channels != null && channel != null ? channels.strength(channel.key()) : 0;
                    case RedstoneLinkMenu.DATA_SENDERS -> channels != null && channel != null ? channels.senderCount(channel.key()) : 0;
                    case RedstoneLinkMenu.DATA_RECEIVERS -> channels != null && channel != null ? channels.receiverCount(channel.key()) : 0;
                    case RedstoneLinkMenu.DATA_LINKED -> channel != null ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return RedstoneLinkMenu.DATA_VALUES;
            }
        };
    }

    // --- Settings Card: its channel and its mode ---

    @Override
    public Identifier settingsKind() {
        return MachineSettings.kind(this);
    }

    @Override
    public void writeSettings(ValueOutput output) {
        output.putBoolean("sender", isSender());
        if (key != null) {
            output.store("channel", Frequency.Key.CODEC, key);
        }
    }

    // A private channel its owner may not use isn't pasted (one skipped setting).
    @Override
    public int readSettings(ValueInput input) {
        int skipped = 0;
        Optional<Frequency.Key> channel = input.read("channel", Frequency.Key.CODEC);
        if (channel.isPresent() && owner() != null && level != null && level.getServer() != null
                && !Frequency.canUse(channel.get(), owner(), level.getServer())) {
            skipped++;
        } else {
            setKey(channel.orElse(null));
        }
        boolean sender = input.getBooleanOr("sender", isSender());
        if (sender != isSender() && getBlockState().getBlock() instanceof RedstoneLinkBlock block) {
            block.setMode(getBlockState(), level, worldPosition, sender);
        }
        return skipped;
    }

    @Override
    public List<Component> describe(ValueInput input) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(input.getBooleanOr("sender", false) ? "gui.arcforge.redstone_link.sender" : "gui.arcforge.redstone_link.receiver"));
        input.read("channel", Frequency.Key.CODEC).ifPresent(channel -> lines.add(channelName(channel)));
        return lines;
    }

    public static MutableComponent channelName(Frequency.Key key) {
        return Component.translatable(key.isPrivate() ? "jade.arcforge.redstone_link.channel_private" : "jade.arcforge.redstone_link.channel", key.name());
    }
}
