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
import net.zagdrath.arcforge.block.multiblock.ElectrolyzingArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayLayout;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.config.IPluginConfig;

// The Electrolyzing Array in Jade, looking at any formed casing: the part of the model there and, on a bay, the bay and
// the mode of its port (see ElectrolyzingArrayLayout), how many of its three lanes are splitting, the FE a batch costs
// per mB of its primary gas, and the status. Its FE and tanks show through Jade's own views.
public enum ElectrolyzingArrayProvider implements StreamServerDataProvider<BlockAccessor, ElectrolyzingArrayProvider.Data> {
    INSTANCE;

    public static final Identifier UID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "electrolyzing_array");

    // The same for every casing (Jade's parity test holds it to that): the part and spot are worked out on the client, from
    // where the player looks and the centre's facing.
    public record Data(int fePerMb, int lanes, int status) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Data::fePerMb,
                ByteBufCodecs.VAR_INT, Data::lanes,
                ByteBufCodecs.VAR_INT, Data::status,
                Data::new);
    }

    @Override
    public @Nullable Data streamData(BlockAccessor accessor) {
        ElectrolyzingArrayBlockEntity array = ElectrolyzingArrayCasingBlock.STRUCTURE.findController(accessor.getLevel(), accessor.getPosition());
        if (array == null) {
            return null;
        }
        var recipe = array.getShownRecipe();
        int fePerMb = recipe != null && recipe.primary().amount() > 0 ? (int) Math.ceil((double) array.getCost() / recipe.primary().amount()) : 0;
        return new Data(fePerMb, array.workingLanes(), array.getStatus().ordinal());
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
            ElectrolyzingArrayProvider.INSTANCE.decodeFromData(accessor).ifPresent(data -> {
                BlockPos pos = accessor.getPosition();
                BlockPos centre = ElectrolyzingArrayCasingBlock.STRUCTURE.findCenter(accessor.getLevel(), pos);
                if (centre != null) {
                    BlockPos min = centre.offset(-1, -1, -1);
                    ModelFrame frame = ModelFrame.toward(accessor.getLevel().getBlockState(centre).getValue(ElectrolyzingArrayCasingBlock.FACING), 3, 3, 3);
                    int[] block = frame.frameBlock(pos.getX() - min.getX(), pos.getY() - min.getY(), pos.getZ() - min.getZ());
                    tooltip.add(Component.translatable(ElectrolyzingArrayLayout.partAt(block[0], block[1], block[2]).translationKey())
                            .withStyle(ChatFormatting.GRAY));
                    ElectrolyzingArrayLayout.Spot spot = ElectrolyzingArrayLayout.spotAt(block[0], block[1], block[2]);
                    if (spot != ElectrolyzingArrayLayout.Spot.NONE) {
                        // The bay, and the mode of its port (or that it's blind).
                        net.minecraft.core.Direction face = ElectrolyzingArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu);
                        net.zagdrath.arcforge.machine.config.SideMode mode = net.zagdrath.arcforge.multiblock.MultiblockPorts.get(accessor.getLevel(), pos, face);
                        tooltip.add(Component.translatable("jade.arcforge.electrolyzing_array.bay", Component.translatable(spot.translationKey()),
                                mode == net.zagdrath.arcforge.machine.config.SideMode.NONE ? Component.translatable("jade.arcforge.electrolyzing_array.blind")
                                        : Component.translatable("gui.arcforge.side_mode." + (mode == net.zagdrath.arcforge.machine.config.SideMode.OXYGEN ? "oxygen_chlorine"
                                                : mode == net.zagdrath.arcforge.machine.config.SideMode.ENERGY ? "energy_input" : mode.getSerializedName()))).withStyle(ChatFormatting.GRAY));
                    }
                }
                tooltip.add(Component.translatable("jade.arcforge.electrolyzing_array.lanes", data.lanes(), ElectrolyzingArrayBlockEntity.LANES)
                        .withStyle(ChatFormatting.GRAY));
                if (data.fePerMb() > 0) {
                    tooltip.add(Component.translatable("jade.arcforge.electrolyzing_array.cost", String.format(java.util.Locale.ROOT, "%,d", data.fePerMb()))
                            .withStyle(ChatFormatting.GRAY));
                }
                tooltip.add(MachineStatus.byId(data.status() & 0xFF).getDescription().copy().withStyle(ChatFormatting.GRAY));
            });
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
