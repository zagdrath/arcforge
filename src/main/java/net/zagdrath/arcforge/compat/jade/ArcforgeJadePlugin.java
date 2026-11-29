/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.compat.jade;

import java.util.List;

import net.minecraft.world.level.block.Block;
import net.zagdrath.arcforge.block.conduit.ConduitBlock;
import net.zagdrath.arcforge.block.machine.ArcMelterBlock;
import net.zagdrath.arcforge.block.machine.ChemicalReactorBlock;
import net.zagdrath.arcforge.block.machine.ElectrolyzerBlock;
import net.zagdrath.arcforge.blockentity.machine.ArcQuarryBoundingBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcQuarryBlockEntity;
import net.zagdrath.arcforge.block.machine.ArcQuarryBoundingBlock;
import net.zagdrath.arcforge.block.machine.ArcQuarryBlock;
import net.zagdrath.arcforge.block.machine.VacuumCollectorBlock;
import net.zagdrath.arcforge.block.machine.BlockPlacerBlock;
import net.zagdrath.arcforge.block.machine.BlockBreakerBlock;
import net.zagdrath.arcforge.block.machine.AssemblerBlock;
import net.zagdrath.arcforge.block.multiblock.DistillationArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.PressureGlassBlock;
import net.zagdrath.arcforge.block.storage.VaultBlock;
import net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ArcMelterBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ChemicalReactorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.ElectrolyzerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.VacuumCollectorBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.BlockPlacerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.BlockBreakerBlockEntity;
import net.zagdrath.arcforge.blockentity.machine.AssemblerBlockEntity;
import net.zagdrath.arcforge.block.multiblock.ArcforgeFurnacePortBlock;
import net.zagdrath.arcforge.block.multiblock.CondenserArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.GasTurbineArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.SteamTurbineArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.SuperheaterArrayCasingBlock;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.CondenserArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SuperheaterArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.storage.VaultBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

// Jade support (only loaded when Jade is installed): formed multiblocks are named as the machine, and every block of one
// shows what its controller shows (JadeMultiblockParity checks this for every blueprint); heat is shown for everything
// that holds it, conduits show what their network carries, and an Arc Melter or
// Chemical Reactor what it is making. Loam Farmland shows its nutrients and a Compost Bin how full it is. Looking
// through a Pressure Glass window shows the same as looking at its array's casings. Conduits are named after their
// pick-block item (the Conduit Facade looked at), which Jade only does for blocks marked to pick.
@WailaPlugin
public class ArcforgeJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        for (net.zagdrath.arcforge.conduit.ConduitTier tier : net.zagdrath.arcforge.conduit.ConduitTier.values()) {
            for (net.zagdrath.arcforge.conduit.ConduitType type : net.zagdrath.arcforge.conduit.ConduitType.values()) {
                if (tier.hasConduit(type)) {
                    registration.blockOperations().pick(net.zagdrath.arcforge.registry.ModBlocks.conduit(type, tier).getKey());
                }
            }
        }
        // Any block: anything holding heat, and every block of a formed multiblock (its controller's).
        registration.registerBlockDataProvider(HeatProvider.INSTANCE, Block.class);
        registration.registerBlockDataProvider(OutputLimitProvider.INSTANCE, Block.class);
        // Owner and security of any owned block, or any part of an owned structure (glass included).
        registration.registerBlockDataProvider(SecurityProvider.INSTANCE, Block.class);
        registration.registerEnergyStorage(ConduitProviders.Energy.INSTANCE, ConduitBlockEntity.class);
        registration.registerFluidStorage(ConduitProviders.Fluid.INSTANCE, ConduitBlockEntity.class);
        registration.registerItemStorage(ConduitProviders.Items.INSTANCE, ConduitBlockEntity.class);
        registration.registerItemStorage(VaultProviders.HideItems.INSTANCE, VaultBlockEntity.class);
        registration.registerBlockDataProvider(ArcMelterProvider.INSTANCE, ArcMelterBlockEntity.class);
        registration.registerBlockDataProvider(ChemicalReactorProvider.INSTANCE, ChemicalReactorBlockEntity.class);
        registration.registerBlockDataProvider(ChemistryProviders.ReactorArray.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.ChemicalReactorArrayBlockEntity.class);
        registration.registerBlockDataProvider(ChemistryProviders.Enchanter.INSTANCE, net.zagdrath.arcforge.blockentity.machine.ElectricEnchanterBlockEntity.class);
        registration.registerBlockDataProvider(ElectrolyzerProvider.INSTANCE, ElectrolyzerBlockEntity.class);
        registration.registerBlockDataProvider(AutomationProvider.INSTANCE, AssemblerBlockEntity.class);
        registration.registerBlockDataProvider(AutomationProvider.INSTANCE, BlockBreakerBlockEntity.class);
        registration.registerBlockDataProvider(AutomationProvider.INSTANCE, BlockPlacerBlockEntity.class);
        registration.registerBlockDataProvider(AutomationProvider.INSTANCE, VacuumCollectorBlockEntity.class);
        registration.registerBlockDataProvider(ArcQuarryProvider.INSTANCE, ArcQuarryBlockEntity.class);
        registration.registerBlockDataProvider(ArcQuarryProvider.INSTANCE, ArcQuarryBoundingBlockEntity.class);
        registration.registerBlockDataProvider(ArcforgeFurnaceProvider.INSTANCE, ArcforgeFurnaceBlockEntity.class);
        registration.registerBlockDataProvider(ArcforgeFurnaceProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceBricksBlock.class);
        registration.registerBlockDataProvider(ArcforgeFurnaceProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceBrickWallBlock.class);
        // Any casing: the cube arrays' casings each have a block entity; a turbine's glass doesn't.
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, SuperheaterArrayBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, CondenserArrayBlockEntity.class);
        registration.registerBlockDataProvider(WaterIntakeProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.WaterIntakeBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, SteamTurbineArrayBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.NuclearSteamTurbineBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.HeliumGasTurbineBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.SteamBoilerArrayBlockEntity.class);
        registration.registerBlockDataProvider(GasTurbineProvider.INSTANCE, GasTurbineArrayBlockEntity.class);
        registration.registerBlockDataProvider(ArcforgeFurnaceArrayProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity.class);
        registration.registerBlockDataProvider(ElectrolyzingArrayProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity.class);
        registration.registerBlockDataProvider(MeterProviders.Meter.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.MeterBlockEntity.class);
        registration.registerBlockDataProvider(MeterProviders.Chargepad.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.ChargepadBlockEntity.class);
        registration.registerBlockDataProvider(MeterProviders.MercuryLamp.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.MercuryVapourLampBlockEntity.class);
        registration.registerBlockDataProvider(FarmingProviders.RusticMachine.INSTANCE, net.zagdrath.arcforge.blockentity.farming.FarmMachineBlockEntity.class);
        registration.registerBlockDataProvider(FarmingProviders.RusticMachine.INSTANCE, net.zagdrath.arcforge.blockentity.farming.FertilizerSpreaderBlockEntity.class);
        registration.registerBlockDataProvider(FarmingProviders.RusticMachine.INSTANCE, net.zagdrath.arcforge.blockentity.farming.CopperSprinklerBlockEntity.class);
        registration.registerBlockDataProvider(FarmingProviders.RusticMachine.INSTANCE, net.zagdrath.arcforge.blockentity.farming.ResinTapBlockEntity.class);
        for (Class<? extends net.minecraft.world.level.block.entity.BlockEntity> type : List.of(
                net.zagdrath.arcforge.blockentity.farming.MillstoneBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.MillBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.OilPressBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.SeedExtractorBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.ElectricComposterBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.GrainDryerBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.VulcanizerBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.FermenterBlockEntity.class)) {
            registration.registerBlockDataProvider(FarmProcessingProvider.INSTANCE, type);
        }
        // Farm chemistry: the Air Separator, the Haber Reactor, and the Biogas Digester's controller and casings.
        registration.registerBlockDataProvider(FarmChemistryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.AirSeparatorBlockEntity.class);
        registration.registerBlockDataProvider(FarmChemistryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.HaberReactorBlockEntity.class);
        registration.registerBlockDataProvider(FarmChemistryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.BiogasDigesterBlockEntity.class);
        registration.registerBlockDataProvider(FarmChemistryProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.DigesterCasingBlock.class);
        // The Greenhouse Array: its climate, speed and beds from any part; a bed's crop.
        registration.registerBlockDataProvider(GreenhouseProvider.INSTANCE, net.zagdrath.arcforge.blockentity.farming.GreenhouseBlockEntity.class);
        registration.registerBlockDataProvider(GreenhouseProvider.INSTANCE, net.zagdrath.arcforge.blockentity.farming.PlantingBedBlockEntity.class);
        registration.registerBlockDataProvider(GreenhouseProvider.INSTANCE, net.zagdrath.arcforge.block.farming.greenhouse.GreenhouseFrameBlock.class);
        registration.registerBlockDataProvider(GreenhouseProvider.INSTANCE, net.zagdrath.arcforge.block.farming.greenhouse.GrowLampBlock.class);
        registration.registerBlockDataProvider(GreenhouseProvider.INSTANCE, PressureGlassBlock.class);
        // Automated farms: what's growing, how fast, the fertilizer left. Crude oil: the Oil Derrick, the Pumpjack and
        // the Well Head, and the Distillation Array (from any of their blocks).
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.OilDerrickBlockEntity.class);
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.PumpjackBlockEntity.class);
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.DistillationArrayBlockEntity.class);
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.OilfieldCasingBlock.class);
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.WellHeadBlock.class);
        registration.registerBlockDataProvider(ConduitProviders.NetworkTier.INSTANCE, ConduitBlock.class);
        registration.registerBlockDataProvider(OilfieldProvider.INSTANCE, DistillationArrayCasingBlock.class);
        // The refinery's downstream units: the single-block machines, the Cracking Unit, Steam Cracker and Diesel
        // Generator (through any of their blocks), the Flare Stack and the Gas Wellhead.
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.RefiningMachineBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.FlareStackBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.GasWellheadBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.CrackingUnitBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.DieselGeneratorBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.SteamCrackerBlockEntity.class);
        registration.registerBlockDataProvider(RefineryProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.OilfieldCasingBlock.class);
        registration.registerBlockDataProvider(ThermalEvaporatorProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.ThermalEvaporatorBlockEntity.class);
        registration.registerBlockDataProvider(ThermalEvaporatorProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.ThermalEvaporatorCasingBlock.class);
        registration.registerBlockDataProvider(ThermalEvaporatorProvider.INSTANCE, PressureGlassBlock.class);
        // The Firebox Array: its fire, fuel and heat from any part.
        registration.registerBlockDataProvider(FireboxArrayProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.FireboxArrayBlockEntity.class);
        registration.registerBlockDataProvider(FireboxArrayProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.FireboxArrayCasingBlock.class);
        registration.registerBlockDataProvider(FireboxArrayProvider.INSTANCE, PressureGlassBlock.class);
        // The Battery Array: its energy, rates and parts from any block of it; a loose cell's own energy.
        registration.registerBlockDataProvider(NuclearProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.CentrifugeCascadeBlockEntity.class);
        registration.registerBlockDataProvider(NuclearProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.CentrifugeCascadeCasingBlock.class);
        registration.registerBlockDataProvider(NuclearProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.GasCentrifugeBlock.class);
        registration.registerBlockDataProvider(NuclearProvider.INSTANCE, net.zagdrath.arcforge.blockentity.storage.PressurizedCylinderBlockEntity.class);
        // The Fission Reactor, the Steam Generator and the Heavy Water Tower, from any block of them.
        registration.registerBlockDataProvider(VesselProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.VesselControllerBlockEntity.class);
        registration.registerBlockDataProvider(VesselProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.VesselCasingBlock.class);
        registration.registerBlockDataProvider(VesselProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.VesselGlassBlock.class);
        registration.registerBlockDataProvider(VesselProvider.INSTANCE, net.zagdrath.arcforge.block.nuclear.VesselInteriorBlock.class);
        // The fusion tier: the reactor from any block of it, its modules, and its single-block machines.
        for (Class<?> type : List.of(net.zagdrath.arcforge.blockentity.fusion.FusionReactorBlockEntity.class,
                net.zagdrath.arcforge.block.fusion.TokamakPartBlock.class, net.zagdrath.arcforge.block.multiblock.VesselGlassBlock.class,
                net.zagdrath.arcforge.blockentity.fusion.FusionModuleBlockEntity.class,
                net.zagdrath.arcforge.blockentity.fusion.LithiumIsotopeSeparatorBlockEntity.class,
                net.zagdrath.arcforge.blockentity.fusion.TritiumExtractionUnitBlockEntity.class,
                net.zagdrath.arcforge.blockentity.fusion.RemoteHandlingArmBlockEntity.class)) {
            registration.registerBlockDataProvider(FusionProvider.INSTANCE, type);
        }
        // The containment, safety, spent fuel and waste blocks.
        for (Class<?> type : List.of(net.zagdrath.arcforge.blockentity.nuclear.NuclearBlockEntity.class, net.zagdrath.arcforge.block.nuclear.CoriumBlock.class,
                net.zagdrath.arcforge.block.nuclear.FalloutBlock.class, net.zagdrath.arcforge.block.nuclear.ContainmentBlock.class,
                net.zagdrath.arcforge.block.nuclear.ContainmentDomeBlock.class, net.zagdrath.arcforge.block.nuclear.AirlockBlock.class,
                net.zagdrath.arcforge.block.nuclear.EquipmentHatchBlock.class, net.zagdrath.arcforge.block.nuclear.PenetrationBlock.class)) {
            registration.registerBlockDataProvider(NuclearSafetyProvider.INSTANCE, type);
        }
        registration.registerBlockDataProvider(BatteryArrayProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.BatteryArrayBlockEntity.class);
        registration.registerBlockDataProvider(BatteryArrayProvider.INSTANCE, net.zagdrath.arcforge.blockentity.multiblock.LithiumCellBlockEntity.class);
        registration.registerBlockDataProvider(BatteryArrayProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.BatteryArrayCasingBlock.class);
        registration.registerBlockDataProvider(BatteryArrayProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.PowerRegulatorBlock.class);
        registration.registerBlockDataProvider(BatteryArrayProvider.INSTANCE, PressureGlassBlock.class);
        // The Sifter and the Diamond Press.
        registration.registerBlockDataProvider(MineralsProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.SifterBlockEntity.class);
        registration.registerBlockDataProvider(MineralsProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.DiamondPressBlockEntity.class);
        // Carbon capture: the three machines, and the burners' flue gas.
        for (Class<? extends net.minecraft.world.level.block.entity.BlockEntity> type : List.of(
                net.zagdrath.arcforge.blockentity.machine.CarbonReclaimerBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.GasifierBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.FischerTropschReactorBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.CombustionPlantBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.FireboxBlockEntity.class,
                net.zagdrath.arcforge.blockentity.machine.FuelBurnerBlockEntity.class,
                net.zagdrath.arcforge.blockentity.multiblock.FireboxArrayBlockEntity.class,
                GasTurbineArrayBlockEntity.class)) {
            registration.registerBlockDataProvider(CarbonCaptureProvider.INSTANCE, type);
        }
        registration.registerBlockDataProvider(CarbonCaptureProvider.INSTANCE, net.zagdrath.arcforge.block.multiblock.FireboxArrayCasingBlock.class);
        registration.registerBlockDataProvider(CarbonCaptureProvider.INSTANCE, PressureGlassBlock.class);
        // Renewable coal: the Tree Cutter and the Hydrothermal Carbonizer.
        registration.registerBlockDataProvider(RenewableCoalProvider.INSTANCE, net.zagdrath.arcforge.blockentity.machine.TreeCutterBlockEntity.class);
        registration.registerBlockDataProvider(RenewableCoalProvider.INSTANCE,
                net.zagdrath.arcforge.blockentity.machine.HydrothermalCarbonizerBlockEntity.class);
        registration.registerBlockDataProvider(ClocheProvider.INSTANCE, net.zagdrath.arcforge.blockentity.farming.GlassClocheBlockEntity.class);
        registration.registerBlockDataProvider(ClocheProvider.INSTANCE, net.zagdrath.arcforge.blockentity.farming.GrowChamberBlockEntity.class);
        registration.registerBlockDataProvider(ClocheProvider.INSTANCE, net.zagdrath.arcforge.blockentity.farming.HydroponicCellBlockEntity.class);
        registration.registerBlockDataProvider(GasTurbineProvider.INSTANCE, PressureGlassBlock.class);
        registration.registerBlockDataProvider(SteamCycleProvider.INSTANCE, PressureGlassBlock.class);
        // Every block of a formed multiblock (casings, glass, bricks, cells, what's inside a vessel) shows its controller's
        // fluids, FE and items; anything else falls through to Jade's own.
        registration.registerFluidStorage(WindowProviders.Fluid.INSTANCE, Block.class);
        registration.registerEnergyStorage(WindowProviders.Energy.INSTANCE, Block.class);
        registration.registerItemStorage(WindowProviders.Items.INSTANCE, Block.class);
        // Reservoirs, Liquid Experience, the Quantum Tunnel and the Chunk Loader.
        registration.registerBlockDataProvider(LogisticsProviders.Reservoir.INSTANCE, net.zagdrath.arcforge.blockentity.storage.ReservoirBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.ItemReservoir.INSTANCE, net.zagdrath.arcforge.blockentity.storage.ItemReservoirBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.HeatPipe.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.HeatPipeBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.XpDrain.INSTANCE, net.zagdrath.arcforge.blockentity.experience.XpDrainBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.Experience.INSTANCE, net.zagdrath.arcforge.blockentity.experience.XpShowerBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.Experience.INSTANCE, VacuumCollectorBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.QuantumTunnel.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.QuantumTunnelBlockEntity.class);
        registration.registerBlockDataProvider(LogisticsProviders.ChunkLoader.INSTANCE, net.zagdrath.arcforge.blockentity.logistics.ChunkLoaderBlockEntity.class);
        registration.registerBlockDataProvider(RedstoneLinkProvider.INSTANCE, net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity.class);
        // The machine end of a Wired Machine Link (any block of a linked machine or multiblock).
        registration.registerBlockDataProvider(MachineLinkProviders.Port.INSTANCE, Block.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(MultiblockNameProvider.INSTANCE, Block.class);
        registration.registerBlockComponent(OutputLimitProvider.Client.INSTANCE, Block.class);
        registration.registerBlockComponent(SecurityProvider.Client.INSTANCE, Block.class);
        registration.registerBlockComponent(HeatProvider.Client.INSTANCE, Block.class);
        registration.registerBlockComponent(ConduitProviders.Info.INSTANCE, ConduitBlock.class);
        registration.registerBlockComponent(ConduitProviders.Filters.INSTANCE, ConduitBlock.class);
        registration.registerBlockComponent(VaultProviders.Info.INSTANCE, VaultBlock.class);
        registration.registerBlockComponent(ArcMelterProvider.Client.INSTANCE, ArcMelterBlock.class);
        registration.registerBlockComponent(ChemicalReactorProvider.Client.INSTANCE, ChemicalReactorBlock.class);
        registration.registerBlockComponent(ChemistryProviders.ReactorArray.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.ChemicalReactorArrayCasingBlock.class);
        registration.registerBlockComponent(ChemistryProviders.Enchanter.Client.INSTANCE, net.zagdrath.arcforge.block.machine.ElectricEnchanterBlock.class);
        registration.registerBlockComponent(ElectrolyzerProvider.Client.INSTANCE, ElectrolyzerBlock.class);
        registration.registerBlockComponent(AutomationProvider.Client.INSTANCE, AssemblerBlock.class);
        registration.registerBlockComponent(AutomationProvider.Client.INSTANCE, BlockBreakerBlock.class);
        registration.registerBlockComponent(AutomationProvider.Client.INSTANCE, BlockPlacerBlock.class);
        registration.registerBlockComponent(AutomationProvider.Client.INSTANCE, VacuumCollectorBlock.class);
        registration.registerBlockComponent(ArcQuarryProvider.Client.INSTANCE, ArcQuarryBlock.class);
        registration.registerBlockComponent(ArcQuarryProvider.Client.INSTANCE, ArcQuarryBoundingBlock.class);
        registration.registerBlockComponent(ArcforgeFurnaceProvider.Client.INSTANCE, ArcforgeFurnacePortBlock.class);
        registration.registerBlockComponent(ArcforgeFurnaceProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceBricksBlock.class);
        registration.registerBlockComponent(ArcforgeFurnaceProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceBrickWallBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, SuperheaterArrayCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, CondenserArrayCasingBlock.class);
        registration.registerBlockComponent(WaterIntakeProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.WaterIntakeCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, SteamTurbineArrayCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.NuclearTurbineCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.HeliumTurbineCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.HrsgCasingBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.SteamBoilerArrayCasingBlock.class);
        registration.registerBlockComponent(GasTurbineProvider.Client.INSTANCE, GasTurbineArrayCasingBlock.class);
        registration.registerBlockComponent(ArcforgeFurnaceArrayProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.ArcforgeFurnaceArrayCasingBlock.class);
        registration.registerBlockComponent(ElectrolyzingArrayProvider.Client.INSTANCE, net.zagdrath.arcforge.block.multiblock.ElectrolyzingArrayCasingBlock.class);
        registration.registerBlockComponent(MeterProviders.Meter.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.MeterBlock.class);
        registration.registerBlockComponent(MeterProviders.Chargepad.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.ChargepadBlock.class);
        registration.registerBlockComponent(MeterProviders.MercuryLamp.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.MercuryVapourLampBlock.class);
        registration.registerBlockComponent(GasTurbineProvider.Client.INSTANCE, PressureGlassBlock.class);
        registration.registerBlockComponent(SteamCycleProvider.Client.INSTANCE, PressureGlassBlock.class);
        // Farming: read from the block state on the client.
        registration.registerBlockComponent(FarmingProviders.LoamFarmland.INSTANCE, net.zagdrath.arcforge.block.farming.LoamFarmlandBlock.class);
        registration.registerBlockComponent(FarmingProviders.Rotation.INSTANCE, net.minecraft.world.level.block.CropBlock.class);
        registration.registerBlockComponent(FarmingProviders.Rotation.INSTANCE, net.zagdrath.arcforge.block.farming.TrellisBlock.class);
        registration.registerBlockComponent(FarmingProviders.CompostBin.INSTANCE, net.zagdrath.arcforge.block.farming.CompostBinBlock.class);
        registration.registerBlockComponent(FarmingProviders.Trellis.INSTANCE, net.zagdrath.arcforge.block.farming.TrellisBlock.class);
        registration.registerBlockComponent(FarmingProviders.Scarecrow.INSTANCE, net.zagdrath.arcforge.block.farming.ScarecrowBlock.class);
        registration.registerBlockComponent(FarmingProviders.RusticMachine.Client.INSTANCE, net.zagdrath.arcforge.block.farming.FarmMachineBlock.class);
        registration.registerBlockComponent(FarmingProviders.RusticMachine.Client.INSTANCE, net.zagdrath.arcforge.block.farming.FertilizerSpreaderBlock.class);
        registration.registerBlockComponent(FarmingProviders.RusticMachine.Client.INSTANCE, net.zagdrath.arcforge.block.farming.CopperSprinklerBlock.class);
        registration.registerBlockComponent(FarmingProviders.RusticMachine.Client.INSTANCE, net.zagdrath.arcforge.block.farming.ResinTapBlock.class);
        for (Class<? extends Block> type : List.of(
                net.zagdrath.arcforge.block.farming.MillstoneBlock.class,
                net.zagdrath.arcforge.block.machine.MillBlock.class,
                net.zagdrath.arcforge.block.machine.OilPressBlock.class,
                net.zagdrath.arcforge.block.machine.SeedExtractorBlock.class,
                net.zagdrath.arcforge.block.machine.ElectricComposterBlock.class,
                net.zagdrath.arcforge.block.machine.GrainDryerBlock.class,
                net.zagdrath.arcforge.block.machine.VulcanizerBlock.class,
                net.zagdrath.arcforge.block.machine.FermenterBlock.class)) {
            registration.registerBlockComponent(FarmProcessingProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(
                net.zagdrath.arcforge.block.machine.AirSeparatorBlock.class,
                net.zagdrath.arcforge.block.machine.HaberReactorBlock.class,
                net.zagdrath.arcforge.block.multiblock.BiogasDigesterControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.DigesterCasingBlock.class)) {
            registration.registerBlockComponent(FarmChemistryProvider.Client.INSTANCE, type);
        }
        registration.registerBlockComponent(ClocheProvider.Client.INSTANCE, net.zagdrath.arcforge.block.farming.ClocheBlock.class);
        registration.registerBlockComponent(MineralsProvider.Client.INSTANCE, net.zagdrath.arcforge.block.machine.SifterBlock.class);
        registration.registerBlockComponent(MineralsProvider.Client.INSTANCE, net.zagdrath.arcforge.block.machine.DiamondPressBlock.class);
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.machine.CarbonReclaimerBlock.class,
                net.zagdrath.arcforge.block.machine.GasifierBlock.class, net.zagdrath.arcforge.block.machine.FischerTropschReactorBlock.class,
                net.zagdrath.arcforge.block.machine.CombustionPlantBlock.class, net.zagdrath.arcforge.block.machine.FireboxBlock.class,
                net.zagdrath.arcforge.block.machine.FuelBurnerBlock.class, net.zagdrath.arcforge.block.multiblock.FireboxArrayControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.FireboxArrayCasingBlock.class, GasTurbineArrayCasingBlock.class, PressureGlassBlock.class)) {
            registration.registerBlockComponent(CarbonCaptureProvider.Client.INSTANCE, type);
        }
        registration.registerBlockComponent(RenewableCoalProvider.Client.INSTANCE, net.zagdrath.arcforge.block.machine.TreeCutterBlock.class);
        registration.registerBlockComponent(RenewableCoalProvider.Client.INSTANCE, net.zagdrath.arcforge.block.machine.HydrothermalCarbonizerBlock.class);
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.BatteryArrayControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.BatteryArrayCasingBlock.class, net.zagdrath.arcforge.block.multiblock.LithiumCellBlock.class,
                net.zagdrath.arcforge.block.multiblock.PowerRegulatorBlock.class, PressureGlassBlock.class)) {
            registration.registerBlockComponent(BatteryArrayProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.CentrifugeCascadeControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.CentrifugeCascadeCasingBlock.class, net.zagdrath.arcforge.block.multiblock.GasCentrifugeBlock.class,
                net.zagdrath.arcforge.block.storage.PressurizedCylinderBlock.class)) {
            registration.registerBlockComponent(NuclearProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.VesselControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.VesselCasingBlock.class, net.zagdrath.arcforge.block.multiblock.VesselGlassBlock.class,
                net.zagdrath.arcforge.block.nuclear.VesselInteriorBlock.class)) {
            registration.registerBlockComponent(VesselProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.fusion.FusionReactorControllerBlock.class,
                net.zagdrath.arcforge.block.fusion.TokamakPartBlock.class, net.zagdrath.arcforge.block.multiblock.VesselGlassBlock.class,
                net.zagdrath.arcforge.block.fusion.FusionModuleBlock.class, net.zagdrath.arcforge.block.fusion.LithiumIsotopeSeparatorBlock.class,
                net.zagdrath.arcforge.block.fusion.TritiumExtractionUnitBlock.class, net.zagdrath.arcforge.block.fusion.RemoteHandlingArmBlock.class)) {
            registration.registerBlockComponent(FusionProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.nuclear.NuclearEntityBlock.class, net.zagdrath.arcforge.block.nuclear.CoriumBlock.class,
                net.zagdrath.arcforge.block.nuclear.FalloutBlock.class, net.zagdrath.arcforge.block.nuclear.ContainmentBlock.class,
                net.zagdrath.arcforge.block.nuclear.ContainmentDomeBlock.class, net.zagdrath.arcforge.block.nuclear.AirlockBlock.class,
                net.zagdrath.arcforge.block.nuclear.EquipmentHatchBlock.class, net.zagdrath.arcforge.block.nuclear.PenetrationBlock.class)) {
            registration.registerBlockComponent(NuclearSafetyProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.FireboxArrayControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.FireboxArrayCasingBlock.class, PressureGlassBlock.class)) {
            registration.registerBlockComponent(FireboxArrayProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.OilfieldControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.OilfieldCasingBlock.class, net.zagdrath.arcforge.block.multiblock.WellHeadBlock.class,
                net.zagdrath.arcforge.block.multiblock.DistillationArrayControllerBlock.class, DistillationArrayCasingBlock.class)) {
            registration.registerBlockComponent(OilfieldProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.machine.RefiningMachineBlock.class,
                net.zagdrath.arcforge.block.machine.FlareStackBlock.class, net.zagdrath.arcforge.block.multiblock.OilfieldControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.OilfieldCasingBlock.class, net.zagdrath.arcforge.block.machine.GasWellheadBlock.class)) {
            registration.registerBlockComponent(RefineryProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(net.zagdrath.arcforge.block.multiblock.ThermalEvaporatorControllerBlock.class,
                net.zagdrath.arcforge.block.multiblock.ThermalEvaporatorCasingBlock.class, PressureGlassBlock.class)) {
            registration.registerBlockComponent(ThermalEvaporatorProvider.Client.INSTANCE, type);
        }
        for (Class<? extends Block> type : List.of(
                net.zagdrath.arcforge.block.farming.greenhouse.GreenhouseControllerBlock.class,
                net.zagdrath.arcforge.block.farming.greenhouse.GreenhouseFrameBlock.class,
                net.zagdrath.arcforge.block.farming.greenhouse.PlantingBedBlock.class,
                net.zagdrath.arcforge.block.farming.greenhouse.GrowLampBlock.class,
                PressureGlassBlock.class)) {
            registration.registerBlockComponent(GreenhouseProvider.Client.INSTANCE, type);
        }
        registration.registerBlockComponent(LogisticsProviders.Reservoir.Client.INSTANCE, net.zagdrath.arcforge.block.storage.ReservoirBlock.class);
        registration.registerBlockComponent(LogisticsProviders.ItemReservoir.Client.INSTANCE, net.zagdrath.arcforge.block.storage.ItemReservoirBlock.class);
        registration.registerBlockComponent(LogisticsProviders.HeatPipe.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.HeatPipeBlock.class);
        registration.registerBlockComponent(LogisticsProviders.XpDrain.Client.INSTANCE, net.zagdrath.arcforge.block.experience.XpDrainBlock.class);
        registration.registerBlockComponent(LogisticsProviders.Experience.Client.INSTANCE, net.zagdrath.arcforge.block.experience.XpShowerBlock.class);
        registration.registerBlockComponent(LogisticsProviders.Experience.Client.INSTANCE, VacuumCollectorBlock.class);
        registration.registerBlockComponent(LogisticsProviders.QuantumTunnel.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.QuantumTunnelBlock.class);
        registration.registerBlockComponent(LogisticsProviders.ChunkLoader.Client.INSTANCE, net.zagdrath.arcforge.block.logistics.ChunkLoaderBlock.class);
        registration.registerBlockComponent(MachineLinkProviders.Link.INSTANCE, net.zagdrath.arcforge.block.logistics.WiredMachineLinkBlock.class);
        registration.registerBlockComponent(RedstoneLinkProvider.Client.INSTANCE, net.zagdrath.arcforge.block.redstone.RedstoneLinkBlock.class);
        registration.registerBlockComponent(MachineLinkProviders.Port.Client.INSTANCE, Block.class);
        registration.registerEnergyStorageClient(ConduitProviders.Energy.INSTANCE);
        registration.registerFluidStorageClient(ConduitProviders.Fluid.INSTANCE);
        registration.registerItemStorageClient(ConduitProviders.Items.INSTANCE);
        registration.registerItemStorageClient(VaultProviders.HideItems.INSTANCE);
        registration.registerFluidStorageClient(WindowProviders.Fluid.INSTANCE);
        registration.registerEnergyStorageClient(WindowProviders.Energy.INSTANCE);
        registration.registerItemStorageClient(WindowProviders.Items.INSTANCE);
    }
}
