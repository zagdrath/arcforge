/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.compat.jade;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayLayout;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.config.IPluginConfig;

// The Arcforge Furnace Array in Jade, looking at any formed casing: the part of the model there and its fitted port spot
// (see ArcforgeFurnaceArrayLayout), "1,450 / 1,600 °C", how many of its three lanes are working, and the status. Its
// items, FE and tanks show through Jade's own views.
public enum ArcforgeFurnaceArrayProvider implements StreamServerDataProvider<BlockAccessor, ArcforgeFurnaceArrayProvider.Data> {
    INSTANCE;

    public static final Identifier UID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "arcforge_furnace_array");

    // The same for every casing (Jade's parity test holds it to that): the part and spot are worked out on the client, from
    // where the player looks and the centre's facing.
    public record Data(int heat, int maxHeat, int lanes, int status) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Data::heat,
                ByteBufCodecs.VAR_INT, Data::maxHeat,
                ByteBufCodecs.VAR_INT, Data::lanes,
                ByteBufCodecs.VAR_INT, Data::status,
                Data::new);
    }

    @Override
    public @Nullable Data streamData(BlockAccessor accessor) {
        ArcforgeFurnaceArrayBlockEntity array = ArcforgeFurnaceArrayCasingBlock.STRUCTURE.findController(accessor.getLevel(), accessor.getPosition());
        if (array == null) {
            return null;
        }
        return new Data(array.getHeat(), net.zagdrath.arcforge.config.ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt(), array.workingLanes(),
                array.getStatus().ordinal());
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, Data> streamCodec() {
        return Data.STREAM_CODEC;
    }

    @Override
    public Identifier getUid() {
        return UID;
    }

    // Jade needs the tooltip half as its own provider, under the same uid.
    public enum Client implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            ArcforgeFurnaceArrayProvider.INSTANCE.decodeFromData(accessor).ifPresent(data -> {
                BlockPos pos = accessor.getPosition();
                BlockPos centre = ArcforgeFurnaceArrayCasingBlock.STRUCTURE.findCenter(accessor.getLevel(), pos);
                if (centre != null) {
                    BlockPos min = centre.offset(-1, -1, -1);
                    ModelFrame frame = ModelFrame.toward(accessor.getLevel().getBlockState(centre).getValue(ArcforgeFurnaceArrayCasingBlock.FACING), 3, 3, 3);
                    int[] block = frame.frameBlock(pos.getX() - min.getX(), pos.getY() - min.getY(), pos.getZ() - min.getZ());
                    tooltip.add(Component.translatable(ArcforgeFurnaceArrayLayout.partAt(block[0], block[1], block[2]).translationKey())
                            .withStyle(ChatFormatting.GRAY));
                    ArcforgeFurnaceArrayLayout.Spot spot = ArcforgeFurnaceArrayLayout.spotAt(block[0], block[1], block[2]);
                    if (spot != ArcforgeFurnaceArrayLayout.Spot.NONE) {
                        tooltip.add(Component.translatable(spot.translationKey()).withStyle(ChatFormatting.GRAY));
                    }
                }
                tooltip.add(Component.translatable("jade.arcforge.arcforge_furnace_array.heat", String.format(java.util.Locale.ROOT, "%,d", data.heat()),
                        String.format(java.util.Locale.ROOT, "%,d", data.maxHeat())));
                tooltip.add(Component.translatable("jade.arcforge.arcforge_furnace_array.lanes", data.lanes(), ArcforgeFurnaceArrayBlockEntity.LANES)
                        .withStyle(ChatFormatting.GRAY));
                tooltip.add(MachineStatus.byId(data.status() & 0xFF).getDescription().copy().withStyle(ChatFormatting.GRAY));
            });
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
