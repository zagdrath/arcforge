/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

// Common config for Arcforge. Values are read when machines tick, so most changes apply without a restart.
public class ArcforgeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Heat sources, heat transfer and the machines that turn heat into FE.").push("power");
    }

    public static final ModConfigSpec.DoubleValue POWER_GENERATION_MULTIPLIER = BUILDER
            .comment("Multiplies the FE every generator makes (the Combustion Plant, Thermoelectric Plant, Steam Turbine Array and",
                    "Gas Turbine Array), where it makes it. Heat (HU) and steam aren't multiplied, so the heat -> steam -> FE chain",
                    "is only multiplied once. Output caps and FE buffers grow with it, and the Electrolyzer's energy floor follows",
                    "it, so hydrogen still never makes free power.")
            .defineInRange("generationMultiplier", 1.0, 0.1, 100.0);

    static {
        BUILDER.comment("Energy Conduits: FE/t a network of each tier moves (a network runs at its lowest tier), and the FE each conduit",
                "holds (one tick's worth).").push("energyConduits");
    }

    public static final ModConfigSpec.IntValue ENERGY_CONDUIT_WROUGHT = BUILDER.defineInRange("wrought",
            net.zagdrath.arcforge.conduit.ConduitTier.WROUGHT.defaultEnergyPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CONDUIT_TEMPERED = BUILDER.defineInRange("tempered",
            net.zagdrath.arcforge.conduit.ConduitTier.TEMPERED.defaultEnergyPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CONDUIT_HARDENED = BUILDER.defineInRange("hardened",
            net.zagdrath.arcforge.conduit.ConduitTier.HARDENED.defaultEnergyPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CONDUIT_ARCFORGED = BUILDER.defineInRange("arcforged",
            net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.defaultEnergyPerTick(), 1, 2_000_000);
    // A power plant's trunk line (energy only).
    public static final ModConfigSpec.IntValue ENERGY_CONDUIT_SUPERCONDUCTING = BUILDER.defineInRange("superconducting",
            net.zagdrath.arcforge.conduit.ConduitTier.SUPERCONDUCTING.defaultEnergyPerTick(), 1, 100_000_000);

    static {
        BUILDER.pop();
        BUILDER.comment("Energy Cells: FE/t each tier takes in or gives out (each way).").push("energyCells");
    }

    public static final ModConfigSpec.IntValue ENERGY_CELL_RATE_WROUGHT = BUILDER.defineInRange("wrought",
            net.zagdrath.arcforge.conduit.ConduitTier.WROUGHT.defaultCellRate(), 1, 100_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CELL_RATE_TEMPERED = BUILDER.defineInRange("tempered",
            net.zagdrath.arcforge.conduit.ConduitTier.TEMPERED.defaultCellRate(), 1, 100_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CELL_RATE_HARDENED = BUILDER.defineInRange("hardened",
            net.zagdrath.arcforge.conduit.ConduitTier.HARDENED.defaultCellRate(), 1, 100_000_000);
    public static final ModConfigSpec.IntValue ENERGY_CELL_RATE_ARCFORGED = BUILDER.defineInRange("arcforged",
            net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.defaultCellRate(), 1, 100_000_000);

    static {
        BUILDER.pop();
    }

    // The Energy Conduit's FE/t for a tier.
    public static int energyConduitRate(net.zagdrath.arcforge.conduit.ConduitTier tier) {
        return switch (tier) {
            case WROUGHT -> ENERGY_CONDUIT_WROUGHT.getAsInt();
            case TEMPERED -> ENERGY_CONDUIT_TEMPERED.getAsInt();
            case HARDENED -> ENERGY_CONDUIT_HARDENED.getAsInt();
            case ARCFORGED -> ENERGY_CONDUIT_ARCFORGED.getAsInt();
            case SUPERCONDUCTING -> ENERGY_CONDUIT_SUPERCONDUCTING.getAsInt();
        };
    }

    // An Energy Cell's FE/t each way for a tier.
    public static int energyCellRate(net.zagdrath.arcforge.conduit.ConduitTier tier) {
        return switch (tier) {
            case WROUGHT -> ENERGY_CELL_RATE_WROUGHT.getAsInt();
            case TEMPERED -> ENERGY_CELL_RATE_TEMPERED.getAsInt();
            case HARDENED -> ENERGY_CELL_RATE_HARDENED.getAsInt();
            case ARCFORGED, SUPERCONDUCTING -> ENERGY_CELL_RATE_ARCFORGED.getAsInt();
        };
    }


    // The tier's Lithium Cell capacity (FE).
    public static long lithiumCellCapacity(net.zagdrath.arcforge.conduit.ConduitTier tier) {
        return switch (tier) {
            case WROUGHT -> LITHIUM_CELL_WROUGHT.getAsLong();
            case TEMPERED -> LITHIUM_CELL_TEMPERED.getAsLong();
            case HARDENED -> LITHIUM_CELL_HARDENED.getAsLong();
            case ARCFORGED, SUPERCONDUCTING -> LITHIUM_CELL_ARCFORGED.getAsLong();
        };
    }

    // The tier's Power Regulator transfer (FE/t).
    public static int powerRegulatorTransfer(net.zagdrath.arcforge.conduit.ConduitTier tier) {
        return switch (tier) {
            case WROUGHT -> POWER_REGULATOR_WROUGHT.getAsInt();
            case TEMPERED -> POWER_REGULATOR_TEMPERED.getAsInt();
            case HARDENED -> POWER_REGULATOR_HARDENED.getAsInt();
            case ARCFORGED, SUPERCONDUCTING -> POWER_REGULATOR_ARCFORGED.getAsInt();
        };
    }

    static {
        BUILDER.comment("Heat (HU) shared by every heat machine. A machine's temperature rises from 20°C when its heat",
                "buffer is empty to its maximum temperature when full, and heat only flows from hotter to colder.").push("heat");
    }

    public static final ModConfigSpec.IntValue HEAT_CONTACT_RATE = BUILDER
            .comment("Most HU/t a heat face pushes into a touching machine's heat face (without a thermodynamic conduit).")
            .defineInRange("contactTransferRate", 100, 1, 1_000_000);

    static {
        BUILDER.comment("Thermodynamic Conduits: HU/t a network of each tier moves (a network runs at its lowest tier), and the heat",
                "each conduit holds (one tick's worth). Heat Cells and Thermal Capsules keep their own rates.").push("thermodynamicConduits");
    }

    public static final ModConfigSpec.IntValue THERMAL_CONDUIT_WROUGHT = BUILDER.defineInRange("wrought",
            net.zagdrath.arcforge.conduit.ConduitTier.WROUGHT.defaultHeatPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue THERMAL_CONDUIT_TEMPERED = BUILDER.defineInRange("tempered",
            net.zagdrath.arcforge.conduit.ConduitTier.TEMPERED.defaultHeatPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue THERMAL_CONDUIT_HARDENED = BUILDER.defineInRange("hardened",
            net.zagdrath.arcforge.conduit.ConduitTier.HARDENED.defaultHeatPerTick(), 1, 2_000_000);
    public static final ModConfigSpec.IntValue THERMAL_CONDUIT_ARCFORGED = BUILDER.defineInRange("arcforged",
            net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.defaultHeatPerTick(), 1, 2_000_000);

    static {
        BUILDER.pop();
        BUILDER.comment("Heat Pipe: Heat Pipes in a straight line form one pipe that joins the heat ports or heat faces at its two ends,",
                "carrying heat from the hotter end to the colder one and losing some per block of length.").push("heatPipe");
    }

    public static final ModConfigSpec.IntValue HEAT_PIPE_RATE = BUILDER
            .comment("Most HU/t a pipe draws from its hotter end.")
            .defineInRange("ratePerTick", 262_144, 1, 100_000_000);

    public static final ModConfigSpec.IntValue HEAT_PIPE_MAX_LENGTH = BUILDER
            .comment("Most blocks in one pipe. A longer straight line is split into pipes of this length, which don't pass heat on to",
                    "each other.")
            .defineInRange("maxLength", 32, 1, 256);

    public static final ModConfigSpec.DoubleValue HEAT_PIPE_LOSS_PER_BLOCK = BUILDER
            .comment("Percent of the heat lost per block of the pipe's length (0.5: a 32-block pipe delivers about 85%).")
            .defineInRange("lossPercentPerBlock", 0.5, 0.0, 100.0);

    static {
        BUILDER.pop();
        BUILDER.pop();
        BUILDER.comment("\"Limited by connections\": the warning a heat, FE or steam producer shows (GUI and Jade) when what's connected",
                "holds its output back: its buffer stays nearly full while it gives out less than it could, for a while.").push("outputLimit");
    }

    public static final ModConfigSpec.IntValue OUTPUT_LIMIT_FULL_PERCENT = BUILDER
            .comment("How full (percent of what it can hold) its buffer must be.")
            .defineInRange("bufferFullPercent", 90, 1, 100);

    public static final ModConfigSpec.IntValue OUTPUT_LIMIT_SHORTFALL_PERCENT = BUILDER
            .comment("How far below what it could give out (percent) its output must be.")
            .defineInRange("shortfallPercent", 5, 1, 99);

    public static final ModConfigSpec.IntValue OUTPUT_LIMIT_DELAY = BUILDER
            .comment("Ticks that must last before the warning shows (100: 5 seconds).")
            .defineInRange("delayTicks", 100, 1, 12_000);

    static {
        BUILDER.pop();
    }

    // The Thermodynamic Conduit's HU/t for a tier.
    public static int thermodynamicConduitRate(net.zagdrath.arcforge.conduit.ConduitTier tier) {
        return switch (tier) {
            case WROUGHT -> THERMAL_CONDUIT_WROUGHT.getAsInt();
            case TEMPERED -> THERMAL_CONDUIT_TEMPERED.getAsInt();
            case HARDENED -> THERMAL_CONDUIT_HARDENED.getAsInt();
            case ARCFORGED, SUPERCONDUCTING -> THERMAL_CONDUIT_ARCFORGED.getAsInt();
        };
    }

    static {
        BUILDER.comment("Machines and arrays that burn fuel for heat or FE, and the options they share.").push("burners");
    }

    static {
        BUILDER.comment("Combustion Plant: burns coal, charcoal and coal blocks (#arcforge:combustion_fuel) straight into FE.")
                .push("combustionPlant");
    }

    public static final ModConfigSpec.IntValue COMBUSTION_PLANT_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 50_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue COMBUSTION_PLANT_ENERGY_PER_TICK = BUILDER
            .comment("FE/t made while burning.")
            .defineInRange("energyPerTick", 40, 1, 1_000_000);

    public static final ModConfigSpec.IntValue COMBUSTION_PLANT_MAX_OUTPUT = BUILDER
            .comment("Most FE/t pushed out of energy faces (shared across them).")
            .defineInRange("maxEnergyOutput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.DoubleValue COMBUSTION_PLANT_BURN_SPEED = BUILDER
            .comment("How much faster than a vanilla furnace fuel burns (2 = coal lasts 800 ticks instead of 1,600).")
            .defineInRange("burnSpeed", 2.0, 0.1, 100.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Firebox: burns coal, charcoal and coal blocks (#arcforge:combustion_fuel) into heat (HU).")
                .push("firebox");
    }

    public static final ModConfigSpec.IntValue FIREBOX_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 40_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue FIREBOX_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_100, 21, 10_000);

    public static final ModConfigSpec.IntValue FIREBOX_HEAT_PER_TICK = BUILDER
            .comment("HU/t made while burning.")
            .defineInRange("heatPerTick", 80, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue FIREBOX_BURN_SPEED = BUILDER
            .comment("How much faster than a vanilla furnace fuel burns (2 = coal lasts 800 ticks instead of 1,600).")
            .defineInRange("burnSpeed", 2.0, 0.1, 100.0);

    public static final ModConfigSpec.IntValue FIREBOX_OXYGEN_TANK_CAPACITY = BUILDER
            .comment("Oxygen tank capacity in mB (oxy-fuel, see oxyFuel).")
            .defineInRange("oxygenTankCapacity", 2_000, 100, 1_000_000);

    public static final ModConfigSpec.DoubleValue FIREBOX_OXYGEN_PER_TICK = BUILDER
            .comment("mB of oxygen burnt per tick of oxy-fuel.")
            .defineInRange("oxygenPerTick", 0.25, 0.001, 1_000.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Fuel Burner: burns liquid fuel into heat (HU). Fuels and their heat are data-driven",
                "(data map arcforge:burner_fuels, keyed by fluid).").push("fuelBurner");
    }

    public static final ModConfigSpec.IntValue FUEL_BURNER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 40_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue FUEL_BURNER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C. Each fuel burns no hotter than its own burn_temperature",
                    "(hydrogen 1,400°C).")
            .defineInRange("maxTemperature", 1_400, 21, 10_000);

    public static final ModConfigSpec.IntValue FUEL_BURNER_TANK_CAPACITY = BUILDER
            .comment("Fuel tank capacity in mB.")
            .defineInRange("tankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue FUEL_BURNER_OXYGEN_TANK_CAPACITY = BUILDER
            .comment("Oxygen tank capacity in mB (oxy-fuel, see oxyFuel).")
            .defineInRange("oxygenTankCapacity", 2_000, 100, 1_000_000);

    public static final ModConfigSpec.DoubleValue FUEL_BURNER_OXYGEN_PER_TICK = BUILDER
            .comment("mB of oxygen burnt per tick of oxy-fuel.")
            .defineInRange("oxygenPerTick", 0.25, 0.001, 1_000.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Firebox Array: a hollow box 3 to 7 by 3 to 7 across and 3 to 7 tall that burns solid fuels",
                "(#arcforge:combustion_fuel, and Coal Coke) and Fuel Burner fuels (arcforge:burner_fuels) into heat (HU). Each item",
                "or mB gives the heat it gives in a Firebox or Fuel Burner (without upgrades); values marked per block scale with",
                "the box's whole volume (a 3x3x3 is 27 blocks, a 7x7x7 is 343). It pauses while its buffer is as hot as the fuel",
                "burns. Fed oxygen through an Oxygen port it burns on oxy-fuel (see oxyFuel).").push("fireboxArray");
    }

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_HEAT_AT_MAX_SIZE = BUILDER
            .comment("HU/t the largest Firebox Array (7x7x7) makes while burning; smaller ones make their share by volume",
                    "(50,400: a 3x3x3 makes 3,967 HU/t).")
            .defineInRange("heatPerTickAtMaxSize", 50_400, 1, 100_000_000);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_HEAT_CAPACITY_PER_BLOCK = BUILDER
            .comment("Heat buffer size in HU, per block of its volume.")
            .defineInRange("heatCapacityPerBlock", 10_000, 100, 10_000_000);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C. Each fuel burns no hotter than its own temperature.")
            .defineInRange("maxTemperature", 1_400, 21, 10_000);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_SOLID_TEMPERATURE = BUILDER
            .comment("How hot solid fuels (#arcforge:combustion_fuel) burn, in °C.")
            .defineInRange("solidFuelTemperature", 1_100, 21, 10_000);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_COKE_TEMPERATURE = BUILDER
            .comment("How hot Coal Coke burns, in °C.")
            .defineInRange("cokeTemperature", 1_300, 21, 10_000);

    public static final ModConfigSpec.DoubleValue FIREBOX_ARRAY_COKE_HEAT = BUILDER
            .comment("Heat from Coal Coke (and its block), as a multiple of the heat from coal (and a coal block).")
            .defineInRange("cokeHeatMultiplier", 1.5, 0.1, 100.0);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_TANK_PER_BLOCK = BUILDER
            .comment("Liquid and gas fuel tank size in mB, per block of its volume.")
            .defineInRange("fuelTankCapacityPerBlock", 1_000, 10, 1_000_000);

    public static final ModConfigSpec.IntValue FIREBOX_ARRAY_OXYGEN_TANK_PER_BLOCK = BUILDER
            .comment("Oxygen tank size in mB, per block of its volume.")
            .defineInRange("oxygenTankCapacityPerBlock", 200, 10, 1_000_000);

    public static final ModConfigSpec.DoubleValue FIREBOX_ARRAY_OXYGEN_PER_THOUSAND_HU = BUILDER
            .comment("mB of oxygen burnt for every 1,000 HU made on oxy-fuel (3.125: a Firebox's 0.25 mB for its 80 HU).")
            .defineInRange("oxygenPerThousandHeat", 3.125, 0.001, 1_000.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Oxy-fuel: a Firebox or Fuel Burner fed oxygen through an Oxygen face burns hotter and makes more heat",
                "per fuel while the oxygen lasts. Without oxygen they run as normal.").push("oxyFuel");
    }

    public static final ModConfigSpec.IntValue OXY_FUEL_TEMPERATURE_BONUS = BUILDER
            .comment("°C added to the burn temperature (the Firebox's maximum, or the fuel's).")
            .defineInRange("temperatureBonus", 300, 0, 2_000);

    public static final ModConfigSpec.IntValue OXY_FUEL_MAX_TEMPERATURE = BUILDER
            .comment("The hottest oxy-fuel burns, in °C.")
            .defineInRange("maxTemperature", 1_600, 21, 10_000);

    public static final ModConfigSpec.DoubleValue OXY_FUEL_HEAT_MULTIPLIER = BUILDER
            .comment("Heat made per fuel on oxy-fuel, as a multiple of the normal heat.")
            .defineInRange("heatMultiplier", 1.25, 1.0, 10.0);

    public static final ModConfigSpec.IntValue OXY_ACETYLENE_TEMPERATURE_BONUS = BUILDER
            .comment("Oxy-Acetylene (Acetylene and Oxygen premixed in the Chemical Reactor) fed in place of Oxygen: °C added to the",
                    "burn temperature.")
            .defineInRange("oxyAcetyleneTemperatureBonus", 500, 0, 4_000);

    public static final ModConfigSpec.IntValue OXY_ACETYLENE_MAX_TEMPERATURE = BUILDER
            .comment("The hottest Oxy-Acetylene burns, in °C.")
            .defineInRange("oxyAcetyleneMaxTemperature", 1_900, 21, 10_000);

    public static final ModConfigSpec.DoubleValue OXY_ACETYLENE_HEAT_MULTIPLIER = BUILDER
            .comment("Heat made per fuel on Oxy-Acetylene, as a multiple of the normal heat.")
            .defineInRange("oxyAcetyleneHeatMultiplier", 1.5, 1.0, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Flue gas: the Combustion Plant, Firebox, Fuel Burner, Firebox Array and Gas Turbine Array give off Carbon Dioxide",
                "through a Flue Gas face (or port) while they burn carbon fuels (#arcforge:carbon_fuels, items and fluids), in",
                "proportion to the heat they make. Hydrogen gives none. With no Flue Gas face set, nothing changes. What isn't",
                "taken away when the flue tank is full is vented.").push("flueGas");
    }

    public static final ModConfigSpec.DoubleValue FLUE_GAS_PER_THOUSAND_HU = BUILDER
            .comment("mB of Carbon Dioxide per 1,000 HU made from a carbon fuel (4: a coal in a Firebox gives 256 mB).")
            .defineInRange("carbonDioxidePerThousandHu", 4.0, 0.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue FLUE_GAS_COMBUSTION_PLANT_HU_PER_FE = BUILDER
            .comment("The Combustion Plant makes FE, not heat: each FE counts as this much heat (2: a coal gives the same",
                    "Carbon Dioxide as in a Firebox).")
            .defineInRange("combustionPlantHuPerFe", 2.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue FLUE_GAS_TANK_CAPACITY = BUILDER
            .comment("Flue gas tank size in mB on the single-block burners.")
            .defineInRange("tankCapacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue FLUE_GAS_ARRAY_TANK_CAPACITY = BUILDER
            .comment("Flue gas tank size in mB on the Firebox Array and Gas Turbine Array.")
            .defineInRange("arrayTankCapacity", 32_000, 100, 10_000_000);

    public static final ModConfigSpec.IntValue FLUE_GAS_OUTPUT_RATE = BUILDER
            .comment("Most mB/t a single-block burner pushes out of its Flue Gas faces (shared across them). The arrays push",
                    "out what they hold.")
            .defineInRange("outputRate", 400, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("The refinery's fuels in the Fuel Burner, Firebox Array and Gas Turbine Array: the heat each mB gives (HU) and",
                "how hot it burns (°C). These override the arcforge:burner_fuels data map for these fluids (how fast they",
                "burn still comes from it).").push("refineryFuels");
    }

    public static final ModConfigSpec.IntValue GASOLINE_HU_PER_MB = BUILDER
            .comment("Gasoline: HU per mB.")
            .defineInRange("gasolineHeatPerMb", 450, 1, 100_000);

    public static final ModConfigSpec.IntValue GASOLINE_BURN_TEMPERATURE = BUILDER
            .comment("Gasoline: burn temperature in °C.")
            .defineInRange("gasolineBurnTemperature", 1_250, 100, 10_000);

    public static final ModConfigSpec.IntValue DIESEL_HU_PER_MB = BUILDER
            .comment("Diesel: HU per mB.")
            .defineInRange("dieselHeatPerMb", 420, 1, 100_000);

    public static final ModConfigSpec.IntValue DIESEL_BURN_TEMPERATURE = BUILDER
            .comment("Diesel: burn temperature in °C.")
            .defineInRange("dieselBurnTemperature", 1_150, 100, 10_000);

    public static final ModConfigSpec.IntValue KEROSENE_HU_PER_MB = BUILDER
            .comment("Kerosene: HU per mB.")
            .defineInRange("keroseneHeatPerMb", 380, 1, 100_000);

    public static final ModConfigSpec.IntValue KEROSENE_BURN_TEMPERATURE = BUILDER
            .comment("Kerosene: burn temperature in °C.")
            .defineInRange("keroseneBurnTemperature", 1_150, 100, 10_000);

    public static final ModConfigSpec.IntValue REFINERY_GAS_HU_PER_MB = BUILDER
            .comment("Refinery Gas: HU per mB.")
            .defineInRange("refineryGasHeatPerMb", 300, 1, 100_000);

    public static final ModConfigSpec.IntValue REFINERY_GAS_BURN_TEMPERATURE = BUILDER
            .comment("Refinery Gas: burn temperature in °C.")
            .defineInRange("refineryGasBurnTemperature", 1_200, 100, 10_000);

    public static final ModConfigSpec.IntValue NATURAL_GAS_HU_PER_MB = BUILDER
            .comment("Natural Gas (from a Gas Wellhead): HU per mB. It burns 1 mB/t in the Fuel Burner, as a gas.")
            .defineInRange("naturalGasHeatPerMb", 55, 1, 100_000);

    public static final ModConfigSpec.IntValue NATURAL_GAS_BURN_TEMPERATURE = BUILDER
            .comment("Natural Gas: burn temperature in °C.")
            .defineInRange("naturalGasBurnTemperature", 1_250, 100, 10_000);

    public static final ModConfigSpec.IntValue ACETYLENE_HU_PER_MB = BUILDER
            .comment("Acetylene (Calcium Carbide and water in the Chemical Reactor): HU per mB. It burns 1 mB/t in the Fuel Burner",
                    "and Firebox Array, as a gas: the hottest fuel there is, just above Hydrogen.")
            .defineInRange("acetyleneHeatPerMb", 70, 1, 100_000);

    public static final ModConfigSpec.IntValue ACETYLENE_BURN_TEMPERATURE = BUILDER
            .comment("Acetylene: burn temperature in °C.")
            .defineInRange("acetyleneBurnTemperature", 1_450, 100, 10_000);

    public static final ModConfigSpec.DoubleValue SOUR_FUEL_HEAT_SHARE = BUILDER
            .comment("Sour Kerosene and Sour Diesel give this share of their clean fuel's heat per mB in burners (the Gas Turbine",
                    "Array, the Diesel Generator and the Jetpack refuse them).")
            .defineInRange("sourFuelHeatShare", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SOUR_FUEL_TEMPERATURE_DROP = BUILDER
            .comment("...and burn this many °C cooler than it.")
            .defineInRange("sourFuelTemperatureDrop", 100, 0, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Machines that make heat from the world, or FE from heat.").push("generators");
    }

    static {
        BUILDER.comment("Geothermal Plant: turns lava into heat (HU). It makes no FE; feed its heat to a Thermoelectric Plant.")
                .push("geothermalPlant");
    }

    public static final ModConfigSpec.IntValue GEOTHERMAL_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 60_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_400, 21, 10_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_LAVA_TANK_CAPACITY = BUILDER
            .comment("Internal lava tank capacity in mB.")
            .defineInRange("lavaTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_LAVA_HEAT = BUILDER
            .comment("HU/t made while lava drains from the tank (at 1 mB/t).")
            .defineInRange("lavaHeat", 80, 0, 10_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_LAVA_PER_BURN = BUILDER
            .comment("mB of lava taken from the tank at a time; it then drains at 1 mB/t (the GUI flame shows what's left).")
            .defineInRange("lavaPerBurn", 100, 1, 1_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_LAVA_SOURCE_HEAT = BUILDER
            .comment("Passive HU/t from each touching lava source block (all 6 sides count; blocks are never consumed).")
            .defineInRange("lavaSourceHeat", 40, 0, 10_000);

    public static final ModConfigSpec.IntValue GEOTHERMAL_MAGMA_HEAT = BUILDER
            .comment("Passive HU/t from each touching magma block (never consumed).")
            .defineInRange("magmaHeat", 16, 0, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Solar Thermal Array: a 2x2 tower, 4 tall, whose trough mirror tracks the sun and heats a receiver.",
                "Heat per tick = peakHeat x sun x weather x axis x biome x (collectors in sunlight / 4); the temperature",
                "climbs from 20°C to maxTemperature with the same factors (capped at the peak).").push("solarThermalArray");
    }

    public static final ModConfigSpec.IntValue SOLAR_PEAK_HEAT = BUILDER
            .comment("HU/t at clear noon, all four collectors in sunlight, on the north-south axis, in a temperate biome.")
            .defineInRange("peakHeat", 600, 1, 1_000_000);

    public static final ModConfigSpec.IntValue SOLAR_MAX_TEMPERATURE = BUILDER
            .comment("Receiver temperature at full sun, in °C. High-Pressure Steam needs 500 and a Superheater 900; at 1,100",
                    "a clear north-south tower stays above 900 from about 9:40 to 14:20.")
            .defineInRange("maxTemperature", 1_100, 100, 10_000);

    public static final ModConfigSpec.IntValue SOLAR_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 16_000, 100, 100_000_000);

    public static final ModConfigSpec.DoubleValue SOLAR_RAIN_MULTIPLIER = BUILDER
            .comment("Output in rain or snow, as a share of clear weather.")
            .defineInRange("rainMultiplier", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SOLAR_THUNDER_MULTIPLIER = BUILDER
            .comment("Output in a thunderstorm (the trough stows face down; the receiver still takes diffuse light).")
            .defineInRange("thunderMultiplier", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SOLAR_HOT_BIOME_MULTIPLIER = BUILDER
            .comment("Output in hot biomes (hotBiomeTags). The temperature is still capped at maxTemperature.")
            .defineInRange("hotBiomeMultiplier", 1.2, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SOLAR_COLD_BIOME_MULTIPLIER = BUILDER
            .comment("Output and temperature in cold biomes (coldBiomeTags, or anywhere cold enough to snow).")
            .defineInRange("coldBiomeMultiplier", 0.85, 0.0, 10.0);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> SOLAR_HOT_BIOME_TAGS = BUILDER
            .comment("Biome tags counted as hot.")
            .defineListAllowEmpty("hotBiomeTags", List.of("c:is_desert", "minecraft:is_badlands", "minecraft:is_savanna"), () -> "c:is_desert",
                    value -> value instanceof String);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> SOLAR_COLD_BIOME_TAGS = BUILDER
            .comment("Biome tags counted as cold.")
            .defineListAllowEmpty("coldBiomeTags", List.of("c:is_cold"), () -> "c:is_cold", value -> value instanceof String);

    public static final ModConfigSpec.DoubleValue SOLAR_NORTH_SOUTH_MULTIPLIER = BUILDER
            .comment("Output with the tracking axis north-south (controller facing north or south).")
            .defineInRange("northSouthMultiplier", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SOLAR_EAST_WEST_MULTIPLIER = BUILDER
            .comment("Output with the tracking axis east-west (controller facing east or west).")
            .defineInRange("eastWestMultiplier", 0.7, 0.0, 10.0);

    public static final ModConfigSpec.IntValue SOLAR_TRACKING_LIMIT = BUILDER
            .comment("How far the trough tilts from level toward the sun, in degrees.")
            .defineInRange("trackingLimitDegrees", 75, 0, 90);

    public static final ModConfigSpec.DoubleValue SOLAR_PANEL_SPEED = BUILDER
            .comment("How fast the trough turns, in degrees per tick.")
            .defineInRange("panelSpeedDegreesPerTick", 2.0, 0.1, 180.0);

    public static final ModConfigSpec.IntValue SOLAR_GLOW_FULLBRIGHT = BUILDER
            .comment("Receiver temperature from which it glows full-bright, in °C.")
            .defineInRange("glowFullbrightTemperature", 300, 20, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Thermoelectric Plant: turns heat (HU) into FE. The hotter it runs, the more FE each HU gives.")
                .push("thermoelectricPlant");
    }

    public static final ModConfigSpec.IntValue THERMOELECTRIC_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 20_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C. Above the 100% efficiency temperature it runs",
                    "no faster, but each HU gives more FE (see bonusEfficiency).")
            .defineInRange("maxTemperature", 1_400, 21, 10_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_HEAT_THROUGHPUT = BUILDER
            .comment("HU/t it converts at the 100% efficiency temperature. It converts in proportion to its temperature",
                    "above 20°C, so it has to warm up, and hotter heat passes faster: when full (at maxTemperature) it",
                    "takes in and converts heatThroughput x (maxTemperature - 20) / (fullEfficiencyTemperature - 20).")
            .defineInRange("heatThroughput", 80, 1, 1_000_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_MIN_TEMPERATURE = BUILDER
            .comment("Temperature at which efficiency is 0%, in °C.")
            .defineInRange("zeroEfficiencyTemperature", 100, 0, 10_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_FULL_TEMPERATURE = BUILDER
            .comment("Temperature at which efficiency reaches 100% (1 FE per HU), in °C.")
            .defineInRange("fullEfficiencyTemperature", 1_100, 1, 10_000);

    public static final ModConfigSpec.DoubleValue THERMOELECTRIC_BONUS_EFFICIENCY = BUILDER
            .comment("Efficiency reached at the bonus temperature (1.15 = 115%). It rises linearly from 100% at the",
                    "100% efficiency temperature, and goes no higher.")
            .defineInRange("bonusEfficiency", 1.15, 1.0, 10.0);

    public static final ModConfigSpec.DoubleValue THERMOELECTRIC_UPGRADE_EFFICIENCY = BUILDER
            .comment("Extra FE per HU each Thermoelectric Efficiency Upgrade adds (0.0625: 8 cards give +50%).")
            .defineInRange("upgradeEfficiencyPerCard", 0.0625, 0.0, 1.0);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_BONUS_TEMPERATURE = BUILDER
            .comment("Temperature at which the bonus efficiency is reached, in °C.")
            .defineInRange("bonusEfficiencyTemperature", 1_400, 1, 10_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 50_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue THERMOELECTRIC_MAX_OUTPUT = BUILDER
            .comment("Most FE/t pushed out of energy faces (shared across them).")
            .defineInRange("maxEnergyOutput", 200, 1, 1_000_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Battery Array: a box of Battery Array Casings 3 to 5 blocks each way (the faces may be Pressure Glass) filled",
                "with Lithium Cells and Power Regulators. The cells set how much FE it stores, the regulators how much it takes in and",
                "gives out each tick (each way). The energy is shared between the cells, and each keeps its share when broken.")
                .push("batteryArray");
    }

    public static final ModConfigSpec.IntValue BATTERY_BASE_TRANSFER = BUILDER
            .comment("FE/t it takes in and gives out (each) with no Power Regulators.")
            .defineInRange("baseTransfer", 16_384, 1, Integer.MAX_VALUE);

    static {
        BUILDER.comment("FE each Lithium Cell stores, per tier.").push("lithiumCellCapacity");
    }

    public static final ModConfigSpec.LongValue LITHIUM_CELL_WROUGHT = BUILDER.defineInRange("wrought", 64_000_000L, 1L, 1_000_000_000_000L);
    public static final ModConfigSpec.LongValue LITHIUM_CELL_TEMPERED = BUILDER.defineInRange("tempered", 512_000_000L, 1L, 1_000_000_000_000L);
    public static final ModConfigSpec.LongValue LITHIUM_CELL_HARDENED = BUILDER.defineInRange("hardened", 4_000_000_000L, 1L, 1_000_000_000_000L);
    public static final ModConfigSpec.LongValue LITHIUM_CELL_ARCFORGED = BUILDER.defineInRange("arcforged", 32_000_000_000L, 1L, 1_000_000_000_000L);

    static {
        BUILDER.pop();
        BUILDER.comment("FE/t each Power Regulator adds to what it takes in and gives out (each), per tier. With any regulators the",
                "transfer rate is their sum (baseTransfer only counts with none).").push("powerRegulatorTransfer");
    }

    public static final ModConfigSpec.IntValue POWER_REGULATOR_WROUGHT = BUILDER.defineInRange("wrought", 65_536, 1, 100_000_000);
    public static final ModConfigSpec.IntValue POWER_REGULATOR_TEMPERED = BUILDER.defineInRange("tempered", 262_144, 1, 100_000_000);
    public static final ModConfigSpec.IntValue POWER_REGULATOR_HARDENED = BUILDER.defineInRange("hardened", 1_048_576, 1, 100_000_000);
    public static final ModConfigSpec.IntValue POWER_REGULATOR_ARCFORGED = BUILDER.defineInRange("arcforged", 4_194_304, 1, 100_000_000);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec.IntValue BATTERY_SHARE_INTERVAL = BUILDER
            .comment("How often (ticks) the stored energy is written back into the Lithium Cells' shares while it changes. It is always",
                    "written when the array breaks or a cell is taken out.")
            .defineInRange("shareInterval", 100, 1, 72_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Boiling water into steam and steam into FE.").push("steam");
    }

    static {
        BUILDER.comment("Steam Boiler Array: a boiler on a footprint 3 to 7 by 3 to 7, 3 to 16 blocks tall. Values are per",
                "section: a 3x3 footprint's worth of area, one block tall, so they scale with width x depth / 9 x height",
                "(a 3x3x3 is 3 sections, a 7x7x16 is 87.1).").push("steamBoilerArray");
    }

    public static final ModConfigSpec.IntValue BOILER_ARRAY_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_400, 200, 10_000);

    public static final ModConfigSpec.IntValue BOILER_ARRAY_HEAT_PER_SECTION = BUILDER
            .comment("Heat buffer size in HU, per section.")
            .defineInRange("heatCapacityPerSection", 100_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue BOILER_ARRAY_MAX_HEAT_AT_MAX_SIZE = BUILDER
            .comment("Most HU/t the largest Steam Boiler Array (7x7x16) boils with; smaller ones get their share by sections",
                    "(50,400: a 3x3x3 boils with up to 1,736 HU/t).")
            .defineInRange("maxHeatPerTickAtMaxSize", 50_400, 1, 100_000_000);

    public static final ModConfigSpec.IntValue BOILER_ARRAY_TANK_PER_SECTION = BUILDER
            .comment("Water and steam tank sizes in mB, per section.")
            .defineInRange("tankCapacityPerSection", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.DoubleValue BOILER_ARRAY_HEAT_COST = BUILDER
            .comment("Multiplier on the heat per mB of steam (0.8: 8 / 12 / 16 HU per mB of Steam / High-Pressure / Superheated).")
            .defineInRange("heatCostMultiplier", 0.8, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue BOILER_ARRAY_SIZE_EFFICIENCY = BUILDER
            .comment("How much a bigger boiler saves on heat per mB: the cost is multiplied by (sections / 3) to minus this",
                    "(0.2: a 3x3x12 pays 76%, a 7x7x16 51% of a 3x3x3's). 0 turns it off.")
            .defineInRange("sizeEfficiency", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BOILER_ARRAY_HOT_SAVING = BUILDER
            .comment("Share of the heat per mB a boiler saves at the top of its grade's temperature band (0.2: 20% less at",
                    "499°C than at 100°C for Steam), scaling down to none at the band's start. 0 turns it off.")
            .defineInRange("hotSaving", 0.2, 0.0, 0.9);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Steam Turbine Array: a turbine 3 to 27 blocks long with a cross-section 3 to 7 wide and 3 to 7 tall, whose",
                "rotor spins up and coasts down. Values are per section: a 3x3 cross-section's worth of area, one block long, so",
                "they scale with width x height / 9 x length (a 3x3x3 is 3 sections, a 7x7x27 is 147). It makes 20 / 36 / 56 FE",
                "per mB of Steam / High-Pressure / Superheated Steam (times power.generationMultiplier); its output cap is a full",
                "flow of lubricated Superheated Steam with the vacuum bonus.").push("steamTurbineArray");
    }

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_FLOW_PER_SECTION = BUILDER
            .comment("Most steam it uses in mB/t, per section (60: a 7x7x27 takes up to 8,820 mB/t). Its output cap and FE buffer follow it.")
            .defineInRange("maxFlowPerSection", 60, 1, 1_000_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_TANK_PER_SECTION = BUILDER
            .comment("Steam tank size in mB, per section.")
            .defineInRange("tankCapacityPerSection", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_ENERGY_BUFFER_TICKS = BUILDER
            .comment("Internal FE buffer size, in ticks of its output cap (400: a 3x3x3 holds about 4.9 million FE, a 7x7x27 about 241 million).")
            .defineInRange("energyBufferTicks", 400, 1, 72_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_MAX_RPM = BUILDER
            .comment("Rotor speed at a full flow of Superheated Steam (it spins in proportion to the power in the steam).")
            .defineInRange("maxRpm", 3_600, 100, 100_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_LUBRICANT_CAPACITY = BUILDER
            .comment("Lubricant (Heavy Oil) tank size in mB.")
            .defineInRange("lubricantCapacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_LUBRICANT_INTERVAL = BUILDER
            .comment("Ticks of generating per mB of lubricant used, for every 3 sections.")
            .defineInRange("lubricantInterval", 20, 1, 100_000);

    public static final ModConfigSpec.IntValue TURBINE_ARRAY_EXHAUST_PER_SECTION = BUILDER
            .comment("Exhaust Steam tank size in mB, per section (used only with an Exhaust port).")
            .defineInRange("exhaustTankCapacityPerSection", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.DoubleValue TURBINE_ARRAY_VACUUM_BONUS = BUILDER
            .comment("Extra FE while an Exhaust port drains its spent steam (0.10 = +10%), on top of the lubricant bonus.")
            .defineInRange("vacuumBonus", 0.10, 0.0, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Nuclear Steam Turbine: a reactor's turbine-generator, 7x7 across and 21 to 45 long, on High-Pressure or",
                "Contaminated Steam only. Values are per section as for the Steam Turbine Array (width x height / 9 x length: a 7x7x21",
                "is 114.3 sections, a 7x7x45 is 245). Below minimumFlow of its rated flow it trips and coasts down.").push("nuclearSteamTurbine");
    }

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_FLOW_PER_SECTION = BUILDER
            .comment("Rated steam flow in mB/t, per section (240: a 7x7x45 takes up to 58,800 mB/t). Its output cap and FE buffer follow it.")
            .defineInRange("maxFlowPerSection", 240, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue NUCLEAR_TURBINE_FE_PER_MB = BUILDER
            .comment("FE per mB of steam at speed (times power.generationMultiplier, the lubricant bonus and vacuumBonus). The",
                    "reheaters make it a little more than the Steam Turbine Array's 36 on High-Pressure Steam.")
            .defineInRange("fePerMb", 40.0, 1.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue NUCLEAR_TURBINE_MINIMUM_FLOW = BUILDER
            .comment("Least share of its rated flow it runs on (0.25: a 7x7x45 needs 14,700 mB/t). Under it for tripSeconds it trips and",
                    "coasts down; it rolls up again once the steam coming in has held over it for restartSeconds.")
            .defineInRange("minimumFlow", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_TRIP_SECONDS = BUILDER
            .comment("Seconds under the minimum flow before it trips.")
            .defineInRange("tripSeconds", 2, 0, 600);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_RESTART_SECONDS = BUILDER
            .comment("Seconds of steam coming in over the minimum flow before a tripped turbine rolls up again.")
            .defineInRange("restartSeconds", 5, 0, 600);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_TANK_PER_SECTION = BUILDER
            .comment("Steam tank size in mB, per section.")
            .defineInRange("tankCapacityPerSection", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_EXHAUST_PER_SECTION = BUILDER
            .comment("Exhaust Steam tank size in mB, per section (used only with an Exhaust port).")
            .defineInRange("exhaustTankCapacityPerSection", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_LUBRICANT_PER_SECTION = BUILDER
            .comment("Lubricant tank size in mB, per section (200: a 7x7x21 holds 22,860 mB, about 3 minutes of running). It takes",
                    "the #arcforge:lubricants fluids, for lubricant.outputBonus (Heavy Oil, Seed Oil: +8%) or premiumBonus (Lubricant: +12%).")
            .defineInRange("lubricantCapacityPerSection", 200, 10, 1_000_000);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_LUBRICANT_INTERVAL = BUILDER
            .comment("Ticks of generating per mB of lubricant used, for every 3 sections (as steamTurbineArray.lubricantInterval).")
            .defineInRange("lubricantInterval", 20, 1, 100_000);

    public static final ModConfigSpec.DoubleValue NUCLEAR_TURBINE_VACUUM_BONUS = BUILDER
            .comment("Extra FE while its exhaust drains to a Condenser Array through an Exhaust port (0.10 = +10%), on top of the",
                    "lubricant bonus: with both it makes 40 x 1.22 = 48.8 FE a mB, against the Steam Turbine Array's 36 x 1.22 = 43.9",
                    "on High-Pressure Steam (11% more).")
            .defineInRange("vacuumBonus", 0.10, 0.0, 10.0);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_ENERGY_BUFFER_TICKS = BUILDER
            .comment("Internal FE buffer size, in ticks of its output cap (400: a 7x7x45 holds about 941 million FE).")
            .defineInRange("energyBufferTicks", 400, 1, 72_000);

    public static final ModConfigSpec.IntValue NUCLEAR_TURBINE_MAX_RPM = BUILDER
            .comment("Its synchronous speed: the shaft runs at this whatever the load, as a grid turbine-generator does.")
            .defineInRange("maxRpm", 1_800, 100, 100_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Helium Gas Turbine: a closed-cycle (Brayton) turbine-generator for a helium-cooled Fusion Reactor, 5x5 across and 15",
                "to 31 long. It takes Hot Helium and gives the cooled Helium back. Values are per section as for the Steam Turbine Array",
                "(width x height / 9 x length: a 5x5x15 is 41.7 sections, a 5x5x31 is 86.1).").push("heliumGasTurbine");
    }

    public static final ModConfigSpec.IntValue HELIUM_TURBINE_FLOW_PER_SECTION = BUILDER
            .comment("Rated Hot Helium flow in mB/t, per section (116: a 5x5x31 takes up to 9,989 mB/t). Its output cap and FE buffer follow it.")
            .defineInRange("maxFlowPerSection", 116, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue HELIUM_TURBINE_FE_PER_MB = BUILDER
            .comment("FE per mB of Hot Helium at speed (times power.generationMultiplier): 8 FE for each HU it carries (fusion.hotHeliumHeat,",
                    "100), a little more than steam's, as a recuperated helium cycle runs hotter. A 5x5x31 makes about 8M FE/t.")
            .defineInRange("fePerMb", 800.0, 1.0, 100_000.0);

    public static final ModConfigSpec.IntValue HELIUM_TURBINE_TANK_PER_SECTION = BUILDER
            .comment("Hot Helium and Helium tank sizes in mB, per section.")
            .defineInRange("tankCapacityPerSection", 4_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HELIUM_TURBINE_ENERGY_BUFFER_TICKS = BUILDER
            .comment("Internal FE buffer size, in ticks of its output cap.")
            .defineInRange("energyBufferTicks", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue HELIUM_TURBINE_MAX_RPM = BUILDER
            .comment("Its synchronous speed: the shaft runs at this whatever the load.")
            .defineInRange("maxRpm", 3_000, 100, 100_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Gas Turbine Array: a turbine 3x3 to 7x7 across and 7 to 21 blocks long that burns Fuel Burner fuels (those not marked",
                "\"gas_turbine\": false) straight to FE, and blows the rest out of its exhaust as Hot Exhaust Gas (see",
                "heatRecoverySteamGenerator).").push("gasTurbineArray");
    }

    public static final ModConfigSpec.IntValue GAS_TURBINE_MAX_HU_PER_LENGTH = BUILDER
            .comment("Most fuel heat it burns in HU/t, per section: a block of length of a 3x3, or width x height / 9 of a wider one",
                    "(the limit is heat, not mB, so thin fuels aren't punished). 2,500: a 3x3x9 burns 22,500 HU/t, about 157,500 FE/t; a",
                    "7x7x21 (114.3 sections) about 285,800 HU/t, about 2.0 million FE/t.")
            .defineInRange("maxFuelHeatPerLength", 2_500, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_SIMPLE_CYCLE_FACTOR = BUILDER
            .comment("FE per HU of fuel burned, at or above the reference temperature (7.0: a real gas turbine turns 35-40% of its fuel",
                    "into power).")
            .defineInRange("simpleCycleFactor", 7.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue GAS_TURBINE_REFERENCE_TEMPERATURE = BUILDER
            .comment("Burn temperature (°C) for full efficiency; a cooler fuel gets burnTemperature / this.")
            .defineInRange("referenceTemperature", 1_200, 1, 100_000);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_EXHAUST_FRACTION = BUILDER
            .comment("Share of the fuel heat that leaves in its exhaust (0.6, as a real gas turbine's), as Hot Exhaust Gas out of its",
                    "Exhaust ports (for a Heat Recovery Steam Generator), or vented.")
            .defineInRange("exhaustFraction", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_EXHAUST_TEMPERATURE_FACTOR = BUILDER
            .comment("Exhaust temperature as a share of the fuel's burn temperature.")
            .defineInRange("exhaustTemperatureFactor", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GAS_TURBINE_MAX_RPM = BUILDER
            .comment("Rotor speed at full throttle.")
            .defineInRange("maxRpm", 12_000, 100, 100_000);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_SPIN_UP = BUILDER
            .comment("Share of the gap to its target speed the rotor closes each tick while speeding up.")
            .defineInRange("spinUp", 0.10, 0.001, 1.0);

    public static final ModConfigSpec.IntValue GAS_TURBINE_SPOOL_TIME = BUILDER
            .comment("Fewest ticks the rotor takes from standstill to full speed: however far the throttle jumps, it speeds up",
                    "by at most full speed / spoolTime each tick (lubricant shortens it like spinUp).")
            .defineInRange("spoolTime", 200, 1, 12_000);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_SPIN_DOWN = BUILDER
            .comment("Share of the gap to its target speed the rotor closes each tick while slowing down.")
            .defineInRange("spinDown", 0.04, 0.001, 1.0);

    public static final ModConfigSpec.DoubleValue GAS_TURBINE_LUBRICANT_SPIN_UP = BUILDER
            .comment("Spin-up multiplier while it has lubricant.")
            .defineInRange("lubricantSpinUpMultiplier", 1.5, 1.0, 10.0);

    public static final ModConfigSpec.IntValue GAS_TURBINE_IGNITION_TICKS = BUILDER
            .comment("Ticks the igniter runs before it burns fuel.")
            .defineInRange("ignitionTicks", 20, 1, 1_200);

    public static final ModConfigSpec.IntValue GAS_TURBINE_REIGNITION_DELAY = BUILDER
            .comment("Ticks after a flameout before it can ignite again.")
            .defineInRange("reignitionDelay", 20, 0, 1_200);

    public static final ModConfigSpec.IntValue GAS_TURBINE_TANK_PER_LENGTH = BUILDER
            .comment("Fuel tank size in mB, per section (see maxFuelHeatPerLength).")
            .defineInRange("fuelTankCapacityPerLength", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue GAS_TURBINE_ENERGY_BUFFER_TICKS = BUILDER
            .comment("Internal FE buffer size, in ticks of its output cap (its full-throttle, lubricated output; 400: about 71",
                    "million FE for a 3x3x9 array).")
            .defineInRange("energyBufferTicks", 400, 1, 72_000);

    public static final ModConfigSpec.IntValue GAS_TURBINE_INTAKE_CHECK_INTERVAL = BUILDER
            .comment("Ticks between checks that the intake has air in front of it.")
            .defineInRange("intakeCheckInterval", 20, 1, 1_200);

    public static final ModConfigSpec.IntValue GAS_TURBINE_EXHAUST_TANK = BUILDER
            .comment("Hot Exhaust Gas tank size in mB: what waits a tick for its Exhaust ports before it vents.")
            .defineInRange("exhaustTankCapacity", 32_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Heat Recovery Steam Generator (HRSG): a horizontal boiler 3 to 7 wide, 3 to 7 tall and 7 to 21 long, of HRSG",
                "Casings round HRSG Tube Banks (and Duct Burners), that boils feedwater with a Gas Turbine Array's Hot Exhaust Gas.",
                "Hot Exhaust Gas carries heatPerMbPerDegree HU a mB for every °C it is above stackTemperature, so the HRSG recovers",
                "all of it by cooling it to the stack: the heat above lowPressureTemperature into High-Pressure Steam (Superheated",
                "at superheatTemperature and up), the heat below it into Steam (or into the High-Pressure drum too, with no",
                "Low-Pressure Steam port). The steam costs match about 6 FE per HU through the Steam Turbine Arrays.").push("heatRecoverySteamGenerator");
    }

    public static final ModConfigSpec.DoubleValue HRSG_GAS_HEAT_PER_DEGREE = BUILDER
            .comment("HU in a mB of Hot Exhaust Gas for every °C it is above stackTemperature (0.1: exhaust at 625 °C carries 50.5",
                    "HU a mB, so a 3x3x9 Gas Turbine Array's 13,500 HU/t of exhaust is about 267 mB/t).")
            .defineInRange("heatPerMbPerDegree", 0.1, 0.001, 100.0);

    public static final ModConfigSpec.IntValue HRSG_STACK_TEMPERATURE = BUILDER
            .comment("Temperature (°C) the exhaust leaves the stack at: what it can't give up.")
            .defineInRange("stackTemperature", 120, 20, 1_000);

    public static final ModConfigSpec.IntValue HRSG_LOW_PRESSURE_TEMPERATURE = BUILDER
            .comment("Where the gas passes from the high-pressure section to the low-pressure section (°C): the heat above it",
                    "boils High-Pressure Steam, the heat below it Steam.")
            .defineInRange("lowPressureTemperature", 260, 20, 2_000);

    public static final ModConfigSpec.IntValue HRSG_SUPERHEAT_TEMPERATURE = BUILDER
            .comment("Gas entering at this temperature (°C) or hotter makes Superheated Steam instead of High-Pressure Steam: a",
                    "Duct Burner firing hard gets it there.")
            .defineInRange("superheatTemperature", 900, 100, 5_000);

    public static final ModConfigSpec.IntValue HRSG_HEAT_PER_TUBE_BANK = BUILDER
            .comment("Most heat (HU/t) each HRSG Tube Bank inside takes from the gas (400: a 5x5x9 full of tube banks, 63 of them, takes",
                    "25,200 HU/t, enough for a 3x3x9 Gas Turbine Array's 13,500 HU/t of exhaust and duct firing on top; the biggest, a",
                    "7x7x21, takes 190,000 HU/t, enough for a 7x7x21 Gas Turbine Array's 171,500).")
            .defineInRange("heatPerTubeBank", 400, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue HRSG_HIGH_PRESSURE_HEAT = BUILDER
            .comment("HU for a mB of High-Pressure Steam (6.0: 36 FE a mB in a Steam Turbine Array, 6 FE per HU).")
            .defineInRange("highPressureHeatPerMb", 6.0, 0.1, 1_000.0);

    public static final ModConfigSpec.DoubleValue HRSG_SUPERHEATED_HEAT = BUILDER
            .comment("HU for a mB of Superheated Steam (9.33: 56 FE a mB, 6 FE per HU).")
            .defineInRange("superheatedHeatPerMb", 9.33, 0.1, 1_000.0);

    public static final ModConfigSpec.DoubleValue HRSG_LOW_PRESSURE_HEAT = BUILDER
            .comment("HU for a mB of Steam from the low-pressure section (3.33: 20 FE a mB, 6 FE per HU).")
            .defineInRange("lowPressureHeatPerMb", 3.33, 0.1, 1_000.0);

    public static final ModConfigSpec.IntValue HRSG_DUCT_BURNER_HEAT = BUILDER
            .comment("Most supplementary firing (HU/t) each Duct Burner adds to the exhaust, burning a Fuel Burner fuel from its",
                    "fuel tank. It only fires with exhaust flowing, never past what the tube banks can take, and never hotter",
                    "than the fuel's burn temperature or maxFiringTemperature. Heat upgrades don't raise this, they get more heat",
                    "out of each mB of fuel (see ductBurnerHeatUpgradeBonus).")
            .defineInRange("ductBurnerHeat", 5_000, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue HRSG_DUCT_BURNER_UPGRADE_BONUS = BUILDER
            .comment("What each Heat upgrade in the HRSG adds to the heat its Duct Burners get from a mB of fuel: x(1 + this x",
                    "upgrades), x2 with all 8 at 0.125, as a Fuel Burner's Heat upgrades.")
            .defineInRange("ductBurnerHeatUpgradeBonus", 0.125, 0.0, 10.0);

    public static final ModConfigSpec.IntValue HRSG_MAX_FIRING_TEMPERATURE = BUILDER
            .comment("Hottest (°C) Duct Burners fire the exhaust to.")
            .defineInRange("maxFiringTemperature", 1_000, 100, 5_000);

    public static final ModConfigSpec.IntValue HRSG_TANK_PER_TUBE_BANK = BUILDER
            .comment("Each tank's size in mB (exhaust gas, feedwater, each steam, duct burner fuel), per tube bank, at least",
                    "minimumTankCapacity.")
            .defineInRange("tankCapacityPerTubeBank", 500, 1, 1_000_000);

    public static final ModConfigSpec.IntValue HRSG_MIN_TANK = BUILDER
            .comment("Least size of each tank in mB.")
            .defineInRange("minimumTankCapacity", 8_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Superheater Array: a solid box 3 to 7 blocks each way that upgrades steam one or two grades with heat, once",
                "it is at least as hot as the grade it makes. Values are per cube: 27 blocks of its volume, so they scale with",
                "width x height x depth / 27 (a 3x3x3 is 1 cube, a 7x7x7 is 12.7).").push("superheaterArray");
    }

    public static final ModConfigSpec.IntValue SUPERHEATER_HEAT_PER_CUBE = BUILDER
            .comment("Heat buffer size in HU, per cube (a full buffer is at the maximum temperature).")
            .defineInRange("heatCapacityPerCube", 200_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue SUPERHEATER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_400, 200, 10_000);

    public static final ModConfigSpec.IntValue SUPERHEATER_MAX_HEAT_PER_CUBE = BUILDER
            .comment("Most HU/t it takes in, and most it uses, per cube (2,000: a 7x7x7 takes up to 25,400 HU/t).")
            .defineInRange("maxHeatPerTickPerCube", 2_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue SUPERHEATER_TANK_PER_CUBE = BUILDER
            .comment("Steam-in and steam-out tank sizes in mB (each), per cube.")
            .defineInRange("tankCapacityPerCube", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SUPERHEATER_MAX_FLOW_PER_CUBE = BUILDER
            .comment("Most steam it upgrades or passes through, in mB/t, per cube.")
            .defineInRange("maxFlowPerCube", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue SUPERHEATER_HEAT_COST = BUILDER
            .comment("Multiplier on the heat per mB (the difference in HU/mB between the grades: 5 Steam to High-Pressure,",
                    "5 High-Pressure to Superheated, 10 Steam to Superheated). At 0.6 (3 / 3 / 6 HU), boiling plain Steam and",
                    "superheating it (8 + 6 = 14 HU per mB) beats boiling Superheated Steam directly (16), and only the",
                    "superheating needs 900°C heat.")
            .defineInRange("heatCostMultiplier", 0.6, 0.1, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Condenser Array: a solid box 3 to 7 blocks each way that turns Exhaust Steam back into water, 1:1, faster",
                "with water and ice around it and in cold biomes. Values marked per cube scale with width x height x depth / 27",
                "(a 3x3x3 is 1 cube, a 7x7x7 is 12.7); a bigger one also has more outer faces for water and ice to touch.")
                .push("condenserArray");
    }

    public static final ModConfigSpec.IntValue CONDENSER_TANK_PER_CUBE = BUILDER
            .comment("Exhaust-in and water-out tank sizes in mB (each), per cube.")
            .defineInRange("tankCapacityPerCube", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue CONDENSER_BASE_RATE_PER_CUBE = BUILDER
            .comment("mB/t it condenses in open air, per cube (400: a 7x7x7 condenses 5,081 mB/t).")
            .defineInRange("baseRatePerCube", 400, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CONDENSER_WATER_BONUS = BUILDER
            .comment("mB/t added by each water source touching its outer faces.")
            .defineInRange("waterSourceBonus", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CONDENSER_ICE_BONUS = BUILDER
            .comment("mB/t added by each ice block touching its outer faces.")
            .defineInRange("iceBonus", 30, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CONDENSER_PACKED_ICE_BONUS = BUILDER
            .comment("mB/t added by each packed ice block touching its outer faces.")
            .defineInRange("packedIceBonus", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CONDENSER_BLUE_ICE_BONUS = BUILDER
            .comment("mB/t added by each blue ice block touching its outer faces.")
            .defineInRange("blueIceBonus", 60, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue CONDENSER_COLD_MULTIPLIER = BUILDER
            .comment("Multiplier in cold biomes (or anywhere cold enough to snow).")
            .defineInRange("coldBiomeMultiplier", 1.25, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue CONDENSER_NETHER_MULTIPLIER = BUILDER
            .comment("Multiplier where water evaporates (the Nether).")
            .defineInRange("netherMultiplier", 0.5, 0.0, 10.0);

    public static final ModConfigSpec.IntValue CONDENSER_MAX_RATE_PER_CUBE = BUILDER
            .comment("Most mB/t it condenses, whatever cools it, per cube (800: a 7x7x7 condenses up to 10,163 mB/t).")
            .defineInRange("maxRatePerCube", 800, 1, 1_000_000);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> CONDENSER_COLD_BIOME_TAGS = BUILDER
            .comment("Biome tags counted as cold.")
            .defineListAllowEmpty("coldBiomeTags", List.of("c:is_cold"), () -> "c:is_cold", value -> value instanceof String);

    public static final ModConfigSpec.IntValue CONDENSER_SCAN_INTERVAL = BUILDER
            .comment("Ticks between looks at what's touching it (and at the biome).")
            .defineInRange("scanInterval", 40, 1, 1_200);

    static {
        BUILDER.pop();
        BUILDER.comment("Industrial Water Intake: a 3x3x3 pump house standing in water. The water touching its bottom face must be part of",
                "a body of at least minWaterBlocks connected water sources; then it pumps with FE, faster in rivers and oceans.")
                .push("waterIntake");
    }

    public static final ModConfigSpec.IntValue WATER_INTAKE_MIN_WATER = BUILDER
            .comment("Connected water sources (counted from the ones under its bottom face) it needs.")
            .defineInRange("minWaterBlocks", 400, 1, 100_000);

    public static final ModConfigSpec.IntValue WATER_INTAKE_RATE = BUILDER
            .comment("mB/t of water it pumps (8,000: a full-size Steam Boiler Array boils about 7,700).")
            .defineInRange("waterPerTick", 8_000, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue WATER_INTAKE_OPEN_WATER_MULTIPLIER = BUILDER
            .comment("Multiplier on the rate in the biomes of openWaterBiomeTags (rivers and oceans).")
            .defineInRange("openWaterMultiplier", 1.25, 0.0, 100.0);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> WATER_INTAKE_OPEN_WATER_TAGS = BUILDER
            .comment("Biome tags (at the bottom face's centre) counted as rivers and oceans.")
            .defineListAllowEmpty("openWaterBiomeTags", List.of("minecraft:is_river", "minecraft:is_ocean"), () -> "minecraft:is_river",
                    value -> value instanceof String);

    public static final ModConfigSpec.DoubleValue WATER_INTAKE_FE_PER_MB = BUILDER
            .comment("FE per mB pumped (0.25: 2,000 FE/t at 8,000 mB/t).")
            .defineInRange("energyPerMb", 0.25, 0.0, 1_000.0);

    public static final ModConfigSpec.IntValue WATER_INTAKE_ENERGY_CAPACITY = BUILDER
            .comment("FE it holds.")
            .defineInRange("energyCapacity", 200_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue WATER_INTAKE_TANK = BUILDER
            .comment("mB its water tank holds (its ports push up to what it pumps between pushes).")
            .defineInRange("tankCapacity", 128_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue WATER_INTAKE_SCAN_INTERVAL = BUILDER
            .comment("Ticks between counts of the water around it.")
            .defineInRange("scanInterval", 100, 1, 12_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("A lubricant (Heavy Oil, Seed Oil or Lubricant) in a turbine's lubricant tank, while it isn't empty and the",
                "turbine generates.").push("lubricant");
    }

    public static final ModConfigSpec.DoubleValue LUBRICANT_OUTPUT_BONUS = BUILDER
            .comment("Extra FE per mB of steam with Heavy Oil or Seed Oil in the tank (0.08 = +8%).")
            .defineInRange("outputBonus", 0.08, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue LUBRICANT_PREMIUM_BONUS = BUILDER
            .comment("The same with Lubricant (the Lubricant Blender's refined oil) in the tank instead (0.12 = +12%), in the Steam",
                    "and Gas Turbine Arrays.")
            .defineInRange("lubricantOutputBonus", 0.12, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue LUBRICANT_SPIN_UP = BUILDER
            .comment("Multiplier on how fast a Steam Turbine Array's rotor spins up.")
            .defineInRange("arraySpinUpMultiplier", 2.0, 1.0, 100.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Single-block processing machines.").push("machines");
    }

    public static final ModConfigSpec.IntValue EXPERIENCE_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of banked Liquid Experience a single-block machine (the Induction Furnace, the Block Breaker) pushes out",
                    "of its Experience faces with auto-eject. Multiblocks push theirs with their other outputs.")
            .defineInRange("experienceOutputRate", 1_000, 1, 100_000);

    static {
        BUILDER.comment("Machines that crush, smelt, press, sift and shape materials.").push("processing");
    }

    static {
        BUILDER.comment("Arc Crusher: crushes ores and materials into dusts with FE. Recipes are data-driven (arcforge:crushing).")
                .push("arcCrusher");
    }

    public static final ModConfigSpec.IntValue CRUSHER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue CRUSHER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue CRUSHER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while crushing, before upgrades (a 200-tick recipe costs 200x this).")
            .defineInRange("energyPerTick", 20, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Induction Furnace: smelts anything with a furnace recipe using FE.").push("inductionFurnace");
    }

    public static final ModConfigSpec.IntValue INDUCTION_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while smelting, before upgrades.")
            .defineInRange("energyPerTick", 20, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue INDUCTION_TIME_MULTIPLIER = BUILDER
            .comment("Multiplier on the recipe's cooking time (0.5 = 100 ticks for a normal 200-tick furnace recipe).")
            .defineInRange("timeMultiplier", 0.5, 0.01, 10.0);

    public static final ModConfigSpec.IntValue INDUCTION_EXPERIENCE_TANK = BUILDER
            .comment("Size in mB of the tank its smelting experience is banked in as Liquid Experience (20 mB a point), drained through",
                    "Experience faces. A full tank stops banking: the rest is held for the player taking the output, as before.")
            .defineInRange("experienceTankCapacity", 8_000, 0, 1_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_MERCURY_TANK = BUILDER
            .comment("Size in mB of the by-product tank retorting an amalgam gives its Mercury back into, drained through By-product",
                    "faces. While it's full the furnace retorts nothing.")
            .defineInRange("mercuryTankCapacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_MERCURY_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Mercury it pushes out of its By-product faces with auto-eject on.")
            .defineInRange("mercuryOutputRate", 200, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Metal Press: presses ingots into plates, gears and rods with a die, using FE. Recipes are data-driven",
                "(arcforge:pressing) and set the time.").push("metalPress");
    }

    public static final ModConfigSpec.IntValue PRESS_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue PRESS_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue PRESS_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while pressing, before upgrades (a 100-tick recipe costs 100x this).")
            .defineInRange("energyPerTick", 20, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Arc Melter: melts rock into lava with FE. Recipes are data-driven (arcforge:melting).").push("arcMelter");
    }

    public static final ModConfigSpec.IntValue MELTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 40_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue MELTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in. Keep it at 16x energyPerTick or more, so 8 Speed upgrades can run flat out.")
            .defineInRange("maxEnergyInput", 2_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue MELTER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while melting, before upgrades. With energyPerMb this sets the time: 250 mB at 50 FE/mB and 100 FE/t is 125 ticks.")
            .defineInRange("energyPerTick", 100, 1, 100_000);

    public static final ModConfigSpec.IntValue MELTER_ENERGY_PER_MB = BUILDER
            .comment("FE per mB of fluid made, before Energy upgrades. A recipe's \"energy\" field overrides it. 50 FE/mB is about 63% of",
                    "what a Geothermal and Thermoelectric Plant get back from the lava.")
            .defineInRange("energyPerMb", 50, 0, 100_000);

    public static final ModConfigSpec.IntValue MELTER_TANK_CAPACITY = BUILDER
            .comment("Internal tank size in mB.")
            .defineInRange("tankCapacity", 4_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue MELTER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t it pushes out of its output faces.")
            .defineInRange("lavaOutputRate", 1_000, 1, 100_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Sifter: sieves gravel, sand, red sand and Deepslate Gravel for chances of ore dusts and minerals, with FE.",
                "Recipes are data-driven (arcforge:sifting, each output with its own chance); time and FE/t follow these unless a",
                "recipe sets them. It needs a Sifter Mesh: better meshes raise the chances and the speed, and wear out slowly.").push("sifter");
    }

    public static final ModConfigSpec.IntValue SIFTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue SIFTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue SIFTER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while sifting, before Speed and Energy upgrades.")
            .defineInRange("energyPerTick", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue SIFTER_TIME = BUILDER
            .comment("Ticks per block sifted, before the mesh and Speed upgrades.")
            .defineInRange("time", 100, 1, 72_000);

    public static final ModConfigSpec.DoubleValue SIFTER_STEEL_CHANCE = BUILDER
            .comment("Chance multiplier of a Steel Mesh (the base mesh).")
            .defineInRange("steelMeshChance", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_INVAR_CHANCE = BUILDER
            .comment("Chance multiplier of an Invar Mesh.")
            .defineInRange("invarMeshChance", 1.25, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_GARNET_CHANCE = BUILDER
            .comment("Chance multiplier of a Garnet Mesh (Garnet set in Invar Rods).")
            .defineInRange("garnetMeshChance", 1.5, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_TUNGSTEN_CHANCE = BUILDER
            .comment("Chance multiplier of a Tungsten Mesh.")
            .defineInRange("tungstenMeshChance", 1.5, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_SILICON_CARBIDE_CHANCE = BUILDER
            .comment("Chance multiplier of a Silicon Carbide Mesh (the top mesh).")
            .defineInRange("siliconCarbideMeshChance", 1.75, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_STEEL_SPEED = BUILDER
            .comment("Speed multiplier of a Steel Mesh.")
            .defineInRange("steelMeshSpeed", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_INVAR_SPEED = BUILDER
            .comment("Speed multiplier of an Invar Mesh.")
            .defineInRange("invarMeshSpeed", 1.5, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_GARNET_SPEED = BUILDER
            .comment("Speed multiplier of a Garnet Mesh.")
            .defineInRange("garnetMeshSpeed", 1.75, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_TUNGSTEN_SPEED = BUILDER
            .comment("Speed multiplier of a Tungsten Mesh.")
            .defineInRange("tungstenMeshSpeed", 2.0, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_SILICON_CARBIDE_SPEED = BUILDER
            .comment("Speed multiplier of a Silicon Carbide Mesh.")
            .defineInRange("siliconCarbideMeshSpeed", 2.5, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue SIFTER_MESH_WEAR_CHANCE = BUILDER
            .comment("Chance each block sifted wears the mesh by one point (Steel lasts 256 points, Invar 512, Garnet 768, Tungsten 1,024,",
                    "Silicon Carbide 2,048).")
            .defineInRange("meshWearChance", 1.0, 0.0, 1.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Diamond Press (Hardened): presses Graphite into Diamonds with a lot of FE and heat, only at minTemperature or",
                "hotter. Recipes are data-driven (arcforge:diamond_pressing); the Graphite per diamond, FE, heat, time and temperature",
                "follow these unless a recipe sets them. Set high on purpose: it's a late-game sink.").push("diamondPress");
    }

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 2_000_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 64_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_ENERGY_PER_DIAMOND = BUILDER
            .comment("FE per Diamond, before Energy upgrades, spread over the time.")
            .defineInRange("energyPerDiamond", 2_000_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_HEAT_PER_DIAMOND = BUILDER
            .comment("HU per Diamond, before Heat upgrades, spread over the time.")
            .defineInRange("heatPerDiamond", 240_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_GRAPHITE_PER_DIAMOND = BUILDER
            .comment("Graphite per Diamond.")
            .defineInRange("graphitePerDiamond", 4, 1, 64);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_TIME = BUILDER
            .comment("Ticks per Diamond, before Speed upgrades.")
            .defineInRange("time", 1_200, 1, 72_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_MIN_TEMPERATURE = BUILDER
            .comment("It only works at this °C or hotter.")
            .defineInRange("minTemperature", 1_400, 21, 10_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 200_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DIAMOND_PRESS_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full buffer.")
            .defineInRange("maxTemperature", 2_000, 100, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electron Beam Accelerator: irradiates items with an electron beam (Synthetic Quartz into Amethyst, Raw Rubber",
                "cross-linked into Rubber). Recipes are data-driven (arcforge:irradiating); the FE and time follow these unless a",
                "recipe sets them.").push("electronBeamAccelerator");
    }

    public static final ModConfigSpec.IntValue ELECTRON_BEAM_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 400_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTRON_BEAM_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 8_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue ELECTRON_BEAM_ENERGY_PER_OPERATION = BUILDER
            .comment("FE per operation, before Energy upgrades, spread over the time.")
            .defineInRange("energyPerOperation", 80_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ELECTRON_BEAM_TIME = BUILDER
            .comment("Ticks per operation, before Speed upgrades.")
            .defineInRange("time", 200, 1, 72_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Fiberizer: spins slag and basalt into mineral wool using FE and heat. Recipes are data-driven",
                "(arcforge:fiberizing) and set the FE/t, HU/t and minimum temperature.").push("fiberizer");
    }

    public static final ModConfigSpec.IntValue FIBERIZER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue FIBERIZER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue FIBERIZER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 10_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue FIBERIZER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_100, 21, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Infuser: soaks vanilla wood in creosote with FE, making treated wood. Recipes are data-driven",
                "(arcforge:infusing) and set the fluid used.").push("infuser");
    }

    public static final ModConfigSpec.IntValue INFUSER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue INFUSER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue INFUSER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while infusing, before upgrades.")
            .defineInRange("energyPerTick", 20, 1, 1_000_000);

    public static final ModConfigSpec.IntValue INFUSER_TANK_CAPACITY = BUILDER
            .comment("Fluid tank capacity in mB.")
            .defineInRange("tankCapacity", 8_000, 1_000, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electric Enchanter: enchants items and books with FE, Lapis Lazuli and Liquid Experience, to a target",
                "set in its GUI. Each level gained costs Lapis equal to the level and the vanilla enchanting cost of that level",
                "(in XP levels, as points from level 0) in Liquid Experience, at 20 mB a point.").push("electricEnchanter");
    }

    public static final ModConfigSpec.IntValue ENCHANTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 50_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue ENCHANTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ENCHANTER_ENERGY_PER_OPERATION = BUILDER
            .comment("FE per enchanting operation, before upgrades (drawn evenly over its time).")
            .defineInRange("energyPerOperation", 10_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ENCHANTER_TIME = BUILDER
            .comment("Ticks per enchanting operation, before Speed upgrades.")
            .defineInRange("ticksPerOperation", 100, 1, 72_000);

    public static final ModConfigSpec.IntValue ENCHANTER_TANK_CAPACITY = BUILDER
            .comment("Liquid Experience tank capacity in mB. Costs are drawn as they're needed, so any cost can be paid.")
            .defineInRange("tankCapacity", 32_000, 1_000, 1_000_000);

    public static final ModConfigSpec.DoubleValue ENCHANTER_XP_MULTIPLIER = BUILDER
            .comment("Multiplies the Liquid Experience each level costs.")
            .defineInRange("experienceCostMultiplier", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.BooleanValue ENCHANTER_ALLOW_TREASURE = BUILDER
            .comment("Whether it offers treasure enchantments (Mending, Frost Walker, the curses and so on).")
            .define("allowTreasure", false);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Machines that ferment, react, split and convert fluids and gases.").push("chemistry");
    }

    static {
        BUILDER.comment("Fermenter: ferments crops and water into Ethanol with FE. Recipes are data-driven (arcforge:fermenting)",
                "and set the time; FE per operation is time x energyPerTick unless a recipe sets its own energy.").push("fermenter");
    }

    public static final ModConfigSpec.IntValue FERMENTER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while fermenting, before upgrades.")
            .defineInRange("energyPerTick", 10, 1, 1_000_000);

    public static final ModConfigSpec.IntValue FERMENTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue FERMENTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000);

    public static final ModConfigSpec.IntValue FERMENTER_WATER_TANK = BUILDER
            .comment("Water tank size in mB.")
            .defineInRange("waterTank", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue FERMENTER_ETHANOL_TANK = BUILDER
            .comment("Ethanol tank size in mB.")
            .defineInRange("ethanolTank", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.DoubleValue FERMENTER_ADDITIVE_BONUS = BUILDER
            .comment("Extra Ethanol from each operation while the additive slot holds Dried Hops (#arcforge:fermenter_additives): 0.2 = +20%.")
            .defineInRange("additiveBonus", 0.2, 0.0, 10.0);

    public static final ModConfigSpec.IntValue FERMENTER_ADDITIVE_OPERATIONS = BUILDER
            .comment("Operations one Dried Hops lasts.")
            .defineInRange("additiveOperations", 4, 1, 1_000);

    public static final ModConfigSpec.DoubleValue FERMENTER_CO2_PER_ETHANOL = BUILDER
            .comment("Carbon Dioxide given off per mB of Ethanol made. It leaves through Gas Output faces; what doesn't fit in the "
                    + "tank goes into the air.")
            .defineInRange("carbonDioxidePerEthanol", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue FERMENTER_CO2_TANK = BUILDER
            .comment("Carbon Dioxide tank size in mB.")
            .defineInRange("carbonDioxideTank", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue FERMENTER_GAS_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Carbon Dioxide it pushes out of its Gas Output faces (shared across them).")
            .defineInRange("gasOutputRate", 100, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Mercury, from roasting Cinnabar Dust in the Chemical Reactor: what it does to anything wading in it without a",
                "full Hazmat Suit.").push("mercury");
    }

    public static final ModConfigSpec.IntValue MERCURY_POISON_SECONDS = BUILDER
            .comment("Seconds of Poison it gives, renewed each second something stays in it.")
            .defineInRange("poisonSeconds", 5, 1, 600);

    public static final ModConfigSpec.IntValue MERCURY_POISON_LEVEL = BUILDER
            .comment("The Poison's level (1 is Poison I).")
            .defineInRange("poisonLevel", 1, 1, 5);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Chemical Reactor: reacts an item and up to two fluids with FE. Recipes are data-driven (arcforge:chemical_reacting)",
                "and set the time; a recipe can set its own energy_per_tick.").push("chemicalReactor");
    }

    public static final ModConfigSpec.IntValue REACTOR_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 40_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue REACTOR_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in. Keep it at 16x energyPerTick or more, so 8 Speed upgrades can run flat out.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue REACTOR_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while reacting, before upgrades, for recipes that don't set their own.")
            .defineInRange("energyPerTick", 60, 1, 100_000);

    public static final ModConfigSpec.IntValue REACTOR_TANK_CAPACITY = BUILDER
            .comment("Size in mB of each of its tanks (three inputs, the output and the liquid by-product).")
            .defineInRange("tankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue REACTOR_OUTPUT_RATE = BUILDER
            .comment("Most mB/t it pushes out of its output faces with auto-eject.")
            .defineInRange("fluidOutputRate", 1_000, 1, 100_000);

    public static final ModConfigSpec.IntValue REACTOR_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU, for heated recipes (those with a heat_per_tick), taken in through Heat faces.")
            .defineInRange("heatCapacity", 40_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue REACTOR_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_200, 21, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Chemical Reactor Array: a 3x3x3 cube of Chemical Reactor Array Casings running every chemical_reacting",
                "recipe in three lanes at once, sharing its tanks, heat and FE.").push("chemicalReactorArray");
    }

    public static final ModConfigSpec.IntValue CRA_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 200_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue CRA_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 4_000, 1, 1_000_000_000);

    public static final ModConfigSpec.DoubleValue CRA_TIME_MULTIPLIER = BUILDER
            .comment("Each lane's time per operation, as a fraction of a Chemical Reactor's (0.5 = twice as fast).")
            .defineInRange("timeMultiplier", 0.5, 0.01, 10.0);

    public static final ModConfigSpec.DoubleValue CRA_ENERGY_MULTIPLIER = BUILDER
            .comment("Each working lane's FE/t, as a multiple of the recipe's (1.6 at twice the speed is 80% of the FE an operation).")
            .defineInRange("energyMultiplier", 1.6, 0.0, 100.0);

    public static final ModConfigSpec.IntValue CRA_TANK_CAPACITY = BUILDER
            .comment("Capacity of each of its five tanks (three inputs, the output and the by-product), in mB.")
            .defineInRange("tankCapacity", 32_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue CRA_OUTPUT_RATE = BUILDER
            .comment("Most mB/t pushed out of each output or by-product port, with auto-eject on.")
            .defineInRange("fluidOutputRate", 4_000, 1, 100_000);

    public static final ModConfigSpec.IntValue CRA_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU, for heated recipes, taken in through Heat ports.")
            .defineInRange("heatCapacity", 160_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue CRA_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_200, 21, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electrolyzer: splits water into Hydrogen and Oxygen with FE. Recipes are data-driven (arcforge:electrolyzing).",
                "Whatever the settings, an operation never costs less than balanceSafetyFactor times the FE the best setup",
                "could get back by burning what it makes (see EnergyBalance), so hydrogen is never free power.").push("electrolyzer");
    }

    public static final ModConfigSpec.IntValue ELECTROLYZER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in. Keep it at 16x energyPerTick or more, so 8 Speed upgrades can run flat out.")
            .defineInRange("maxEnergyInput", 8_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while splitting, before Speed upgrades. With the FE per operation this sets the time.")
            .defineInRange("energyPerTick", 400, 1, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_ENERGY_PER_MB_INPUT = BUILDER
            .comment("FE per mB of input (water), before Energy upgrades. A recipe's \"energy\" field overrides it.",
                    "1,200 FE per mB of water is 600 per mB of hydrogen.")
            .defineInRange("energyPerMbInput", 1_200, 0, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_WATER_CAPACITY = BUILDER
            .comment("Water tank size in mB.")
            .defineInRange("waterTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_GAS_CAPACITY = BUILDER
            .comment("Hydrogen and Oxygen tank sizes in mB (each).")
            .defineInRange("gasTankCapacity", 16_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_LIQUID_CAPACITY = BUILDER
            .comment("Liquid output tank size in mB: a recipe's third product (Lye, from Brine).")
            .defineInRange("liquidTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZER_GAS_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its Hydrogen, Oxygen and Output faces.")
            .defineInRange("gasOutputRate", 1_000, 1, 100_000);

    public static final ModConfigSpec.DoubleValue ELECTROLYZER_BALANCE_SAFETY_FACTOR = BUILDER
            .comment("Least FE an operation costs, as a multiple of the most FE its products can give back when burnt in the",
                    "best setup (1.25: always at least 25% more). Never below 1.0.")
            .defineInRange("balanceSafetyFactor", 1.25, 1.0, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Hydrothermal Carbonizer: cooks biomass (#arcforge:biomass) in water with heat (HU) into Bio-Coal, giving back",
                "some of the water. It only works at minTemperature or hotter. Recipes (arcforge:hydrothermal_carbonizing) set the",
                "water; the biomass per Bio-Coal, heat and time below apply to every recipe that doesn't set its own.")
                .push("hydrothermalCarbonizer");
    }

    public static final ModConfigSpec.IntValue HYDROTHERMAL_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 40_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 600, 21, 10_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_MIN_TEMPERATURE = BUILDER
            .comment("It only works at this temperature or hotter, in °C.")
            .defineInRange("minTemperature", 200, 21, 10_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_BIOMASS_PER_BIO_COAL = BUILDER
            .comment("Biomass items per Bio-Coal.")
            .defineInRange("biomassPerBioCoal", 8, 1, 64);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_HEAT_PER_OPERATION = BUILDER
            .comment("HU per Bio-Coal, before Heat upgrades (spread over the operation's time).")
            .defineInRange("heatPerOperation", 6_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_TIME = BUILDER
            .comment("Ticks per Bio-Coal, before Speed upgrades.")
            .defineInRange("time", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_TANK_CAPACITY = BUILDER
            .comment("Water tank and returned-water tank size, in mB each.")
            .defineInRange("tankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROTHERMAL_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of returned water it pushes out of its Output faces (shared across them).")
            .defineInRange("fluidOutputRate", 100, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Gasifier: biomass, Bio-Coal, coal, charcoal or Coal Coke + Steam -> Syngas + Wood Ash, with heat. Recipes",
                "are data-driven (arcforge:gasifying: the input, how many, and the Syngas made); steam, heat and time follow",
                "these unless a recipe sets them.").push("gasifier");
    }

    public static final ModConfigSpec.IntValue GASIFIER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 60_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue GASIFIER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full buffer.")
            .defineInRange("maxTemperature", 1_400, 100, 10_000);

    public static final ModConfigSpec.IntValue GASIFIER_MIN_TEMPERATURE = BUILDER
            .comment("It only works at this °C or hotter.")
            .defineInRange("minTemperature", 800, 21, 10_000);

    public static final ModConfigSpec.IntValue GASIFIER_HEAT_PER_OPERATION = BUILDER
            .comment("HU per operation, before Heat upgrades.")
            .defineInRange("heatPerOperation", 16_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue GASIFIER_TIME = BUILDER
            .comment("Ticks per operation, before Speed upgrades.")
            .defineInRange("time", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue GASIFIER_STEAM = BUILDER
            .comment("mB of Steam per operation.")
            .defineInRange("steamPerOperation", 500, 0, 100_000);

    public static final ModConfigSpec.DoubleValue GASIFIER_ASH_CHANCE = BUILDER
            .comment("Chance of a Wood Ash per operation.")
            .defineInRange("ashChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GASIFIER_STEAM_CAPACITY = BUILDER
            .comment("Steam tank size in mB.")
            .defineInRange("steamTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue GASIFIER_SYNGAS_CAPACITY = BUILDER
            .comment("Syngas tank size in mB.")
            .defineInRange("syngasTankCapacity", 16_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue GASIFIER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Syngas it pushes out of its Gas Output faces.")
            .defineInRange("gasOutputRate", 1_000, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Fischer-Tropsch Reactor: Syngas -> Naphtha, Light Oil and Heavy Oil, plus Water, with FE and heat, between",
                "minTemperature and maxOperatingTemperature (too hot or too cold, it stops). Recipes are data-driven",
                "(arcforge:fischer_tropsch: the Syngas used and the products); FE, heat and time follow these unless a recipe sets",
                "them. A catalyst dust in its catalyst slot is used up one every so many operations.").push("fischerTropschReactor");
    }

    public static final ModConfigSpec.IntValue FT_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue FT_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 4_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue FT_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while working, before Speed and Energy upgrades.")
            .defineInRange("energyPerTick", 80, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FT_HEAT_PER_TICK = BUILDER
            .comment("HU/t while working, before Speed upgrades.")
            .defineInRange("heatPerTick", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FT_TIME = BUILDER
            .comment("Ticks per operation, before Speed upgrades.")
            .defineInRange("time", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue FT_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue FT_BUFFER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full buffer (it can be heated past the operating window, and then stops).")
            .defineInRange("bufferMaxTemperature", 600, 100, 10_000);

    public static final ModConfigSpec.IntValue FT_MIN_TEMPERATURE = BUILDER
            .comment("It only works at this °C or hotter.")
            .defineInRange("minTemperature", 200, 21, 10_000);

    public static final ModConfigSpec.IntValue FT_MAX_TEMPERATURE = BUILDER
            .comment("It stops above this °C.")
            .defineInRange("maxOperatingTemperature", 350, 21, 10_000);

    public static final ModConfigSpec.BooleanValue FT_THERMOSTAT = BUILDER
            .comment("Whether its heat faces take heat only up to maxOperatingTemperature, so it can't be overheated. Set false",
                    "to let hotter sources push it past its window: then it stops until it has cooled back into it.")
            .define("thermostat", true);

    public static final ModConfigSpec.IntValue FT_COOLING_PER_TICK = BUILDER
            .comment("HU/t it sheds while hotter than maxOperatingTemperature.")
            .defineInRange("coolingPerTick", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FT_IRON_CATALYST_OPERATIONS = BUILDER
            .comment("Operations one Iron Dust lasts as the catalyst.")
            .defineInRange("ironCatalystOperations", 16, 1, 100_000);

    public static final ModConfigSpec.IntValue FT_NICKEL_CATALYST_OPERATIONS = BUILDER
            .comment("Operations one Nickel Dust lasts as the catalyst (twice the iron by default).")
            .defineInRange("nickelCatalystOperations", 32, 1, 100_000);

    public static final ModConfigSpec.IntValue FT_SYNGAS_CAPACITY = BUILDER
            .comment("Syngas tank size in mB.")
            .defineInRange("syngasTankCapacity", 16_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue FT_PRODUCT_CAPACITY = BUILDER
            .comment("Naphtha, Light Oil, Heavy Oil and Water tank sizes in mB (each).")
            .defineInRange("productTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue FT_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Catalytic Reformer: Naphtha + heat -> Gasoline and Hydrogen. Recipes are data-driven (arcforge:reforming: the feed,",
                "the products, heat_per_tick and min_temp, and time unless it follows the value here).",
                "Gasoline comes out of Output faces, Hydrogen out of Gas Output faces.").push("catalyticReformer");
    }

    public static final ModConfigSpec.IntValue REFORMER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue REFORMER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 700, 100, 10_000);

    public static final ModConfigSpec.IntValue REFORMER_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades (20 since the gasoline",
                    "balance pass; it was 40).")
            .defineInRange("time", 20, 1, 72_000);

    public static final ModConfigSpec.IntValue REFORMER_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue REFORMER_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue REFORMER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Coker: Bitumen + heat -> Petroleum Coke (it works as Coal Coke everywhere) and Refinery Gas. Recipes are",
                "data-driven (arcforge:coking). The coke comes out of Output faces, the gas out of Gas Output faces.").push("coker");
    }

    public static final ModConfigSpec.IntValue COKER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue COKER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 700, 100, 10_000);

    public static final ModConfigSpec.IntValue COKER_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 80, 1, 72_000);

    public static final ModConfigSpec.IntValue COKER_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue COKER_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue COKER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Lubricant Blender: Heavy Oil + FE -> Lubricant, the better turbine lubricant. Recipes are data-driven",
                "(arcforge:lubricant_blending).").push("lubricantBlender");
    }

    public static final ModConfigSpec.IntValue BLENDER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 50_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue BLENDER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue BLENDER_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 60, 1, 72_000);

    public static final ModConfigSpec.IntValue BLENDER_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue BLENDER_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue BLENDER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Hydrotreater: Sour Kerosene or Sour Diesel + Hydrogen + heat + FE -> clean Kerosene or Diesel and Hydrogen Sulfide.",
                "Recipes are data-driven (arcforge:hydrotreating). Fuels come out of Output faces, Hydrogen Sulfide out of Gas Output faces.").push("hydrotreater");
    }

    public static final ModConfigSpec.IntValue HYDROTREATER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 50_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 700, 100, 10_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_SECOND_FEED_CAPACITY = BUILDER
            .comment("Hydrogen tank size in mB.")
            .defineInRange("secondFeedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue HYDROTREATER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Sulfur Recovery Unit (the Claus process): Hydrogen Sulfide + Oxygen + heat -> Sulfur and Steam. Recipes are",
                "data-driven (arcforge:sulfur_recovery). The Sulfur comes out of Output faces, the Steam out of Gas Output faces.").push("sulfurRecoveryUnit");
    }

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 700, 100, 10_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_SECOND_FEED_CAPACITY = BUILDER
            .comment("Oxygen tank size in mB.")
            .defineInRange("secondFeedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SULFUR_RECOVERY_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Steam Methane Reformer: Natural Gas + Steam + heat (700°C or hotter) -> Hydrogen and Carbon Dioxide, much cheaper",
                "Hydrogen than the Electrolyzer. Recipes are data-driven (arcforge:steam_reforming). Both gases come out of Gas Output faces.").push("steamMethaneReformer");
    }

    public static final ModConfigSpec.IntValue SMR_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 20_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SMR_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 1000, 100, 10_000);

    public static final ModConfigSpec.IntValue SMR_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 20, 1, 72_000);

    public static final ModConfigSpec.IntValue SMR_FEED_CAPACITY = BUILDER
            .comment("Feed tank size in mB.")
            .defineInRange("feedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SMR_SECOND_FEED_CAPACITY = BUILDER
            .comment("Steam tank size in mB.")
            .defineInRange("secondFeedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SMR_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue SMR_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each product it pushes out of its faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Flare Stack: burns off any gas pushed into it (through any face but the top), so a refinery never stalls when a",
                "gas tank fills. Its flame shows at the top of its stack, as big as it burns.").push("flareStack");
    }

    public static final ModConfigSpec.IntValue FLARE_RATE = BUILDER
            .comment("Most gas it burns off in mB/t.")
            .defineInRange("burnRate", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue FLARE_TANK_CAPACITY = BUILDER
            .comment("Its gas tank (what's waiting to burn), in mB.")
            .defineInRange("tankCapacity", 4_000, 100, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Gas Wellhead: fitted on a Well Head drilled into a deposit's gas cap, it flows Natural Gas under the cap's own",
                "pressure, with no FE: fastest from a full cap, slower as it empties, and a trickle once it's spent.").push("gasWellhead");
    }

    public static final ModConfigSpec.IntValue GAS_WELLHEAD_RATE = BUILDER
            .comment("Natural Gas it flows from a full gas cap, in mB/t (2,000 since the gas turbine balance pass, so about three full wells",
                    "feed a 7x7x21 Gas Turbine Array; it was 500, and 200 before that). A Pumpjack on a gas cap flows the same.")
            .defineInRange("flowPerTick", 2_000, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue GAS_WELLHEAD_MIN_SHARE = BUILDER
            .comment("The share of that rate it still flows from a cap that's nearly spent (it slows in a straight line from full to",
                    "this).")
            .defineInRange("minShare", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GAS_WELLHEAD_TRICKLE = BUILDER
            .comment("Natural Gas per second a spent gas cap still gives, in mB.")
            .defineInRange("tricklePerSecond", 40, 0, 100_000);

    public static final ModConfigSpec.IntValue GAS_WELLHEAD_TANK_CAPACITY = BUILDER
            .comment("Its gas tank, in mB.")
            .defineInRange("tankCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GAS_WELLHEAD_OUTPUT_RATE = BUILDER
            .comment("Most mB/t it pushes out of its flow line (4,000: at least what it flows).")
            .defineInRange("outputRate", 4_000, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Carbon Reclaimer: Carbon Dioxide + Hydrogen -> Carbon Dust + Water, with FE. Recipes are data-driven",
                "(arcforge:carbon_reclaiming); a recipe may set its own amounts and energy, otherwise these apply. Whatever the",
                "settings, an operation never costs less than balanceSafetyFactor times the most FE its Carbon Dust can give back",
                "(burnt, or carbonized or gasified first; see EnergyBalance), so it renews carbon, never energy.").push("carbonReclaimer");
    }

    public static final ModConfigSpec.IntValue RECLAIMER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 400_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue RECLAIMER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in. Keep it at 16x energyPerTick or more, so 8 Speed upgrades can run flat out.")
            .defineInRange("maxEnergyInput", 64_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue RECLAIMER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while working, before Speed upgrades. With the FE per operation this sets the time.")
            .defineInRange("energyPerTick", 4_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue RECLAIMER_ENERGY_PER_OPERATION = BUILDER
            .comment("FE per Carbon Dust, before Energy upgrades (raised to the balance floor if lower: a Carbon Dust bakes into Coal",
                    "Coke, which gasifies into Syngas, so the floor is high).")
            .defineInRange("energyPerOperation", 800_000, 1, 100_000_000);

    public static final ModConfigSpec.IntValue RECLAIMER_CARBON_DIOXIDE = BUILDER
            .comment("mB of Carbon Dioxide per operation.")
            .defineInRange("carbonDioxidePerOperation", 250, 1, 100_000);

    public static final ModConfigSpec.IntValue RECLAIMER_HYDROGEN = BUILDER
            .comment("mB of Hydrogen per operation.")
            .defineInRange("hydrogenPerOperation", 500, 0, 100_000);

    public static final ModConfigSpec.IntValue RECLAIMER_WATER = BUILDER
            .comment("mB of Water made per operation.")
            .defineInRange("waterPerOperation", 250, 0, 100_000);

    public static final ModConfigSpec.IntValue RECLAIMER_TANK_CAPACITY = BUILDER
            .comment("Carbon Dioxide, Hydrogen and Water tank sizes in mB (each).")
            .defineInRange("tankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue RECLAIMER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Water it pushes out of its Output faces.")
            .defineInRange("fluidOutputRate", 500, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue RECLAIMER_BALANCE_SAFETY_FACTOR = BUILDER
            .comment("Least FE an operation costs, as a multiple of the most FE its Carbon Dust can give back in the best",
                    "setup (1.25: always at least 25% more). Never below 1.0.")
            .defineInRange("balanceSafetyFactor", 1.25, 1.0, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Machines that work in the world or on recipes for you.").push("automation");
    }

    static {
        BUILDER.comment("Assembler: crafts any crafting recipe set in its 3x3 pattern from the ingredients in its buffer, with FE.")
                .push("assembler");
    }

    public static final ModConfigSpec.IntValue ASSEMBLER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue ASSEMBLER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue ASSEMBLER_ENERGY_PER_CRAFT = BUILDER
            .comment("FE per craft, before Energy upgrades.")
            .defineInRange("energyPerCraft", 400, 0, 1_000_000);

    public static final ModConfigSpec.IntValue ASSEMBLER_CRAFT_TICKS = BUILDER
            .comment("Ticks per craft, before Speed upgrades.")
            .defineInRange("craftTicks", 20, 1, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Block Breaker: breaks the block in front of it into its inventory with FE, dropping what the right tool",
                "would (no enchantments). Harder blocks take longer.").push("blockBreaker");
    }

    public static final ModConfigSpec.IntValue BREAKER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue BREAKER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue BREAKER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while breaking, before upgrades.")
            .defineInRange("energyPerTick", 40, 0, 100_000);

    public static final ModConfigSpec.IntValue BREAKER_TICKS_PER_HARDNESS = BUILDER
            .comment("Ticks per point of the block's hardness (stone 1.5, iron ore 3, obsidian 50), before Speed upgrades.")
            .defineInRange("ticksPerHardness", 4, 1, 1_000);

    public static final ModConfigSpec.IntValue BREAKER_MIN_TICKS = BUILDER
            .comment("Fewest ticks a break takes, before Speed upgrades.")
            .defineInRange("minBreakTicks", 4, 1, 1_000);

    public static final ModConfigSpec.IntValue BREAKER_EXPERIENCE_TANK = BUILDER
            .comment("Size in mB of the tank the experience broken blocks drop (ores and others) is banked in as Liquid Experience",
                    "(20 mB a point) instead of spawning orbs, drained through Experience faces. A full tank stops banking: the rest drops",
                    "as orbs.")
            .defineInRange("experienceTankCapacity", 8_000, 0, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Block Placer: places blocks from its inventory in front of it, with FE.").push("blockPlacer");
    }

    public static final ModConfigSpec.IntValue PLACER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 10_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue PLACER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 500, 1, 1_000_000);

    public static final ModConfigSpec.IntValue PLACER_ENERGY_PER_PLACE = BUILDER
            .comment("FE per block placed, before Energy upgrades.")
            .defineInRange("energyPerPlace", 20, 0, 100_000);

    public static final ModConfigSpec.IntValue PLACER_INTERVAL = BUILDER
            .comment("Ticks between placements, before Speed upgrades.")
            .defineInRange("placeInterval", 4, 1, 1_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Vacuum Collector: pulls up dropped items within its range into its buffer, with FE.").push("vacuumCollector");
    }

    public static final ModConfigSpec.IntValue VACUUM_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue VACUUM_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue VACUUM_ENERGY_PER_ITEM = BUILDER
            .comment("FE per item entity picked up (a whole stack is one), before Energy upgrades.")
            .defineInRange("energyPerItem", 10, 0, 100_000);

    public static final ModConfigSpec.IntValue VACUUM_DEFAULT_RANGE = BUILDER
            .comment("Range a new collector starts at, in blocks out from it on every axis.")
            .defineInRange("defaultRange", 5, 1, 16);

    public static final ModConfigSpec.IntValue VACUUM_MAX_RANGE = BUILDER
            .comment("Largest range it can be set to.")
            .defineInRange("maxRange", 9, 1, 16);

    public static final ModConfigSpec.IntValue VACUUM_SCAN_INTERVAL = BUILDER
            .comment("Ticks between scans for items, before Speed upgrades.")
            .defineInRange("scanInterval", 5, 1, 1_000);

    public static final ModConfigSpec.IntValue VACUUM_MIN_ITEM_AGE = BUILDER
            .comment("Ticks an item must have been on the ground before it's taken (so a player's own drops aren't snatched at once).")
            .defineInRange("minItemAge", 10, 0, 6_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Tree Cutter: plants saplings from its inventory in an area in front of it and fells every fully grown tree",
                "there (logs, leaves and what they drop), replanting. Speed upgrades make it work more often, Energy upgrades cut the",
                "FE per log, Range upgrades widen the area.").push("treeCutter");
    }

    public static final ModConfigSpec.IntValue TREE_CUTTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_ENERGY_PER_LOG = BUILDER
            .comment("FE per log it fells, before Energy upgrades.")
            .defineInRange("energyPerLog", 200, 0, 1_000_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_ENERGY_PER_PLANT = BUILDER
            .comment("FE per sapling it plants, before Energy upgrades.")
            .defineInRange("energyPerPlant", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_INTERVAL = BUILDER
            .comment("Ticks between its actions (felling one tree, or planting one sapling), before Speed upgrades.")
            .defineInRange("interval", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_FERTILIZE_INTERVAL = BUILDER
            .comment("Ticks between bone meal uses on a sapling (one Bone Meal or fertilizer each), before Speed upgrades.")
            .defineInRange("fertilizeInterval", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue TREE_CUTTER_RADIUS = BUILDER
            .comment("Blocks from the middle of its area to its edge without Range upgrades (2: a 5x5 area).")
            .defineInRange("areaRadius", 2, 0, 16);

    public static final ModConfigSpec.IntValue TREE_CUTTER_RANGE_PER_UPGRADE = BUILDER
            .comment("Blocks each Range upgrade adds to the radius (1: eight make a 21x21 area).")
            .defineInRange("rangePerUpgrade", 1, 0, 8);

    public static final ModConfigSpec.IntValue TREE_CUTTER_MAX_LOGS = BUILDER
            .comment("Most logs it takes from one tree; a bigger one is left standing.")
            .defineInRange("maxLogsPerTree", 256, 1, 4_096);

    public static final ModConfigSpec.IntValue TREE_CUTTER_MAX_HEIGHT = BUILDER
            .comment("How far above its area it looks for a tree's logs and leaves, in blocks.")
            .defineInRange("maxTreeHeight", 32, 4, 256);

    public static final ModConfigSpec.BooleanValue TREE_CUTTER_COLLECT_LEAVES = BUILDER
            .comment("Whether it keeps the leaf blocks too (biomass for the Hydrothermal Carbonizer), as well as what the leaves",
                    "drop (saplings, sticks, apples).")
            .define("collectLeaves", true);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electric Pump: pumps the fluid source block directly below it using FE.").push("electricPump");
    }

    public static final ModConfigSpec.IntValue PUMP_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue PUMP_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue PUMP_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while pumping, before upgrades.")
            .defineInRange("energyPerTick", 10, 1, 1_000_000);

    public static final ModConfigSpec.IntValue PUMP_CYCLE_TICKS = BUILDER
            .comment("Ticks to pump one bucket (1,000 mB), before Speed upgrades.")
            .defineInRange("cycleTicks", 20, 1, 1_200);

    public static final ModConfigSpec.IntValue PUMP_TANK_CAPACITY = BUILDER
            .comment("Internal tank size in mB.")
            .defineInRange("tankCapacity", 16_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue PUMP_OUTPUT_RATE = BUILDER
            .comment("Most mB/t it pushes up out of its top face (and out of output faces with auto-eject).")
            .defineInRange("outputRate", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.BooleanValue PUMP_INFINITE_WATER = BUILDER
            .comment("Leave water in place when it is an infinite source (2+ water sources beside it), like a bucket would refill.")
            .define("pumpInfiniteWater", true);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> PUMP_SEAWATER_BIOME_TAGS = BUILDER
            .comment("Biome tags where water pumps up as Seawater (ocean and beach biomes).")
            .defineListAllowEmpty("seawaterBiomeTags", List.of("minecraft:is_ocean", "minecraft:is_beach"), () -> "minecraft:is_ocean",
                    value -> value instanceof String);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Arc Quarry: a 3x3x3 digital miner that mines a square area top-down, keeping only the blocks its filter picks.")
                .push("arcQuarry");
    }

    public static final ModConfigSpec.IntValue QUARRY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 500_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue QUARRY_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 20_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue QUARRY_ENERGY_PER_BLOCK = BUILDER
            .comment("FE per block mined, before Energy upgrades.")
            .defineInRange("energyPerBlock", 200, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue QUARRY_SILK_MULTIPLIER = BUILDER
            .comment("Multiplier on the FE per block with Silk Touch on.")
            .defineInRange("silkTouchMultiplier", 5.0, 1.0, 100.0);

    public static final ModConfigSpec.IntValue QUARRY_TICKS_PER_BLOCK = BUILDER
            .comment("Ticks per block mined, before Speed upgrades.")
            .defineInRange("ticksPerBlock", 20, 1, 1_000);

    public static final ModConfigSpec.IntValue QUARRY_DEFAULT_RADIUS = BUILDER
            .comment("Radius a new quarry starts with (the area is 2 x radius + 1 blocks square).")
            .defineInRange("defaultRadius", 10, 0, 64);

    public static final ModConfigSpec.IntValue QUARRY_MAX_RADIUS = BUILDER
            .comment("Largest radius it can be set to.")
            .defineInRange("maxRadius", 32, 0, 64);

    public static final ModConfigSpec.IntValue QUARRY_DEFAULT_MIN_Y = BUILDER
            .comment("Lowest layer a new quarry mines.")
            .defineInRange("defaultMinY", 0, -2_048, 2_048);

    public static final ModConfigSpec.IntValue QUARRY_DEFAULT_MAX_Y = BUILDER
            .comment("Highest layer a new quarry mines.")
            .defineInRange("defaultMaxY", 60, -2_048, 2_048);

    public static final ModConfigSpec.IntValue QUARRY_SCAN_PER_TICK = BUILDER
            .comment("Positions it scans per tick (a radius-32 area 384 blocks deep is about 1.6 million positions: 2.5 seconds).")
            .defineInRange("scanBlocksPerTick", 32_768, 64, 262_144);

    public static final ModConfigSpec.BooleanValue QUARRY_CHUNK_LOADING = BUILDER
            .comment("Keep the quarry's chunk and the chunk it's mining (or scanning) loaded while it works.")
            .define("chunkLoading", false);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Multiblock machines, and settings they share.").push("multiblocks");
    }

    static {
        BUILDER.comment("Shared multiblock settings.").push("multiblock");
    }

    public static final ModConfigSpec.IntValue MULTIBLOCK_PUSH_INTERVAL = BUILDER
            .comment("Ticks between pushes out of output and by-product faces into neighbouring inventories and tanks.")
            .defineInRange("autoPushInterval", 10, 1, 1_200);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Arc Crushing Array: 3x3x3 multiblock with three crushing lanes.").push("arcCrushingArray");
    }

    public static final ModConfigSpec.IntValue ARRAY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue ARRAY_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ARRAY_ENERGY_PER_TICK = BUILDER
            .comment("FE/t per working lane, before upgrades.")
            .defineInRange("energyPerTick", 16, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue ARRAY_TIME_MULTIPLIER = BUILDER
            .comment("Recipe time multiplier (0.5 = twice as fast as the Arc Crusher).")
            .defineInRange("timeMultiplier", 0.5, 0.01, 10.0);

    public static final ModConfigSpec.IntValue ARRAY_ORE_YIELD = BUILDER
            .comment("Main output multiplier for ore recipes (\"ore\": true). 1: the Array is the Arc Crusher's rung of the ore ladder, faster and in three lanes;",
                    "above 1 it multiplies crushed ore, which lets it skip rungs.")
            .defineInRange("oreYield", 1, 1, 16);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Induction Furnace Array: 3x3x3 multiblock with three smelting lanes.").push("inductionFurnaceArray");
    }

    public static final ModConfigSpec.IntValue INDUCTION_ARRAY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_ARRAY_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_ARRAY_ENERGY_PER_TICK = BUILDER
            .comment("FE/t per working lane, before upgrades.")
            .defineInRange("energyPerTick", 16, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue INDUCTION_ARRAY_TIME_MULTIPLIER = BUILDER
            .comment("Multiplier on the recipe's cooking time (0.25 = 50 ticks, twice as fast as the Induction Furnace).")
            .defineInRange("timeMultiplier", 0.25, 0.01, 10.0);

    public static final ModConfigSpec.IntValue INDUCTION_ARRAY_EXPERIENCE_TANK = BUILDER
            .comment("Size in mB of the tank its smelting experience is banked in as Liquid Experience (20 mB a point), drained through",
                    "Experience faces. A full tank stops banking: the rest is held for the player taking the output, as before.")
            .defineInRange("experienceTankCapacity", 16_000, 0, 1_000_000);

    public static final ModConfigSpec.IntValue INDUCTION_ARRAY_MERCURY_TANK = BUILDER
            .comment("Size in mB of the by-product tank its three lanes retort amalgams' Mercury back into, drained through By-product",
                    "ports. While it's full the array retorts nothing.")
            .defineInRange("mercuryTankCapacity", 16_000, 100, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Metal Pressing Array: 3x3x3 multiblock with three pressing lanes, each with its own die.").push("metalPressingArray");
    }

    public static final ModConfigSpec.IntValue PRESSING_ARRAY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue PRESSING_ARRAY_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 1_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue PRESSING_ARRAY_ENERGY_PER_TICK = BUILDER
            .comment("FE/t per working lane, before upgrades.")
            .defineInRange("energyPerTick", 16, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue PRESSING_ARRAY_TIME_MULTIPLIER = BUILDER
            .comment("Recipe time multiplier (0.5 = twice as fast as the Metal Press).")
            .defineInRange("timeMultiplier", 0.5, 0.01, 10.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Carbonizer: multiblock that bakes coal into coal coke, collecting creosote. Recipes are data-driven (arcforge:carbonizing).")
                .push("carbonizer");
    }

    public static final ModConfigSpec.IntValue CARBONIZER_MAX_SLICES = BUILDER
            .comment("Most slices (chambers) one Carbonizer can have. Each slice is 1 wide x 2 tall x 2 deep.")
            .defineInRange("maxSlices", 8, 1, 8);

    public static final ModConfigSpec.IntValue CARBONIZER_CREOSOTE_PER_VOLUME = BUILDER
            .comment("Creosote buffer capacity per block of slice volume, in mB (a 2x2 slice gets 4x this, a 3x3 slice 9x).")
            .defineInRange("creosotePerSliceBlock", 1_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue CARBONIZER_MIN_CREOSOTE_CAPACITY = BUILDER
            .comment("Smallest creosote buffer, in mB, whatever the slice count.")
            .defineInRange("minCreosoteCapacity", 8_000, 250, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Arcforge Furnace: 3x3x6 brick multiblock that smelts steel. Recipes are data-driven (arcforge:arcforge_smelting).")
                .push("arcforgeFurnace");
    }

    public static final ModConfigSpec.IntValue FURNACE_MAX_HEAT = BUILDER
            .comment("Hottest the furnace can get, in °C.")
            .defineInRange("maxHeat", 1_600, 100, 10_000);

    public static final ModConfigSpec.IntValue FURNACE_HEAT_GAIN = BUILDER
            .comment("°C gained per tick while fuel burns.")
            .defineInRange("heatGainPerTick", 2, 1, 1_000);

    public static final ModConfigSpec.IntValue FURNACE_HEAT_LOSS = BUILDER
            .comment("°C lost per tick while no fuel burns.")
            .defineInRange("heatLossPerTick", 1, 1, 1_000);

    public static final ModConfigSpec.IntValue FURNACE_FUEL_BURN_TICKS = BUILDER
            .comment("Ticks one fuel item (#arcforge:arcforge_furnace_fuels, e.g. coal coke) keeps the furnace heating.")
            .defineInRange("fuelBurnTicks", 800, 1, 32_000);

    public static final ModConfigSpec.IntValue FURNACE_OXYGEN_CAPACITY = BUILDER
            .comment("Oxygen tank size in mB (fed through Oxygen ports).")
            .defineInRange("oxygenTankCapacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue FURNACE_OXYGEN_PER_SMELT = BUILDER
            .comment("Oxygen a smelt uses when it starts, in mB. With less than this it runs at normal speed.")
            .defineInRange("oxygenPerSmelt", 50, 1, 100_000);

    public static final ModConfigSpec.DoubleValue FURNACE_OXYGEN_SPEED = BUILDER
            .comment("How much faster a smelt with oxygen runs (1.5: in 1/1.5 of the time).")
            .defineInRange("oxygenSpeedMultiplier", 1.5, 1.0, 100.0);

    public static final ModConfigSpec.DoubleValue FURNACE_OXY_ACETYLENE_SPEED = BUILDER
            .comment("How much faster a smelt boosted with Oxy-Acetylene (in place of Oxygen, the same oxygenPerSmelt) runs.")
            .defineInRange("oxyAcetyleneSpeedMultiplier", 2.0, 1.0, 100.0);

    public static final ModConfigSpec.IntValue FURNACE_EXPERIENCE_TANK = BUILDER
            .comment("Size in mB of the tank the experience of its recipes (their \"experience\") is banked in as Liquid Experience (20 mB",
                    "a point), drained through Experience ports. A full tank stops banking until it's drained.")
            .defineInRange("experienceTankCapacity", 16_000, 0, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Arcforge Furnace Array: a solid 3x3x3 electric arc furnace that runs every Arcforge Furnace recipe in three lanes",
                "at once, and recycles worn metal gear (arcforge:recycling). It runs on FE alone: coal coke is only ever a recipe's",
                "reagent, never burned for heat.")
                .push("arcforgeFurnaceArray");
    }

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 200_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_MAX_INPUT = BUILDER
            .comment("Least FE/t it takes in. It takes in at least what the arc and the three lanes draw with its upgrades, and its",
                    "buffer holds at least two ticks of that.")
            .defineInRange("maxEnergyInput", 4_096, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_HEATING_ENERGY = BUILDER
            .comment("FE/t the arc draws to heat the bath, while it's below maxHeat and has work (before Energy upgrades). Held at",
                    "maxHeat it draws nothing for heat.")
            .defineInRange("heatingEnergyPerTick", 512, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_ENERGY_PER_TICK = BUILDER
            .comment("FE/t per working lane, on top of the heating draw (before upgrades).")
            .defineInRange("energyPerTick", 256, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_HEAT_GAIN = BUILDER
            .comment("°C a tick it heats by while the arc is drawing (the coke Arcforge Furnace: 2).")
            .defineInRange("heatGainPerTick", 4, 1, 1_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_HEAT_LOSS = BUILDER
            .comment("°C a tick it cools by with no FE or no work, down to 20 °C.")
            .defineInRange("heatLossPerTick", 2, 0, 1_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_MAX_HEAT = BUILDER
            .comment("Hottest it gets, in °C. A smelt progresses only at or above its recipe's min_temp.")
            .defineInRange("maxHeat", 1_600, 100, 10_000);

    public static final ModConfigSpec.DoubleValue FURNACE_ARRAY_TIME_MULTIPLIER = BUILDER
            .comment("Multiplier on each recipe's time (0.5: twice as fast as the Arcforge Furnace, in each of three lanes).")
            .defineInRange("timeMultiplier", 0.5, 0.01, 10.0);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_OXYGEN_CAPACITY = BUILDER
            .comment("Size of its Oxygen tank, in mB. A smelt that starts with the Arcforge Furnace's oxygenPerSmelt in the tank uses",
                    "it and runs at that furnace's oxygenSpeedMultiplier (oxyAcetyleneSpeedMultiplier with Oxy-Acetylene).")
            .defineInRange("oxygenTankCapacity", 16_000, 0, 1_000_000);

    public static final ModConfigSpec.IntValue FURNACE_ARRAY_EXPERIENCE_TANK = BUILDER
            .comment("Size in mB of the tank its smelting experience is banked in as Liquid Experience (20 mB a point), drained through",
                    "Experience faces. A full tank stops banking until it's drained.")
            .defineInRange("experienceTankCapacity", 32_000, 0, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electrolyzing Array: a solid 3x3x3 that does the Electrolyzer's work in bulk, running every arcforge:electrolyzing",
                "recipe in three lanes that share its tanks. A batch costs what the Electrolyzer charges (the recipe's energy, cut by",
                "Energy upgrades but never below the electrolysis floor, electrolyzer.balanceSafetyFactor): the array is faster, never",
                "cheaper. Ports go only in its fitted bays.")
                .push("electrolyzingArray");
    }

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 200_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_MAX_INPUT = BUILDER
            .comment("Least FE/t its Energy bay takes in. It takes in at least what the three lanes draw (24,576 FE/t, 393,216 with 8 Speed",
                    "upgrades), and its buffer holds at least two ticks of that, so upgrades never outrun it.")
            .defineInRange("maxEnergyInput", 32_768, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_ENERGY_PER_TICK_PER_LANE = BUILDER
            .comment("FE/t each working lane pays into its batch (Speed upgrades draw it 2^(n/2) times as fast). A batch takes",
                    "its cost / this ticks: on water at the default floor (314,087 FE a batch) the three lanes make about 15.7 mB/t of",
                    "Hydrogen and 7.8 of Oxygen.")
            .defineInRange("energyPerTickPerLane", 8_192, 1, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_INPUT_CAPACITY = BUILDER
            .comment("The input tank (water, Brine, Heavy Water...), in mB.")
            .defineInRange("inputTankCapacity", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_GAS_CAPACITY = BUILDER
            .comment("Each gas tank (the primary gas: Hydrogen or Deuterium; the secondary: Oxygen, Chlorine or Fluorine), in mB. A full",
                    "one stops the array unless its vent is on.")
            .defineInRange("gasTankCapacity", 64_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_LIQUID_CAPACITY = BUILDER
            .comment("The liquid by-product's tank (Lye, Potassium Hydroxide Solution), in mB. It can't be vented: a full one stops it.")
            .defineInRange("liquidTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue ELECTROLYZING_ARRAY_OUTPUT_RATE = BUILDER
            .comment("Most mB/t each of its Hydrogen, secondary gas and Output bays pushes out (they always push).")
            .defineInRange("outputRate", 4_000, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Distillation Array: a refinery column 2x2 or 3x3 across and 4 to 16 tall that splits creosote and Crude Oil",
                "into fractions with heat. Recipes are data-driven (arcforge:distilling) and set what each height makes. The feed rate,",
                "heat buffer and tanks scale with the column: the rate and heat buffer by its cross-section (a 3x3 x2.25) and height",
                "(per 4 blocks), the tanks by its volume against a 2x2x8.")
                .push("distillationArray");
    }

    public static final ModConfigSpec.IntValue DISTILLATION_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU for a 2x2 column 4 high.")
            .defineInRange("heatCapacity", 40_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DISTILLATION_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 1_400, 400, 10_000);

    public static final ModConfigSpec.IntValue DISTILLATION_FEED_RATE = BUILDER
            .comment("Feed distilled per tick in mB, for a 2x2 column 4 high (2x2x8: 20 mB/t; 3x3x16: 90 mB/t).")
            .defineInRange("feedPerTick", 10, 1, 100_000);

    public static final ModConfigSpec.IntValue DISTILLATION_FEED_CAPACITY = BUILDER
            .comment("Feed (creosote or Crude Oil) tank size in mB, for a 2x2 column 8 high.")
            .defineInRange("feedCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DISTILLATION_STEAM_CAPACITY = BUILDER
            .comment("Steam tank size in mB, for a 2x2 column 8 high.")
            .defineInRange("steamCapacity", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DISTILLATION_OUTPUT_CAPACITY = BUILDER
            .comment("Size of each product tank (Refinery Gas, Naphtha, Kerosene, Light Oil, Diesel, Heavy Oil, Bitumen) in mB, for a",
                    "2x2 column 8 high.")
            .defineInRange("outputCapacity", 8_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Thermal Evaporator Array: a fixed 3x3x9 tower that boils fluids down with heat (Seawater into Brine, Brine",
                "into Salt), returning most of the steam as Water. Recipes are data-driven (arcforge:evaporating) and set the heat per",
                "operation; how fast it works is set here.").push("thermalEvaporator");
    }

    public static final ModConfigSpec.IntValue EVAPORATOR_THROUGHPUT = BUILDER
            .comment("mB of input evaporated per tick at fullSpeedTemperature (more when hotter, see maxSpeed).")
            .defineInRange("throughput", 25, 1, 100_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_MIN_TEMPERATURE = BUILDER
            .comment("It works only at this temperature (°C) or hotter.")
            .defineInRange("minTemperature", 100, 20, 10_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_FULL_SPEED_TEMPERATURE = BUILDER
            .comment("At this temperature (°C) it runs at its throughput; hotter, it goes faster still (see maxSpeed).")
            .defineInRange("fullSpeedTemperature", 400, 21, 10_000);

    public static final ModConfigSpec.DoubleValue EVAPORATOR_MIN_SPEED = BUILDER
            .comment("Share of its throughput at minTemperature; it rises in a straight line to 1 at fullSpeedTemperature.")
            .defineInRange("minSpeed", 0.2, 0.01, 1.0);

    public static final ModConfigSpec.DoubleValue EVAPORATOR_MAX_SPEED = BUILDER
            .comment("Multiple of its throughput at maxTemperature; it rises in a straight line from 1 at fullSpeedTemperature.",
                    "1 keeps it at its throughput above fullSpeedTemperature. Heat per mB doesn't change, so faster uses heat faster.")
            .defineInRange("maxSpeed", 2.5, 1.0, 100.0);

    public static final ModConfigSpec.IntValue EVAPORATOR_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 200_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C. Heat only flows in from something hotter.")
            .defineInRange("maxTemperature", 1_000, 100, 10_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_INPUT_CAPACITY = BUILDER
            .comment("Input tank (Seawater or Brine) size in mB.")
            .defineInRange("inputCapacity", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_OUTPUT_CAPACITY = BUILDER
            .comment("Brine (fluid result) tank size in mB.")
            .defineInRange("outputCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_WATER_CAPACITY = BUILDER
            .comment("Returned Water tank size in mB. When it's full, the water that doesn't fit is lost as steam and evaporating",
                    "carries on.")
            .defineInRange("waterCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue EVAPORATOR_BYPRODUCT_CAPACITY = BUILDER
            .comment("Lithium Brine (by-product) tank size in mB. When it's full, the by-product that doesn't fit is lost and",
                    "evaporating carries on.")
            .defineInRange("byproductCapacity", 8_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Oil Derrick: a 3x3 drilling rig nine blocks tall, built over an oil deposit. It drills down to the oil with FE,",
                "Water and Steel Pipes, then turns into a Well Head for a Pumpjack (handing back its blocks).").push("oilDerrick");
    }

    public static final ModConfigSpec.IntValue DERRICK_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 200_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DERRICK_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 2_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue DERRICK_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while drilling.")
            .defineInRange("energyPerTick", 120, 0, 1_000_000);

    public static final ModConfigSpec.IntValue DERRICK_WATER_PER_TICK = BUILDER
            .comment("Water (drilling mud) used per tick while drilling, in mB.")
            .defineInRange("waterPerTick", 10, 0, 100_000);

    public static final ModConfigSpec.IntValue DERRICK_WATER_CAPACITY = BUILDER
            .comment("Water tank size in mB.")
            .defineInRange("waterCapacity", 8_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DERRICK_TICKS_PER_BLOCK = BUILDER
            .comment("Ticks to drill one block deeper.")
            .defineInRange("ticksPerBlock", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue DERRICK_BLOCKS_PER_PIPE = BUILDER
            .comment("Blocks of hole one Steel Pipe lines.")
            .defineInRange("blocksPerPipe", 4, 1, 1_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Pumpjack: a 3x5 pumping unit built on a Well Head. It pumps Crude Oil from the deposit under it with FE, slowing",
                "as the deposit drains; a drained deposit keeps giving a trickle for good.").push("pumpjack");
    }

    public static final ModConfigSpec.IntValue PUMPJACK_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 100_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue PUMPJACK_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue PUMPJACK_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while pumping with no Speed upgrades (the same however fast the deposit gives oil); Speed upgrades",
                    "multiply it as they multiply the rate (see speedUpgradeBonus).")
            .defineInRange("energyPerTick", 60, 0, 1_000_000);

    public static final ModConfigSpec.IntValue PUMPJACK_RATE = BUILDER
            .comment("Crude Oil pumped per tick from a full deposit with no Speed upgrades, in mB (120 since the gasoline balance pass,",
                    "so about four Pumpjacks with 8 Speed upgrades make Gasoline enough for a 7x7x21 Gas Turbine Array; it was 60, and",
                    "30 before that).")
            .defineInRange("pumpPerTick", 120, 1, 100_000);

    public static final ModConfigSpec.DoubleValue PUMPJACK_SPEED_BONUS = BUILDER
            .comment("What each Speed upgrade adds to the pumping rate and its FE/t: x(1 + this x upgrades), so x4 with all",
                    "8 at 0.375 (the Pumpjack's own curve, not the usual 2^(n/2)). The drained-deposit trickle isn't sped up.")
            .defineInRange("speedUpgradeBonus", 0.375, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue PUMPJACK_MIN_SHARE = BUILDER
            .comment("The share of that rate it still pumps from a deposit that's nearly dry (it slows in a straight line from",
                    "full to this).")
            .defineInRange("minShare", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PUMPJACK_TRICKLE = BUILDER
            .comment("Crude Oil per second a drained deposit still gives each Pumpjack, in mB (it never runs dry).")
            .defineInRange("tricklePerSecond", 40, 0, 100_000);

    public static final ModConfigSpec.IntValue PUMPJACK_TANK_CAPACITY = BUILDER
            .comment("Crude Oil tank size in mB.")
            .defineInRange("tankCapacity", 16_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Cracking Unit: a 3x3 multiblock five tall that cracks Heavy Oil with heat in the mode set in its GUI: catalytic",
                "(over a catalyst, into Naphtha, Diesel, Refinery Gas and Light Oil) or hydrocracking (with Hydrogen, into mostly Diesel",
                "and Kerosene). Recipes are data-driven (arcforge:cracking: the mode, the feed, a second_input, products, heat, min_temp,",
                "the catalyst and how many operations one catalyst item lasts).").push("crackingUnit");
    }

    public static final ModConfigSpec.IntValue CRACKING_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 80_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue CRACKING_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 800, 100, 10_000);

    public static final ModConfigSpec.IntValue CRACKING_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 20, 1, 72_000);

    public static final ModConfigSpec.IntValue CRACKING_FEED_CAPACITY = BUILDER
            .comment("Heavy Oil (feed) tank size in mB.")
            .defineInRange("feedTankCapacity", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue CRACKING_SECOND_FEED_CAPACITY = BUILDER
            .comment("Hydrogen tank size in mB (hydrocracking takes it).")
            .defineInRange("secondFeedTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue CRACKING_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 16_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Steam Cracker: a 3x3x3 multiblock, a furnace box with radiant tubes, that cracks Naphtha or Refinery Gas with steam",
                "at 800°C or hotter into Ethylene, Propylene, a little Hydrogen and a trickle of Heavy Oil. Recipes are data-driven",
                "(arcforge:steam_cracking: the feed, the steam (second_input), products, heat and min_temp).").push("steamCracker");
    }

    public static final ModConfigSpec.IntValue STEAM_CRACKER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size in HU.")
            .defineInRange("heatCapacity", 120_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue STEAM_CRACKER_MAX_TEMPERATURE = BUILDER
            .comment("°C of a full heat buffer.")
            .defineInRange("bufferMaxTemperature", 1_200, 100, 10_000);

    public static final ModConfigSpec.IntValue STEAM_CRACKER_TIME = BUILDER
            .comment("Ticks per operation for recipes that don't set their own time, before Speed upgrades.")
            .defineInRange("time", 20, 1, 72_000);

    public static final ModConfigSpec.IntValue STEAM_CRACKER_FEED_CAPACITY = BUILDER
            .comment("Feed (Naphtha or Refinery Gas) tank size in mB.")
            .defineInRange("feedTankCapacity", 32_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue STEAM_CRACKER_SECOND_FEED_CAPACITY = BUILDER
            .comment("Steam tank size in mB.")
            .defineInRange("steamTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue STEAM_CRACKER_PRODUCT_CAPACITY = BUILDER
            .comment("Each product tank's size in mB.")
            .defineInRange("productTankCapacity", 16_000, 1_000, 100_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Diesel Generator: an engine-generator set 3 wide and 3 tall that burns liquid and gas fuels straight to FE.",
                "Its length sets the engine: 5 long is a V8, 7 a V12, 9 a V16. Fuels and the FE each mB gives are data-driven",
                "(data map arcforge:engine_fuels, keyed by fluid): Diesel, Gasoline, Biodiesel and Refinery Gas by default; sour",
                "fuels are refused. It runs at full power while its FE buffer has room and throttles back to what's drawn when",
                "it's full.").push("dieselGenerator");
    }

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_MAX_OUTPUT = BUILDER
            .comment("FE/t at full power for the V8 (5 long), before power.generationMultiplier.")
            .defineInRange("maxPowerOutput", 3_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_MAX_OUTPUT_V12 = BUILDER
            .comment("FE/t at full power for the V12 (7 long), before power.generationMultiplier.")
            .defineInRange("maxPowerOutputV12", 8_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_MAX_OUTPUT_V16 = BUILDER
            .comment("FE/t at full power for the V16 (9 long), before power.generationMultiplier.")
            .defineInRange("maxPowerOutputV16", 15_000, 1, 10_000_000);

    public static final ModConfigSpec.DoubleValue DIESEL_GENERATOR_EFFICIENCY_V12 = BUILDER
            .comment("FE each mB of fuel makes in the V12, as a multiple of the V8's (the fuel's fe_per_mb).")
            .defineInRange("efficiencyV12", 1.05, 0.1, 10.0);

    public static final ModConfigSpec.DoubleValue DIESEL_GENERATOR_EFFICIENCY_V16 = BUILDER
            .comment("FE each mB of fuel makes in the V16, as a multiple of the V8's.")
            .defineInRange("efficiencyV16", 1.10, 0.1, 10.0);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_ENERGY_CAPACITY = BUILDER
            .comment("The V8's FE buffer; the bigger engines' grow with their output.")
            .defineInRange("energyCapacity", 400_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_MAX_OUTPUT_RATE = BUILDER
            .comment("Most FE/t each Energy port gives out.")
            .defineInRange("maxEnergyOutput", 16_384, 1, 100_000_000);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_TANK_CAPACITY = BUILDER
            .comment("The V8's fuel tank in mB; the bigger engines' grow with their length (7/5 and 9/5 of it).")
            .defineInRange("fuelTankCapacity", 16_000, 1_000, 100_000_000);

    public static final ModConfigSpec.IntValue DIESEL_GENERATOR_SPIN_UP = BUILDER
            .comment("Ticks it takes to run up from a standstill to full speed (and power).")
            .defineInRange("spinUpTicks", 60, 1, 1_200);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    // --- Farming ---

    static {
        BUILDER.comment("Farming: the Compost Bin, fertilizers, Loam and Loam Farmland, and the crops.").push("farming");
    }

    static {
        BUILDER.comment("Soil, fertilizers and crops.").push("growing");
    }

    static {
        BUILDER.comment("Compost Bin: fills with plant matter like a vanilla composter (each item's chance is the",
                "neoforge:compostables data map) and, once full, turns it into Compost.").push("compostBin");
    }

    public static final ModConfigSpec.IntValue COMPOST_BIN_ITEM_INTERVAL = BUILDER
            .comment("Ticks between items taken from its input slot (items fed by hoppers and conduits wait there).")
            .defineInRange("itemInterval", 10, 1, 1_200);

    public static final ModConfigSpec.IntValue COMPOST_BIN_READY_DELAY = BUILDER
            .comment("Ticks from full to the Compost being ready.")
            .defineInRange("readyDelay", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue COMPOST_BIN_YIELD = BUILDER
            .comment("Compost made from a full bin.")
            .defineInRange("compostPerBatch", 1, 1, 64);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Fertilizers: nutrients each adds to Loam Farmland (which holds 0 to 15).").push("fertilizers");
    }

    public static final ModConfigSpec.IntValue COMPOST_NUTRIENTS = BUILDER
            .comment("Nutrients from one Compost.")
            .defineInRange("compost", 2, 0, 15);

    public static final ModConfigSpec.IntValue WOOD_ASH_NUTRIENTS = BUILDER
            .comment("Nutrients from one Wood Ash.")
            .defineInRange("woodAsh", 3, 0, 15);

    public static final ModConfigSpec.IntValue POTASH_NUTRIENTS = BUILDER
            .comment("Nutrients from one Potash.")
            .defineInRange("potash", 3, 0, 15);

    public static final ModConfigSpec.IntValue GYPSUM_NUTRIENTS = BUILDER
            .comment("Nutrients from one Gypsum (Slaked Lime scrubbed with Sulfur Dioxide).")
            .defineInRange("gypsum", 3, 0, 15);

    public static final ModConfigSpec.IntValue VOLCANIC_ASH_NUTRIENTS = BUILDER
            .comment("Nutrients from one Volcanic Ash (crushed Scoria).")
            .defineInRange("volcanicAsh", 1, 0, 15);

    public static final ModConfigSpec.IntValue AGRICULTURAL_LIME_NUTRIENTS = BUILDER
            .comment("Nutrients from one Agricultural Lime (crushed Limestone or Travertine).")
            .defineInRange("agriculturalLime", 3, 0, 15);

    public static final ModConfigSpec.IntValue BASIC_SLAG_NUTRIENTS = BUILDER
            .comment("Nutrients from one Basic Slag.")
            .defineInRange("basicSlag", 3, 0, 15);

    public static final ModConfigSpec.IntValue MIXED_FERTILIZER_NUTRIENTS = BUILDER
            .comment("Nutrients from one Mixed Fertilizer.")
            .defineInRange("mixedFertilizer", 8, 0, 15);

    public static final ModConfigSpec.IntValue SEED_MEAL_NUTRIENTS = BUILDER
            .comment("Nutrients from one Seed Meal (milled seeds).")
            .defineInRange("seedMeal", 1, 0, 15);

    public static final ModConfigSpec.IntValue NPK_NUTRIENTS = BUILDER
            .comment("Nutrients from one NPK Fertilizer. It also enriches the farmland (see loamFarmland.npkGrowthMultiplier).")
            .defineInRange("npk", 15, 0, 15);

    public static final ModConfigSpec.IntValue DIGESTATE_NUTRIENTS = BUILDER
            .comment("Nutrients from one Digestate (the Biogas Digester's by-product).")
            .defineInRange("digestate", 4, 0, 15);

    public static final ModConfigSpec.DoubleValue WOOD_ASH_CHANCE = BUILDER
            .comment("Chance that burning one item of #arcforge:leaves_wood_ash (charcoal) in a Firebox or Combustion Plant",
                    "leaves a Wood Ash in its ash slot. A full ash slot loses it.")
            .defineInRange("woodAshChance", 0.5, 0.0, 1.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Loam (untilled).").push("loam");
    }

    public static final ModConfigSpec.DoubleValue LOAM_SAPLING_GROWTH_MULTIPLIER = BUILDER
            .comment("How much faster a sapling grows on Loam (2.0 = twice as fast; 1.0 = no faster). Each random tick the Loam",
                    "gets gives the sapling (multiplier - 1) more: whole units for sure, the rest as a chance.")
            .defineInRange("saplingGrowthMultiplier", 2.0, 1.0, 5.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Loam Farmland (tilled Loam) and Irrigated Loam Farmland. Neither can be trampled.").push("loamFarmland");
    }

    public static final ModConfigSpec.DoubleValue LOAM_DRYING_CHANCE = BUILDER
            .comment("Chance that a random tick away from water dries Loam Farmland by one step (vanilla farmland: 1.0,",
                    "so 0.5 stays moist twice as long). Irrigated Loam Farmland never dries.")
            .defineInRange("dryingChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue LOAM_GROWTH_MULTIPLIER = BUILDER
            .comment("How much faster crops grow on it while it has nutrients (1.5 = half again as fast; up to 2).",
                    "Each natural growth stage then has a (multiplier - 1) chance of an extra stage.")
            .defineInRange("growthMultiplier", 1.5, 1.0, 2.0);

    public static final ModConfigSpec.DoubleValue LOAM_NPK_GROWTH_MULTIPLIER = BUILDER
            .comment("How much faster crops grow on farmland enriched with NPK Fertilizer, while its nutrients last (2.0 = twice",
                    "as fast: every natural growth stage brings one more). Past 2, the rest is the chance of a third stage.")
            .defineInRange("npkGrowthMultiplier", 2.0, 1.0, 3.0);

    public static final ModConfigSpec.IntValue LOAM_NUTRIENTS_PER_STAGE = BUILDER
            .comment("Nutrients each growth stage of the crop on it uses.")
            .defineInRange("nutrientsPerStage", 1, 0, 15);

    public static final ModConfigSpec.IntValue LOAM_LEGUME_NUTRIENTS_PER_STAGE = BUILDER
            .comment("Nutrients each growth stage of a legume (#arcforge:legumes, e.g. Soybeans) adds to the Loam Farmland under it",
                    "instead of using any (capped at 15). Legumes grow at the nutrient rate even on empty farmland.")
            .defineInRange("legumeNutrientsPerStage", 1, 0, 15);

    public static final ModConfigSpec.DoubleValue LOAM_ROTATION_MULTIPLIER = BUILDER
            .comment("Crop rotation: how much faster a non-legume grows on Loam Farmland whose last harvested crop was a legume,",
                    "until it is harvested (1.25 = a quarter again as fast; on top of the nutrient bonus).")
            .defineInRange("rotationMultiplier", 1.25, 1.0, 2.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Hops: a perennial vine that climbs a Trellis on farmland and bears Hop Cones.").push("hops");
    }

    public static final ModConfigSpec.DoubleValue HOPS_GROWTH_CHANCE = BUILDER
            .comment("Chance that a random tick grows a vine one stage on moist farmland (half on dry).")
            .defineInRange("growthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HOP_CONES_MIN = BUILDER
            .comment("Fewest Hop Cones picked from a bearing trellis.")
            .defineInRange("conesMin", 1, 0, 64);

    public static final ModConfigSpec.IntValue HOP_CONES_MAX = BUILDER
            .comment("Most Hop Cones picked from a bearing trellis.")
            .defineInRange("conesMax", 3, 0, 64);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Machines that process crops, and the rustic hand-worked ones.").push("cropProcessing");
    }

    static {
        BUILDER.comment("Rustic farming machines and tools: unpowered, built from treated wood, copper and iron.").push("rusticMachines");
    }

    public static final ModConfigSpec.IntValue MACHINE_TIMER_TICKS = BUILDER
            .comment("Ticks between runs of a Planter or Harvester with no redstone attached (100 = 5 seconds). With redstone "
                    + "attached, each rising pulse runs it once instead.")
            .defineInRange("timerTicks", 100, 1, 72_000);

    public static final ModConfigSpec.IntValue PLANTER_RADIUS = BUILDER
            .comment("Planter area: a square of (2 x radius + 1) blocks in front of it (1 = 3x3).")
            .defineInRange("planterRadius", 1, 0, 8);

    public static final ModConfigSpec.IntValue HARVESTER_RADIUS = BUILDER
            .comment("Harvester area: a square of (2 x radius + 1) blocks in front of it (1 = 3x3).")
            .defineInRange("harvesterRadius", 1, 0, 8);

    public static final ModConfigSpec.IntValue SPREADER_RADIUS = BUILDER
            .comment("Fertilizer Spreader area: a square of (2 x radius + 1) blocks centred on it (2 = 5x5), down to 3 blocks below.")
            .defineInRange("spreaderRadius", 2, 0, 8);

    public static final ModConfigSpec.IntValue SPREADER_INTERVAL = BUILDER
            .comment("Ticks between the Fertilizer Spreader's checks of the soil.")
            .defineInRange("spreaderInterval", 40, 1, 72_000);

    public static final ModConfigSpec.IntValue SPREADER_THRESHOLD = BUILDER
            .comment("The Fertilizer Spreader tops up Loam Farmland whose nutrients are below this (0 to 15).")
            .defineInRange("spreaderThreshold", 4, 1, 15);

    public static final ModConfigSpec.IntValue SPRINKLER_RADIUS = BUILDER
            .comment("Copper Sprinkler range: farmland within this many blocks across (a square), down to 3 blocks below.")
            .defineInRange("sprinklerRadius", 4, 0, 8);

    public static final ModConfigSpec.IntValue SPRINKLER_WATER_PER_TICK = BUILDER
            .comment("Water (mB) the Copper Sprinkler uses each tick while it runs.")
            .defineInRange("sprinklerWaterPerTick", 1, 1, 1_000);

    public static final ModConfigSpec.IntValue SPRINKLER_TANK_CAPACITY = BUILDER
            .comment("Copper Sprinkler water tank capacity (mB).")
            .defineInRange("sprinklerTankCapacity", 1_000, 100, 64_000);

    public static final ModConfigSpec.IntValue SPRINKLER_INTERVAL = BUILDER
            .comment("Ticks between the Copper Sprinkler's passes over its area (moistening and the growth bonus).")
            .defineInRange("sprinklerInterval", 20, 1, 1_200);

    public static final ModConfigSpec.DoubleValue SPRINKLER_GROWTH_CHANCE = BUILDER
            .comment("Chance, each pass, that a crop in range gets an extra growth tick (a random tick).")
            .defineInRange("sprinklerGrowthChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SCARECROW_RADIUS = BUILDER
            .comment("Mobs can't trample farmland within this many blocks of a Scarecrow (a cube).")
            .defineInRange("scarecrowRadius", 9, 0, 32);

    public static final ModConfigSpec.IntValue SICKLE_RADIUS = BUILDER
            .comment("Sickle area: a square of (2 x radius + 1) crops around the one used (1 = 3x3).")
            .defineInRange("sickleRadius", 1, 0, 8);

    public static final ModConfigSpec.IntValue SCYTHE_RADIUS = BUILDER
            .comment("Scythe area: a square of (2 x radius + 1) crops around the one used (2 = 5x5).")
            .defineInRange("scytheRadius", 2, 0, 8);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Millstone: an unpowered quern. Recipes (arcforge:milling) set how many turns an item takes.").push("millstone");
    }

    public static final ModConfigSpec.IntValue MILLSTONE_HAND_COOLDOWN = BUILDER
            .comment("Ticks between turns by hand, so holding use turns it at a steady pace.")
            .defineInRange("handCooldown", 5, 0, 200);

    public static final ModConfigSpec.IntValue MILLSTONE_TURNS_PER_PULSE = BUILDER
            .comment("Turns each rising redstone pulse gives it.")
            .defineInRange("turnsPerPulse", 1, 1, 64);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Mill: the powered Millstone, with three lanes. Recipes (arcforge:milling) set the time per item.").push("mill");
    }

    public static final ModConfigSpec.IntValue MILL_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue MILL_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue MILL_ENERGY_PER_TICK = BUILDER
            .comment("FE/t for each lane that is milling, before upgrades.")
            .defineInRange("energyPerTick", 8, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue MILL_TIME_MULTIPLIER = BUILDER
            .comment("Each lane's time per item, as a share of the recipe's time (0.5 = twice as fast), before Speed upgrades.")
            .defineInRange("timeMultiplier", 0.5, 0.01, 100.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Oil Press: presses seeds into Seed Oil and Press Cake. Recipes (arcforge:oil_pressing) set the oil, cake and time.")
                .push("oilPress");
    }

    public static final ModConfigSpec.IntValue OIL_PRESS_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue OIL_PRESS_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue OIL_PRESS_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while pressing, before upgrades (unless a recipe sets its own energy).")
            .defineInRange("energyPerTick", 16, 1, 1_000_000);

    public static final ModConfigSpec.IntValue OIL_PRESS_OIL_TANK = BUILDER
            .comment("Seed Oil tank size in mB.")
            .defineInRange("oilTank", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue OIL_PRESS_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Seed Oil it pushes out of its Output faces (shared across them).")
            .defineInRange("fluidOutputRate", 100, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Seed Extractor: threshes crops into extra seeds. Recipes (arcforge:seed_extracting) set the seeds and time.")
                .push("seedExtractor");
    }

    public static final ModConfigSpec.IntValue SEED_EXTRACTOR_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue SEED_EXTRACTOR_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue SEED_EXTRACTOR_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while threshing, before upgrades.")
            .defineInRange("energyPerTick", 10, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Electric Composter: the Compost Bin's heap on FE. It takes the same plant matter at the same chances and gives",
                "compostBin.compostPerBatch Compost a full heap, but works items faster and never waits to be emptied.")
                .push("electricComposter");
    }

    public static final ModConfigSpec.IntValue ELECTRIC_COMPOSTER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 20_000, 1_000, 1_000_000_000);

    public static final ModConfigSpec.IntValue ELECTRIC_COMPOSTER_MAX_INPUT = BUILDER
            .comment("Most FE/t it takes in.")
            .defineInRange("maxEnergyInput", 200, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ELECTRIC_COMPOSTER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while composting, before upgrades.")
            .defineInRange("energyPerTick", 10, 1, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTRIC_COMPOSTER_TICKS_PER_ITEM = BUILDER
            .comment("Ticks per item worked, before Speed upgrades (the Compost Bin takes compostBin.itemInterval, 10, and then",
                    "waits readyDelay with a full heap).")
            .defineInRange("ticksPerItem", 2, 1, 1_200);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Grain Dryer: dries Hop Cones, grain and sorghum with heat (HU), no FE. Recipes (arcforge:drying) set the time "
                + "and HU/t.").push("grainDryer");
    }

    public static final ModConfigSpec.IntValue GRAIN_DRYER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 4_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue GRAIN_DRYER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 250, 21, 10_000);

    public static final ModConfigSpec.IntValue GRAIN_DRYER_MIN_TEMPERATURE = BUILDER
            .comment("It only dries while its heat buffer is above this, in °C.")
            .defineInRange("minTemperature", 60, 21, 10_000);

    public static final ModConfigSpec.IntValue GRAIN_DRYER_TANK_CAPACITY = BUILDER
            .comment("Fluid tank capacity in mB, for what it dries from a fluid (Latex into Raw Rubber).")
            .defineInRange("tankCapacity", 4_000, 1_000, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Resin Tap: hung on the side of a log with leaves above it (a living tree), it fills by itself. On a jungle",
                "log it drips Latex into its tank; on a spruce log it collects Pine Resin; on any other log, Pine Resin more",
                "slowly.").push("resinTap");
    }

    public static final ModConfigSpec.IntValue RESIN_TAP_INTERVAL = BUILDER
            .comment("Ticks between drips.")
            .defineInRange("interval", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue RESIN_TAP_LATEX_PER_DRIP = BUILDER
            .comment("Latex (mB) a tap on a jungle log gains each drip.")
            .defineInRange("latexPerDrip", 25, 1, 64_000);

    public static final ModConfigSpec.DoubleValue RESIN_TAP_SPRUCE_CHANCE = BUILDER
            .comment("Chance each drip that a tap on a spruce log gains a Pine Resin.")
            .defineInRange("spruceResinChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RESIN_TAP_OTHER_CHANCE = BUILDER
            .comment("Chance each drip that a tap on any other log gains a Pine Resin.")
            .defineInRange("otherResinChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue RESIN_TAP_TANK_CAPACITY = BUILDER
            .comment("Latex tank capacity (mB).")
            .defineInRange("tankCapacity", 1_000, 100, 64_000);

    public static final ModConfigSpec.IntValue RESIN_TAP_MAX_RESIN = BUILDER
            .comment("Pine Resin it holds before it stops collecting.")
            .defineInRange("maxResin", 16, 1, 64);

    public static final ModConfigSpec.IntValue RESIN_TAP_LEAF_SEARCH = BUILDER
            .comment("How far up the trunk (in blocks, from the tapped log) it looks for the tree's leaves.")
            .defineInRange("leafSearchHeight", 12, 1, 64);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Vulcanizer: cures Raw Rubber with Sulfur into Rubber with heat (HU), no FE. Recipes (arcforge:vulcanizing) set",
                "the inputs, time and HU/t.").push("vulcanizer");
    }

    public static final ModConfigSpec.IntValue VULCANIZER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 8_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue VULCANIZER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 400, 21, 10_000);

    public static final ModConfigSpec.IntValue VULCANIZER_MIN_TEMPERATURE = BUILDER
            .comment("It only works at this temperature or hotter, in °C.")
            .defineInRange("minTemperature", 140, 21, 10_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Fertilizer chemistry: nitrogen, ammonia and biogas.").push("farmChemistry");
    }

    static {
        BUILDER.comment("Air Separator: separates air into Nitrogen and Oxygen with FE, anywhere but the End. Recipes",
                "(arcforge:air_separating) set the amounts, time and FE/t.").push("airSeparator");
    }

    public static final ModConfigSpec.IntValue AIR_SEPARATOR_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 40_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue AIR_SEPARATOR_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 400, 1, 1_000_000);

    public static final ModConfigSpec.IntValue AIR_SEPARATOR_ENERGY_PER_TICK = BUILDER
            .comment("FE/t for a recipe that doesn't set its own.")
            .defineInRange("energyPerTick", 80, 1, 1_000_000);

    public static final ModConfigSpec.IntValue AIR_SEPARATOR_GAS_CAPACITY = BUILDER
            .comment("Size of each gas tank (Nitrogen, Oxygen), in mB.")
            .defineInRange("gasCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue AIR_SEPARATOR_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of each gas it pushes out of its faces for that gas (shared across them).")
            .defineInRange("outputRate", 200, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Haber Reactor: makes Ammonia from Hydrogen and Nitrogen with FE and heat, at minTemperature or hotter.",
                "Recipes (arcforge:synthesizing) set the gases, time, FE/t and HU/t.").push("haberReactor");
    }

    public static final ModConfigSpec.IntValue HABER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 40_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue HABER_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 400, 1, 1_000_000);

    public static final ModConfigSpec.IntValue HABER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t for a recipe that doesn't set its own.")
            .defineInRange("energyPerTick", 60, 1, 1_000_000);

    public static final ModConfigSpec.IntValue HABER_TANK_CAPACITY = BUILDER
            .comment("Size of each gas tank (two inputs, one output), in mB.")
            .defineInRange("tankCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue HABER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 20_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue HABER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 800, 21, 10_000);

    public static final ModConfigSpec.IntValue HABER_MIN_TEMPERATURE = BUILDER
            .comment("It only runs at this temperature or hotter, in °C.")
            .defineInRange("minTemperature", 450, 21, 10_000);

    public static final ModConfigSpec.IntValue HABER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Ammonia it pushes out of its Gas Output faces (shared across them).")
            .defineInRange("outputRate", 200, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Biogas Digester: a 3x3x3 multiblock that digests plant matter in water into Biogas and Digestate, while",
                "warm. Recipes (arcforge:digesting) set what each item gives and how long it takes.").push("biogasDigester");
    }

    public static final ModConfigSpec.IntValue DIGESTER_WATER_CAPACITY = BUILDER
            .comment("Water tank size, in mB.")
            .defineInRange("waterCapacity", 16_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue DIGESTER_GAS_CAPACITY = BUILDER
            .comment("Biogas tank size, in mB.")
            .defineInRange("gasCapacity", 32_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue DIGESTER_LANES = BUILDER
            .comment("Items it digests at once (each with its own recipe time).")
            .defineInRange("lanes", 4, 1, 9);

    public static final ModConfigSpec.IntValue DIGESTER_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 8_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue DIGESTER_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C.")
            .defineInRange("maxTemperature", 80, 21, 10_000);

    public static final ModConfigSpec.IntValue DIGESTER_MIN_TEMPERATURE = BUILDER
            .comment("It only digests at this temperature or hotter, in °C.")
            .defineInRange("minTemperature", 35, 21, 10_000);

    public static final ModConfigSpec.IntValue DIGESTER_HEAT_PER_TICK = BUILDER
            .comment("HU/t it uses while digesting (to stay warm), however many lanes are busy.")
            .defineInRange("heatPerTick", 2, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue DIGESTER_HOT_SPEED = BUILDER
            .comment("How fast it digests at maxTemperature, against minTemperature (1.0): it speeds up evenly in between, as",
                    "warmer (thermophilic) digestion does. 1.0 turns it off. Speed Upgrades multiply on top.")
            .defineInRange("hotSpeed", 2.0, 1.0, 10.0);

    public static final ModConfigSpec.IntValue DIGESTER_OUTPUT_RATE = BUILDER
            .comment("Most mB/t of Biogas it pushes out of its Gas Output ports (shared across them).")
            .defineInRange("outputRate", 400, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue DIGESTER_SULFUR_PER_THOUSAND_MB = BUILDER
            .comment("Sulfur Dust scrubbed out of every 1,000 mB of Biogas it makes (0.5: one dust per 2,000 mB). It collects in the",
                    "controller (a stack at most; more is lost) and leaves through Sulfur ports. 0 turns it off.")
            .defineInRange("sulfurPerThousandMb", 0.5, 0.0, 64.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Blocks that grow crops for you.").push("automatedFarms");
    }

    static {
        BUILDER.comment("Automated farms (Glass Cloche, Grow Chamber, Hydroponic Cell): a seed grows inside and is harvested over",
                "and over. Recipes (arcforge:cloche) set each crop's time at the Glass Cloche's speed and its harvest; the",
                "arcforge:cloche_soils data map sets how fast crops grow in each soil. Each farm's speed multiplies that.").push("cloche");
    }

    public static final ModConfigSpec.IntValue CLOCHE_FALLBACK_TIME = BUILDER
            .comment("Ticks a crop no recipe names (any vanilla-style crop from another mod) takes at speed 1.")
            .defineInRange("fallbackTime", 2_400, 20, 1_000_000);

    public static final ModConfigSpec.DoubleValue CLOCHE_FERTILIZER_BONUS = BUILDER
            .comment("Growth multiplier while fertilized (each harvest uses one of a fertilizer's nutrient points).")
            .defineInRange("fertilizerBonus", 1.5, 1.0, 100.0);

    public static final ModConfigSpec.DoubleValue CLOCHE_ENRICHED_BONUS = BUILDER
            .comment("Growth multiplier while fertilized with an enriching fertilizer (NPK Fertilizer).")
            .defineInRange("enrichedBonus", 2.0, 1.0, 100.0);

    static {
        BUILDER.comment("Glass Cloche: unpowered; needs water and a soil. Pushes its harvest down.").push("glassCloche");
    }

    public static final ModConfigSpec.DoubleValue GLASS_CLOCHE_SPEED = BUILDER
            .comment("Growth speed (recipe times are for speed 1).")
            .defineInRange("speed", 1.0, 0.01, 100.0);

    public static final ModConfigSpec.IntValue GLASS_CLOCHE_WATER_CAPACITY = BUILDER
            .comment("Water tank size, in mB.")
            .defineInRange("waterCapacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GLASS_CLOCHE_WATER_PER_HARVEST = BUILDER
            .comment("Water each harvest uses, in mB (taken when it starts growing).")
            .defineInRange("waterPerHarvest", 100, 0, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Grow Chamber: FE and water, with a grow lamp; takes Speed and Energy upgrades.").push("growChamber");
    }

    public static final ModConfigSpec.DoubleValue GROW_CHAMBER_SPEED = BUILDER
            .comment("Growth speed, before Speed upgrades (recipe times are for speed 1).")
            .defineInRange("speed", 3.0, 0.01, 100.0);

    public static final ModConfigSpec.IntValue GROW_CHAMBER_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 40_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue GROW_CHAMBER_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 400, 1, 1_000_000);

    public static final ModConfigSpec.IntValue GROW_CHAMBER_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while growing, before upgrades.")
            .defineInRange("energyPerTick", 24, 0, 1_000_000);

    public static final ModConfigSpec.IntValue GROW_CHAMBER_WATER_CAPACITY = BUILDER
            .comment("Water tank size, in mB.")
            .defineInRange("waterCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GROW_CHAMBER_WATER_PER_HARVEST = BUILDER
            .comment("Water each harvest uses, in mB (taken when it starts growing).")
            .defineInRange("waterPerHarvest", 100, 0, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Hydroponic Cell: FE and Nutrient Solution, no soil; optional Carbon Dioxide speeds it up. Also grows",
                "saplings, flowers, nether wart and Hops. Takes Speed and Energy upgrades.").push("hydroponicCell");
    }

    public static final ModConfigSpec.DoubleValue HYDROPONIC_CELL_SPEED = BUILDER
            .comment("Growth speed, before Speed upgrades and Carbon Dioxide (recipe times are for speed 1).")
            .defineInRange("speed", 6.0, 0.01, 100.0);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size.")
            .defineInRange("energyCapacity", 80_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 800, 1, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_ENERGY_PER_TICK = BUILDER
            .comment("FE/t while growing, before upgrades.")
            .defineInRange("energyPerTick", 48, 0, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_NUTRIENT_CAPACITY = BUILDER
            .comment("Nutrient Solution tank size, in mB.")
            .defineInRange("nutrientCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_NUTRIENT_PER_HARVEST = BUILDER
            .comment("Nutrient Solution each harvest uses, in mB (taken when it starts growing).")
            .defineInRange("nutrientPerHarvest", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_CO2_CAPACITY = BUILDER
            .comment("Carbon Dioxide tank size, in mB.")
            .defineInRange("co2Capacity", 4_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue HYDROPONIC_CELL_CO2_PER_TICK = BUILDER
            .comment("Carbon Dioxide it uses per tick while growing, in mB, for the bonus.")
            .defineInRange("co2PerTick", 1, 1, 1_000);

    public static final ModConfigSpec.DoubleValue HYDROPONIC_CELL_CO2_BONUS = BUILDER
            .comment("Growth multiplier while it has Carbon Dioxide.")
            .defineInRange("co2Bonus", 1.25, 1.0, 100.0);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Greenhouse Array: a Greenhouse Frame and Pressure Glass building (5x5 to 11x11, 4 to 8 tall) whose Planting",
                "Beds grow the arcforge:cloche recipes (and any vanilla-style crop) by themselves. Each bed grows at baseSpeed x the",
                "soil's growth x the temperature factor x the bonuses of the systems fed through its ports, while it has light.")
                .push("greenhouse");
    }

    public static final ModConfigSpec.DoubleValue GREENHOUSE_BASE_SPEED = BUILDER
            .comment("Each bed's growth speed on water alone, in ideal warmth and light (recipe times are for speed 1).")
            .defineInRange("baseSpeed", 1.0, 0.01, 100.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_WATER_CAPACITY = BUILDER
            .comment("Water tank size, in mB.")
            .defineInRange("waterCapacity", 16_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_WATER_PER_HARVEST = BUILDER
            .comment("Water each bed's harvest takes when it starts growing, in mB. Without it, nothing grows.")
            .defineInRange("waterPerHarvest", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_NUTRIENT_CAPACITY = BUILDER
            .comment("Nutrient Solution tank size, in mB.")
            .defineInRange("nutrientCapacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_NUTRIENT_PER_HARVEST = BUILDER
            .comment("Nutrient Solution a harvest takes for the nutrient bonus, in mB (used before fertilizer).")
            .defineInRange("nutrientPerHarvest", 25, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_FERTILIZER_BONUS = BUILDER
            .comment("Growth multiplier of a harvest fed with a fertilizer point (fertilizer or bone meal).")
            .defineInRange("fertilizerBonus", 1.5, 1.0, 100.0);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_NUTRIENT_BONUS = BUILDER
            .comment("Growth multiplier of a harvest fed with Nutrient Solution or an enriching fertilizer (NPK Fertilizer).")
            .defineInRange("nutrientBonus", 2.0, 1.0, 100.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_CO2_CAPACITY = BUILDER
            .comment("Carbon Dioxide tank size, in mB.")
            .defineInRange("co2Capacity", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_CO2_PER_HARVEST = BUILDER
            .comment("Carbon Dioxide a harvest takes for the CO2 bonus, in mB.")
            .defineInRange("co2PerHarvest", 20, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_CO2_BONUS = BUILDER
            .comment("Growth multiplier of a harvest fed with Carbon Dioxide.")
            .defineInRange("co2Bonus", 1.3, 1.0, 100.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_IDEAL_MIN = BUILDER
            .comment("Crops grow at full speed from this temperature, in °C...")
            .defineInRange("idealMin", 18, -50, 100);

    public static final ModConfigSpec.IntValue GREENHOUSE_IDEAL_MAX = BUILDER
            .comment("...up to this one.")
            .defineInRange("idealMax", 30, -50, 100);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_TEMPERATURE_FALLOFF = BUILDER
            .comment("Growth lost per °C outside the ideal range (0.05: growth stops 20°C outside it).")
            .defineInRange("temperatureFalloff", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_CELSIUS_PER_BIOME_TEMPERATURE = BUILDER
            .comment("The outside temperature is the biome's temperature times this, in °C (plains 0.8: 20°C, snowy 0: 0°C).")
            .defineInRange("celsiusPerBiomeTemperature", 25.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_NO_SKY_AMBIENT = BUILDER
            .comment("The outside temperature in dimensions without a sky (the Nether, the End), in °C: cold and dark.")
            .defineInRange("noSkyAmbient", 5, -50, 100);

    public static final ModConfigSpec.IntValue GREENHOUSE_SOLAR_GAIN = BUILDER
            .comment("How much warmer than outside the glass keeps it by day under the sky, in °C.")
            .defineInRange("solarGain", 6, 0, 100);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_HEAT_EXCHANGE = BUILDER
            .comment("How fast the air inside drifts toward the outside temperature, per tick (a fraction of the difference).")
            .defineInRange("heatExchange", 0.002, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_TARGET_TEMPERATURE = BUILDER
            .comment("With heat through a heat port, it heats up to this temperature, in °C.")
            .defineInRange("targetTemperature", 24, -50, 100);

    public static final ModConfigSpec.IntValue GREENHOUSE_HEAT_BASE = BUILDER
            .comment("HU/t it uses while heating, plus heatPerSurface for each block of its walls and roof.")
            .defineInRange("heatBase", 4, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_HEAT_PER_SURFACE = BUILDER
            .comment("HU/t per block of walls and roof while heating.")
            .defineInRange("heatPerSurface", 0.05, 0.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_HEATING_RATE = BUILDER
            .comment("°C per tick it warms by while heating (and at most up to targetTemperature).")
            .defineInRange("heatingRate", 0.05, 0.0, 100.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_HEAT_CAPACITY = BUILDER
            .comment("Heat buffer size, in HU.")
            .defineInRange("heatCapacity", 20_000, 100, 1_000_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_HEAT_MAX_TEMPERATURE = BUILDER
            .comment("Temperature of a full heat buffer, in °C (heat sources must be hotter than the buffer to feed it).")
            .defineInRange("heatMaxTemperature", 200, 21, 10_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_ENERGY_CAPACITY = BUILDER
            .comment("Internal FE buffer size, for the Grow Lamps.")
            .defineInRange("energyCapacity", 100_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_MAX_INPUT = BUILDER
            .comment("Most FE/t it accepts.")
            .defineInRange("maxInput", 2_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_LAMP_ENERGY = BUILDER
            .comment("FE/t each Grow Lamp draws while it's lit (at night, or without sky, while beds grow).")
            .defineInRange("lampEnergyPerTick", 16, 0, 1_000_000);

    public static final ModConfigSpec.IntValue GREENHOUSE_LAMP_RANGE = BUILDER
            .comment("How far a Grow Lamp lights beds, in blocks across (3: a 7x7 patch under it).")
            .defineInRange("lampRange", 3, 0, 16);

    public static final ModConfigSpec.IntValue GREENHOUSE_MIN_SKY_LIGHT = BUILDER
            .comment("Sky light a bed needs to grow by day without a lamp (glass lets all of it through).")
            .defineInRange("minSkyLight", 13, 0, 15);

    public static final ModConfigSpec.IntValue GREENHOUSE_CHECK_INTERVAL = BUILDER
            .comment("Ticks between full checks of the structure (placing or breaking its blocks rechecks at once).")
            .defineInRange("checkInterval", 40, 1, 1_200);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Moving, measuring and storing things, and keeping chunks loaded.").push("logistics");
    }

    static {
        BUILDER.comment("Conduit Facades: panels that cover a conduit's sides, dressed in the look of a block.").push("conduitFacades");
    }

    public static final ModConfigSpec.ConfigValue<List<? extends String>> FACADE_BLOCKLIST = BUILDER
            .comment("Blocks a Conduit Facade can't copy, by id (e.g. \"minecraft:bedrock\"), on top of the built-in rules: the block must be",
                    "a full, non-translucent cube without a block entity.")
            .defineListAllowEmpty("blocklist", List.of(), () -> "minecraft:stone", entry -> entry instanceof String);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Energy, Heat, Fluid and Gas Meters: pass flow from their left side to their right (any amount; a Heat Meter up to its cap), and",
                "report the rate. Their full scales default to the Arcforged conduit rates.").push("meters");
    }

    public static final ModConfigSpec.IntValue METER_ENERGY_CAP = BUILDER
            .comment("The FE/t an Energy Meter reads as full: a comparator's 15 and the full bar on its screen. It passes any flow.")
            .defineInRange("energyRateCap", net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.defaultEnergyPerTick(), 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue METER_HEAT_CAP = BUILDER
            .comment("Most HU a Heat Meter passes per tick, and the rate it reads as full (a comparator's 15, the full bar on its screen).")
            .defineInRange("heatRateCap", net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.defaultHeatPerTick(), 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue METER_FLUID_CAP = BUILDER
            .comment("The mB/t of liquid a Fluid Meter reads as full: a comparator's 15 and the full bar on its screen. It passes any flow.")
            .defineInRange("fluidRateCap", net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.fluidPerTick(), 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue METER_GAS_CAP = BUILDER
            .comment("The mB/t of gas a Gas Meter reads as full: a comparator's 15 and the full bar on its screen. It passes any flow.")
            .defineInRange("gasRateCap", net.zagdrath.arcforge.conduit.ConduitTier.ARCFORGED.gasPerTick(), 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue METER_SMOOTHING_TICKS = BUILDER
            .comment("The rate shown is the average over this many ticks.")
            .defineInRange("smoothingTicks", 20, 1, 1_200);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Chargepad: charges the FE items of players standing on it, from FE fed into its back.").push("chargepad");
    }

    public static final ModConfigSpec.IntValue CHARGEPAD_CAPACITY = BUILDER
            .comment("FE buffer size.")
            .defineInRange("energyCapacity", 500_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue CHARGEPAD_MAX_INPUT = BUILDER
            .comment("Most FE it takes in per tick.")
            .defineInRange("maxInput", 8_192, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue CHARGEPAD_RATE_PER_ITEM = BUILDER
            .comment("Most FE it gives one item per tick.")
            .defineInRange("chargeRatePerItem", 2_048, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue CHARGEPAD_MAX_TRANSFER = BUILDER
            .comment("Most FE it gives out per tick in all.")
            .defineInRange("maxTransferPerTick", 8_192, 1, Integer.MAX_VALUE);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Mercury Vapour Lamp: an industrial light (level 15) while it has FE; a redstone signal turns it off.")
                .push("mercuryVapourLamp");
    }

    public static final ModConfigSpec.IntValue MERCURY_LAMP_ENERGY_PER_TICK = BUILDER
            .comment("FE/t it draws while lit.")
            .defineInRange("energyPerTick", 4, 0, 1_000_000);

    public static final ModConfigSpec.IntValue MERCURY_LAMP_ENERGY_CAPACITY = BUILDER
            .comment("FE buffer size.")
            .defineInRange("energyCapacity", 2_000, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue MERCURY_LAMP_MAX_INPUT = BUILDER
            .comment("Most FE it takes in per tick.")
            .defineInRange("maxInput", 64, 1, Integer.MAX_VALUE);

    static {
        BUILDER.pop();
    }

    // --- Reservoirs (Fluid, Gas, Item), Liquid Experience, Quantum Tunnel, Chunk Loader ---

    static {
        BUILDER.comment("Fluid and Gas Reservoirs: tank blocks; touching ones of the same kind merge into one tank of any shape (a Fluid",
                "Reservoir fills from the bottom up, a Gas Reservoir's gas fills it evenly).").push("reservoir");
    }

    public static final ModConfigSpec.IntValue RESERVOIR_MAX_BLOCKS = BUILDER
            .comment("Most Reservoir blocks that join into one tank. Blocks past this form a tank of their own.")
            .defineInRange("maxBlocks", 4_096, 1, 65_536);
    public static final ModConfigSpec.IntValue FLUID_RESERVOIR_CAPACITY = BUILDER
            .comment("mB of liquid a Fluid Reservoir block holds.")
            .defineInRange("fluidCapacity", 32_000, 1_000, 1_000_000);
    public static final ModConfigSpec.IntValue GAS_RESERVOIR_CAPACITY = BUILDER
            .comment("mB of gas a Gas Reservoir block holds.")
            .defineInRange("gasCapacity", 64_000, 1_000, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Item Reservoir: bulk item storage. Blocks that together make a solid box form one store.").push("itemReservoir");
    }

    public static final ModConfigSpec.IntValue ITEM_RESERVOIR_SLOTS = BUILDER
            .comment("Slots each Item Reservoir block adds to its store. Lowering it doesn't shrink blocks already placed.")
            .defineInRange("slotsPerBlock", 20, 1, 54);
    public static final ModConfigSpec.IntValue ITEM_RESERVOIR_MAX_WIDTH = BUILDER
            .comment("Widest and tallest a store's cross-section can be, in blocks.")
            .defineInRange("maxWidth", 3, 1, 5);
    public static final ModConfigSpec.IntValue ITEM_RESERVOIR_LENGTH_RATIO = BUILDER
            .comment("Longest a store can be, as a multiple of its cross-section's wider side.")
            .defineInRange("lengthRatio", 3, 1, 5);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Liquid Experience (20 mB per experience point), the XP Drain, the XP Shower and the Vacuum Collector's",
                "experience tank.").push("experience");
    }

    public static final ModConfigSpec.IntValue XP_DRAIN_ORB_POINTS_PER_TICK = BUILDER
            .comment("Most experience points of orbs an XP Drain takes in per tick.")
            .defineInRange("drainOrbPointsPerTick", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue XP_DRAIN_LEVEL_INTERVAL = BUILDER
            .comment("Ticks between levels an XP Drain takes from a player sneaking on it.")
            .defineInRange("drainLevelInterval", 5, 1, 200);

    public static final ModConfigSpec.IntValue XP_SHOWER_LEVEL_INTERVAL = BUILDER
            .comment("Ticks between levels an XP Shower gives a player sneaking under it.")
            .defineInRange("showerLevelInterval", 5, 1, 200);

    public static final ModConfigSpec.IntValue XP_SHOWER_REACH = BUILDER
            .comment("How many blocks below the XP Shower a player may stand.")
            .defineInRange("showerReach", 3, 1, 8);

    public static final ModConfigSpec.IntValue XP_SHOWER_TANK = BUILDER
            .comment("The XP Shower's tank (mB).")
            .defineInRange("showerTank", 8_000, 100, 1_000_000);

    public static final ModConfigSpec.IntValue XP_SHOWER_PULL_RATE = BUILDER
            .comment("Most Liquid Experience (mB) an XP Shower draws per tick from the container above it.")
            .defineInRange("showerPullRate", 1_000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue VACUUM_XP_TANK = BUILDER
            .comment("The Vacuum Collector's Liquid Experience tank (mB). It collects experience orbs in its range into it.")
            .defineInRange("vacuumXpTank", 16_000, 0, 1_000_000);

    public static final ModConfigSpec.IntValue VACUUM_XP_OUTPUT_RATE = BUILDER
            .comment("Most Liquid Experience (mB) per tick that conduits can drain from a Vacuum Collector.")
            .defineInRange("vacuumXpOutputRate", 1_000, 1, 1_000_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Quantum Tunnel: every tunnel on a frequency shares one buffer of FE, heat, fluid, gas and items, across",
                "dimensions.").push("quantumTunnel");
    }

    public static final ModConfigSpec.IntValue QUANTUM_ENERGY_BUFFER = BUILDER
            .comment("FE a frequency holds.")
            .defineInRange("energyBuffer", 4_000_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue QUANTUM_ENERGY_OUTPUT = BUILDER
            .comment("Most FE each output face pushes per tick. Defaults to a Superconducting Energy Conduit's rate.")
            .defineInRange("energyOutputPerFace", 4_194_304, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue QUANTUM_HEAT_BUFFER = BUILDER
            .comment("HU a frequency holds.")
            .defineInRange("heatBuffer", 400_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue QUANTUM_FLUID_BUFFER = BUILDER
            .comment("Liquid (mB) a frequency holds.")
            .defineInRange("fluidBuffer", 64_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue QUANTUM_GAS_BUFFER = BUILDER
            .comment("Gas (mB) a frequency holds.")
            .defineInRange("gasBuffer", 64_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue QUANTUM_ITEM_SLOTS = BUILDER
            .comment("Item slots a frequency holds.")
            .defineInRange("itemSlots", 9, 1, 54);

    public static final ModConfigSpec.IntValue QUANTUM_FREQUENCIES_PER_PLAYER = BUILDER
            .comment("Most frequencies one player may create.")
            .defineInRange("frequenciesPerPlayer", 32, 1, 1_024);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Redstone Link: sends or receives a redstone signal on a named channel. A receiver hears the senders on its",
                "channel that are loaded and in range; nothing force-loads chunks.").push("redstoneLink");
    }

    public static final ModConfigSpec.IntValue REDSTONE_LINK_RANGE = BUILDER
            .comment("How far (blocks) a receiver hears a sender on its channel. 0: anywhere in the same dimension.")
            .defineInRange("range", 256, 0, 30_000_000);

    public static final ModConfigSpec.BooleanValue REDSTONE_LINK_CROSS_DIMENSION = BUILDER
            .comment("Whether a receiver hears senders in other dimensions (at any distance).")
            .define("crossDimension", false);

    public static final ModConfigSpec.IntValue REDSTONE_LINK_CHANNELS_PER_PLAYER = BUILDER
            .comment("Most channels one player may create.")
            .defineInRange("channelsPerPlayer", 64, 1, 1_024);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Chunk Loader: keeps chunks round it loaded with NeoForge chunk tickets, for the player who placed it.")
                .push("chunkLoader");
    }

    public static final ModConfigSpec.IntValue CHUNK_LOADER_PLAYER_LIMIT = BUILDER
            .comment("Most chunks one player's Chunk Loaders may keep loaded in all.")
            .defineInRange("chunksPerPlayer", 128, 0, 1_024);

    public static final ModConfigSpec.BooleanValue CHUNK_LOADER_REQUIRE_ONLINE = BUILDER
            .comment("Stop loading while the owner is offline (the loaders start again when they log in).")
            .define("requireOwnerOnline", false);

    public static final ModConfigSpec.IntValue CHUNK_LOADER_ENERGY_PER_CHUNK = BUILDER
            .comment("FE per tick per loaded chunk. 0 (the default) needs no FE.")
            .defineInRange("energyPerChunk", 0, 0, 100_000);

    public static final ModConfigSpec.IntValue CHUNK_LOADER_ENERGY_CAPACITY = BUILDER
            .comment("FE buffer size (only used when energyPerChunk is above 0).")
            .defineInRange("energyCapacity", 100_000, 1_000, Integer.MAX_VALUE);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Wired Machine Link: a Link Conduit from one machine (or multiblock) to a Wired Machine Link block, whose faces",
                "then work as that machine's ports.").push("machineLink");
    }

    public static final ModConfigSpec.IntValue LINK_CONDUIT_MAX_LENGTH = BUILDER
            .comment("Most blocks of Link Conduit between a machine and its Wired Machine Link.")
            .defineInRange("maxCableLength", 64, 1, 512);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("What generates in the world.").push("world");
    }

    static {
        BUILDER.comment("Ore generation, per ore. Read when a world loads; changes apply to chunks generated after a restart.",
                "Turning an ore off only stops it generating: its items and recipes stay (other mods' ores tagged",
                "the same still work). Arcite can't be turned off.").push("ores");
    }

    // One ore's generation settings (enabled is null for arcite, which is always on).
    public record OreSettings(ModConfigSpec.@Nullable BooleanValue enabled, ModConfigSpec.IntValue veinsPerChunk,
            ModConfigSpec.IntValue veinSize, ModConfigSpec.IntValue minY, ModConfigSpec.IntValue maxY,
            ModConfigSpec.DoubleValue airExposureDiscard) {
        public boolean isEnabled() {
            return enabled == null || enabled.getAsBoolean();
        }
    }

    public static final Map<String, OreSettings> ORES = new LinkedHashMap<>();

    private static void ore(String key, String description, boolean toggle, int veins, int size, int minY, int maxY, double discard) {
        BUILDER.comment(description).push(key);
        ModConfigSpec.BooleanValue enabled = toggle ? BUILDER.comment("Whether it generates.").define("enabled", true) : null;
        ORES.put(key, new OreSettings(enabled,
                BUILDER.comment("Veins per chunk.").defineInRange("veinsPerChunk", veins, 0, 256),
                BUILDER.comment("Blocks per vein, at most.").defineInRange("veinSize", size, 1, 64),
                BUILDER.comment("Lowest Y it generates at.").defineInRange("minY", minY, -2_032, 2_031),
                BUILDER.comment("Highest Y it generates at.").defineInRange("maxY", maxY, -2_032, 2_031),
                BUILDER.comment("Chance an ore block touching air is left out (0 to 1).").defineInRange("airExposureDiscard", discard, 0.0, 1.0)));
        BUILDER.pop();
    }

    static {
        ore("silver", "Silver: common, mid-depth.", true, 8, 9, -32, 64, 0.0);
        ore("nickel", "Nickel: deep, near iron's lower band.", true, 6, 8, -64, 16, 0.0);
        ore("fluorite", "Fluorite: fairly common, mid-depth.", true, 8, 8, -16, 48, 0.0);
        ore("bismuth", "Bismuth: fairly common, mid-depth.", true, 8, 8, 0, 56, 0.0);
        ore("tungsten", "Tungsten (wolframite ore): uncommon and deep.", true, 6, 6, -64, -16, 0.0);
        ore("arcite", "Arcite: rare, the deepest; needs a diamond pickaxe.", false, 4, 5, -64, -40, 0.2);
        ore("sulfur", "Nether Sulfur Ore: common through the Nether's netherrack; drops Sulfur Dust.", true, 12, 10, 10, 117, 0.0);
        ore("halite", "Halite: large flat beds of Rock Salt (veinsPerChunk: beds tried in 1 chunk in 4; veinSize: each small vein of a bed).",
                true, 1, 12, -32, 40, 0.0);
        ore("spodumene", "Spodumene: uncommon, everywhere in stone and deepslate.", true, 3, 7, -48, 48, 0.0);
        ore("spodumenePegmatite", "Spodumene pegmatites: extra, bigger veins under mountains and badlands (only while ores.spodumene is on too).",
                true, 6, 10, 0, 160, 0.0);
        ore("uraninite", "Uraninite (pitchblende, the uranium ore): rare, in small veins, mostly below Y 0; needs an iron pickaxe.",
                true, 2, 4, -64, 24, 0.0);
        ore("galena", "Galena (lead and a little silver): common at mid depths.", true, 8, 9, -16, 64, 0.0);
        ore("heavyMineralSand", "Heavy Mineral Sand (monazite and zircon): patches in the sand and gravel of beaches, rivers and deserts,"
                + " near the surface; shovel-mined.", true, 5, 14, 40, 90, 0.0);
        ore("iolite", "Iolite: the End's ore, in End Stone on the main island; needs an iron pickaxe, drops Iolite Crystals.", true, 3, 6, 0, 80, 0.0);
        ore("ioliteOuter", "Iolite on the outer End islands: more of it than on the main island (only while ores.iolite is on too).",
                true, 8, 7, 0, 80, 0.0);
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Natural stone generation, per stone, like vanilla's granite and diorite: whether, how many, how big",
                "and how deep. Blobs (veinSize: blocks per blob), layers (veinSize: each small vein of the layer) and",
                "Kimberlite's pipes (veinSize: the pipe's width at the top). Read when a world loads.").push("stones");
        ore("limestone", "Limestone: big blobs, common at mid heights (veinsPerChunk: blobs tried in 1 chunk in 2).", true, 1, 64, 0, 112, 0.0);
        ore("dolomite", "Dolomite: blobs from below sea level up to the hills (veinsPerChunk: blobs tried in 1 chunk in 4).",
                true, 1, 56, -16, 80, 0.0);
        ore("slate", "Slate: wide tilted layers (veinsPerChunk: layers tried in 1 chunk in 8).", true, 1, 16, -24, 72, 0.0);
        ore("serpentine", "Serpentine: deep blobs, in the deepslate and just above it (veinsPerChunk: blobs tried in 1 chunk in 4).",
                true, 1, 48, -64, 16, 0.0);
        ore("sylvinite", "Sylvinite: deep layers of potash salt (veinsPerChunk: layers tried in 1 chunk in 10).", true, 1, 14, -48, 0, 0.0);
        ore("kimberlite", "Kimberlite: rare vertical pipes rising from the bottom of the world (veinsPerChunk: pipes tried in 1 chunk in 48;"
                + " minY/maxY: where a pipe's root is).", true, 1, 24, -60, -44, 0.0);
        ore("pumice", "Pumice: blobs high in mountains (veinsPerChunk: blobs tried in 1 chunk in 3).", true, 1, 48, 60, 200, 0.0);
        ore("scoria", "Scoria: blobs through the Nether's netherrack and basalt (veinsPerChunk: blobs per chunk).", true, 2, 48, 10, 117, 0.0);
        ore("travertine", "Travertine: layers near the surface in hot, dry biomes (veinsPerChunk: layers tried in 1 chunk in 6).",
                true, 1, 14, 50, 100, 0.0);
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Halite beds: how the ore's flat beds are laid (see ores.halite for whether, how often and how deep).")
                .push("haliteBeds");
    }

    public static final ModConfigSpec.IntValue HALITE_BED_RADIUS = BUILDER
            .comment("Largest radius of a bed, in blocks (each bed is an oval between 60% and 100% of it each way).")
            .defineInRange("radius", 11, 3, 14);

    public static final ModConfigSpec.IntValue HALITE_BED_LAYERS = BUILDER
            .comment("How many vein layers a bed is laid in (each about 2 blocks thick).")
            .defineInRange("layers", 1, 1, 8);

    public static final ModConfigSpec.IntValue HALITE_THICK_BED_LAYERS = BUILDER
            .comment("Layers under thickBiomeTags (deserts and oceans, where the old seas dried).")
            .defineInRange("thickLayers", 3, 1, 8);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> HALITE_THICK_BIOME_TAGS = BUILDER
            .comment("Biome tags (at the bed's centre) whose beds use thickLayers.")
            .defineListAllowEmpty("thickBiomeTags", List.of("c:is_desert", "minecraft:is_ocean", "minecraft:is_deep_ocean"), () -> "c:is_desert",
                    value -> value instanceof String);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Oil deposits: the world is split into regions (regionSize chunks across), and each may hold one deposit deep",
                "underground, round and some chunks across, with a random amount of Crude Oil. Deserts, oceans, badlands and plains",
                "(the arcforge:oil_rich biome tag) have more of them, and bigger ones. Found with the Seismic Survey Tool, drilled",
                "with an Oil Derrick, pumped with a Pumpjack. A drained deposit keeps giving a trickle.").push("oilDeposits");
    }

    public static final ModConfigSpec.ConfigValue<List<? extends String>> OIL_DIMENSIONS = BUILDER
            .comment("Dimensions that have oil deposits.")
            .defineListAllowEmpty("dimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld", value -> value instanceof String);

    public static final ModConfigSpec.IntValue OIL_REGION_SIZE = BUILDER
            .comment("Size of a region, in chunks across. Each region holds at most one deposit.")
            .defineInRange("regionSize", 8, 4, 64);

    public static final ModConfigSpec.DoubleValue OIL_CHANCE = BUILDER
            .comment("Chance that a region has a deposit.")
            .defineInRange("chance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OIL_RICH_CHANCE = BUILDER
            .comment("The same in regions whose middle is in an arcforge:oil_rich biome.")
            .defineInRange("richChance", 0.65, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OIL_AMOUNT_MULTIPLIER = BUILDER
            .comment("Multiplies every deposit's Crude Oil (Oil Seep 1,000-3,000 buckets, Oil Pocket 4,000-10,000, Oil Field",
                    "12,000-30,000, Giant Oil Field 40,000-100,000).")
            .defineInRange("amountMultiplier", 1.0, 0.01, 1_000.0);

    public static final ModConfigSpec.DoubleValue OIL_SCALE = BUILDER
            .comment("Multiplies every deposit's Crude Oil again (on top of amountMultiplier), without making its cavern any bigger:",
                    "each source block of a cavern stands for this many buckets of the deposit (bucketing one out takes as much",
                    "off it). 4.0 since the fuel balance pass (it was 1.0). Saved worlds keep each deposit's share left when this",
                    "changes: what was taken is scaled by new / old on load (see OilDeposits).")
            .defineInRange("oilScale", 4.0, 0.01, 1_000.0);

    public static final ModConfigSpec.IntValue OIL_MIN_Y = BUILDER
            .comment("Lowest a deposit lies (the depth an Oil Derrick drills to).")
            .defineInRange("minY", -48, -2_032, 2_032);

    public static final ModConfigSpec.IntValue OIL_MAX_Y = BUILDER
            .comment("Highest a deposit lies.")
            .defineInRange("maxY", 8, -2_032, 2_032);

    public static final ModConfigSpec.IntValue SURVEY_COOLDOWN = BUILDER
            .comment("Ticks before the Seismic Survey Tool can be used again.")
            .defineInRange("surveyCooldown", 40, 0, 1_200);

    public static final ModConfigSpec.BooleanValue OIL_CAVERNS = BUILDER
            .comment("Whether deposits are real caverns of oil underground in newly generated chunks: a sealed, flattened cavern",
                    "(about twice as wide as it is tall) inside a 2-block shell of stone or deepslate, holding roughly a Crude Oil",
                    "source block per bucket the deposit holds, its level falling as it's drained. Off, deposits stay invisible, as",
                    "in chunks generated before caverns existed.")
            .define("caverns", true);

    public static final ModConfigSpec.DoubleValue OIL_SOUR_CHANCE = BUILDER
            .comment("Chance that a deposit is sour (high in sulfur): it gives Sour Crude Oil.")
            .defineInRange("sourChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OIL_SOUR_RICH_CHANCE = BUILDER
            .comment("The same in regions whose middle is in an arcforge:sour_rich biome (badlands and deserts).")
            .defineInRange("sourRichChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OIL_GAS_CAP_CHANCE = BUILDER
            .comment("Chance that a deposit has a gas cap: Natural Gas in an empty dome over the oil (the top fifth of its",
                    "cavern), tapped by drilling into it and fitting a Gas Wellhead.")
            .defineInRange("gasCapChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OIL_HELIUM_RICH_CHANCE = BUILDER
            .comment("Chance that a gas cap is helium-rich: its wellheads give Helium-Rich Natural Gas, which the Cryogenic",
                    "Distillation Column splits into Natural Gas and Helium. Shown by the Seismic Survey Tool and on Survey Records.")
            .defineInRange("heliumRichChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue OIL_GAS_PER_BLOCK = BUILDER
            .comment("Natural Gas a gas cap holds per block of its dome, in mB (times amountMultiplier). 125,000 since the gas turbine",
                    "balance pass (it was 5,000, and 2,000 before that), so a cap runs a big Gas Turbine Array for an hour or more; saved",
                    "worlds keep each gas cap's share left when this changes (see OilDeposits).")
            .defineInRange("gasPerBlock", 125_000, 1, 1_000_000);

    public static final ModConfigSpec.DoubleValue OIL_SEEP_CHANCE = BUILDER
            .comment("Chance that an Oil Seep or Oil Pocket under a desert or badlands shows itself at the surface with a small",
                    "tar pit of Crude Oil.")
            .defineInRange("surfaceSeepChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue OIL_CAVERN_CHECK_INTERVAL = BUILDER
            .comment("Ticks between checks of each loaded cavern chunk for oil taken out of it by other means (buckets, other mods'",
                    "pumps), which the deposit loses at 1,000 mB a source block.")
            .defineInRange("cavernCheckInterval", 100, 20, 12_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.comment("Tools, jetpacks and armor.").push("equipment");
    }

    // --- Tools: the Jetpack, Arc Drill and Arc Saw ---

    static {
        BUILDER.comment("Jetpacks, Arc Drills and Arc Saws. Per-tier values are listed Tempered, Hardened, Arcforged.").push("tools");
    }

    public static final ModConfigSpec.BooleanValue ENABLE_JETPACKS = BUILDER
            .comment("Whether jetpacks fly. Off, they can still be worn and filled.")
            .define("enableJetpacks", true);

    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> JETPACK_TANK = BUILDER
            .comment("Jetpack tank size in mB, per tier.")
            .defineList("jetpackTank", List.of(16_000, 64_000, 256_000), () -> 16_000, value -> value instanceof Integer i && i > 0);

    public static final ModConfigSpec.ConfigValue<List<? extends Double>> JETPACK_MAX_RISE = BUILDER
            .comment("Fastest a jetpack climbs, in blocks per tick, per tier.")
            .defineList("jetpackMaxRise", List.of(0.5, 0.65, 0.8), () -> 0.5, value -> value instanceof Double d && d > 0);

    public static final ModConfigSpec.ConfigValue<List<? extends Double>> JETPACK_AIR_SPEED = BUILDER
            .comment("Horizontal push while thrusting, in blocks per tick per tick, per tier.")
            .defineList("jetpackAirSpeed", List.of(0.03, 0.035, 0.04), () -> 0.03, value -> value instanceof Double d && d >= 0);

    public static final ModConfigSpec.DoubleValue JETPACK_HOVER_FUEL_MULTIPLIER = BUILDER
            .comment("Fuel used per tick in Hover mode, as a multiple of the fuel's normal rate.")
            .defineInRange("hoverFuelMultiplier", 1.5, 0.0, 100.0);

    public static final ModConfigSpec.ConfigValue<List<? extends Double>> JETPACK_DISTANCE_SPEED = BUILDER
            .comment("Maximum horizontal speed in Distance mode, in blocks per tick, per tier.")
            .defineList("jetpackDistanceSpeed", List.of(0.8, 1.1, 1.4), () -> 0.8, value -> value instanceof Double d && d > 0);

    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ARC_TOOL_CAPACITY = BUILDER
            .comment("Arc Drill and Arc Saw FE capacity, per tier.")
            .defineList("arcToolCapacity", List.of(100_000, 400_000, 1_600_000), () -> 100_000, value -> value instanceof Integer i && i > 0);

    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ARC_TOOL_RECEIVE = BUILDER
            .comment("Arc Drill and Arc Saw charge rate in FE/t, per tier.")
            .defineList("arcToolReceive", List.of(2_000, 8_000, 32_000), () -> 2_000, value -> value instanceof Integer i && i > 0);

    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ARC_TOOL_SPEED = BUILDER
            .comment("Arc Drill and Arc Saw mining speed, per tier (a diamond pickaxe is 8, netherite 9).")
            .defineList("arcToolSpeed", List.of(8.0, 10.0, 14.0), () -> 8.0, value -> value instanceof Double d && d > 0);

    public static final ModConfigSpec.IntValue ARC_TOOL_BASE_FE = BUILDER
            .comment("FE per block before hardness and modules: cost = base x (1 + hardnessFactor x hardness) x (1 + module factors).")
            .defineInRange("baseFePerBlock", 50, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue ARC_TOOL_HARDNESS_FACTOR = BUILDER
            .comment("How much each point of block hardness adds to the FE per block.")
            .defineInRange("hardnessFactor", 0.25, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MODULE_AREA_FE = BUILDER
            .comment("Extra FE per block with the Area module on, as a fraction of the base.")
            .defineInRange("areaModuleFe", 0.25, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MODULE_SILK_FE = BUILDER
            .comment("Extra FE per block with the Silk Touch module on.")
            .defineInRange("silkTouchModuleFe", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MODULE_FORTUNE_FE = BUILDER
            .comment("Extra FE per block per Fortune level with a Fortune module on.")
            .defineInRange("fortuneModuleFe", 0.5, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MODULE_VEIN_FE = BUILDER
            .comment("Extra FE per block with the Vein Mining module on.")
            .defineInRange("veinModuleFe", 0.25, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue MODULE_SPEED_FE = BUILDER
            .comment("Extra FE per block with the Speed module on.")
            .defineInRange("speedModuleFe", 0.5, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue SPEED_MODULE_MULTIPLIER = BUILDER
            .comment("Mining speed multiplier with the Speed module on.")
            .defineInRange("speedModuleMultiplier", 1.5, 1.0, 100.0);

    public static final ModConfigSpec.IntValue VEIN_LIMIT = BUILDER
            .comment("Most blocks the Vein Mining module breaks at once on an Arc Drill, the first included.")
            .defineInRange("veinLimit", 64, 1, 4_096);

    public static final ModConfigSpec.IntValue FELLING_LIMIT = BUILDER
            .comment("Most logs an Arc Saw fells at once.")
            .defineInRange("fellingLimit", 32, 1, 4_096);

    public static final ModConfigSpec.IntValue FELLING_VEIN_LIMIT = BUILDER
            .comment("Most logs an Arc Saw fells at once with the Vein Mining module on.")
            .defineInRange("fellingVeinLimit", 256, 1, 4_096);

    public static final ModConfigSpec.DoubleValue FELLING_FE_MULTIPLIER = BUILDER
            .comment("Multiplier on the FE for each log felled after the first.")
            .defineInRange("fellingFeMultiplier", 1.0, 0.0, 100.0);

    static {
        BUILDER.pop();
    }

    // --- Arcforged tools and armour ---

    static {
        BUILDER.comment("Arcforged tools and armour: each piece holds FE and, while it has charge, pays its wear in FE instead of",
                "durability. With no charge it wears and repairs like any other gear.").push("arcforgedGear");
    }

    public static final ModConfigSpec.BooleanValue ARCFORGED_FE_BUFFER = BUILDER
            .comment("Whether Arcforged gear holds FE at all. Off, it can't be charged and wears like any other gear.")
            .define("feBuffer", true);

    public static final ModConfigSpec.IntValue ARCFORGED_CAPACITY = BUILDER
            .comment("FE each piece holds.")
            .defineInRange("energyCapacity", 512_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ARCFORGED_RECEIVE = BUILDER
            .comment("Most FE a piece takes a tick while charging (Energy Cell slots, the Chargepad, Batteries).")
            .defineInRange("chargeRate", 16_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue ARCFORGED_FE_PER_DURABILITY = BUILDER
            .comment("FE paid instead of each point of durability while the piece has charge.")
            .defineInRange("fePerDurability", 100, 1, 1_000_000);

    public static final ModConfigSpec.IntValue ARCFORGED_REPAIR_PER_SECOND = BUILDER
            .comment("Durability a damaged piece restores each second from its charge, at fePerDurability each (0: never).")
            // Was "repairPerSecond" (default 1) in 2.9.0; renamed so saved configs pick up the new default.
            .defineInRange("selfRepairPerSecond", 10, 0, 10_000);

    static {
        BUILDER.pop();
    }

    // --- The Foundry Suit ---

    static {
        BUILDER.comment("Foundry Suit: fire-resistant armour. Fire and hot-block damage is #arcforge:foundry_resists.").push("foundrySuit");
    }

    public static final ModConfigSpec.DoubleValue FOUNDRY_FIRE_REDUCTION = BUILDER
            .comment("Share of fire and hot-block damage each piece cuts (the full set stops it all).")
            .defineInRange("fireReductionPerPiece", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FOUNDRY_LAVA_SHIELD_TICKS = BUILDER
            .comment("Ticks in lava the full set protects from lava damage.")
            .defineInRange("lavaShieldTicks", 160, 0, 72_000);

    public static final ModConfigSpec.IntValue FOUNDRY_LAVA_COOLDOWN_TICKS = BUILDER
            .comment("Ticks out of lava before the shield refills.")
            .defineInRange("lavaCooldownTicks", 1_200, 1, 72_000);

    static {
        BUILDER.pop();
    }

    static {
        BUILDER.pop();
    }

    // --- Machine security ---

    static {
        BUILDER.comment("Who may use, configure and break machines. Every machine, multiblock and storage block records the player",
                "who placed it; its owner's Security Terminal profile (or the block's own override) decides who else may use it.",
                "Conduits, hoppers and other automation always work.").push("security");
    }

    public static final ModConfigSpec.BooleanValue SECURITY_ENABLED = BUILDER
            .comment("Whether security is enforced. Off, anyone may use anything (owners are still recorded).")
            .define("enabled", true);

    public static final ModConfigSpec.BooleanValue SECURITY_OPS_BYPASS = BUILDER
            .comment("Whether operators (permission level 2) may use and edit everything.")
            .define("opsBypass", true);

    public static final ModConfigSpec.EnumValue<net.zagdrath.arcforge.security.SecurityMode> SECURITY_DEFAULT_MODE = BUILDER
            .comment("The mode of a player who never set one at a Security Terminal.")
            .defineEnum("defaultMode", net.zagdrath.arcforge.security.SecurityMode.PUBLIC);

    static {
        BUILDER.pop();
    }

    // --- Nuclear ---

    static {
        BUILDER.comment("The nuclear tier: radiation, uranium chemistry and enrichment. Civil power only: enrichment stops at 20%.")
                .push("nuclear");
        BUILDER.comment("Radiation. Radioactive items, blocks and fluids (the arcforge:radioactivity data maps) give a dose rate in mSv/h at",
                "one block; at a player the rates of everything within radius add up, each falling off with the square of the",
                "distance and cut by every block in between (the arcforge:radiation_shielding data map). The dose builds up on the",
                "player while they're exposed and slowly recovers.").push("radiation");
    }

    public static final ModConfigSpec.BooleanValue RADIATION_ENABLED = BUILDER
            .comment("Whether radiation is felt at all (off: no dose builds up; the Geiger Counter still reads).")
            .define("radiationEnabled", true);

    public static final ModConfigSpec.BooleanValue RADIATION_PARTICLES = BUILDER
            .comment("Green warning particles around radioactive blocks, machines, conduits, dropped items and carried sources.")
            .define("radiationParticles", true);

    public static final ModConfigSpec.IntValue RADIATION_RADIUS = BUILDER
            .comment("How far away a source is felt, in blocks.")
            .defineInRange("sourceRadius", 16, 4, 32);

    public static final ModConfigSpec.IntValue RADIATION_CHECK_INTERVAL = BUILDER
            .comment("Ticks between dose rate checks at each player.")
            .defineInRange("doseCheckInterval", 5, 1, 40);

    public static final ModConfigSpec.IntValue RADIATION_CACHE_TICKS = BUILDER
            .comment("Ticks a chunk's sources are kept before they are looked for again.")
            .defineInRange("chunkCacheTicks", 40, 5, 1_200);

    public static final ModConfigSpec.IntValue RADIATION_MAX_SOURCES = BUILDER
            .comment("At most this many sources are traced through the blocks between (the strongest); the rest are left out.")
            .defineInRange("maxSources", 64, 8, 1_024);

    public static final ModConfigSpec.DoubleValue RADIATION_DEFAULT_SHIELDING = BUILDER
            .comment("What a solid block without a radiation_shielding entry lets through (0 to 1).")
            .defineInRange("defaultShielding", 0.8, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RADIATION_INVENTORY_DISTANCE = BUILDER
            .comment("How far from the body carried items count as being, in blocks.")
            .defineInRange("inventoryDistance", 0.5, 0.1, 2.0);

    public static final ModConfigSpec.IntValue RADIATION_TICKS_PER_HOUR = BUILDER
            .comment("Ticks to the hour of a dose rate (mSv/h): 1000 is an in-game hour, 72000 a real one.")
            .defineInRange("ticksPerHour", 1_000, 20, 72_000);

    public static final ModConfigSpec.DoubleValue RADIATION_RECOVERY = BUILDER
            .comment("mSv the accumulated dose falls by each hour (as ticksPerHour) while no longer exposed to radiation.")
            .defineInRange("recoveryPerHour", 10.0, 0.0, 10_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_POISONING_1 = BUILDER
            .comment("Accumulated dose (mSv) from which they have Radiation Poisoning I: half a heart every 30 seconds.")
            .defineInRange("poisoningDose1", 50.0, 1.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_POISONING_2 = BUILDER
            .comment("Accumulated dose (mSv) from which they have Radiation Poisoning II: half a heart every 10 seconds, and Hunger.")
            .defineInRange("poisoningDose2", 500.0, 1.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_POISONING_3 = BUILDER
            .comment("Accumulated dose (mSv) from which they have Radiation Poisoning III: half a heart every 4 seconds, Hunger and",
                    "Weakness.")
            .defineInRange("poisoningDose3", 2_000.0, 1.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_POISONING_4 = BUILDER
            .comment("Accumulated dose (mSv) from which they have Radiation Poisoning IV: a heart every 2 seconds, Hunger, Weakness and",
                    "Nausea, until it falls or they die.")
            .defineInRange("poisoningDose4", 4_000.0, 1.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_ACUTE_RATE = BUILDER
            .comment("A dose rate (mSv/h) from which the poisoning is a level worse while they're in it (at least I): acute",
                    "exposure hurts at once, whatever the dose so far.")
            .defineInRange("acuteRate", 100.0, 0.1, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RADIATION_POISONING_DAMAGE = BUILDER
            .comment("Damage (half hearts) each time Radiation Poisoning hurts (twice this at IV); through armour.")
            .defineInRange("poisoningDamage", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.BooleanValue RADIATION_PLAYER_EFFECTS = BUILDER
            .comment("Whether Radiation Poisoning gives players its effects and damage (off: the dose only shows on the Dosimeter).")
            .define("playerEffects", true);

    public static final ModConfigSpec.BooleanValue RADIATION_AFFECTS_MOBS = BUILDER
            .comment("Whether mobs build up a dose and get the same effects (checked less often than players).")
            .define("affectMobs", false);

    public static final ModConfigSpec.DoubleValue HAZMAT_TRANSMISSION = BUILDER
            .comment("What a full Hazmat Suit lets through of the radiation from outside it (0 to 1); fewer pieces protect in",
                    "part (helmet 15%, chestplate 40%, leggings 30%, boots 15% of the protection).")
            .defineInRange("hazmatTransmission", 0.05, 0.0, 1.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Gas Centrifuge Cascade: a hall of Gas Centrifuges on a raised floor (3x3 to 7x7) that enriches Uranium",
                "Hexafluoride. Its capacity in separative work (SWU) is its centrifuges times swuPerCentrifuge; the work each mB of",
                "product takes follows the real separative-work formula, so higher enrichment and lower tails cost more.")
                .push("gasCentrifugeCascade");
    }

    public static final ModConfigSpec.DoubleValue CASCADE_SWU_PER_CENTRIFUGE = BUILDER
            .comment("Separative work each centrifuge does, in SWU per tick (a mB of UF6 is a unit).")
            .defineInRange("swuPerCentrifuge", 0.02, 0.0001, 100.0);

    public static final ModConfigSpec.IntValue CASCADE_ENERGY_PER_CENTRIFUGE = BUILDER
            .comment("FE/t each centrifuge uses while it runs.")
            .defineInRange("energyPerCentrifuge", 40, 0, 100_000);

    public static final ModConfigSpec.IntValue CASCADE_ENERGY_CAPACITY = BUILDER
            .comment("The cascade's FE buffer.")
            .defineInRange("energyCapacity", 200_000, 1_000, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue CASCADE_FEED_CAPACITY = BUILDER
            .comment("mB of feed UF6 it holds.")
            .defineInRange("feedTankCapacity", 16_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue CASCADE_PRODUCT_CAPACITY = BUILDER
            .comment("mB of enriched UF6 it holds.")
            .defineInRange("productTankCapacity", 8_000, 1_000, 1_000_000);

    public static final ModConfigSpec.IntValue CASCADE_TAILS_CAPACITY = BUILDER
            .comment("mB of depleted UF6 (tails) it holds.")
            .defineInRange("tailsTankCapacity", 32_000, 1_000, 1_000_000);

    public static final ModConfigSpec.DoubleValue CASCADE_MAX_TARGET = BUILDER
            .comment("The highest enrichment its GUI lets you set, in % U-235 (never above 20: civil fuel only).")
            .defineInRange("maxTarget", 20.0, 1.0, 20.0);

    static {
        BUILDER.pop();
        BUILDER.comment("PVC lining for Pressurized Cylinders (so they can hold UF6).").push("pvcLining");
    }

    public static final ModConfigSpec.IntValue PVC_LINING_SHEETS = BUILDER
            .comment("PVC Sheets used to line one Pressurized Cylinder.")
            .defineInRange("sheets", 4, 1, 64);

    static {
        BUILDER.pop();
        BUILDER.comment("The Fission Reactor: a pressure vessel (3x3x3 to 7x9x7) of Fuel Channels, Control Rod Channels, moderators and",
                "reflectors in coolant. Its physics (neutron diffusion, delayed neutrons, feedback, xenon, decay heat, burnup) is",
                "fixed; these set its size of output, its rates and its limits. Civil power only.").push("fissionReactor");
    }

    public static final ModConfigSpec.DoubleValue REACTOR_CHANNEL_HEAT = BUILDER
            .comment("HU/t one fuel channel gives at full power (100%). A full core's output is its rods times this.")
            .defineInRange("channelHeat", 4_000.0, 10.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_HOT_COOLANT_HEAT = BUILDER
            .comment("HU each mB of Hot Coolant (or Hot Heavy Water) carries from a pressurized core to the Steam Generator.")
            .defineInRange("hotCoolantHeat", 60.0, 1.0, 10_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_BOILING_HEAT = BUILDER
            .comment("HU a boiling core spends on each mB of Contaminated Steam it makes (the Steam Generator's steamHeat, so a boiling",
                    "core makes as much FE from its heat as a pressurized one).")
            .defineInRange("boilingHeat", 6.0, 1.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_COOLANT_PER_BLOCK = BUILDER
            .comment("mB of coolant each empty cell inside the vessel holds (a channel holds 70% of that).")
            .defineInRange("coolantPerBlock", 2_000.0, 100.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_VESSEL_HEAT_CAPACITY = BUILDER
            .comment("HU to warm the coolant and steel of one block of the inside by 1 °C.")
            .defineInRange("vesselHeatCapacity", 2_000.0, 10.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_ROD_LIFE = BUILDER
            .comment("Ticks a 5% Fuel Rod lasts at full power before it's spent (8640000 = 120 real hours, one Minecraft year: one",
                    "refuelling cycle). A rod lasts in proportion to its enrichment over 5% (9% fuel 1.8 times as long, 3% fuel 0.6",
                    "times), and a core at part power burns its fuel at that part of the rate.")
            .defineInRange("rodLifeTicks", 8_640_000.0, 1_000.0, 1.0E9);

    public static final ModConfigSpec.DoubleValue REACTOR_ROD_SPEED = BUILDER
            .comment("How fast a control rod bank moves, in insertion (0 to 1) a second.")
            .defineInRange("rodSpeed", 0.02, 0.001, 1.0);

    public static final ModConfigSpec.IntValue REACTOR_SCRAM_TICKS = BUILDER
            .comment("Ticks for the rods to fall all the way in on a SCRAM.")
            .defineInRange("scramTicks", 40, 1, 400);

    public static final ModConfigSpec.DoubleValue REACTOR_IODINE_HALF_LIFE = BUILDER
            .comment("Iodine-135's half-life, in seconds (real: 6.6 hours; scaled).")
            .defineInRange("iodineHalfLife", 800.0, 1.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_XENON_HALF_LIFE = BUILDER
            .comment("Xenon-135's half-life, in seconds (real: 9.1 hours; scaled).")
            .defineInRange("xenonHalfLife", 1_100.0, 1.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_DECAY_FRACTION = BUILDER
            .comment("Decay heat just after shutdown, as a fraction of the power it ran at.")
            .defineInRange("decayHeatFraction", 0.065, 0.0, 0.5);

    public static final ModConfigSpec.DoubleValue REACTOR_DECAY_TIME = BUILDER
            .comment("How long decay heat takes to fade, in ticks: its three parts fade over this, ten times and sixty times it.")
            .defineInRange("decayHeatTicks", 1_200.0, 20.0, 10_000_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_PROMPT_GENERATION = BUILDER
            .comment("Prompt neutron generation time, in seconds (game-scaled; smaller makes a prompt-critical core climb faster).")
            .defineInRange("promptGenerationTime", 0.02, 0.001, 1.0);

    public static final ModConfigSpec.DoubleValue REACTOR_CLAD_FAILURE = BUILDER
            .comment("Cladding temperature (°C) at which the rods fail: a SCRAM that can't be turned off, and zirconium burning in",
                    "steam (Hydrogen and fission products into the coolant).")
            .defineInRange("claddingFailureTemperature", 1_200.0, 400.0, 3_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_FUEL_MELT = BUILDER
            .comment("Fuel temperature (°C) at which the core melts into Corium: every rod in it is ruined.")
            .defineInRange("fuelMeltTemperature", 2_800.0, 800.0, 5_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_RUNNING_DOSE = BUILDER
            .comment("Dose rate (mSv/h at a block from the vessel's middle) of a core at full power; it scales with the power",
                    "and its decay heat.")
            .defineInRange("runningDoseRate", 4_000.0, 0.0, 1.0E7);

    public static final ModConfigSpec.DoubleValue REACTOR_FRESH_ROD_DOSE = BUILDER
            .comment("Dose rate of a fresh 0.711% Fuel Rod (richer ones a little more).")
            .defineInRange("freshRodDoseRate", 0.05, 0.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue REACTOR_SPENT_ROD_DOSE = BUILDER
            .comment("Dose rate of a spent Fuel Rod (partly used ones less).")
            .defineInRange("spentRodDoseRate", 60.0, 0.0, 1.0E6);

    public static final ModConfigSpec.DoubleValue REACTOR_SPENT_FUEL_COOLING = BUILDER
            .comment("Ticks a discharged rod's decay heat takes to fall to about a third (then far more slowly).")
            .defineInRange("spentRodCoolingTicks", 24_000.0, 20.0, 1.0E8);

    public static final ModConfigSpec.DoubleValue REACTOR_HOT_ROD_HEAT = BUILDER
            .comment("A discharged rod giving off more decay heat than this (HU/t) burns whoever holds it.")
            .defineInRange("hotRodHeat", 20.0, 0.0, 1.0E6);

    static {
        BUILDER.pop();
        BUILDER.comment("The Steam Generator: a vertical heat exchanger (3x3 to 7x7, 4 to 12 tall) of Steam Generator Tubes that boils",
                "feedwater into High-Pressure Steam with the heat a pressurized core's Hot Coolant brings, and sends the coolant",
                "back.").push("steamGenerator");
    }

    public static final ModConfigSpec.IntValue STEAM_GENERATOR_TUBE_RATE = BUILDER
            .comment("mB of Hot Coolant each Steam Generator Tubes block cools a tick.")
            .defineInRange("hotCoolantPerTube", 200, 1, 100_000);

    public static final ModConfigSpec.DoubleValue STEAM_GENERATOR_STEAM_HEAT = BUILDER
            .comment("HU each mB of High-Pressure Steam takes (6: a tube block boils 2,000 mB/t from 200 mB of Hot Coolant, and a reactor's",
                    "heat makes about 6 FE per HU through the turbines). Superheated Steam from a lead-bismuth core takes 1.6 times this.")
            .defineInRange("steamHeat", 6.0, 1.0, 1_000.0);

    public static final ModConfigSpec.IntValue STEAM_GENERATOR_TANK_PER_BLOCK = BUILDER
            .comment("mB each tank (hot coolant, cooled coolant, feedwater, steam) holds per block of the vessel's inside.")
            .defineInRange("tankPerBlock", 2_000, 100, 1_000_000);

    static {
        BUILDER.pop();
        BUILDER.comment("The Heavy Water Tower: the Girdler sulfide process. Water and Hydrogen Sulfide exchange deuterium on its",
                "Exchange Trays (3x3 to 5x5, 4 to 8 tall); the recipes are arcforge:isotope_exchanging.").push("heavyWaterTower");
    }

    public static final ModConfigSpec.IntValue HEAVY_WATER_ENERGY_PER_TRAY = BUILDER
            .comment("FE/t each tray uses while it works (the tower's pumps and compressors).")
            .defineInRange("energyPerTray", 30, 0, 100_000);

    public static final ModConfigSpec.IntValue HEAVY_WATER_TANK_PER_BLOCK = BUILDER
            .comment("mB each tank holds per block of the tower's inside.")
            .defineInRange("towerTankPerBlock", 4_000, 100, 1_000_000);

    static {
        BUILDER.pop();
        BUILDER.comment("Reactor failures: cladding failure (zirconium and steam give Hydrogen), hydrogen burns, meltdown into Corium,",
                "vessel bursts and prompt-critical excursions, and the Fallout they release without a sealed containment.").push("failures");
    }

    public static final ModConfigSpec.DoubleValue HYDROGEN_IGNITION = BUILDER
            .comment("Hydrogen concentration (% of a containment's air) at which a spark or a hot surface sets it off.")
            .defineInRange("hydrogenIgnition", 4.0, 0.5, 75.0);

    public static final ModConfigSpec.DoubleValue ZIRCONIUM_HYDROGEN = BUILDER
            .comment("mB of Hydrogen a fuel channel's cladding gives off when it's all oxidised by steam.")
            .defineInRange("zirconiumHydrogen", 6_000.0, 0.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue VESSEL_BURST_FACTOR = BUILDER
            .comment("The vessel bursts in a steam explosion at its relief pressure times this.")
            .defineInRange("vesselBurstFactor", 1.3, 1.01, 10.0);

    public static final ModConfigSpec.DoubleValue EXCURSION_POWER = BUILDER
            .comment("Relative power (1 is full) past which a prompt-critical excursion blows the vessel apart.")
            .defineInRange("excursionPower", 8.0, 1.5, 1_000.0);

    public static final ModConfigSpec.DoubleValue EXPLOSION_SCALE = BUILDER
            .comment("Explosion radius per cube root of the energy stored (thousands of HU) when a vessel bursts.")
            .defineInRange("explosionScale", 0.3, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue HYDROGEN_EXPLOSION_SCALE = BUILDER
            .comment("Hydrogen burn radius per cube root of the Hydrogen (mB) that burns.")
            .defineInRange("hydrogenExplosionScale", 0.12, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue EXPLOSION_MAX_RADIUS = BUILDER
            .comment("The largest explosion any failure makes, in blocks.")
            .defineInRange("explosionMaxRadius", 20.0, 1.0, 64.0);

    public static final ModConfigSpec.BooleanValue EXPLOSIONS_BREAK_BLOCKS = BUILDER
            .comment("Whether failure explosions break blocks (off: they still hurt).")
            .define("explosionsBreakBlocks", true);

    public static final ModConfigSpec.BooleanValue MELTDOWN_MELTS_BLOCKS = BUILDER
            .comment("Whether Corium melts down through blocks (off: it pools where it lands).")
            .define("meltdownMeltsBlocks", true);

    public static final ModConfigSpec.DoubleValue CORIUM_COOLING = BUILDER
            .comment("Chance each random tick that a block of Corium cools a step (four steps to Solidified Corium); water beside it",
                    "cools it four times as fast.")
            .defineInRange("coriumCooling", 0.06, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CORIUM_MELT_DEPTH = BUILDER
            .comment("How many blocks down a block of Corium can melt before it has cooled too far.")
            .defineInRange("coriumMeltDepth", 12, 0, 256);

    public static final ModConfigSpec.IntValue CONTAINMENT_MAX_VOLUME = BUILDER
            .comment("The most blocks a containment may hold (its room is found by flood fill; a bigger or open room isn't sealed).")
            .defineInRange("containmentMaxVolume", 32_768, 64, 1_000_000);

    public static final ModConfigSpec.DoubleValue CONTAINMENT_STRENGTH = BUILDER
            .comment("The explosion radius a sealed containment's walls take without breaching.")
            .defineInRange("containmentStrength", 12.0, 0.0, 64.0);

    public static final ModConfigSpec.DoubleValue AIR_ACTIVITY_HALF_LIFE = BUILDER
            .comment("Half-life of the radioactivity in a containment's air, in in-game hours.")
            .defineInRange("airActivityHalfLife", 8.0, 0.1, 10_000.0);

    public static final ModConfigSpec.BooleanValue FALLOUT_ENABLED = BUILDER
            .comment("Whether failures outside a sealed containment release Fallout.")
            .define("fallout", true);

    public static final ModConfigSpec.BooleanValue FALLOUT_BLOCKS = BUILDER
            .comment("Whether Fallout settles on blocks as a layer of radioactive dust (off: it only contaminates the chunks).")
            .define("falloutBlocks", true);

    public static final ModConfigSpec.BooleanValue FALLOUT_SPREADS = BUILDER
            .comment("Whether contamination spreads a little on the wind to the chunks downwind.")
            .define("falloutSpreads", true);

    public static final ModConfigSpec.DoubleValue FALLOUT_PER_CHANNEL = BUILDER
            .comment("Contamination (mSv/h at the ground, spread over the chunks round it) a core releases per fuel channel when",
                    "its vessel is destroyed (a vented or leaking one lets out a share of it).")
            .defineInRange("falloutPerChannel", 40.0, 0.0, 100_000.0);

    public static final ModConfigSpec.IntValue FALLOUT_RADIUS = BUILDER
            .comment("How far Fallout reaches, in chunks.")
            .defineInRange("falloutRadius", 3, 0, 16);

    public static final ModConfigSpec.DoubleValue FALLOUT_SPREAD_RATE = BUILDER
            .comment("Share of a chunk's contamination that spreads to the chunks round it each minute (most downwind, some to",
                    "every side), unless it's inside a sealed containment.")
            .defineInRange("falloutSpreadRate", 0.02, 0.0, 0.5);

    public static final ModConfigSpec.DoubleValue CORIUM_SEEP = BUILDER
            .comment("Contamination (mSv/h at the ground) a block of Corium outside a sealed containment adds to its chunk each",
                    "time it's randomly ticked (about once a minute); Solidified Corium seeps a quarter of it.")
            .defineInRange("coriumSeep", 1.0, 0.0, 1_000.0);

    public static final ModConfigSpec.BooleanValue FALLOUT_PARTICLES = BUILDER
            .comment("Whether contaminated chunks show green motes in their air (and falling ash where it's heavy), on each client.")
            .define("falloutParticles", true);

    public static final ModConfigSpec.DoubleValue FALLOUT_SHORT_HALF_LIFE = BUILDER
            .comment("Half-life of Fallout's short-lived part (iodine and the like), in in-game days.")
            .defineInRange("falloutShortHalfLife", 2.0, 0.01, 100_000.0);

    public static final ModConfigSpec.DoubleValue FALLOUT_LONG_HALF_LIFE = BUILDER
            .comment("Half-life of Fallout's long-lived part (caesium and the like), in in-game days.")
            .defineInRange("falloutLongHalfLife", 30.0, 0.01, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue FALLOUT_LONG_SHARE = BUILDER
            .comment("Share of Fallout that's long-lived.")
            .defineInRange("falloutLongShare", 0.2, 0.0, 1.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Safety systems inside a containment: Emergency Core Cooling, Hydrogen Recombiners, Relief Valves, the",
                "Decontamination Shower.").push("safety");
    }

    public static final ModConfigSpec.IntValue ECCS_ACCUMULATOR_CAPACITY = BUILDER
            .comment("mB of water an Emergency Core Cooling Accumulator holds.")
            .defineInRange("accumulatorCapacity", 64_000, 1_000, 10_000_000);

    public static final ModConfigSpec.IntValue ECCS_ACCUMULATOR_RATE = BUILDER
            .comment("mB a tick an accumulator injects while the core's coolant is low.")
            .defineInRange("accumulatorRate", 400, 1, 100_000);

    public static final ModConfigSpec.IntValue ECCS_PUMP_RATE = BUILDER
            .comment("mB a tick an Emergency Core Cooling Pump injects (from the tanks or water beside it) while the coolant is low.")
            .defineInRange("eccsPumpRate", 200, 1, 100_000);

    public static final ModConfigSpec.IntValue ECCS_PUMP_ENERGY = BUILDER
            .comment("FE a tick the pump uses while it injects.")
            .defineInRange("eccsPumpEnergy", 80, 0, 100_000);

    public static final ModConfigSpec.DoubleValue ECCS_LEVEL = BUILDER
            .comment("Coolant level (of full) below which Emergency Core Cooling starts injecting.")
            .defineInRange("eccsLevel", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RECOMBINER_RATE = BUILDER
            .comment("mB of Hydrogen a Hydrogen Recombiner removes from the containment's air a tick.")
            .defineInRange("recombinerRate", 25.0, 0.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue RELIEF_PER_VALVE = BUILDER
            .comment("Relief capacity a Relief Valve on the vessel gives, as a share of full power vented as steam.")
            .defineInRange("reliefPerValve", 0.4, 0.0, 100.0);

    public static final ModConfigSpec.IntValue SHOWER_WATER = BUILDER
            .comment("mB of water the Decontamination Shower uses a second while it washes someone.")
            .defineInRange("showerWater", 100, 0, 100_000);

    public static final ModConfigSpec.DoubleValue SHOWER_RATE = BUILDER
            .comment("Share of a person's (and their items') contamination a second under the shower washes off.")
            .defineInRange("showerRate", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FILTER_USES = BUILDER
            .comment("Seconds of washing a HEPA Filter takes before it's used up.")
            .defineInRange("filterUses", 120, 1, 100_000);

    public static final ModConfigSpec.DoubleValue CONTAMINATION_PICKUP = BUILDER
            .comment("Share of the ground's contamination a person standing in it picks up on their skin and gear each second.")
            .defineInRange("contaminationPickup", 0.01, 0.0, 1.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Spent fuel: the Spent Fuel Pool's racks and Dry Casks.").push("spentFuel");
    }

    public static final ModConfigSpec.IntValue POOL_DEPTH = BUILDER
            .comment("Blocks of water a Spent Fuel Rack needs over it to cool and shield its rods.")
            .defineInRange("poolDepth", 3, 0, 32);

    public static final ModConfigSpec.DoubleValue RACK_HEAT_CAPACITY = BUILDER
            .comment("HU to warm a rack and its rods by 1 °C, out of the water.")
            .defineInRange("rackHeatCapacity", 2_000.0, 1.0, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue RACK_AIR_COOLING = BUILDER
            .comment("HU a tick a dry rack loses to the air per °C above 20 °C.")
            .defineInRange("rackAirCooling", 0.05, 0.0, 1_000.0);

    public static final ModConfigSpec.DoubleValue RACK_GLOW_HEAT = BUILDER
            .comment("Decay heat (HU/t, all its rods) above which a rack's rods glow Cherenkov blue under water.")
            .defineInRange("rackGlowHeat", 2.0, 0.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue DRY_CASK_MAX_HEAT = BUILDER
            .comment("A rod's decay heat (HU/t) must be under this to go in a Dry Cask.")
            .defineInRange("dryCaskMaxHeat", 3.0, 0.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue DRY_CASK_TRANSMISSION = BUILDER
            .comment("Share of its rods' radiation a Dry Cask lets out.")
            .defineInRange("dryCaskTransmission", 0.002, 0.0, 1.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Reprocessing and waste: the PUREX Plant, the Vitrification Plant, the Waste Compactor, the Geological",
                "Repository, and the molten salt reactor's Salt Processing Unit and Freeze Plug.").push("reprocessing");
    }

    public static final ModConfigSpec.IntValue PUREX_ENERGY = BUILDER
            .comment("FE a tick the PUREX Plant uses while it works.")
            .defineInRange("purexEnergy", 200, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue PUREX_PLUTONIUM = BUILDER
            .comment("Plutonium Oxide (items) separated per unit of a rod's plutonium fraction (a spent 3% rod holds about 0.007).")
            .defineInRange("plutoniumPerFraction", 140.0, 0.0, 10_000.0);

    public static final ModConfigSpec.DoubleValue THOREX_URANIUM_233 = BUILDER
            .comment("U-233 Oxide (items) separated per unit of a thorium blanket rod's bred U-233 fraction.")
            .defineInRange("uranium233PerFraction", 160.0, 0.0, 10_000.0);

    public static final ModConfigSpec.IntValue REPOSITORY_MAX_Y = BUILDER
            .comment("A Geological Repository works only below this height (and in deepslate).")
            .defineInRange("repositoryMaxY", -40, -2_048, 2_048);

    public static final ModConfigSpec.DoubleValue WASTE_LOG_HALF_LIFE = BUILDER
            .comment("Half-life of a Vitrified Waste Log's radioactivity and warmth, in in-game days.")
            .defineInRange("wasteLogHalfLife", 30.0, 0.01, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue SALT_PROCESSING_RATE = BUILDER
            .comment("Share of a molten salt core's fission products a Salt Processing Unit takes out a tick.")
            .defineInRange("saltProcessingRate", 0.0002, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SALT_PROCESSING_ENERGY = BUILDER
            .comment("FE a tick a Salt Processing Unit uses while it works.")
            .defineInRange("saltProcessingEnergy", 120, 0, 1_000_000);

    public static final ModConfigSpec.DoubleValue FREEZE_PLUG_MELT = BUILDER
            .comment("Fuel Salt temperature (°C) at which a molten salt core's Freeze Plug melts and drains it.")
            .defineInRange("freezePlugMelt", 780.0, 100.0, 5_000.0);

    public static final ModConfigSpec.IntValue COMPACTOR_ENERGY = BUILDER
            .comment("FE a tick the Waste Compactor uses while it works.")
            .defineInRange("compactorEnergy", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CONTAMINATED_PER_DRUM = BUILDER
            .comment("Contaminated items (any item with fallout on it) the Waste Compactor packs into one Low-Level Waste Drum.")
            .defineInRange("contaminatedPerDrum", 16, 1, 64);

    static {
        BUILDER.pop();
        BUILDER.pop();
    }

    // --- Fusion ---

    static {
        BUILDER.comment("The fusion tier: the tokamak Fusion Reactor (and the Stellarator), its fuels, cryogenics, magnets, tritium cycle and",
                "failures. Its plasma physics (confinement scaling, fusion reactivities, limits) is fixed; these set its size of",
                "output, its rates and its limits.").push("fusion");
        BUILDER.comment("Liquid Nitrogen and Liquid Helium, the Cryogenic Plant and the Cryogenic Distillation Column.").push("cryogenics");
    }

    public static final ModConfigSpec.DoubleValue CRYOGENIC_BOIL_OFF = BUILDER
            .comment("Share of the Liquid Nitrogen or Liquid Helium in an ordinary tank that boils away each minute (a Cryogenic Tank",
                    "keeps it).")
            .defineInRange("boilOffPerMinute", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CRYOGENIC_BOIL_OFF_MINIMUM = BUILDER
            .comment("Fewest mB a second an ordinary tank holding a cryogenic liquid loses.")
            .defineInRange("boilOffMinimum", 1, 0, 1000);

    public static final ModConfigSpec.DoubleValue FUSION_HELIUM_RECOVERY = BUILDER
            .comment("Share of the Liquid Helium a Fusion Reactor boils (its coils, Cryopumps and Pellet Injectors) that comes back as",
                    "Helium gas out of its Gas Output (helium return) ports, to liquefy again in a Cryogenic Plant, as a real cryoplant",
                    "recovers nearly all of it. 2 mB of Helium for each mB of Liquid Helium recovered; with no port, it vents.")
            .defineInRange("heliumRecovery", 0.97, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CRYO_PLANT_RATE = BUILDER
            .comment("mB a tick of gas the Cryogenic Plant liquefies per block inside its cold box (3x3x3 to 7x7x7). The FE it takes is",
                    "each arcforge:liquefying recipe's. Speed upgrades run it faster (drawing its FE faster), Energy upgrades cut the FE.")
            .defineInRange("cryoPlantRatePerBlock", 8, 1, 10_000);

    public static final ModConfigSpec.IntValue CRYO_PLANT_TANK = BUILDER
            .comment("mB each of the Cryogenic Plant's tanks holds.")
            .defineInRange("cryoPlantTank", 64_000, 1000, 10_000_000);

    public static final ModConfigSpec.IntValue CRYO_COLUMN_ENERGY = BUILDER
            .comment("FE a tick the Cryogenic Distillation Column uses per block of its height while it runs.")
            .defineInRange("columnEnergyPerBlock", 80, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CRYO_COLUMN_TANK = BUILDER
            .comment("mB each of the Cryogenic Distillation Column's tanks holds.")
            .defineInRange("columnTank", 64_000, 1000, 10_000_000);

    public static final ModConfigSpec.IntValue CRYO_COLUMN_OPERATIONS = BUILDER
            .comment("Operations of its recipe each stage (block of the column's inside height) runs every recipe time. The column is",
                    "always 3 across, so it makes up in its stages what it lost in width: at 2, a 3x3x16 (14 stages) runs 28 a cycle.")
            .defineInRange("columnOperationsPerStage", 2, 1, 1_000);

    static {
        BUILDER.pop();
        BUILDER.comment("Lithium-6: the Lithium Isotope Separator, Lead-Lithium and Lithium Target Rods.").push("lithium");
    }

    public static final ModConfigSpec.IntValue LITHIUM_SEPARATOR_ENERGY = BUILDER
            .comment("FE a tick the Lithium Isotope Separator uses while it works.")
            .defineInRange("separatorEnergy", 160, 0, 1_000_000);

    public static final ModConfigSpec.IntValue LITHIUM_SEPARATOR_TIME = BUILDER
            .comment("Ticks one pass of the Lithium Isotope Separator takes.")
            .defineInRange("separatorTime", 200, 1, 72_000);

    public static final ModConfigSpec.IntValue LITHIUM_SEPARATOR_FEED = BUILDER
            .comment("Lithium fluoride items one pass takes for one item out (the rest leaves as depleted tails).")
            .defineInRange("separatorFeed", 2, 1, 64);

    public static final ModConfigSpec.DoubleValue LITHIUM_ENRICHMENT_STEP = BUILDER
            .comment("Percentage points of Li-6 one pass adds (natural lithium is 7.5% Li-6).")
            .defineInRange("enrichmentStep", 20.0, 0.1, 100.0);

    public static final ModConfigSpec.DoubleValue LITHIUM_MAX_ENRICHMENT = BUILDER
            .comment("The most Li-6 the separator reaches, in %.")
            .defineInRange("maxEnrichment", 95.0, 7.5, 100.0);

    public static final ModConfigSpec.DoubleValue LITHIUM_ENRICHED_MINIMUM = BUILDER
            .comment("The Li-6 share (%) Lead-Lithium and Lithium Target Rods need.")
            .defineInRange("enrichedMinimum", 60.0, 7.5, 100.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Tritium: how it's made, how it decays, and how it leaks.").push("tritium");
    }

    public static final ModConfigSpec.DoubleValue TRITIUM_HALF_LIFE = BUILDER
            .comment("Tritium's half-life in Minecraft days (the real one is 12.3 years). Stored tritium decays to Helium-3.")
            .defineInRange("halfLifeDays", 120.0, 0.01, 1_000_000.0);

    public static final ModConfigSpec.DoubleValue TRITIUM_LEAK = BUILDER
            .comment("Share of the tritium in a single-walled tank or pipe that permeates into the air each minute. Tritium Canisters",
                    "and the Tritium Plant are double-walled and keep it.")
            .defineInRange("leakPerMinute", 0.002, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue TARGET_ROD_BREEDING = BUILDER
            .comment("Share of a Lithium Target Rod bred a tick at full reactor power (it takes the rod's neutrons as a mild poison).")
            .defineInRange("targetRodBreeding", 0.00004, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue TARGET_ROD_ABSORPTION = BUILDER
            .comment("How strongly a Lithium Target Rod absorbs neutrons, against a Control Rod's 1.")
            .defineInRange("targetRodAbsorption", 0.6, 0.0, 10.0);

    public static final ModConfigSpec.IntValue EXTRACTION_HEAT = BUILDER
            .comment("HU a tick the Tritium Extraction Unit uses while it bakes a rod.")
            .defineInRange("extractionHeat", 400, 0, 1_000_000);

    public static final ModConfigSpec.IntValue EXTRACTION_TEMPERATURE = BUILDER
            .comment("°C the Tritium Extraction Unit must reach to bake the tritium out.")
            .defineInRange("extractionTemperature", 600, 20, 5000);

    public static final ModConfigSpec.IntValue EXTRACTION_TIME = BUILDER
            .comment("Ticks the Tritium Extraction Unit takes per rod.")
            .defineInRange("extractionTime", 400, 1, 72_000);

    public static final ModConfigSpec.IntValue TRITIUM_PLANT_RATE = BUILDER
            .comment("mB a tick of Fusion Exhaust the Tritium Plant processes per block inside it.")
            .defineInRange("plantRatePerBlock", 8, 1, 100_000);

    public static final ModConfigSpec.IntValue TRITIUM_PLANT_ENERGY = BUILDER
            .comment("FE the Tritium Plant spends per mB of Fusion Exhaust.")
            .defineInRange("plantEnergy", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue TRITIUM_PLANT_TANK = BUILDER
            .comment("mB each of the Tritium Plant's tanks holds.")
            .defineInRange("plantTank", 64_000, 1000, 10_000_000);

    static {
        BUILDER.pop();
        BUILDER.comment("The Fusion Reactor (tokamak) and the Stellarator. Its plasma is a 0-D power balance stepped once a second: IPB98(y,2)",
                "confinement (ISS04 for the stellarator), Bosch-Hale reactivities, Greenwald/Troyon/vertical limits.").push("reactor");
    }

    public static final ModConfigSpec.IntValue FUSION_HU_PER_MW = BUILDER
            .comment("HU/t one MW of fusion heat gives (blanket, divertor and first wall together). At 1,500 and the default 50 MW of",
                    "heating, through Steam Generators (High-Pressure Steam) and Nuclear Steam Turbines (about 6.7 FE per HU): about",
                    "3.5M FE/t from the smallest tokamak (two turbines) and 23.5M from the largest (ten).")
            .defineInRange("huPerMegawatt", 1_500, 1, 1_000_000);

    public static final ModConfigSpec.IntValue FUSION_HEATING_FE_PER_MW = BUILDER
            .comment("FE/t one MW of plasma heating (neutral beams and gyrotrons) costs.")
            .defineInRange("heatingFePerMegawatt", 6_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue FUSION_CS_FE_PER_WEBER = BUILDER
            .comment("FE the Central Solenoid stores per weber of flux swing; it charges before each pulse.")
            .defineInRange("solenoidFePerWeber", 2_000_000, 0, 1_000_000_000);

    public static final ModConfigSpec.IntValue FUSION_MAGNET_FE = BUILDER
            .comment("FE to energise the field coils, per (major radius)², each time they're energised (about 18M at radius 3, 98M at 7).")
            .defineInRange("magnetEnergisePerRadius", 2_000_000, 0, 1_000_000_000);

    public static final ModConfigSpec.IntValue FUSION_MAGNET_LHE = BUILDER
            .comment("mB a second of Liquid Helium the superconducting coils boil, per block of major radius.")
            .defineInRange("magnetHeliumPerRadius", 3, 0, 10_000);

    public static final ModConfigSpec.IntValue FUSION_MAGNET_LN2 = BUILDER
            .comment("mB a second of Liquid Nitrogen they use instead, cooled only to 77 K (a weaker field).")
            .defineInRange("magnetNitrogenPerRadius", 9, 0, 10_000);

    public static final ModConfigSpec.DoubleValue FUSION_LN2_FIELD = BUILDER
            .comment("Share of the full field the coils reach cooled with Liquid Nitrogen only.")
            .defineInRange("nitrogenFieldShare", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FUSION_FIELD_SMALL = BUILDER
            .comment("Toroidal field (T) of the smallest tokamak (major radius 3); larger ones step down to fieldLarge.")
            .defineInRange("fieldSmall", 8.0, 0.5, 20.0);

    public static final ModConfigSpec.DoubleValue FUSION_FIELD_LARGE = BUILDER
            .comment("Toroidal field (T) of the largest tokamak (major radius 7). At 6 each size up makes more fusion power than the",
                    "last (about 270 MW at major radius 3 to 2,050 MW at 7); much lower and the largest sizes make no more than the one below.")
            .defineInRange("fieldLarge", 6.0, 0.5, 20.0);

    public static final ModConfigSpec.DoubleValue FUSION_STELLARATOR_FIELD = BUILDER
            .comment("A stellarator's field against a tokamak's of the same size.")
            .defineInRange("stellaratorField", 0.9, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue FUSION_H_FACTOR = BUILDER
            .comment("Confinement multiplier on IPB98(y,2) (H98).")
            .defineInRange("hFactor", 1.0, 0.1, 3.0);

    public static final ModConfigSpec.DoubleValue FUSION_STELLARATOR_H = BUILDER
            .comment("Confinement multiplier on ISS04 for the stellarator.")
            .defineInRange("stellaratorH", 0.95, 0.1, 3.0);

    public static final ModConfigSpec.DoubleValue FUSION_BETA_LIMIT = BUILDER
            .comment("Troyon normalised beta limit: past it a tokamak disrupts.")
            .defineInRange("betaNLimit", 3.5, 0.5, 10.0);

    public static final ModConfigSpec.DoubleValue FUSION_GREENWALD_LIMIT = BUILDER
            .comment("Greenwald density fraction past which a tokamak disrupts.")
            .defineInRange("greenwaldLimit", 1.0, 0.1, 3.0);

    public static final ModConfigSpec.DoubleValue FUSION_DHE3_BOOST = BUILDER
            .comment("D-He3 reactivity multiplier: a gameplay allowance (real D-He3 needs confinement no tokamak reaches).")
            .defineInRange("dhe3Boost", 40.0, 1.0, 1000.0);

    public static final ModConfigSpec.DoubleValue FUSION_TBR = BUILDER
            .comment("Tritium bred per tritium burnt by a whole, unworn Lead-Lithium blanket (each module port takes a little coverage).")
            .defineInRange("tritiumBreedingRatio", 1.15, 0.0, 3.0);

    public static final ModConfigSpec.DoubleValue FUSION_LEAD_LITHIUM_HEAT = BUILDER
            .comment("HU each mB of Hot Lead-Lithium carries from the blanket to the Steam Generator (it boils High-Pressure Steam, for",
                    "the Nuclear Steam Turbine, as a water-cooled lithium-lead blanket would).")
            .defineInRange("hotLeadLithiumHeat", 300.0, 1.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue FUSION_HOT_HELIUM_HEAT = BUILDER
            .comment("HU each mB of Hot Helium carries from a helium-cooled reactor to the Helium Gas Turbine (Helium in the coolant",
                    "tank cools the wall, and whatever of the blanket's heat its Lead-Lithium can't take).")
            .defineInRange("hotHeliumHeat", 100.0, 1.0, 100_000.0);

    public static final ModConfigSpec.DoubleValue FUSION_BLANKET_GAIN = BUILDER
            .comment("The blanket's energy multiplication: lithium-6's own reaction adds to the neutrons' energy.")
            .defineInRange("blanketGain", 1.15, 1.0, 2.0);

    public static final ModConfigSpec.DoubleValue FUSION_BASE_IMPURITY = BUILDER
            .comment("Impurity fraction of a clean plasma (eroded walls and poor vacuum add to it). Renamed from baseImpurity (was 0.002) so existing configs take the new default.")
            .defineInRange("cleanImpurity", 0.0005, 0.0, 0.1);

    public static final ModConfigSpec.IntValue FUSION_PUMPDOWN = BUILDER
            .comment("Seconds one Cryopump takes to pump a 4-radius vessel down to vacuum (bigger vessels and fewer pumps take longer).")
            .defineInRange("pumpDownSeconds", 30, 1, 72_000);

    public static final ModConfigSpec.DoubleValue FUSION_CRYOPUMP_SPEED = BUILDER
            .comment("Share of the plasma's escaping particles each running Cryopump takes away as exhaust (the rest recycles).")
            .defineInRange("cryopumpSpeed", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FUSION_NBI_POWER = BUILDER
            .comment("Most heating (MW) one Neutral Beam Injector delivers.")
            .defineInRange("nbiPower", 40, 1, 1000);

    public static final ModConfigSpec.IntValue FUSION_GYROTRON_POWER = BUILDER
            .comment("Most heating (MW) one Gyrotron delivers.")
            .defineInRange("gyrotronPower", 20, 1, 1000);

    public static final ModConfigSpec.IntValue FUSION_DEC_POWER = BUILDER
            .comment("Most of the plasma's charged-particle outflow (MW, its transport loss) one Direct Energy Converter takes and turns",
                    "straight into FE instead of heat. D-T sends most of its power out as neutrons, so the converters matter most on",
                    "D-He3, whose power leaves almost all as charged particles.")
            .defineInRange("directConverterPower", 250, 1, 10_000);

    public static final ModConfigSpec.IntValue FUSION_DEC_FE_PER_MW = BUILDER
            .comment("FE/t a Direct Energy Converter makes from each MW it takes: half again the thermal route's (a MW of heat is",
                    "huPerMegawatt HU/t, about 6.7 FE per HU through turbines), as direct conversion runs at about 60% against a",
                    "steam cycle's 40%.")
            .defineInRange("directConverterFePerMegawatt", 15_000, 1, 10_000_000);

    public static final ModConfigSpec.IntValue FUSION_PELLET_RATE = BUILDER
            .comment("Most fuel (mB a second) one Pellet Injector delivers.")
            .defineInRange("pelletRate", 80, 1, 100_000);

    public static final ModConfigSpec.IntValue FUSION_PUFF_RATE = BUILDER
            .comment("Most gas (mB a second) one Gas Puff Valve lets in; half of it reaches the plasma.")
            .defineInRange("gasPuffRate", 40, 1, 100_000);

    public static final ModConfigSpec.DoubleValue FUSION_WALL_WEAR = BUILDER
            .comment("First Wall and Divertor wear a second, per MW of heat through them per block of wall and divertor. The compact",
                    "ring has about a quarter of the larger layout's wall, so this is a quarter of its rate: parts last as long.")
            .defineInRange("wallWear", 0.0000005, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FUSION_BLANKET_WEAR = BUILDER
            .comment("Breeding Blanket wear a second per MW of neutrons per block of blanket (a little under half the larger",
                    "layout's rate, for its fewer blankets).")
            .defineInRange("blanketWear", 0.00000023, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FUSION_DISRUPTION_WEAR = BUILDER
            .comment("First Wall and Divertor wear a disruption does (more for a hotter, bigger plasma).")
            .defineInRange("disruptionWear", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue FUSION_DISRUPTION_DAMAGE = BUILDER
            .comment("Whether disruptions and runaway electrons can melt First Wall and Divertor blocks out of the vessel.")
            .define("disruptionBlockDamage", true);

    public static final ModConfigSpec.BooleanValue FUSION_QUENCH_DAMAGE = BUILDER
            .comment("Whether a magnet quench without a Quench Protection Unit damages a coil.")
            .define("quenchDamage", true);

    public static final ModConfigSpec.BooleanValue FUSION_TRITIUM_CONTAMINATION = BUILDER
            .comment("Whether a tritium release contaminates the air and surfaces round it.")
            .define("tritiumContamination", true);

    public static final ModConfigSpec.BooleanValue FUSION_NEUTRON_MOBS = BUILDER
            .comment("Whether fusion neutrons dose mobs (players always take the dose).")
            .define("neutronEffectsOnMobs", true);

    public static final ModConfigSpec.DoubleValue FUSION_NEUTRON_DOSE = BUILDER
            .comment("mSv/h at one block per MW of neutrons leaving the cryostat (shielded by concrete, water and Containment Concrete).")
            .defineInRange("neutronDose", 0.02, 0.0, 1000.0);

    static {
        BUILDER.pop();
        BUILDER.pop();
    }

    // A per-tier list value (Tempered, Hardened, Arcforged); a short list repeats its last entry.
    public static int perTier(ModConfigSpec.ConfigValue<List<? extends Integer>> value, int tierIndex) {
        List<? extends Integer> list = value.get();
        return list.get(Math.min(tierIndex, list.size() - 1));
    }

    public static double perTierDouble(ModConfigSpec.ConfigValue<List<? extends Double>> value, int tierIndex) {
        List<? extends Double> list = value.get();
        return list.get(Math.min(tierIndex, list.size() - 1));
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
}
