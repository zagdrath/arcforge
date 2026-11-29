/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.registry;

import java.util.Arrays;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity;
import net.zagdrath.arcforge.blockentity.experience.XpDrainBlockEntity;
import net.zagdrath.arcforge.blockentity.experience.XpShowerBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.CompostBinBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.CopperSprinklerBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.FertilizerSpreaderBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.GlassClocheBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.GreenhouseBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.GrowChamberBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.HarvesterBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.HydroponicCellBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.MillstoneBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.PlanterBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.PlantingBedBlockEntity;
import net.zagdrath.arcforge.blockentity.farming.ResinTapBlockEntity;
import net.zagdrath.arcforge.blockentity.logistics.ChargepadBlockEntity;
import net.zagdrath.arcforge.blockentity.logistics.ChunkLoaderBlockEntity;
import net.zagdrath.arcforge.blockentity.logistics.MeterBlockEntity;
import net.zagdrath.arcforge.blockentity.logistics.QuantumTunnelBlockEntity;
import net.zagdrath.arcforge.blockentity.logistics.WiredMachineLinkBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.AirSeparatorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcCrusherBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcMelterBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcQuarryBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcQuarryBoundingBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.AssemblerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.BlockBreakerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.BlockPlacerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ChemicalReactorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.CombustionPlantBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ElectricEnchanterBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ElectricPumpBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ElectrolyzerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.FermenterBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.FiberizerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.FireboxBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.FuelBurnerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.GeothermalPlantBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.GrainDryerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.HaberReactorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.InductionFurnaceBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.InfuserBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.MetalPressBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.MillBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.OilPressBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.SecurityTerminalBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.SeedExtractorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ElectricComposterBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ThermoelectricPlantBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.VacuumCollectorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.VulcanizerBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ArcCrushingArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.BiogasDigesterBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.CarbonizerBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ChemicalReactorArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.CondenserArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.DistillationArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.InductionFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.MetalPressingArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SolarThermalArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamBoilerArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SuperheaterArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.WaterIntakeBlockEntity;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;
import net.zagdrath.arcforge.blockentity.redstone.ThrottleLeverBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.CrateBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.EnergyCellBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.FluidTankBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.HeatCellBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.ItemReservoirBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.PressurizedCylinderBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.ReservoirBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.VaultBlockEntity;
import net.zagdrath.arcforge.conduit.ConduitTier;

public final class ModBlockEntityTypes {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Arcforge.MODID);

    public static final Supplier<BlockEntityType<GeothermalPlantBlockEntity>> GEOTHERMAL_PLANT = BLOCK_ENTITY_TYPES.register("geothermal_plant",
            () -> new BlockEntityType<>(GeothermalPlantBlockEntity::new, ModBlocks.GEOTHERMAL_PLANT.get()));

    public static final Supplier<BlockEntityType<CombustionPlantBlockEntity>> COMBUSTION_PLANT = BLOCK_ENTITY_TYPES.register("combustion_plant",
            () -> new BlockEntityType<>(CombustionPlantBlockEntity::new, ModBlocks.COMBUSTION_PLANT.get()));

    public static final Supplier<BlockEntityType<FireboxBlockEntity>> FIREBOX = BLOCK_ENTITY_TYPES.register("firebox",
            () -> new BlockEntityType<>(FireboxBlockEntity::new, ModBlocks.FIREBOX.get()));

    public static final Supplier<BlockEntityType<ArcCrusherBlockEntity>> ARC_CRUSHER = BLOCK_ENTITY_TYPES.register("arc_crusher",
            () -> new BlockEntityType<>(ArcCrusherBlockEntity::new, ModBlocks.ARC_CRUSHER.get()));

    // Every casing has one; only the centre of a formed Array runs.
    public static final Supplier<BlockEntityType<ArcCrushingArrayBlockEntity>> ARC_CRUSHING_ARRAY = BLOCK_ENTITY_TYPES.register("arc_crushing_array",
            () -> new BlockEntityType<>(ArcCrushingArrayBlockEntity::new, ModBlocks.ARC_CRUSHING_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<InductionFurnaceBlockEntity>> INDUCTION_FURNACE = BLOCK_ENTITY_TYPES.register("induction_furnace",
            () -> new BlockEntityType<>(InductionFurnaceBlockEntity::new, ModBlocks.INDUCTION_FURNACE.get()));

    // Every casing has one; only the centre of a formed Array runs.
    public static final Supplier<BlockEntityType<InductionFurnaceArrayBlockEntity>> INDUCTION_FURNACE_ARRAY = BLOCK_ENTITY_TYPES.register("induction_furnace_array",
            () -> new BlockEntityType<>(InductionFurnaceArrayBlockEntity::new, ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<ChemicalReactorArrayBlockEntity>> CHEMICAL_REACTOR_ARRAY = BLOCK_ENTITY_TYPES.register("chemical_reactor_array",
            () -> new BlockEntityType<>(ChemicalReactorArrayBlockEntity::new, ModBlocks.CHEMICAL_REACTOR_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<MetalPressBlockEntity>> METAL_PRESS = BLOCK_ENTITY_TYPES.register("metal_press",
            () -> new BlockEntityType<>(MetalPressBlockEntity::new, ModBlocks.METAL_PRESS.get()));

    public static final Supplier<BlockEntityType<RedstoneLinkBlockEntity>> REDSTONE_LINK = BLOCK_ENTITY_TYPES.register("redstone_link",
            () -> new BlockEntityType<>(RedstoneLinkBlockEntity::new, ModBlocks.REDSTONE_LINK.get()));
    public static final Supplier<BlockEntityType<ThrottleLeverBlockEntity>> THROTTLE_LEVER = BLOCK_ENTITY_TYPES.register("throttle_lever",
            () -> new BlockEntityType<>(ThrottleLeverBlockEntity::new, ModBlocks.THROTTLE_LEVER.get()));
    public static final Supplier<BlockEntityType<SecurityTerminalBlockEntity>> SECURITY_TERMINAL = BLOCK_ENTITY_TYPES.register("security_terminal",
            () -> new BlockEntityType<>(SecurityTerminalBlockEntity::new, ModBlocks.SECURITY_TERMINAL.get()));

    // One type for all four meters: the block says which kind it is.
    public static final Supplier<BlockEntityType<MeterBlockEntity>> METER = BLOCK_ENTITY_TYPES.register("meter",
            () -> new BlockEntityType<>(MeterBlockEntity::new, ModBlocks.ENERGY_METER.get(), ModBlocks.HEAT_METER.get(), ModBlocks.FLUID_METER.get(),
                    ModBlocks.GAS_METER.get()));

    public static final Supplier<BlockEntityType<CompostBinBlockEntity>> COMPOST_BIN = BLOCK_ENTITY_TYPES.register("compost_bin",
            () -> new BlockEntityType<>(CompostBinBlockEntity::new, ModBlocks.COMPOST_BIN.get()));
    public static final Supplier<BlockEntityType<PlanterBlockEntity>> PLANTER = BLOCK_ENTITY_TYPES.register("planter",
            () -> new BlockEntityType<>(PlanterBlockEntity::new, ModBlocks.PLANTER.get()));
    public static final Supplier<BlockEntityType<HarvesterBlockEntity>> HARVESTER = BLOCK_ENTITY_TYPES.register("harvester",
            () -> new BlockEntityType<>(HarvesterBlockEntity::new, ModBlocks.HARVESTER.get()));
    public static final Supplier<BlockEntityType<FertilizerSpreaderBlockEntity>> FERTILIZER_SPREADER = BLOCK_ENTITY_TYPES.register("fertilizer_spreader",
            () -> new BlockEntityType<>(FertilizerSpreaderBlockEntity::new, ModBlocks.FERTILIZER_SPREADER.get()));
    public static final Supplier<BlockEntityType<CopperSprinklerBlockEntity>> COPPER_SPRINKLER = BLOCK_ENTITY_TYPES.register("copper_sprinkler",
            () -> new BlockEntityType<>(CopperSprinklerBlockEntity::new, ModBlocks.COPPER_SPRINKLER.get()));
    public static final Supplier<BlockEntityType<MillstoneBlockEntity>> MILLSTONE = BLOCK_ENTITY_TYPES.register("millstone",
            () -> new BlockEntityType<>(MillstoneBlockEntity::new, ModBlocks.MILLSTONE.get()));
    public static final Supplier<BlockEntityType<MillBlockEntity>> MILL = BLOCK_ENTITY_TYPES.register("mill",
            () -> new BlockEntityType<>(MillBlockEntity::new, ModBlocks.MILL.get()));
    public static final Supplier<BlockEntityType<OilPressBlockEntity>> OIL_PRESS = BLOCK_ENTITY_TYPES.register("oil_press",
            () -> new BlockEntityType<>(OilPressBlockEntity::new, ModBlocks.OIL_PRESS.get()));
    public static final Supplier<BlockEntityType<SeedExtractorBlockEntity>> SEED_EXTRACTOR = BLOCK_ENTITY_TYPES.register("seed_extractor",
            () -> new BlockEntityType<>(SeedExtractorBlockEntity::new, ModBlocks.SEED_EXTRACTOR.get()));
    public static final Supplier<BlockEntityType<ElectricComposterBlockEntity>> ELECTRIC_COMPOSTER = BLOCK_ENTITY_TYPES.register("electric_composter",
            () -> new BlockEntityType<>(ElectricComposterBlockEntity::new, ModBlocks.ELECTRIC_COMPOSTER.get()));
    public static final Supplier<BlockEntityType<GrainDryerBlockEntity>> GRAIN_DRYER = BLOCK_ENTITY_TYPES.register("grain_dryer",
            () -> new BlockEntityType<>(GrainDryerBlockEntity::new, ModBlocks.GRAIN_DRYER.get()));
    public static final Supplier<BlockEntityType<VulcanizerBlockEntity>> VULCANIZER = BLOCK_ENTITY_TYPES.register("vulcanizer",
            () -> new BlockEntityType<>(VulcanizerBlockEntity::new, ModBlocks.VULCANIZER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.HydrothermalCarbonizerBlockEntity>> HYDROTHERMAL_CARBONIZER =
            BLOCK_ENTITY_TYPES.register("hydrothermal_carbonizer", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.HydrothermalCarbonizerBlockEntity::new, ModBlocks.HYDROTHERMAL_CARBONIZER.get()));
    public static final Supplier<BlockEntityType<ResinTapBlockEntity>> RESIN_TAP = BLOCK_ENTITY_TYPES.register("resin_tap",
            () -> new BlockEntityType<>(ResinTapBlockEntity::new, ModBlocks.RESIN_TAP.get()));
    // Farm chemistry.
    public static final Supplier<BlockEntityType<AirSeparatorBlockEntity>> AIR_SEPARATOR = BLOCK_ENTITY_TYPES.register("air_separator",
            () -> new BlockEntityType<>(AirSeparatorBlockEntity::new, ModBlocks.AIR_SEPARATOR.get()));
    public static final Supplier<BlockEntityType<HaberReactorBlockEntity>> HABER_REACTOR = BLOCK_ENTITY_TYPES.register("haber_reactor",
            () -> new BlockEntityType<>(HaberReactorBlockEntity::new, ModBlocks.HABER_REACTOR.get()));
    public static final Supplier<BlockEntityType<BiogasDigesterBlockEntity>> BIOGAS_DIGESTER = BLOCK_ENTITY_TYPES.register("biogas_digester",
            () -> new BlockEntityType<>(BiogasDigesterBlockEntity::new, ModBlocks.BIOGAS_DIGESTER_CONTROLLER.get()));

    // The Firebox Array, on its controller; casings and panes are plain blocks that find it.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.FireboxArrayBlockEntity>> FIREBOX_ARRAY =
            BLOCK_ENTITY_TYPES.register("firebox_array", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.FireboxArrayBlockEntity::new, ModBlocks.FIREBOX_ARRAY_CONTROLLER.get()));

    // The Battery Array, on its controller; casings, panes and regulators are plain blocks that find it, and each
    // Lithium Cell holds its share of the energy.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.BatteryArrayBlockEntity>> BATTERY_ARRAY =
            BLOCK_ENTITY_TYPES.register("battery_array", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.BatteryArrayBlockEntity::new, ModBlocks.BATTERY_ARRAY_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.CentrifugeCascadeBlockEntity>> CENTRIFUGE_CASCADE =
            BLOCK_ENTITY_TYPES.register("centrifuge_cascade", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.CentrifugeCascadeBlockEntity::new, ModBlocks.CENTRIFUGE_CASCADE_CONTROLLER.get()));
    // The Fusion Reactor, on its controller; its port modules (one type: the kind comes from the block).
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.FusionReactorBlockEntity>> FUSION_REACTOR =
            BLOCK_ENTITY_TYPES.register("fusion_reactor", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.FusionReactorBlockEntity::new, ModBlocks.FUSION_REACTOR_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.FusionModuleBlockEntity>> FUSION_MODULE =
            BLOCK_ENTITY_TYPES.register("fusion_module", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.fusion.FusionModuleBlockEntity::new,
                    ModBlocks.NEUTRAL_BEAM_INJECTOR.get(), ModBlocks.GYROTRON.get(), ModBlocks.PELLET_INJECTOR.get(), ModBlocks.GAS_PUFF_VALVE.get(),
                    ModBlocks.CRYOPUMP.get(), ModBlocks.DIAGNOSTICS_PORT.get(), ModBlocks.DIRECT_ENERGY_CONVERTER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.LithiumIsotopeSeparatorBlockEntity>> LITHIUM_ISOTOPE_SEPARATOR =
            BLOCK_ENTITY_TYPES.register("lithium_isotope_separator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.LithiumIsotopeSeparatorBlockEntity::new, ModBlocks.LITHIUM_ISOTOPE_SEPARATOR.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.TritiumExtractionUnitBlockEntity>> TRITIUM_EXTRACTION_UNIT =
            BLOCK_ENTITY_TYPES.register("tritium_extraction_unit", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.TritiumExtractionUnitBlockEntity::new, ModBlocks.TRITIUM_EXTRACTION_UNIT.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.RemoteHandlingArmBlockEntity>> REMOTE_HANDLING_ARM =
            BLOCK_ENTITY_TYPES.register("remote_handling_arm", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.RemoteHandlingArmBlockEntity::new, ModBlocks.REMOTE_HANDLING_ARM.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity>> CRYOGENIC_PLANT =
            BLOCK_ENTITY_TYPES.register("cryogenic_plant", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity::cryogenicPlant, ModBlocks.CRYOGENIC_PLANT_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity>> CRYOGENIC_COLUMN =
            BLOCK_ENTITY_TYPES.register("cryogenic_column", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity::cryogenicColumn, ModBlocks.CRYOGENIC_COLUMN_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity>> TRITIUM_PLANT =
            BLOCK_ENTITY_TYPES.register("tritium_plant", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.fusion.FusionPlantBlockEntity::tritiumPlant, ModBlocks.TRITIUM_PLANT_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.FissionReactorBlockEntity>> FISSION_REACTOR =
            BLOCK_ENTITY_TYPES.register("fission_reactor", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.FissionReactorBlockEntity::new, ModBlocks.REACTOR_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.SteamGeneratorBlockEntity>> STEAM_GENERATOR =
            BLOCK_ENTITY_TYPES.register("steam_generator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.SteamGeneratorBlockEntity::new, ModBlocks.STEAM_GENERATOR_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.NuclearSteamTurbineBlockEntity>> NUCLEAR_STEAM_TURBINE =
            BLOCK_ENTITY_TYPES.register("nuclear_steam_turbine", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.NuclearSteamTurbineBlockEntity::new, ModBlocks.NUCLEAR_TURBINE_CASING.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity>> HEAT_RECOVERY_STEAM_GENERATOR =
            BLOCK_ENTITY_TYPES.register("heat_recovery_steam_generator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity::new, ModBlocks.HRSG_CASING.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.HeliumGasTurbineBlockEntity>> HELIUM_GAS_TURBINE =
            BLOCK_ENTITY_TYPES.register("helium_gas_turbine", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.HeliumGasTurbineBlockEntity::new, ModBlocks.HELIUM_TURBINE_CASING.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.HeavyWaterTowerBlockEntity>> HEAVY_WATER_TOWER =
            BLOCK_ENTITY_TYPES.register("heavy_water_tower", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.HeavyWaterTowerBlockEntity::new, ModBlocks.HEAVY_WATER_TOWER_CONTROLLER.get()));
    // The nuclear tier's containment, safety, spent fuel, waste and reprocessing blocks.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.EquipmentHatchBlockEntity>> EQUIPMENT_HATCH =
            BLOCK_ENTITY_TYPES.register("equipment_hatch", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.EquipmentHatchBlockEntity::new, ModBlocks.EQUIPMENT_HATCH.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.EccsAccumulatorBlockEntity>> ECCS_ACCUMULATOR =
            BLOCK_ENTITY_TYPES.register("eccs_accumulator", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.EccsAccumulatorBlockEntity::new, ModBlocks.ECCS_ACCUMULATOR.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.EccsPumpBlockEntity>> ECCS_PUMP =
            BLOCK_ENTITY_TYPES.register("eccs_pump", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.EccsPumpBlockEntity::new, ModBlocks.ECCS_PUMP.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.DecontaminationShowerBlockEntity>> DECONTAMINATION_SHOWER =
            BLOCK_ENTITY_TYPES.register("decontamination_shower", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.DecontaminationShowerBlockEntity::new, ModBlocks.DECONTAMINATION_SHOWER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.SpentFuelRackBlockEntity>> SPENT_FUEL_RACK =
            BLOCK_ENTITY_TYPES.register("spent_fuel_rack", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.SpentFuelRackBlockEntity::new, ModBlocks.SPENT_FUEL_RACK.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.DryCaskBlockEntity>> DRY_CASK =
            BLOCK_ENTITY_TYPES.register("dry_cask", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.DryCaskBlockEntity::new, ModBlocks.DRY_CASK.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.GeologicalRepositoryBlockEntity>> GEOLOGICAL_REPOSITORY =
            BLOCK_ENTITY_TYPES.register("geological_repository", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.GeologicalRepositoryBlockEntity::new, ModBlocks.GEOLOGICAL_REPOSITORY.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.DrainTankBlockEntity>> DRAIN_TANK =
            BLOCK_ENTITY_TYPES.register("drain_tank", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.DrainTankBlockEntity::new, ModBlocks.DRAIN_TANK.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.FreezePlugBlockEntity>> FREEZE_PLUG =
            BLOCK_ENTITY_TYPES.register("freeze_plug", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.FreezePlugBlockEntity::new, ModBlocks.FREEZE_PLUG.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.nuclear.SaltProcessingUnitBlockEntity>> SALT_PROCESSING_UNIT =
            BLOCK_ENTITY_TYPES.register("salt_processing_unit", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.nuclear.SaltProcessingUnitBlockEntity::new, ModBlocks.SALT_PROCESSING_UNIT.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.WasteCompactorBlockEntity>> WASTE_COMPACTOR =
            BLOCK_ENTITY_TYPES.register("waste_compactor", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.machine.WasteCompactorBlockEntity::new, ModBlocks.WASTE_COMPACTOR.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.VitrificationPlantBlockEntity>> VITRIFICATION_PLANT =
            BLOCK_ENTITY_TYPES.register("vitrification_plant", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.machine.VitrificationPlantBlockEntity::new, ModBlocks.VITRIFICATION_PLANT.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.PurexBlockEntity>> PUREX_PLANT =
            BLOCK_ENTITY_TYPES.register("purex_plant", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.multiblock.PurexBlockEntity::new, ModBlocks.PUREX_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.LithiumCellBlockEntity>> LITHIUM_CELL =
            BLOCK_ENTITY_TYPES.register("lithium_cell", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.LithiumCellBlockEntity::new, tierBlocks(ModBlocks::lithiumCell)));

    // The Thermal Evaporator Array, on its controller; casings and panes are plain blocks that find it.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.ThermalEvaporatorBlockEntity>> THERMAL_EVAPORATOR =
            BLOCK_ENTITY_TYPES.register("thermal_evaporator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.ThermalEvaporatorBlockEntity::new, ModBlocks.THERMAL_EVAPORATOR_CONTROLLER.get()));

    // The oilfield: the Oil Derrick and the Pumpjack, each on its controller (see OilfieldStructures).
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.OilDerrickBlockEntity>> OIL_DERRICK =
            BLOCK_ENTITY_TYPES.register("oil_derrick", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.OilDerrickBlockEntity::new, ModBlocks.OIL_DERRICK_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.PumpjackBlockEntity>> PUMPJACK =
            BLOCK_ENTITY_TYPES.register("pumpjack", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.PumpjackBlockEntity::new, ModBlocks.PUMPJACK_CONTROLLER.get()));
    // The refinery's downstream units, the Diesel Generator and the Flare Stack.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> CATALYTIC_REFORMER =
            BLOCK_ENTITY_TYPES.register("catalytic_reformer", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.REFORMING, pos, state),
                    ModBlocks.CATALYTIC_REFORMER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> COKER =
            BLOCK_ENTITY_TYPES.register("coker", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.COKING, pos, state),
                    ModBlocks.COKER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> LUBRICANT_BLENDER =
            BLOCK_ENTITY_TYPES.register("lubricant_blender", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.BLENDING, pos, state),
                    ModBlocks.LUBRICANT_BLENDER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.CrackingUnitBlockEntity>> CRACKING_UNIT =
            BLOCK_ENTITY_TYPES.register("cracking_unit", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.CrackingUnitBlockEntity::new, ModBlocks.CRACKING_UNIT_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.SteamCrackerBlockEntity>> STEAM_CRACKER =
            BLOCK_ENTITY_TYPES.register("steam_cracker", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.SteamCrackerBlockEntity::new, ModBlocks.STEAM_CRACKER_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.DieselGeneratorBlockEntity>> DIESEL_GENERATOR =
            BLOCK_ENTITY_TYPES.register("diesel_generator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.DieselGeneratorBlockEntity::new, ModBlocks.DIESEL_GENERATOR_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> HYDROTREATER =
            BLOCK_ENTITY_TYPES.register("hydrotreater", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.HYDROTREATING, pos,
                            state), ModBlocks.HYDROTREATER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> SULFUR_RECOVERY_UNIT =
            BLOCK_ENTITY_TYPES.register("sulfur_recovery_unit", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.SULFUR_RECOVERY, pos,
                            state), ModBlocks.SULFUR_RECOVERY_UNIT.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity>> STEAM_METHANE_REFORMER =
            BLOCK_ENTITY_TYPES.register("steam_methane_reformer", () -> new BlockEntityType<>((pos, state) ->
                    new net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity(net.zagdrath.arcforge.recipe.RefiningProcess.STEAM_REFORMING, pos,
                            state), ModBlocks.STEAM_METHANE_REFORMER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.GasWellheadBlockEntity>> GAS_WELLHEAD =
            BLOCK_ENTITY_TYPES.register("gas_wellhead", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.GasWellheadBlockEntity::new, ModBlocks.GAS_WELLHEAD.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.FlareStackBlockEntity>> FLARE_STACK =
            BLOCK_ENTITY_TYPES.register("flare_stack", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.FlareStackBlockEntity::new, ModBlocks.FLARE_STACK.get()));

    // Automated farms.
    public static final Supplier<BlockEntityType<GlassClocheBlockEntity>> GLASS_CLOCHE = BLOCK_ENTITY_TYPES.register("glass_cloche",
            () -> new BlockEntityType<>(GlassClocheBlockEntity::new, ModBlocks.GLASS_CLOCHE.get()));
    public static final Supplier<BlockEntityType<GrowChamberBlockEntity>> GROW_CHAMBER = BLOCK_ENTITY_TYPES.register("grow_chamber",
            () -> new BlockEntityType<>(GrowChamberBlockEntity::new, ModBlocks.GROW_CHAMBER.get()));
    public static final Supplier<BlockEntityType<HydroponicCellBlockEntity>> HYDROPONIC_CELL = BLOCK_ENTITY_TYPES.register("hydroponic_cell",
            () -> new BlockEntityType<>(HydroponicCellBlockEntity::new, ModBlocks.HYDROPONIC_CELL.get()));

    // The Greenhouse Array: its controller, and each Planting Bed (its soil, seed and growth).
    public static final Supplier<BlockEntityType<GreenhouseBlockEntity>> GREENHOUSE = BLOCK_ENTITY_TYPES.register("greenhouse",
            () -> new BlockEntityType<>(GreenhouseBlockEntity::new, ModBlocks.GREENHOUSE_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<PlantingBedBlockEntity>> PLANTING_BED = BLOCK_ENTITY_TYPES.register("planting_bed",
            () -> new BlockEntityType<>(PlantingBedBlockEntity::new, ModBlocks.PLANTING_BED.get()));

    public static final Supplier<BlockEntityType<ChargepadBlockEntity>> CHARGEPAD = BLOCK_ENTITY_TYPES.register("chargepad",
            () -> new BlockEntityType<>(ChargepadBlockEntity::new, ModBlocks.CHARGEPAD.get()));
    // The Mercury Vapour Lamp: FE in, light out.
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.logistics.MercuryVapourLampBlockEntity>> MERCURY_VAPOUR_LAMP =
            BLOCK_ENTITY_TYPES.register("mercury_vapour_lamp", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.logistics.MercuryVapourLampBlockEntity::new, ModBlocks.MERCURY_VAPOUR_LAMP.get()));

    public static final Supplier<BlockEntityType<ElectricPumpBlockEntity>> ELECTRIC_PUMP = BLOCK_ENTITY_TYPES.register("electric_pump",
            () -> new BlockEntityType<>(ElectricPumpBlockEntity::new, ModBlocks.ELECTRIC_PUMP.get()));

    public static final Supplier<BlockEntityType<FermenterBlockEntity>> FERMENTER = BLOCK_ENTITY_TYPES.register("fermenter",
            () -> new BlockEntityType<>(FermenterBlockEntity::new, ModBlocks.FERMENTER.get()));

    public static final Supplier<BlockEntityType<ArcMelterBlockEntity>> ARC_MELTER = BLOCK_ENTITY_TYPES.register("arc_melter",
            () -> new BlockEntityType<>(ArcMelterBlockEntity::new, ModBlocks.ARC_MELTER.get()));

    public static final Supplier<BlockEntityType<ChemicalReactorBlockEntity>> CHEMICAL_REACTOR = BLOCK_ENTITY_TYPES.register("chemical_reactor",
            () -> new BlockEntityType<>(ChemicalReactorBlockEntity::new, ModBlocks.CHEMICAL_REACTOR.get()));
    public static final Supplier<BlockEntityType<ElectrolyzerBlockEntity>> ELECTROLYZER = BLOCK_ENTITY_TYPES.register("electrolyzer",
            () -> new BlockEntityType<>(ElectrolyzerBlockEntity::new, ModBlocks.ELECTROLYZER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.SifterBlockEntity>> SIFTER =
            BLOCK_ENTITY_TYPES.register("sifter", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.SifterBlockEntity::new, ModBlocks.SIFTER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.DiamondPressBlockEntity>> DIAMOND_PRESS =
            BLOCK_ENTITY_TYPES.register("diamond_press", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.DiamondPressBlockEntity::new, ModBlocks.DIAMOND_PRESS.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.ElectronBeamAcceleratorBlockEntity>> ELECTRON_BEAM_ACCELERATOR =
            BLOCK_ENTITY_TYPES.register("electron_beam_accelerator", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.ElectronBeamAcceleratorBlockEntity::new, ModBlocks.ELECTRON_BEAM_ACCELERATOR.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.CarbonReclaimerBlockEntity>> CARBON_RECLAIMER =
            BLOCK_ENTITY_TYPES.register("carbon_reclaimer", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.CarbonReclaimerBlockEntity::new, ModBlocks.CARBON_RECLAIMER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.GasifierBlockEntity>> GASIFIER =
            BLOCK_ENTITY_TYPES.register("gasifier", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.GasifierBlockEntity::new, ModBlocks.GASIFIER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.FischerTropschReactorBlockEntity>> FISCHER_TROPSCH_REACTOR =
            BLOCK_ENTITY_TYPES.register("fischer_tropsch_reactor", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.FischerTropschReactorBlockEntity::new, ModBlocks.FISCHER_TROPSCH_REACTOR.get()));
    public static final Supplier<BlockEntityType<AssemblerBlockEntity>> ASSEMBLER = BLOCK_ENTITY_TYPES.register("assembler",
            () -> new BlockEntityType<>(AssemblerBlockEntity::new, ModBlocks.ASSEMBLER.get()));
    public static final Supplier<BlockEntityType<BlockBreakerBlockEntity>> BLOCK_BREAKER = BLOCK_ENTITY_TYPES.register("block_breaker",
            () -> new BlockEntityType<>(BlockBreakerBlockEntity::new, ModBlocks.BLOCK_BREAKER.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.machine.TreeCutterBlockEntity>> TREE_CUTTER =
            BLOCK_ENTITY_TYPES.register("tree_cutter", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.machine.TreeCutterBlockEntity::new, ModBlocks.TREE_CUTTER.get()));
    public static final Supplier<BlockEntityType<BlockPlacerBlockEntity>> BLOCK_PLACER = BLOCK_ENTITY_TYPES.register("block_placer",
            () -> new BlockEntityType<>(BlockPlacerBlockEntity::new, ModBlocks.BLOCK_PLACER.get()));
    public static final Supplier<BlockEntityType<VacuumCollectorBlockEntity>> VACUUM_COLLECTOR = BLOCK_ENTITY_TYPES.register("vacuum_collector",
            () -> new BlockEntityType<>(VacuumCollectorBlockEntity::new, ModBlocks.VACUUM_COLLECTOR.get()));
    public static final Supplier<BlockEntityType<ArcQuarryBlockEntity>> ARC_QUARRY = BLOCK_ENTITY_TYPES.register("arc_quarry",
            () -> new BlockEntityType<>(ArcQuarryBlockEntity::new, ModBlocks.ARC_QUARRY.get()));
    public static final Supplier<BlockEntityType<ArcQuarryBoundingBlockEntity>> ARC_QUARRY_BOUNDING = BLOCK_ENTITY_TYPES.register("arc_quarry_bounding",
            () -> new BlockEntityType<>(ArcQuarryBoundingBlockEntity::new, ModBlocks.ARC_QUARRY_BOUNDING.get()));

    // Every casing has one; only the master (the minimum corner) runs.
    public static final Supplier<BlockEntityType<SteamBoilerArrayBlockEntity>> STEAM_BOILER_ARRAY = BLOCK_ENTITY_TYPES.register("steam_boiler_array",
            () -> new BlockEntityType<>(SteamBoilerArrayBlockEntity::new, ModBlocks.STEAM_BOILER_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<SteamTurbineArrayBlockEntity>> STEAM_TURBINE_ARRAY = BLOCK_ENTITY_TYPES.register("steam_turbine_array",
            () -> new BlockEntityType<>(SteamTurbineArrayBlockEntity::new, ModBlocks.STEAM_TURBINE_ARRAY_CASING.get()));
    public static final Supplier<BlockEntityType<GasTurbineArrayBlockEntity>> GAS_TURBINE_ARRAY = BLOCK_ENTITY_TYPES.register("gas_turbine_array",
            () -> new BlockEntityType<>(GasTurbineArrayBlockEntity::new, ModBlocks.GAS_TURBINE_ARRAY_CASING.get()));

    // Every casing has one; only the centre runs.
    public static final Supplier<BlockEntityType<SuperheaterArrayBlockEntity>> SUPERHEATER_ARRAY = BLOCK_ENTITY_TYPES.register("superheater_array",
            () -> new BlockEntityType<>(SuperheaterArrayBlockEntity::new, ModBlocks.SUPERHEATER_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<CondenserArrayBlockEntity>> CONDENSER_ARRAY = BLOCK_ENTITY_TYPES.register("condenser_array",
            () -> new BlockEntityType<>(CondenserArrayBlockEntity::new, ModBlocks.CONDENSER_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<WaterIntakeBlockEntity>> WATER_INTAKE = BLOCK_ENTITY_TYPES.register("water_intake",
            () -> new BlockEntityType<>(WaterIntakeBlockEntity::new, ModBlocks.WATER_INTAKE_CASING.get()));

    // Every casing has one; only the centre's runs.
    public static final Supplier<BlockEntityType<MetalPressingArrayBlockEntity>> METAL_PRESSING_ARRAY = BLOCK_ENTITY_TYPES.register("metal_pressing_array",
            () -> new BlockEntityType<>(MetalPressingArrayBlockEntity::new, ModBlocks.METAL_PRESSING_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<FiberizerBlockEntity>> FIBERIZER = BLOCK_ENTITY_TYPES.register("fiberizer",
            () -> new BlockEntityType<>(FiberizerBlockEntity::new, ModBlocks.FIBERIZER.get()));

    public static final Supplier<BlockEntityType<FuelBurnerBlockEntity>> FUEL_BURNER = BLOCK_ENTITY_TYPES.register("fuel_burner",
            () -> new BlockEntityType<>(FuelBurnerBlockEntity::new, ModBlocks.FUEL_BURNER.get()));

    public static final Supplier<BlockEntityType<InfuserBlockEntity>> INFUSER = BLOCK_ENTITY_TYPES.register("infuser",
            () -> new BlockEntityType<>(InfuserBlockEntity::new, ModBlocks.INFUSER.get()));

    public static final Supplier<BlockEntityType<ElectricEnchanterBlockEntity>> ELECTRIC_ENCHANTER = BLOCK_ENTITY_TYPES.register("electric_enchanter",
            () -> new BlockEntityType<>(ElectricEnchanterBlockEntity::new, ModBlocks.ELECTRIC_ENCHANTER.get()));

    public static final Supplier<BlockEntityType<ThermoelectricPlantBlockEntity>> THERMOELECTRIC_PLANT = BLOCK_ENTITY_TYPES.register("thermoelectric_plant",
            () -> new BlockEntityType<>(ThermoelectricPlantBlockEntity::new, ModBlocks.THERMOELECTRIC_PLANT.get()));

    // Energy and thermal conduits: state only, rendered entirely by their block models.
    public static final Supplier<BlockEntityType<ConduitBlockEntity>> CONDUIT = BLOCK_ENTITY_TYPES.register("conduit",
            () -> new BlockEntityType<>(ConduitBlockEntity::new, conduitBlocks(false)));

    // Item and fluid conduits: glass, with a block entity renderer drawing their contents.
    public static final Supplier<BlockEntityType<ConduitBlockEntity>> TRANSPARENT_CONDUIT = BLOCK_ENTITY_TYPES.register("transparent_conduit",
            () -> new BlockEntityType<>(ConduitBlockEntity::new, conduitBlocks(true)));

    public static final Supplier<BlockEntityType<FluidTankBlockEntity>> FLUID_TANK = BLOCK_ENTITY_TYPES.register("fluid_tank",
            () -> new BlockEntityType<>(FluidTankBlockEntity::new, withBlock(tierBlocks(ModBlocks::fluidTank, ModBlocks.CREATIVE_FLUID_TANK),
                    ModBlocks.CRYOGENIC_TANK)));

    // The Fluid and Gas Reservoirs (one type: the kind comes from the block).
    public static final Supplier<BlockEntityType<ReservoirBlockEntity>> RESERVOIR = BLOCK_ENTITY_TYPES.register("reservoir",
            () -> new BlockEntityType<>(ReservoirBlockEntity::new, ModBlocks.FLUID_RESERVOIR.get(), ModBlocks.GAS_RESERVOIR.get()));
    public static final Supplier<BlockEntityType<ItemReservoirBlockEntity>> ITEM_RESERVOIR = BLOCK_ENTITY_TYPES.register("item_reservoir",
            () -> new BlockEntityType<>(ItemReservoirBlockEntity::new, ModBlocks.ITEM_RESERVOIR.get()));
    public static final Supplier<BlockEntityType<XpDrainBlockEntity>> XP_DRAIN = BLOCK_ENTITY_TYPES.register("xp_drain",
            () -> new BlockEntityType<>(XpDrainBlockEntity::new, ModBlocks.XP_DRAIN.get()));
    public static final Supplier<BlockEntityType<XpShowerBlockEntity>> XP_SHOWER = BLOCK_ENTITY_TYPES.register("xp_shower",
            () -> new BlockEntityType<>(XpShowerBlockEntity::new, ModBlocks.XP_SHOWER.get()));
    public static final Supplier<BlockEntityType<QuantumTunnelBlockEntity>> QUANTUM_TUNNEL = BLOCK_ENTITY_TYPES.register("quantum_tunnel",
            () -> new BlockEntityType<>(QuantumTunnelBlockEntity::new, ModBlocks.QUANTUM_TUNNEL.get()));

    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.logistics.HeatPipeBlockEntity>> HEAT_PIPE =
            BLOCK_ENTITY_TYPES.register("heat_pipe", () -> new BlockEntityType<>(net.zagdrath.arcforge.blockentity.logistics.HeatPipeBlockEntity::new,
                    ModBlocks.HEAT_PIPE.get()));
    public static final Supplier<BlockEntityType<ChunkLoaderBlockEntity>> CHUNK_LOADER = BLOCK_ENTITY_TYPES.register("chunk_loader",
            () -> new BlockEntityType<>(ChunkLoaderBlockEntity::new, ModBlocks.CHUNK_LOADER.get()));
    public static final Supplier<BlockEntityType<WiredMachineLinkBlockEntity>> WIRED_MACHINE_LINK = BLOCK_ENTITY_TYPES.register("wired_machine_link",
            () -> new BlockEntityType<>(WiredMachineLinkBlockEntity::new, ModBlocks.WIRED_MACHINE_LINK.get()));

    public static final Supplier<BlockEntityType<PressurizedCylinderBlockEntity>> PRESSURIZED_CYLINDER = BLOCK_ENTITY_TYPES.register("pressurized_cylinder",
            () -> new BlockEntityType<>(PressurizedCylinderBlockEntity::new, tierBlocks(ModBlocks::pressurizedCylinder, ModBlocks.CREATIVE_PRESSURIZED_CYLINDER)));

    public static final Supplier<BlockEntityType<EnergyCellBlockEntity>> ENERGY_CELL = BLOCK_ENTITY_TYPES.register("energy_cell",
            () -> new BlockEntityType<>(EnergyCellBlockEntity::new, tierBlocks(ModBlocks::energyCell, ModBlocks.CREATIVE_ENERGY_CELL)));

    public static final Supplier<BlockEntityType<HeatCellBlockEntity>> HEAT_CELL = BLOCK_ENTITY_TYPES.register("heat_cell",
            () -> new BlockEntityType<>(HeatCellBlockEntity::new, tierBlocks(ModBlocks::heatCell)));

    public static final Supplier<BlockEntityType<CrateBlockEntity>> CRATE = BLOCK_ENTITY_TYPES.register("crate",
            () -> new BlockEntityType<>(CrateBlockEntity::new, tierBlocks(ModBlocks::crate)));

    public static final Supplier<BlockEntityType<VaultBlockEntity>> VAULT = BLOCK_ENTITY_TYPES.register("vault",
            () -> new BlockEntityType<>(VaultBlockEntity::new, tierBlocks(ModBlocks::vault, ModBlocks.CREATIVE_VAULT)));

    // Every Carbonizer block has one; the structure's master block runs it.
    public static final Supplier<BlockEntityType<CarbonizerBlockEntity>> CARBONIZER = BLOCK_ENTITY_TYPES.register("carbonizer",
            () -> new BlockEntityType<>(CarbonizerBlockEntity::new, ModBlocks.CARBONIZER.get()));

    // On the furnace port only; bricks and walls are plain blocks that find the port.
    public static final Supplier<BlockEntityType<ArcforgeFurnaceBlockEntity>> ARCFORGE_FURNACE = BLOCK_ENTITY_TYPES.register("arcforge_furnace",
            () -> new BlockEntityType<>(ArcforgeFurnaceBlockEntity::new, ModBlocks.ARCFORGE_FURNACE_PORT.get()));

    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity>> ELECTROLYZING_ARRAY =
            BLOCK_ENTITY_TYPES.register("electrolyzing_array", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity::new, ModBlocks.ELECTROLYZING_ARRAY_CASING.get()));
    public static final Supplier<BlockEntityType<net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity>> ARCFORGE_FURNACE_ARRAY =
            BLOCK_ENTITY_TYPES.register("arcforge_furnace_array", () -> new BlockEntityType<>(
                    net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity::new, ModBlocks.ARCFORGE_FURNACE_ARRAY_CASING.get()));

    public static final Supplier<BlockEntityType<DistillationArrayBlockEntity>> DISTILLATION_ARRAY = BLOCK_ENTITY_TYPES.register("distillation_array",
            () -> new BlockEntityType<>(DistillationArrayBlockEntity::new, ModBlocks.DISTILLATION_ARRAY_CONTROLLER.get()));

    public static final Supplier<BlockEntityType<SolarThermalArrayBlockEntity>> SOLAR_THERMAL_ARRAY = BLOCK_ENTITY_TYPES.register("solar_thermal_array",
            () -> new BlockEntityType<>(SolarThermalArrayBlockEntity::new, ModBlocks.SOLAR_THERMAL_ARRAY_CONTROLLER.get()));

    private ModBlockEntityTypes() {}

    private static Block[] tierBlocks(Function<ConduitTier, DeferredBlock<? extends Block>> byTier) {
        return ConduitTier.STANDARD.stream().map(tier -> byTier.apply(tier).get()).toArray(Block[]::new);
    }

    // Every tier's block, then the creative one.
    private static Block[] tierBlocks(Function<ConduitTier, DeferredBlock<? extends Block>> byTier, DeferredBlock<? extends Block> creative) {
        Block[] tiers = tierBlocks(byTier);
        Block[] all = Arrays.copyOf(tiers, tiers.length + 1);
        all[tiers.length] = creative.get();
        return all;
    }

    // The blocks, and one more.
    private static Block[] withBlock(Block[] blocks, DeferredBlock<? extends Block> extra) {
        Block[] all = Arrays.copyOf(blocks, blocks.length + 1);
        all[blocks.length] = extra.get();
        return all;
    }

    private static Block[] conduitBlocks(boolean transparent) {
        return ModBlocks.allConduits().stream()
                .map(DeferredBlock::get)
                .filter(block -> block.getConduitType().isTransparent() == transparent)
                .toArray(Block[]::new);
    }

    public static void register(IEventBus modEventBus) {
        // Removed in 2.0: a saved Steam Boiler or Steam Turbine loads into the array casing it became.
        BLOCK_ENTITY_TYPES.addAlias(Identifier.fromNamespaceAndPath(Arcforge.MODID, "steam_boiler"), Identifier.fromNamespaceAndPath(Arcforge.MODID, "steam_boiler_array"));
        BLOCK_ENTITY_TYPES.addAlias(Identifier.fromNamespaceAndPath(Arcforge.MODID, "steam_turbine"), Identifier.fromNamespaceAndPath(Arcforge.MODID, "steam_turbine_array"));
        // The Evaporation Pond's Outlet became the Thermal Evaporator Controller; its old contents are dropped on load.
        BLOCK_ENTITY_TYPES.addAlias(Identifier.fromNamespaceAndPath(Arcforge.MODID, "evaporation_pond"), Identifier.fromNamespaceAndPath(Arcforge.MODID, "thermal_evaporator"));
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
