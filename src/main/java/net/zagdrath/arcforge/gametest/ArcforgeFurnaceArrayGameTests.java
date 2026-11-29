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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.block.multiblock.CubeCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayLayout;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayMesh;
import net.zagdrath.arcforge.steam.ModelMesh;

// The Arcforge Furnace Array: it forms with its ports on the model's spots, makes steel on FE alone with only the
// recipe's coke, runs three lanes at once, won't turn a mixed-up lane into steel, routes inputs to lanes a recipe can
// use them in, recycles worn gear by its durability, is sped up by oxygen, and its model stays inside its 48 px cube.
public final class ArcforgeFurnaceArrayGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 2, 1);

    private ArcforgeFurnaceArrayGameTests() {}

    private static void build(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(2, 3, 2))) {
            helper.setBlock(pos.immutable(), ModBlocks.ARCFORGE_FURNACE_ARRAY_CASING.get());
        }
    }

    private static ArcforgeFurnaceArrayBlockEntity array(GameTestHelper helper) {
        return helper.getBlockEntity(CENTER, ArcforgeFurnaceArrayBlockEntity.class);
    }

    private static void charge(EnergyHandler energy, int amount) {
        for (int i = 0; i < 1_000 && amount > 0; i++) {
            try (Transaction tx = Transaction.openRoot()) {
                int inserted = energy.insert(amount, tx);
                tx.commit();
                if (inserted <= 0) {
                    return;
                }
                amount -= inserted;
            }
        }
    }

    private static ItemStack slot(ArcforgeFurnaceArrayBlockEntity array, int lane, int which) {
        return array.getItems().getStack(ArcforgeFurnaceArrayBlockEntity.slot(lane, which));
    }

    private static void put(ArcforgeFurnaceArrayBlockEntity array, int lane, int which, ItemStack stack) {
        array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.slot(lane, which), stack);
    }

    // A smelt's ticks in the array (no upgrades): the recipe's time times timeMultiplier, divided by the oxygen speed-up.
    private static int ticks(int recipeTime, double speed) {
        return Math.max(1, (int) Math.ceil(recipeTime * ArcforgeConfig.FURNACE_ARRAY_TIME_MULTIPLIER.getAsDouble() / speed));
    }

    // 27 casings form; the centre runs it; a new array gets its four ports on the model's spots.
    static void forms(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(helper.getBlockState(CENTER).getValue(CubeCasingBlock.PART) == CubeCasingBlock.Part.CENTER, "Array did not form");
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.isFormed(), "Centre isn't formed");
                    ModelFrame frame = array.frame();
                    BlockPos min = array.getMinCorner();
                    for (ArcforgeFurnaceArrayLayout.Spot spot : ArcforgeFurnaceArrayLayout.Spot.values()) {
                        if (spot.defaultMode == null) {
                            continue;
                        }
                        float[] w = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
                        BlockPos pos = min.offset((int) Math.floor(w[0] / 16.0F), (int) Math.floor(w[1] / 16.0F), (int) Math.floor(w[2] / 16.0F));
                        Direction face = ArcforgeFurnaceArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu);
                        SideMode mode = MultiblockPorts.get(helper.getLevel(), pos, face);
                        helper.assertTrue(mode == SideMode.valueOf(spot.defaultMode), spot.name + " port is " + mode + " at " + pos + " " + face);
                        helper.assertTrue(!array.isPart(pos.relative(face)), spot.name + " port faces into the array");
                    }
                })
                .thenSucceed();
    }

    // The Wrench turns a formed array a quarter round: its front turns, its ports stay on the model's spots, and turning it
    // back puts every port back.
    static void wrenchTurns(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.isFormed(), "Array did not form");
                    var before = new java.util.HashSet<>(MultiblockPorts.list(helper.getLevel(), array));
                    Direction front = array.getStructureFacing();
                    helper.assertTrue(array.flipEnds() != null && array.getStructureFacing() == front.getClockWise(), "It didn't turn clockwise");
                    ModelFrame frame = array.frame();
                    BlockPos min = array.getMinCorner();
                    for (ArcforgeFurnaceArrayLayout.Spot spot : ArcforgeFurnaceArrayLayout.Spot.values()) {
                        if (spot.defaultMode == null) {
                            continue;
                        }
                        float[] w = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
                        BlockPos pos = min.offset((int) Math.floor(w[0] / 16.0F), (int) Math.floor(w[1] / 16.0F), (int) Math.floor(w[2] / 16.0F));
                        Direction face = ArcforgeFurnaceArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu);
                        SideMode mode = MultiblockPorts.get(helper.getLevel(), pos, face);
                        helper.assertTrue(mode == SideMode.valueOf(spot.defaultMode), "Turned, the " + spot.name + " port is " + mode + " at " + pos + " " + face);
                    }
                    helper.assertTrue(array.flipFront() != null && array.getStructureFacing() == front, "It didn't turn back");
                    var after = new java.util.HashSet<>(MultiblockPorts.list(helper.getLevel(), array));
                    helper.assertTrue(after.equals(before), "The ports didn't come back: " + before + " -> " + after);
                })
                .thenSucceed();
    }

    // One iron and one coal coke make one steel with FE alone: the coke goes as the recipe's reagent, none is burned,
    // and the arc heats the bath from below the recipe's minimum.
    static void steelOnFeAlone(GameTestHelper helper) {
        build(helper);
        int[] energyBefore = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(1_100);
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    energyBefore[0] = array.getEnergy().getAmountAsInt();
                    CrushingGameTests.insert(array.getItemHandler(null), ModItems.COAL_COKE.get(), 1);
                    CrushingGameTests.insert(array.getItemHandler(null), Items.IRON_INGOT, 1);
                    helper.assertTrue(array.getItems().getStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT).getCount() == 1, "Coke wasn't routed to the coke slot");
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL).is(Items.IRON_INGOT)
                            || slot(array, 1, ArcforgeFurnaceArrayBlockEntity.METAL).is(Items.IRON_INGOT)
                            || slot(array, 2, ArcforgeFurnaceArrayBlockEntity.METAL).is(Items.IRON_INGOT), "Iron wasn't routed to a metal slot");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.getHeat() > 1_100, "The arc isn't heating: " + array.getHeat() + " °C");
                    helper.assertTrue(array.getItems().getStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT).getCount() == 1, "Coke was burned for heat");
                })
                .thenWaitUntil(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    int steel = 0;
                    for (int lane = 0; lane < 3; lane++) {
                        ItemStack result = slot(array, lane, ArcforgeFurnaceArrayBlockEntity.RESULT);
                        steel += result.is(ModItems.STEEL_INGOT.get()) ? result.getCount() : 0;
                    }
                    helper.assertTrue(steel == 1, "No steel yet");
                })
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.cokeCount() == 0, "Coke left: " + array.cokeCount());
                    helper.assertTrue(array.getEnergy().getAmountAsInt() < energyBefore[0], "No FE was used");
                })
                .thenSucceed();
    }

    // Three lanes, each with iron, smelt together: three steel in one smelt's time, from three coke.
    static void threeLanes(GameTestHelper helper) {
        build(helper);
        long[] start = new long[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, new ItemStack(ModItems.COAL_COKE.get(), 3));
                    for (int lane = 0; lane < 3; lane++) {
                        put(array, lane, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT));
                    }
                    start[0] = helper.getTick();
                })
                .thenWaitUntil(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    for (int lane = 0; lane < 3; lane++) {
                        helper.assertTrue(slot(array, lane, ArcforgeFurnaceArrayBlockEntity.RESULT).is(ModItems.STEEL_INGOT.get()), "Lane " + lane + " has no steel");
                    }
                })
                .thenExecute(() -> {
                    long took = helper.getTick() - start[0];
                    int expected = ticks(400, 1.0);
                    helper.assertTrue(Math.abs(took - expected) <= 3, "Three lanes took " + took + " ticks, not " + expected);
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(array.cokeCount() == 0, "Coke left: " + array.cokeCount());
                    for (int lane = 0; lane < 3; lane++) {
                        helper.assertTrue(slot(array, lane, ArcforgeFurnaceArrayBlockEntity.SLAG).is(ModItems.SLAG.get()), "Lane " + lane + " made no slag");
                    }
                })
                .thenSucceed();
    }

    // With 8 Speed upgrades and no Energy upgrades the arc and three lanes draw 12,800 FE/t, over the default maxEnergyInput
    // (4,096): fed through Arcforged Energy Conduits, its Energy bay takes what they draw, so all three lanes run at full
    // speed instead of starving on "No power".
    static void speedUpgradesOnConduit(GameTestHelper helper) {
        build(helper);
        int[] noPower = { 0 };
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    ModelFrame frame = array.frame();
                    ArcforgeFurnaceArrayLayout.Spot spot = ArcforgeFurnaceArrayLayout.Spot.TERMINALS;
                    float[] w = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
                    BlockPos port = array.getMinCorner().offset((int) Math.floor(w[0] / 16.0F), (int) Math.floor(w[1] / 16.0F), (int) Math.floor(w[2] / 16.0F));
                    ElectrolyzingArrayGameTests.feedThroughConduits(helper, port, ArcforgeFurnaceArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu));
                    CrushingGameTests.install(array.getItems(), ModItems.SPEED_UPGRADE.get(), 8);
                    array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, new ItemStack(ModItems.COAL_COKE.get(), 64));
                })
                .thenWaitUntil(() -> helper.assertTrue(array(helper).getEnergy().getAmountAsInt() >= ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt(), "not full"))
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    int draw = 3 * array.energyPerTick() + array.heatingEnergyPerTick();
                    helper.assertTrue(draw > ArcforgeConfig.FURNACE_ARRAY_MAX_INPUT.getAsInt(), "Its draw " + draw + " doesn't exceed maxEnergyInput");
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    for (int lane = 0; lane < 3; lane++) {
                        put(array, lane, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT, 16));
                    }
                })
                .thenExecuteFor(100, () -> {
                    if (array(helper).getStatus() == net.zagdrath.arcforge.machine.MachineStatus.NO_POWER) {
                        noPower[0]++;
                    }
                })
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    int each = 100 / ticks(400, net.zagdrath.arcforge.upgrade.UpgradeType.speedMultiplier(8)) - 1;
                    for (int lane = 0; lane < 3; lane++) {
                        int made = slot(array, lane, ArcforgeFurnaceArrayBlockEntity.RESULT).getCount();
                        helper.assertTrue(made >= each, "Lane " + lane + " made " + made + " steel, not " + each);
                    }
                    helper.assertTrue(noPower[0] == 0, "It showed No power for " + noPower[0] + " of 100 ticks on a full conduit");
                })
                .thenSucceed();
    }

    // Fed through Arcforged Energy Conduits from a Creative Energy Cell, a fully upgraded array (688 FE/t a lane) that sat
    // full and idle first, so the conduit backed off, runs all three lanes every tick and keeps its buffer full.
    static void conduitFed(GameTestHelper helper) {
        build(helper);
        int[] low = { Integer.MAX_VALUE };
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    ModelFrame frame = array.frame();
                    BlockPos min = array.getMinCorner();
                    ArcforgeFurnaceArrayLayout.Spot spot = ArcforgeFurnaceArrayLayout.Spot.TERMINALS;
                    float[] w = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
                    BlockPos port = min.offset((int) Math.floor(w[0] / 16.0F), (int) Math.floor(w[1] / 16.0F), (int) Math.floor(w[2] / 16.0F));
                    Direction face = ArcforgeFurnaceArrayBlockEntity.worldFace(frame, spot.nx, spot.ny, spot.nu);
                    var level = helper.getLevel();
                    BlockPos c1 = port.relative(face), c2 = c1.relative(face), cell = c2.relative(face);
                    var conduit = net.zagdrath.arcforge.registry.ModBlocks.conduit(net.zagdrath.arcforge.conduit.ConduitType.ENERGY,
                            net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED).get().defaultBlockState();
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
                    CrushingGameTests.install(array.getItems(), ModItems.SPEED_UPGRADE.get(), 8);
                    CrushingGameTests.install(array.getItems(), ModItems.ENERGY_UPGRADE.get(), 8);
                    array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, new ItemStack(ModItems.COAL_COKE.get(), 64));
                })
                .thenWaitUntil(() -> helper.assertTrue(array(helper).getEnergy().getAmountAsInt() == ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt(), "not full"))
                .thenIdle(100)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    for (int lane = 0; lane < 3; lane++) {
                        put(array, lane, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT, 16));
                    }
                })
                .thenExecuteFor(100, () -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    low[0] = Math.min(low[0], array.getEnergy().getAmountAsInt());
                })
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    int each = 100 / ticks(400, net.zagdrath.arcforge.upgrade.UpgradeType.speedMultiplier(8)) - 1;
                    for (int lane = 0; lane < 3; lane++) {
                        int made = slot(array, lane, ArcforgeFurnaceArrayBlockEntity.RESULT).getCount();
                        helper.assertTrue(made >= each, "Lane " + lane + " made " + made + " steel, not " + each);
                    }
                    int capacity = ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt();
                    helper.assertTrue(low[0] >= capacity - 3 * array.energyPerTick(), "The buffer fell to " + low[0] + " FE");
                })
                .thenSucceed();
    }

    // Iron with a copper ingot in its additive slot is no recipe: the lane waits, and never makes steel.
    static void additiveMixUp(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, new ItemStack(ModItems.COAL_COKE.get(), 4));
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT));
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.ADDITIVE, new ItemStack(Items.COPPER_INGOT));
                })
                .thenIdle(ticks(400, 1.0) + 20)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.RESULT).isEmpty(), "A mixed-up lane made "
                            + slot(array, 0, ArcforgeFurnaceArrayBlockEntity.RESULT));
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL).is(Items.IRON_INGOT), "The iron was used");
                    helper.assertTrue(array.cokeCount() == 4, "Coke was used: " + array.cokeCount() + " left");
                })
                .thenSucceed();
    }

    // Inputs go where a recipe can use them: amethyst joins the steel (never twice in one lane) and leaves the Hardened
    // Alloy alone, which leaves the steel's second additive slot for its nickel plate.
    static void routesByRecipe(GameTestHelper helper) {
        build(helper);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(ModItems.HARDENED_ALLOY.get(), 4));
                    put(array, 1, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(ModItems.STEEL_INGOT.get(), 4));
                    CrushingGameTests.insert(array.getItemHandler(null), Items.AMETHYST_SHARD, 4);
                    CrushingGameTests.insert(array.getItemHandler(null), Items.AMETHYST_SHARD, 4);
                    CrushingGameTests.insert(array.getItemHandler(null), ModItems.NICKEL_PLATE.get(), 2);
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.ADDITIVE).isEmpty()
                            && slot(array, 0, ArcforgeFurnaceArrayBlockEntity.ADDITIVE_2).isEmpty(), "The Hardened Alloy took an additive");
                    ItemStack a = slot(array, 1, ArcforgeFurnaceArrayBlockEntity.ADDITIVE), b = slot(array, 1, ArcforgeFurnaceArrayBlockEntity.ADDITIVE_2);
                    helper.assertTrue(a.is(Items.AMETHYST_SHARD) && a.getCount() == 8 && b.is(ModItems.NICKEL_PLATE.get()) && b.getCount() == 2,
                            "The steel lane holds " + a + " and " + b);
                })
                .thenSucceed();
    }

    // An undamaged Steel Pickaxe gives 3 steel; a half-worn one 1 steel and the rest of the half in nuggets; no coke used.
    static void recyclesPickaxes(GameTestHelper helper) {
        build(helper);
        ItemStack worn = new ItemStack(ModItems.STEEL_PICKAXE.get());
        worn.setDamageValue(worn.getMaxDamage() / 2);
        int remaining = worn.getMaxDamage() - worn.getDamageValue();
        int ninths = 3 * 9 * remaining / worn.getMaxDamage();
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(ModItems.STEEL_PICKAXE.get()));
                    put(array, 1, ArcforgeFurnaceArrayBlockEntity.METAL, worn.copy());
                })
                .thenWaitUntil(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL).isEmpty()
                            && slot(array, 1, ArcforgeFurnaceArrayBlockEntity.METAL).isEmpty(), "Still recycling");
                })
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    ItemStack whole = slot(array, 0, ArcforgeFurnaceArrayBlockEntity.RESULT);
                    helper.assertTrue(whole.is(ModItems.STEEL_INGOT.get()) && whole.getCount() == 3, "An undamaged pickaxe gave " + whole);
                    helper.assertTrue(slot(array, 0, ArcforgeFurnaceArrayBlockEntity.SLAG).isEmpty(), "An undamaged pickaxe gave nuggets or slag");
                    ItemStack ingots = slot(array, 1, ArcforgeFurnaceArrayBlockEntity.RESULT);
                    ItemStack nuggets = slot(array, 1, ArcforgeFurnaceArrayBlockEntity.SLAG);
                    helper.assertTrue(ingots.is(ModItems.STEEL_INGOT.get()) && ingots.getCount() == ninths / 9, "A half-worn pickaxe gave " + ingots);
                    helper.assertTrue(nuggets.is(ModItems.STEEL_NUGGET.get()) && nuggets.getCount() == ninths % 9,
                            "A half-worn pickaxe gave " + nuggets + ", expected " + ninths % 9 + " nuggets");
                })
                .thenSucceed();
    }

    // A smelt that starts with oxygenPerSmelt of Oxygen in the tank uses it and runs oxygenSpeedMultiplier times as fast.
    static void oxygenBoost(GameTestHelper helper) {
        build(helper);
        long[] start = new long[1];
        int normal = ticks(400, 1.0), boosted = ticks(400, ArcforgeConfig.FURNACE_OXYGEN_SPEED.getAsDouble());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.setHeat(ArcforgeConfig.FURNACE_ARRAY_MAX_HEAT.getAsInt());
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    array.getItems().setStack(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, new ItemStack(ModItems.COAL_COKE.get(), 2));
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT));
                    start[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(slot(array(helper), 0, ArcforgeFurnaceArrayBlockEntity.RESULT).getCount() == 1, "No steel yet"))
                .thenExecute(() -> {
                    long took = helper.getTick() - start[0];
                    helper.assertTrue(Math.abs(took - normal) <= 3, "A smelt without oxygen took " + took + " ticks, not " + normal);
                    ArcforgeFurnaceArrayBlockEntity array = array(helper);
                    array.getOxygen().set(0, FluidResource.of(ModFluids.OXYGEN.get()), 1_000);
                    charge(array.getEnergy(), ArcforgeConfig.FURNACE_ARRAY_ENERGY_CAPACITY.getAsInt());
                    put(array, 0, ArcforgeFurnaceArrayBlockEntity.METAL, new ItemStack(Items.IRON_INGOT));
                    start[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(slot(array(helper), 0, ArcforgeFurnaceArrayBlockEntity.RESULT).getCount() == 2, "No second steel yet"))
                .thenExecute(() -> {
                    long took = helper.getTick() - start[0];
                    helper.assertTrue(Math.abs(took - boosted) <= 3, "A smelt with oxygen took " + took + " ticks, not " + boosted);
                    int left = array(helper).getOxygen().getAmount();
                    helper.assertTrue(left == 1_000 - ArcforgeConfig.FURNACE_OXYGEN_PER_SMELT.getAsInt(), "Oxygen tank holds " + left + " mB");
                })
                .thenSucceed();
    }

    // Built every way round with a nozzle on every spot, lit or not, every vertex of the model is inside its 3x3x3 cube.
    static void modelInBox(GameTestHelper helper) {
        List<ModelMesh.Port> ports = new ArrayList<>();
        for (ArcforgeFurnaceArrayLayout.Spot spot : ArcforgeFurnaceArrayLayout.Spot.values()) {
            if (spot != ArcforgeFurnaceArrayLayout.Spot.NONE) {
                ports.add(new ModelMesh.Port(spot.u, spot.y, spot.x, spot.nx, spot.ny, spot.nu));
            }
        }
        for (Direction front : Direction.Plane.HORIZONTAL) {
            ModelFrame frame = ModelFrame.toward(front, 3, 3, 3);
            ArcforgeFurnaceArrayMesh mesh = new ArcforgeFurnaceArrayMesh(frame.alongX(), frame.flip());
            List<float[]> lists = new ArrayList<>(List.of(mesh.buildStatic(ports)));
            for (int i = 0; i < ArcforgeFurnaceArrayMesh.GLOW_VARIANTS; i++) {
                lists.add(mesh.buildGlow(i));
            }
            for (float[] data : lists) {
                for (int i = 0; i + 7 < data.length; i += 8) {
                    for (int k = 0; k < 3; k++) {
                        float v = data[i + k];
                        helper.assertTrue(v >= -1.0E-4F && v <= 3.0001F, "Facing " + front + ": a vertex at " + v + " is outside the cube");
                    }
                }
            }
            helper.assertTrue(lists.get(0).length > 0, "Facing " + front + ": the model is empty");
        }
        helper.succeed();
    }
}
