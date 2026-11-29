/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.zagdrath.arcforge.block.multiblock.GasTurbineArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.item.tool.WrenchMode;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortStore;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.steam.GasTurbineLayout;

// Which way the Gas Turbine Array and the Heat Recovery Steam Generator face: an HRSG decides the turbine's exhaust end
// (and the HRSG, built first, turns to meet it), a re-formed turbine keeps its intake, the Wrench in Rotate mode swaps the
// ends (sneaking: moves the front) and the ports go with them, and a port left on the intake's middle is cleared.
// Turbines here are 3x3x7 along X from (0, 1, 0): the end middles are (0, 2, 1) (west) and (6, 2, 1) (east).
public final class TurbineDirectionGameTests {
    private TurbineDirectionGameTests() {}

    private static final BlockPos MIN = new BlockPos(0, 1, 0);
    private static final BlockPos WEST_MIDDLE = new BlockPos(0, 2, 1), EAST_MIDDLE = new BlockPos(6, 2, 1);
    // A casing that holds no port, broken and put back to re-form the turbine.
    private static final BlockPos TOP = new BlockPos(2, 3, 1);

    private static void build(GameTestHelper helper, BlockPos min) {
        SteamGameTests.buildShell(helper, min, Direction.Axis.X, 7, ModBlocks.GAS_TURBINE_ARRAY_CASING.get());
    }

    private static GasTurbineArrayBlockEntity turbine(GameTestHelper helper, BlockPos min) {
        return helper.getBlockEntity(min, GasTurbineArrayBlockEntity.class);
    }

    private static GasTurbineArrayCasingBlock.End end(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(GasTurbineArrayCasingBlock.END);
    }

    private static SideMode port(GameTestHelper helper, BlockPos pos, Direction face) {
        return MultiblockPorts.get(helper.getLevel(), helper.absolutePos(pos), face);
    }

    private static void setPort(GameTestHelper helper, GasTurbineArrayBlockEntity turbine, BlockPos pos, Direction face, SideMode mode) {
        MultiblockPorts.set(helper.getLevel(), turbine, helper.absolutePos(pos), mode, face);
    }

    private static Player player(GameTestHelper helper, boolean sneaking) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(sneaking);
        return player;
    }

    private static Direction front(GasTurbineArrayBlockEntity turbine) {
        return GasTurbineLayout.of(turbine.getShell(), turbine.getIntakeEnd(), turbine.getFacing()).frontFace(turbine.getShell());
    }

    // A 5x5x9 HRSG is built first (with nothing at its ends, it takes its hot end at the negative end), then a turbine
    // against its positive end, with the turbine's far end blocked too, so neither end has air: the air rule can't choose
    // and the old fallback put the intake against the HRSG. Now the exhaust meets the HRSG, and the HRSG turns its hot end
    // round to the turbine, its Exhaust and Gas Output ports going with it.
    static void intakeFromHrsg(GameTestHelper helper) {
        BlockPos hrsgMin = new BlockPos(1, 1, 1);
        BlockPos turbineMin = new BlockPos(10, 2, 2);
        CombinedCycleGameTests.buildHrsg(helper, hrsgMin, false);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = CombinedCycleGameTests.hrsg(helper, hrsgMin);
                    helper.assertTrue(hrsg.isMaster(), "The HRSG did not form");
                    helper.assertTrue(hrsg.getHotEnd() == Direction.AxisDirection.NEGATIVE, "The lone HRSG's hot end is " + hrsg.getHotEnd());
                    helper.assertTrue(port(helper, new BlockPos(1, 3, 3), Direction.WEST) == SideMode.EXHAUST, "No Exhaust port on the lone HRSG's west end");
                    helper.setBlock(new BlockPos(17, 3, 3), Blocks.STONE);
                    build(helper, turbineMin);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, turbineMin);
                    HeatRecoverySteamGeneratorBlockEntity hrsg = CombinedCycleGameTests.hrsg(helper, hrsgMin);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not form");
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.POSITIVE, "The intake is at the HRSG's end");
                    helper.assertTrue(end(helper, new BlockPos(10, 3, 3)) == GasTurbineArrayCasingBlock.End.EXHAUST, "The end at the HRSG isn't the exhaust");
                    helper.assertTrue(port(helper, new BlockPos(10, 3, 3), Direction.WEST) == SideMode.EXHAUST, "The turbine's Exhaust port isn't at the HRSG");
                    helper.assertTrue(hrsg.getHotEnd() == Direction.AxisDirection.POSITIVE, "The HRSG kept its hot end away from the turbine");
                    helper.assertTrue(port(helper, new BlockPos(9, 3, 3), Direction.EAST) == SideMode.EXHAUST, "The HRSG's Exhaust port didn't follow its hot end");
                    helper.assertTrue(port(helper, new BlockPos(1, 3, 3), Direction.WEST) == SideMode.NONE, "The HRSG's old hot end still has its Exhaust port");
                    helper.assertTrue(MultiblockPorts.list(helper.getLevel(), hrsg).stream()
                            .anyMatch(p -> p.mode() == SideMode.GAS_OUTPUT && p.face() == Direction.WEST), "The HRSG's Gas Output didn't move to its new cold end");
                })
                .thenSucceed();
    }

    // A turbine whose west end was blocked takes its intake at the east. With the block gone (both ends open), breaking and
    // putting back a casing re-forms it with the intake where it was, not at the negative end.
    static void reformKeepsIntake(GameTestHelper helper) {
        BlockPos blocker = new BlockPos(-1, 2, 1);
        helper.setBlock(blocker, Blocks.STONE);
        build(helper, MIN);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(turbine(helper, MIN).getIntakeEnd() == Direction.AxisDirection.POSITIVE, "The intake isn't at the open east end");
                    helper.setBlock(blocker, Blocks.AIR);
                    helper.setBlock(TOP, Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.setBlock(TOP, ModBlocks.GAS_TURBINE_ARRAY_CASING.get()))
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not re-form");
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.POSITIVE, "Re-formed, the intake moved to " + turbine.getIntakeEnd());
                    helper.assertTrue(end(helper, EAST_MIDDLE) == GasTurbineArrayCasingBlock.End.INTAKE, "The east middle isn't marked the intake");
                })
                .thenSucceed();
    }

    // Rotate with the Wrench on any casing swaps the ends: the exhaust's port (and one the player put on the same end face)
    // moves to the new exhaust end, mirrored, the old end keeps none, and a side port stays. It's the player's choice, so a
    // re-form with the new intake blocked keeps it.
    static void wrenchFlip(GameTestHelper helper) {
        BlockPos corner = new BlockPos(6, 1, 0), side = new BlockPos(3, 1, 0);
        build(helper, MIN);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.NEGATIVE, "Both ends open, the intake isn't the west end");
                    helper.assertTrue(port(helper, EAST_MIDDLE, Direction.EAST) == SideMode.EXHAUST, "No Exhaust port on the east end");
                    setPort(helper, turbine, corner, Direction.EAST, SideMode.INPUT);
                    setPort(helper, turbine, side, Direction.NORTH, SideMode.ENERGY);
                    PortGameTests.wrench(helper, player(helper, false), new BlockPos(3, 3, 1), Direction.UP, WrenchMode.ROTATE);
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.POSITIVE && turbine.isIntakeSet(), "Rotate didn't swap the ends");
                    helper.assertTrue(end(helper, EAST_MIDDLE) == GasTurbineArrayCasingBlock.End.INTAKE
                            && end(helper, WEST_MIDDLE) == GasTurbineArrayCasingBlock.End.EXHAUST, "The end casings weren't re-marked");
                    helper.assertTrue(port(helper, WEST_MIDDLE, Direction.WEST) == SideMode.EXHAUST, "The Exhaust port didn't move to the new exhaust end");
                    helper.assertTrue(port(helper, EAST_MIDDLE, Direction.EAST) == SideMode.NONE, "The intake's middle still has a port");
                    helper.assertTrue(port(helper, new BlockPos(0, 1, 0), Direction.WEST) == SideMode.INPUT
                            && port(helper, corner, Direction.EAST) == SideMode.NONE, "The end face's Input port didn't move with it");
                    helper.assertTrue(port(helper, side, Direction.NORTH) == SideMode.ENERGY, "The side port moved");
                    helper.setBlock(new BlockPos(7, 2, 1), Blocks.STONE);
                    helper.setBlock(TOP, Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.setBlock(TOP, ModBlocks.GAS_TURBINE_ARRAY_CASING.get()))
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not re-form");
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.POSITIVE, "Re-formed, the Wrench's choice was lost");
                    helper.assertTrue(port(helper, WEST_MIDDLE, Direction.WEST) == SideMode.EXHAUST, "Re-formed, the Exhaust port moved");
                })
                .thenSucceed();
    }

    // Sneak-Rotate moves the front (the walkway) to the opposite long side, mirroring the ports across the width; the
    // exhaust's middle stays put, and a re-form keeps the new front.
    static void wrenchFront(GameTestHelper helper) {
        build(helper, MIN);
        Direction[] before = new Direction[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    before[0] = front(turbine);
                    setPort(helper, turbine, new BlockPos(3, 1, 0), Direction.NORTH, SideMode.ENERGY);
                    PortGameTests.wrench(helper, player(helper, true), new BlockPos(3, 3, 1), Direction.UP, WrenchMode.ROTATE);
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(front(turbine) == before[0].getOpposite(), "The front is " + front(turbine) + ", was " + before[0]);
                    helper.assertTrue(turbine.getIntakeEnd() == Direction.AxisDirection.NEGATIVE, "Moving the front swapped the ends");
                    helper.assertTrue(port(helper, new BlockPos(3, 1, 2), Direction.SOUTH) == SideMode.ENERGY
                            && port(helper, new BlockPos(3, 1, 0), Direction.NORTH) == SideMode.NONE, "The side port wasn't mirrored across the width");
                    helper.assertTrue(port(helper, EAST_MIDDLE, Direction.EAST) == SideMode.EXHAUST, "The exhaust's middle port moved");
                    helper.setBlock(TOP, Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.setBlock(TOP, ModBlocks.GAS_TURBINE_ARRAY_CASING.get()))
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.isMaster(), "The turbine did not re-form");
                    helper.assertTrue(front(turbine) == before[0].getOpposite(), "Re-formed, the front went back");
                })
                .thenSucceed();
    }

    // Rotate on the HRSG swaps its hot end: its Exhaust port goes to the new hot end's face and its Gas Output to the new
    // cold end's, its side ports stay, and a re-form keeps it.
    static void hrsgWrenchFlip(GameTestHelper helper) {
        BlockPos hrsgMin = new BlockPos(1, 1, 1);
        CombinedCycleGameTests.buildHrsg(helper, hrsgMin, false);
        long[] sides = new long[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = CombinedCycleGameTests.hrsg(helper, hrsgMin);
                    helper.assertTrue(hrsg.isMaster() && hrsg.getHotEnd() == Direction.AxisDirection.NEGATIVE, "The HRSG did not form hot end west");
                    sides[0] = sideHash(helper, hrsg);
                    PortGameTests.wrench(helper, player(helper, false), new BlockPos(5, 5, 3), Direction.UP, WrenchMode.ROTATE);
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = CombinedCycleGameTests.hrsg(helper, hrsgMin);
                    helper.assertTrue(hrsg.getHotEnd() == Direction.AxisDirection.POSITIVE && hrsg.isHotSet(), "Rotate didn't swap the HRSG's ends");
                    helper.assertTrue(port(helper, new BlockPos(9, 3, 3), Direction.EAST) == SideMode.EXHAUST
                            && port(helper, new BlockPos(1, 3, 3), Direction.WEST) == SideMode.NONE, "The Exhaust port didn't follow the hot end");
                    helper.assertTrue(MultiblockPorts.list(helper.getLevel(), hrsg).stream()
                            .anyMatch(p -> p.mode() == SideMode.GAS_OUTPUT && p.face() == Direction.WEST), "The Gas Output didn't move to the new cold end");
                    helper.assertTrue(sideHash(helper, hrsg) == sides[0], "A side port moved");
                    helper.setBlock(new BlockPos(5, 5, 2), Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.setBlock(new BlockPos(5, 5, 2), ModBlocks.HRSG_CASING.get()))
                .thenIdle(3)
                .thenExecute(() -> {
                    HeatRecoverySteamGeneratorBlockEntity hrsg = CombinedCycleGameTests.hrsg(helper, hrsgMin);
                    helper.assertTrue(hrsg.isMaster() && hrsg.getHotEnd() == Direction.AxisDirection.POSITIVE, "Re-formed, the hot end went back");
                })
                .thenSucceed();
    }

    // The ports on the HRSG's long sides (and top and bottom), as one number.
    private static long sideHash(GameTestHelper helper, HeatRecoverySteamGeneratorBlockEntity hrsg) {
        long hash = 0;
        for (MultiblockPorts.Port p : MultiblockPorts.list(helper.getLevel(), hrsg)) {
            if (p.face().getAxis() != Direction.Axis.X) {
                hash = hash * 31 + p.pos().asLong() * 7 + p.face().ordinal() * 131 + p.mode().ordinal();
            }
        }
        return hash;
    }

    // An Exhaust port written straight onto the intake's middle (as turbines re-formed the other way round before ports
    // followed the ends left it): the Wrench in Port mode says so, and sneaking clears it. Written there again, with the
    // exhaust end's own port gone, and with a port on a face inside the structure: re-formed, the stuck port moves to the
    // exhaust end's middle (where it belongs) and the inside one is cleared.
    static void stuckPortCleared(GameTestHelper helper) {
        build(helper, MIN);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(end(helper, WEST_MIDDLE) == GasTurbineArrayCasingBlock.End.INTAKE, "The west middle isn't the intake");
                    writeStuck(helper, WEST_MIDDLE, Direction.WEST, SideMode.EXHAUST);
                    PortGameTests.wrench(helper, player(helper, false), WEST_MIDDLE, Direction.WEST, WrenchMode.PORT);
                    helper.assertTrue(port(helper, WEST_MIDDLE, Direction.WEST) == SideMode.EXHAUST, "Looking at the stuck port changed it");
                    PortGameTests.wrench(helper, player(helper, true), WEST_MIDDLE, Direction.WEST, WrenchMode.PORT);
                    helper.assertTrue(port(helper, WEST_MIDDLE, Direction.WEST) == SideMode.NONE, "Sneaking with the Wrench didn't clear the stuck port");
                    setPort(helper, turbine, EAST_MIDDLE, Direction.EAST, SideMode.NONE);
                    writeStuck(helper, WEST_MIDDLE, Direction.WEST, SideMode.EXHAUST);
                    writeStuck(helper, WEST_MIDDLE, Direction.EAST, SideMode.ENERGY);
                    helper.setBlock(TOP, Blocks.AIR);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.setBlock(TOP, ModBlocks.GAS_TURBINE_ARRAY_CASING.get()))
                .thenIdle(3)
                .thenExecute(() -> {
                    GasTurbineArrayBlockEntity turbine = turbine(helper, MIN);
                    helper.assertTrue(turbine.isMaster() && turbine.getIntakeEnd() == Direction.AxisDirection.NEGATIVE, "The turbine didn't re-form the same way");
                    for (Direction face : Direction.values()) {
                        helper.assertTrue(port(helper, WEST_MIDDLE, face) == SideMode.NONE, "A port is still stored on the intake's middle, " + face);
                    }
                    helper.assertTrue(port(helper, EAST_MIDDLE, Direction.EAST) == SideMode.EXHAUST, "The stuck Exhaust port didn't move to the exhaust end");
                    helper.assertTrue(MultiblockPorts.list(helper.getLevel(), turbine).stream().anyMatch(p -> p.mode() == SideMode.EXHAUST),
                            "The turbine has no working Exhaust port");
                })
                .thenSucceed();
    }

    // Writes a port straight into the port store, past the checks MultiblockPorts.set makes.
    private static void writeStuck(GameTestHelper helper, BlockPos pos, Direction face, SideMode mode) {
        BlockPos absolute = helper.absolutePos(pos);
        PortStore.set(helper.getLevel(), absolute, MultiblockPorts.faces(helper.getLevel(), absolute).with(face, mode));
    }
}
