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
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.GasTurbineLayout;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IDisplayHelper;

// The Gas Turbine Array in Jade, looking at any casing or window: the part of the model there and its fitted port spot
// (see GasTurbineLayout), "8.4k rpm · 4,200 FE/t", the throttle in Throttle mode, the exhaust ("Exhaust gas 13,500 HU/t at
// 625°C", "267 mB/t of Hot Exhaust Gas", plus "Venting" when no Exhaust port takes it) and the status.
// Its fuel, lubricant and FE show through Jade's own views.
public enum GasTurbineProvider implements StreamServerDataProvider<BlockAccessor, GasTurbineProvider.Data> {
    INSTANCE;

    public static final Identifier UID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "gas_turbine");

    // throttle: % in Throttle mode, else -1. status: the MachineStatus in its low byte, the GasTurbineLayout.Part + 1 (0 for
    // none) in the next and the Spot in the one above.
    public record Data(int rpm, int fePerTick, int throttle, int exhaustHu, int exhaustCelsius, int ventedHu, int status, int exhaustMb) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Data::rpm,
                ByteBufCodecs.VAR_INT, Data::fePerTick,
                ByteBufCodecs.VAR_INT, Data::throttle,
                ByteBufCodecs.VAR_INT, Data::exhaustHu,
                ByteBufCodecs.VAR_INT, Data::exhaustCelsius,
                ByteBufCodecs.VAR_INT, Data::ventedHu,
                ByteBufCodecs.VAR_INT, Data::status,
                ByteBufCodecs.VAR_INT, Data::exhaustMb,
                Data::new);
    }

    @Override
    public @Nullable Data streamData(BlockAccessor accessor) {
        // A casing's master, or the array a window belongs to.
        var master = accessor.getBlockEntity() instanceof GasTurbineArrayBlockEntity casing ? casing.getMaster()
                : WindowProviders.master(accessor.getLevel(), accessor.getPosition());
        if (!(master instanceof GasTurbineArrayBlockEntity turbine)) {
            return null;
        }
        int throttle = turbine.getRedstoneMode() == RedstoneMode.THROTTLE ? (int) Math.round(turbine.throttle() * 100.0) : -1;
        int where = 0;
        ShellStructure.Shell shell = turbine.getShell();
        if (shell != null && shell.contains(accessor.getPosition())) {
            GasTurbineLayout layout = GasTurbineLayout.of(shell, turbine.getIntakeEnd(), turbine.getFacing());
            where = (layout.partAt(shell, accessor.getPosition()).ordinal() + 1) << 8 | layout.spotAt(shell, accessor.getPosition()).ordinal() << 16;
        }
        return new Data((int) Math.round(turbine.getRpm()), turbine.getFePerTick(), throttle, turbine.getExhaustHu(), turbine.getExhaustCelsius(),
                turbine.getVentedHu(), turbine.getStatus().ordinal() | where, turbine.getExhaustMb());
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
            GasTurbineProvider.INSTANCE.decodeFromData(accessor).ifPresent(data -> {
                IDisplayHelper display = IDisplayHelper.get();
                int part = (data.status() >> 8 & 0xFF) - 1, spot = data.status() >> 16 & 0xFF;
                if (part >= 0 && part < GasTurbineLayout.Part.values().length) {
                    tooltip.add(Component.translatable(GasTurbineLayout.Part.values()[part].translationKey()).withStyle(ChatFormatting.GRAY));
                }
                if (spot > 0 && spot < GasTurbineLayout.Spot.values().length) {
                    tooltip.add(Component.translatable(GasTurbineLayout.Spot.values()[spot].translationKey()).withStyle(ChatFormatting.GRAY));
                }
                tooltip.add(Component.translatable("jade.arcforge.gas_turbine", String.format(java.util.Locale.ROOT, "%.1f", data.rpm() / 1000.0),
                        display.humanReadableNumber(data.fePerTick(), "", false)));
                if (data.throttle() >= 0) {
                    tooltip.add(Component.translatable("gui.arcforge.gas_turbine.throttle", data.throttle()).withStyle(ChatFormatting.GRAY));
                }
                if (data.exhaustHu() > 0) {
                    tooltip.add(Component.translatable("gui.arcforge.gas_turbine.exhaust_tooltip",
                            display.humanReadableNumber(data.exhaustHu(), "", false), data.exhaustCelsius()));
                    if (data.exhaustMb() > 0) {
                        tooltip.add(Component.translatable("gui.arcforge.gas_turbine.exhaust_gas", display.humanReadableNumber(data.exhaustMb(), "", false))
                                .withStyle(ChatFormatting.GRAY));
                    }
                    if (data.ventedHu() > 0) {
                        tooltip.add(Component.translatable("gui.arcforge.gas_turbine.exhaust_venting",
                                display.humanReadableNumber(data.ventedHu(), "", false)).withStyle(ChatFormatting.GOLD));
                    }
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
