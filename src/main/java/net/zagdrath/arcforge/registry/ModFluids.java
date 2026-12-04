/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.registry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.chemistry.OreSlurry;

// Creosote: the Carbonizer's by-product. A slow, oily liquid; not flammable in the world (yet). The Distillation Array
// splits it into Naphtha (thin, and flammable in the world), Light Oil and Heavy Oil (thick, slow as lava), and Crude
// Oil into Refinery Gas, Naphtha, Kerosene, Diesel, Heavy Oil and Bitumen. Sulfuric Acid and the ore slurries are the
// Chemical Reactor's. Their textures and fog colours are registered on the client in ArcforgeClient.
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Arcforge.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Arcforge.MODID);

    public static final DeferredHolder<FluidType, FluidType> CREOSOTE_TYPE = FLUID_TYPES.register("creosote", () -> new LiquidType(FluidType.Properties.create()
            .descriptionId("fluid_type.arcforge.creosote")
            .density(1_200)
            .viscosity(3_000)
            .temperature(300)
            .motionScale(0.007)
            .canSwim(true)
            .canDrown(true)
            .canPushEntity(true)
            .canExtinguish(false)
            .canConvertToSource(false)
            .supportsBoating(false)
            .fallDistanceModifier(0.0F)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY), 0.02F, 0.65, 0.8));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CREOSOTE = FLUIDS.register("creosote",
            () -> new BaseFlowingFluid.Source(creosoteProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CREOSOTE = FLUIDS.register("flowing_creosote",
            () -> new BaseFlowingFluid.Flowing(creosoteProperties()));

    // The Distillation Array's fractions, lightest first. Naphtha runs like water; Heavy Oil creeps like lava.
    public static final DeferredHolder<FluidType, FluidType> NAPHTHA_TYPE = liquidType("naphtha", 700, 500, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<FluidType, FluidType> LIGHT_OIL_TYPE = liquidType("light_oil", 850, 1_500, 0.02F, 0.7, 0.8);
    public static final DeferredHolder<FluidType, FluidType> HEAVY_OIL_TYPE = liquidType("heavy_oil", 1_050, 6_000, 0.015F, 0.5, 0.6);

    // Crude Oil, pumped from oil deposits by the Pumpjack: black, thick and slow, a little freer than Heavy Oil. The
    // Distillation Array splits it into Refinery Gas (a gas), Naphtha, Kerosene, Diesel, Heavy Oil and Bitumen.
    // Kerosene and Diesel are thin fuels; Bitumen is tar, thicker and slower than anything else.
    public static final DeferredHolder<FluidType, FluidType> CRUDE_OIL_TYPE = liquidType("crude_oil", 900, 5_000, 0.015F, 0.55, 0.65);
    public static final DeferredHolder<FluidType, FluidType> KEROSENE_TYPE = liquidType("kerosene", 800, 1_100, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<FluidType, FluidType> DIESEL_TYPE = liquidType("diesel", 840, 1_800, 0.02F, 0.75, 0.8);
    public static final DeferredHolder<FluidType, FluidType> BITUMEN_TYPE = liquidType("bitumen", 1_100, 9_000, 0.01F, 0.45, 0.55);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CRUDE_OIL = FLUIDS.register("crude_oil",
            () -> new BaseFlowingFluid.Source(crudeOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CRUDE_OIL = FLUIDS.register("flowing_crude_oil",
            () -> new BaseFlowingFluid.Flowing(crudeOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> KEROSENE = FLUIDS.register("kerosene",
            () -> new BaseFlowingFluid.Source(keroseneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_KEROSENE = FLUIDS.register("flowing_kerosene",
            () -> new BaseFlowingFluid.Flowing(keroseneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> DIESEL = FLUIDS.register("diesel",
            () -> new BaseFlowingFluid.Source(dieselProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_DIESEL = FLUIDS.register("flowing_diesel",
            () -> new BaseFlowingFluid.Flowing(dieselProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> BITUMEN = FLUIDS.register("bitumen",
            () -> new BaseFlowingFluid.Source(bitumenProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_BITUMEN = FLUIDS.register("flowing_bitumen",
            () -> new BaseFlowingFluid.Flowing(bitumenProperties()));
    // The refinery's downstream products: Gasoline (from the Catalytic Reformer, a thin, volatile fuel) and Lubricant
    // (the Lubricant Blender's refined Heavy Oil: a clear amber oil, a better turbine lubricant than Heavy Oil).
    public static final DeferredHolder<FluidType, FluidType> GASOLINE_TYPE = liquidType("gasoline", 740, 900, 0.022F, 0.85, 0.85);
    public static final DeferredHolder<FluidType, FluidType> LUBRICANT_TYPE = liquidType("lubricant", 870, 3_500, 0.016F, 0.6, 0.7);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> GASOLINE = FLUIDS.register("gasoline",
            () -> new BaseFlowingFluid.Source(gasolineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_GASOLINE = FLUIDS.register("flowing_gasoline",
            () -> new BaseFlowingFluid.Flowing(gasolineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LUBRICANT = FLUIDS.register("lubricant",
            () -> new BaseFlowingFluid.Source(lubricantProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LUBRICANT = FLUIDS.register("flowing_lubricant",
            () -> new BaseFlowingFluid.Flowing(lubricantProperties()));
    // Sour crude: a deposit's sulfur shows in its oil. Sour Crude Oil is crude's dark brown with a yellowish cast, a
    // little heavier; the Distillation Array splits it like Crude Oil, but its Kerosene and Diesel come out sour, to be
    // cleaned in the Hydrotreater. Sour fuels burn poorly (see BurnerFuel) and engines refuse them.
    public static final DeferredHolder<FluidType, FluidType> SOUR_CRUDE_OIL_TYPE = liquidType("sour_crude_oil", 920, 5_200, 0.015F, 0.55, 0.65);
    public static final DeferredHolder<FluidType, FluidType> SOUR_KEROSENE_TYPE = liquidType("sour_kerosene", 810, 1_150, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<FluidType, FluidType> SOUR_DIESEL_TYPE = liquidType("sour_diesel", 850, 1_900, 0.02F, 0.75, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOUR_CRUDE_OIL = FLUIDS.register("sour_crude_oil",
            () -> new BaseFlowingFluid.Source(sourCrudeOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SOUR_CRUDE_OIL = FLUIDS.register("flowing_sour_crude_oil",
            () -> new BaseFlowingFluid.Flowing(sourCrudeOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOUR_KEROSENE = FLUIDS.register("sour_kerosene",
            () -> new BaseFlowingFluid.Source(sourKeroseneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SOUR_KEROSENE = FLUIDS.register("flowing_sour_kerosene",
            () -> new BaseFlowingFluid.Flowing(sourKeroseneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOUR_DIESEL = FLUIDS.register("sour_diesel",
            () -> new BaseFlowingFluid.Source(sourDieselProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SOUR_DIESEL = FLUIDS.register("flowing_sour_diesel",
            () -> new BaseFlowingFluid.Flowing(sourDieselProperties()));
    // Natural Gas, flowing from a deposit's gas cap through a Gas Wellhead: a fuel, and the Steam Methane Reformer's
    // feed. Hydrogen Sulfide, what the Hydrotreater takes out of sour fuels: the Sulfur Recovery Unit turns it into
    // Sulfur.
    public static final DeferredHolder<FluidType, FluidType> NATURAL_GAS_TYPE = gasType("natural_gas", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NATURAL_GAS = FLUIDS.register("natural_gas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.NATURAL_GAS_TYPE, ModFluids.NATURAL_GAS, ModFluids.FLOWING_NATURAL_GAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NATURAL_GAS = FLUIDS.register("flowing_natural_gas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.NATURAL_GAS_TYPE, ModFluids.NATURAL_GAS, ModFluids.FLOWING_NATURAL_GAS)));
    // Propylene: the Steam Cracker's second olefin, a gas; the Chemical Reactor makes Polypropylene Sheet from it.
    public static final DeferredHolder<FluidType, FluidType> PROPYLENE_TYPE = gasType("propylene", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> PROPYLENE = FLUIDS.register("propylene",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.PROPYLENE_TYPE, ModFluids.PROPYLENE, ModFluids.FLOWING_PROPYLENE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_PROPYLENE = FLUIDS.register("flowing_propylene",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.PROPYLENE_TYPE, ModFluids.PROPYLENE, ModFluids.FLOWING_PROPYLENE)));
    public static final DeferredHolder<FluidType, FluidType> HYDROGEN_SULFIDE_TYPE = gasType("hydrogen_sulfide", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HYDROGEN_SULFIDE = FLUIDS.register("hydrogen_sulfide",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HYDROGEN_SULFIDE_TYPE, ModFluids.HYDROGEN_SULFIDE,
                    ModFluids.FLOWING_HYDROGEN_SULFIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HYDROGEN_SULFIDE = FLUIDS.register("flowing_hydrogen_sulfide",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HYDROGEN_SULFIDE_TYPE, ModFluids.HYDROGEN_SULFIDE,
                    ModFluids.FLOWING_HYDROGEN_SULFIDE)));
    // Refinery Gas: the lightest cut of Crude Oil, off the top of the column. A gas that burns in the Fuel Burner and
    // the Gas Turbine Array.
    public static final DeferredHolder<FluidType, FluidType> REFINERY_GAS_TYPE = gasType("refinery_gas", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> REFINERY_GAS = FLUIDS.register("refinery_gas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.REFINERY_GAS_TYPE, ModFluids.REFINERY_GAS, ModFluids.FLOWING_REFINERY_GAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_REFINERY_GAS = FLUIDS.register("flowing_refinery_gas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.REFINERY_GAS_TYPE, ModFluids.REFINERY_GAS, ModFluids.FLOWING_REFINERY_GAS)));

    // The Fermenter's product: pale, thin and flammable.
    public static final DeferredHolder<FluidType, FluidType> ETHANOL_TYPE = liquidType("ethanol", 790, 1_200, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> ETHANOL = FLUIDS.register("ethanol",
            () -> new BaseFlowingFluid.Source(ethanolProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_ETHANOL = FLUIDS.register("flowing_ethanol",
            () -> new BaseFlowingFluid.Flowing(ethanolProperties()));

    // The Oil Press's product: a pressed vegetable oil, thicker than water. It lubricates turbines like Heavy Oil
    // (#arcforge:lubricants).
    public static final DeferredHolder<FluidType, FluidType> SEED_OIL_TYPE = liquidType("seed_oil", 920, 3_000, 0.018F, 0.6, 0.7);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SEED_OIL = FLUIDS.register("seed_oil",
            () -> new BaseFlowingFluid.Source(seedOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SEED_OIL = FLUIDS.register("flowing_seed_oil",
            () -> new BaseFlowingFluid.Flowing(seedOilProperties()));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NAPHTHA = FLUIDS.register("naphtha",
            () -> new BaseFlowingFluid.Source(naphthaProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NAPHTHA = FLUIDS.register("flowing_naphtha",
            () -> new BaseFlowingFluid.Flowing(naphthaProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIGHT_OIL = FLUIDS.register("light_oil",
            () -> new BaseFlowingFluid.Source(lightOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIGHT_OIL = FLUIDS.register("flowing_light_oil",
            () -> new BaseFlowingFluid.Flowing(lightOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HEAVY_OIL = FLUIDS.register("heavy_oil",
            () -> new BaseFlowingFluid.Source(heavyOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HEAVY_OIL = FLUIDS.register("flowing_heavy_oil",
            () -> new BaseFlowingFluid.Flowing(heavyOilProperties()));

    // The Chemical Reactor's acid: dense and thickish, and it burns (see ModBlocks.SULFURIC_ACID).
    public static final DeferredHolder<FluidType, FluidType> SULFURIC_ACID_TYPE = liquidType("sulfuric_acid", 1_830, 2_500, 0.02F, 0.7, 0.8);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SULFURIC_ACID = FLUIDS.register("sulfuric_acid",
            () -> new BaseFlowingFluid.Source(sulfuricAcidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SULFURIC_ACID = FLUIDS.register("flowing_sulfuric_acid",
            () -> new BaseFlowingFluid.Flowing(sulfuricAcidProperties()));

    // One slurry per ore on the ladder (see OreSlurry): thick and slow, a little freer than Heavy Oil.
    public record Slurry(DeferredHolder<FluidType, FluidType> type, DeferredHolder<Fluid, BaseFlowingFluid.Source> source,
            DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing) {}

    private static final Map<OreSlurry, Slurry> SLURRIES = registerSlurries(false);
    // And its Dirty Slurry, as it comes out of leaching, before washing.
    private static final Map<OreSlurry, Slurry> DIRTY_SLURRIES = registerSlurries(true);

    // Spent steam from a Steam Turbine Array's Exhaust ports, for a Condenser Array to turn back into water.
    // A gas, but not a steam grade: nothing burns or boils it, and turbines don't take it.
    public static final DeferredHolder<FluidType, FluidType> EXHAUST_STEAM_TYPE = gasType("exhaust_steam", 373);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> EXHAUST_STEAM = FLUIDS.register("exhaust_steam",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.EXHAUST_STEAM_TYPE, ModFluids.EXHAUST_STEAM, ModFluids.FLOWING_EXHAUST_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_EXHAUST_STEAM = FLUIDS.register("flowing_exhaust_steam",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.EXHAUST_STEAM_TYPE, ModFluids.EXHAUST_STEAM, ModFluids.FLOWING_EXHAUST_STEAM)));

    // Hydrogen and Oxygen, from the Electrolyzer. Gases, but not steam grades: hydrogen burns in the Fuel Burner,
    // oxygen speeds up the Arcforge Furnace.
    public static final DeferredHolder<FluidType, FluidType> HYDROGEN_TYPE = gasType("hydrogen", 293);
    public static final DeferredHolder<FluidType, FluidType> OXYGEN_TYPE = gasType("oxygen", 293);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HYDROGEN = FLUIDS.register("hydrogen",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HYDROGEN_TYPE, ModFluids.HYDROGEN, ModFluids.FLOWING_HYDROGEN)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HYDROGEN = FLUIDS.register("flowing_hydrogen",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HYDROGEN_TYPE, ModFluids.HYDROGEN, ModFluids.FLOWING_HYDROGEN)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> OXYGEN = FLUIDS.register("oxygen",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.OXYGEN_TYPE, ModFluids.OXYGEN, ModFluids.FLOWING_OXYGEN)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_OXYGEN = FLUIDS.register("flowing_oxygen",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.OXYGEN_TYPE, ModFluids.OXYGEN, ModFluids.FLOWING_OXYGEN)));

    // Carbon Dioxide, given off by the Fermenter. A gas with nothing to burn it; it goes out of Gas Output faces, or
    // into the air when it can't.
    public static final DeferredHolder<FluidType, FluidType> CARBON_DIOXIDE_TYPE = gasType("carbon_dioxide", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CARBON_DIOXIDE = FLUIDS.register("carbon_dioxide",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.CARBON_DIOXIDE_TYPE, ModFluids.CARBON_DIOXIDE, ModFluids.FLOWING_CARBON_DIOXIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CARBON_DIOXIDE = FLUIDS.register("flowing_carbon_dioxide",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.CARBON_DIOXIDE_TYPE, ModFluids.CARBON_DIOXIDE, ModFluids.FLOWING_CARBON_DIOXIDE)));

    // Farm chemistry. Nitrogen (the Air Separator's), Ammonia (the Haber Reactor's) and Biogas (the Biogas Digester's)
    // are gases; Biogas burns in the Fuel Burner and the Gas Turbine Array (the arcforge:burner_fuels data map).
    public static final DeferredHolder<FluidType, FluidType> NITROGEN_TYPE = gasType("nitrogen", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NITROGEN = FLUIDS.register("nitrogen",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.NITROGEN_TYPE, ModFluids.NITROGEN, ModFluids.FLOWING_NITROGEN)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NITROGEN = FLUIDS.register("flowing_nitrogen",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.NITROGEN_TYPE, ModFluids.NITROGEN, ModFluids.FLOWING_NITROGEN)));
    public static final DeferredHolder<FluidType, FluidType> AMMONIA_TYPE = gasType("ammonia", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> AMMONIA = FLUIDS.register("ammonia",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.AMMONIA_TYPE, ModFluids.AMMONIA, ModFluids.FLOWING_AMMONIA)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_AMMONIA = FLUIDS.register("flowing_ammonia",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.AMMONIA_TYPE, ModFluids.AMMONIA, ModFluids.FLOWING_AMMONIA)));
    public static final DeferredHolder<FluidType, FluidType> BIOGAS_TYPE = gasType("biogas", 308);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> BIOGAS = FLUIDS.register("biogas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.BIOGAS_TYPE, ModFluids.BIOGAS, ModFluids.FLOWING_BIOGAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_BIOGAS = FLUIDS.register("flowing_biogas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.BIOGAS_TYPE, ModFluids.BIOGAS, ModFluids.FLOWING_BIOGAS)));

    // The Chemical Reactor's farm liquids: Nutrient Solution (NPK Fertilizer in water, for hydroponics) runs like
    // water; Biodiesel (Seed Oil and Ethanol) is a Fuel Burner fuel, a little thinner than the oil it came from.
    public static final DeferredHolder<FluidType, FluidType> NUTRIENT_SOLUTION_TYPE = liquidType("nutrient_solution", 1_050, 1_000, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NUTRIENT_SOLUTION = FLUIDS.register("nutrient_solution",
            () -> new BaseFlowingFluid.Source(nutrientSolutionProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NUTRIENT_SOLUTION = FLUIDS.register("flowing_nutrient_solution",
            () -> new BaseFlowingFluid.Flowing(nutrientSolutionProperties()));
    public static final DeferredHolder<FluidType, FluidType> BIODIESEL_TYPE = liquidType("biodiesel", 880, 2_000, 0.018F, 0.7, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> BIODIESEL = FLUIDS.register("biodiesel",
            () -> new BaseFlowingFluid.Source(biodieselProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_BIODIESEL = FLUIDS.register("flowing_biodiesel",
            () -> new BaseFlowingFluid.Flowing(biodieselProperties()));

    // Salt and chlor-alkali chemistry. Brine (Salt in water, from the Chemical Reactor) runs like water; the
    // Electrolyzer splits it into Hydrogen, Chlorine (a gas) and Lye (Sodium Hydroxide solution, caustic). Hydrochloric
    // Acid (Chlorine and Hydrogen) leaches ores like Sulfuric Acid, and burns like it. Seawater: what an Electric Pump
    // draws from water in ocean and beach biomes. It runs like water; the Thermal Evaporator Array boils it down into
    // Brine.
    public static final DeferredHolder<FluidType, FluidType> SEAWATER_TYPE = liquidType("seawater", 1_025, 1_050, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SEAWATER = FLUIDS.register("seawater",
            () -> new BaseFlowingFluid.Source(seawaterProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SEAWATER = FLUIDS.register("flowing_seawater",
            () -> new BaseFlowingFluid.Flowing(seawaterProperties()));
    public static final DeferredHolder<FluidType, FluidType> BRINE_TYPE = liquidType("brine", 1_200, 1_100, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> BRINE = FLUIDS.register("brine",
            () -> new BaseFlowingFluid.Source(brineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_BRINE = FLUIDS.register("flowing_brine",
            () -> new BaseFlowingFluid.Flowing(brineProperties()));
    // Lithium Brine: lithium salts in water, from Spodumene Dust leached in Sulfuric Acid or left over when the Thermal
    // Evaporator Array boils Brine down to Salt. Runs like Brine; Lye turns it into Lithium Hydroxide.
    public static final DeferredHolder<FluidType, FluidType> LITHIUM_BRINE_TYPE = liquidType("lithium_brine", 1_250, 1_150, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LITHIUM_BRINE = FLUIDS.register("lithium_brine",
            () -> new BaseFlowingFluid.Source(lithiumBrineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LITHIUM_BRINE = FLUIDS.register("flowing_lithium_brine",
            () -> new BaseFlowingFluid.Flowing(lithiumBrineProperties()));
    public static final DeferredHolder<FluidType, FluidType> LYE_TYPE = liquidType("lye", 1_300, 1_500, 0.02F, 0.75, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LYE = FLUIDS.register("lye",
            () -> new BaseFlowingFluid.Source(lyeProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LYE = FLUIDS.register("flowing_lye",
            () -> new BaseFlowingFluid.Flowing(lyeProperties()));
    // Stone chemistry (ModMinerals): Potash Brine (Potash dissolved in water, runs like Brine) electrolyses into Chlorine,
    // Hydrogen and Potassium Hydroxide Solution (caustic potash, burns like Lye), which the Thermal Evaporator Array dries
    // to Potassium Hydroxide and which serves wherever Lye does (#arcforge:alkalis).
    public static final DeferredHolder<FluidType, FluidType> POTASH_BRINE_TYPE = liquidType("potash_brine", 1_200, 1_100, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> POTASH_BRINE = FLUIDS.register("potash_brine",
            () -> new BaseFlowingFluid.Source(potashBrineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_POTASH_BRINE = FLUIDS.register("flowing_potash_brine",
            () -> new BaseFlowingFluid.Flowing(potashBrineProperties()));
    public static final DeferredHolder<FluidType, FluidType> POTASSIUM_HYDROXIDE_SOLUTION_TYPE = liquidType("potassium_hydroxide_solution", 1_300, 1_500,
            0.02F, 0.75, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> POTASSIUM_HYDROXIDE_SOLUTION = FLUIDS.register("potassium_hydroxide_solution",
            () -> new BaseFlowingFluid.Source(potassiumHydroxideSolutionProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_POTASSIUM_HYDROXIDE_SOLUTION = FLUIDS.register(
            "flowing_potassium_hydroxide_solution", () -> new BaseFlowingFluid.Flowing(potassiumHydroxideSolutionProperties()));
    public static final DeferredHolder<FluidType, FluidType> HYDROCHLORIC_ACID_TYPE = liquidType("hydrochloric_acid", 1_180, 1_200, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HYDROCHLORIC_ACID = FLUIDS.register("hydrochloric_acid",
            () -> new BaseFlowingFluid.Source(hydrochloricAcidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HYDROCHLORIC_ACID = FLUIDS.register("flowing_hydrochloric_acid",
            () -> new BaseFlowingFluid.Flowing(hydrochloricAcidProperties()));
    // The silica line. Sodium Silicate ("water glass"): Silica Dust dissolved in Lye, thick and slow; Sulfuric Acid sets it
    // into Silica Gel. Trichlorosilane: Metallurgical Silicon and Hydrochloric Acid, a fuming liquid that burns like the
    // acid it gives off; with Hydrogen and heat it deposits Polysilicon.
    public static final DeferredHolder<FluidType, FluidType> SODIUM_SILICATE_TYPE = liquidType("sodium_silicate", 1_400, 3_000, 0.012F, 0.6, 0.6);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SODIUM_SILICATE = FLUIDS.register("sodium_silicate",
            () -> new BaseFlowingFluid.Source(sodiumSilicateProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SODIUM_SILICATE = FLUIDS.register("flowing_sodium_silicate",
            () -> new BaseFlowingFluid.Flowing(sodiumSilicateProperties()));
    public static final DeferredHolder<FluidType, FluidType> TRICHLOROSILANE_TYPE = liquidType("trichlorosilane", 1_340, 400, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> TRICHLOROSILANE = FLUIDS.register("trichlorosilane",
            () -> new BaseFlowingFluid.Source(trichlorosilaneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_TRICHLOROSILANE = FLUIDS.register("flowing_trichlorosilane",
            () -> new BaseFlowingFluid.Flowing(trichlorosilaneProperties()));
    public static final DeferredHolder<FluidType, FluidType> CHLORINE_TYPE = gasType("chlorine", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CHLORINE = FLUIDS.register("chlorine",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.CHLORINE_TYPE, ModFluids.CHLORINE, ModFluids.FLOWING_CHLORINE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CHLORINE = FLUIDS.register("flowing_chlorine",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.CHLORINE_TYPE, ModFluids.CHLORINE, ModFluids.FLOWING_CHLORINE)));

    // Rubber and bio-plastics. Latex: the milky sap of the Rubber Dandelion's roots (the Oil Press) and of jungle trees
    // (the Resin Tap), thick and slow; the Grain Dryer dries it into Raw Rubber. Ethylene: a gas, from Ethanol
    // dehydrated over Sulfuric Acid in the Chemical Reactor; it polymerises into Plastic Sheet, and with Chlorine into
    // PVC Sheet.
    public static final DeferredHolder<FluidType, FluidType> LATEX_TYPE = liquidType("latex", 980, 4_000, 0.016F, 0.6, 0.7);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LATEX = FLUIDS.register("latex",
            () -> new BaseFlowingFluid.Source(latexProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LATEX = FLUIDS.register("flowing_latex",
            () -> new BaseFlowingFluid.Flowing(latexProperties()));
    public static final DeferredHolder<FluidType, FluidType> ETHYLENE_TYPE = gasType("ethylene", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> ETHYLENE = FLUIDS.register("ethylene",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.ETHYLENE_TYPE, ModFluids.ETHYLENE, ModFluids.FLOWING_ETHYLENE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_ETHYLENE = FLUIDS.register("flowing_ethylene",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.ETHYLENE_TYPE, ModFluids.ETHYLENE, ModFluids.FLOWING_ETHYLENE)));

    // Syngas: Carbon Monoxide and Hydrogen, from the Gasifier (biomass or coal with Steam, hot). A fuel (the
    // arcforge:burner_fuels data map) and the Fischer-Tropsch Reactor's feed.
    public static final DeferredHolder<FluidType, FluidType> SYNGAS_TYPE = gasType("syngas", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SYNGAS = FLUIDS.register("syngas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.SYNGAS_TYPE, ModFluids.SYNGAS, ModFluids.FLOWING_SYNGAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SYNGAS = FLUIDS.register("flowing_syngas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.SYNGAS_TYPE, ModFluids.SYNGAS, ModFluids.FLOWING_SYNGAS)));

    // Liquid Experience: experience as a fluid, 20 mB per point (the c:experience convention, so other mods' liquid
    // experience works with it). Pale green and glowing like experience orbs; it runs like water. The XP Drain and the
    // Vacuum Collector make it, the XP Shower gives it back to players.
    public static final DeferredHolder<FluidType, FluidType> LIQUID_EXPERIENCE_TYPE = FLUID_TYPES.register("liquid_experience",
            () -> new LiquidType(FluidType.Properties.create()
                    .descriptionId("fluid_type.arcforge.liquid_experience")
                    .density(800)
                    .viscosity(800)
                    .temperature(300)
                    .lightLevel(10)
                    .motionScale(0.007)
                    .canSwim(true)
                    .canDrown(true)
                    .canPushEntity(true)
                    .canExtinguish(false)
                    .canConvertToSource(false)
                    .supportsBoating(false)
                    .fallDistanceModifier(0.0F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY), 0.02F, 0.8, 0.8));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIQUID_EXPERIENCE = FLUIDS.register("liquid_experience",
            () -> new BaseFlowingFluid.Source(liquidExperienceProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIQUID_EXPERIENCE = FLUIDS.register("flowing_liquid_experience",
            () -> new BaseFlowingFluid.Flowing(liquidExperienceProperties()));

    // Steam in three grades (see SteamGrade). Gases: lighter than air, with no world block and no bucket,
    // so they only exist in tanks, machines and Pressurized Conduits.
    public static final DeferredHolder<FluidType, FluidType> STEAM_TYPE = gasType("steam", 373);
    public static final DeferredHolder<FluidType, FluidType> HIGH_PRESSURE_STEAM_TYPE = gasType("high_pressure_steam", 773);
    public static final DeferredHolder<FluidType, FluidType> SUPERHEATED_STEAM_TYPE = gasType("superheated_steam", 1_173);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> STEAM = FLUIDS.register("steam",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.STEAM_TYPE, ModFluids.STEAM, ModFluids.FLOWING_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_STEAM = FLUIDS.register("flowing_steam",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.STEAM_TYPE, ModFluids.STEAM, ModFluids.FLOWING_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HIGH_PRESSURE_STEAM = FLUIDS.register("high_pressure_steam",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HIGH_PRESSURE_STEAM_TYPE, ModFluids.HIGH_PRESSURE_STEAM, ModFluids.FLOWING_HIGH_PRESSURE_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HIGH_PRESSURE_STEAM = FLUIDS.register("flowing_high_pressure_steam",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HIGH_PRESSURE_STEAM_TYPE, ModFluids.HIGH_PRESSURE_STEAM, ModFluids.FLOWING_HIGH_PRESSURE_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SUPERHEATED_STEAM = FLUIDS.register("superheated_steam",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.SUPERHEATED_STEAM_TYPE, ModFluids.SUPERHEATED_STEAM, ModFluids.FLOWING_SUPERHEATED_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SUPERHEATED_STEAM = FLUIDS.register("flowing_superheated_steam",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.SUPERHEATED_STEAM_TYPE, ModFluids.SUPERHEATED_STEAM, ModFluids.FLOWING_SUPERHEATED_STEAM)));

    private ModFluids() {}

    public static Slurry slurry(OreSlurry slurry) {
        return SLURRIES.get(slurry);
    }

    public static Slurry dirtySlurry(OreSlurry slurry) {
        return DIRTY_SLURRIES.get(slurry);
    }

    private static Map<OreSlurry, Slurry> registerSlurries(boolean dirty) {
        Map<OreSlurry, Slurry> slurries = new EnumMap<>(OreSlurry.class);
        for (OreSlurry slurry : OreSlurry.values()) {
            String name = dirty ? slurry.dirtyFluidName() : slurry.fluidName();
            slurries.put(slurry, new Slurry(liquidType(name, 1_600, 4_000, 0.015F, 0.6, 0.7),
                    FLUIDS.register(name, () -> new BaseFlowingFluid.Source(slurryProperties(slurry, dirty))),
                    FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(slurryProperties(slurry, dirty)))));
        }
        return Collections.unmodifiableMap(slurries);
    }

    // --- Nuclear: the uranium line (see the Nuclear chapter of the Handbook) ---
    // Uranyl Sulfate Solution: uraninite leached in sulfuric acid, bright yellow and a little radioactive. Hydrofluoric
    // Acid: fluorite in sulfuric acid; burns like the other acids. Fluorine: from Hydrofluoric Acid in the Electrolyzer.
    // Uranium Hexafluoride (UF6): the gas the Gas Centrifuge Cascade enriches; it carries its U-235 assay (see
    // Enrichment), shown in its name. Depleted Uranium Hexafluoride: the cascade's tails. The two UF6 gases are corrosive
    // (#arcforge:corrosive_gases, see Corrosion).
    public static final DeferredHolder<FluidType, FluidType> URANYL_SULFATE_SOLUTION_TYPE = liquidType("uranyl_sulfate_solution", 1_150, 1_100, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> URANYL_SULFATE_SOLUTION = FLUIDS.register("uranyl_sulfate_solution",
            () -> new BaseFlowingFluid.Source(uranylSulfateProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_URANYL_SULFATE_SOLUTION = FLUIDS.register("flowing_uranyl_sulfate_solution",
            () -> new BaseFlowingFluid.Flowing(uranylSulfateProperties()));
    public static final DeferredHolder<FluidType, FluidType> HYDROFLUORIC_ACID_TYPE = liquidType("hydrofluoric_acid", 1_150, 1_000, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HYDROFLUORIC_ACID = FLUIDS.register("hydrofluoric_acid",
            () -> new BaseFlowingFluid.Source(hydrofluoricAcidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HYDROFLUORIC_ACID = FLUIDS.register("flowing_hydrofluoric_acid",
            () -> new BaseFlowingFluid.Flowing(hydrofluoricAcidProperties()));
    public static final DeferredHolder<FluidType, FluidType> FLUORINE_TYPE = gasType("fluorine", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> FLUORINE = FLUIDS.register("fluorine",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.FLUORINE_TYPE, ModFluids.FLUORINE, ModFluids.FLOWING_FLUORINE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_FLUORINE = FLUIDS.register("flowing_fluorine",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.FLUORINE_TYPE, ModFluids.FLUORINE, ModFluids.FLOWING_FLUORINE)));
    public static final DeferredHolder<FluidType, FluidType> URANIUM_HEXAFLUORIDE_TYPE = assayGasType("uranium_hexafluoride", 340);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> URANIUM_HEXAFLUORIDE = FLUIDS.register("uranium_hexafluoride",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.URANIUM_HEXAFLUORIDE_TYPE, ModFluids.URANIUM_HEXAFLUORIDE, ModFluids.FLOWING_URANIUM_HEXAFLUORIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_URANIUM_HEXAFLUORIDE = FLUIDS.register("flowing_uranium_hexafluoride",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.URANIUM_HEXAFLUORIDE_TYPE, ModFluids.URANIUM_HEXAFLUORIDE, ModFluids.FLOWING_URANIUM_HEXAFLUORIDE)));
    public static final DeferredHolder<FluidType, FluidType> DEPLETED_URANIUM_HEXAFLUORIDE_TYPE = assayGasType("depleted_uranium_hexafluoride", 340);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> DEPLETED_URANIUM_HEXAFLUORIDE = FLUIDS.register("depleted_uranium_hexafluoride",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.DEPLETED_URANIUM_HEXAFLUORIDE_TYPE, ModFluids.DEPLETED_URANIUM_HEXAFLUORIDE,
                    ModFluids.FLOWING_DEPLETED_URANIUM_HEXAFLUORIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_DEPLETED_URANIUM_HEXAFLUORIDE = FLUIDS.register("flowing_depleted_uranium_hexafluoride",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.DEPLETED_URANIUM_HEXAFLUORIDE_TYPE, ModFluids.DEPLETED_URANIUM_HEXAFLUORIDE,
                    ModFluids.FLOWING_DEPLETED_URANIUM_HEXAFLUORIDE)));

    // --- Nuclear: the Fission Reactor (see the Nuclear chapter of the Handbook) --- Heavy Water (D2O): from the Heavy
    // Water Tower; a moderator that absorbs far fewer neutrons than water, and a coolant. Hot Coolant and Hot Heavy
    // Water: a pressurized core's coolant on its way to the Steam Generator, carrying its heat (reactor.hotCoolantHeat
    // HU a mB); they can't be placed or carried in buckets. Contaminated Steam: a boiling core's steam, made from its
    // coolant; turbines run on it as High-Pressure Steam, and it's a little radioactive.
    public static final DeferredHolder<FluidType, FluidType> HEAVY_WATER_TYPE = liquidType("heavy_water", 1_107, 1_100, 0.014F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HEAVY_WATER = FLUIDS.register("heavy_water",
            () -> new BaseFlowingFluid.Source(heavyWaterProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HEAVY_WATER = FLUIDS.register("flowing_heavy_water",
            () -> new BaseFlowingFluid.Flowing(heavyWaterProperties()));
    public static final DeferredHolder<FluidType, FluidType> HOT_COOLANT_TYPE = liquidType("hot_coolant", 750, 900, 0.014F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_COOLANT = FLUIDS.register("hot_coolant",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_COOLANT_TYPE, ModFluids.HOT_COOLANT, ModFluids.FLOWING_HOT_COOLANT)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_COOLANT = FLUIDS.register("flowing_hot_coolant",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_COOLANT_TYPE, ModFluids.HOT_COOLANT, ModFluids.FLOWING_HOT_COOLANT)));
    public static final DeferredHolder<FluidType, FluidType> HOT_HEAVY_WATER_TYPE = liquidType("hot_heavy_water", 830, 900, 0.014F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_HEAVY_WATER = FLUIDS.register("hot_heavy_water",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_HEAVY_WATER_TYPE, ModFluids.HOT_HEAVY_WATER, ModFluids.FLOWING_HOT_HEAVY_WATER)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_HEAVY_WATER = FLUIDS.register("flowing_hot_heavy_water",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_HEAVY_WATER_TYPE, ModFluids.HOT_HEAVY_WATER, ModFluids.FLOWING_HOT_HEAVY_WATER)));
    public static final DeferredHolder<FluidType, FluidType> CONTAMINATED_STEAM_TYPE = gasType("contaminated_steam", 560);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CONTAMINATED_STEAM = FLUIDS.register("contaminated_steam",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.CONTAMINATED_STEAM_TYPE, ModFluids.CONTAMINATED_STEAM, ModFluids.FLOWING_CONTAMINATED_STEAM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CONTAMINATED_STEAM = FLUIDS.register("flowing_contaminated_steam",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.CONTAMINATED_STEAM_TYPE, ModFluids.CONTAMINATED_STEAM, ModFluids.FLOWING_CONTAMINATED_STEAM)));

    // --- The mercury line (vanilla Cinnabar roasted in the Chemical Reactor) ---
    // Mercury: a heavy liquid metal (13,534 kg/m3), with its own bucket. It flows slowly and stops a block or two from
    // where it's poured; anything stepping in floats on it (MercuryType) and is poisoned unless it wears a full Hazmat Suit
    // (MercuryBlock). It doesn't burn. Only Tempered tanks, Canisters and Fluid Conduits and up hold it (Containment).
    // Sulfur Dioxide: the gas roasting gives off, made into Sulfuric Acid by the contact process.
    public static final DeferredHolder<FluidType, FluidType> MERCURY_TYPE = FLUID_TYPES.register("mercury", () -> new MercuryType(FluidType.Properties.create()
            .descriptionId("fluid_type.arcforge.mercury")
            .density(13_534)
            .viscosity(1_500)
            .temperature(300)
            .motionScale(0.007)
            .canSwim(false)
            .canDrown(false)
            .canPushEntity(true)
            .canExtinguish(false)
            .canConvertToSource(false)
            .supportsBoating(false)
            .fallDistanceModifier(0.0F)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> MERCURY = FLUIDS.register("mercury",
            () -> new BaseFlowingFluid.Source(mercuryProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_MERCURY = FLUIDS.register("flowing_mercury",
            () -> new BaseFlowingFluid.Flowing(mercuryProperties()));
    // Acetylene: from Calcium Carbide and water (ModMinerals). The hottest gas fuel in the Fuel Burner and Firebox Array
    // (refineryFuels acetyleneHeatPerMb and acetyleneBurnTemperature).
    // Oxy-Acetylene: Acetylene premixed with Oxygen in the Chemical Reactor. It goes where Oxygen goes for oxy-fuel (see
    // OxyFuel and the Arcforge Furnace) and burns hotter: config power.burners.oxyFuel oxyAcetylene*.
    // Hot Exhaust Gas: a Gas Turbine Array's exhaust, its temperature and Carbon Dioxide carried on each stack (see
    // steam.ExhaustGas), for a Heat Recovery Steam Generator.
    public static final DeferredHolder<FluidType, FluidType> HOT_EXHAUST_GAS_TYPE = gasType("hot_exhaust_gas", 873);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_EXHAUST_GAS = FLUIDS.register("hot_exhaust_gas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_EXHAUST_GAS_TYPE, ModFluids.HOT_EXHAUST_GAS, ModFluids.FLOWING_HOT_EXHAUST_GAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_EXHAUST_GAS = FLUIDS.register("flowing_hot_exhaust_gas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_EXHAUST_GAS_TYPE, ModFluids.HOT_EXHAUST_GAS, ModFluids.FLOWING_HOT_EXHAUST_GAS)));
    public static final DeferredHolder<FluidType, FluidType> OXY_ACETYLENE_TYPE = gasType("oxy_acetylene", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> OXY_ACETYLENE = FLUIDS.register("oxy_acetylene",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.OXY_ACETYLENE_TYPE, ModFluids.OXY_ACETYLENE, ModFluids.FLOWING_OXY_ACETYLENE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_OXY_ACETYLENE = FLUIDS.register("flowing_oxy_acetylene",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.OXY_ACETYLENE_TYPE, ModFluids.OXY_ACETYLENE, ModFluids.FLOWING_OXY_ACETYLENE)));
    public static final DeferredHolder<FluidType, FluidType> ACETYLENE_TYPE = gasType("acetylene", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> ACETYLENE = FLUIDS.register("acetylene",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.ACETYLENE_TYPE, ModFluids.ACETYLENE, ModFluids.FLOWING_ACETYLENE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_ACETYLENE = FLUIDS.register("flowing_acetylene",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.ACETYLENE_TYPE, ModFluids.ACETYLENE, ModFluids.FLOWING_ACETYLENE)));
    public static final DeferredHolder<FluidType, FluidType> SULFUR_DIOXIDE_TYPE = gasType("sulfur_dioxide", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SULFUR_DIOXIDE = FLUIDS.register("sulfur_dioxide",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.SULFUR_DIOXIDE_TYPE, ModFluids.SULFUR_DIOXIDE, ModFluids.FLOWING_SULFUR_DIOXIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SULFUR_DIOXIDE = FLUIDS.register("flowing_sulfur_dioxide",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.SULFUR_DIOXIDE_TYPE, ModFluids.SULFUR_DIOXIDE, ModFluids.FLOWING_SULFUR_DIOXIDE)));

    // --- Nuclear: failures, waste, reprocessing and the advanced reactors (the Nuclear chapter of the Handbook) ---
    // Nitrogen Dioxide (a brown gas: ammonia burned over a catalyst, the Ostwald process) and Nitric Acid (it in water;
    // what dissolves spent fuel in the PUREX Plant, caustic in the world like the other acids). High-Level Liquid Waste:
    // the fission products the PUREX Plant and the Salt Processing Unit separate, intensely radioactive and kept in
    // tanks (no block, no bucket) until the Vitrification Plant sets it in glass.
    public static final DeferredHolder<FluidType, FluidType> NITROGEN_DIOXIDE_TYPE = gasType("nitrogen_dioxide", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NITROGEN_DIOXIDE = FLUIDS.register("nitrogen_dioxide",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.NITROGEN_DIOXIDE_TYPE, ModFluids.NITROGEN_DIOXIDE, ModFluids.FLOWING_NITROGEN_DIOXIDE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NITROGEN_DIOXIDE = FLUIDS.register("flowing_nitrogen_dioxide",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.NITROGEN_DIOXIDE_TYPE, ModFluids.NITROGEN_DIOXIDE, ModFluids.FLOWING_NITROGEN_DIOXIDE)));
    public static final DeferredHolder<FluidType, FluidType> NITRIC_ACID_TYPE = liquidType("nitric_acid", 1_410, 1_100, 0.02F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> NITRIC_ACID = FLUIDS.register("nitric_acid",
            () -> new BaseFlowingFluid.Source(nitricAcidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_NITRIC_ACID = FLUIDS.register("flowing_nitric_acid",
            () -> new BaseFlowingFluid.Flowing(nitricAcidProperties()));
    public static final DeferredHolder<FluidType, FluidType> HIGH_LEVEL_WASTE_TYPE = liquidType("high_level_waste", 1_300, 1_400, 0.014F, 0.8, 0.8);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HIGH_LEVEL_WASTE = FLUIDS.register("high_level_waste",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HIGH_LEVEL_WASTE_TYPE, ModFluids.HIGH_LEVEL_WASTE, ModFluids.FLOWING_HIGH_LEVEL_WASTE)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HIGH_LEVEL_WASTE = FLUIDS.register("flowing_high_level_waste",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HIGH_LEVEL_WASTE_TYPE, ModFluids.HIGH_LEVEL_WASTE, ModFluids.FLOWING_HIGH_LEVEL_WASTE)));
    // Lead-Bismuth Eutectic: lead and bismuth melted together (it melts at 125 °C), a lead-bismuth fast reactor's
    // coolant; Hot Lead-Bismuth is it on its way to the Steam Generator at about 900 °C. Fuel Salt: Lithium Fluoride
    // carrying thorium and uranium fluorides, a molten salt reactor's fuel and coolant at once, and carrying its
    // uranium's U-235 assay (as UF6 does); Hot Fuel Salt is it on its way to the Steam Generator. Kept in tanks and
    // pipes only.
    public static final DeferredHolder<FluidType, FluidType> LEAD_BISMUTH_TYPE = liquidType("lead_bismuth", 10_400, 1_800, 0.004F, 0.4, 0.5);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LEAD_BISMUTH = FLUIDS.register("lead_bismuth",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.LEAD_BISMUTH_TYPE, ModFluids.LEAD_BISMUTH, ModFluids.FLOWING_LEAD_BISMUTH)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LEAD_BISMUTH = FLUIDS.register("flowing_lead_bismuth",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.LEAD_BISMUTH_TYPE, ModFluids.LEAD_BISMUTH, ModFluids.FLOWING_LEAD_BISMUTH)));
    public static final DeferredHolder<FluidType, FluidType> HOT_LEAD_BISMUTH_TYPE = liquidType("hot_lead_bismuth", 10_000, 1_500, 0.004F, 0.4, 0.5);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_LEAD_BISMUTH = FLUIDS.register("hot_lead_bismuth",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_LEAD_BISMUTH_TYPE, ModFluids.HOT_LEAD_BISMUTH, ModFluids.FLOWING_HOT_LEAD_BISMUTH)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_LEAD_BISMUTH = FLUIDS.register("flowing_hot_lead_bismuth",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_LEAD_BISMUTH_TYPE, ModFluids.HOT_LEAD_BISMUTH, ModFluids.FLOWING_HOT_LEAD_BISMUTH)));
    public static final DeferredHolder<FluidType, FluidType> FUEL_SALT_TYPE = assayLiquidType("fuel_salt", 2_000, 2_000);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> FUEL_SALT = FLUIDS.register("fuel_salt",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.FUEL_SALT_TYPE, ModFluids.FUEL_SALT, ModFluids.FLOWING_FUEL_SALT)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_FUEL_SALT = FLUIDS.register("flowing_fuel_salt",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.FUEL_SALT_TYPE, ModFluids.FUEL_SALT, ModFluids.FLOWING_FUEL_SALT)));
    public static final DeferredHolder<FluidType, FluidType> HOT_FUEL_SALT_TYPE = liquidType("hot_fuel_salt", 1_950, 1_700, 0.01F, 0.6, 0.7);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_FUEL_SALT = FLUIDS.register("hot_fuel_salt",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_FUEL_SALT_TYPE, ModFluids.HOT_FUEL_SALT, ModFluids.FLOWING_HOT_FUEL_SALT)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_FUEL_SALT = FLUIDS.register("flowing_hot_fuel_salt",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_FUEL_SALT_TYPE, ModFluids.HOT_FUEL_SALT, ModFluids.FLOWING_HOT_FUEL_SALT)));
    // The fusion tier. Gases: Deuterium (Heavy Water split in the Electrolyzer), Tritium (bred from lithium-6; weakly
    // radioactive, and it decays to Helium-3), Helium (from helium-rich Natural Gas in the Cryogenic Distillation
    // Column), Helium-3, Argon (a little of the air), Helium-Rich Natural Gas (from helium-rich deposits) and Fusion
    // Exhaust (what the Cryopumps take out of a fusion reactor: unburnt fuel and helium ash, mixed; its make-up is kept by
    // FusionExhaustPool, per dimension).
    public static final DeferredHolder<FluidType, FluidType> DEUTERIUM_TYPE = gasType("deuterium", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> DEUTERIUM = FLUIDS.register("deuterium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.DEUTERIUM_TYPE, ModFluids.DEUTERIUM, ModFluids.FLOWING_DEUTERIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_DEUTERIUM = FLUIDS.register("flowing_deuterium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.DEUTERIUM_TYPE, ModFluids.DEUTERIUM, ModFluids.FLOWING_DEUTERIUM)));
    public static final DeferredHolder<FluidType, FluidType> TRITIUM_TYPE = gasType("tritium", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> TRITIUM = FLUIDS.register("tritium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.TRITIUM_TYPE, ModFluids.TRITIUM, ModFluids.FLOWING_TRITIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_TRITIUM = FLUIDS.register("flowing_tritium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.TRITIUM_TYPE, ModFluids.TRITIUM, ModFluids.FLOWING_TRITIUM)));
    public static final DeferredHolder<FluidType, FluidType> HELIUM_TYPE = gasType("helium", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HELIUM = FLUIDS.register("helium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HELIUM_TYPE, ModFluids.HELIUM, ModFluids.FLOWING_HELIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HELIUM = FLUIDS.register("flowing_helium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HELIUM_TYPE, ModFluids.HELIUM, ModFluids.FLOWING_HELIUM)));
    // Hot Helium: a fusion reactor's helium coolant on its way out of the wall and blanket (about 900 °C) to a Helium Gas
    // Turbine, which sends it back cooled as Helium.
    public static final DeferredHolder<FluidType, FluidType> HOT_HELIUM_TYPE = gasType("hot_helium", 1_173);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_HELIUM = FLUIDS.register("hot_helium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_HELIUM_TYPE, ModFluids.HOT_HELIUM, ModFluids.FLOWING_HOT_HELIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_HELIUM = FLUIDS.register("flowing_hot_helium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_HELIUM_TYPE, ModFluids.HOT_HELIUM, ModFluids.FLOWING_HOT_HELIUM)));
    public static final DeferredHolder<FluidType, FluidType> HELIUM_3_TYPE = gasType("helium_3", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HELIUM_3 = FLUIDS.register("helium_3",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HELIUM_3_TYPE, ModFluids.HELIUM_3, ModFluids.FLOWING_HELIUM_3)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HELIUM_3 = FLUIDS.register("flowing_helium_3",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HELIUM_3_TYPE, ModFluids.HELIUM_3, ModFluids.FLOWING_HELIUM_3)));
    public static final DeferredHolder<FluidType, FluidType> ARGON_TYPE = gasType("argon", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> ARGON = FLUIDS.register("argon",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.ARGON_TYPE, ModFluids.ARGON, ModFluids.FLOWING_ARGON)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_ARGON = FLUIDS.register("flowing_argon",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.ARGON_TYPE, ModFluids.ARGON, ModFluids.FLOWING_ARGON)));
    public static final DeferredHolder<FluidType, FluidType> HELIUM_RICH_NATURAL_GAS_TYPE = gasType("helium_rich_natural_gas", 293);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HELIUM_RICH_NATURAL_GAS = FLUIDS.register("helium_rich_natural_gas",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HELIUM_RICH_NATURAL_GAS_TYPE, ModFluids.HELIUM_RICH_NATURAL_GAS, ModFluids.FLOWING_HELIUM_RICH_NATURAL_GAS)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HELIUM_RICH_NATURAL_GAS = FLUIDS.register("flowing_helium_rich_natural_gas",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HELIUM_RICH_NATURAL_GAS_TYPE, ModFluids.HELIUM_RICH_NATURAL_GAS, ModFluids.FLOWING_HELIUM_RICH_NATURAL_GAS)));
    public static final DeferredHolder<FluidType, FluidType> FUSION_EXHAUST_TYPE = gasType("fusion_exhaust", 400);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> FUSION_EXHAUST = FLUIDS.register("fusion_exhaust",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.FUSION_EXHAUST_TYPE, ModFluids.FUSION_EXHAUST, ModFluids.FLOWING_FUSION_EXHAUST)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_FUSION_EXHAUST = FLUIDS.register("flowing_fusion_exhaust",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.FUSION_EXHAUST_TYPE, ModFluids.FUSION_EXHAUST, ModFluids.FLOWING_FUSION_EXHAUST)));
    // Cryogenic liquids (the Cryogenic Plant's): Liquid Nitrogen at 77 K and Liquid Helium at 4 K. Kept in tanks and pipes
    // only; ordinary tanks lose them as they boil off (#arcforge:cryogenic, see CryogenicBoilOff), Cryogenic Tanks don't.
    public static final DeferredHolder<FluidType, FluidType> LIQUID_NITROGEN_TYPE = cryogenicType("liquid_nitrogen", 808, 160, 77);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIQUID_NITROGEN = FLUIDS.register("liquid_nitrogen",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.LIQUID_NITROGEN_TYPE, ModFluids.LIQUID_NITROGEN, ModFluids.FLOWING_LIQUID_NITROGEN)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIQUID_NITROGEN = FLUIDS.register("flowing_liquid_nitrogen",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.LIQUID_NITROGEN_TYPE, ModFluids.LIQUID_NITROGEN, ModFluids.FLOWING_LIQUID_NITROGEN)));
    public static final DeferredHolder<FluidType, FluidType> LIQUID_HELIUM_TYPE = cryogenicType("liquid_helium", 125, 30, 4);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIQUID_HELIUM = FLUIDS.register("liquid_helium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.LIQUID_HELIUM_TYPE, ModFluids.LIQUID_HELIUM, ModFluids.FLOWING_LIQUID_HELIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIQUID_HELIUM = FLUIDS.register("flowing_liquid_helium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.LIQUID_HELIUM_TYPE, ModFluids.LIQUID_HELIUM, ModFluids.FLOWING_LIQUID_HELIUM)));
    // Lead-Lithium: lead with lithium-6 melted into it (it melts at 235 °C), the fusion reactor's breeding blanket's
    // breeder and coolant; Hot Lead-Lithium is it on its way out of the blanket to the Steam Generator. Kept in tanks and
    // pipes only.
    public static final DeferredHolder<FluidType, FluidType> LEAD_LITHIUM_TYPE = liquidType("lead_lithium", 9_700, 1_700, 0.004F, 0.4, 0.5);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LEAD_LITHIUM = FLUIDS.register("lead_lithium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.LEAD_LITHIUM_TYPE, ModFluids.LEAD_LITHIUM, ModFluids.FLOWING_LEAD_LITHIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LEAD_LITHIUM = FLUIDS.register("flowing_lead_lithium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.LEAD_LITHIUM_TYPE, ModFluids.LEAD_LITHIUM, ModFluids.FLOWING_LEAD_LITHIUM)));
    public static final DeferredHolder<FluidType, FluidType> HOT_LEAD_LITHIUM_TYPE = liquidType("hot_lead_lithium", 9_300, 1_300, 0.004F, 0.4, 0.5);
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_LEAD_LITHIUM = FLUIDS.register("hot_lead_lithium",
            () -> new BaseFlowingFluid.Source(gasProperties(ModFluids.HOT_LEAD_LITHIUM_TYPE, ModFluids.HOT_LEAD_LITHIUM, ModFluids.FLOWING_HOT_LEAD_LITHIUM)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_LEAD_LITHIUM = FLUIDS.register("flowing_hot_lead_lithium",
            () -> new BaseFlowingFluid.Flowing(gasProperties(ModFluids.HOT_LEAD_LITHIUM_TYPE, ModFluids.HOT_LEAD_LITHIUM, ModFluids.FLOWING_HOT_LEAD_LITHIUM)));
    // Corium: a melted core (see CoriumBlock). It glows (light 15), runs like slow lava, can't be picked up in a bucket.
    public static final DeferredHolder<FluidType, FluidType> CORIUM_TYPE = FLUID_TYPES.register("corium", () -> new LiquidType(FluidType.Properties.create()
            .descriptionId("fluid_type.arcforge.corium")
            .density(8_000)
            .viscosity(20_000)
            .temperature(3_000)
            .lightLevel(15)
            .motionScale(0.002)
            .canSwim(false)
            .canDrown(false)
            .canPushEntity(true)
            .canExtinguish(false)
            .canConvertToSource(false)
            .supportsBoating(false)
            .fallDistanceModifier(0.0F)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA), 0.002F, 0.3, 0.3));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CORIUM = FLUIDS.register("corium",
            () -> new BaseFlowingFluid.Source(coriumProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CORIUM = FLUIDS.register("flowing_corium",
            () -> new BaseFlowingFluid.Flowing(coriumProperties()));

    // Heavy and slow: a block or two from where it pours, every 20 ticks.
    private static BaseFlowingFluid.Properties mercuryProperties() {
        return new BaseFlowingFluid.Properties(MERCURY_TYPE, MERCURY, FLOWING_MERCURY)
                .bucket(ModItems.MERCURY_BUCKET)
                .block(ModBlocks.MERCURY)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(3)
                .tickRate(20)
                .explosionResistance(100.0F);
    }

    // Spreads 3 blocks, every 10 ticks, like the acids.
    private static BaseFlowingFluid.Properties nitricAcidProperties() {
        return new BaseFlowingFluid.Properties(NITRIC_ACID_TYPE, NITRIC_ACID, FLOWING_NITRIC_ACID)
                .bucket(ModItems.NITRIC_ACID_BUCKET)
                .block(ModBlocks.NITRIC_ACID)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Slower than lava: a block or two from where it pours, every 40 ticks.
    private static BaseFlowingFluid.Properties coriumProperties() {
        return new BaseFlowingFluid.Properties(CORIUM_TYPE, CORIUM, FLOWING_CORIUM)
                .block(ModBlocks.CORIUM)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(3)
                .tickRate(40)
                .explosionResistance(100.0F);
    }

    // A liquid (as liquidType, but kept in tanks) whose stacks carry a U-235 assay, shown in its name.
    private static DeferredHolder<FluidType, FluidType> assayLiquidType(String name, int density, int viscosity) {
        return FLUID_TYPES.register(name, () -> new LiquidType(FluidType.Properties.create()
                .descriptionId("fluid_type.arcforge." + name)
                .density(density)
                .viscosity(viscosity)
                .temperature(900)
                .motionScale(0.007)
                .canSwim(false)
                .canDrown(true)
                .canPushEntity(true)
                .canExtinguish(false)
                .canConvertToSource(false)
                .supportsBoating(false)
                .fallDistanceModifier(0.0F), 0.01F, 0.6, 0.7) {
            @Override
            public net.minecraft.network.chat.Component getDescription(net.neoforged.neoforge.fluids.FluidStack stack) {
                Integer assay = stack.get(ModDataComponents.U235_ASSAY.get());
                net.minecraft.network.chat.Component base = super.getDescription(stack);
                return assay != null ? net.minecraft.network.chat.Component.translatable("fluid_type.arcforge.with_assay", base,
                        net.zagdrath.arcforge.nuclear.Enrichment.percent(assay)) : base;
            }
        });
    }

    // Moves like water.
    private static BaseFlowingFluid.Properties heavyWaterProperties() {
        return new BaseFlowingFluid.Properties(HEAVY_WATER_TYPE, HEAVY_WATER, FLOWING_HEAVY_WATER)
                .bucket(ModItems.HEAVY_WATER_BUCKET)
                .block(ModBlocks.HEAVY_WATER)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Spreads 3 blocks, every 10 ticks, like the acids.
    private static BaseFlowingFluid.Properties uranylSulfateProperties() {
        return new BaseFlowingFluid.Properties(URANYL_SULFATE_SOLUTION_TYPE, URANYL_SULFATE_SOLUTION, FLOWING_URANYL_SULFATE_SOLUTION)
                .bucket(ModItems.URANYL_SULFATE_SOLUTION_BUCKET)
                .block(ModBlocks.URANYL_SULFATE_SOLUTION)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties hydrofluoricAcidProperties() {
        return new BaseFlowingFluid.Properties(HYDROFLUORIC_ACID_TYPE, HYDROFLUORIC_ACID, FLOWING_HYDROFLUORIC_ACID)
                .bucket(ModItems.HYDROFLUORIC_ACID_BUCKET)
                .block(ModBlocks.HYDROFLUORIC_ACID)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // A gas (as gasType) whose stacks carry a U-235 assay: its name shows it, "Uranium Hexafluoride (4.5% U-235)".
    private static DeferredHolder<FluidType, FluidType> assayGasType(String name, int kelvin) {
        return FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type.arcforge." + name)
                .density(-500)
                .viscosity(200)
                .temperature(kelvin)
                .canSwim(false)
                .canDrown(false)
                .canPushEntity(false)
                .canExtinguish(false)
                .canConvertToSource(false)
                .supportsBoating(false)) {
            @Override
            public net.minecraft.network.chat.Component getDescription(net.neoforged.neoforge.fluids.FluidStack stack) {
                int assay = net.zagdrath.arcforge.nuclear.Enrichment.assay(stack);
                net.minecraft.network.chat.Component base = super.getDescription(stack);
                return assay > 0 ? net.minecraft.network.chat.Component.translatable("fluid_type.arcforge.with_assay", base,
                        net.zagdrath.arcforge.nuclear.Enrichment.percent(assay)) : base;
            }
        });
    }

    // Negative density marks a gas (see Gases); temperature in kelvin.
    private static DeferredHolder<FluidType, FluidType> gasType(String name, int kelvin) {
        return FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type.arcforge." + name)
                .density(-500)
                .viscosity(200)
                .temperature(kelvin)
                .canSwim(false)
                .canDrown(false)
                .canPushEntity(false)
                .canExtinguish(false)
                .canConvertToSource(false)
                .supportsBoating(false)));
    }

    // A cryogenic liquid: thin, cold, kept in tanks (no block or bucket).
    private static DeferredHolder<FluidType, FluidType> cryogenicType(String name, int density, int viscosity, int kelvin) {
        return FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid_type.arcforge." + name)
                .density(density)
                .viscosity(viscosity)
                .temperature(kelvin)
                .canSwim(false)
                .canDrown(false)
                .canPushEntity(false)
                .canExtinguish(true)
                .canConvertToSource(false)
                .supportsBoating(false)));
    }

    // No block and no bucket: a gas can't be placed or carried.
    private static BaseFlowingFluid.Properties gasProperties(DeferredHolder<FluidType, FluidType> type,
            DeferredHolder<Fluid, ? extends Fluid> source, DeferredHolder<Fluid, ? extends Fluid> flowing) {
        return new BaseFlowingFluid.Properties(type, source, flowing);
    }

    // A liquid like creosote: swimmable, carried in buckets. speed and the drags set how it moves entities (see
    // LiquidType).
    private static DeferredHolder<FluidType, FluidType> liquidType(String name, int density, int viscosity, float speed, double horizontalDrag, double verticalDrag) {
        return FLUID_TYPES.register(name, () -> new LiquidType(FluidType.Properties.create()
                .descriptionId("fluid_type.arcforge." + name)
                .density(density)
                .viscosity(viscosity)
                .temperature(300)
                .motionScale(0.007)
                .canSwim(true)
                .canDrown(true)
                .canPushEntity(true)
                .canExtinguish(false)
                .canConvertToSource(false)
                .supportsBoating(false)
                .fallDistanceModifier(0.0F)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY), speed, horizontalDrag, verticalDrag));
    }

    // Thin: spreads 4 blocks, every 5 ticks, like water.
    private static BaseFlowingFluid.Properties naphthaProperties() {
        return new BaseFlowingFluid.Properties(NAPHTHA_TYPE, NAPHTHA, FLOWING_NAPHTHA)
                .bucket(ModItems.NAPHTHA_BUCKET)
                .block(ModBlocks.NAPHTHA)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties ethanolProperties() {
        return new BaseFlowingFluid.Properties(ETHANOL_TYPE, ETHANOL, FLOWING_ETHANOL)
                .bucket(ModItems.ETHANOL_BUCKET)
                .block(ModBlocks.ETHANOL)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Slower than water: spreads 3 blocks, every 15 ticks, like Light Oil.
    private static BaseFlowingFluid.Properties seedOilProperties() {
        return new BaseFlowingFluid.Properties(SEED_OIL_TYPE, SEED_OIL, FLOWING_SEED_OIL)
                .bucket(ModItems.SEED_OIL_BUCKET)
                .block(ModBlocks.SEED_OIL)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(15)
                .explosionResistance(100.0F);
    }

    // Like water: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties nutrientSolutionProperties() {
        return new BaseFlowingFluid.Properties(NUTRIENT_SOLUTION_TYPE, NUTRIENT_SOLUTION, FLOWING_NUTRIENT_SOLUTION)
                .bucket(ModItems.NUTRIENT_SOLUTION_BUCKET)
                .block(ModBlocks.NUTRIENT_SOLUTION)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Between water and Seed Oil: spreads 3 blocks, every 10 ticks.
    private static BaseFlowingFluid.Properties biodieselProperties() {
        return new BaseFlowingFluid.Properties(BIODIESEL_TYPE, BIODIESEL, FLOWING_BIODIESEL)
                .bucket(ModItems.BIODIESEL_BUCKET)
                .block(ModBlocks.BIODIESEL)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties lightOilProperties() {
        return new BaseFlowingFluid.Properties(LIGHT_OIL_TYPE, LIGHT_OIL, FLOWING_LIGHT_OIL)
                .bucket(ModItems.LIGHT_OIL_BUCKET)
                .block(ModBlocks.LIGHT_OIL)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(15)
                .explosionResistance(100.0F);
    }

    // Slow like lava.
    private static BaseFlowingFluid.Properties heavyOilProperties() {
        return new BaseFlowingFluid.Properties(HEAVY_OIL_TYPE, HEAVY_OIL, FLOWING_HEAVY_OIL)
                .bucket(ModItems.HEAVY_OIL_BUCKET)
                .block(ModBlocks.HEAVY_OIL)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(30)
                .explosionResistance(100.0F);
    }

    // Slow like Heavy Oil: spreads 2 blocks, every 25 ticks.
    private static BaseFlowingFluid.Properties crudeOilProperties() {
        return new BaseFlowingFluid.Properties(CRUDE_OIL_TYPE, CRUDE_OIL, FLOWING_CRUDE_OIL)
                .bucket(ModItems.CRUDE_OIL_BUCKET)
                .block(ModBlocks.CRUDE_OIL)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(25)
                .explosionResistance(100.0F);
    }

    // As Crude Oil: spreads 2 blocks, every 25 ticks.
    private static BaseFlowingFluid.Properties sourCrudeOilProperties() {
        return new BaseFlowingFluid.Properties(SOUR_CRUDE_OIL_TYPE, SOUR_CRUDE_OIL, FLOWING_SOUR_CRUDE_OIL)
                .bucket(ModItems.SOUR_CRUDE_OIL_BUCKET)
                .block(ModBlocks.SOUR_CRUDE_OIL)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(25)
                .explosionResistance(100.0F);
    }

    // As Kerosene.
    private static BaseFlowingFluid.Properties sourKeroseneProperties() {
        return new BaseFlowingFluid.Properties(SOUR_KEROSENE_TYPE, SOUR_KEROSENE, FLOWING_SOUR_KEROSENE)
                .bucket(ModItems.SOUR_KEROSENE_BUCKET)
                .block(ModBlocks.SOUR_KEROSENE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // As Diesel.
    private static BaseFlowingFluid.Properties sourDieselProperties() {
        return new BaseFlowingFluid.Properties(SOUR_DIESEL_TYPE, SOUR_DIESEL, FLOWING_SOUR_DIESEL)
                .bucket(ModItems.SOUR_DIESEL_BUCKET)
                .block(ModBlocks.SOUR_DIESEL)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Thin, like Naphtha: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties keroseneProperties() {
        return new BaseFlowingFluid.Properties(KEROSENE_TYPE, KEROSENE, FLOWING_KEROSENE)
                .bucket(ModItems.KEROSENE_BUCKET)
                .block(ModBlocks.KEROSENE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Thinner than Kerosene: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties gasolineProperties() {
        return new BaseFlowingFluid.Properties(GASOLINE_TYPE, GASOLINE, FLOWING_GASOLINE)
                .bucket(ModItems.GASOLINE_BUCKET)
                .block(ModBlocks.GASOLINE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // An oil: spreads 2 blocks, every 20 ticks.
    private static BaseFlowingFluid.Properties lubricantProperties() {
        return new BaseFlowingFluid.Properties(LUBRICANT_TYPE, LUBRICANT, FLOWING_LUBRICANT)
                .bucket(ModItems.LUBRICANT_BUCKET)
                .block(ModBlocks.LUBRICANT)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(20)
                .explosionResistance(100.0F);
    }

    // A little thicker than water: spreads 3 blocks, every 10 ticks, like Biodiesel.
    private static BaseFlowingFluid.Properties dieselProperties() {
        return new BaseFlowingFluid.Properties(DIESEL_TYPE, DIESEL, FLOWING_DIESEL)
                .bucket(ModItems.DIESEL_BUCKET)
                .block(ModBlocks.DIESEL)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Tar: spreads 1 block, every 40 ticks.
    private static BaseFlowingFluid.Properties bitumenProperties() {
        return new BaseFlowingFluid.Properties(BITUMEN_TYPE, BITUMEN, FLOWING_BITUMEN)
                .bucket(ModItems.BITUMEN_BUCKET)
                .block(ModBlocks.BITUMEN)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(3)
                .tickRate(40)
                .explosionResistance(100.0F);
    }

    // Like water: spreads 4 blocks, every 5 ticks.
    // Thick, like Seed Oil: spreads 3 blocks, every 15 ticks.
    private static BaseFlowingFluid.Properties latexProperties() {
        return new BaseFlowingFluid.Properties(LATEX_TYPE, LATEX, FLOWING_LATEX)
                .bucket(ModItems.LATEX_BUCKET)
                .block(ModBlocks.LATEX)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(15)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties seawaterProperties() {
        return new BaseFlowingFluid.Properties(SEAWATER_TYPE, SEAWATER, FLOWING_SEAWATER)
                .bucket(ModItems.SEAWATER_BUCKET)
                .block(ModBlocks.SEAWATER)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Like water: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties liquidExperienceProperties() {
        return new BaseFlowingFluid.Properties(LIQUID_EXPERIENCE_TYPE, LIQUID_EXPERIENCE, FLOWING_LIQUID_EXPERIENCE)
                .bucket(ModItems.LIQUID_EXPERIENCE_BUCKET)
                .block(ModBlocks.LIQUID_EXPERIENCE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Like water: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties brineProperties() {
        return new BaseFlowingFluid.Properties(BRINE_TYPE, BRINE, FLOWING_BRINE)
                .bucket(ModItems.BRINE_BUCKET)
                .block(ModBlocks.BRINE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Like Brine.
    private static BaseFlowingFluid.Properties lithiumBrineProperties() {
        return new BaseFlowingFluid.Properties(LITHIUM_BRINE_TYPE, LITHIUM_BRINE, FLOWING_LITHIUM_BRINE)
                .bucket(ModItems.LITHIUM_BRINE_BUCKET)
                .block(ModBlocks.LITHIUM_BRINE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Runs like Brine.
    private static BaseFlowingFluid.Properties potashBrineProperties() {
        return new BaseFlowingFluid.Properties(POTASH_BRINE_TYPE, POTASH_BRINE, FLOWING_POTASH_BRINE)
                .bucket(ModItems.POTASH_BRINE_BUCKET)
                .block(ModBlocks.POTASH_BRINE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    // Runs like Lye.
    private static BaseFlowingFluid.Properties potassiumHydroxideSolutionProperties() {
        return new BaseFlowingFluid.Properties(POTASSIUM_HYDROXIDE_SOLUTION_TYPE, POTASSIUM_HYDROXIDE_SOLUTION, FLOWING_POTASSIUM_HYDROXIDE_SOLUTION)
                .bucket(ModItems.POTASSIUM_HYDROXIDE_SOLUTION_BUCKET)
                .block(ModBlocks.POTASSIUM_HYDROXIDE_SOLUTION)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // A little thicker than water: spreads 3 blocks, every 10 ticks.
    private static BaseFlowingFluid.Properties lyeProperties() {
        return new BaseFlowingFluid.Properties(LYE_TYPE, LYE, FLOWING_LYE)
                .bucket(ModItems.LYE_BUCKET)
                .block(ModBlocks.LYE)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Spreads 3 blocks, every 10 ticks, like Sulfuric Acid.
    // Thick as honey: spreads 2 blocks, every 30 ticks.
    private static BaseFlowingFluid.Properties sodiumSilicateProperties() {
        return new BaseFlowingFluid.Properties(SODIUM_SILICATE_TYPE, SODIUM_SILICATE, FLOWING_SODIUM_SILICATE)
                .bucket(ModItems.SODIUM_SILICATE_BUCKET)
                .block(ModBlocks.SODIUM_SILICATE)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(30)
                .explosionResistance(100.0F);
    }

    // Thin: spreads 4 blocks, every 5 ticks.
    private static BaseFlowingFluid.Properties trichlorosilaneProperties() {
        return new BaseFlowingFluid.Properties(TRICHLOROSILANE_TYPE, TRICHLOROSILANE, FLOWING_TRICHLOROSILANE)
                .bucket(ModItems.TRICHLOROSILANE_BUCKET)
                .block(ModBlocks.TRICHLOROSILANE)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties hydrochloricAcidProperties() {
        return new BaseFlowingFluid.Properties(HYDROCHLORIC_ACID_TYPE, HYDROCHLORIC_ACID, FLOWING_HYDROCHLORIC_ACID)
                .bucket(ModItems.HYDROCHLORIC_ACID_BUCKET)
                .block(ModBlocks.HYDROCHLORIC_ACID)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Spreads 3 blocks, every 10 ticks.
    private static BaseFlowingFluid.Properties sulfuricAcidProperties() {
        return new BaseFlowingFluid.Properties(SULFURIC_ACID_TYPE, SULFURIC_ACID, FLOWING_SULFURIC_ACID)
                .bucket(ModItems.SULFURIC_ACID_BUCKET)
                .block(ModBlocks.SULFURIC_ACID)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(1)
                .tickRate(10)
                .explosionResistance(100.0F);
    }

    // Spreads 2 blocks, every 20 ticks.
    private static BaseFlowingFluid.Properties slurryProperties(OreSlurry slurry, boolean dirty) {
        Slurry fluids = dirty ? dirtySlurry(slurry) : slurry(slurry);
        return new BaseFlowingFluid.Properties(fluids.type(), fluids.source(), fluids.flowing())
                .bucket(dirty ? ModItems.dirtySlurryBucket(slurry) : ModItems.slurryBucket(slurry))
                .block(dirty ? ModBlocks.dirtySlurryBlock(slurry) : ModBlocks.slurryBlock(slurry))
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(20)
                .explosionResistance(100.0F);
    }

    // Slow like lava: spreads 2 blocks, every 30 ticks.
    private static BaseFlowingFluid.Properties creosoteProperties() {
        return new BaseFlowingFluid.Properties(CREOSOTE_TYPE, CREOSOTE, FLOWING_CREOSOTE)
                .bucket(ModItems.CREOSOTE_BUCKET)
                .block(ModBlocks.CREOSOTE)
                .slopeFindDistance(2)
                .levelDecreasePerBlock(2)
                .tickRate(30)
                .explosionResistance(100.0F);
    }

    // Entities in a modded fluid only move if its type moves them (NeoForge applies water or lava
    // movement to those fluids alone), so without this they freeze in place. speed is how hard they
    // swim, and the drags how much of their movement is kept each tick (water keeps 0.8): creosote is
    // thick, slower than water and a little freer than lava. Entities sink slowly, can swim up and
    // climb out at an edge.
    private static class LiquidType extends FluidType {
        private final float speed;
        private final double horizontalDrag;
        private final double verticalDrag;

        LiquidType(Properties properties, float speed, double horizontalDrag, double verticalDrag) {
            super(properties);
            this.speed = speed;
            this.horizontalDrag = horizontalDrag;
            this.verticalDrag = verticalDrag;
        }

        @Override
        public boolean move(LivingEntity entity, Vec3 input, double gravity) {
            boolean falling = entity.getDeltaMovement().y <= 0.0;
            double oldY = entity.getY();
            entity.moveRelative(speed, input);
            entity.move(MoverType.SELF, entity.getDeltaMovement());
            Vec3 movement = entity.getDeltaMovement().multiply(horizontalDrag, verticalDrag, horizontalDrag);
            entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, falling, movement));
            // Pushing against a ledge while in the fluid hops the entity out, as in water and lava.
            Vec3 after = entity.getDeltaMovement();
            if (entity.horizontalCollision && entity.isFree(after.x, after.y + 0.6 - entity.getY() + oldY, after.z)) {
                entity.setDeltaMovement(after.x, 0.3, after.z);
            }
            return true;
        }
    }

    // Mercury: far denser than anything that wades in, so it holds them up. Movement is a thick liquid's (LiquidType's
    // drags); on top, anything more than a fifth of a block deep is pushed back up, so mobs and players ride on the
    // surface instead of sinking, and can walk out at an edge. Dropped items float on it as on any modded fluid.
    private static class MercuryType extends LiquidType {
        private static final double FLOAT_DEPTH = 0.2;
        private static final double LIFT = 0.08;
        private static final double MAX_RISE = 0.25;

        MercuryType(Properties properties) {
            super(properties, 0.015F, 0.55, 0.55);
        }

        @Override
        public boolean move(LivingEntity entity, Vec3 input, double gravity) {
            super.move(entity, input, gravity);
            if (entity.getFluidTypeHeight(this) > FLOAT_DEPTH) {
                Vec3 movement = entity.getDeltaMovement();
                entity.setDeltaMovement(movement.x, Math.min(movement.y + LIFT, MAX_RISE), movement.z);
            }
            return true;
        }
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }
}
