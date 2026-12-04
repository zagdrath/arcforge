/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.zagdrath.arcforge.chemistry.OreForm;
import net.zagdrath.arcforge.chemistry.OreSlurry;
import net.zagdrath.arcforge.recipe.ChemicalReactingRecipe;
import net.zagdrath.arcforge.recipe.ChemicalReactorInput;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.recipe.SiftingRecipe;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;

// The ore processing ladder (see OreSlurry, OreForm and tools/ore_ladder_gen.py): every ore's rungs chain into each
// other down to its product, and the yields from the top of each rung are 2x, 3x, 4x and 5x (an ore block of a material
// with a raw item counting as two).
public final class OreLadderGameTests {
    private OreLadderGameTests() {}

    private static ChemicalReactingRecipe react(GameTestHelper helper, ItemStack item, Fluid fluid, Fluid second) {
        return MachineRecipes.chemicalReacting(helper.getLevel(), new ChemicalReactorInput(item, FluidResource.of(fluid), 8_000,
                second == Fluids.EMPTY ? FluidResource.EMPTY : FluidResource.of(second), second == Fluids.EMPTY ? 0 : 8_000))
                .map(holder -> holder.value()).orElse(null);
    }

    // What an item and a fluid react into, and how many (0 if nothing or something else).
    private static int reactsInto(GameTestHelper helper, Item input, Fluid fluid, Item output) {
        ChemicalReactingRecipe recipe = react(helper, new ItemStack(input), fluid, Fluids.EMPTY);
        if (recipe == null || recipe.itemOutput().isEmpty() || !recipe.itemOutput().get().create().is(output)) {
            return 0;
        }
        return recipe.itemOutput().get().create().getCount();
    }

    // How much of a fluid an item and a fluid react into (0 if nothing or something else).
    private static int leachesInto(GameTestHelper helper, Item input, Fluid acid, Fluid output) {
        ChemicalReactingRecipe recipe = react(helper, new ItemStack(input), acid, Fluids.EMPTY);
        if (recipe == null || recipe.fluidOutput().isEmpty() || recipe.fluidOutput().get().fluid().value() != output) {
            return 0;
        }
        return recipe.fluidOutput().get().amount();
    }

    private static int crushesInto(GameTestHelper helper, Item input, Item output) {
        return MachineRecipes.crushing(helper.getLevel(), new ItemStack(input)).flatMap(holder -> holder.value().result())
                .map(result -> result.create()).filter(stack -> stack.is(output)).map(ItemStack::getCount).orElse(0);
    }

    // Every ore's rungs lead down to its product: Slurry crystallises into its Concentrate, that amalgamates, the
    // Amalgam retorts into its Clump and 90 mB of Mercury, the Clump crushes into its Grit (not an "ore" recipe, so no
    // Array multiplies it), and the Grit always sifts into the product, with one byproduct. Its Dirty Slurry washes
    // into its Slurry.
    static void everyOreHasItsLadder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Fluid mercury = ModFluids.MERCURY.get();
        for (OreSlurry ore : OreSlurry.values()) {
            Item concentrate = ore.item(OreForm.CONCENTRATE), amalgam = ore.item(OreForm.AMALGAM), clump = ore.item(OreForm.CLUMP),
                    grit = ore.item(OreForm.GRIT);
            ChemicalReactingRecipe washing = react(helper, ItemStack.EMPTY, ore.dirtyFluid(), Fluids.WATER);
            helper.assertTrue(washing != null && washing.fluidOutput().isPresent() && washing.fluidOutput().get().fluid().value() == ore.fluid()
                    && washing.fluidOutput().get().amount() == 100, ore.dirtyFluidName() + " doesn't wash into " + ore.fluidName());
            var crystallising = MachineRecipes.evaporating(level, FluidResource.of(ore.fluid()));
            helper.assertTrue(crystallising.isPresent() && crystallising.get().value().itemResult().map(result -> result.create().is(concentrate)).orElse(false),
                    ore.fluidName() + " doesn't crystallise into " + concentrate);
            helper.assertTrue(reactsInto(helper, concentrate, mercury, amalgam) == 1, concentrate + " doesn't amalgamate into 1 " + amalgam);
            var retorting = MachineRecipes.retorting(level, new ItemStack(amalgam));
            helper.assertTrue(retorting.isPresent() && retorting.get().value().result().create().is(clump)
                    && retorting.get().value().result().create().getCount() == 1, amalgam + " doesn't retort into 1 " + clump);
            helper.assertTrue(retorting.get().value().fluidOutput().create().getFluid() == mercury && retorting.get().value().fluidOutput().create().getAmount() == 90,
                    amalgam + " doesn't give 90 mB of Mercury back");
            helper.assertTrue(crushesInto(helper, clump, grit) == 1, clump + " doesn't crush into 1 " + grit);
            helper.assertTrue(!MachineRecipes.crushing(level, new ItemStack(clump)).orElseThrow().value().ore(), clump + " crushes as an ore");
            var sifting = MachineRecipes.sifting(level, new ItemStack(grit));
            helper.assertTrue(sifting.isPresent(), grit + " doesn't sift");
            SiftingRecipe.Output product = sifting.get().value().outputs().getFirst();
            helper.assertTrue(product.item().create().is(ore.dust()) && product.chance() == 1.0F, grit + " doesn't always sift into " + ore.dust());
            helper.assertTrue(sifting.get().value().outputs().size() == 2 && sifting.get().value().outputs().get(1).chance() < 1.0F,
                    grit + " has no byproduct");
        }
        helper.succeed();
    }

    // The yields from the top of each rung. Raw iron: 2 dust, 3 Clumps, 4 Amalgams, 500 mB of Dirty Slurry (5 Concentrates);
    // an iron ore block twice that and a raw block nine times. A gem ore is one unit: 2, 3, 4 and 500 mB from a
    // diamond ore, with Lapis' Grit sifting into 6. Nether gold ore and ancient debris are one unit too. Either acid
    // leaches.
    static void yields(GameTestHelper helper) {
        Fluid oxygen = ModFluids.OXYGEN.get(), mercury = ModFluids.MERCURY.get(), acid = ModFluids.SULFURIC_ACID.get();
        record Case(Item input, OreSlurry ore, int units) {}
        for (Case test : new Case[] {
                new Case(Items.RAW_IRON, OreSlurry.IRON, 1), new Case(Items.IRON_ORE, OreSlurry.IRON, 2),
                new Case(Items.DEEPSLATE_IRON_ORE, OreSlurry.IRON, 2), new Case(Items.RAW_IRON_BLOCK, OreSlurry.IRON, 9),
                new Case(ModItems.RAW_GALENA.get(), OreSlurry.LEAD, 1), new Case(ModItems.RAW_URANINITE.get(), OreSlurry.URANINITE, 1),
                new Case(ModItems.RAW_ARCITE.get(), OreSlurry.ARCITE, 1), new Case(ModItems.RAW_FLUORITE.get(), OreSlurry.FLUORITE, 1),
                new Case(ModItems.ROCK_SALT.get(), OreSlurry.SALT, 1), new Case(ModItems.RAW_SPODUMENE.get(), OreSlurry.SPODUMENE, 1),
                new Case(Items.DIAMOND_ORE, OreSlurry.DIAMOND, 1), new Case(Items.DEEPSLATE_EMERALD_ORE, OreSlurry.EMERALD, 1),
                new Case(Items.COAL_ORE, OreSlurry.COAL, 1), new Case(Items.NETHER_QUARTZ_ORE, OreSlurry.NETHER_QUARTZ, 1),
                new Case(ModItems.IOLITE_ORE.get(), OreSlurry.IOLITE, 1), new Case(Items.NETHER_GOLD_ORE, OreSlurry.GOLD, 1),
                new Case(Items.GOLD_ORE, OreSlurry.GOLD, 2), new Case(Items.ANCIENT_DEBRIS, OreSlurry.ANCIENT_DEBRIS, 1) }) {
            Item input = test.input();
            OreSlurry ore = test.ore();
            int units = test.units();
            helper.assertTrue(crushesInto(helper, input, ore.dust()) == 2 * units, input + " doesn't crush into " + 2 * units + " " + ore.dust());
            helper.assertTrue(reactsInto(helper, input, oxygen, ore.item(OreForm.CLUMP)) == 3 * units, input + " doesn't roast into " + 3 * units + " Clumps");
            helper.assertTrue(reactsInto(helper, input, mercury, ore.item(OreForm.AMALGAM)) == 4 * units,
                    input + " doesn't amalgamate into " + 4 * units + " Amalgams");
            helper.assertTrue(leachesInto(helper, input, acid, ore.dirtyFluid()) == 500 * units,
                    input + " doesn't leach into " + 500 * units + " mB of " + ore.dirtyFluidName());
            helper.assertTrue(leachesInto(helper, input, ModFluids.HYDROCHLORIC_ACID.get(), ore.dirtyFluid()) == 500 * units,
                    input + " doesn't leach in Hydrochloric Acid");
        }
        // The products that come several to a unit: 2 x 6 Lapis, 2 x 4 Redstone and 2 x 2 Sulfur from the crusher, and that
        // many to a Grit.
        record Several(Item ore, OreSlurry material, int unit) {}
        for (Several test : new Several[] { new Several(Items.LAPIS_ORE, OreSlurry.LAPIS, 6), new Several(Items.REDSTONE_ORE, OreSlurry.REDSTONE, 4),
                new Several(ModItems.NETHER_SULFUR_ORE.get(), OreSlurry.SULFUR, 2) }) {
            helper.assertTrue(crushesInto(helper, test.ore(), test.material().dust()) == 2 * test.unit(),
                    test.ore() + " doesn't crush into " + 2 * test.unit());
            int sifted = MachineRecipes.sifting(helper.getLevel(), new ItemStack(test.material().item(OreForm.GRIT)))
                    .map(holder -> holder.value().outputs().getFirst().item().create().getCount()).orElse(0);
            helper.assertTrue(sifted == test.unit(), test.material().item(OreForm.GRIT) + " sifts into " + sifted + ", not " + test.unit());
            helper.assertTrue(reactsInto(helper, test.ore(), oxygen, test.material().item(OreForm.CLUMP)) == 3, test.ore() + " doesn't roast into 3 Clumps");
        }
        // Roasting is a heated recipe; nothing else on the ladder is.
        ChemicalReactingRecipe roasting = react(helper, new ItemStack(Items.RAW_IRON), oxygen, Fluids.EMPTY);
        helper.assertTrue(roasting != null && roasting.isHeated() && roasting.minTemperature() == 400, "Roasting isn't heated to 400 C");
        // The old shortcuts are gone: a Slurry no longer precipitates straight into dust.
        helper.assertTrue(react(helper, ItemStack.EMPTY, OreSlurry.IRON.fluid(), Fluids.WATER) == null, "Iron Slurry still precipitates");
        helper.succeed();
    }
}
