/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import static net.zagdrath.arcforge.gametest.ConduitGameTests.FILTER_SOURCE;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.SINK_A;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.amountOf;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.container;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.count;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.fillSingles;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.filter;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.filterLayout;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.list;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.placeRun;
import static net.zagdrath.arcforge.gametest.ConduitGameTests.setPort;

import java.util.UUID;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.zagdrath.arcforge.block.redstone.RedstoneLinkBlock;
import net.zagdrath.arcforge.block.redstone.ThrottleLeverBlock;
import net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;
import net.zagdrath.arcforge.conduit.ConduitTier;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.SideSetting;
import net.zagdrath.arcforge.conduit.filter.FilterSettings;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.quantum.Frequency;
import net.zagdrath.arcforge.redstone.RedstoneChannels;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.security.SecurityProfiles;

// The Conduit Filter's redstone modes and the Redstone Link.
final class RedstoneGameTests {
    private RedstoneGameTests() {}

    // --- Conduit Filter: redstone modes (ConduitGameTests' item layout: source barrel at x 0, conduits 1-3, sink A
    // south of conduit 2, sink B east of conduit 3) ---

    // Above conduit 2: a redstone block here powers it (and only it).
    private static final BlockPos SIGNAL = new BlockPos(2, 2, 0);

    private static FilterSettings iron(FilterSettings.Redstone redstone) {
        return list(false, FilterSettings.Entry.of(new ItemStack(Items.IRON_INGOT))).withRedstone(redstone);
    }

    // Sink A is the only way (B taken away), behind an iron allowlist on conduit 2 open when powered: nothing moves
    // until the conduit is powered, then the iron does.
    static void filterPowered(GameTestHelper helper) {
        filterLayout(helper, 3);
        helper.setBlock(new BlockPos(4, 1, 0), Blocks.AIR);
        helper.getBlockEntity(new BlockPos(2, 1, 0), ConduitBlockEntity.class).setFilter(Direction.SOUTH, filter(iron(FilterSettings.Redstone.HIGH)));
        Container source = container(helper, FILTER_SOURCE);
        Container a = container(helper, SINK_A);
        fillSingles(source, Items.IRON_INGOT, 4);
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 0 && count(source, Items.IRON_INGOT) == 4,
                        "Iron passed a filter closed for want of a signal"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 4, "The powered filter didn't open: A has " + count(a, Items.IRON_INGOT)))
                .thenSucceed();
    }

    // Open when unpowered: the iron moves until the conduit is powered, then stops.
    static void filterUnpowered(GameTestHelper helper) {
        filterLayout(helper, 3);
        helper.setBlock(new BlockPos(4, 1, 0), Blocks.AIR);
        helper.getBlockEntity(new BlockPos(2, 1, 0), ConduitBlockEntity.class).setFilter(Direction.SOUTH, filter(iron(FilterSettings.Redstone.LOW)));
        Container source = container(helper, FILTER_SOURCE);
        Container a = container(helper, SINK_A);
        fillSingles(source, Items.IRON_INGOT, 4);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 4, "The unpowered filter didn't let the iron through"))
                .thenExecute(() -> {
                    helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK);
                    fillSingles(source, Items.IRON_INGOT, 4);
                })
                .thenIdle(40)
                .thenExecute(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 4 && count(source, Items.IRON_INGOT) == 4,
                        "Iron passed a filter closed by a signal: A has " + count(a, Items.IRON_INGOT)))
                .thenSucceed();
    }

    // The same for fluids: water from a tank to sink A through a gate open when powered.
    static void filterFluid(GameTestHelper helper) {
        BlockPos water = new BlockPos(0, 1, 0);
        for (BlockPos pos : new BlockPos[] { water, SINK_A }) {
            TestFixtures.reset(helper.absolutePos(pos));
            helper.setBlock(pos, Blocks.TARGET);
        }
        placeRun(helper, ConduitType.FLUID, ConduitTier.ARCFORGED, 3);
        setPort(helper, new BlockPos(1, 1, 0), Direction.WEST, SideSetting.OUTPUT);
        setPort(helper, new BlockPos(2, 1, 0), Direction.SOUTH, SideSetting.INPUT);
        helper.getBlockEntity(new BlockPos(2, 1, 0), ConduitBlockEntity.class)
                .setFilter(Direction.SOUTH, filter(FilterSettings.DEFAULT.withRedstone(FilterSettings.Redstone.HIGH)));
        TestFixtures.tank(helper.absolutePos(water)).set(0, FluidResource.of(Fluids.WATER), 2_000);
        var a = TestFixtures.tank(helper.absolutePos(SINK_A));
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> helper.assertTrue(amountOf(a, Fluids.WATER) == 0, "Water passed a closed gate"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(amountOf(a, Fluids.WATER) == 2_000, "Only " + amountOf(a, Fluids.WATER) + " mB through the open gate"))
                .thenSucceed();
    }

    // An empty filter open when powered is a gate: unpowered nothing passes; powered everything does (iron and gold).
    static void filterGateOnly(GameTestHelper helper) {
        filterLayout(helper, 3);
        helper.setBlock(new BlockPos(4, 1, 0), Blocks.AIR);
        helper.getBlockEntity(new BlockPos(2, 1, 0), ConduitBlockEntity.class)
                .setFilter(Direction.SOUTH, filter(FilterSettings.DEFAULT.withRedstone(FilterSettings.Redstone.HIGH)));
        Container source = container(helper, FILTER_SOURCE);
        Container a = container(helper, SINK_A);
        fillSingles(source, Items.IRON_INGOT, 3);
        fillSingles(source, Items.GOLD_INGOT, 3);
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> helper.assertTrue(a.isEmpty(), "Items passed a closed gate"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 3 && count(a, Items.GOLD_INGOT) == 3,
                        "The open gate didn't pass everything"))
                .thenSucceed();
    }

    // An Insert filter on the source's side, closed (open when powered, no signal): the network still extracts there.
    static void filterFlow(GameTestHelper helper) {
        filterLayout(helper, 3);
        helper.getBlockEntity(new BlockPos(1, 1, 0), ConduitBlockEntity.class).setFilter(Direction.WEST,
                filter(FilterSettings.DEFAULT.withRedstone(FilterSettings.Redstone.HIGH).withFlow(FilterSettings.Flow.INSERT)));
        Container source = container(helper, FILTER_SOURCE);
        Container a = container(helper, SINK_A);
        Container b = container(helper, new BlockPos(4, 1, 0));
        fillSingles(source, Items.IRON_INGOT, 4);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(a, Items.IRON_INGOT) + count(b, Items.IRON_INGOT) == 4,
                        "A closed Insert filter stopped extraction"))
                .thenSucceed();
    }

    // A filter saved before redstone modes (no "redstone" field) loads as Ignore.
    static void filterSettingsMigrate(GameTestHelper helper) {
        var old = JsonParser.parseString("{\"entries\": [], \"deny\": true, \"direction\": \"both\"}");
        FilterSettings settings = FilterSettings.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        helper.assertTrue(settings.redstone() == FilterSettings.Redstone.IGNORE, "An old filter loaded as " + settings.redstone());
        helper.assertTrue(settings.deny() && settings.flow() == FilterSettings.Flow.BOTH, "The old filter's other settings were lost");
        var saved = FilterSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings.withRedstone(FilterSettings.Redstone.LOW)).getOrThrow();
        helper.assertTrue(FilterSettings.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().redstone() == FilterSettings.Redstone.LOW,
                "The redstone mode didn't round-trip");
        helper.succeed();
    }

    // --- Redstone Link ---

    private static MinecraftServer server(GameTestHelper helper) {
        return helper.getLevel().getServer();
    }

    // A channel of its own for each test (the channels are the server's).
    private static Frequency.Key channel(GameTestHelper helper, String name) {
        Frequency.Key key = Frequency.Key.ofPublic("gametest-" + name + "-" + UUID.randomUUID());
        RedstoneChannels.get(server(helper)).create(key, UUID.randomUUID(), "gametest");
        return key;
    }

    // A Link on top of a stone block at pos (the stone below it), on a channel.
    private static RedstoneLinkBlockEntity link(GameTestHelper helper, BlockPos pos, boolean sender, Frequency.Key key) {
        helper.setBlock(pos.below(), Blocks.STONE);
        BlockState state = ModBlocks.REDSTONE_LINK.get().defaultBlockState().setValue(RedstoneLinkBlock.FACE, AttachFace.FLOOR)
                .setValue(RedstoneLinkBlock.FACING, Direction.NORTH).setValue(RedstoneLinkBlock.SENDER, sender);
        helper.setBlock(pos, state);
        RedstoneLinkBlockEntity link = helper.getBlockEntity(pos, RedstoneLinkBlockEntity.class);
        link.setKey(key);
        return link;
    }

    // A Throttle Lever on the floor beside a Link: its signal (0-15) goes into the Link.
    private static void throttle(GameTestHelper helper, BlockPos pos, int power) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, ModBlocks.THROTTLE_LEVER.get().defaultBlockState().setValue(ThrottleLeverBlock.FACE, AttachFace.FLOOR)
                .setValue(ThrottleLeverBlock.FACING, Direction.NORTH).setValue(ThrottleLeverBlock.POWER, power));
    }

    private static int power(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(RedstoneLinkBlock.POWER);
    }

    // A lever by a sender on "a" lights a lamp by a receiver on "a" (through the stone it powers), not one on "b".
    static void linkBasic(GameTestHelper helper) {
        Frequency.Key a = channel(helper, "a"), b = channel(helper, "b");
        link(helper, new BlockPos(1, 2, 1), true, a);
        link(helper, new BlockPos(5, 2, 1), false, a);
        link(helper, new BlockPos(5, 2, 4), false, b);
        BlockPos lampA = new BlockPos(6, 1, 1), lampB = new BlockPos(6, 1, 4);
        helper.setBlock(lampA, Blocks.REDSTONE_LAMP);
        helper.setBlock(lampB, Blocks.REDSTONE_LAMP);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> helper.assertFalse(helper.getBlockState(lampA).getValue(RedstoneLampBlock.LIT), "Lamp A lit with no signal"))
                .thenExecute(() -> helper.setBlock(new BlockPos(2, 2, 1), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockState(lampA).getValue(RedstoneLampBlock.LIT), "Lamp A didn't light"))
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(power(helper, new BlockPos(5, 2, 1)) == 15, "Receiver A puts out " + power(helper, new BlockPos(5, 2, 1)));
                    helper.assertFalse(helper.getBlockState(lampB).getValue(RedstoneLampBlock.LIT), "Lamp B lit from another channel");
                })
                .thenExecute(() -> helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR))
                .thenWaitUntil(() -> helper.assertFalse(helper.getBlockState(lampA).getValue(RedstoneLampBlock.LIT), "Lamp A stayed lit"))
                .thenSucceed();
    }

    // Senders at 5 and 12: the receiver puts out 12; with the 12 gone, 5.
    static void linkStrength(GameTestHelper helper) {
        Frequency.Key key = channel(helper, "strength");
        link(helper, new BlockPos(1, 2, 1), true, key);
        link(helper, new BlockPos(1, 2, 4), true, key);
        BlockPos receiver = new BlockPos(5, 2, 2);
        link(helper, receiver, false, key);
        throttle(helper, new BlockPos(2, 2, 1), 5);
        throttle(helper, new BlockPos(2, 2, 4), 12);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(power(helper, receiver) == 12, "The receiver puts out " + power(helper, receiver) + ", not 12"))
                .thenExecute(() -> helper.setBlock(new BlockPos(2, 2, 4), Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(power(helper, receiver) == 5, "The receiver puts out " + power(helper, receiver) + ", not 5"))
                .thenSucceed();
    }

    // The range rule (checked with its own range, not by changing the shared config, which every other Link test running
    // at the same time reads): 3 blocks reaches 2 away, not 6; 0 reaches anywhere in the dimension; another dimension
    // only with crossDimension. In the world, at the default range, receivers 2 and 6 away both hear the sender.
    static void linkRange(GameTestHelper helper) {
        var overworld = net.minecraft.world.level.Level.OVERWORLD;
        var nether = net.minecraft.world.level.Level.NETHER;
        net.minecraft.core.GlobalPos sender = net.minecraft.core.GlobalPos.of(overworld, new BlockPos(1, 2, 1));
        net.minecraft.core.GlobalPos two = net.minecraft.core.GlobalPos.of(overworld, new BlockPos(3, 2, 1));
        net.minecraft.core.GlobalPos six = net.minecraft.core.GlobalPos.of(overworld, new BlockPos(7, 2, 1));
        net.minecraft.core.GlobalPos elsewhere = net.minecraft.core.GlobalPos.of(nether, new BlockPos(1, 2, 1));
        helper.assertTrue(RedstoneChannels.inRange(sender, two, 3, false), "3 blocks doesn't reach 2 away");
        helper.assertFalse(RedstoneChannels.inRange(sender, six, 3, false), "3 blocks reaches 6 away");
        helper.assertTrue(RedstoneChannels.inRange(sender, six, 0, false), "Range 0 doesn't reach across the dimension");
        helper.assertFalse(RedstoneChannels.inRange(sender, elsewhere, 0, false), "It reaches another dimension");
        helper.assertTrue(RedstoneChannels.inRange(sender, elsewhere, 3, true), "crossDimension doesn't reach another dimension");
        Frequency.Key key = channel(helper, "range");
        link(helper, new BlockPos(1, 2, 1), true, key);
        BlockPos near = new BlockPos(3, 2, 1), far = new BlockPos(7, 2, 1);
        link(helper, near, false, key);
        RedstoneLinkBlockEntity farLink = link(helper, far, false, key);
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(power(helper, near) == 15 && power(helper, far) == 15,
                        "At the default range the receivers put out " + power(helper, near) + " and " + power(helper, far)))
                .thenExecute(() -> helper.assertTrue(farLink.anySenderInRange(), "The far receiver thinks no sender is in range"))
                .thenSucceed();
    }

    // A private channel: a stranger's receiver on it does nothing until they're trusted.
    static void linkPrivate(GameTestHelper helper) {
        MinecraftServer server = server(helper);
        UUID owner = UUID.randomUUID(), stranger = UUID.randomUUID();
        Frequency.Key key = Frequency.Key.ofPrivate("gametest-private-" + UUID.randomUUID(), owner);
        RedstoneChannels.get(server).create(key, owner, "owner");
        RedstoneLinkBlockEntity sender = link(helper, new BlockPos(1, 2, 1), true, key);
        sender.setOwner(owner, "owner");
        sender.rejoin();
        BlockPos receiverPos = new BlockPos(5, 2, 1);
        RedstoneLinkBlockEntity receiver = link(helper, receiverPos, false, key);
        receiver.setOwner(stranger, "stranger");
        receiver.rejoin();
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(receiver.channel() == null, "A stranger's Link uses a private channel");
                    helper.assertTrue(power(helper, receiverPos) == 0, "A stranger's receiver puts out " + power(helper, receiverPos));
                })
                .thenExecute(() -> {
                    SecurityProfiles.get(server).trust(owner, stranger, "stranger");
                    receiver.rejoin();
                })
                .thenWaitUntil(() -> helper.assertTrue(power(helper, receiverPos) == 15, "A trusted player's receiver hears nothing"))
                .thenExecute(() -> {
                    SecurityProfiles.get(server).untrust(owner, stranger);
                    RedstoneChannels.get(server).remove(key);
                })
                .thenSucceed();
    }

    // A receiver feeding a sender on its own channel (the sender on the side of the stone the receiver powers): once
    // started, its output stops changing within a few ticks instead of flickering every tick.
    static void linkLoop(GameTestHelper helper) {
        Frequency.Key key = channel(helper, "loop");
        link(helper, new BlockPos(1, 2, 1), true, key);
        BlockPos receiver = new BlockPos(5, 2, 1);
        link(helper, receiver, false, key);
        // A second sender on the stone under the receiver: the receiver powers that stone strongly.
        helper.setBlock(new BlockPos(5, 1, 2), ModBlocks.REDSTONE_LINK.get().defaultBlockState().setValue(RedstoneLinkBlock.FACE, AttachFace.WALL)
                .setValue(RedstoneLinkBlock.FACING, Direction.SOUTH).setValue(RedstoneLinkBlock.SENDER, true));
        helper.getBlockEntity(new BlockPos(5, 1, 2), RedstoneLinkBlockEntity.class).setKey(key);
        throttle(helper, new BlockPos(2, 2, 1), 9);
        int[] last = { -1 };
        int[] changes = { 0 };
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(power(helper, receiver) == 9, "The receiver didn't hear the throttle"))
                .thenExecute(() -> helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR))
                .thenIdle(5)
                .thenExecute(() -> last[0] = power(helper, receiver))
                .thenExecuteFor(20, () -> {
                    int now = power(helper, receiver);
                    if (now != last[0]) {
                        changes[0]++;
                        last[0] = now;
                    }
                })
                .thenExecute(() -> helper.assertTrue(changes[0] == 0, "The loop kept changing: " + changes[0] + " changes in 20 ticks"))
                .thenSucceed();
    }

    // A receiver on a stone block beside an item conduit powers it, opening its filter (open when powered).
    static void linkIntoFilter(GameTestHelper helper) {
        filterLayout(helper, 3);
        helper.setBlock(new BlockPos(4, 1, 0), Blocks.AIR);
        helper.getBlockEntity(new BlockPos(2, 1, 0), ConduitBlockEntity.class).setFilter(Direction.SOUTH, filter(iron(FilterSettings.Redstone.HIGH)));
        Frequency.Key key = channel(helper, "filter");
        // The receiver on top of the stone at (2, 2, 0), right above conduit 2; the sender well away.
        link(helper, new BlockPos(2, 3, 0), false, key);
        link(helper, new BlockPos(6, 2, 4), true, key);
        Container source = container(helper, FILTER_SOURCE);
        Container a = container(helper, SINK_A);
        fillSingles(source, Items.IRON_INGOT, 4);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 0, "The filter opened with no signal"))
                .thenExecute(() -> helper.setBlock(new BlockPos(6, 2, 5), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(count(a, Items.IRON_INGOT) == 4, "The Link's signal didn't open the filter"))
                .thenSucceed();
    }
}
