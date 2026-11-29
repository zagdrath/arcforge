/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.block.multiblock.CubeCasingBlock;
import net.zagdrath.arcforge.blockentity.machine.ElectrolyzerBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.heat.EnergyBalance;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.recipe.ElectrolyzingRecipe;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayLayout;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayMesh;
import net.zagdrath.arcforge.steam.ModelMesh;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Electrolyzing Array: it forms with one port in every bay and takes ports nowhere else, splits water into Hydrogen
// and Oxygen at the rate its lanes' FE draw buys, splits Brine three ways, never charges less per batch than the
// Electrolyzer (or the floor) even with 8 Energy upgrades, stops on a full gas tank unless that gas vents, and its model
// stays inside its 48 px cube.
public final class ElectrolyzingArrayGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 2, 1);

    private ElectrolyzingArrayGameTests() {}

    private static void build(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(2, 3, 2))) {
            helper.setBlock(pos.immutable(), ModBlocks.ELECTROLYZING_ARRAY_CASING.get());
        }
    }

    private static ElectrolyzingArrayBlockEntity array(GameTestHelper helper) {
        return helper.getBlockEntity(CENTER, ElectrolyzingArrayBlockEntity.class);
    }

    private static void fill(ElectrolyzingArrayBlockEntity array, Fluid fluid, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            array.getInput().insert(0, FluidResource.of(fluid), amount, tx);
            tx.commit();
        }
    }

    private static ElectrolyzingRecipe recipe(GameTestHelper helper, Fluid fluid) {
        var holder = MachineRecipes.electrolyzing(helper.getLevel(), FluidResource.of(fluid)).orElse(null);
        helper.assertTrue(holder != null, "No electrolyzing recipe for " + fluid);
        return holder.value();
    }

    // Ticks a lane takes over one batch: its cost at the lane's FE/t, the last tick taking only what's left.
    private static int ticksPerBatch(ElectrolyzingArrayBlockEntity array, ElectrolyzingRecipe recipe) {
        return (int) Math.ceil((double) array.costFor(recipe) / array.energyPerTickPerLane());
    }

    // 27 casings form; a new array gets one port in every bay, in its mode; a bay takes no other mode, and nowhere else
    // takes a port.
    static void forms(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(helper.getBlockState(CENTER).getValue(CubeCasingBlock.PART) == CubeCasingBlock.Part.CENTER, "Array did not form");
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    ModelFrame frame = array.frame();
                    BlockPos min = array.getMinCorner();
                    int bays = 0;
                    for (ElectrolyzingArrayLayout.Spot spot : ElectrolyzingArrayLayout.Spot.values()) {
                        if (spot.mode == null) {
                            continue;
                        }
                        bays++;
                        BlockPos pos = ElectrolyzingArrayBlockEntity.spotPos(frame, min, spot);
                        Direction face = ElectrolyzingArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu);
                        SideMode mode = MultiblockPorts.get(helper.getLevel(), pos, face);
                        helper.assertTrue(mode == SideMode.valueOf(spot.mode), spot.name + " bay's port is " + mode + " at " + pos + " " + face);
                        helper.assertTrue(!array.isPart(pos.relative(face)), spot.name + " bay faces into the array");
                        // Another mode in this bay is refused.
                        SideMode other = mode == SideMode.ENERGY ? SideMode.INPUT : SideMode.ENERGY;
                        MultiblockPorts.set(helper.getLevel(), array, pos, other, face);
                        helper.assertTrue(MultiblockPorts.get(helper.getLevel(), pos, face) == mode, spot.name + " bay took a " + other + " port");
                    }
                    helper.assertTrue(MultiblockPorts.list(helper.getLevel(), array).size() == bays,
                            "It has " + MultiblockPorts.list(helper.getLevel(), array).size() + " ports for " + bays + " bays");
                    // The top's middle is no bay: a port there is refused.
                    BlockPos top = CENTER.above();
                    MultiblockPorts.set(helper.getLevel(), array, helper.absolutePos(top), SideMode.INPUT, Direction.UP);
                    helper.assertTrue(MultiblockPorts.get(helper.getLevel(), helper.absolutePos(top), Direction.UP) == SideMode.NONE,
                            "A port went on a face with no bay");
                })
                .thenSucceed();
    }

    // Water splits 1:2:1 into Hydrogen and Oxygen, each of three lanes paying a batch's cost at energyPerTickPerLane: in T
    // ticks about 3 x T / ticksPerBatch batches. At the default floor that's about 15.7 mB/t of Hydrogen.
    static void waterRate(GameTestHelper helper) {
        build(helper);
        int ticks = 400;
        int[] start = new int[1];
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    fill(array, Fluids.WATER, 32_000);
                    array.getEnergy().set(array.getEnergy().getCapacityAsInt());
                    start[0] = (int) helper.getLevel().getGameTime();
                })
                .thenExecuteFor(ticks, () -> array(helper).getEnergy().set(array(helper).getEnergy().getCapacityAsInt()))
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    ElectrolyzingRecipe recipe = recipe(helper, Fluids.WATER);
                    int perBatch = ticksPerBatch(array, recipe);
                    int elapsed = (int) helper.getLevel().getGameTime() - start[0];
                    int batches = 3 * (elapsed / perBatch);
                    int hydrogen = array.getPrimary().getAmount(), oxygen = array.getSecondary().getAmount();
                    int each = recipe.primary().amount();
                    helper.assertTrue(array.getPrimary().getResource(0).is(ModFluids.HYDROGEN.get()) && array.getSecondary().getResource(0).is(ModFluids.OXYGEN.get()),
                            "It made " + array.getPrimary().getResource(0) + " and " + array.getSecondary().getResource(0));
                    helper.assertTrue(Math.abs(hydrogen - batches * each) <= 3 * each,
                            "In " + elapsed + " ticks it made " + hydrogen + " mB of Hydrogen, not about " + batches * each);
                    helper.assertTrue(hydrogen == 2 * oxygen, hydrogen + " mB of Hydrogen for " + oxygen + " mB of Oxygen");
                    // The default config's figure, at the floor: about 15.7 mB/t of Hydrogen, 7.8 of Oxygen, from three lanes.
                    double rate = 3.0 * array.energyPerTickPerLane() * each / array.costFor(recipe);
                    helper.assertTrue(array.costFor(recipe) >= EnergyBalance.minEnergyFor(recipe), "A batch costs less than the floor");
                    helper.assertTrue(rate > 10.0 && rate < 20.0, "Its ideal rate is " + rate + " mB/t of Hydrogen");
                })
                .thenSucceed();
    }

    // Brine splits three ways: Hydrogen, Chlorine (the secondary gas) and Lye (the liquid).
    static void brine(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    fill(array, ModFluids.BRINE.get(), 4_000);
                })
                .thenExecuteFor(200, () -> array(helper).getEnergy().set(array(helper).getEnergy().getCapacityAsInt()))
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.getPrimary().getResource(0).is(ModFluids.HYDROGEN.get()) && array.getPrimary().getAmount() > 0, "No Hydrogen");
                    helper.assertTrue(array.getSecondary().getResource(0).is(ModFluids.CHLORINE.get()) && array.getSecondary().getAmount() > 0, "No Chlorine");
                    helper.assertTrue(array.getLiquid().getResource(0).is(ModFluids.LYE.get()) && array.getLiquid().getAmount() > 0, "No Lye");
                    ElectrolyzingRecipe recipe = recipe(helper, ModFluids.BRINE.get());
                    int batches = array.getLiquid().getAmount() / recipe.tertiary().orElseThrow().amount();
                    helper.assertTrue(4_000 - array.getInput().getAmount() == batches * recipe.input().amount(),
                            "It used " + (4_000 - array.getInput().getAmount()) + " mB of Brine for " + batches + " batches");
                })
                .thenSucceed();
    }

    // With 8 Energy upgrades a batch still costs at least what the Electrolyzer charges with the same upgrades, and never
    // under the floor; and the FE it draws for a batch is that cost.
    static void costNeverBelowElectrolyzer(GameTestHelper helper) {
        build(helper);
        BlockPos single = new BlockPos(5, 1, 1);
        helper.setBlock(single, ModBlocks.ELECTROLYZER.get());
        long[] added = new long[1];
        int[] before = new int[1];
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    ElectrolyzerBlockEntity electrolyzer = helper.getBlockEntity(single, ElectrolyzerBlockEntity.class);
                    CrushingGameTests.install(array.getItems(), ModItems.ENERGY_UPGRADE.get(), UpgradeType.MAX_PER_MACHINE);
                    CrushingGameTests.install(electrolyzer.getItems(), ModItems.ENERGY_UPGRADE.get(), UpgradeType.MAX_PER_MACHINE);
                    for (Fluid fluid : new Fluid[] { Fluids.WATER, ModFluids.BRINE.get() }) {
                        ElectrolyzingRecipe recipe = recipe(helper, fluid);
                        int cost = array.costFor(recipe);
                        helper.assertTrue(cost >= electrolyzer.costFor(recipe), fluid + ": the array charges " + cost + ", the Electrolyzer "
                                + electrolyzer.costFor(recipe));
                        helper.assertTrue(cost >= EnergyBalance.minEnergyFor(recipe), fluid + ": " + cost + " FE is under the floor");
                    }
                    // One lane's worth of water: exactly one batch.
                    fill(array, Fluids.WATER, recipe(helper, Fluids.WATER).input().amount());
                    array.getEnergy().set(array.getEnergy().getCapacityAsInt());
                    before[0] = array.getEnergy().getAmountAsInt();
                })
                .thenExecuteFor(120, () -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    added[0] += array.getEnergy().getCapacityAsInt() - array.getEnergy().getAmountAsInt();
                    array.getEnergy().set(array.getEnergy().getCapacityAsInt());
                })
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    ElectrolyzingRecipe recipe = recipe(helper, Fluids.WATER);
                    helper.assertTrue(array.getPrimary().getAmount() == recipe.primary().amount(), "It made " + array.getPrimary().getAmount()
                            + " mB of Hydrogen from one batch's water");
                    helper.assertTrue(Math.abs(added[0] - array.costFor(recipe)) <= 1, "One batch drew " + added[0] + " FE, not " + array.costFor(recipe));
                })
                .thenSucceed();
    }

    // With its Hydrogen tank full it stops (and keeps its input); with the hydrogen vent on it splits again, the overflow
    // released.
    static void fullTankStopsVentRuns(GameTestHelper helper) {
        build(helper);
        int[] water = new int[1];
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    try (Transaction tx = Transaction.openRoot()) {
                        array.getPrimary().insert(0, FluidResource.of(ModFluids.HYDROGEN.get()), array.getPrimary().getCapacity(), tx);
                        tx.commit();
                    }
                    fill(array, Fluids.WATER, 8_000);
                })
                .thenExecuteFor(20, () -> array(helper).getEnergy().set(array(helper).getEnergy().getCapacityAsInt()))
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.getStatus() == MachineStatus.OUTPUT_FULL, "With a full Hydrogen tank it's " + array.getStatus());
                    helper.assertTrue(array.getInput().getAmount() == 8_000 && array.workingLanes() == 0, "It split with a full Hydrogen tank");
                    array.setVenting(true, true);
                    water[0] = array.getInput().getAmount();
                })
                .thenExecuteFor(120, () -> array(helper).getEnergy().set(array(helper).getEnergy().getCapacityAsInt()))
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.getInput().getAmount() < water[0], "Venting, it still didn't split");
                    helper.assertTrue(array.getPrimary().getAmount() == array.getPrimary().getCapacity(), "The Hydrogen tank overfilled or drained");
                    helper.assertTrue(array.getSecondary().getAmount() > 0, "No Oxygen while venting Hydrogen");
                })
                .thenSucceed();
    }

    // Built every way round, with a port in every bay and with none (blind flanges), every vertex of the model (the still
    // parts, the screen, the marker band, the bubbles) and every electrolyte box is inside its 3x3x3 cube.
    // Two Arcforged Energy Conduits from a Creative Energy Cell into the given port face (out from port along face): the
    // conduit next to the port pushes into it, the one next to the cell pulls from it.
    static void feedThroughConduits(GameTestHelper helper, BlockPos port, Direction face) {
        var level = helper.getLevel();
        BlockPos c1 = port.relative(face), c2 = c1.relative(face), cell = c2.relative(face);
        var conduit = ModBlocks.conduit(net.zagdrath.arcforge.conduit.ConduitType.ENERGY, net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED).get()
                .defaultBlockState();
        level.setBlockAndUpdate(c1, conduit);
        level.setBlockAndUpdate(c2, conduit);
        level.setBlockAndUpdate(cell, ModBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
        for (BlockPos c : List.of(c1, c2)) {
            net.zagdrath.arcforge.block.conduit.ConduitBlock.refreshConnections(level, c);
        }
        ((net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity) level.getBlockEntity(c1)).setSetting(face.getOpposite(),
                net.zagdrath.arcforge.conduit.SideSetting.INPUT);
        ((net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity) level.getBlockEntity(c2)).setSetting(face,
                net.zagdrath.arcforge.conduit.SideSetting.OUTPUT);
        for (BlockPos c : List.of(c1, c2)) {
            net.zagdrath.arcforge.block.conduit.ConduitBlock.refreshConnections(level, c);
            net.zagdrath.arcforge.conduit.network.ConduitNetworkManager.get(level).markDirty(c);
        }
    }

    // With 8 Speed upgrades the three lanes draw 393,216 FE/t, far over the default maxEnergyInput (32,768): fed through
    // Arcforged Energy Conduits (262,144 FE/t), its Energy bay still takes all the conduit gives, so it splits water at the
    // conduit's rate (about 167 mB/t of Hydrogen), not the old cap's 21, and doesn't sit on "No power".
    static void speedUpgradesOnConduit(GameTestHelper helper) {
        build(helper);
        int[] noPower = { 0 };
        int[] start = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.isFormed(), "The array didn't form");
                    ModelFrame frame = array.frame();
                    ElectrolyzingArrayLayout.Spot spot = ElectrolyzingArrayLayout.Spot.TERMINALS;
                    BlockPos port = ElectrolyzingArrayBlockEntity.spotPos(frame, array.getMinCorner(), spot);
                    feedThroughConduits(helper, port, ElectrolyzingArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu));
                    CrushingGameTests.install(array.getItems(), ModItems.SPEED_UPGRADE.get(), 8);
                })
                .thenWaitUntil(() -> helper.assertTrue(array(helper).getEnergy().getAmountAsInt() >= 2 * 3 * array(helper).energyPerTickPerLane() - 262_144,
                        "The buffer didn't fill: " + array(helper).getEnergy().getAmountAsInt()))
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.getEnergy().getCapacityAsInt() >= 2 * 3 * array.energyPerTickPerLane(),
                            "The buffer is only " + array.getEnergy().getCapacityAsInt() + " FE");
                    fill(array, Fluids.WATER, 32_000);
                    start[0] = array.getPrimary().getAmount();
                })
                .thenExecuteFor(100, () -> {
                    if (array(helper).getStatus() == MachineStatus.NO_POWER) {
                        noPower[0]++;
                    }
                })
                .thenExecute(() -> {
                    ElectrolyzingArrayBlockEntity array = array(helper);
                    int made = array.getPrimary().getAmount() - start[0];
                    helper.assertTrue(made >= 100 * 100, "In 100 ticks it made " + made + " mB of Hydrogen, not at least 10,000 (100 mB/t)");
                    helper.assertTrue(noPower[0] <= 5, "It showed No power for " + noPower[0] + " of 100 ticks on a full conduit");
                })
                .thenSucceed();
    }

    static void modelInBox(GameTestHelper helper) {
        List<ModelMesh.Port> ports = new ArrayList<>();
        for (ElectrolyzingArrayLayout.Spot spot : ElectrolyzingArrayLayout.Spot.values()) {
            if (spot != ElectrolyzingArrayLayout.Spot.NONE) {
                ports.add(new ModelMesh.Port(spot.u, spot.y, spot.x, spot.nx, spot.ny, spot.nu));
            }
        }
        for (Direction front : Direction.Plane.HORIZONTAL) {
            ModelFrame frame = ModelFrame.toward(front, 3, 3, 3);
            ElectrolyzingArrayMesh mesh = new ElectrolyzingArrayMesh(frame.alongX(), frame.flip());
            List<float[]> lists = new ArrayList<>(List.of(mesh.buildStatic(ports)));
            lists.addAll(List.of(mesh.buildStatic(List.of())));
            lists.add(mesh.buildGlow());
            lists.add(mesh.buildMarker());
            for (int i = 0; i < ElectrolyzingArrayMesh.BUBBLE_FRAMES; i++) {
                lists.add(mesh.buildBubbles(i, 1.0F, 1.0F, 1.0F));
            }
            for (float[] data : lists) {
                for (int i = 0; i + 7 < data.length; i += 8) {
                    for (int k = 0; k < 3; k++) {
                        float v = data[i + k];
                        helper.assertTrue(v >= -1.0E-4F && v <= 3.0001F, "Facing " + front + ": a vertex at " + v + " is outside the cube");
                    }
                }
            }
            for (float[] box : mesh.liquidBoxes(1.0F, 1.0F, 1.0F)) {
                for (float v : box) {
                    helper.assertTrue(v >= -1.0E-4F && v <= 3.0001F, "Facing " + front + ": the electrolyte reaches " + v);
                }
            }
            helper.assertTrue(lists.get(0).length > 0, "Facing " + front + ": the model is empty");
        }
        helper.assertTrue(ArcforgeConfig.ELECTROLYZING_ARRAY_ENERGY_PER_TICK_PER_LANE.getAsInt() > 0, "No FE per lane");
        helper.succeed();
    }
}
