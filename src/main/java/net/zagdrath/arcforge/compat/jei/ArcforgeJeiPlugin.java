/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.compat.jei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.client.ItemInfoTooltips;
import net.zagdrath.arcforge.client.screen.machine.FermenterScreen;
import net.zagdrath.arcforge.heat.BurnerFuel;
import net.zagdrath.arcforge.machine.EngineFuel;
import net.zagdrath.arcforge.multiblock.MultiblockBlueprints;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.recipe.RefiningProcess;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModDataComponents;
import net.zagdrath.arcforge.registry.ModDataMaps;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;
import net.zagdrath.arcforge.registry.ModRecipes;
import net.zagdrath.arcforge.steam.SteamGrade;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.zagdrath.arcforge.client.handbook.RecipeLinks;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.zagdrath.arcforge.client.screen.multiblock.MetalPressingArrayScreen;
import net.zagdrath.arcforge.client.screen.multiblock.ChemicalReactorArrayScreen;
import net.zagdrath.arcforge.client.screen.multiblock.InductionFurnaceArrayScreen;
import net.zagdrath.arcforge.client.screen.multiblock.ArcCrushingArrayScreen;
import net.zagdrath.arcforge.client.screen.multiblock.CarbonizerScreen;
import net.zagdrath.arcforge.client.screen.multiblock.ArcforgeFurnaceScreen;
import net.zagdrath.arcforge.client.screen.machine.FuelBurnerScreen;
import net.zagdrath.arcforge.client.screen.machine.MetalPressScreen;
import net.zagdrath.arcforge.client.screen.machine.InfuserScreen;
import net.zagdrath.arcforge.client.screen.machine.InductionFurnaceScreen;
import net.zagdrath.arcforge.client.screen.machine.FiberizerScreen;
import net.zagdrath.arcforge.client.screen.machine.ElectrolyzerScreen;
import net.zagdrath.arcforge.client.screen.machine.ChemicalReactorScreen;
import net.zagdrath.arcforge.client.screen.machine.AssemblerScreen;
import net.zagdrath.arcforge.client.screen.machine.ArcMelterScreen;
import net.zagdrath.arcforge.client.screen.machine.ArcCrusherScreen;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import net.zagdrath.arcforge.recipe.ArcforgedUpgradeRecipe;

// JEI support (only loaded when JEI is installed): a category for each Arcforge machine's recipes, steam
// grades and burner fuels, a step-by-step build viewer for every multiblock, and each item's description
// as its JEI information page.
@JeiPlugin
public class ArcforgeJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    // Sheathed conduits are their own ingredients, one per colour, listed after the plain ones.
    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        ModItems.allConduits().forEach(conduit -> registration.registerFromDataComponentTypes(conduit.get(), ModDataComponents.CONDUIT_COLOR.get()));
    }

    @Override
    public void registerExtraIngredients(mezz.jei.api.registration.IExtraIngredientRegistration registration) {
        // Colored conduits are registered items in the creative tab and are indexed by JEI directly.
    }

    // The Arcforged gear upgrades are their own smithing recipe class (they take two Arcforged Alloy for the Hammer and
    // Excavator), which JEI's smithing category only shows with an extension.
    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getSmithingCategory().addExtension(ArcforgedUpgradeRecipe.class, new ISmithingCategoryExtension<ArcforgedUpgradeRecipe>() {
            @Override
            public <T extends IIngredientAcceptor<T>> void setTemplate(ArcforgedUpgradeRecipe recipe, T acceptor) {
                recipe.templateIngredient().ifPresent(acceptor::add);
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setBase(ArcforgedUpgradeRecipe recipe, T acceptor) {
                acceptor.add(recipe.baseIngredient());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setAddition(ArcforgedUpgradeRecipe recipe, T acceptor) {
                recipe.additionIngredient().ifPresent(addition -> acceptor.addItemStacks(
                        addition.items().map(item -> new ItemStack(item, recipe.additionCount())).toList()));
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setOutput(ArcforgedUpgradeRecipe recipe, T acceptor) {
                acceptor.add(recipe.result());
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new MachineCategories.Crushing(gui),
                new MachineCategories.Fiberizing(gui),
                new MachineCategories.Infusing(gui),
                new MachineCategories.Pressing(gui),
                new MachineCategories.Carbonizing(gui),
                new MachineCategories.Melting(gui),
                new MachineCategories.Fermenting(gui),
                new MachineCategories.Culturing(gui),
                new MachineCategories.Milling(gui),
                new MachineCategories.OilPressing(gui),
                new MachineCategories.SeedExtracting(gui),
                new MachineCategories.Drying(gui),
                new MachineCategories.HydrothermalCarbonizing(gui),
                new MachineCategories.TreeCutting(gui),
                new MachineCategories.Sifting(gui),
                new MachineCategories.DiamondPressing(gui),
                new MachineCategories.Irradiating(gui),
                new MachineCategories.CarbonReclaiming(gui),
                new MachineCategories.Gasifying(gui),
                new MachineCategories.FischerTropsch(gui),
                new MachineCategories.Refining(gui, RefiningProcess.CRACKING),
                MachineCategories.Refining.hydrocracking(gui),
                new MachineCategories.Refining(gui, RefiningProcess.REFORMING),
                new MachineCategories.Refining(gui, RefiningProcess.COKING),
                new MachineCategories.Refining(gui, RefiningProcess.BLENDING),
                new MachineCategories.Refining(gui, RefiningProcess.HYDROTREATING),
                new MachineCategories.Refining(gui, RefiningProcess.SULFUR_RECOVERY),
                new MachineCategories.Refining(gui, RefiningProcess.STEAM_REFORMING),
                new MachineCategories.Refining(gui, RefiningProcess.STEAM_CRACKING),
                new MachineCategories.Vulcanizing(gui),
                new MachineCategories.ResinTap(gui),
                new MachineCategories.AirSeparating(gui),
                new MachineCategories.Synthesizing(gui),
                new MachineCategories.Digesting(gui),
                new MachineCategories.Cloche(gui),
                new MachineCategories.Greenhouse(gui),
                new MachineCategories.ConduitDyeingCategory(gui),
                new MachineCategories.ChemicalReacting(gui),
                new MachineCategories.Electrolyzing(gui),
                new MachineCategories.Evaporating(gui),
                new MachineCategories.ArcforgeSmelting(gui),
                new MachineCategories.Recycling(gui),
                new MachineCategories.Distilling(gui),
                new MachineCategories.OilDeposits(gui),
                new MachineCategories.GasWells(gui),
                new MachineCategories.OilDrilling(gui),
                new MachineCategories.Steam(gui),
                new MachineCategories.Superheating(gui),
                new MachineCategories.Condensing(gui),
                new MachineCategories.BurnerFuels(gui),
                new MachineCategories.GasTurbineFuels(gui),
                new MachineCategories.EngineFuels(gui),
                new MachineCategories.Enriching(gui),
                new MachineCategories.Sintering(gui),
                new MachineCategories.Retorting(gui),
                new MachineCategories.IsotopeExchanging(gui),
                new MachineCategories.Fission(gui),
                new MachineCategories.SteamGenerating(gui),
                new MachineCategories.HeatRecovery(gui),
                new MachineCategories.Compacting(gui),
                new MachineCategories.Vitrifying(gui),
                new MachineCategories.Reprocessing(gui),
                new MachineCategories.BatteryComponents(gui),
                new MachineCategories.ElectricEnchanting(gui),
                new FusionCategories.LithiumEnriching(gui),
                new FusionCategories.TritiumExtracting(gui),
                new FusionCategories.CryogenicDistilling(gui),
                new FusionCategories.Liquefying(gui),
                new FusionCategories.FusionFuels(gui),
                new FusionCategories.ExhaustSeparating(gui),
                new MultiblockCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(MachineCategories.Crushing.TYPE, recipes(ModRecipes.CRUSHING.get()));
        registration.addRecipes(MachineCategories.Fiberizing.TYPE, recipes(ModRecipes.FIBERIZING.get()));
        registration.addRecipes(MachineCategories.Infusing.TYPE, recipes(ModRecipes.INFUSING.get()));
        registration.addRecipes(MachineCategories.Pressing.TYPE, recipes(ModRecipes.PRESSING.get()));
        registration.addRecipes(MachineCategories.Carbonizing.TYPE, recipes(ModRecipes.CARBONIZING.get()));
        registration.addRecipes(MachineCategories.Melting.TYPE, recipes(ModRecipes.MELTING.get()));
        registration.addRecipes(MachineCategories.Fermenting.TYPE, recipes(ModRecipes.FERMENTING.get()));
        registration.addRecipes(MachineCategories.Culturing.TYPE, recipes(ModRecipes.CULTURING.get()));
        registration.addRecipes(MachineCategories.Milling.TYPE, recipes(ModRecipes.MILLING.get()));
        registration.addRecipes(MachineCategories.OilPressing.TYPE, recipes(ModRecipes.OIL_PRESSING.get()));
        registration.addRecipes(MachineCategories.SeedExtracting.TYPE, recipes(ModRecipes.SEED_EXTRACTING.get()));
        registration.addRecipes(MachineCategories.Drying.TYPE, recipes(ModRecipes.DRYING.get()));
        registration.addRecipes(MachineCategories.HydrothermalCarbonizing.TYPE, recipes(ModRecipes.HYDROTHERMAL_CARBONIZING.get()));
        registration.addRecipes(MachineCategories.Sifting.TYPE, recipes(ModRecipes.SIFTING.get()));
        registration.addRecipes(MachineCategories.DiamondPressing.TYPE, recipes(ModRecipes.DIAMOND_PRESSING.get()));
        registration.addRecipes(MachineCategories.Irradiating.TYPE, recipes(ModRecipes.IRRADIATING.get()));
        registration.addRecipes(MachineCategories.CarbonReclaiming.TYPE, recipes(ModRecipes.CARBON_RECLAIMING.get()));
        registration.addRecipes(MachineCategories.Gasifying.TYPE, recipes(ModRecipes.GASIFYING.get()));
        registration.addRecipes(MachineCategories.FischerTropsch.TYPE, recipes(ModRecipes.FISCHER_TROPSCH.get()));
        for (RefiningProcess process : RefiningProcess.values()) {
            for (RecipeHolder<net.zagdrath.arcforge.recipe.RefiningRecipe> holder : recipes(process.type())) {
                registration.addRecipes(MachineCategories.Refining.typeOf(holder.value()), List.of(holder));
            }
        }
        // Every sapling; its log and leaves found by name (oak_sapling: oak_log, oak_leaves), where they exist.
        List<MachineCategories.TreeCuttingRecipe> trees = new ArrayList<>();
        BuiltInRegistries.ITEM.listElements().forEach(holder -> {
            Item sapling = holder.value();
            if (!new ItemStack(sapling).is(net.minecraft.tags.ItemTags.SAPLINGS)) {
                return;
            }
            Identifier id = holder.key().identifier();
            String stem = id.getPath().endsWith("_sapling") ? id.getPath().substring(0, id.getPath().length() - "_sapling".length()) : id.getPath();
            trees.add(new MachineCategories.TreeCuttingRecipe(sapling, named(id.getNamespace(), stem + "_log"), named(id.getNamespace(), stem + "_leaves")));
        });
        registration.addRecipes(MachineCategories.TreeCutting.TYPE, trees);
        registration.addRecipes(MachineCategories.Vulcanizing.TYPE, recipes(ModRecipes.VULCANIZING.get()));
        registration.addRecipes(MachineCategories.ResinTap.TYPE, MachineCategories.ResinTapping.all());
        registration.addRecipes(MachineCategories.AirSeparating.TYPE, recipes(ModRecipes.AIR_SEPARATING.get()));
        registration.addRecipes(MachineCategories.Synthesizing.TYPE, recipes(ModRecipes.SYNTHESIZING.get()));
        registration.addRecipes(MachineCategories.Digesting.TYPE, recipes(ModRecipes.DIGESTING.get()));
        registration.addRecipes(MachineCategories.Cloche.TYPE, recipes(ModRecipes.CLOCHE.get()));
        registration.addRecipes(MachineCategories.Greenhouse.TYPE, MachineCategories.Greenhouse.plantings(recipes(ModRecipes.CLOCHE.get())));
        registration.addRecipes(MachineCategories.ConduitDyeingCategory.TYPE,
                ModItems.allConduits().stream().map(conduit -> new MachineCategories.ConduitDyeing(conduit.get())).toList());
        registration.addRecipes(MachineCategories.ChemicalReacting.TYPE, recipes(ModRecipes.CHEMICAL_REACTING.get()));
        registration.addRecipes(MachineCategories.Electrolyzing.TYPE, recipes(ModRecipes.ELECTROLYZING.get()));
        registration.addRecipes(MachineCategories.Evaporating.TYPE, recipes(ModRecipes.EVAPORATING.get()));
        registration.addRecipes(MachineCategories.ArcforgeSmelting.TYPE, recipes(ModRecipes.ARCFORGE_SMELTING.get()));
        registration.addRecipes(MachineCategories.Recycling.TYPE, recipes(ModRecipes.RECYCLING.get()));
        registration.addRecipes(MachineCategories.Distilling.TYPE, recipes(ModRecipes.DISTILLING.get()).stream()
                .flatMap(holder -> MachineCategories.DistillingPage.of(holder).stream()).toList());
        registration.addRecipes(MachineCategories.GasWells.TYPE, List.of(new MachineCategories.GasWellPage()));
        registration.addRecipes(MachineCategories.OilDeposits.TYPE,
                java.util.Arrays.stream(net.zagdrath.arcforge.oil.DepositKind.values()).map(MachineCategories.DepositPage::new).toList());
        registration.addRecipes(MachineCategories.OilDrilling.TYPE, List.of(new MachineCategories.DrillingPage(64)));
        registration.addRecipes(MachineCategories.Steam.TYPE, List.of(SteamGrade.values()).stream().map(MachineCategories.SteamRecipe::new).toList());
        registration.addRecipes(MachineCategories.Superheating.TYPE, MachineCategories.SuperheatingRecipe.all());
        registration.addRecipes(MachineCategories.Condensing.TYPE, List.of(new MachineCategories.CondensingRecipe()));

        List<MachineCategories.BurnerFuelRecipe> fuels = new ArrayList<>();
        BuiltInRegistries.FLUID.listElements().forEach(holder -> {
            BurnerFuel fuel = holder.getData(ModDataMaps.BURNER_FUELS);
            if (fuel != null && holder.value().isSource(holder.value().defaultFluidState())) {
                fuels.add(new MachineCategories.BurnerFuelRecipe(holder.value(), fuel));
            }
        });
        registration.addRecipes(MachineCategories.BurnerFuels.TYPE, fuels);
        registration.addRecipes(MachineCategories.GasTurbineFuels.TYPE, fuels.stream().filter(fuel -> fuel.fuel().gasTurbine()).toList());
        List<MachineCategories.EngineFuelRecipe> engineFuels = new ArrayList<>();
        BuiltInRegistries.FLUID.listElements().forEach(holder -> {
            EngineFuel fuel = holder.getData(ModDataMaps.ENGINE_FUELS);
            if (fuel != null && holder.value().isSource(holder.value().defaultFluidState())) {
                engineFuels.add(new MachineCategories.EngineFuelRecipe(holder.value(), fuel));
            }
        });
        registration.addRecipes(MachineCategories.EngineFuels.TYPE, engineFuels);
        // The Gas Centrifuge Cascade's enrichment at a few common targets (3%, 5% and 20%, low-enriched fuel).
        registration.addRecipes(MachineCategories.Sintering.TYPE, recipes(ModRecipes.SINTERING.get()));
        registration.addRecipes(MachineCategories.Retorting.TYPE, recipes(ModRecipes.RETORTING.get()));
        registration.addRecipes(MachineCategories.IsotopeExchanging.TYPE, recipes(ModRecipes.ISOTOPE_EXCHANGING.get()));
        // Fuel Rods at a few common enrichments (natural, 3%, 5% and 20%), and the Steam Generator's two coolants.
        registration.addRecipes(MachineCategories.Fission.TYPE, List.of(new MachineCategories.FissionRecipe(net.zagdrath.arcforge.nuclear.Enrichment.NATURAL_PCM),
                new MachineCategories.FissionRecipe(3_000), new MachineCategories.FissionRecipe(5_000),
                new MachineCategories.FissionRecipe(net.zagdrath.arcforge.nuclear.Enrichment.MAX_PCM),
                new MachineCategories.FissionRecipe(ModItems.MOX_FUEL_ROD.get(), net.zagdrath.arcforge.nuclear.FuelRod.of(new net.minecraft.world.item.ItemStack(ModItems.MOX_FUEL_ROD.get()))),
                new MachineCategories.FissionRecipe(ModItems.THORIUM_BLANKET_ROD.get(),
                        net.zagdrath.arcforge.nuclear.FuelRod.of(new net.minecraft.world.item.ItemStack(ModItems.THORIUM_BLANKET_ROD.get()))),
                new MachineCategories.FissionRecipe(ModItems.U233_FUEL_ROD.get(), net.zagdrath.arcforge.nuclear.FuelRod.of(new net.minecraft.world.item.ItemStack(ModItems.U233_FUEL_ROD.get())))));
        registration.addRecipes(MachineCategories.HeatRecovery.TYPE, List.of(
                new MachineCategories.HeatRecoveryRecipe(625, "jei.arcforge.heat_recovery.natural_gas"),
                new MachineCategories.HeatRecoveryRecipe(700, "jei.arcforge.heat_recovery.hydrogen"),
                new MachineCategories.HeatRecoveryRecipe(950, "jei.arcforge.heat_recovery.duct_fired")));
        registration.addRecipes(MachineCategories.SteamGenerating.TYPE, List.of(
                new MachineCategories.SteamGeneratingRecipe(ModFluids.HOT_COOLANT.get(), net.minecraft.world.level.material.Fluids.WATER),
                new MachineCategories.SteamGeneratingRecipe(ModFluids.HOT_HEAVY_WATER.get(), ModFluids.HEAVY_WATER.get()),
                new MachineCategories.SteamGeneratingRecipe(ModFluids.HOT_LEAD_BISMUTH.get(), ModFluids.LEAD_BISMUTH.get(), ModFluids.SUPERHEATED_STEAM.get()),
                new MachineCategories.SteamGeneratingRecipe(ModFluids.HOT_FUEL_SALT.get(), ModFluids.FUEL_SALT.get()),
                new MachineCategories.SteamGeneratingRecipe(ModFluids.HOT_LEAD_LITHIUM.get(), ModFluids.LEAD_LITHIUM.get(), ModFluids.HIGH_PRESSURE_STEAM.get())));
        registration.addRecipes(MachineCategories.Compacting.TYPE, recipes(ModRecipes.COMPACTING.get()));
        registration.addRecipes(MachineCategories.Vitrifying.TYPE, recipes(ModRecipes.VITRIFYING.get()));
        registration.addRecipes(MachineCategories.Reprocessing.TYPE, recipes(ModRecipes.REPROCESSING.get()));
        registration.addRecipes(MachineCategories.Enriching.TYPE, List.of(new MachineCategories.EnrichmentRecipe(3_000),
                new MachineCategories.EnrichmentRecipe(5_000), new MachineCategories.EnrichmentRecipe(net.zagdrath.arcforge.nuclear.Enrichment.MAX_PCM),
                // Depleted UF6 re-enriched: default tails (0.25%) fed back with the tails set to the lowest, 0.1%.
                new MachineCategories.EnrichmentRecipe(5_000, net.zagdrath.arcforge.nuclear.Enrichment.DEFAULT_TAILS_PCM,
                        net.zagdrath.arcforge.nuclear.Enrichment.MIN_TAILS_PCM, true)));
        List<MachineCategories.BatteryComponentRecipe> batteryParts = new ArrayList<>();
        for (net.zagdrath.arcforge.conduit.ConduitTier tier : net.zagdrath.arcforge.conduit.ConduitTier.STANDARD) {
            batteryParts.add(new MachineCategories.BatteryComponentRecipe(ModBlocks.lithiumCell(tier).get().asItem(), tier, true));
        }
        for (net.zagdrath.arcforge.conduit.ConduitTier tier : net.zagdrath.arcforge.conduit.ConduitTier.STANDARD) {
            batteryParts.add(new MachineCategories.BatteryComponentRecipe(ModBlocks.powerRegulator(tier).get().asItem(), tier, false));
        }
        registration.addRecipes(MachineCategories.BatteryComponents.TYPE, batteryParts);

        // The Electric Enchanter: each enchantment it offers, taken to its top level on a Book.
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(MachineCategories.ElectricEnchanting.TYPE, net.zagdrath.arcforge.blockentity.machine.ElectricEnchanterBlockEntity
                    .candidates(level.registryAccess(), ItemStack.EMPTY, net.zagdrath.arcforge.config.ArcforgeConfig.ENCHANTER_ALLOW_TREASURE.getAsBoolean()).stream()
                    .map(enchantment -> new MachineCategories.EnchantingRecipe(enchantment, enchantment.value().getMaxLevel())).toList());
        }

        // The fusion tier.
        registration.addRecipes(FusionCategories.LithiumEnriching.TYPE, recipes(ModRecipes.LITHIUM_ENRICHING.get()));
        registration.addRecipes(FusionCategories.TritiumExtracting.TYPE, recipes(ModRecipes.TRITIUM_EXTRACTING.get()));
        registration.addRecipes(FusionCategories.CryogenicDistilling.TYPE, recipes(ModRecipes.CRYOGENIC_DISTILLING.get()));
        registration.addRecipes(FusionCategories.Liquefying.TYPE, recipes(ModRecipes.LIQUEFYING.get()));
        registration.addRecipes(FusionCategories.FusionFuels.TYPE, FusionCategories.FusionFuel.all());
        registration.addRecipes(FusionCategories.ExhaustSeparating.TYPE, List.of(new FusionCategories.ExhaustSeparation()));

        registration.addRecipes(MultiblockCategory.TYPE, MultiblockBlueprints.all().stream().map(MultiblockCategory.Build::new).toList());

        // Slimeballs are vanilla, so their page names the ways Arcforge makes them.
        registration.addItemStackInfo(new ItemStack(net.minecraft.world.item.Items.SLIME_BALL), Component.translatable("jei.arcforge.info.slime_ball"));

        // Every item's description as its information page.
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            String key = Arcforge.MODID.equals(id.getNamespace()) ? ItemInfoTooltips.descriptionKey(id.getPath()) : null;
            if (key != null) {
                registration.addItemStackInfo(new ItemStack(item), Component.translatable(key));
            }
        }
    }

    // The item with this id, or EMPTY.
    private static ItemStack named(String namespace, String path) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(namespace, path)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    // The recipes of a type the server sent.
    private static <I extends RecipeInput, R extends Recipe<I>> List<RecipeHolder<R>> recipes(RecipeType<R> type) {
        return List.copyOf(MachineRecipes.clientRecipes().byType(type));
    }

    // The Engineer's Handbook opens an item's recipes here.
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        RecipeLinks.setViewer(stack -> runtime.getRecipesGui().show(
                runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack)));
    }

    @Override
    public void onRuntimeUnavailable() {
        RecipeLinks.setViewer(null);
    }

    // Clicking a machine's progress arrow shows everything it makes (positions from each screen's layout; arrows
    // are 21x15). The three-lane arrays get one per lane, and the Fuel Burner's flame shows its fuels.
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // Drag-and-drop from JEI onto ghost slots.
        registration.addGhostIngredientHandler(net.zagdrath.arcforge.client.screen.conduit.ConduitFilterScreen.class, new GhostSlotHandler<>());
        registration.addGhostIngredientHandler(net.zagdrath.arcforge.client.screen.machine.ArcQuarryConfigScreen.class, new GhostSlotHandler<>());
        registration.addGhostIngredientHandler(AssemblerScreen.class, new GhostSlotHandler<>());
        registration.addRecipeClickArea(ArcCrusherScreen.class, 67, 35, ARROW_W, ARROW_H, MachineCategories.Crushing.TYPE);
        registration.addRecipeClickArea(ArcMelterScreen.class, 67, 35, ARROW_W, ARROW_H, MachineCategories.Melting.TYPE);
        registration.addRecipeClickArea(FermenterScreen.class, 66, 35, ARROW_W, ARROW_H, MachineCategories.Fermenting.TYPE,
                MachineCategories.Culturing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.OilPressScreen.class, 67, 35, ARROW_W, ARROW_H, MachineCategories.OilPressing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.SeedExtractorScreen.class, 67, 35, ARROW_W, ARROW_H,
                MachineCategories.SeedExtracting.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.GrainDryerScreen.class, 68, 35, ARROW_W, ARROW_H, MachineCategories.Drying.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.HydrothermalCarbonizerScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.HydrothermalCarbonizing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.VulcanizerScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.Vulcanizing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.SifterScreen.class, 78, 35, ARROW_W, ARROW_H,
                MachineCategories.Sifting.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.DiamondPressScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.DiamondPressing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.ElectronBeamAcceleratorScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.Irradiating.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.CarbonReclaimerScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.CarbonReclaiming.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.GasifierScreen.class, 68, 35, ARROW_W, ARROW_H,
                MachineCategories.Gasifying.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.FischerTropschReactorScreen.class, 64, 35, ARROW_W, ARROW_H,
                MachineCategories.FischerTropsch.TYPE);
        // The refining machines share a screen: its arrow shows every process.
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.RefiningScreen.class, 64, 35, ARROW_W, ARROW_H,
                MachineCategories.Refining.type(RefiningProcess.CRACKING), MachineCategories.Refining.HYDROCRACKING,
                MachineCategories.Refining.type(RefiningProcess.REFORMING),
                MachineCategories.Refining.type(RefiningProcess.COKING), MachineCategories.Refining.type(RefiningProcess.BLENDING),
                MachineCategories.Refining.type(RefiningProcess.HYDROTREATING), MachineCategories.Refining.type(RefiningProcess.SULFUR_RECOVERY),
                MachineCategories.Refining.type(RefiningProcess.STEAM_REFORMING), MachineCategories.Refining.type(RefiningProcess.STEAM_CRACKING));
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.multiblock.DieselGeneratorScreen.class, 31, 50, 114, 7,
                MachineCategories.EngineFuels.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.AirSeparatorScreen.class, 114, 35, ARROW_W, ARROW_H,
                MachineCategories.AirSeparating.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.HaberReactorScreen.class, 81, 35, ARROW_W, ARROW_H,
                MachineCategories.Synthesizing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.multiblock.ThermalEvaporatorScreen.class, 28, 27, ARROW_W, ARROW_H,
                MachineCategories.Evaporating.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.multiblock.BiogasDigesterScreen.class, 52, 27, ARROW_W, ARROW_H,
                MachineCategories.Digesting.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.ClocheScreen.class, 72, 30, ARROW_W, ARROW_H, MachineCategories.Cloche.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.multiblock.GreenhouseScreen.class, 76, 50, 36, 10, MachineCategories.Greenhouse.TYPE);
        registration.addRecipeClickArea(AssemblerScreen.class, 88, 35, ARROW_W, ARROW_H, RecipeTypes.CRAFTING);
        registration.addRecipeClickArea(ChemicalReactorScreen.class, 90, 35, ARROW_W, ARROW_H, MachineCategories.ChemicalReacting.TYPE);
        for (int lane = 0; lane < 3; lane++) {
            registration.addRecipeClickArea(ChemicalReactorArrayScreen.class, 90, 75 + lane * 18, ARROW_W, ARROW_H, MachineCategories.ChemicalReacting.TYPE);
        }
        registration.addRecipeClickArea(ElectrolyzerScreen.class, 98, 35, ARROW_W, ARROW_H, MachineCategories.Electrolyzing.TYPE);
        registration.addRecipeClickArea(FiberizerScreen.class, 68, 35, ARROW_W, ARROW_H, MachineCategories.Fiberizing.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.fusion.LithiumIsotopeSeparatorScreen.class, 78, 35, ARROW_W, ARROW_H,
                FusionCategories.LithiumEnriching.TYPE);
        registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.fusion.TritiumExtractionUnitScreen.class, 68, 35, ARROW_W, ARROW_H,
                FusionCategories.TritiumExtracting.TYPE);
        registration.addRecipeClickArea(InductionFurnaceScreen.class, 78, 35, ARROW_W, ARROW_H, RecipeTypes.SMELTING);
        registration.addRecipeClickArea(InfuserScreen.class, 96, 35, ARROW_W, ARROW_H, MachineCategories.Infusing.TYPE);
        registration.addRecipeClickArea(MetalPressScreen.class, 78, 35, ARROW_W, ARROW_H, MachineCategories.Pressing.TYPE);
        registration.addRecipeClickArea(ArcforgeFurnaceScreen.class, 84, 24, ARROW_W, ARROW_H, MachineCategories.ArcforgeSmelting.TYPE);
        for (int lane = 0; lane < net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.multiblock.ArcforgeFurnaceArrayScreen.class, 88,
                    net.zagdrath.arcforge.menu.multiblock.ArcforgeFurnaceArrayMenu.laneY(lane) + 1, ARROW_W, ARROW_H, MachineCategories.ArcforgeSmelting.TYPE,
                    MachineCategories.Recycling.TYPE);
        }
        registration.addRecipeClickArea(CarbonizerScreen.class, 52, 24, ARROW_W, ARROW_H, MachineCategories.Carbonizing.TYPE);
        registration.addRecipeClickArea(FuelBurnerScreen.class, 127, 52, 14, 14, MachineCategories.BurnerFuels.TYPE);
        for (int lane = 0; lane < 3; lane++) {
            int y = 20 + lane * 18;
            registration.addRecipeClickArea(ArcCrushingArrayScreen.class, 52, y, ARROW_W, ARROW_H, MachineCategories.Crushing.TYPE);
            registration.addRecipeClickArea(InductionFurnaceArrayScreen.class, 54, y, ARROW_W, ARROW_H, RecipeTypes.SMELTING);
            registration.addRecipeClickArea(MetalPressingArrayScreen.class, 68, y, ARROW_W, ARROW_H, MachineCategories.Pressing.TYPE);
            registration.addRecipeClickArea(net.zagdrath.arcforge.client.screen.machine.MillScreen.class, 52, y, ARROW_W, ARROW_H, MachineCategories.Milling.TYPE);
        }
    }

    private static final int ARROW_W = 21, ARROW_H = 15;

    // JEI's + on a crafting recipe fills an open Assembler's pattern.
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new AssemblerTransferHandler(), RecipeTypes.CRAFTING);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(RecipeTypes.CRAFTING, ModBlocks.ASSEMBLER.get());
        registration.addCraftingStation(MachineCategories.Crushing.TYPE, ModBlocks.ARC_CRUSHER.get(), ModBlocks.ARC_CRUSHING_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Fiberizing.TYPE, ModBlocks.FIBERIZER.get());
        registration.addCraftingStation(MachineCategories.Infusing.TYPE, ModBlocks.INFUSER.get());
        registration.addCraftingStation(MachineCategories.Pressing.TYPE, ModBlocks.METAL_PRESS.get(), ModBlocks.METAL_PRESSING_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Carbonizing.TYPE, ModBlocks.CARBONIZER.get());
        registration.addCraftingStation(MachineCategories.Melting.TYPE, ModBlocks.ARC_MELTER.get());
        registration.addCraftingStation(MachineCategories.Fermenting.TYPE, ModBlocks.FERMENTER.get());
        registration.addCraftingStation(MachineCategories.Culturing.TYPE, ModBlocks.FERMENTER.get());
        registration.addCraftingStation(MachineCategories.Milling.TYPE, ModBlocks.MILLSTONE.get(), ModBlocks.MILL.get());
        registration.addCraftingStation(MachineCategories.OilPressing.TYPE, ModBlocks.OIL_PRESS.get());
        registration.addCraftingStation(MachineCategories.SeedExtracting.TYPE, ModBlocks.SEED_EXTRACTOR.get());
        registration.addCraftingStation(MachineCategories.Drying.TYPE, ModBlocks.GRAIN_DRYER.get());
        registration.addCraftingStation(MachineCategories.HydrothermalCarbonizing.TYPE, ModBlocks.HYDROTHERMAL_CARBONIZER.get());
        registration.addCraftingStation(MachineCategories.TreeCutting.TYPE, ModBlocks.TREE_CUTTER.get());
        registration.addCraftingStation(MachineCategories.Sifting.TYPE, ModBlocks.SIFTER.get());
        registration.addCraftingStation(MachineCategories.DiamondPressing.TYPE, ModBlocks.DIAMOND_PRESS.get());
        registration.addCraftingStation(MachineCategories.Irradiating.TYPE, ModBlocks.ELECTRON_BEAM_ACCELERATOR.get());
        registration.addCraftingStation(MachineCategories.CarbonReclaiming.TYPE, ModBlocks.CARBON_RECLAIMER.get());
        registration.addCraftingStation(MachineCategories.Gasifying.TYPE, ModBlocks.GASIFIER.get());
        registration.addCraftingStation(MachineCategories.FischerTropsch.TYPE, ModBlocks.FISCHER_TROPSCH_REACTOR.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.CRACKING), ModBlocks.CRACKING_UNIT_CONTROLLER.get(),
                ModBlocks.CRACKING_UNIT_CASING.get(), ModItems.CRACKING_CATALYST.get());
        registration.addCraftingStation(MachineCategories.Refining.HYDROCRACKING, ModBlocks.CRACKING_UNIT_CONTROLLER.get(),
                ModBlocks.CRACKING_UNIT_CASING.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.REFORMING), ModBlocks.CATALYTIC_REFORMER.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.COKING), ModBlocks.COKER.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.BLENDING), ModBlocks.LUBRICANT_BLENDER.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.HYDROTREATING), ModBlocks.HYDROTREATER.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.SULFUR_RECOVERY), ModBlocks.SULFUR_RECOVERY_UNIT.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.STEAM_REFORMING), ModBlocks.STEAM_METHANE_REFORMER.get());
        registration.addCraftingStation(MachineCategories.Refining.type(RefiningProcess.STEAM_CRACKING), ModBlocks.STEAM_CRACKER_CONTROLLER.get(),
                ModBlocks.STEAM_CRACKER_CASING.get());
        registration.addCraftingStation(MachineCategories.EngineFuels.TYPE, ModBlocks.DIESEL_GENERATOR_CONTROLLER.get(), ModBlocks.DIESEL_GENERATOR_CASING.get());
        registration.addCraftingStation(MachineCategories.Enriching.TYPE, ModBlocks.CENTRIFUGE_CASCADE_CONTROLLER.get(), ModBlocks.CENTRIFUGE_CASCADE_CASING.get(),
                ModBlocks.GAS_CENTRIFUGE.get());
        registration.addCraftingStation(MachineCategories.Sintering.TYPE, ModBlocks.INDUCTION_FURNACE.get(), ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Retorting.TYPE, ModBlocks.INDUCTION_FURNACE.get());
        registration.addCraftingStation(MachineCategories.Retorting.TYPE, ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.IsotopeExchanging.TYPE, ModBlocks.HEAVY_WATER_TOWER_CONTROLLER.get(),
                ModBlocks.HEAVY_WATER_TOWER_CASING.get(), ModBlocks.EXCHANGE_TRAY.get());
        registration.addCraftingStation(MachineCategories.Fission.TYPE, ModBlocks.REACTOR_CONTROLLER.get(), ModBlocks.REACTOR_CASING.get(),
                ModBlocks.FUEL_CHANNEL.get());
        registration.addCraftingStation(MachineCategories.HeatRecovery.TYPE, ModBlocks.HRSG_CASING.get(), ModBlocks.HRSG_TUBE_BANK.get(),
                ModBlocks.DUCT_BURNER.get());
        registration.addCraftingStation(MachineCategories.SteamGenerating.TYPE, ModBlocks.STEAM_GENERATOR_CONTROLLER.get(), ModBlocks.STEAM_GENERATOR_CASING.get(),
                ModBlocks.STEAM_GENERATOR_TUBES.get());
        registration.addCraftingStation(MachineCategories.Compacting.TYPE, ModBlocks.WASTE_COMPACTOR.get());
        registration.addCraftingStation(MachineCategories.Vitrifying.TYPE, ModBlocks.VITRIFICATION_PLANT.get());
        registration.addCraftingStation(MachineCategories.Reprocessing.TYPE, ModBlocks.PUREX_CONTROLLER.get(), ModBlocks.HOT_CELL_CASING.get(),
                ModBlocks.HOT_CELL_WINDOW.get());
        registration.addCraftingStation(MachineCategories.Vulcanizing.TYPE, ModBlocks.VULCANIZER.get());
        registration.addCraftingStation(FusionCategories.LithiumEnriching.TYPE, ModBlocks.LITHIUM_ISOTOPE_SEPARATOR.get());
        registration.addCraftingStation(FusionCategories.TritiumExtracting.TYPE, ModBlocks.TRITIUM_EXTRACTION_UNIT.get());
        registration.addCraftingStation(FusionCategories.CryogenicDistilling.TYPE, ModBlocks.CRYOGENIC_COLUMN_CONTROLLER.get(),
                ModBlocks.CRYOGENIC_COLUMN_CASING.get());
        registration.addCraftingStation(FusionCategories.Liquefying.TYPE, ModBlocks.CRYOGENIC_PLANT_CONTROLLER.get(), ModBlocks.CRYOGENIC_PLANT_CASING.get());
        registration.addCraftingStation(FusionCategories.FusionFuels.TYPE, ModBlocks.FUSION_REACTOR_CONTROLLER.get(), ModBlocks.PELLET_INJECTOR.get(),
                ModBlocks.GAS_PUFF_VALVE.get());
        registration.addCraftingStation(FusionCategories.ExhaustSeparating.TYPE, ModBlocks.TRITIUM_PLANT_CONTROLLER.get(), ModBlocks.TRITIUM_PLANT_CASING.get(),
                ModBlocks.CRYOPUMP.get());
        registration.addCraftingStation(MachineCategories.ResinTap.TYPE, ModBlocks.RESIN_TAP.get());
        registration.addCraftingStation(MachineCategories.AirSeparating.TYPE, ModBlocks.AIR_SEPARATOR.get());
        registration.addCraftingStation(MachineCategories.Synthesizing.TYPE, ModBlocks.HABER_REACTOR.get());
        registration.addCraftingStation(MachineCategories.Digesting.TYPE, ModBlocks.BIOGAS_DIGESTER_CONTROLLER.get(), ModBlocks.DIGESTER_CASING.get());
        registration.addCraftingStation(MachineCategories.Cloche.TYPE, ModBlocks.GLASS_CLOCHE.get(), ModBlocks.GROW_CHAMBER.get(), ModBlocks.HYDROPONIC_CELL.get());
        registration.addCraftingStation(MachineCategories.Greenhouse.TYPE, ModBlocks.GREENHOUSE_CONTROLLER.get(), ModBlocks.PLANTING_BED.get());
        registration.addCraftingStation(MachineCategories.ConduitDyeingCategory.TYPE, net.minecraft.world.level.block.Blocks.CRAFTING_TABLE);
        registration.addCraftingStation(MachineCategories.ChemicalReacting.TYPE, ModBlocks.CHEMICAL_REACTOR.get(), ModBlocks.CHEMICAL_REACTOR_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Electrolyzing.TYPE, ModBlocks.ELECTROLYZER.get(), ModBlocks.ELECTROLYZING_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Evaporating.TYPE, ModBlocks.THERMAL_EVAPORATOR_CONTROLLER.get(),
                ModBlocks.THERMAL_EVAPORATOR_CASING.get());
        registration.addCraftingStation(MachineCategories.ArcforgeSmelting.TYPE, ModBlocks.ARCFORGE_FURNACE_PORT.get(),
                ModBlocks.ARCFORGE_FURNACE_BRICKS.get(), ModBlocks.ARCFORGE_FURNACE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Recycling.TYPE, ModBlocks.ARCFORGE_FURNACE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Steam.TYPE, ModBlocks.STEAM_BOILER_ARRAY_CASING.get(), ModBlocks.STEAM_TURBINE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.Superheating.TYPE, ModBlocks.SUPERHEATER_ARRAY_CASING.get());
        // The turbine makes the Exhaust Steam the condenser takes.
        registration.addCraftingStation(MachineCategories.Condensing.TYPE, ModBlocks.CONDENSER_ARRAY_CASING.get(), ModBlocks.STEAM_TURBINE_ARRAY_CASING.get(),
                ModBlocks.NUCLEAR_TURBINE_CASING.get());
        registration.addCraftingStation(MachineCategories.BurnerFuels.TYPE, ModBlocks.FUEL_BURNER.get(), ModBlocks.FIREBOX_ARRAY_CONTROLLER.get());
        registration.addCraftingStation(MachineCategories.GasTurbineFuels.TYPE, ModBlocks.GAS_TURBINE_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.ElectricEnchanting.TYPE, ModBlocks.ELECTRIC_ENCHANTER.get());
        registration.addCraftingStation(MachineCategories.BatteryComponents.TYPE, ModBlocks.BATTERY_ARRAY_CONTROLLER.get(), ModBlocks.BATTERY_ARRAY_CASING.get());
        registration.addCraftingStation(MachineCategories.OilDeposits.TYPE, ModItems.SEISMIC_SURVEY_TOOL.get(), ModBlocks.PUMPJACK_CONTROLLER.get(),
                ModBlocks.OIL_DERRICK_CONTROLLER.get());
        registration.addCraftingStation(MachineCategories.GasWells.TYPE, ModBlocks.GAS_WELLHEAD.get(), ModItems.SEISMIC_SURVEY_TOOL.get());
        registration.addCraftingStation(MachineCategories.OilDrilling.TYPE, ModBlocks.OIL_DERRICK_CONTROLLER.get(), ModBlocks.DERRICK_CASING.get(),
                ModBlocks.DERRICK_FRAME.get());
        registration.addCraftingStation(MachineCategories.Distilling.TYPE, ModBlocks.DISTILLATION_ARRAY_CONTROLLER.get(),
                ModBlocks.DISTILLATION_ARRAY_CASING.get(), ModBlocks.TRAY_LEVEL_CASING.get());
        registration.addCraftingStation(RecipeTypes.SMELTING, ModBlocks.INDUCTION_FURNACE.get(), ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get());
        // They cook blast furnace recipes too (what has no furnace recipe, see MachineRecipes.inductionCooking).
        registration.addCraftingStation(RecipeTypes.BLASTING, ModBlocks.INDUCTION_FURNACE.get(), ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get());
        // The Compost Bin takes what a composter takes, at the same chances (the minecraft:compostable component).
        registration.addCraftingStation(RecipeTypes.COMPOSTING, ModBlocks.COMPOST_BIN.get());
        registration.addCraftingStation(RecipeTypes.COMPOSTING, ModBlocks.ELECTRIC_COMPOSTER.get());
        List<ItemLike> multiblockBlocks = new ArrayList<>();
        for (MultiblockBlueprints.Blueprint blueprint : MultiblockBlueprints.all()) {
            for (Item item : blueprint.bill().keySet()) {
                if (!multiblockBlocks.contains(item)) {
                    multiblockBlocks.add(item);
                }
            }
        }
        registration.addCraftingStation(MultiblockCategory.TYPE, multiblockBlocks.toArray(ItemLike[]::new));
    }
}
