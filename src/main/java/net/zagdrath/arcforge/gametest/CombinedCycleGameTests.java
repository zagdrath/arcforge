/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.steam.ExhaustGas;

// Combined cycle: the Heat Recovery Steam Generator forming round its tube banks; a Gas Turbine Array's exhaust going
// straight into one standing against its exhaust end and coming out as steam at about 6 FE per HU, its Carbon Dioxide
// in the stack's flue; single-pressure running with no Low-Pressure port; and a Duct Burner firing the gas hot enough
// for Superheated Steam. Every HRSG here is 5x5x9 along X (63 tube banks, 62 with a Duct Burner: 25,200 HU/t).
public final class CombinedCycleGameTests {
    private CombinedCycleGameTests() {}

    // A 5x5x9 HRSG along X from min: tube banks inside (a Duct Burner at the hot end's middle if burner), then the casings.
    static void buildHrsg(GameTestHelper helper, BlockPos min, boolean burner) {
        for (int x = 1; x < 8; x++) {
            for (int y = 1; y < 4; y++) {
                for (int z = 1; z < 4; z++) {
                    helper.setBlock(min.offset(x, y, z), burner && x == 1 && y == 2 && z == 2 ? ModBlocks.DUCT_BURNER.get() : ModBlocks.HRSG_TUBE_BANK.get());
                }
            }
        }
        for (int x = 0; x < 9; x++) {
            for (int y = 0; y < 5; y++) {
                for (int z = 0; z < 5; z++) {
                    if (x == 0 || x == 8 || y == 0 || y == 4 || z == 0 || z == 4) {
                        helper.setBlock(min.offset(x, y, z), ModBlocks.HRSG_CASING.get());
                    }
                }
            }
        }
    }

    static HeatRecoverySteamGeneratorBlockEntity hrsg(GameTestHelper helper, BlockPos min) {
        return helper.getBlockEntity(min, HeatRecoverySteamGeneratorBlockEntity.class);
    }

    // It forms round its tube banks and counts them (62 and a burner: 24,800 HU/t), and a new one gets its fitted ports.
    static void forms(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        buildHrsg(helper, min, true);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, min);
                    helper.assertTrue(hrsg.isMaster() && hrsg.getShell() != null, "The HRSG did not form");
                    helper.assertTrue(hrsg.getTubes() == 62 && hrsg.getBurners() == 1, "It counts " + hrsg.getTubes() + " tube banks and "
                            + hrsg.getBurners() + " burners");
                    helper.assertTrue(hrsg.maxHeat() == 62 * ArcforgeConfig.HRSG_HEAT_PER_TUBE_BANK.getAsInt(), "Its tube banks take " + hrsg.maxHeat() + " HU/t");
                    var ports = MultiblockPorts.list(helper.getLevel(), hrsg);
                    helper.assertTrue(ports.stream().anyMatch(port -> port.mode() == SideMode.EXHAUST && port.face().getAxis() == Direction.Axis.X),
                            "No Exhaust port on an end");
                    helper.assertTrue(ports.stream().anyMatch(port -> port.mode() == SideMode.STEAM && port.face().getAxis() == Direction.Axis.Z),
                            "No Steam port on the back");
                })
                .thenSucceed();
    }

    // A 3x3x7 Gas Turbine Array burning Naphtha (17,500 HU/t: 122,500 FE/t) against the HRSG's hot end: its 10,500 HU/t of
    // exhaust at 600°C goes straight in, nothing vents, and the HRSG boils High-Pressure Steam and Steam worth about 6 FE
    // for each HU it recovers (36 FE a mB and 20). The Naphtha's Carbon Dioxide comes out at the stack.
    static void turbineFeedsHrsg(GameTestHelper helper) {
        BlockPos turbineMin = new BlockPos(1, 2, 2);
        BlockPos hrsgMin = new BlockPos(8, 1, 1);
        SteamGameTests.buildShell(helper, turbineMin, Direction.Axis.X, 7, ModBlocks.GAS_TURBINE_ARRAY_CASING.get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> buildHrsg(helper, hrsgMin, false))
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = helper.getBlockEntity(turbineMin, GasTurbineArrayBlockEntity.class);
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, hrsgMin);
                    helper.assertTrue(turbine.isMaster() && hrsg.isMaster(), "Something did not form");
                    helper.assertTrue(hrsg.getHotEnd() == Direction.AxisDirection.NEGATIVE, "The HRSG's hot end isn't against the turbine");
                    // A cylinder on its Output port, so it runs dual-pressure (with nothing there it would run single).
                    for (var port : MultiblockPorts.list(helper.getLevel(), hrsg)) {
                        if (port.mode() == SideMode.OUTPUT) {
                            helper.getLevel().setBlockAndUpdate(port.pos().relative(port.face()),
                                    ModBlocks.pressurizedCylinder(net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED).get().defaultBlockState());
                        }
                    }
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(Fluids.WATER), 30_000);
                    SteamGameTests.fill(turbine.getFluidHandler(SideMode.INPUT), FluidResource.of(ModFluids.NAPHTHA.get()), 20_000);
                })
                // 20 ticks of ignition, then about 10 running (the feedwater lasts about 14 at 2,160 mB/t).
                .thenIdle(30)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = helper.getBlockEntity(turbineMin, GasTurbineArrayBlockEntity.class);
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, hrsgMin);
                    helper.assertTrue(turbine.getFePerTick() > 0 && turbine.getExhaustHu() == 10_500, "The turbine makes " + turbine.getFePerTick()
                            + " FE/t and " + turbine.getExhaustHu() + " HU/t of exhaust");
                    helper.assertFalse(turbine.isVenting(), "The turbine vents with an HRSG on its exhaust");
                    helper.assertTrue(hrsg.getGasIn() >= 218 && hrsg.getGasCelsius() == 600, "The HRSG cools " + hrsg.getGasIn() + " mB/t at "
                            + hrsg.getGasCelsius() + "°C");
                    int recovered = hrsg.getRecoveredHu();
                    helper.assertTrue(Math.abs(recovered - 10_500) <= 150, "It recovers " + recovered + " HU/t of 10,500");
                    helper.assertTrue(hrsg.getHighMade() > 0 && hrsg.getLowMade() > 0, "It makes " + hrsg.getHighMade() + " and " + hrsg.getLowMade() + " mB/t");
                    double fe = hrsg.getHighMade() * 36.0 + hrsg.getLowMade() * 20.0;
                    helper.assertTrue(Math.abs(fe / recovered - 6.0) < 0.3, "Its steam is worth " + fe / recovered + " FE per HU");
                    helper.assertTrue(hrsg.getHighSteam().getResource(0).is(ModFluids.HIGH_PRESSURE_STEAM.get()), "The high-pressure drum holds "
                            + hrsg.getHighSteam().getResource(0));
                    helper.assertTrue(hrsg.getFlue().getTank().getAmount() > 0, "No Carbon Dioxide reached the stack");
                })
                .thenSucceed();
    }

    // With its Low-Pressure Steam (Output) port cleared it runs single-pressure: all the heat into High-Pressure Steam.
    static void singlePressure(GameTestHelper helper) {
        singlePressure(helper, true);
    }

    // With its Output port left on but nothing on it, the same: a Steam tank nothing drains never stops it.
    static void singlePressureUnconnected(GameTestHelper helper) {
        singlePressure(helper, false);
    }

    private static void singlePressure(GameTestHelper helper, boolean clearPort) {
        BlockPos min = new BlockPos(1, 1, 1);
        buildHrsg(helper, min, false);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, min);
                    helper.assertTrue(hrsg.isMaster(), "The HRSG did not form");
                    for (var port : MultiblockPorts.list(helper.getLevel(), hrsg)) {
                        if (clearPort && port.mode() == SideMode.OUTPUT) {
                            MultiblockPorts.set(helper.getLevel(), hrsg, port.pos(), SideMode.NONE, port.face());
                        }
                    }
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(Fluids.WATER), 20_000);
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.EXHAUST), ExhaustGas.of(600, 0), 5_000);
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, min);
                    helper.assertTrue(hrsg.getHighMade() > 0 && hrsg.getLowMade() == 0 && hrsg.getLowSteam().getAmount() == 0,
                            "Single-pressure it makes " + hrsg.getHighMade() + " and " + hrsg.getLowMade() + " mB/t");
                    double fe = hrsg.getHighMade() * 36.0;
                    helper.assertTrue(Math.abs(fe / hrsg.getRecoveredHu() - 6.0) < 0.3, "Its steam is worth " + fe / hrsg.getRecoveredHu() + " FE per HU");
                })
                .thenSucceed();
    }

    // A Duct Burner on Hydrogen fires a trickle of 600°C exhaust to 1,000°C (into the tube capacity it leaves spare):
    // Superheated Steam, and the fuel goes down.
    static void ductFiring(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        buildHrsg(helper, min, true);
        int[] fuelBefore = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, min);
                    helper.assertTrue(hrsg.isMaster() && hrsg.getBurners() == 1, "The HRSG did not form with its burner");
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(Fluids.WATER), 20_000);
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(ModFluids.HYDROGEN.get()), 4_000);
                    SteamGameTests.fill(hrsg.getFluidHandler(SideMode.EXHAUST), ExhaustGas.of(600, 0), 50);
                    fuelBefore[0] = hrsg.getFuel().getAmount();
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, min);
                    helper.assertTrue(fuelBefore[0] > 0, "The fuel tank refused Hydrogen");
                    helper.assertTrue(hrsg.getHighSteam().getResource(0).is(ModFluids.SUPERHEATED_STEAM.get()),
                            "Fired, the high-pressure drum holds " + hrsg.getHighSteam().getResource(0));
                    helper.assertTrue(hrsg.getFuel().getAmount() < fuelBefore[0], "The burner burned no fuel");
                })
                .thenSucceed();
    }

    // Heat upgrades get more heat out of each mB of duct burner fuel: x(1 + n/8), so with all 8 the same firing burns
    // half the fuel. Two HRSGs fed alike, one with 8 Heat upgrades.
    static void ductFiringHeatUpgrades(GameTestHelper helper) {
        BlockPos plain = new BlockPos(1, 1, 1), upgraded = new BlockPos(1, 1, 8);
        buildHrsg(helper, plain, true);
        buildHrsg(helper, upgraded, true);
        BlockPos[] mins = { plain, upgraded };
        int[] fuelBefore = new int[2];
        long[] fired = new long[2];
        double hydrogen = net.zagdrath.arcforge.heat.BurnerFuel.of(FluidResource.of(ModFluids.HYDROGEN.get())).huPerMb();
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    for (int i = 0; i < 2; i++) {
                        HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, mins[i]);
                        helper.assertTrue(hrsg.isMaster() && hrsg.getBurners() == 1, "HRSG " + i + " did not form with its burner");
                        SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(Fluids.WATER), 20_000);
                        SteamGameTests.fill(hrsg.getFluidHandler(SideMode.INPUT), FluidResource.of(ModFluids.HYDROGEN.get()), 4_000);
                    }
                    HeatRecoverySteamGeneratorBlockEntity sped = hrsg(helper, upgraded);
                    CrushingGameTests.install(sped.getItems(), ModItems.HEAT_UPGRADE.get(), net.zagdrath.arcforge.upgrade.UpgradeType.MAX_PER_MACHINE);
                    helper.assertTrue(Math.abs(sped.firingMultiplier() - 2.0) < 1e-9 && hrsg(helper, plain).firingMultiplier() == 1.0,
                            "8 Heat upgrades fire x" + sped.firingMultiplier());
                    helper.assertTrue(Math.abs(HeatRecoverySteamGeneratorBlockEntity.firingMultiplier(4) - 1.5) < 1e-9, "4 Heat upgrades fire x"
                            + HeatRecoverySteamGeneratorBlockEntity.firingMultiplier(4));
                    for (int i = 0; i < 2; i++) {
                        fuelBefore[i] = hrsg(helper, mins[i]).getFuel().getAmount();
                    }
                })
                .thenExecuteFor(20, () -> {
                    for (int i = 0; i < 2; i++) {
                        HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, mins[i]);
                        fired[i] += hrsg.getFiringHu();
                        SteamGameTests.fill(hrsg.getFluidHandler(SideMode.EXHAUST), ExhaustGas.of(600, 0), 50);
                    }
                })
                .thenExecute(() -> {
                    for (int i = 0; i < 2; i++) {
                        HeatRecoverySteamGeneratorBlockEntity hrsg = hrsg(helper, mins[i]);
                        // The HRSGs ticked once more on the last exhaust fed above: count that firing too.
                        fired[i] += hrsg.getFiringHu();
                        int used = fuelBefore[i] - hrsg.getFuel().getAmount();
                        double expected = fired[i] / (hydrogen * hrsg.firingMultiplier());
                        helper.assertTrue(fired[i] > 0 && Math.abs(used - expected) <= 2.0 + 0.01 * expected,
                                "HRSG " + i + " fired " + fired[i] + " HU on " + used + " mB of Hydrogen, not " + expected);
                    }
                })
                .thenSucceed();
    }
}
