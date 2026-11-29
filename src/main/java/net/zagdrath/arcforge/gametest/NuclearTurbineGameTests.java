/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.blockentity.multiblock.NuclearSteamTurbineBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.steam.NuclearTurbineLayout;
import net.zagdrath.arcforge.steam.NuclearTurbineMesh;
import net.zagdrath.arcforge.steam.SteamGrade;

// The Nuclear Steam Turbine: a 7x7x21 of Nuclear Turbine Casings forms (a 7x7x20 doesn't), sized by its sections as the
// Steam Turbine Array is (114.3: 27,440 mB/t rated, 6,860 the least it runs on), with its fitted ports (steam under both
// steam chests, energy at the terminal box, an Exhaust port under each low-pressure casing); it takes High-Pressure and
// Contaminated Steam but not plain or Superheated; fed its rated flow it rolls up to its synchronous speed and makes 40 FE
// a mB, scaled while it rolls up; with the steam cut it trips and coasts down, and it rolls up again only once the steam
// coming in has held over its minimum. Its model's rotor is built about the shaft it turns on.
public final class NuclearTurbineGameTests {
    private NuclearTurbineGameTests() {}

    // A turbine length long along X from (0, 1, 0).
    private static BlockPos build(GameTestHelper helper, int length) {
        BlockPos min = new BlockPos(0, 1, 0);
        BigArrayGameTests.buildBox(helper, min, length, NuclearTurbineLayout.HEIGHT, NuclearTurbineLayout.WIDTH, ModBlocks.NUCLEAR_TURBINE_CASING.get(), Set.of());
        return min;
    }

    private static NuclearSteamTurbineBlockEntity turbine(GameTestHelper helper, BlockPos min) {
        return helper.getBlockEntity(min, NuclearSteamTurbineBlockEntity.class);
    }

    private static int insert(NuclearSteamTurbineBlockEntity turbine, FluidResource steam, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = turbine.getSteam().insert(0, steam, amount, tx);
            tx.commit();
            return inserted;
        }
    }

    // The longest forms (a 7x7x45, past the 28 blocks the shell search used to reach), one longer doesn't.
    static void formsLongest(GameTestHelper helper) {
        BlockPos min = build(helper, NuclearTurbineLayout.MAX_LENGTH);
        BlockPos longMin = new BlockPos(0, 1, 9);
        BigArrayGameTests.buildBox(helper, longMin, NuclearTurbineLayout.MAX_LENGTH + 1, NuclearTurbineLayout.HEIGHT, NuclearTurbineLayout.WIDTH,
                ModBlocks.NUCLEAR_TURBINE_CASING.get(), Set.of());
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster() && turbine.getShell() != null && turbine.getShell().length() == NuclearTurbineLayout.MAX_LENGTH,
                            "The 7x7x45 didn't form");
                    helper.assertTrue(turbine.maxFlow() == 58_800, "Rated " + turbine.maxFlow());
                    helper.assertFalse(turbine(helper, longMin).isMaster(), "A 7x7x46 formed");
                })
                .thenSucceed();
    }

    static void forms(GameTestHelper helper) {
        BlockPos min = build(helper, NuclearTurbineLayout.MIN_LENGTH);
        BlockPos shortMin = new BlockPos(0, 1, 9);
        BigArrayGameTests.buildBox(helper, shortMin, NuclearTurbineLayout.MIN_LENGTH - 1, NuclearTurbineLayout.HEIGHT, NuclearTurbineLayout.WIDTH,
                ModBlocks.NUCLEAR_TURBINE_CASING.get(), Set.of());
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster() && turbine.getShell() != null && turbine.getShell().axis() == Direction.Axis.X,
                            "The 7x7x21 didn't form along X");
                    helper.assertFalse(turbine(helper, shortMin).isMaster(), "A 7x7x20 formed");
                    helper.assertTrue(turbine.maxFlow() == 27_440 && turbine.minFlow() == 6_860, "Rated " + turbine.maxFlow() + ", least " + turbine.minFlow());
                    helper.assertTrue(turbine.getEnergy().getCapacityAsInt() == turbine.maxOutput() * ArcforgeConfig.NUCLEAR_TURBINE_ENERGY_BUFFER_TICKS.getAsInt(),
                            "FE buffer " + turbine.getEnergy().getCapacityAsInt());
                    // Its fitted ports, given on its first ticks.
                    Map<SideMode, Long> ports = MultiblockPorts.list(helper.getLevel(), turbine).stream()
                            .collect(Collectors.groupingBy(port -> port.mode(), Collectors.counting()));
                    helper.assertTrue(ports.getOrDefault(SideMode.INPUT, 0L) == 2 && ports.getOrDefault(SideMode.ENERGY, 0L) == 1
                            && ports.getOrDefault(SideMode.EXHAUST, 0L) == NuclearTurbineLayout.MIN_LENGTH / 9, "Its ports: " + ports);
                    helper.assertTrue(turbine.hasExhaust(), "It didn't notice its Exhaust ports");
                    // A part deep in the core, which no collision shape reaches, keeps players out of it; the empty core
                    // round it doesn't.
                    var shell = turbine.getShell();
                    var shapes = net.zagdrath.arcforge.steam.NuclearTurbineShapes.of(NuclearTurbineLayout.of(shell, turbine.getFacing()));
                    net.minecraft.world.phys.Vec3 inPart = null, inAir = null;
                    for (int u = 2; u < shell.length() - 2 && (inPart == null || inAir == null); u++) {
                        for (int y = 2; y < NuclearTurbineLayout.HEIGHT - 2; y++) {
                            for (int x = 2; x < NuclearTurbineLayout.WIDTH - 2; x++) {
                                int[][] boxes = shapes.deepAt(u, y, x);
                                BlockPos pos = net.zagdrath.arcforge.steam.TurbineLayout.blockAt(shell, u, y, x);
                                if (boxes != null && inPart == null) {
                                    int[] box = boxes[0];
                                    double bx = (box[0] + box[3]) / 32.0, by = (box[1] + box[4]) / 32.0, bu = (box[2] + box[5]) / 32.0;
                                    inPart = shell.axis() == Direction.Axis.X ? new net.minecraft.world.phys.Vec3(pos.getX() + bu, pos.getY() + by, pos.getZ() + 1.0 - bx)
                                            : new net.minecraft.world.phys.Vec3(pos.getX() + bx, pos.getY() + by, pos.getZ() + bu);
                                } else if (boxes == null && inAir == null) {
                                    inAir = net.minecraft.world.phys.Vec3.atCenterOf(pos);
                                }
                            }
                        }
                    }
                    helper.assertTrue(inPart != null, "Nothing deep in the core to keep players out of");
                    helper.assertTrue(net.zagdrath.arcforge.block.multiblock.NuclearTurbineHitbox.overlapsDeep(helper.getLevel(),
                            net.minecraft.world.phys.AABB.ofSize(inPart, 0.05, 0.05, 0.05)), "A part deep in its core doesn't keep players out at " + inPart);
                    helper.assertTrue(inAir == null || !net.zagdrath.arcforge.block.multiblock.NuclearTurbineHitbox.overlapsDeep(helper.getLevel(),
                            net.minecraft.world.phys.AABB.ofSize(inAir, 0.05, 0.05, 0.05)), "The empty core keeps players out at " + inAir);
                    // The steam it takes.
                    helper.assertTrue(insert(turbine, SteamGrade.SUPERHEATED.resource(), 1_000) == 0, "It took Superheated Steam");
                    helper.assertTrue(insert(turbine, SteamGrade.STEAM.resource(), 1_000) == 0, "It took plain Steam");
                    helper.assertTrue(insert(turbine, FluidResource.of(ModFluids.CONTAMINATED_STEAM.get()), 1_000) == 1_000, "It refused Contaminated Steam");
                    turbine.getSteam().set(0, FluidResource.EMPTY, 0);
                    helper.assertTrue(insert(turbine, SteamGrade.HIGH_PRESSURE.resource(), 1_000) == 1_000, "It refused High-Pressure Steam");
                    turbine.getSteam().set(0, FluidResource.EMPTY, 0);
                })
                .thenSucceed();
    }

    static void runsAndTrips(GameTestHelper helper) {
        BlockPos min = build(helper, NuclearTurbineLayout.MIN_LENGTH);
        FluidResource steam = SteamGrade.HIGH_PRESSURE.resource();
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> helper.assertTrue(turbine(helper, min).isMaster(), "It didn't form"))
                // Its rated flow, for about three time constants of rolling up.
                .thenExecuteFor(250, () -> insert(turbine(helper, min), steam, turbine(helper, min).maxFlow()))
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    int max = NuclearSteamTurbineBlockEntity.maxRpm();
                    helper.assertTrue(turbine.getFlow() == turbine.maxFlow(), "It takes " + turbine.getFlow() + " of " + turbine.maxFlow() + " mB/t");
                    helper.assertTrue(turbine.getRpm() > 0.85 * max && turbine.getRpm() <= max, "It's at " + turbine.getRpm() + " of " + max + " RPM");
                    double expected = turbine.getFlow() * ArcforgeConfig.NUCLEAR_TURBINE_FE_PER_MB.getAsDouble() * ArcforgeConfig.POWER_GENERATION_MULTIPLIER.getAsDouble()
                            * turbine.getRpm() / max;
                    helper.assertTrue(Math.abs(turbine.getFePerTick() - expected) < 0.02 * expected, "It makes " + turbine.getFePerTick() + " FE/t, not " + expected);
                    helper.assertTrue(!turbine.isTripped(), "It tripped at its rated flow");
                })
                // The steam cut: under the minimum for tripSeconds, it trips and coasts.
                .thenIdle(ArcforgeConfig.NUCLEAR_TURBINE_TRIP_SECONDS.getAsInt() * 20 + 20)
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isTripped() && turbine.getStatus() == MachineStatus.TRIPPED, "No trip: " + turbine.getStatus());
                    helper.assertTrue(turbine.getRpm() > 1.0 && turbine.getFePerTick() == 0, "It isn't coasting: " + turbine.getRpm() + " RPM, "
                            + turbine.getFePerTick() + " FE/t");
                })
                // Half its rated flow comes back: over its minimum, so once that has held it rolls up again.
                .thenExecuteFor(ArcforgeConfig.NUCLEAR_TURBINE_RESTART_SECONDS.getAsInt() * 20 + 60,
                        () -> insert(turbine(helper, min), steam, turbine(helper, min).maxFlow() / 2))
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(!turbine.isTripped() && turbine.getFlow() > 0, "It didn't restart: " + turbine.getStatus() + ", steam coming in "
                            + turbine.getInflow());
                })
                .thenSucceed();
    }

    // Lubricant in its lubricant tank adds premiumBonus (12%), and its exhaust draining to a condenser (here a Creative
    // Pressurized Cylinder taking all of it) vacuumBonus (10%) more: 40 x 1.22 FE a mB at speed, 48.8. With nowhere for
    // the exhaust to go the vacuum bonus stops (the lubricant's stays), and lubricant is used as it runs.
    static void lubricatedAndCondensing(GameTestHelper helper) {
        BlockPos min = build(helper, NuclearTurbineLayout.MIN_LENGTH);
        // An Exhaust port on the south wall's middle, into a cylinder beside it.
        BlockPos port = min.offset(NuclearTurbineLayout.MIN_LENGTH / 2, 3, NuclearTurbineLayout.WIDTH - 1), sink = port.south();
        FluidResource steam = SteamGrade.HIGH_PRESSURE.resource();
        int[] lubricantStart = new int[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(turbine.isMaster(), "It didn't form");
                    for (MultiblockPorts.Port existing : MultiblockPorts.list(helper.getLevel(), turbine)) {
                        MultiblockPorts.set(helper.getLevel(), turbine, existing.pos(), SideMode.NONE, existing.face());
                    }
                    MultiblockPorts.set(helper.getLevel(), turbine, helper.absolutePos(port), SideMode.EXHAUST, Direction.SOUTH);
                    helper.setBlock(sink, ModBlocks.CREATIVE_PRESSURIZED_CYLINDER.get());
                    helper.assertTrue(turbine.hasExhaust(), "The Exhaust port didn't register");
                    try (Transaction tx = Transaction.openRoot()) {
                        turbine.getLubricant().insert(0, FluidResource.of(ModFluids.LUBRICANT.get()), 10_000, tx);
                        tx.commit();
                    }
                    lubricantStart[0] = turbine.getLubricant().getAmount();
                    helper.assertTrue(lubricantStart[0] == 10_000, "Its lubricant tank took " + lubricantStart[0] + " mB");
                })
                // Over its minimum flow, rolling up.
                .thenExecuteFor(60, () -> insert(turbine(helper, min), steam, turbine(helper, min).minFlow() * 3 / 2))
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    double bonus = 1.0 + ArcforgeConfig.LUBRICANT_PREMIUM_BONUS.getAsDouble() + ArcforgeConfig.NUCLEAR_TURBINE_VACUUM_BONUS.getAsDouble();
                    helper.assertTrue(turbine.hasVacuum(), "Draining to the cylinder it has no vacuum bonus");
                    helper.assertTrue(Math.abs(bonus - 1.22) < 1e-9, "Lubricated and condensing it makes x" + bonus);
                    double expected = expected(turbine, bonus);
                    helper.assertTrue(Math.abs(turbine.getFePerTick() - expected) < 0.02 * expected + 1, "It makes " + turbine.getFePerTick() + " FE/t, not " + expected);
                    helper.assertTrue(turbine.getLubricant().getAmount() < lubricantStart[0], "It used no lubricant");
                    helper.assertTrue(NuclearSteamTurbineBlockEntity.maxOutput(turbine.getSections()) >= turbine.maxFlow() * 40 * 1.22 * 0.999,
                            "Its output cap doesn't count the bonuses");
                    // Nowhere for the exhaust to go.
                    helper.setBlock(sink, net.minecraft.world.level.block.Blocks.STONE);
                })
                .thenExecuteFor(40, () -> insert(turbine(helper, min), steam, turbine(helper, min).minFlow() * 3 / 2))
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    helper.assertTrue(!turbine.hasVacuum(), "With its exhaust blocked it still has the vacuum bonus");
                    double expected = expected(turbine, 1.0 + ArcforgeConfig.LUBRICANT_PREMIUM_BONUS.getAsDouble());
                    helper.assertTrue(Math.abs(turbine.getFePerTick() - expected) < 0.02 * expected + 1,
                            "Lubricated, venting, it makes " + turbine.getFePerTick() + " FE/t, not " + expected);
                })
                .thenSucceed();
    }

    // The FE it should make this tick: its flow x fePerMb x how far it has rolled up x the bonus.
    private static double expected(NuclearSteamTurbineBlockEntity turbine, double bonus) {
        return turbine.getFlow() * ArcforgeConfig.NUCLEAR_TURBINE_FE_PER_MB.getAsDouble() * ArcforgeConfig.POWER_GENERATION_MULTIPLIER.getAsDouble()
                * turbine.getRpm() / NuclearSteamTurbineBlockEntity.maxRpm() * bonus;
    }

    // Its collision shape keeps a player out of every part of the model: nowhere to stand (the top of the shape, or the
    // ground) has the model less than a player's height over it with nothing in the shape between, at any length and
    // whichever way round it stands. The parts deep in the core (the generator, its exciter, the cylinders' lower
    // halves) are walled off down to the deck under them.
    static void hitboxKeepsPlayersOut(GameTestHelper helper) {
        for (int length : new int[] { NuclearTurbineLayout.MIN_LENGTH, 31, NuclearTurbineLayout.MAX_LENGTH }) {
            for (boolean frontHigh : new boolean[] { false, true }) {
                var shapes = net.zagdrath.arcforge.steam.NuclearTurbineShapes.of(NuclearTurbineLayout.of(length, frontHigh));
                int gaps = shapes.headroomGaps();
                if (gaps > 0) {
                    var worst = shapes.lastGaps.entrySet().stream().sorted((p, q) -> q.getValue() - p.getValue()).limit(25).toList();
                    net.zagdrath.arcforge.Arcforge.LOGGER.warn("Hitbox gaps (7x7x{} frontHigh {}): {}", length, frontHigh, worst);
                }
                helper.assertTrue(gaps == 0, "A 7x7x" + length + (frontHigh ? " (front high)" : "") + " can be walked into at " + gaps + " pixel columns");
            }
        }
        helper.succeed();
    }

    // The rotor and blades are built about the shaft their renderer turns them on (ModelMesh.rotorAxis): across it, the
    // rotor's box is centred on the axis, whichever way the turbine stands.
    static void rotorOnShaft(GameTestHelper helper) {
        for (boolean alongX : new boolean[] { false, true }) {
            for (boolean frontHigh : new boolean[] { false, true }) {
                NuclearTurbineMesh mesh = new NuclearTurbineMesh(NuclearTurbineLayout.of(27, frontHigh), alongX);
                float[] axis = mesh.rotorAxis();
                for (float[] part : new float[][] { mesh.buildRotor(), mesh.buildBlades(false), mesh.buildBlades(true) }) {
                    float[] lo = { Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE }, hi = { -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE };
                    for (int i = 0; i + 7 < part.length; i += 8) {
                        for (int k = 0; k < 3; k++) {
                            lo[k] = Math.min(lo[k], part[i + k]);
                            hi[k] = Math.max(hi[k], part[i + k]);
                        }
                    }
                    for (int k = 0; k < 3; k++) {
                        boolean along = Math.abs(axis[3 + k]) > 0.5F;
                        float middle = (lo[k] + hi[k]) / 2.0F;
                        if (!along && Math.abs(middle - axis[k]) > 0.02F) {
                            helper.fail((alongX ? "Along X" : "Along Z") + (frontHigh ? ", front high" : ", front low") + ": a turning part's middle is "
                                    + middle + " on axis " + k + ", the shaft at " + axis[k]);
                            return;
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    // The Wrench turns a formed turbine round: swapping its ends puts the generator (and the energy port under its cable
    // bus) at the other end, the hitbox turning with the model; moving its front puts the walkway on the other long side;
    // swapping the ends back puts every port back where it was.
    static void wrenchFlips(GameTestHelper helper) {
        BlockPos min = build(helper, NuclearTurbineLayout.MIN_LENGTH);
        double[] volume = new double[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    NuclearSteamTurbineBlockEntity turbine = turbine(helper, min);
                    ShellStructure.Shell shell = turbine.getShell();
                    helper.assertTrue(turbine.isFormed() && shell != null, "The turbine didn't form");
                    var before = new java.util.HashSet<>(MultiblockPorts.list(helper.getLevel(), turbine));
                    volume[0] = TurbineModelGameTests.collisionVolume(helper, shell);
                    Direction front = turbine.getFacing();
                    helper.assertTrue(turbine.flipEnds() != null && turbine.isGeneratorLow() && turbine.getFacing() == front, "flipEnds didn't swap the ends");
                    NuclearTurbineLayout layout = NuclearTurbineLayout.of(shell, front, true);
                    BlockPos energy = layout.energySpot(shell);
                    BlockPos middle = net.zagdrath.arcforge.steam.TurbineLayout.blockAt(shell, net.zagdrath.arcforge.steam.TurbineLayout.blockU(shell, energy),
                            shell.size(Direction.Axis.Y) / 2, NuclearTurbineLayout.WIDTH / 2);
                    helper.assertTrue(layout.partAt(shell, middle) == NuclearTurbineLayout.Part.GENERATOR, "The energy spot isn't under the generator: " + layout.partAt(shell, middle));
                    helper.assertTrue(shell.offset(energy, shell.axis()) < shell.length() / 2, "The generator didn't move to the low end: " + energy);
                    helper.assertTrue(MultiblockPorts.get(helper.getLevel(), energy, Direction.DOWN) == SideMode.ENERGY, "The energy port didn't follow the generator");
                    double after = TurbineModelGameTests.collisionVolume(helper, shell);
                    helper.assertTrue(Math.abs(after - volume[0]) < 0.05 * volume[0], "The hitbox didn't turn with the model: " + volume[0] + " -> " + after);
                    helper.assertTrue(turbine.flipFront() != null && turbine.getFacing() == front.getOpposite(), "flipFront didn't move the front");
                    helper.assertTrue(turbine.flipFront() != null && turbine.flipEnds() != null && !turbine.isGeneratorLow() && turbine.getFacing() == front,
                            "Flipping back didn't restore it");
                    var back = new java.util.HashSet<>(MultiblockPorts.list(helper.getLevel(), turbine));
                    helper.assertTrue(back.equals(before), "The ports didn't come back: " + before + " -> " + back);
                })
                .thenSucceed();
    }

}
