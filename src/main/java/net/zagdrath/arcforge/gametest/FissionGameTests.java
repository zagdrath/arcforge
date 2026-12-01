/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.block.multiblock.VesselControllerBlock;
import net.zagdrath.arcforge.block.multiblock.VesselPart;
import net.zagdrath.arcforge.blockentity.multiblock.FissionReactorBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.HeavyWaterTowerBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamGeneratorBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.menu.multiblock.FissionReactorMenu;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.nuclear.Enrichment;
import net.zagdrath.arcforge.nuclear.FuelRod;
import net.zagdrath.arcforge.nuclear.RadiationField;
import net.zagdrath.arcforge.nuclear.ReactorSteam;
import net.zagdrath.arcforge.nuclear.reactor.CoreLattice;
import net.zagdrath.arcforge.nuclear.reactor.ReactorAutopilot;
import net.zagdrath.arcforge.nuclear.reactor.ReactorParams;
import net.zagdrath.arcforge.nuclear.reactor.ReactorSim;
import net.zagdrath.arcforge.nuclear.reactor.WholeMb;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModDataComponents;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.steam.FissionReactorMesh;
import net.zagdrath.arcforge.steam.SteamGrade;

// The Fission Reactor drop: the core physics on its own (k-effective with the rods out and in, the void and Doppler
// coefficients' signs for a water-moderated and a graphite core, burnup, xenon building after a SCRAM, decay heat);
// fuel fabrication keeping its enrichment (UF6 to UO2, sintering) and the Fuel Rod recipe; the reactor forming, hiding
// its inside, loading rods only while shut down and SCRAMming; the Steam Generator and the Heavy Water Tower working;
// Contaminated Steam in the turbines; and the reactor's model.
public final class FissionGameTests {
    private FissionGameTests() {}

    // --- The physics, on its own ---

    // A 5x5 lattice 7 cells tall, as the physics was calibrated on: '.' coolant, F fuel, A and B control rod banks, G
    // graphite.
    private static final String[] PWR = { "F.F.F", ".FAF.", "F.FBF", ".FAF.", "F.F.F" };
    private static final String[] GRAPHITE = { "FGFGF", "GFAFG", "FGBGF", "GFAFG", "FGFGF" };

    static ReactorSim core(String[] rows, double enrichment, ReactorSim.Mode mode) {
        int nz = rows.length, nx = rows[0].length(), ny = 7;
        CoreLattice lattice = new CoreLattice(nx, ny, nz);
        for (int y = 0; y < ny; y++) {
            for (int z = 0; z < nz; z++) {
                for (int x = 0; x < nx; x++) {
                    int i = lattice.index(x, y, z);
                    switch (rows[z].charAt(x)) {
                        case 'F' -> lattice.set(i, CoreLattice.Cell.FUEL, -1);
                        case 'A' -> lattice.set(i, CoreLattice.Cell.CONTROL, 0);
                        case 'B' -> lattice.set(i, CoreLattice.Cell.CONTROL, 1);
                        case 'G' -> lattice.set(i, CoreLattice.Cell.GRAPHITE, -1);
                        default -> {}
                    }
                }
            }
        }
        ReactorSim sim = new ReactorSim(ReactorParams.defaults(), lattice);
        for (int cell : sim.fuelCells()) {
            sim.setRod(cell, new ReactorSim.Rod(enrichment));
        }
        sim.coolantType = CoreLattice.Coolant.LIGHT_WATER;
        sim.mode = mode;
        sim.coolant = sim.coolantCapacity;
        return sim;
    }

    private static void banks(ReactorSim sim, double insertion) {
        Arrays.fill(sim.insertion, insertion);
        Arrays.fill(sim.target, insertion);
    }

    // Every tick the coolant it sent out comes back (an ideal Steam Generator or feedwater).
    private static void run(ReactorSim sim, int ticks) {
        for (int t = 0; t < ticks; t++) {
            sim.tick(1.0E9, 1.0E9);
            sim.coolant = Math.min(sim.coolantCapacity, sim.coolant + sim.hotLeg + sim.steamMade);
        }
    }

    // The bank insertion (all four together) at which a cold core is just critical, by halving.
    private static double critical(String[] rows, double enrichment) {
        double low = 0.0, high = 1.0;
        for (int i = 0; i < 12; i++) {
            double mid = (low + high) / 2.0;
            ReactorSim probe = core(rows, enrichment, ReactorSim.Mode.PRESSURIZED);
            banks(probe, mid);
            run(probe, 1);
            if (probe.k > 1.0) {
                low = mid;
            } else {
                high = mid;
            }
        }
        return (low + high) / 2.0;
    }

    // An operator holding power near goal: the banks follow the reactivity, a little positive below goal, negative
    // above.
    private static void hold(ReactorSim sim, double goal) {
        double want = 0.0003 * (1.0 - sim.power / goal);
        Arrays.fill(sim.target, Math.max(0.0, Math.min(1.0, sim.insertion[0] - (want - sim.rho) * 0.02)));
    }

    static void reactorPhysics(GameTestHelper helper) {
        // A 3% light-water core: supercritical with the rods out, well subcritical with them in.
        ReactorSim pwr = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        banks(pwr, 0.0);
        run(pwr, 1);
        double kOut = pwr.k;
        helper.assertTrue(kOut > 1.03 && kOut < 1.2, "Rods out k " + kOut);
        helper.assertTrue(pwr.dopplerCoefficient < 0.0, "Doppler isn't negative: " + pwr.dopplerCoefficient);
        helper.assertTrue(pwr.voidCoefficient < 0.0, "A water-moderated core's void coefficient isn't negative: " + pwr.voidCoefficient);
        banks(pwr, 1.0);
        run(pwr, 21);
        helper.assertTrue(pwr.k < 0.95, "Rods in k " + pwr.k);
        helper.assertTrue(pwr.isShutDown(), "Not shut down with every rod in");
        // A graphite-moderated, water-cooled core: boiling adds reactivity.
        ReactorSim rbmk = core(GRAPHITE, 0.03, ReactorSim.Mode.BOILING);
        banks(rbmk, 0.0);
        run(rbmk, 1);
        helper.assertTrue(rbmk.voidCoefficient > 0.0, "A graphite core's void coefficient isn't positive: " + rbmk.voidCoefficient);
        // Burnup: used-up fuel with its fission products is worth far less.
        ReactorSim spent = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        for (int cell : spent.fuelCells()) {
            ReactorSim.Rod rod = spent.rod(cell);
            rod.burnup = 0.6;
            rod.fissionProducts = 0.6;
            rod.enrichment *= 0.5;
        }
        banks(spent, 0.0);
        run(spent, 1);
        helper.assertTrue(spent.k < kOut - 0.1, "Burnt fuel k " + spent.k + " against fresh " + kOut);
        // At 15% power with the banks held near critical for three minutes, then a SCRAM: decay heat keeps coming and fades;
        // xenon keeps building from the iodine.
        ReactorSim hot = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        hot.trips.shortPeriod = false;
        hot.power = 0.15;
        hot.settlePrecursors();
        banks(hot, critical(PWR, 0.03));
        for (int t = 0; t < 20 * 60 * 3; t++) {
            run(hot, 1);
            hold(hot, 0.15);
        }
        helper.assertTrue(!hot.scrammed && hot.power > 0.01, "It didn't hold power: " + hot.power + ", " + hot.trip);
        hot.scram(ReactorSim.Trip.MANUAL);
        run(hot, 20);
        double xenon = hot.meanXenon, decay = hot.decayPower;
        helper.assertTrue(decay > 0.0, "No decay heat after the SCRAM");
        run(hot, 20 * 60 * 3);
        helper.assertTrue(hot.meanXenon > xenon, "Xenon didn't build after the SCRAM: " + xenon + " then " + hot.meanXenon);
        helper.assertTrue(hot.decayPower < decay && hot.decayPower > 0.0, "Decay heat didn't fade: " + decay + " then " + hot.decayPower);
        helper.assertTrue(hot.isShutDown(), "Not shut down after the SCRAM");
        helper.succeed();
    }

    // A core through a fuel cycle (rods lasting 10,000 full-power ticks at 5% here, so it runs in a moment): a rod lasts
    // in proportion to its enrichment, burns in proportion to the power it gives (a core at a quarter power reaches the
    // same burnup after the same energy, taking far longer), what builds up in it follows its burnup, and the banks have
    // to come out over the cycle as the fuel's reactivity goes.
    // The Reactor Autopilot takes a cold, shut-down core up to full power and holds it there without a trip, and one still
    // warm (at 1% power after a trip, its delayed neutrons with it) without a short period; with a plant that only takes
    // part of its heat it settles at what the plant takes, still without a trip.
    static void autopilot(GameTestHelper helper) {
        ReactorSim open = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        ReactorAutopilot pilot = steered(open, 1.0E9, 20 * 60 * 25);
        helper.assertTrue(!open.scrammed, "It tripped with the plant taking everything: " + open.trip);
        helper.assertTrue(open.power > 0.97 && open.power < 1.03 && pilot.state == ReactorAutopilot.State.HOLDING,
                "It didn't hold full power: " + open.power + ", " + pilot.state);
        ReactorSim warm = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        warm.power = 0.01;
        warm.settlePrecursors();
        pilot = steered(warm, 1.0E9, 20 * 60 * 25);
        helper.assertTrue(!warm.scrammed, "It tripped bringing a warm core up: " + warm.trip);
        helper.assertTrue(warm.power > 0.97, "It didn't bring a warm core to full power: " + warm.power + ", " + pilot.state);
        // A plant taking 3,000 mB/t of Hot Coolant: about 46% of this core's 6,533 at full power.
        ReactorSim limited = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        pilot = steered(limited, 3_000.0, 20 * 60 * 25);
        helper.assertTrue(!limited.scrammed, "It tripped with the plant taking part: " + limited.trip);
        helper.assertTrue(limited.power > 0.4 && limited.power < 0.6 && limited.flowRatio > 0.9,
                "It didn't settle at what the plant takes: " + limited.power + ", flow " + limited.flowRatio + ", " + pilot.state);
        // A Steam Generator short of feedwater: it takes all the Hot Coolant it's sent into its own tank but cools (and sends
        // back) only 800 mB/t, about 12% of this core's full flow. The core's own flow never falls short; the water just
        // doesn't come back, and the vessel would drain and trip on low coolant if it didn't watch its intake.
        ReactorSim fed = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        pilot = loop(fed, 800.0, 20 * 60 * 35);
        helper.assertTrue(!fed.scrammed, "It tripped with the generator short of feedwater: " + fed.trip);
        helper.assertTrue(fed.power > 0.05 && fed.power < 0.2 && fed.level() > 0.55,
                "It didn't settle at what the generator cools: " + fed.power + ", vessel " + fed.level() + ", " + pilot.state);
        helper.succeed();
    }

    // The core in a loop as the block entities run it: its 64,000 mB intake and Hot Leg, a Steam Generator taking up to
    // 108,000 mB of Hot Coolant into its own tank and cooling cools mB/t of it, and Arcforged conduits (12,800 mB/t)
    // between; the autopilot watches the reactor's tanks as the block entity does.
    private static ReactorAutopilot loop(ReactorSim sim, double cools, int ticks) {
        ReactorAutopilot pilot = new ReactorAutopilot();
        double tank = 64_000.0, generatorTank = 108_000.0, conduit = 12_800.0;
        double intake = tank, hotLeg = 0.0, generatorHot = 0.0, generatorCooled = 0.0;
        for (int t = 0; t < ticks && !sim.scrammed; t++) {
            pilot.watch(intake, tank, hotLeg, tank);
            pilot.steer(sim);
            double moved = Math.min(sim.coolantCapacity - sim.coolant, intake);
            sim.coolant += moved;
            intake -= moved;
            sim.tick(tank - hotLeg, 0.0);
            hotLeg += sim.hotLeg;
            pilot.sent(intake, hotLeg, sim.hotLeg);
            double sent = Math.min(Math.min(hotLeg, conduit), generatorTank - generatorHot);
            hotLeg -= sent;
            generatorHot += sent;
            double cooled = Math.min(Math.min(generatorHot, cools), generatorTank - generatorCooled);
            generatorHot -= cooled;
            generatorCooled += cooled;
            double back = Math.min(Math.min(generatorCooled, conduit), tank - intake);
            generatorCooled -= back;
            intake += back;
        }
        return pilot;
    }

    // A pressurized core's loop keeps its water: run as the block entities run it, with whole mB in every tank (the
    // reactor's Hot Leg filled through a WholeMb, as the block entity does) and a Steam Generator cooling all it gets, the
    // Autopilot taking it to full power over 25 minutes neither trips nor loses a mB. (Dropping the sim's fractions
    // instead lost about half a mB a tick, and a vessel drained until it tripped on low coolant.)
    static void coolantLoopKeepsItsWater(GameTestHelper helper) {
        ReactorSim sim = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        ReactorAutopilot pilot = new ReactorAutopilot();
        WholeMb carry = new WholeMb();
        int tank = 64_000, generatorTank = 108_000, conduit = 12_800;
        int intake = tank, hotLeg = 0, generatorHot = 0, generatorCooled = 0;
        double start = sim.coolant + intake, fractions = 0.0;
        for (int t = 0; t < 20 * 60 * 25 && !sim.scrammed; t++) {
            pilot.watch(intake, tank, hotLeg, tank);
            pilot.steer(sim);
            int moved = Math.min((int) Math.floor(sim.coolantCapacity - sim.coolant), intake);
            sim.coolant += moved;
            intake -= moved;
            sim.tick(tank - hotLeg, 0.0);
            fractions += sim.hotLeg - Math.floor(sim.hotLeg);
            hotLeg += carry.take(sim.hotLeg);
            pilot.sent(intake, hotLeg, sim.hotLeg);
            int sent = Math.min(Math.min(hotLeg, conduit), generatorTank - generatorHot);
            hotLeg -= sent;
            generatorHot += sent;
            int cooled = Math.min(generatorHot, generatorTank - generatorCooled);
            generatorHot -= cooled;
            generatorCooled += cooled;
            int back = Math.min(Math.min(generatorCooled, conduit), tank - intake);
            generatorCooled -= back;
            intake += back;
        }
        double now = sim.coolant + intake + hotLeg + generatorHot + generatorCooled + carry.left();
        helper.assertTrue(!sim.scrammed, "It tripped: " + sim.trip);
        helper.assertTrue(sim.power > 0.9 && sim.vented == 0.0, "It didn't run at full power: " + sim.power + ", vented " + sim.vented);
        helper.assertTrue(fractions > 1_000.0, "The sim sent only " + fractions + " mB in fractions: the test doesn't test the carry");
        helper.assertTrue(Math.abs(now - start) < 1.0, "The loop held " + start + " mB and now holds " + now);
        helper.succeed();
    }

    // A core run with the Autopilot steering it for ticks, the plant taking room mB of Hot Coolant a tick.
    private static ReactorAutopilot steered(ReactorSim sim, double room, int ticks) {
        ReactorAutopilot pilot = new ReactorAutopilot();
        for (int t = 0; t < ticks && !sim.scrammed; t++) {
            pilot.steer(sim);
            sim.tick(room, 1.0E9);
            sim.coolant = Math.min(sim.coolantCapacity, sim.coolant + sim.hotLeg + sim.steamMade);
        }
        return pilot;
    }

    static void fuelCycle(GameTestHelper helper) {
        ReactorParams p = ReactorParams.defaults();
        helper.assertTrue(Math.abs(new ReactorSim.Rod(0.05).life(p) - p.rodLifeTicks) < 1.0, "A 5% rod doesn't last rodLifeTicks");
        helper.assertTrue(Math.abs(new ReactorSim.Rod(0.09).life(p) / p.rodLifeTicks - 1.8) < 1.0E-9, "9% fuel doesn't last 1.8 times as long");
        helper.assertTrue(Math.abs(new ReactorSim.Rod(0.03).life(p) / p.rodLifeTicks - 0.6) < 1.0E-9, "3% fuel doesn't last 0.6 times as long");
        helper.assertTrue(Math.abs(FuelRod.fresh(9_000).lifeTicks() / FuelRod.fresh(5_000).lifeTicks() - 1.8) < 1.0E-6, "The item's life doesn't scale");
        helper.assertTrue(Math.abs(ArcforgeConfig.REACTOR_ROD_LIFE.getDefault() - p.rodLifeTicks) < 1.0, "The config's default rod life and the physics' disagree");
        // 3% rods (the test lattice's banks can only hold that much), lasting 6,000 full-power ticks; both runs give
        // 2,400 full-power ticks of energy, a mean burnup of 0.4.
        double life = 10_000.0, rodLife = life * 0.6;
        double[] half = cycle(life, 0.5, 2_400.0), quarter = cycle(life, 0.25, 2_400.0);
        // { mean burnup, energy (full-power ticks), worst gap to the burnup formulas, starting insertion, ending insertion, ticks }
        for (double[] run : new double[][] { half, quarter }) {
            helper.assertTrue(Math.abs(run[0] - run[1] / rodLife) < 0.01 * run[0], "Burnup " + run[0] + " isn't the energy given (" + run[1] / rodLife + ")");
            helper.assertTrue(run[2] < 1.0E-9, "What built up in a rod doesn't follow its burnup: off by " + run[2]);
            helper.assertTrue(run[4] < run[3] - 0.02, "The banks didn't come out over the cycle: " + run[3] + " to " + run[4]);
        }
        helper.assertTrue(half[0] > 0.35, "The cycle didn't burn the fuel: mean burnup " + half[0]);
        helper.assertTrue(Math.abs(quarter[0] - half[0]) < 0.02 * half[0], "The same energy at a quarter power burned " + quarter[0] + ", not " + half[0]);
        helper.assertTrue(quarter[5] > 1.5 * half[5], "A quarter power didn't burn the fuel slower: " + quarter[5] + " ticks against " + half[5]);
        helper.succeed();
    }

    // A 3% light-water core held near power until it has given so much energy (full-power ticks), its 5% rods lasting
    // life full-power ticks.
    private static double[] cycle(double life, double power, double energyGoal) {
        ReactorSim sim = core(PWR, 0.03, ReactorSim.Mode.PRESSURIZED);
        sim.p.rodLifeTicks = life;
        sim.trips.shortPeriod = false;
        sim.trips.highPower = false;
        sim.power = power;
        sim.settlePrecursors();
        banks(sim, critical(PWR, 0.03));
        double energy = 0.0, start = Double.NaN;
        int ticks = 0;
        while (energy < energyGoal && ticks < 200_000) {
            run(sim, 1);
            hold(sim, power);
            energy += sim.power;
            if (++ticks == 1_200) {
                start = sim.insertion[0];
            }
        }
        double burnup = 0.0, gap = 0.0;
        int[] cells = sim.fuelCells();
        for (int cell : cells) {
            ReactorSim.Rod rod = sim.rod(cell);
            burnup += rod.burnup;
            double pu = sim.p.plutoniumMade * Math.max(rod.enrichment, 0.0025) * rod.burnup * (1.0 - 0.4 * rod.burnup);
            gap = Math.max(gap, Math.max(Math.abs(rod.fissionProducts - rod.burnup), Math.abs(rod.plutonium - pu)));
        }
        return new double[] { burnup / cells.length, energy, gap, start, sim.insertion[0], ticks };
    }

    // The 20% cap holds for fuel too, and a fresh rod is far less radioactive than a spent one.
    static void fuelRods(GameTestHelper helper) {
        FuelRod fresh = FuelRod.fresh(5_000);
        helper.assertTrue(fresh.isFresh() && !fresh.isSpent() && fresh.enrichment() == 5_000, "A fresh rod is wrong: " + fresh);
        helper.assertTrue(FuelRod.fresh(90_000).enrichment() <= Enrichment.MAX_PCM, "A rod went over 20%");
        FuelRod spent = fresh.burnt(1.0F);
        helper.assertTrue(spent.isSpent() && spent.doseRate() > fresh.doseRate() * 100.0, "Spent " + spent.doseRate() + " against fresh " + fresh.doseRate());
        ItemStack rod = new ItemStack(ModItems.FUEL_ROD.get());
        rod.set(ModDataComponents.FUEL_ROD.get(), spent);
        helper.assertTrue(RadiationField.rate(rod) > RadiationField.rate(fresh(5_000)), "A spent rod isn't the stronger source");
        helper.succeed();
    }

    private static ItemStack fresh(int pcm) {
        ItemStack rod = new ItemStack(ModItems.FUEL_ROD.get());
        rod.set(ModDataComponents.FUEL_ROD.get(), FuelRod.fresh(pcm));
        return rod;
    }

    private static ItemStack assayed(net.minecraft.world.item.Item item, int pcm) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.U235_ASSAY.get(), pcm);
        return stack;
    }

    // UF6 + Steam + Hydrogen -> UO2 at the gas's assay; green pellets sinter into Fuel Pellets at theirs; eight pellets of
    // one assay round a Zircaloy Tube make a fresh rod at it, and mixed assays make nothing.
    static void fuelFabrication(GameTestHelper helper) {
        var level = helper.getLevel();
        var sinter = MachineRecipes.sintering(level, assayed(ModItems.GREEN_FUEL_PELLET.get(), 4_000));
        helper.assertTrue(sinter.isPresent(), "Green pellets don't sinter");
        ItemStack sintered = sinter.get().value().assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(
                assayed(ModItems.GREEN_FUEL_PELLET.get(), 4_000)));
        helper.assertTrue(sintered.is(ModItems.FUEL_PELLET.get()) && Enrichment.assay(sintered) == 4_000,
                "Sintering lost the assay: " + Enrichment.assay(sintered));
        helper.assertTrue(MachineRecipes.isSmeltingInput(level, assayed(ModItems.GREEN_FUEL_PELLET.get(), 4_000)),
                "The Induction Furnace won't take a green pellet");
        ItemStack tube = new ItemStack(ModItems.ZIRCALOY_TUBE.get());
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            grid.set(i, i == 4 ? tube : assayed(ModItems.FUEL_PELLET.get(), 3_000));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "No Fuel Rod recipe");
        ItemStack rod = recipe.get().value().assemble(input);
        helper.assertTrue(rod.is(ModItems.FUEL_ROD.get()) && FuelRod.of(rod).enrichment() == 3_000 && FuelRod.of(rod).isFresh(),
                "The rod is wrong: " + FuelRod.of(rod));
        grid.set(0, assayed(ModItems.FUEL_PELLET.get(), 5_000));
        CraftingInput mixed = CraftingInput.of(3, 3, grid);
        helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, mixed, level).isEmpty(), "Mixed assays made a rod");
        helper.succeed();
    }

    // --- The vessels in the world ---

    // A box of casing with the controller in the middle of the north wall's second row and inside(x, y, z) filling the
    // inside (null for air).
    private static BlockPos vessel(GameTestHelper helper, BlockPos min, int w, int h, int d, Block casing, Block controller,
            java.util.function.BiFunction<Integer, Integer, Block> insideByXZ) {
        BlockPos at = min.offset(w / 2, 1, 0);
        for (int y = 0; y < h; y++) {
            for (int z = 0; z < d; z++) {
                for (int x = 0; x < w; x++) {
                    BlockPos pos = min.offset(x, y, z);
                    boolean wall = x == 0 || y == 0 || z == 0 || x == w - 1 || y == h - 1 || z == d - 1;
                    if (pos.equals(at)) {
                        helper.setBlock(pos, controller.defaultBlockState().setValue(VesselControllerBlock.FACING, Direction.NORTH));
                    } else if (wall) {
                        helper.setBlock(pos, casing);
                    } else {
                        Block inside = insideByXZ.apply(x, z);
                        helper.setBlock(pos, inside != null ? inside : Blocks.AIR);
                    }
                }
            }
        }
        return at;
    }

    private static int fill(net.neoforged.neoforge.transfer.ResourceHandler<FluidResource> handler, FluidResource resource, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = handler.insert(resource, amount, tx);
            tx.commit();
            return inserted;
        }
    }

    // A 5x5x5 reactor: 24 Fuel Channels round a column of Control Rod Channels. It forms and hides its inside; it loads
    // rods while shut down, holds one back once a bank is withdrawn, takes it after a SCRAM, and a broken wall un-forms
    // it and shows the inside again.
    static void reactorForms(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        BlockPos controller = vessel(helper, min, 5, 5, 5, ModBlocks.REACTOR_CASING.get(), ModBlocks.REACTOR_CONTROLLER.get(),
                (x, z) -> x == 2 && z == 2 ? ModBlocks.CONTROL_ROD_CHANNEL.get() : ModBlocks.FUEL_CHANNEL.get());
        helper.setBlock(min.offset(1, 2, 0), ModBlocks.REACTOR_GLASS.get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    reactor.checkNow();
                    helper.assertTrue(reactor.isFormed(), "The 5x5x5 reactor didn't form");
                    helper.assertTrue(helper.getBlockState(min.offset(1, 2, 1)).getValue(VesselPart.FORMED), "The inside isn't hidden");
                    helper.assertTrue(helper.getBlockState(min.offset(1, 2, 0)).getValue(VesselPart.FORMED), "The glass isn't formed");
                    helper.assertTrue(reactor.canRefuel(), "A new reactor isn't shut down");
                    // 23 of the 24 fuel rods and the three control rods.
                    reactor.getItems().setStack(0, fresh(3_000).copyWithCount(23));
                    reactor.getItems().setStack(1, new ItemStack(ModItems.CONTROL_ROD.get(), 3));
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockEntity(controller, FissionReactorBlockEntity.class).rods().size() == 26,
                        helper.getBlockEntity(controller, FissionReactorBlockEntity.class).rods().size() + " rods in"))
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    helper.assertTrue(reactor.loadedFuel() == 23, reactor.loadedFuel() + " fuel rods");
                    reactor.setBankTarget(0, 50);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    helper.assertFalse(reactor.canRefuel(), "Still refuelling with a bank withdrawn");
                    reactor.getItems().setStack(0, fresh(3_000));
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    helper.assertTrue(reactor.loadedFuel() == 23, "A rod loaded while a bank was out");
                    FissionReactorMenu.apply(reactor, FissionReactorMenu.SCRAM);
                    helper.assertTrue(reactor.isScrammed(), "SCRAM didn't trip it");
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockEntity(controller, FissionReactorBlockEntity.class).loadedFuel() == 24,
                        "The last rod didn't load after the SCRAM"))
                .thenExecute(() -> helper.setBlock(min.offset(4, 2, 2), Blocks.STONE))
                .thenIdle(3)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    reactor.checkNow();
                    helper.assertFalse(reactor.isFormed(), "Still formed with a wall broken");
                    helper.assertFalse(helper.getBlockState(min.offset(1, 2, 1)).getValue(VesselPart.FORMED), "The inside is still hidden");
                })
                .thenSucceed();
    }

    // The control desk's bank buttons through the menu, as the server handles the client's button packet: bank A out 10%
    // sets its target and the rods follow; SCRAM drives them all in.
    @SuppressWarnings("removal")
    static void reactorButtons(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        BlockPos controller = vessel(helper, min, 5, 5, 5, ModBlocks.REACTOR_CASING.get(), ModBlocks.REACTOR_CONTROLLER.get(),
                (x, z) -> x == 2 && z == 2 ? ModBlocks.CONTROL_ROD_CHANNEL.get() : ModBlocks.FUEL_CHANNEL.get());
        net.minecraft.server.level.ServerPlayer player = TestFixtures.player(helper);
        BlockPos absolute = helper.absolutePos(controller.north());
        player.snapTo(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        FissionReactorMenu[] menu = new FissionReactorMenu[1];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    reactor.checkNow();
                    helper.assertTrue(reactor.isFormed(), "The reactor didn't form");
                    menu[0] = (FissionReactorMenu) reactor.createMenu(1, player.getInventory(), player);
                    helper.assertTrue(menu[0].stillValid(player), "The menu isn't valid for a player at the controller");
                    // What handleContainerButtonClick does; the mock connection can't take the ports payload its broadcast sends.
                    helper.assertTrue(menu[0].clickMenuButton(player, FissionReactorMenu.bankButton(0, false, true)), "The bank button wasn't taken");
                    helper.assertTrue(reactor.getBankTarget(0) == 90, "Bank A's target is " + reactor.getBankTarget(0) + ", expected 90");
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    FissionReactorBlockEntity reactor = helper.getBlockEntity(controller, FissionReactorBlockEntity.class);
                    helper.assertTrue(reactor.getBankInsertion(0) < 100, "Bank A didn't move: " + reactor.getBankInsertion(0));
                    helper.assertTrue(menu[0].target(0) < 0.95, "The menu still shows bank A's target at " + menu[0].target(0));
                    helper.assertTrue(menu[0].clickMenuButton(player, FissionReactorMenu.SCRAM), "SCRAM wasn't taken");
                    helper.assertTrue(reactor.isScrammed(), "SCRAM didn't trip it");
                })
                .thenSucceed();
    }

    // A 3x4x3 Steam Generator: Hot Coolant and feedwater in, High-Pressure Steam and cooled water out.
    static void steamGenerator(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        BlockPos controller = vessel(helper, min, 3, 4, 3, ModBlocks.STEAM_GENERATOR_CASING.get(), ModBlocks.STEAM_GENERATOR_CONTROLLER.get(),
                (x, z) -> ModBlocks.STEAM_GENERATOR_TUBES.get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    SteamGeneratorBlockEntity generator = helper.getBlockEntity(controller, SteamGeneratorBlockEntity.class);
                    generator.checkNow();
                    helper.assertTrue(generator.isFormed() && generator.getTubes() == 2, "It didn't form with two tubes: " + generator.getTubes());
                    helper.assertTrue(fill(generator.getHot(), FluidResource.of(ModFluids.HOT_COOLANT.get()), 2_000) > 0, "It refused Hot Coolant");
                    helper.assertTrue(fill(generator.getFeed(), FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), 4_000) > 0,
                            "It refused feedwater");
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockEntity(controller, SteamGeneratorBlockEntity.class).getSteam().getAmount() > 0,
                        "No steam yet"))
                .thenExecute(() -> {
                    SteamGeneratorBlockEntity generator = helper.getBlockEntity(controller, SteamGeneratorBlockEntity.class);
                    helper.assertTrue(generator.getSteam().getResource(0).is(ModFluids.HIGH_PRESSURE_STEAM.get()), "It made the wrong steam");
                    helper.assertTrue(generator.getCooled().getAmount() > 0 && generator.getCooled().getResource(0).is(net.minecraft.world.level.material.Fluids.WATER),
                            "The coolant didn't come back cooled");
                    // Every mB of Hot Coolant boils hotCoolantHeat / steamHeat mB of steam (60 / 6 = 10 at the defaults).
                    double perHot = ArcforgeConfig.REACTOR_HOT_COOLANT_HEAT.getAsDouble() / ArcforgeConfig.STEAM_GENERATOR_STEAM_HEAT.getAsDouble();
                    int cooled = generator.getCooled().getAmount(), steam = generator.getSteam().getAmount();
                    helper.assertTrue(Math.abs(steam - cooled * perHot) <= perHot, "Cooling " + cooled + " mB made " + steam + " mB of steam, not "
                            + cooled * perHot);
                    // Its steam is the boilers' High-Pressure grade, which a Superheater Array at 900 °C takes on to Superheated.
                    SteamGrade grade = SteamGrade.of(generator.getSteam().getResource(0));
                    helper.assertTrue(grade == SteamGrade.HIGH_PRESSURE && net.zagdrath.arcforge.blockentity.multiblock.SuperheaterArrayBlockEntity.target(grade,
                            net.zagdrath.arcforge.steam.BoilerPressure.SUPERHEATED, SteamGrade.SUPERHEATED.minCelsius()) == SteamGrade.SUPERHEATED,
                            "A Superheater Array won't take the Steam Generator's steam on to Superheated");
                })
                .thenSucceed();
    }

    // A 3x4x3 Heavy Water Tower with two Exchange Trays: Water, Hydrogen Sulfide, Steam and FE in, Heavy Water out.
    static void heavyWaterTower(GameTestHelper helper) {
        BlockPos min = new BlockPos(1, 1, 1);
        BlockPos controller = vessel(helper, min, 3, 4, 3, ModBlocks.HEAVY_WATER_TOWER_CASING.get(), ModBlocks.HEAVY_WATER_TOWER_CONTROLLER.get(),
                (x, z) -> ModBlocks.EXCHANGE_TRAY.get());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    HeavyWaterTowerBlockEntity tower = helper.getBlockEntity(controller, HeavyWaterTowerBlockEntity.class);
                    tower.checkNow();
                    helper.assertTrue(tower.isFormed() && tower.getTrays() == 2, "It didn't form with two trays: " + tower.getTrays());
                    List<FluidResource> fluids = new ArrayList<>(List.of(FluidResource.of(net.minecraft.world.level.material.Fluids.WATER),
                            FluidResource.of(ModFluids.HYDROGEN_SULFIDE.get()), FluidResource.of(ModFluids.STEAM.get())));
                    for (int i = 0; i < 3; i++) {
                        helper.assertTrue(fill(tower.getInput(i), fluids.get(i), 4_000) > 0, "It refused " + fluids.get(i));
                    }
                    CrushingGameTests.charge(tower.getEnergy(), 100_000);
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockEntity(controller, HeavyWaterTowerBlockEntity.class).getOutput().getAmount() > 0,
                        "No Heavy Water yet"))
                .thenExecute(() -> helper.assertTrue(helper.getBlockEntity(controller, HeavyWaterTowerBlockEntity.class).getOutput().getResource(0)
                        .is(ModFluids.HEAVY_WATER.get()), "It made the wrong fluid"))
                .thenSucceed();
    }

    // A boiling core's steam runs the turbines as High-Pressure Steam, and is radioactive where plain steam isn't; it spends
    // as much heat on each mB as the Steam Generator does on High-Pressure Steam, so both make as much FE from a core's heat.
    static void contaminatedSteam(GameTestHelper helper) {
        helper.assertTrue(ReactorParams.defaults().boilingHeat == 6.0
                && ArcforgeConfig.REACTOR_BOILING_HEAT.getAsDouble() == ArcforgeConfig.STEAM_GENERATOR_STEAM_HEAT.getAsDouble(),
                "A boiling core spends " + ArcforgeConfig.REACTOR_BOILING_HEAT.getAsDouble() + " HU a mB, the Steam Generator "
                        + ArcforgeConfig.STEAM_GENERATOR_STEAM_HEAT.getAsDouble());
        FluidResource steam = FluidResource.of(ModFluids.CONTAMINATED_STEAM.get());
        helper.assertTrue(ReactorSteam.isContaminated(steam) && ReactorSteam.isTurbineSteam(steam), "Turbines won't take Contaminated Steam");
        helper.assertTrue(ReactorSteam.turbineGrade(steam) == SteamGrade.HIGH_PRESSURE, "It isn't High-Pressure grade");
        helper.assertTrue(!ReactorSteam.isContaminated(FluidResource.of(ModFluids.HIGH_PRESSURE_STEAM.get())), "Plain steam counts as contaminated");
        helper.assertTrue(RadiationField.rate(ModFluids.CONTAMINATED_STEAM.get()) > 0.0 && RadiationField.rate(ModFluids.HIGH_PRESSURE_STEAM.get()) == 0.0,
                "Contaminated Steam's radioactivity is wrong");
        helper.succeed();
    }

    // The reactor's model: a vessel with its drive housings, a viewport for each pane of glass in the side walls, whose
    // Cherenkov glow is a list of its own (drawn only while running), and none without glass.
    static void reactorModel(GameTestHelper helper) {
        ModelFrame frame = ModelFrame.toward(Direction.SOUTH, 5, 6, 5);
        float[][] bare = new FissionReactorMesh(frame, List.of(), 2, 1).buildStatic(List.of());
        helper.assertTrue(bare[0].length > 0 && bare[3].length == 0, "A reactor without glass has a glow");
        float[][] glazed = new FissionReactorMesh(frame, List.of(new FissionReactorMesh.Viewport(0, 2, 2), new FissionReactorMesh.Viewport(4, 3, 2)), 2, 1)
                .buildStatic(List.of());
        helper.assertTrue(glazed[3].length > 0, "No Cherenkov glow for the viewports");
        helper.assertTrue(glazed[0].length > bare[0].length, "The viewports added nothing");
        helper.succeed();
    }
}
