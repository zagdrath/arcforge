/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.recipe.AirSeparatingRecipe;
import net.zagdrath.arcforge.recipe.ArcforgeSmeltingRecipe;
import net.zagdrath.arcforge.recipe.ArcforgedUpgradeRecipe;
import net.zagdrath.arcforge.recipe.CarbonizingRecipe;
import net.zagdrath.arcforge.recipe.ChemicalReactingRecipe;
import net.zagdrath.arcforge.recipe.ConduitDyeingRecipe;
import net.zagdrath.arcforge.recipe.CrushingRecipe;
import net.zagdrath.arcforge.recipe.DigestingRecipe;
import net.zagdrath.arcforge.recipe.DistillingRecipe;
import net.zagdrath.arcforge.recipe.ElectrolyzingRecipe;
import net.zagdrath.arcforge.recipe.EvaporatingRecipe;
import net.zagdrath.arcforge.recipe.CulturingRecipe;
import net.zagdrath.arcforge.recipe.FermentingRecipe;
import net.zagdrath.arcforge.recipe.FiberizingRecipe;
import net.zagdrath.arcforge.recipe.InfusingRecipe;
import net.zagdrath.arcforge.recipe.VulcanizingRecipe;
import net.zagdrath.arcforge.recipe.JetpackPlatingRecipe;
import net.zagdrath.arcforge.recipe.MeltingRecipe;
import net.zagdrath.arcforge.recipe.PressingRecipe;
import net.zagdrath.arcforge.recipe.DryingRecipe;
import net.zagdrath.arcforge.recipe.SeedExtractingRecipe;
import net.zagdrath.arcforge.recipe.OilPressingRecipe;
import net.zagdrath.arcforge.recipe.MillingRecipe;
import net.zagdrath.arcforge.recipe.SynthesizingRecipe;
import net.zagdrath.arcforge.recipe.TierUpgradeRecipe;
import net.zagdrath.arcforge.recipe.ClocheRecipe;

// Data-driven machine recipes: data/<namespace>/recipe/*.json with type arcforge:carbonizing,
// arcforge:arcforge_smelting, arcforge:chemical_reacting, arcforge:crushing, arcforge:distilling, arcforge:electrolyzing, arcforge:fiberizing, arcforge:infusing, arcforge:melting, arcforge:pressing, and the farm processing
// arcforge:milling, arcforge:oil_pressing, arcforge:seed_extracting and arcforge:drying, and the farm chemistry
// arcforge:air_separating, arcforge:synthesizing and arcforge:digesting. All are synced to clients so GUI slots know what they accept,
// as are vanilla smelting recipes (for the Induction Furnaces).
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Arcforge.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Arcforge.MODID);
    public static final DeferredRegister<RecipeBookCategory> RECIPE_BOOK_CATEGORIES = DeferredRegister.create(Registries.RECIPE_BOOK_CATEGORY, Arcforge.MODID);

    public static final Supplier<RecipeType<CarbonizingRecipe>> CARBONIZING = RECIPE_TYPES.register("carbonizing",
            () -> RecipeType.simple(id("carbonizing")));
    public static final Supplier<RecipeType<ArcforgeSmeltingRecipe>> ARCFORGE_SMELTING = RECIPE_TYPES.register("arcforge_smelting",
            () -> RecipeType.simple(id("arcforge_smelting")));
    // Worn metal gear melted back down in the Arcforge Furnace Array (see RecyclingRecipe).
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RecyclingRecipe>> RECYCLING = RECIPE_TYPES.register("recycling",
            () -> RecipeType.simple(id("recycling")));
    public static final Supplier<RecipeType<ChemicalReactingRecipe>> CHEMICAL_REACTING = RECIPE_TYPES.register("chemical_reacting",
            () -> RecipeType.simple(id("chemical_reacting")));
    public static final Supplier<RecipeType<CrushingRecipe>> CRUSHING = RECIPE_TYPES.register("crushing",
            () -> RecipeType.simple(id("crushing")));
    public static final Supplier<RecipeType<DistillingRecipe>> DISTILLING = RECIPE_TYPES.register("distilling",
            () -> RecipeType.simple(id("distilling")));
    public static final Supplier<RecipeType<ElectrolyzingRecipe>> ELECTROLYZING = RECIPE_TYPES.register("electrolyzing",
            () -> RecipeType.simple(id("electrolyzing")));
    // The nuclear tier: sintering in the Induction Furnace, and the Heavy Water Tower's isotope exchange.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.SinteringRecipe>> SINTERING = RECIPE_TYPES.register("sintering",
            () -> RecipeType.simple(id("sintering")));
    // The mercury line: retorting amalgams in the Induction Furnace.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RetortingRecipe>> RETORTING = RECIPE_TYPES.register("retorting",
            () -> RecipeType.simple(id("retorting")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.IsotopeExchangingRecipe>> ISOTOPE_EXCHANGING = RECIPE_TYPES.register(
            "isotope_exchanging", () -> RecipeType.simple(id("isotope_exchanging")));
    // Waste and reprocessing: the Waste Compactor, the Vitrification Plant and the PUREX Plant.
    // The fusion tier's machines.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.LithiumEnrichingRecipe>> LITHIUM_ENRICHING = RECIPE_TYPES.register("lithium_enriching",
            () -> RecipeType.simple(id("lithium_enriching")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.TritiumExtractingRecipe>> TRITIUM_EXTRACTING = RECIPE_TYPES.register("tritium_extracting",
            () -> RecipeType.simple(id("tritium_extracting")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.CryogenicDistillingRecipe>> CRYOGENIC_DISTILLING = RECIPE_TYPES.register("cryogenic_distilling",
            () -> RecipeType.simple(id("cryogenic_distilling")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.LiquefyingRecipe>> LIQUEFYING = RECIPE_TYPES.register("liquefying",
            () -> RecipeType.simple(id("liquefying")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.CompactingRecipe>> COMPACTING = RECIPE_TYPES.register("compacting",
            () -> RecipeType.simple(id("compacting")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.VitrifyingRecipe>> VITRIFYING = RECIPE_TYPES.register("vitrifying",
            () -> RecipeType.simple(id("vitrifying")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.ReprocessingRecipe>> REPROCESSING = RECIPE_TYPES.register("reprocessing",
            () -> RecipeType.simple(id("reprocessing")));
    public static final Supplier<RecipeType<FiberizingRecipe>> FIBERIZING = RECIPE_TYPES.register("fiberizing",
            () -> RecipeType.simple(id("fiberizing")));
    public static final Supplier<RecipeType<InfusingRecipe>> INFUSING = RECIPE_TYPES.register("infusing",
            () -> RecipeType.simple(id("infusing")));
    public static final Supplier<RecipeType<MeltingRecipe>> MELTING = RECIPE_TYPES.register("melting",
            () -> RecipeType.simple(id("melting")));
    public static final Supplier<RecipeType<FermentingRecipe>> FERMENTING = RECIPE_TYPES.register("fermenting",
            () -> RecipeType.simple(id("fermenting")));
    public static final Supplier<RecipeType<CulturingRecipe>> CULTURING = RECIPE_TYPES.register("culturing",
            () -> RecipeType.simple(id("culturing")));
    public static final Supplier<RecipeType<PressingRecipe>> PRESSING = RECIPE_TYPES.register("pressing",
            () -> RecipeType.simple(id("pressing")));
    // Farm processing: the Millstone and Mill, the Oil Press, the Seed Extractor and the Grain Dryer.
    public static final Supplier<RecipeType<MillingRecipe>> MILLING = RECIPE_TYPES.register("milling",
            () -> RecipeType.simple(id("milling")));
    public static final Supplier<RecipeType<OilPressingRecipe>> OIL_PRESSING = RECIPE_TYPES.register("oil_pressing",
            () -> RecipeType.simple(id("oil_pressing")));
    public static final Supplier<RecipeType<SeedExtractingRecipe>> SEED_EXTRACTING = RECIPE_TYPES.register("seed_extracting",
            () -> RecipeType.simple(id("seed_extracting")));
    public static final Supplier<RecipeType<DryingRecipe>> DRYING = RECIPE_TYPES.register("drying",
            () -> RecipeType.simple(id("drying")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.HydrothermalCarbonizingRecipe>> HYDROTHERMAL_CARBONIZING =
            RECIPE_TYPES.register("hydrothermal_carbonizing", () -> RecipeType.simple(id("hydrothermal_carbonizing")));
    // Carbon capture: the Carbon Reclaimer, the Gasifier and the Fischer-Tropsch Reactor.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.CarbonReclaimingRecipe>> CARBON_RECLAIMING =
            RECIPE_TYPES.register("carbon_reclaiming", () -> RecipeType.simple(id("carbon_reclaiming")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.GasifyingRecipe>> GASIFYING =
            RECIPE_TYPES.register("gasifying", () -> RecipeType.simple(id("gasifying")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.FischerTropschRecipe>> FISCHER_TROPSCH =
            RECIPE_TYPES.register("fischer_tropsch", () -> RecipeType.simple(id("fischer_tropsch")));
    // The refinery's downstream units (see RefiningRecipe): the Cracking Unit, Catalytic Reformer, Coker and Lubricant
    // Blender.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> CRACKING =
            RECIPE_TYPES.register("cracking", () -> RecipeType.simple(id("cracking")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> REFORMING =
            RECIPE_TYPES.register("reforming", () -> RecipeType.simple(id("reforming")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> COKING =
            RECIPE_TYPES.register("coking", () -> RecipeType.simple(id("coking")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> LUBRICANT_BLENDING =
            RECIPE_TYPES.register("lubricant_blending", () -> RecipeType.simple(id("lubricant_blending")));
    // Sour crude and natural gas: the Hydrotreater, the Sulfur Recovery Unit and the Steam Methane Reformer.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> HYDROTREATING =
            RECIPE_TYPES.register("hydrotreating", () -> RecipeType.simple(id("hydrotreating")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> SULFUR_RECOVERY =
            RECIPE_TYPES.register("sulfur_recovery", () -> RecipeType.simple(id("sulfur_recovery")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> STEAM_REFORMING =
            RECIPE_TYPES.register("steam_reforming", () -> RecipeType.simple(id("steam_reforming")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.RefiningRecipe>> STEAM_CRACKING =
            RECIPE_TYPES.register("steam_cracking", () -> RecipeType.simple(id("steam_cracking")));
    // The Sifter and the Diamond Press.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.SiftingRecipe>> SIFTING =
            RECIPE_TYPES.register("sifting", () -> RecipeType.simple(id("sifting")));
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.DiamondPressingRecipe>> DIAMOND_PRESSING =
            RECIPE_TYPES.register("diamond_pressing", () -> RecipeType.simple(id("diamond_pressing")));
    // The Electron Beam Accelerator.
    public static final Supplier<RecipeType<net.zagdrath.arcforge.recipe.IrradiatingRecipe>> IRRADIATING =
            RECIPE_TYPES.register("irradiating", () -> RecipeType.simple(id("irradiating")));
    // Farm chemistry: the Air Separator, the Haber Reactor and the Biogas Digester.
    public static final Supplier<RecipeType<AirSeparatingRecipe>> AIR_SEPARATING = RECIPE_TYPES.register("air_separating",
            () -> RecipeType.simple(id("air_separating")));
    public static final Supplier<RecipeType<SynthesizingRecipe>> SYNTHESIZING = RECIPE_TYPES.register("synthesizing",
            () -> RecipeType.simple(id("synthesizing")));
    public static final Supplier<RecipeType<ClocheRecipe>> CLOCHE = RECIPE_TYPES.register("cloche",
            () -> RecipeType.simple(id("cloche")));
    public static final Supplier<RecipeType<DigestingRecipe>> DIGESTING = RECIPE_TYPES.register("digesting",
            () -> RecipeType.simple(id("digesting")));
    // The Vulcanizer: Raw Rubber cured with Sulfur into Rubber, with heat.
    public static final Supplier<RecipeType<VulcanizingRecipe>> VULCANIZING = RECIPE_TYPES.register("vulcanizing",
            () -> RecipeType.simple(id("vulcanizing")));
    // The Thermal Evaporator Array: what a fluid boils down to with heat (Seawater: Brine; Brine: Salt).
    public static final Supplier<RecipeType<EvaporatingRecipe>> EVAPORATING = RECIPE_TYPES.register("evaporating",
            () -> RecipeType.simple(id("evaporating")));

    public static final Supplier<RecipeSerializer<CarbonizingRecipe>> CARBONIZING_SERIALIZER = RECIPE_SERIALIZERS.register("carbonizing",
            () -> new RecipeSerializer<>(CarbonizingRecipe.MAP_CODEC, CarbonizingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<ArcforgeSmeltingRecipe>> ARCFORGE_SMELTING_SERIALIZER = RECIPE_SERIALIZERS.register("arcforge_smelting",
            () -> new RecipeSerializer<>(ArcforgeSmeltingRecipe.MAP_CODEC, ArcforgeSmeltingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RecyclingRecipe>> RECYCLING_SERIALIZER = RECIPE_SERIALIZERS.register("recycling",
            () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.RecyclingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.RecyclingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<ChemicalReactingRecipe>> CHEMICAL_REACTING_SERIALIZER = RECIPE_SERIALIZERS.register("chemical_reacting",
            () -> new RecipeSerializer<>(ChemicalReactingRecipe.MAP_CODEC, ChemicalReactingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<CrushingRecipe>> CRUSHING_SERIALIZER = RECIPE_SERIALIZERS.register("crushing",
            () -> new RecipeSerializer<>(CrushingRecipe.MAP_CODEC, CrushingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<DistillingRecipe>> DISTILLING_SERIALIZER = RECIPE_SERIALIZERS.register("distilling",
            () -> new RecipeSerializer<>(DistillingRecipe.MAP_CODEC, DistillingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<ElectrolyzingRecipe>> ELECTROLYZING_SERIALIZER = RECIPE_SERIALIZERS.register("electrolyzing",
            () -> new RecipeSerializer<>(ElectrolyzingRecipe.MAP_CODEC, ElectrolyzingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<FiberizingRecipe>> FIBERIZING_SERIALIZER = RECIPE_SERIALIZERS.register("fiberizing",
            () -> new RecipeSerializer<>(FiberizingRecipe.MAP_CODEC, FiberizingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<InfusingRecipe>> INFUSING_SERIALIZER = RECIPE_SERIALIZERS.register("infusing",
            () -> new RecipeSerializer<>(InfusingRecipe.MAP_CODEC, InfusingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<MeltingRecipe>> MELTING_SERIALIZER = RECIPE_SERIALIZERS.register("melting",
            () -> new RecipeSerializer<>(MeltingRecipe.MAP_CODEC, MeltingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<FermentingRecipe>> FERMENTING_SERIALIZER = RECIPE_SERIALIZERS.register("fermenting",
            () -> new RecipeSerializer<>(FermentingRecipe.MAP_CODEC, FermentingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<CulturingRecipe>> CULTURING_SERIALIZER = RECIPE_SERIALIZERS.register("culturing",
            () -> new RecipeSerializer<>(CulturingRecipe.MAP_CODEC, CulturingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<PressingRecipe>> PRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("pressing",
            () -> new RecipeSerializer<>(PressingRecipe.MAP_CODEC, PressingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<MillingRecipe>> MILLING_SERIALIZER = RECIPE_SERIALIZERS.register("milling",
            () -> new RecipeSerializer<>(MillingRecipe.MAP_CODEC, MillingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<OilPressingRecipe>> OIL_PRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("oil_pressing",
            () -> new RecipeSerializer<>(OilPressingRecipe.MAP_CODEC, OilPressingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<SeedExtractingRecipe>> SEED_EXTRACTING_SERIALIZER = RECIPE_SERIALIZERS.register("seed_extracting",
            () -> new RecipeSerializer<>(SeedExtractingRecipe.MAP_CODEC, SeedExtractingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<DryingRecipe>> DRYING_SERIALIZER = RECIPE_SERIALIZERS.register("drying",
            () -> new RecipeSerializer<>(DryingRecipe.MAP_CODEC, DryingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.HydrothermalCarbonizingRecipe>> HYDROTHERMAL_CARBONIZING_SERIALIZER =
            RECIPE_SERIALIZERS.register("hydrothermal_carbonizing", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.HydrothermalCarbonizingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.HydrothermalCarbonizingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.CarbonReclaimingRecipe>> CARBON_RECLAIMING_SERIALIZER =
            RECIPE_SERIALIZERS.register("carbon_reclaiming", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.CarbonReclaimingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.CarbonReclaimingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.GasifyingRecipe>> GASIFYING_SERIALIZER =
            RECIPE_SERIALIZERS.register("gasifying", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.GasifyingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.GasifyingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.FischerTropschRecipe>> FISCHER_TROPSCH_SERIALIZER =
            RECIPE_SERIALIZERS.register("fischer_tropsch", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.FischerTropschRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.FischerTropschRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> CRACKING_SERIALIZER =
            RECIPE_SERIALIZERS.register("cracking", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.CRACKING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> REFORMING_SERIALIZER =
            RECIPE_SERIALIZERS.register("reforming", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.REFORMING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> COKING_SERIALIZER =
            RECIPE_SERIALIZERS.register("coking", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.COKING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> LUBRICANT_BLENDING_SERIALIZER =
            RECIPE_SERIALIZERS.register("lubricant_blending", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.BLENDING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> HYDROTREATING_SERIALIZER =
            RECIPE_SERIALIZERS.register("hydrotreating", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.HYDROTREATING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> SULFUR_RECOVERY_SERIALIZER =
            RECIPE_SERIALIZERS.register("sulfur_recovery", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.SULFUR_RECOVERY));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> STEAM_REFORMING_SERIALIZER =
            RECIPE_SERIALIZERS.register("steam_reforming", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.STEAM_REFORMING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe>> STEAM_CRACKING_SERIALIZER =
            RECIPE_SERIALIZERS.register("steam_cracking", () -> refining(net.zagdrath.arcforge.recipe.RefiningProcess.STEAM_CRACKING));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.SiftingRecipe>> SIFTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("sifting", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.SiftingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.SiftingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.DiamondPressingRecipe>> DIAMOND_PRESSING_SERIALIZER =
            RECIPE_SERIALIZERS.register("diamond_pressing", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.DiamondPressingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.DiamondPressingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.IrradiatingRecipe>> IRRADIATING_SERIALIZER =
            RECIPE_SERIALIZERS.register("irradiating", () -> new RecipeSerializer<>(
                    net.zagdrath.arcforge.recipe.IrradiatingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.IrradiatingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<AirSeparatingRecipe>> AIR_SEPARATING_SERIALIZER = RECIPE_SERIALIZERS.register("air_separating",
            () -> new RecipeSerializer<>(AirSeparatingRecipe.MAP_CODEC, AirSeparatingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<SynthesizingRecipe>> SYNTHESIZING_SERIALIZER = RECIPE_SERIALIZERS.register("synthesizing",
            () -> new RecipeSerializer<>(SynthesizingRecipe.MAP_CODEC, SynthesizingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<ClocheRecipe>> CLOCHE_SERIALIZER = RECIPE_SERIALIZERS.register("cloche",
            () -> new RecipeSerializer<>(ClocheRecipe.MAP_CODEC, ClocheRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<DigestingRecipe>> DIGESTING_SERIALIZER = RECIPE_SERIALIZERS.register("digesting",
            () -> new RecipeSerializer<>(DigestingRecipe.MAP_CODEC, DigestingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<EvaporatingRecipe>> EVAPORATING_SERIALIZER = RECIPE_SERIALIZERS.register("evaporating",
            () -> new RecipeSerializer<>(EvaporatingRecipe.MAP_CODEC, EvaporatingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<VulcanizingRecipe>> VULCANIZING_SERIALIZER = RECIPE_SERIALIZERS.register("vulcanizing",
            () -> new RecipeSerializer<>(VulcanizingRecipe.MAP_CODEC, VulcanizingRecipe.STREAM_CODEC));
    // A crafting recipe (vanilla's crafting type) that keeps the contents of what it upgrades.
    public static final Supplier<RecipeSerializer<TierUpgradeRecipe>> TIER_UPGRADE_SERIALIZER = RECIPE_SERIALIZERS.register("tier_upgrade",
            () -> new RecipeSerializer<>(TierUpgradeRecipe.MAP_CODEC, TierUpgradeRecipe.STREAM_CODEC));

    // A Fuel Rod (a crafting recipe of vanilla's type) at its pellets' enrichment; sintering; isotope exchange.
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.FuelRodRecipe>> FUEL_ROD_SERIALIZER = RECIPE_SERIALIZERS.register(
            "fuel_rod", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.FuelRodRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.FuelRodRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.SinteringRecipe>> SINTERING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "sintering", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.SinteringRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.SinteringRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.RetortingRecipe>> RETORTING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "retorting", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.RetortingRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.RetortingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.IsotopeExchangingRecipe>> ISOTOPE_EXCHANGING_SERIALIZER =
            RECIPE_SERIALIZERS.register("isotope_exchanging", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.IsotopeExchangingRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.IsotopeExchangingRecipe.STREAM_CODEC));

    // The fusion tier's machines.
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.LithiumEnrichingRecipe>> LITHIUM_ENRICHING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "lithium_enriching", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.LithiumEnrichingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.LithiumEnrichingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.TritiumExtractingRecipe>> TRITIUM_EXTRACTING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "tritium_extracting", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.TritiumExtractingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.TritiumExtractingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.CryogenicDistillingRecipe>> CRYOGENIC_DISTILLING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "cryogenic_distilling", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.CryogenicDistillingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.CryogenicDistillingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.LiquefyingRecipe>> LIQUEFYING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "liquefying", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.LiquefyingRecipe.MAP_CODEC, net.zagdrath.arcforge.recipe.LiquefyingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.CompactingRecipe>> COMPACTING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "compacting", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.CompactingRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.CompactingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.VitrifyingRecipe>> VITRIFYING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "vitrifying", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.VitrifyingRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.VitrifyingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<net.zagdrath.arcforge.recipe.ReprocessingRecipe>> REPROCESSING_SERIALIZER = RECIPE_SERIALIZERS.register(
            "reprocessing", () -> new RecipeSerializer<>(net.zagdrath.arcforge.recipe.ReprocessingRecipe.MAP_CODEC,
                    net.zagdrath.arcforge.recipe.ReprocessingRecipe.STREAM_CODEC));

    // Sheathing conduits in coloured plastic, and stripping it (a crafting recipe of vanilla's type).
    public static final Supplier<RecipeSerializer<ConduitDyeingRecipe>> CONDUIT_DYEING_SERIALIZER = RECIPE_SERIALIZERS.register("conduit_dyeing",
            () -> new RecipeSerializer<>(ConduitDyeingRecipe.MAP_CODEC, ConduitDyeingRecipe.STREAM_CODEC));

    // Legacy serializer retained for existing data packs. Built-in armored jetpacks use crafting recipes.
    public static final Supplier<RecipeSerializer<JetpackPlatingRecipe>> JETPACK_PLATING_SERIALIZER = RECIPE_SERIALIZERS.register("jetpack_plating",
            () -> new RecipeSerializer<>(JetpackPlatingRecipe.MAP_CODEC, JetpackPlatingRecipe.STREAM_CODEC));

    // Smithing netherite gear (and the Steel Hammer and Excavator) into Arcforged gear, keeping its share of wear.
    public static final Supplier<RecipeSerializer<ArcforgedUpgradeRecipe>> ARCFORGED_UPGRADE_SERIALIZER = RECIPE_SERIALIZERS.register("arcforged_upgrade",
            () -> new RecipeSerializer<>(ArcforgedUpgradeRecipe.MAP_CODEC, ArcforgedUpgradeRecipe.STREAM_CODEC));

    // Machine recipes never show in the recipe book, but every recipe must name a category.
    public static final Supplier<RecipeBookCategory> MACHINE_CATEGORY = RECIPE_BOOK_CATEGORIES.register("machine", RecipeBookCategory::new);

    private ModRecipes() {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Arcforge.MODID, path);
    }

    private static RecipeSerializer<net.zagdrath.arcforge.recipe.RefiningRecipe> refining(net.zagdrath.arcforge.recipe.RefiningProcess process) {
        return new RecipeSerializer<>(net.zagdrath.arcforge.recipe.RefiningRecipe.mapCodec(process),
                net.zagdrath.arcforge.recipe.RefiningRecipe.streamCodec(process));
    }

    public static void register(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        RECIPE_BOOK_CATEGORIES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(ModRecipes::syncToClients);
    }

    private static void syncToClients(OnDatapackSyncEvent event) {
        event.sendRecipes(CARBONIZING.get(), ARCFORGE_SMELTING.get(), RECYCLING.get(), CHEMICAL_REACTING.get(), CRUSHING.get(), DISTILLING.get(), ELECTROLYZING.get(), FERMENTING.get(), CULTURING.get(), FIBERIZING.get(), INFUSING.get(), MELTING.get(), PRESSING.get(),
                MILLING.get(), OIL_PRESSING.get(), SEED_EXTRACTING.get(), DRYING.get(), AIR_SEPARATING.get(), SYNTHESIZING.get(), DIGESTING.get(), CLOCHE.get(), EVAPORATING.get(), VULCANIZING.get(),
                HYDROTHERMAL_CARBONIZING.get(), CARBON_RECLAIMING.get(), GASIFYING.get(), FISCHER_TROPSCH.get(),
                SIFTING.get(), DIAMOND_PRESSING.get(), IRRADIATING.get(), CRACKING.get(), REFORMING.get(), COKING.get(), LUBRICANT_BLENDING.get(),
                HYDROTREATING.get(), SULFUR_RECOVERY.get(), STEAM_REFORMING.get(), STEAM_CRACKING.get(), SINTERING.get(), RETORTING.get(), ISOTOPE_EXCHANGING.get(),
                COMPACTING.get(), VITRIFYING.get(), REPROCESSING.get(), LITHIUM_ENRICHING.get(), TRITIUM_EXTRACTING.get(), CRYOGENIC_DISTILLING.get(),
                LIQUEFYING.get(), RecipeType.SMELTING, RecipeType.BLASTING);
    }
}
