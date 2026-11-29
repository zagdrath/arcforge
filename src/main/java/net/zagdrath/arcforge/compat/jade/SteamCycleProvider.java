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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.block.multiblock.CondenserArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.SuperheaterArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.CondenserArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.HeliumGasTurbineBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.NuclearSteamTurbineBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamBoilerArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SuperheaterArrayBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.HeliumTurbineLayout;
import net.zagdrath.arcforge.steam.NuclearTurbineLayout;
import net.zagdrath.arcforge.steam.SteamGrade;
import net.zagdrath.arcforge.steam.TurbineLayout;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IDisplayHelper;

// The steam cycle in Jade, looking at any casing: a Steam Boiler Array's "Heat use 3,200 / 3,200 HU/t" (gold at its
// limit, so an undersized boiler behind a heat source shows), a Superheater Array's "Steam → Superheated · 200 mB/t" (or
// "Passing through (420 °C)"), a Condenser Array's "Condensing 287 mB/t", and a Steam Turbine Array's exhaust
// ("Exhaust: 1,200 mB", "Vacuum bonus +10%"), with the part of the turbine-generator set the casing is in ("Section:
// Low-pressure casing", or "Low-pressure casing 2 of 3" on a set with several) and, on a fitted spot, the port that
// fits there ("Exhaust neck: fits an Exhaust port"); a Nuclear Steam Turbine's section and spots the same way, and its
// minimum flow, or why it tripped ("Tripped: steam 3,000 of the 14,700 mB/t it needs"). Their tanks and heat show
// through Jade's own views. This half gathers the data on the server; Client draws it.
public enum SteamCycleProvider implements StreamServerDataProvider<BlockAccessor, SteamCycleProvider.Data> {
    INSTANCE;

    public static final Identifier UID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "steam_cycle");

    public enum Kind { SUPERHEATER, CONDENSER, TURBINE, BOILER, NUCLEAR_TURBINE, HELIUM_TURBINE, HRSG }

    // Superheater: a = the input grade (-1 none), b = the grade made (-1 passing through), c = mB/t, d = °C.
    // Condenser: c = mB/t condensed. Turbine: a = 1 with an Exhaust port, b = 1 with the vacuum bonus, c = mB of exhaust,
    // d = the TurbineLayout.Part the block is in, plus 1 (0 unknown), and its TurbineLayout.Spot times 16.
    // Boiler: c = HU/t it boiled with last tick, d = the most HU/t it boils with.
    // Nuclear turbine: a = 1 with an Exhaust port, plus 2 while tripped, plus 4 while it has the vacuum bonus; b = the
    // steam coming in (mB/t), c = its minimum flow (mB/t), d = the NuclearTurbineLayout.Part the block shows, plus 1 (0
    // unknown), its Spot times 16, its low-pressure casing's number times 256 and how many there are times 4096.
    // Helium turbine: b = the Hot Helium coming in (mB/t), c = its rated flow (mB/t), d = the HeliumTurbineLayout.Part the
    // block shows, plus 1 (0 unknown), its Spot times 16, its power turbine's number times 256 and how many times 4096.
    // HRSG: a = the gas temperature after the duct burners (°C) plus the HrsgLayout.Part the block shows plus 1 times 8192,
    // and its Spot times 65536; b = the gas it cooled (mB/t); c = High-Pressure (or Superheated) Steam made, plus 1 << 30
    // when superheated; d = Steam made at low pressure.
    public record Data(int kind, int a, int b, int c, int d) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Data::kind,
                ByteBufCodecs.VAR_INT, Data::a,
                ByteBufCodecs.VAR_INT, Data::b,
                ByteBufCodecs.VAR_INT, Data::c,
                ByteBufCodecs.VAR_INT, Data::d,
                Data::new);
    }

    @Override
    public @Nullable Data streamData(BlockAccessor accessor) {
        Level level = accessor.getLevel();
        BlockEntity blockEntity = accessor.getBlockEntity();
        SuperheaterArrayBlockEntity superheater = SuperheaterArrayCasingBlock.STRUCTURE.findController(level, accessor.getPosition());
        if (superheater != null) {
            SteamGrade in = SteamGrade.of(superheater.getSteamIn().getResource(0));
            SteamGrade target = superheater.getTarget();
            return new Data(Kind.SUPERHEATER.ordinal(), in != null ? in.ordinal() : -1, target != null ? target.ordinal() : -1,
                    superheater.getFlow(), superheater.getHeat().getTemperature());
        }
        CondenserArrayBlockEntity condenser = CondenserArrayCasingBlock.STRUCTURE.findController(level, accessor.getPosition());
        if (condenser != null) {
            return new Data(Kind.CONDENSER.ordinal(), 0, 0, condenser.getCondensed(), 0);
        }
        var boilerMaster = blockEntity instanceof SteamBoilerArrayBlockEntity casing ? casing.getMaster() : WindowProviders.master(level, accessor.getPosition());
        if (boilerMaster instanceof SteamBoilerArrayBlockEntity boiler) {
            return new Data(Kind.BOILER.ordinal(), 0, 0, boiler.getCore().getHeatUsed(), boiler.maxHeatPerTick());
        }
        var turbineMaster = blockEntity instanceof SteamTurbineArrayBlockEntity casing ? casing.getMaster() : WindowProviders.master(level, accessor.getPosition());
        if (turbineMaster instanceof SteamTurbineArrayBlockEntity turbine) {
            int where = 0;
            ShellStructure.Shell shell = turbine.getShell();
            if (shell != null && shell.contains(accessor.getPosition())) {
                TurbineLayout layout = TurbineLayout.of(shell, turbine.getFacing(), turbine.isGeneratorLow());
                int u = layout.modelU(TurbineLayout.blockU(shell, accessor.getPosition()));
                where = layout.partAt(u).ordinal() + 1 | layout.spotAt(shell, accessor.getPosition()).ordinal() << 4
                        | layout.lowNumberAt(u) << 8 | layout.lowCount() << 12;
            }
            return new Data(Kind.TURBINE.ordinal(), turbine.hasExhaust() ? 1 : 0, turbine.isVacuum() ? 1 : 0, turbine.getExhaust().getAmount(), where);
        }
        var nuclearMaster = blockEntity instanceof NuclearSteamTurbineBlockEntity casing ? casing.getMaster() : null;
        if (nuclearMaster instanceof NuclearSteamTurbineBlockEntity turbine) {
            int where = 0;
            ShellStructure.Shell shell = turbine.getShell();
            if (shell != null && shell.contains(accessor.getPosition())) {
                NuclearTurbineLayout layout = NuclearTurbineLayout.of(shell, turbine.getFacing(), turbine.isGeneratorLow());
                int u = layout.modelU(TurbineLayout.blockU(shell, accessor.getPosition()));
                where = layout.partAt(shell, accessor.getPosition()).ordinal() + 1 | layout.spotAt(shell, accessor.getPosition()).ordinal() << 4
                        | layout.lowNumberAt(u) << 8 | layout.lowPressureCount() << 12;
            }
            return new Data(Kind.NUCLEAR_TURBINE.ordinal(), (turbine.hasExhaust() ? 1 : 0) | (turbine.isTripped() ? 2 : 0) | (turbine.hasVacuum() ? 4 : 0),
                    (int) Math.round(turbine.getInflow()), turbine.minFlow(), where);
        }
        var hrsgMaster = blockEntity instanceof net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity casing ? casing.getMaster() : null;
        if (hrsgMaster instanceof net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity hrsg) {
            int where = 0;
            ShellStructure.Shell shell = hrsg.getShell();
            net.zagdrath.arcforge.steam.HrsgLayout layout = hrsg.layout();
            if (shell != null && layout != null && shell.contains(accessor.getPosition())) {
                where = (layout.partAt(layout.canonicalBlockU(shell, accessor.getPosition())).ordinal() + 1) << 13
                        | layout.spotAt(shell, accessor.getPosition()).ordinal() << 16;
            }
            return new Data(Kind.HRSG.ordinal(), Math.min(hrsg.getFiredCelsius(), 8191) | where, hrsg.getGasIn(),
                    hrsg.getHighMade() | (hrsg.isSuperheating() ? 1 << 30 : 0), hrsg.getLowMade());
        }
        var heliumMaster = blockEntity instanceof HeliumGasTurbineBlockEntity casing ? casing.getMaster() : null;
        if (heliumMaster instanceof HeliumGasTurbineBlockEntity turbine) {
            int where = 0;
            ShellStructure.Shell shell = turbine.getShell();
            if (shell != null && shell.contains(accessor.getPosition())) {
                HeliumTurbineLayout layout = HeliumTurbineLayout.of(shell, turbine.getFacing(), turbine.isGeneratorLow());
                int u = layout.modelU(TurbineLayout.blockU(shell, accessor.getPosition()));
                where = layout.partAt(shell, accessor.getPosition()).ordinal() + 1 | layout.spotAt(shell, accessor.getPosition()).ordinal() << 4
                        | layout.turbineNumberAt(u) << 8 | layout.turbineCount() << 12;
            }
            return new Data(Kind.HELIUM_TURBINE.ordinal(), 0, (int) Math.round(turbine.getInflow()), turbine.maxFlow(), where);
        }
        return null;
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
            SteamCycleProvider.INSTANCE.decodeFromData(accessor).ifPresent(data -> {
                IDisplayHelper display = IDisplayHelper.get();
                switch (Kind.values()[Math.clamp(data.kind(), 0, Kind.values().length - 1)]) {
                    case SUPERHEATER -> {
                        if (data.a() < 0) {
                            return;
                        }
                        SteamGrade in = SteamGrade.values()[data.a()];
                        if (data.b() >= 0) {
                            SteamGrade out = SteamGrade.values()[data.b()];
                            tooltip.add(Component.translatable("jade.arcforge.superheater", in.shortName(), out.shortName().copy().withColor(out.guiColor()),
                                    display.humanReadableNumber(data.c(), "", false)));
                        } else {
                            tooltip.add(Component.translatable("jade.arcforge.superheater.passing", data.d()).withStyle(ChatFormatting.GRAY));
                        }
                    }
                    case BOILER -> tooltip.add(Component.translatable("jade.arcforge.boiler.heat_use", display.humanReadableNumber(data.c(), "", false),
                            display.humanReadableNumber(data.d(), "", false)).withStyle(data.c() >= data.d() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
                    case CONDENSER -> tooltip.add(Component.translatable("jade.arcforge.condenser", display.humanReadableNumber(data.c(), "", false)));
                    case NUCLEAR_TURBINE -> {
                        int part = (data.d() & 15) - 1;
                        if (part >= 0 && part < NuclearTurbineLayout.Part.values().length) {
                            int number = data.d() >> 8 & 15, of = data.d() >> 12 & 15;
                            NuclearTurbineLayout.Part named = NuclearTurbineLayout.Part.values()[part];
                            Component name = number > 0 && of > 1 && named == NuclearTurbineLayout.Part.LOW_PRESSURE
                                    ? Component.translatable("arcforge.nuclear_steam_turbine.part.low_pressure_numbered", number, of)
                                    : Component.translatable(named.translationKey());
                            tooltip.add(Component.translatable("jade.arcforge.turbine.section", name).withStyle(ChatFormatting.GRAY));
                        }
                        int spot = data.d() >> 4 & 15;
                        if (spot > 0 && spot < NuclearTurbineLayout.Spot.values().length) {
                            tooltip.add(Component.translatable(NuclearTurbineLayout.Spot.values()[spot].translationKey()).withStyle(ChatFormatting.GRAY));
                        }
                        if ((data.a() & 2) != 0) {
                            tooltip.add(Component.translatable("jade.arcforge.nuclear_turbine.tripped", display.humanReadableNumber(data.b(), "", false),
                                    display.humanReadableNumber(data.c(), "", false)).withStyle(ChatFormatting.GOLD));
                        } else {
                            tooltip.add(Component.translatable("jade.arcforge.nuclear_turbine.minimum", display.humanReadableNumber(data.c(), "", false))
                                    .withStyle(ChatFormatting.GRAY));
                        }
                        if ((data.a() & 4) != 0) {
                            tooltip.add(Component.translatable("jade.arcforge.turbine.vacuum",
                                    Math.round(ArcforgeConfig.NUCLEAR_TURBINE_VACUUM_BONUS.getAsDouble() * 100)).withStyle(ChatFormatting.AQUA));
                        } else if ((data.a() & 1) == 0) {
                            tooltip.add(Component.translatable("gui.arcforge.turbine.venting").withStyle(ChatFormatting.GRAY));
                        }
                    }
                    case HRSG -> {
                        int part = (data.a() >> 13 & 7) - 1;
                        if (part >= 0 && part < net.zagdrath.arcforge.steam.HrsgLayout.Part.values().length) {
                            tooltip.add(Component.translatable("jade.arcforge.turbine.section",
                                    Component.translatable(net.zagdrath.arcforge.steam.HrsgLayout.Part.values()[part].translationKey())).withStyle(ChatFormatting.GRAY));
                        }
                        int spot = data.a() >> 16 & 15;
                        if (spot > 0 && spot < net.zagdrath.arcforge.steam.HrsgLayout.Spot.values().length) {
                            tooltip.add(Component.translatable(net.zagdrath.arcforge.steam.HrsgLayout.Spot.values()[spot].translationKey())
                                    .withStyle(ChatFormatting.GRAY));
                        }
                        if (data.b() > 0) {
                            tooltip.add(Component.translatable("jade.arcforge.hrsg.gas", display.humanReadableNumber(data.b(), "", false), data.a() & 8191));
                            boolean superheated = (data.c() & 1 << 30) != 0;
                            tooltip.add(Component.translatable(superheated ? "jade.arcforge.hrsg.steam_superheated" : "jade.arcforge.hrsg.steam",
                                    display.humanReadableNumber(data.c() & ~(1 << 30), "", false), display.humanReadableNumber(data.d(), "", false)));
                        }
                    }
                    case HELIUM_TURBINE -> {
                        int part = (data.d() & 15) - 1;
                        if (part >= 0 && part < HeliumTurbineLayout.Part.values().length) {
                            int number = data.d() >> 8 & 15, of = data.d() >> 12 & 15;
                            HeliumTurbineLayout.Part named = HeliumTurbineLayout.Part.values()[part];
                            Component name = number > 0 && of > 1 && named == HeliumTurbineLayout.Part.POWER_TURBINE
                                    ? Component.translatable("arcforge.helium_gas_turbine.part.power_turbine_numbered", number, of)
                                    : Component.translatable(named.translationKey());
                            tooltip.add(Component.translatable("jade.arcforge.turbine.section", name).withStyle(ChatFormatting.GRAY));
                        }
                        int spot = data.d() >> 4 & 15;
                        if (spot > 0 && spot < HeliumTurbineLayout.Spot.values().length) {
                            tooltip.add(Component.translatable(HeliumTurbineLayout.Spot.values()[spot].translationKey()).withStyle(ChatFormatting.GRAY));
                        }
                        tooltip.add(Component.translatable("jade.arcforge.helium_turbine.inflow", display.humanReadableNumber(data.b(), "", false),
                                display.humanReadableNumber(data.c(), "", false)).withStyle(ChatFormatting.GRAY));
                    }
                    case TURBINE -> {
                        int part = (data.d() & 15) - 1;
                        if (part >= 0 && part < TurbineLayout.Part.values().length) {
                            // One of several low-pressure casings: "Low-pressure casing 2 of 3".
                            int number = data.d() >> 8 & 15, of = data.d() >> 12 & 15;
                            Component name = number > 0 ? Component.translatable("arcforge.steam_turbine_array.part.low_pressure_numbered", number, of)
                                    : Component.translatable(TurbineLayout.Part.values()[part].translationKey());
                            tooltip.add(Component.translatable("jade.arcforge.turbine.section", name).withStyle(ChatFormatting.GRAY));
                        }
                        int spot = data.d() >> 4 & 15;
                        if (spot > 0 && spot < TurbineLayout.Spot.values().length) {
                            tooltip.add(Component.translatable(TurbineLayout.Spot.values()[spot].translationKey()).withStyle(ChatFormatting.GRAY));
                        }
                        if (data.a() == 0) {
                            return;
                        }
                        tooltip.add(Component.translatable("jade.arcforge.turbine.exhaust",
                                Component.translatable("gui.arcforge.mb_amount", display.humanReadableNumber(data.c(), "", false))));
                        if (data.b() != 0) {
                            tooltip.add(Component.translatable("jade.arcforge.turbine.vacuum",
                                    Math.round(ArcforgeConfig.TURBINE_ARRAY_VACUUM_BONUS.getAsDouble() * 100)).withStyle(ChatFormatting.AQUA));
                        }
                    }
                }
            });
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
