/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.compat.jade;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;
import net.zagdrath.arcforge.quantum.Frequency;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.config.IPluginConfig;

// Jade for the Redstone Link: "Receiver" or "Sender", its channel ("Channel: a", "(private)"), its signal, and on a
// receiver "Out of range" while no loaded sender on its channel is in range; "Can't use this channel" when its owner may
// not, "No channel" without one.
public enum RedstoneLinkProvider implements StreamServerDataProvider<BlockAccessor, RedstoneLinkProvider.Data> {
    INSTANCE;

    public record Data(boolean sender, String name, boolean isPrivate, boolean usable, int power, boolean inRange) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Data::sender, ByteBufCodecs.stringUtf8(Frequency.MAX_NAME_LENGTH * 4), Data::name,
                ByteBufCodecs.BOOL, Data::isPrivate, ByteBufCodecs.BOOL, Data::usable, ByteBufCodecs.VAR_INT, Data::power,
                ByteBufCodecs.BOOL, Data::inRange, Data::new);
    }

    @Override
    public @Nullable Data streamData(BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof RedstoneLinkBlockEntity link)) {
            return null;
        }
        return new Data(link.isSender(), link.getKey().map(Frequency.Key::name).orElse(""), link.getKey().map(Frequency.Key::isPrivate).orElse(false),
                link.channel() != null, link.getPower(), link.isSender() || link.anySenderInRange());
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, Data> streamCodec() {
        return Data.STREAM_CODEC;
    }

    @Override
    public Identifier getUid() {
        return Identifier.fromNamespaceAndPath(Arcforge.MODID, "redstone_link");
    }

    // Jade needs the tooltip half as its own provider, under the same uid.
    public enum Client implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            RedstoneLinkProvider.INSTANCE.decodeFromData(accessor).ifPresent(data -> {
                tooltip.add(Component.translatable(data.sender() ? "gui.arcforge.redstone_link.sender" : "gui.arcforge.redstone_link.receiver"));
                if (data.name().isEmpty()) {
                    tooltip.add(Component.translatable("jade.arcforge.redstone_link.none").withStyle(ChatFormatting.GRAY));
                    return;
                }
                tooltip.add(Component.translatable(data.isPrivate() ? "jade.arcforge.redstone_link.channel_private" : "jade.arcforge.redstone_link.channel",
                        data.name()).withStyle(data.usable() ? ChatFormatting.AQUA : ChatFormatting.RED));
                if (!data.usable()) {
                    tooltip.add(Component.translatable("jade.arcforge.redstone_link.not_usable").withStyle(ChatFormatting.RED));
                    return;
                }
                tooltip.add(Component.translatable("jade.arcforge.redstone_link.strength", data.power())
                        .withStyle(data.power() > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
                if (!data.inRange()) {
                    tooltip.add(Component.translatable("jade.arcforge.redstone_link.out_of_range").withStyle(ChatFormatting.GOLD));
                }
            });
        }

        @Override
        public Identifier getUid() {
            return RedstoneLinkProvider.INSTANCE.getUid();
        }
    }
}
