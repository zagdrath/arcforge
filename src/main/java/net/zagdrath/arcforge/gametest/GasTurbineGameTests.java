/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.zagdrath.arcforge.block.multiblock.GasTurbineArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.steam.GasTurbineLayout;

// The Gas Turbine Array: which fuels it takes, the throttle, flameout and restart, its exhaust gas, a blocked
// intake, the rotor spooling up and coasting down, and its model's layout and walkway. Every turbine here is 3x3x7 along X (the smallest), so it
// burns up to 17,500 HU/t (43.75 mB/t of Naphtha for 122,500 FE/t).
public final class GasTurbineGameTests {
    private GasTurbineGameTests() {}

    private static void build(GameTestHelper helper, BlockPos min) {
        SteamGameTests.buildShell(helper, min, Direction.Axis.X, 7, ModBlocks.GAS_TURBINE_ARRAY_CASING.get());
    }

    private static GasTurbineArrayBlockEntity turbine(GameTestHelper helper, BlockPos min) {
        return helper.getBlockEntity(min, GasTurbineArrayBlockEntity.class);
    }

    private static int fill(GasTurbineArrayBlockEntity turbine, Fluid fluid, int amount) {
        return SteamGameTests.fill(turbine.getFluidHandler(SideMode.INPUT), FluidResource.of(fluid), amount);
    }

    private static GasTurbineArrayCasingBlock.End end(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(GasTurbineArrayCasingBlock.END);
    }

    // Naphtha, Light Oil, Ethanol and Hydrogen burn in it; Heavy Oil, Creosote and water don't. Both ends are
    // open, so the intake is the negative (west) end; the tank holds 32,000 mB per block of length.
    static void fuelAcceptance(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        build(helper, min);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster() && turbine.getLength() == 7, "The turbine did not form");
                    helper.assertTrue(end(helper, new BlockPos(0, 2, 1)) == GasTurbineArrayCasingBlock.End.INTAKE, "No intake at the west end");
                    helper.assertTrue(end(helper, new BlockPos(6, 2, 1)) == GasTurbineArrayCasingBlock.End.EXHAUST, "No exhaust at the east end");
                    helper.assertTrue(end(helper, new BlockPos(2, 1, 1)) == GasTurbineArrayCasingBlock.End.NONE, "A side casing is marked as an end");
                    helper.assertTrue(turbine.getFuel().getCapacity() == 224_000, "The fuel tank holds " + turbine.getFuel().getCapacity());
                    for (Fluid fuel : new Fluid[] { ModFluids.NAPHTHA.get(), ModFluids.LIGHT_OIL.get(), ModFluids.ETHANOL.get(), ModFluids.HYDROGEN.get() }) {
                        helper.assertTrue(GasTurbineArrayBlockEntity.isFuel(FluidResource.of(fuel)), fuel + " is not a Gas Turbine fuel");
                    }
                    for (Fluid other : new Fluid[] { ModFluids.HEAVY_OIL.get(), ModFluids.CREOSOTE.get(), Fluids.WATER }) {
                        helper.assertFalse(GasTurbineArrayBlockEntity.isFuel(FluidResource.of(other)), other + " is a Gas Turbine fuel");
                        helper.assertTrue(fill(turbine, other, 1_000) == 0, "The tank took " + other);
                    }
                    helper.assertTrue(fill(turbine, ModFluids.NAPHTHA.get(), 1_000) == 1_000, "The tank refused Naphtha");
                })
                .thenSucceed();
    }

    // In Throttle mode the signal sets the fuel burned: signal 15 (a redstone block) burns 43.75 mB/t of Naphtha (17,500
    // HU/t) for 122,500 FE/t; signal 5 (a comparator reading a chest a third full) a third of that, 40,833 FE/t.
    static void throttle(GameTestHelper helper) {
        BlockPos full = new BlockPos(0, 1, 0);
        BlockPos third = new BlockPos(0, 1, 5);
        build(helper, full);
        build(helper, third);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        BlockPos chest = new BlockPos(2, 1, 9);
        BlockPos comparator = new BlockPos(2, 1, 8);
        helper.setBlock(new BlockPos(2, 0, 8), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 0, 9), Blocks.STONE);
        helper.setBlock(chest, Blocks.CHEST);
        ChestBlockEntity box = helper.getBlockEntity(chest, ChestBlockEntity.class);
        for (int i = 0; i < 9; i++) {
            box.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.SOUTH));
        int[] fuelBefore = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    for (BlockPos min : new BlockPos[] { full, third }) {
                        GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                        helper.assertTrue(turbine.isMaster(), "A turbine did not form");
                        turbine.setRedstoneMode(RedstoneMode.THROTTLE);
                        fill(turbine, ModFluids.NAPHTHA.get(), 20_000);
                    }
                })
                .thenIdle(320)
                .thenExecute(() -> fuelBefore[0] = turbine(helper, full).getFuel().getAmount())
                .thenIdle(4)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity fullTurbine = turbine(helper, full);
                    GasTurbineArrayBlockEntity thirdTurbine = turbine(helper, third);
                    helper.assertTrue(Math.abs(fullTurbine.throttle() - 1.0) < 1e-9, "Signal 15 throttles to " + fullTurbine.throttle());
                    helper.assertTrue(Math.abs(thirdTurbine.throttle() - 5.0 / 15.0) < 1e-9, "Signal 5 throttles to " + thirdTurbine.throttle());
                    helper.assertTrue(fullTurbine.getFePerTick() == 122_500, "Full throttle makes " + fullTurbine.getFePerTick() + " FE/t");
                    helper.assertTrue(thirdTurbine.getFePerTick() == 40_833, "A third throttle makes " + thirdTurbine.getFePerTick() + " FE/t");
                    int burned = fuelBefore[0] - fullTurbine.getFuel().getAmount();
                    // Whole mB are drained as the burn needs them, so four ticks take 175 mB, give or take one.
                    helper.assertTrue(Math.abs(burned - 175) <= 1, "Full throttle burned " + burned + " mB in four ticks");
                    helper.assertTrue(Math.abs(fullTurbine.fuelPerTick() - 43.75) < 1e-9, "Full throttle reports " + fullTurbine.fuelPerTick() + " mB/t");
                })
                .thenSucceed();
    }

    // Running dry is a flameout: it stops, waits 20 ticks, then ignites again once there is fuel.
    static void flameoutRestart(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        build(helper, min);
        long[] flamedOut = new long[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> fill(turbine(helper, min), ModFluids.NAPHTHA.get(), 100))
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getPhase() == GasTurbineArrayBlockEntity.Phase.RUNNING, "Not running yet"))
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getStatus() == MachineStatus.FLAMEOUT, "No flameout yet"))
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.getPhase() == GasTurbineArrayBlockEntity.Phase.OFF, "Still " + turbine.getPhase() + " after a flameout");
                    helper.assertTrue(turbine.getFePerTick() == 0, "Making " + turbine.getFePerTick() + " FE/t after a flameout");
                    flamedOut[0] = helper.getLevel().getGameTime();
                    fill(turbine, ModFluids.NAPHTHA.get(), 1_000);
                })
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(turbine(helper, min).getPhase() == GasTurbineArrayBlockEntity.Phase.OFF,
                        "Reignited " + (helper.getLevel().getGameTime() - flamedOut[0]) + " ticks after a flameout"))
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getPhase() == GasTurbineArrayBlockEntity.Phase.RUNNING, "Did not restart"))
                .thenExecute(() -> {
                    long waited = helper.getLevel().getGameTime() - flamedOut[0];
                    helper.assertTrue(waited >= 40, "Restarted " + waited + " ticks after the flameout (20 delay + 20 ignition)");
                })
                .thenSucceed();
    }

    // Six tenths of the fuel heat leaves as Hot Exhaust Gas at half the burn temperature (Naphtha: 7,500 HU/t at 600°C,
    // carrying 0.1 HU a mB for each °C over the 120°C stack: about 219 mB/t). A new turbine has an Exhaust port in the
    // middle of its exhaust end; a Pressurized Cylinder against it takes the gas, at 600°C with the Naphtha's Carbon
    // Dioxide on it, and nothing vents.
    static void exhaustGas(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        BlockPos cylinderPos = new BlockPos(7, 2, 1);
        build(helper, min);
        helper.setBlock(cylinderPos, ModBlocks.pressurizedCylinder(net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED).get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not form");
                    helper.assertTrue(MultiblockPorts.get(helper.getLevel(), helper.absolutePos(new BlockPos(6, 2, 1)), Direction.EAST) == SideMode.EXHAUST,
                            "A new turbine has no Exhaust port on its exhaust end");
                    fill(turbine, ModFluids.NAPHTHA.get(), 20_000);
                })
                .thenIdle(80)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.getExhaustHu() == 10_500 && turbine.getExhaustCelsius() == 600,
                            "Exhaust is " + turbine.getExhaustHu() + " HU/t at " + turbine.getExhaustCelsius() + "°C");
                    helper.assertTrue(turbine.getExhaustMb() >= 218 && turbine.getExhaustMb() <= 219, "Exhaust gas is " + turbine.getExhaustMb() + " mB/t");
                    helper.assertFalse(turbine.isVenting(), "The exhaust vents with a cylinder on its Exhaust port");
                    var cylinder = helper.getBlockEntity(cylinderPos, net.zagdrath.arcforge.blockentity.storage.PressurizedCylinderBlockEntity.class);
                    var gas = cylinder.getGas();
                    helper.assertTrue(!gas.isEmpty() && gas.is(ModFluids.HOT_EXHAUST_GAS.get()), "The cylinder holds " + gas);
                    var state = net.zagdrath.arcforge.steam.ExhaustGas.state(FluidResource.of(gas));
                    helper.assertTrue(state.celsius() == 600 && state.carbonDioxide() > 0, "The gas is " + state);
                })
                .thenSucceed();
    }

    // A Throttle Lever sets the throttle directly: at 15 the turbine burns at full throttle (122,500 FE/t), at 1 a
    // fifteenth of that (8,167 FE/t). The lever hangs on a stone block beside the turbine, which it powers.
    static void throttleLeverDrivesTurbine(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        BlockPos stone = new BlockPos(2, 1, 3);
        BlockPos lever = new BlockPos(2, 1, 4);
        build(helper, min);
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(lever, ModBlocks.THROTTLE_LEVER.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock.FACING, Direction.SOUTH));
        Runnable setFull = () -> ModBlocks.THROTTLE_LEVER.get().setPower(helper.getBlockState(lever), helper.getLevel(), helper.absolutePos(lever), 15, null);
        Runnable setOne = () -> ModBlocks.THROTTLE_LEVER.get().setPower(helper.getBlockState(lever), helper.getLevel(), helper.absolutePos(lever), 1, null);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not form");
                    turbine.setRedstoneMode(RedstoneMode.THROTTLE);
                    fill(turbine, ModFluids.NAPHTHA.get(), 20_000);
                    setFull.run();
                })
                .thenIdle(320)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.getFePerTick() == 122_500, "A lever at 15 makes " + turbine.getFePerTick() + " FE/t");
                    setOne.run();
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(Math.abs(turbine.throttle() - 1.0 / 15.0) < 1e-9, "A lever at 1 throttles to " + turbine.throttle());
                    helper.assertTrue(turbine.getFePerTick() == 8_167, "A lever at 1 makes " + turbine.getFePerTick() + " FE/t");
                })
                .thenSucceed();
    }

    // The exhaust gas goes through Pressurized Conduits too: the conduit pulls it (between the turbine's ticks) and carries
    // it into a Pressurized Cylinder. With nothing on its Exhaust port it vents.
    static void exhaustThroughPressurizedConduit(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        BlockPos conduit = new BlockPos(7, 2, 1);
        BlockPos cylinderPos = new BlockPos(8, 2, 1);
        build(helper, min);
        helper.setBlock(conduit, ModBlocks.conduit(net.zagdrath.arcforge.conduit.ConduitType.GAS, net.zagdrath.arcforge.conduit.ConduitTier.TEMPERED).get());
        helper.setBlock(cylinderPos, ModBlocks.pressurizedCylinder(net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED).get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not form");
                    net.zagdrath.arcforge.block.conduit.ConduitBlock.refreshConnections(helper.getLevel(), helper.absolutePos(conduit));
                    fill(turbine, ModFluids.NAPHTHA.get(), 20_000);
                })
                .thenIdle(120)
                .thenExecute(() -> {
                    var cylinder = helper.getBlockEntity(cylinderPos, net.zagdrath.arcforge.blockentity.storage.PressurizedCylinderBlockEntity.class);
                    helper.assertTrue(turbine(helper, min).getExhaustHu() > 0, "The turbine isn't making exhaust");
                    helper.assertTrue(cylinder.getGas().is(ModFluids.HOT_EXHAUST_GAS.get()) && cylinder.getGas().getAmount() > 0,
                            "No exhaust gas reached the cylinder through the conduit");
                    helper.setBlock(conduit, Blocks.AIR);
                })
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(turbine(helper, min).isVenting(), "With nothing taking it, the exhaust doesn't vent"))
                .thenSucceed();
    }

    // A block in front of the intake shuts it (within the 20-tick check): no fuel burns and the status says so.
    // A turbine built with its west end already blocked takes its intake at the east end instead. The intake's
    // middle casing never holds a port.
    static void blockedIntake(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        BlockPos otherMin = new BlockPos(0, 1, 5);
        build(helper, min);
        helper.setBlock(new BlockPos(-1, 2, 6), Blocks.STONE);
        build(helper, otherMin);
        int[] fuel = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster() && turbine(helper, otherMin).isMaster(), "A turbine did not form");
                    helper.assertTrue(end(helper, new BlockPos(6, 2, 6)) == GasTurbineArrayCasingBlock.End.INTAKE,
                            "The turbine with a blocked west end took its intake at " + turbine(helper, otherMin).getIntakeEnd());
                    helper.assertFalse(MultiblockPorts.canHold(helper.getLevel(), turbine, helper.absolutePos(new BlockPos(0, 2, 1))),
                            "The intake can hold a port");
                    fill(turbine, ModFluids.NAPHTHA.get(), 20_000);
                })
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getFePerTick() > 0, "Not generating yet"))
                .thenExecute(() -> helper.setBlock(new BlockPos(-1, 2, 1), Blocks.STONE))
                .thenIdle(25)
                .thenExecute(() -> fuel[0] = turbine(helper, min).getFuel().getAmount())
                .thenIdle(10)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.getStatus() == MachineStatus.INTAKE_SHUT, "Status is " + turbine.getStatus());
                    helper.assertTrue(turbine.getFuel().getAmount() == fuel[0], "It burned fuel with the intake shut");
                    helper.assertTrue(turbine.getFePerTick() == 0, "It makes " + turbine.getFePerTick() + " FE/t with the intake shut");
                })
                .thenSucceed();
    }

    // Ignition takes 20 ticks without burning fuel or making FE; then the rotor spools to 95% of full speed in
    // about 30 ticks, and with the fuel gone it coasts down to under 10% in about 75.
    static void spool(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        build(helper, min);
        int[] fuelAtIgnition = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> fill(turbine(helper, min), ModFluids.NAPHTHA.get(), 20_000))
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getPhase() == GasTurbineArrayBlockEntity.Phase.IGNITING, "Not igniting"))
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    fuelAtIgnition[0] = turbine.getFuel().getAmount();
                    helper.assertTrue(turbine.getStatus() == MachineStatus.IGNITING, "Status is " + turbine.getStatus() + " while igniting");
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.getPhase() == GasTurbineArrayBlockEntity.Phase.IGNITING, "Ignition ended early");
                    helper.assertTrue(turbine.getFuel().getAmount() == fuelAtIgnition[0] && turbine.getFePerTick() == 0,
                            "Burned fuel or made FE while igniting");
                })
                .thenWaitUntil(() -> helper.assertTrue(turbine(helper, min).getPhase() == GasTurbineArrayBlockEntity.Phase.RUNNING, "Not running"))
                .thenIdle(32)
                .thenExecute(() -> {
                    // Full throttle from standstill: the rotor winds up at most full speed / spoolTime a tick.
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    double share = turbine.getRpm() / GasTurbineArrayBlockEntity.maxRpm();
                    double most = 34.0 / ArcforgeConfig.GAS_TURBINE_SPOOL_TIME.getAsInt();
                    helper.assertTrue(share > 0.05 && share <= most, "The rotor is at " + Math.round(share * 100) + "% after 32 ticks");
                    helper.assertTrue(turbine.getStatus() == MachineStatus.SPOOLING, "Winding up, it's " + turbine.getStatus());
                })
                .thenIdle(ArcforgeConfig.GAS_TURBINE_SPOOL_TIME.getAsInt() + 40)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    double share = turbine.getRpm() / GasTurbineArrayBlockEntity.maxRpm();
                    helper.assertTrue(share >= 0.95, "The rotor is at " + Math.round(share * 100) + "% after spooling");
                    turbine.getFuel().set(0, FluidResource.EMPTY, 0);
                })
                .thenIdle(80)
                .thenExecute(() -> {
                    double share = turbine(helper, min).getRpm() / GasTurbineArrayBlockEntity.maxRpm();
                    helper.assertTrue(share < 0.10, "The rotor is still at " + Math.round(share * 100) + "% after 80 ticks of coasting");
                })
                .thenSucceed();
    }

    // Its model fits every size it forms at: the parts follow one another along the shaft inside its length, the
    // generator stands under the filter house, the combustor cans and every casing stay inside the box, and the walkway
    // is wide enough to walk between the machine and the handrail.
    static void modelLayout(GameTestHelper helper) {
        for (int w = GasTurbineArrayCasingBlock.MIN_SIDE; w <= GasTurbineArrayCasingBlock.MAX_SIDE; w++) {
            for (int h = GasTurbineArrayCasingBlock.MIN_SIDE; h <= GasTurbineArrayCasingBlock.MAX_SIDE; h++) {
                for (int l = GasTurbineArrayCasingBlock.MIN_LENGTH; l <= GasTurbineArrayCasingBlock.MAX_LENGTH; l++) {
                    GasTurbineLayout layout = GasTurbineLayout.of(w, h, l, true, true);
                    String size = w + "x" + h + "x" + l;
                    GasTurbineLayout.Span[] order = { layout.exciter(), layout.generator(), layout.loadGap(), layout.plenum(), layout.compressor(),
                            layout.combustor(), layout.turbine(), layout.diffuser(), layout.collector() };
                    float last = 0.0F;
                    for (GasTurbineLayout.Span span : order) {
                        helper.assertTrue(span.u0() >= last - 0.01F && span.length() > 1.0F, size + ": a part overlaps or vanishes at " + span);
                        last = span.u1();
                    }
                    helper.assertTrue(Math.abs(last - layout.lengthPx()) < 0.01F, size + ": the parts end at " + last);
                    helper.assertTrue(layout.filterHouse().u0() > layout.generator().u0(), size + ": the filter house reaches past the generator");
                    helper.assertTrue(layout.shaftY() + layout.radius() < layout.ductBottom(), size + ": the generator meets the filter house");
                    helper.assertTrue(layout.canCircle() + layout.canRadius() <= layout.maxRadius() + 0.01F
                            && layout.turbineOut() <= layout.maxRadius() + 0.01F, size + ": a casing leaves the box");
                    helper.assertTrue(layout.shaftX() + layout.maxRadius() <= layout.walkwayX(), size + ": the machine stands on the walkway");
                    helper.assertTrue(GasTurbineLayout.WALKWAY - 1.75F >= 9.6F, "The walkway is too narrow to walk");
                }
            }
        }
        helper.succeed();
    }

    // Formed, a walkway casing collides as the model in it (the grating, and the handrail at its outer edge), not as a
    // whole block, so a player can walk along it.
    static void walkwayCollision(GameTestHelper helper) {
        BlockPos min = new BlockPos(0, 1, 0);
        build(helper, min);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, min);
                    var shell = turbine.getShell();
                    helper.assertTrue(turbine.isMaster() && shell != null, "The turbine did not form");
                    GasTurbineLayout layout = GasTurbineLayout.of(shell, turbine.getIntakeEnd(), turbine.getFacing());
                    BlockPos walk = null;
                    for (BlockPos pos : shell.positions()) {
                        if (shell.offset(pos, Direction.Axis.Y) == 0 && layout.partAt(shell, pos) == GasTurbineLayout.Part.WALKWAY
                                && layout.spotAt(shell, pos) == GasTurbineLayout.Spot.NONE) {
                            walk = pos.immutable();
                            break;
                        }
                    }
                    helper.assertTrue(walk != null, "No walkway block");
                    var shape = helper.getLevel().getBlockState(walk).getCollisionShape(helper.getLevel(), walk);
                    double volume = shape.toAabbs().stream().mapToDouble(box -> box.getXsize() * box.getYsize() * box.getZsize()).sum();
                    helper.assertTrue(volume < 0.6, "The walkway block collides as " + volume + " of a block");
                })
                .thenSucceed();
    }
}
