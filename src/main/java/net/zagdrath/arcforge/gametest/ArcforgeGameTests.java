/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.gametest;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.machine.GeothermalPlantBlockEntity;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.machine.config.RelativeSide;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.machine.GeothermalPlantMenu;
import net.zagdrath.arcforge.registry.ModBlocks;

// In-game tests, run with `gradlew runGameTestServer` or `/test runall` in a dev client.
public final class ArcforgeGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Arcforge.MODID);

    private static final String REDSTONE_BUTTONS = "redstone_buttons";
    private static final String SIDE_CONFIG_BUTTONS = "side_config_buttons";

    // Every test, by name. All run in the same batch on an empty structure with room around it.
    private static final java.util.Map<String, Consumer<GameTestHelper>> TESTS = new java.util.LinkedHashMap<>();
    // Tests that wait on full machine cycles (a Carbonizer chamber, heating the Arcforge Furnace) get longer to finish.
    // Builds every multiblock in turn, so it gets the room of the large tests and the time for all of them.
    private static final String JADE_PARITY = "jade_multiblock_parity";
    private static final java.util.Map<String, Consumer<GameTestHelper>> LONG_TESTS = new java.util.LinkedHashMap<>();
    // Solar Thermal Array tests set the time of day and the weather, which are the whole level's: each runs
    // in its own batch (its own environment), one after another, under open sky.
    private static final java.util.Map<String, Consumer<GameTestHelper>> SOLAR_TESTS = new java.util.LinkedHashMap<>();
    // Oil tests put deposits under whole chunks (and the oil they take is the server's), so a neighbouring test's chunk
    // could share one: each runs in its own batch, one after another.
    private static final java.util.Map<String, Consumer<GameTestHelper>> OIL_TESTS = new java.util.LinkedHashMap<>();
    // Radiation tests measure the dose rate from what's round them (radiation.sourceRadius, 16 blocks), so another
    // test's radioactive blocks mustn't be near: each gets the oil tests' wide padding.
    private static final java.util.Map<String, Consumer<GameTestHelper>> RADIATION_TESTS = new java.util.LinkedHashMap<>();
    // Tests that fail now and then for reasons outside what they test. They run and report as usual but aren't
    // required, so they can't fail a run (or a release) at random. (Retrying doesn't help: the test server
    // reports before a retry finishes.) Fix them and move them back to TESTS.
    // creosote_moves: the armor stand sometimes never moves at all; not yet understood.
    private static final java.util.Map<String, Consumer<GameTestHelper>> FLAKY_TESTS = new java.util.LinkedHashMap<>();
    // Tests that build a structure longer than the usual test area's padding (the Nuclear Steam Turbine): each gets room
    // of its own, as the oil tests do.
    private static final java.util.Map<String, Consumer<GameTestHelper>> LARGE_TESTS = new java.util.LinkedHashMap<>();

    static {
        TESTS.put(REDSTONE_BUTTONS, ArcforgeGameTests::redstoneButtons);
        TESTS.put(SIDE_CONFIG_BUTTONS, ArcforgeGameTests::sideConfigButtons);
        TESTS.put("conduit_energy_transfer", ConduitGameTests::energyTransfer);
        TESTS.put("conduit_item_transfer", ConduitGameTests::itemTransfer);
        TESTS.put("conduit_item_pulls_across_slots", ConduitGameTests::itemPullsAcrossSlots);
        TESTS.put("conduit_fluid_transfer", ConduitGameTests::fluidTransfer);
        TESTS.put("conduit_fluid_short_run_rate", ConduitGameTests::fluidShortRunRate);
        TESTS.put("conduit_fluid_split", ConduitGameTests::fluidSplit);
        TESTS.put("conduit_energy_balance", ConduitGameTests::energyBalance);
        TESTS.put("conduit_energy_full_sink_resumes", ConduitGameTests::energyFullSinkResumes);
        TESTS.put("conduit_fluid_balance", ConduitGameTests::fluidBalance);
        TESTS.put("conduit_auto_connect", ConduitGameTests::autoConnect);
        TESTS.put("conduit_energy_storage", ConduitGameTests::energyStorage);
        TESTS.put("conduit_glow_extends", ConduitGameTests::glowExtends);
        TESTS.put("conduit_item_storage", ConduitGameTests::itemStorage);
        TESTS.put("wrench_conduit", ConduitGameTests::wrenchConduit);
        TESTS.put("wrench_machine", ConduitGameTests::wrenchMachine);
        TESTS.put("wrench_keeps_upgrades", ConduitGameTests::wrenchKeepsUpgrades);
        TESTS.put("conduit_filter_allowlist", ConduitGameTests::filterAllowlist);
        TESTS.put("conduit_filter_ghost_slot_drag", ConduitGameTests::filterGhostSlotDrag);
        TESTS.put("conduit_filter_rejected_stays_in_source", ConduitGameTests::filterRejectedStaysInSource);
        TESTS.put("conduit_filter_denylist", ConduitGameTests::filterDenylist);
        TESTS.put("conduit_filter_tag_match", ConduitGameTests::filterTagMatch);
        TESTS.put("conduit_filter_ignore_components", ConduitGameTests::filterIgnoreComponents);
        TESTS.put("conduit_filter_fluid", ConduitGameTests::filterFluid);
        TESTS.put("conduit_filter_round_robin_kept", ConduitGameTests::filterRoundRobinKept);
        TESTS.put("conduit_filter_extract_direction", ConduitGameTests::filterExtractDirection);
        TESTS.put("conduit_filter_persists_on_remove", ConduitGameTests::filterPersistsOnRemove);
        TESTS.put("conduit_filter_install_rules", ConduitGameTests::filterInstallRules);
        TESTS.put("ports_start_empty", PortGameTests::portsStartEmpty);
        TESTS.put("ports_start_empty_after_reload", PortGameTests::portsStartEmptyAfterReload);
        TESTS.put("ports_wrench_sets_port", PortGameTests::wrenchSetsPort);
        TESTS.put("ports_wrench_modes_on_multiblock", PortGameTests::wrenchModesOnMultiblock);
        TESTS.put("ports_turbine_ends", PortGameTests::turbinePorts);
        TESTS.put("ports_survive_rebuild", PortGameTests::portsSurviveRebuild);
        TESTS.put("ports_conduits_connect", PortGameTests::conduitsConnectToPorts);
        TESTS.put("tank_buckets", StorageGameTests::tankBuckets);
        TESTS.put("tank_spills", StorageGameTests::tankSpills);
        TESTS.put("tank_wrench_keeps_fluid", StorageGameTests::tankWrenchKeepsFluid);
        TESTS.put("creative_fluid_tank", CreativeStorageGameTests::fluidTank);
        TESTS.put("creative_pressurized_cylinder", CreativeStorageGameTests::pressurizedCylinder);
        TESTS.put("creative_energy_cell", CreativeStorageGameTests::energyCell);
        TESTS.put("creative_vault", CreativeStorageGameTests::vault);
        TESTS.put("tanks_stack", StorageGameTests::tanksStack);
        TESTS.put("machines_drop_items", StorageGameTests::machinesDropItems);
        TESTS.put("cell_charge", StorageGameTests::cellCharge);
        TESTS.put("cell_output_and_conduit", StorageGameTests::cellOutputAndConduit);
        TESTS.put("crate_upgrade_in_world_keeps_contents", CrateVaultGameTests::crateUpgradeInWorldKeepsContents);
        TESTS.put("crate_upgrade_crafted_keeps_contents", CrateVaultGameTests::crateUpgradeCraftedKeepsContents);
        TESTS.put("crate_break_spills_and_wrench_keeps", CrateVaultGameTests::crateBreakSpillsAndWrenchKeeps);
        TESTS.put("crate_no_nesting", CrateVaultGameTests::crateNoNesting);
        TESTS.put("vault_upgrade_keeps_contents", CrateVaultGameTests::vaultUpgradeKeepsContents);
        TESTS.put("vault_lock_keeps_type", CrateVaultGameTests::vaultLockKeepsType);
        TESTS.put("vault_void_mode", CrateVaultGameTests::vaultVoidMode);
        TESTS.put("vault_rejects_unstackable", CrateVaultGameTests::vaultRejectsUnstackable);
        TESTS.put("vault_capability_reports_capacity", CrateVaultGameTests::vaultCapabilityReportsCapacity);
        TESTS.put("vault_comparator", CrateVaultGameTests::vaultComparator);
        TESTS.put("vault_front_right_click", CrateVaultGameTests::vaultFrontRightClick);
        TESTS.put("vault_conduit_insert_past_64", CrateVaultGameTests::vaultConduitInsertPast64);
        TESTS.put("vault_conduit_extract_past_64", CrateVaultGameTests::vaultConduitExtractPast64);
        TESTS.put("vault_hopper_past_64", CrateVaultGameTests::vaultHopperPast64);
        TESTS.put("combustion_plant_burns", HeatGameTests::combustionPlantBurns);
        TESTS.put("geothermal_makes_heat", HeatGameTests::geothermalMakesHeat);
        TESTS.put("firebox_drives_thermoelectric", HeatGameTests::fireboxDrivesThermoelectric);
        TESTS.put("heat_flows_hot_to_cold", HeatGameTests::heatFlowsHotToCold);
        TESTS.put("thermal_conduit_carries_heat", HeatGameTests::thermalConduitCarriesHeat);
        TESTS.put("thermal_conduit_keeps_temperature", HeatGameTests::thermalConduitKeepsTemperature);
        TESTS.put("thermal_conduit_finds_late_boiler", HeatGameTests::thermalConduitFindsLateBoiler);
        TESTS.put("thermal_conduit_clears_stale_heat", HeatGameTests::thermalConduitClearsStaleHeat);
        TESTS.put("heat_cell_fills", HeatGameTests::heatCellFills);
        TESTS.put("heat_cell_leaks", HeatGameTests::heatCellLeaks);
        TESTS.put("heat_cell_outputs", HeatGameTests::heatCellOutputs);
        TESTS.put("heat_cell_keeps_heat", HeatGameTests::heatCellKeepsHeat);
        TESTS.put("thermal_conduit_rates", HeatTransportGameTests::thermalConduitRates);
        TESTS.put("energy_rates", MaxScaleGameTests::energyRates);
        TESTS.put("water_intake_pumps", MaxScaleGameTests::waterIntakePumps);
        TESTS.put("water_intake_needs_a_water_body", MaxScaleGameTests::waterIntakeNeedsAWaterBody);
        TESTS.put("water_intake_seawater_mode", MaxScaleGameTests::waterIntakeSeawaterMode);
        TESTS.put("distillation_vents_refinery_gas", DistillationGameTests::ventsRefineryGas);
        TESTS.put("carbonizer_speed_upgrades", MaxScaleGameTests::carbonizerSpeedUpgrades);
        TESTS.put("distillation_upgrades", MaxScaleGameTests::distillationUpgrades);
        TESTS.put("heat_pipe_carries_heat", HeatTransportGameTests::heatPipeCarriesHeat);
        TESTS.put("heat_pipe_one_way", HeatTransportGameTests::heatPipeOneWay);
        TESTS.put("heat_pipe_sides_dont_connect", HeatTransportGameTests::heatPipeSidesDontConnect);
        TESTS.put("heat_pipe_splits_long_lines", HeatTransportGameTests::heatPipeSplitsLongLines);
        TESTS.put("output_limit_detects", HeatTransportGameTests::outputLimitDetects);
        TESTS.put("firebox_limited_by_connections", HeatTransportGameTests::fireboxLimitedByConnections);
        TESTS.put("fiberizer_accepts_inputs", FiberGameTests::fiberizerAcceptsInputs);
        TESTS.put("heat_cell_insulation", FiberGameTests::heatCellInsulation);
        TESTS.put("heat_cell_tier_temperature", FiberGameTests::heatCellTierTemperature);
        TESTS.put("geothermal_rebalance", FiberGameTests::geothermalRebalance);
        TESTS.put("thermoelectric_bonus", FiberGameTests::thermoelectricBonus);
        TESTS.put("infuser_accepts_vanilla_wood", InfusionGameTests::infuserAcceptsVanillaWood);
        TESTS.put("fuel_burner_burns_creosote", InfusionGameTests::fuelBurnerBurnsCreosote);
        TESTS.put("treated_wood_strips_and_resists_fire", InfusionGameTests::treatedWoodStripsAndResistsFire);
        TESTS.put("upgrade_slots", CrushingGameTests::upgradeSlots);
        TESTS.put("unsided_slots_once", CrushingGameTests::unsidedSlotsOnce);
        TESTS.put("crusher_upgrades", CrushingGameTests::crusherUpgrades);
        TESTS.put("melter_stone", MeltingGameTests::stone);
        TESTS.put("melter_netherrack", MeltingGameTests::netherrack);
        TESTS.put("melter_rejects_non_melting", MeltingGameTests::rejectsNonMelting);
        TESTS.put("melter_tank_full_waits", MeltingGameTests::tankFullWaits);
        TESTS.put("melter_feeds_geothermal", MeltingGameTests::feedsGeothermalBelow);
        TESTS.put("melter_feeds_geothermal_side", MeltingGameTests::feedsGeothermalSide);
        TESTS.put("melter_upgrades", MeltingGameTests::upgrades);
        TESTS.put("melter_redstone", MeltingGameTests::redstone);
        TESTS.put("reactor_sulfuric_acid", ChemicalGameTests::sulfuricAcid);
        TESTS.put("mercury_crush_cinnabar", MercuryGameTests::crushCinnabar);
        TESTS.put("mercury_roast_cinnabar", MercuryGameTests::roastCinnabar);
        TESTS.put("mercury_contact_process", MercuryGameTests::contactProcess);
        TESTS.put("mercury_amalgam_and_retort", MercuryGameTests::amalgamAndRetort);
        TESTS.put("helium_from_uraninite_retort", MercuryGameTests::heliumRetort);
        TESTS.put("mercury_containment", MercuryGameTests::containment);
        TESTS.put("mercury_poisons", MercuryGameTests::mercuryPoisons);
        TESTS.put("mercury_vapour_lamp", MercuryGameTests::vapourLamp);
        TESTS.put("crush_gunpowder_to_sulfur", ChemicalGameTests::crushGunpowder);
        TESTS.put("crush_netherrack_no_main_output", ChemicalGameTests::crushNetherrack);
        TESTS.put("reactor_tank_routing", ChemicalGameTests::tankRouting);
        TESTS.put("precipitate_iron", ChemicalGameTests::precipitateIron);
        TESTS.put("every_metal_has_a_chain", ChemicalGameTests::everyMetalHasAChain);
        TESTS.put("reactor_upgrades", ChemicalGameTests::upgrades);
        TESTS.put("nether_sulfur_ore_drops", ChemicalGameTests::netherSulfurOreDrops);
        TESTS.put("firebox_heat_upgrades", CrushingGameTests::fireboxHeatUpgrades);
        TESTS.put("array_forms", CrushingGameTests::arrayForms);
        TESTS.put("array_redstone_signal", CrushingGameTests::arrayRedstoneSignal);
        TESTS.put("press_slots_and_recipes", PressingGameTests::pressSlotsAndRecipes);
        TESTS.put("press_every_plate_metal", PressingGameTests::everyPlateMetalHasGearsAndRods);
        TESTS.put("press_upgrades", PressingGameTests::pressUpgrades);
        TESTS.put("pressing_array_routes_input", PressingGameTests::arrayRoutesInput);
        TESTS.put("steam_gas_rules", SteamGameTests::gasRules);
        TESTS.put("steam_gas_conduit_carries_steam", SteamGameTests::gasConduitCarriesSteam);
        TESTS.put("steam_pump_drains_source", SteamGameTests::pumpDrainsSource);
        TESTS.put("steam_pump_leaves_infinite_water", SteamGameTests::pumpLeavesInfiniteWater);
        TESTS.put("boiler_array_grades", SteamGameTests::boilerGrades);
        TESTS.put("boiler_array_resumes_after_reload", SteamGameTests::boilerResumesAfterReload);
        TESTS.put("boiler_array_legacy_reload_restarts", SteamGameTests::boilerLegacyReloadRestarts);
        TESTS.put("boiler_array_pressure_holds", SteamGameTests::boilerPressureHolds);
        TESTS.put("boiler_array_boils_while_climbing", SteamGameTests::boilerBoilsWhileClimbing);
        TESTS.put("boiler_array_lifts_stored_grade", SteamGameTests::boilerLiftsStoredGrade);
        TESTS.put("boiler_array_vents", SteamGameTests::boilerVents);
        TESTS.put("boiler_array_bigger_is_cheaper", SteamGameTests::boilerBiggerIsCheaper);
        TESTS.put("boiler_array_auto_holds_boiling", SteamGameTests::boilerAutoHoldsBoiling);
        TESTS.put("turbine_array_output", SteamGameTests::turbineOutput);
        TESTS.put("superheater_gates_on_temperature", SteamCycleGameTests::superheaterGatesOnTemperature);
        TESTS.put("superheater_hu_cost", SteamCycleGameTests::superheaterHuCost);
        TESTS.put("superheater_never_below_target", SteamCycleGameTests::superheaterNeverBelowTarget);
        TESTS.put("turbine_vents_without_exhaust", SteamCycleGameTests::turbineVentsWithoutExhaust);
        TESTS.put("turbine_exhaust_and_vacuum_bonus", SteamCycleGameTests::turbineExhaustAndVacuumBonus);
        TESTS.put("condenser_rate_from_cooling", SteamCycleGameTests::condenserRateFromCooling);
        TESTS.put("condenser_climate", SteamCycleGameTests::condenserClimate);
        TESTS.put("electrolysis_ratio", ElectrolysisGameTests::ratio);
        TESTS.put("electrolysis_energy_exact", ElectrolysisGameTests::energyExact);
        TESTS.put("electrolysis_vent", ElectrolysisGameTests::ventKeepsSplitting);
        TESTS.put("hydrogen_net_negative", ElectrolysisGameTests::hydrogenNetNegative);
        TESTS.put("hydrogen_burns_in_fuel_burner", ElectrolysisGameTests::hydrogenBurnsInFuelBurner);
        TESTS.put("gas_conduit_feeds_burner", ElectrolysisGameTests::gasConduitFeedsBurner);
        TESTS.put("plastic_recipe", ElectrolysisGameTests::plasticRecipe);
        TESTS.put("plastic_in_recipes", ElectrolysisGameTests::plasticInRecipes);
        TESTS.put("assembler_crafts_pistons", AutomationGameTests::assemblerCraftsPistons);
        TESTS.put("assembler_returns_buckets", AutomationGameTests::assemblerReturnsBuckets);
        TESTS.put("assembler_jei_payload", AutomationGameTests::assemblerJeiPayload);
        TESTS.put("breaker_drops_without_tool", AutomationGameTests::breakerDropsWithoutTool);
        TESTS.put("breaker_energy", AutomationGameTests::breakerEnergy);
        TESTS.put("breaker_refuses_multiblock_and_bedrock", AutomationGameTests::breakerRefusesMultiblockAndBedrock);
        TESTS.put("breaker_pulse", AutomationGameTests::breakerPulse);
        TESTS.put("placer_places_from_inventory", AutomationGameTests::placerPlacesFromInventory);
        TESTS.put("vacuum_radius", AutomationGameTests::vacuumRadius);
        TESTS.put("vacuum_filter", AutomationGameTests::vacuumFilter);
        TESTS.put("steel_tool_levels", SteelEquipmentGameTests::toolLevels);
        TESTS.put("steel_armor_values", SteelEquipmentGameTests::armorValues);
        TESTS.put("hammer_3x3_valid_only", SteelEquipmentGameTests::hammerValidOnly);
        TESTS.put("hammer_skips_block_entities", SteelEquipmentGameTests::hammerSkipsBlockEntities);
        TESTS.put("excavator_dirt_and_gravel", SteelEquipmentGameTests::excavatorDirtAndGravel);
        TESTS.put("area_sneak_single", SteelEquipmentGameTests::sneakSingle);
        TESTS.put("area_durability_per_block", SteelEquipmentGameTests::durabilityPerBlock);
        TESTS.put("area_break_event_cancel", SteelEquipmentGameTests::breakEventCancel);
        TESTS.put("arcforged_tool_levels", ArcforgedGearGameTests::toolLevels);
        TESTS.put("arcforged_armor_values", ArcforgedGearGameTests::armorValues);
        TESTS.put("arcforged_fe_wear", ArcforgedGearGameTests::feWear);
        TESTS.put("battery_charges_carried_gear", ArcforgedGearGameTests::batteryChargesCarriedGear);
        TESTS.put("arcforged_charges_in_energy_cell", ArcforgedGearGameTests::chargesInEnergyCell);
        TESTS.put("arcforged_smithing_upgrade", ArcforgedGearGameTests::smithingUpgrade);
        TESTS.put("arcforged_template_duplicates", ArcforgedGearGameTests::templateDuplicates);
        TESTS.put("arcforged_survives_fire_and_explosions", ArcforgedGearGameTests::survivesFireAndExplosions);
        TESTS.put("jetpack_fills_from_cylinder", ArcToolGameTests::jetpackFillsFromCylinder);
        TESTS.put("jetpack_fills_from_cartridge", ArcToolGameTests::jetpackFillsFromCartridge);
        TESTS.put("jetpack_burns_per_data_map", ArcToolGameTests::jetpackBurnsPerDataMap);
        TESTS.put("jetpack_hover_resets_fall_distance", ArcToolGameTests::jetpackHoverResetsFallDistance);
        TESTS.put("jetpack_distance_mode", ArcToolGameTests::jetpackDistanceMode);
        TESTS.put("armored_jetpack_items", ArcToolGameTests::armoredJetpackItems);
        TESTS.put("shock_boots_landing_and_charging", ArcToolGameTests::longFallBootsLandingAndCharging);
        TESTS.put("jetpack_disabled_by_config", ArcToolGameTests::jetpackDisabledByConfig);
        TESTS.put("tier_upgrade_keeps_jetpack_and_tool_contents", ArcToolGameTests::tierUpgradeKeepsContents);
        TESTS.put("arc_drill_fe_per_block", ArcToolGameTests::drillFePerBlock);
        TESTS.put("arc_drill_mining_level_by_tier", ArcToolGameTests::drillMiningLevelByTier);
        TESTS.put("arc_drill_area_follows_hammer_rules", ArcToolGameTests::drillAreaFollowsHammerRules);
        TESTS.put("arc_vein_limits", ArcToolGameTests::veinLimits);
        TESTS.put("arc_tools_no_mining_at_zero_fe", ArcToolGameTests::noMiningAtZeroFe);
        TESTS.put("arc_silk_and_fortune_drops", ArcToolGameTests::silkAndFortuneDrops);
        TESTS.put("arc_tool_charges_in_energy_cell", ArcToolGameTests::chargesInEnergyCell);
        TESTS.put("security_private_blocks_players_not_conduits", SecurityGameTests::privateBlocksPlayersNotConduits);
        TESTS.put("security_terminal_applies_everywhere", SecurityGameTests::terminalAppliesEverywhere);
        TESTS.put("security_override_wins", SecurityGameTests::overrideWins);
        TESTS.put("security_disabled_config", SecurityGameTests::disabledConfig);
        TESTS.put("security_placer_owns", SecurityGameTests::placerOwns);
        TESTS.put("security_first_open_claims", SecurityGameTests::firstOpenClaims);
        TESTS.put("security_windows_are_secured", SecurityGameTests::windowsAreSecured);
        TESTS.put("settings_card_copy_paste", SettingsCardGameTests::copyPaste);
        TESTS.put("settings_card_paste_by_click", SettingsCardGameTests::pasteByClick);
        TESTS.put("settings_card_refuses_mismatch", SettingsCardGameTests::refusesMismatch);
        TESTS.put("settings_card_conduit_filter", SettingsCardGameTests::conduitFilter);
        TESTS.put("ethanol_burns_in_fuel_burner", FermenterGameTests::burnsInFuelBurner);
        TESTS.put("slime_ball_recipes", FermenterGameTests::slimeBallRecipes);
        TESTS.put("fermenter_grows_slime_balls", FermenterGameTests::growsSlimeBalls);
        TESTS.put("fermenter_second_input_migration", FermenterGameTests::secondInputMigration);
        TESTS.put("foundry_damage_reduction", FoundryGameTests::damageReduction);
        TESTS.put("foundry_lava_timer_and_cooldown", FoundryGameTests::lavaTimerAndCooldown);
        TESTS.put("dyed_conduits_connect_by_colour", DyedConduitGameTests::connectByColour);
        TESTS.put("dyed_conduits_placed_by_colour", DyedConduitGameTests::placedByColour);
        TESTS.put("dyed_conduit_placing_knows_colour", DyedConduitGameTests::placingKnowsColour);
        TESTS.put("dyed_conduit_recipe", DyedConduitGameTests::recipe);
        TESTS.put("dyed_conduit_colored_drops", DyedConduitGameTests::coloredDrops);
        TESTS.put("gas_vents_overflow_and_settings", GasVentGameTests::overflowAndSettings);
        TESTS.put("gas_turbine_fuel_acceptance", GasTurbineGameTests::fuelAcceptance);
        TESTS.put("gas_turbine_throttle", GasTurbineGameTests::throttle);
        TESTS.put("gas_turbine_flameout_restart", GasTurbineGameTests::flameoutRestart);
        TESTS.put("gas_turbine_exhaust_gas", GasTurbineGameTests::exhaustGas);
        LARGE_TESTS.put("hrsg_forms", CombinedCycleGameTests::forms);
        LARGE_TESTS.put("hrsg_turbine_feeds_hrsg", CombinedCycleGameTests::turbineFeedsHrsg);
        LARGE_TESTS.put("hrsg_single_pressure", CombinedCycleGameTests::singlePressure);
        LARGE_TESTS.put("hrsg_single_pressure_unconnected", CombinedCycleGameTests::singlePressureUnconnected);
        LARGE_TESTS.put("hrsg_duct_firing", CombinedCycleGameTests::ductFiring);
        LARGE_TESTS.put("hrsg_duct_firing_heat_upgrades", CombinedCycleGameTests::ductFiringHeatUpgrades);
        TESTS.put("gas_turbine_exhaust_through_pressurized_conduit", GasTurbineGameTests::exhaustThroughPressurizedConduit);
        TESTS.put("throttle_lever_drives_gas_turbine", GasTurbineGameTests::throttleLeverDrivesTurbine);
        TESTS.put("throttle_lever_steps", AutomationGameTests::throttleLeverSteps);
        TESTS.put("throttle_lever_payload_range", AutomationGameTests::throttleLeverPayloadRange);
        TESTS.put("farming_compost_bin_makes_compost", FarmingGameTests::compostBinMakesCompost);
        TESTS.put("farming_compost_bin_by_hand", FarmingGameTests::compostBinByHand);
        TESTS.put("farming_compost_bin_recipe_wins", FarmingGameTests::compostBinRecipeWins);
        TESTS.put("farming_loam_tills", FarmingGameTests::loamTills);
        TESTS.put("config_migration", ConfigGameTests::migration);
        TESTS.put("config_names_translated", ConfigGameTests::namesTranslated);
        TESTS.put("config_reset", ConfigGameTests::reset);
        TESTS.put("config_get_and_set", ConfigGameTests::getAndSet);
        TESTS.put("farming_loam_grows_saplings", FarmingGameTests::loamGrowsSaplings);
        TESTS.put("farming_fertilizers_add_nutrients", FarmingGameTests::fertilizersAddNutrients);
        TESTS.put("farming_growth_uses_nutrients", FarmingGameTests::growthUsesNutrients);
        TESTS.put("farming_irrigation_and_drying", FarmingGameTests::irrigationAndDrying);
        TESTS.put("farming_firebox_ash_slot", FarmingGameTests::fireboxAshSlot);
        LONG_TESTS.put("sifter_mesh_unbreaking", MineralsGameTests::sifterMeshUnbreaking);
        LONG_TESTS.put("farming_combustion_plant_coal_then_charcoal", FarmingGameTests::combustionPlantCoalThenCharcoal);
        TESTS.put("farming_burner_old_save_migrates", FarmingGameTests::burnerOldSaveMigrates);
        TESTS.put("farming_recipes", FarmingGameTests::recipes);
        TESTS.put("crops_seeds_plant", CropGameTests::seedsPlant);
        TESTS.put("crops_tall_need_room", CropGameTests::tallCropsNeedRoom);
        TESTS.put("crops_use_nutrients", CropGameTests::cropsUseNutrients);
        TESTS.put("crops_harvests", CropGameTests::harvests);
        TESTS.put("crops_trellis_stacks_two", CropGameTests::trellisStacksTwo);
        TESTS.put("crops_hops_grow_and_regrow", CropGameTests::hopsGrowAndRegrow);
        TESTS.put("crops_recipes", CropGameTests::recipes);
        TESTS.put("crops_wild_plants", CropGameTests::wildPlantsGenerate);
        TESTS.put("crops_wild_biomes", CropGameTests::wildPlantBiomes);
        TESTS.put("legumes_soybeans", LegumeGameTests::soybeans);
        TESTS.put("legumes_add_nutrients", LegumeGameTests::legumesAddNutrients);
        TESTS.put("legumes_rotation_marks_farmland", LegumeGameTests::rotationMarksFarmland);
        TESTS.put("legumes_rotation_speeds_next_crop", LegumeGameTests::rotationSpeedsNextCrop);
        TESTS.put("legumes_hydroponic_need_no_nutrients", LegumeGameTests::hydroponicLegumesNeedNoNutrients);
        TESTS.put("evaporator_forms", ThermalEvaporatorGameTests::forms);
        TESTS.put("evaporator_rejects_bad_towers", ThermalEvaporatorGameTests::rejectsBadTowers);
        TESTS.put("evaporator_windows", ThermalEvaporatorGameTests::windows);
        TESTS.put("evaporator_seawater_to_brine", ThermalEvaporatorGameTests::seawaterToBrine);
        TESTS.put("evaporator_brine_to_salt", ThermalEvaporatorGameTests::brineToSalt);
        TESTS.put("evaporator_needs_heat", ThermalEvaporatorGameTests::needsHeat);
        TESTS.put("evaporator_inputs", ThermalEvaporatorGameTests::inputs);
        TESTS.put("evaporator_pump_draws_seawater", ThermalEvaporatorGameTests::pumpDrawsSeawater);
        TESTS.put("evaporator_halite", ThermalEvaporatorGameTests::halite);
        TESTS.put("evaporator_pond_aliases", ThermalEvaporatorGameTests::pondAliases);
        TESTS.put("rubber_dandelion", RubberGameTests::dandelion);
        TESTS.put("rubber_resin_tap", RubberGameTests::resinTap);
        TESTS.put("rubber_infuser_pine_resin", RubberGameTests::infuserPineResin);
        TESTS.put("rubber_dryer_latex", RubberGameTests::dryerLatex);
        TESTS.put("rubber_vulcanizer", RubberGameTests::vulcanizer);
        TESTS.put("rubber_synthetic_vulcanizes", RubberGameTests::syntheticRubber);
        TESTS.put("rubber_bio_plastics", RubberGameTests::bioPlastics);
        TESTS.put("rubber_plastics_tag", RubberGameTests::plastics);
        TESTS.put("reservoir_one_tank", ExtendedLogisticsGameTests::reservoir);
        TESTS.put("gas_reservoir_one_vessel", ReservoirGameTests::gasReservoir);
        TESTS.put("item_reservoir_store", ReservoirGameTests::itemReservoirStore);
        TESTS.put("item_reservoir_shapes", ReservoirGameTests::itemReservoirShapes);
        TESTS.put("item_reservoir_no_nesting", ReservoirGameTests::itemReservoirNoNesting);
        TESTS.put("xp_drain", ExtendedLogisticsGameTests::xpDrain);
        TESTS.put("xp_shower", ExtendedLogisticsGameTests::xpShower);
        TESTS.put("vacuum_experience", ExtendedLogisticsGameTests::vacuumExperience);
        TESTS.put("quantum_tunnel", ExtendedLogisticsGameTests::quantumTunnel);
        TESTS.put("typed_machine_upgrade_slots", EquipmentLogisticsFixGameTests::typedUpgrades);
        TESTS.put("quantum_tunnel_high_power", EquipmentLogisticsFixGameTests::quantumPower);
        TESTS.put("quarry_nether_height", EquipmentLogisticsFixGameTests::quarryNether);
        TESTS.put("curios_jetpack_flight", EquipmentLogisticsFixGameTests::curioJetpack);
        TESTS.put("curios_long_fall_boots", EquipmentLogisticsFixGameTests::curioLongFallBoots);
        TESTS.put("curios_battery", EquipmentLogisticsFixGameTests::curioBattery);
        TESTS.put("creative_tabs_together", EquipmentLogisticsFixGameTests::creativeTabsTogether);
        TESTS.put("quantum_tunnel_item_counts", ExtendedLogisticsGameTests::quantumTunnelItemCounts);
        TESTS.put("chunk_loader", ExtendedLogisticsGameTests::chunkLoader);
        TESTS.put("quantum_tunnel_chunk_loading", ExtendedLogisticsGameTests::quantumTunnelChunkLoading);
        TESTS.put("firebox_array_forms", BigArrayGameTests::fireboxArrayForms);
        TESTS.put("firebox_array_burns_coal", BigArrayGameTests::fireboxArrayBurnsCoal);
        TESTS.put("firebox_array_burns_naphtha", BigArrayGameTests::fireboxArrayBurnsNaphtha);
        TESTS.put("firebox_array_heat_port", BigArrayGameTests::fireboxArrayHeatPort);
        TESTS.put("rectangular_steam_arrays", BigArrayGameTests::rectangularSteamArrays);
        TESTS.put("superheater_condenser_boxes", BigArrayGameTests::boxArrays);
        TESTS.put("power_multiplier", BigArrayGameTests::powerMultiplier);
        TESTS.put("lithium_recipes", LithiumGameTests::recipes);
        TESTS.put("lithium_reactor_third_slot", LithiumGameTests::reactorThirdSlot);
        TESTS.put("lithium_evaporator_byproduct", LithiumGameTests::evaporatorLithiumBrine);
        TESTS.put("battery_array_forms", LithiumGameTests::batteryArrayForms);
        TESTS.put("battery_array_largest", LithiumGameTests::batteryArrayLargest);
        TESTS.put("battery_array_charges", LithiumGameTests::batteryArrayCharges);
        TESTS.put("renewable_coal_recipes", RenewableCoalGameTests::recipes);
        TESTS.put("hydrothermal_makes_bio_coal", RenewableCoalGameTests::hydrothermalMakesBioCoal);
        TESTS.put("tree_cutter_plants_and_fells", RenewableCoalGameTests::treeCutterPlantsAndFells);
        TESTS.put("tree_cutter_takes_fertilizers", RenewableCoalGameTests::treeCutterTakesFertilizers);
        TESTS.put("tree_cutter_takes_whole_crown", RenewableCoalGameTests::treeCutterTakesWholeCrown);
        TESTS.put("tree_cutter_fells_huge_crown", RenewableCoalGameTests::treeCutterFellsHugeCrown);
        TESTS.put("tree_cutter_takes_joined_trunk", RenewableCoalGameTests::treeCutterTakesJoinedTrunk);
        TESTS.put("tree_cutter_fells_merged_trees", RenewableCoalGameTests::treeCutterFellsMergedTrees);
        TESTS.put("hydrothermal_discards_water", RenewableCoalGameTests::hydrothermalDiscardsWater);
        TESTS.put("carbon_capture_recipes", CarbonCaptureGameTests::recipes);
        TESTS.put("carbon_reclaimer_balance", CarbonCaptureGameTests::reclaimerBalance);
        TESTS.put("flue_gas", CarbonCaptureGameTests::flueGas);
        TESTS.put("gasifier_makes_syngas", CarbonCaptureGameTests::gasifierMakesSyngas);
        TESTS.put("minerals_recipes", MineralsGameTests::recipes);
        TESTS.put("sifter_sifts", MineralsGameTests::sifterSifts);
        TESTS.put("diamond_press_presses", MineralsGameTests::diamondPress);
        TESTS.put("electron_beam_accelerator_irradiates", MineralsGameTests::electronBeamAccelerator);
        TESTS.put("biogas_sulfur", MineralsGameTests::biogasSulfur);
        TESTS.put("stone_chemistry_solvay", StoneChemistryGameTests::solvay);
        TESTS.put("stone_chemistry_carbide_acetylene", StoneChemistryGameTests::carbideAcetylene);
        TESTS.put("stone_chemistry_scrubbing", StoneChemistryGameTests::scrubbing);
        TESTS.put("stone_chemistry_pidgeon", StoneChemistryGameTests::pidgeon);
        TESTS.put("stone_chemistry_carbonation", StoneChemistryGameTests::carbonation);
        TESTS.put("stone_chemistry_kimberlite_sifting", StoneChemistryGameTests::kimberliteSifting);
        TESTS.put("steam_turbine_model_layout", TurbineModelGameTests::layoutSizes);
        TESTS.put("steam_turbine_rotor_turns", TurbineModelGameTests::rotorTurns);
        TESTS.put("moving_parts_pumpjack", MovingPartsGameTests::pumpjackParts);
        TESTS.put("moving_parts_derrick", MovingPartsGameTests::derrickParts);
        TESTS.put("moving_parts_diesel", MovingPartsGameTests::dieselParts);
        TESTS.put("moving_parts_distillation_fans", MovingPartsGameTests::distillationFans);
        TESTS.put("steam_turbine_model_spots", TurbineModelGameTests::formedSpots);
        TESTS.put("steam_turbine_wrench_flips", TurbineModelGameTests::wrenchFlips);
        LARGE_TESTS.put("helium_turbine_wrench_flips", HeliumTurbineGameTests::wrenchFlips);
        LARGE_TESTS.put("nuclear_turbine_wrench_flips", NuclearTurbineGameTests::wrenchFlips);
        TESTS.put("salt_recipes", SaltGameTests::recipes);
        TESTS.put("salt_tags", SaltGameTests::saltTags);
        TESTS.put("salt_reactor_makes_brine", SaltGameTests::reactorMakesBrine);
        TESTS.put("salt_electrolyzer_splits_brine", SaltGameTests::electrolyzerSplitsBrine);
        TESTS.put("salt_hydrochloric_acid_leaches", SaltGameTests::hydrochloricAcidLeaches);
        TESTS.put("rustic_planter_plants", RusticGameTests::planterPlants);
        TESTS.put("rustic_harvester_harvests", RusticGameTests::harvesterHarvests);
        TESTS.put("rustic_pulse_and_timer", RusticGameTests::pulseAndTimer);
        TESTS.put("rustic_spreader_tops_up", RusticGameTests::spreaderTopsUp);
        TESTS.put("rustic_sprinkler_waters", RusticGameTests::sprinklerWaters);
        TESTS.put("rustic_scarecrow_protects", RusticGameTests::scarecrowProtects);
        TESTS.put("rustic_sickle_reaps", RusticGameTests::sickleReaps);
        TESTS.put("rustic_recipes", RusticGameTests::recipes);
        TESTS.put("processing_millstone_grinds", ProcessingGameTests::millstoneGrinds);
        TESTS.put("processing_mill_three_lanes", ProcessingGameTests::millRunsThreeLanes);
        TESTS.put("processing_oil_press_makes_oil", ProcessingGameTests::oilPressMakesOil);
        TESTS.put("processing_seed_oil_lubricates", ProcessingGameTests::seedOilLubricates);
        TESTS.put("processing_seed_extractor_threshes", ProcessingGameTests::seedExtractorThreshes);
        TESTS.put("processing_electric_composter_composts", ProcessingGameTests::electricComposterComposts);
        TESTS.put("processing_grain_dryer_needs_heat", ProcessingGameTests::grainDryerNeedsHeat);
        TESTS.put("processing_fermenter_hops_and_co2", ProcessingGameTests::fermenterHopsAndCarbonDioxide);
        TESTS.put("processing_gas_output_side_mode", ProcessingGameTests::gasOutputSideMode);
        TESTS.put("processing_flour_and_dried_crops", ProcessingGameTests::flourAndDriedCrops);
        TESTS.put("processing_recipes", ProcessingGameTests::recipes);
        TESTS.put("chemistry_air_separator_makes_gases", FarmChemistryGameTests::airSeparatorMakesGases);
        TESTS.put("chemistry_air_separator_vents", FarmChemistryGameTests::airSeparatorVents);
        TESTS.put("chemistry_haber_needs_heat", FarmChemistryGameTests::haberNeedsHeat);
        TESTS.put("chemistry_reactor_makes_npk", FarmChemistryGameTests::reactorMakesNpk);
        TESTS.put("chemistry_npk_enriches_loam", FarmChemistryGameTests::npkEnrichesLoam);
        TESTS.put("chemistry_digester_forms", FarmChemistryGameTests::digesterForms);
        TESTS.put("chemistry_digester_digests", FarmChemistryGameTests::digesterDigests);
        TESTS.put("chemistry_digester_heat_speed", FarmChemistryGameTests::digesterHeatSpeed);
        TESTS.put("chemistry_fuels_and_gases", FarmChemistryGameTests::fuelsAndGases);
        TESTS.put("chemistry_recipes", FarmChemistryGameTests::recipes);
        TESTS.put("cloche_glass_needs_soil_and_water", ClocheGameTests::glassClocheNeedsSoilAndWater);
        TESTS.put("cloche_glass_pushes_down", ClocheGameTests::glassClochePushesDown);
        TESTS.put("cloche_grow_chamber_harvests", ClocheGameTests::growChamberHarvests);
        TESTS.put("cloche_fallback_crop", ClocheGameTests::fallbackCrop);
        TESTS.put("cloche_recipes", ClocheGameTests::recipes);
        TESTS.put("greenhouse_forms", GreenhouseGameTests::forms);
        TESTS.put("greenhouse_rejects_clutter", GreenhouseGameTests::rejectsClutter);
        TESTS.put("greenhouse_beds_take_soil_and_seed", GreenhouseGameTests::bedsTakeSoilAndSeed);
        TESTS.put("greenhouse_temperature", GreenhouseGameTests::temperature);
        TESTS.put("greenhouse_needs_water", GreenhouseGameTests::needsWater);
        TESTS.put("quest_pack_loads", QuestPackGameTests::packLoads);
        TESTS.put("multiblock_formed_trigger", QuestPackGameTests::multiblockFormedTrigger);
        TESTS.put("turbine_full_speed_needs_length", QuestPackGameTests::turbineFullSpeedNeedsLength);
        TESTS.put("wrench_recipe_is_early", QuestPackGameTests::wrenchRecipeIsEarly);
        TESTS.put("oxy_fuel_off_is_unchanged", OxyFuelGameTests::offIsUnchanged);
        TESTS.put("oxy_fuel_firebox", OxyFuelGameTests::firebox);
        TESTS.put("oxy_fuel_hydrogen_cap", OxyFuelGameTests::hydrogenCap);
        TESTS.put("oxy_fuel_oxy_acetylene", OxyFuelGameTests::oxyAcetylene);
        TESTS.put("oxy_fuel_side_mode", OxyFuelGameTests::sideMode);
        TESTS.put("facade_keeps_connections", LogisticsGameTests::facadeKeepsConnections);
        TESTS.put("facades_persist_and_drop", LogisticsGameTests::facadesPersistAndDrop);
        TESTS.put("facade_old_cover_loads", LogisticsGameTests::oldCoverLoadsAsFacades);
        TESTS.put("facade_dressing", LogisticsGameTests::facadeDressing);
        TESTS.put("facade_dismantle_returns_item", LogisticsGameTests::facadeDismantleReturnsItem);
        TESTS.put("meter_energy_passes_and_reads", LogisticsGameTests::meterEnergyPassesAndReads);
        TESTS.put("meter_fluid_rejects_gas", LogisticsGameTests::meterFluidRejectsGas);
        TESTS.put("meter_gas_via_pressurized_conduit", LogisticsGameTests::meterGasViaPressurizedConduit);
        TESTS.put("meter_comparator", LogisticsGameTests::meterComparator);
        TESTS.put("meter_settings_survive_break", LogisticsGameTests::meterSettingsSurviveBreak);
        TESTS.put("chargepad_charges_player_items", LogisticsGameTests::chargepadChargesPlayerItems);
        TESTS.put("chargepad_back_only", LogisticsGameTests::chargepadBackOnly);
        TESTS.put("chargepad_idle_state", LogisticsGameTests::chargepadIdleState);
        TESTS.put("gas_turbine_blocked_intake", GasTurbineGameTests::blockedIntake);
        TESTS.put("gas_turbine_spool", GasTurbineGameTests::spool);
        TESTS.put("gas_turbine_model_layout", GasTurbineGameTests::modelLayout);
        TESTS.put("gas_turbine_walkway_collision", GasTurbineGameTests::walkwayCollision);
        TESTS.put("gas_turbine_reform_keeps_intake", TurbineDirectionGameTests::reformKeepsIntake);
        TESTS.put("gas_turbine_wrench_flip", TurbineDirectionGameTests::wrenchFlip);
        TESTS.put("gas_turbine_wrench_front", TurbineDirectionGameTests::wrenchFront);
        TESTS.put("gas_turbine_stuck_port_cleared", TurbineDirectionGameTests::stuckPortCleared);
        LARGE_TESTS.put("gas_turbine_intake_from_hrsg", TurbineDirectionGameTests::intakeFromHrsg);
        LARGE_TESTS.put("hrsg_wrench_flip", TurbineDirectionGameTests::hrsgWrenchFlip);
        TESTS.put("arcforge_furnace_array_forms", ArcforgeFurnaceArrayGameTests::forms);
        TESTS.put("arcforge_furnace_array_wrench_turns", ArcforgeFurnaceArrayGameTests::wrenchTurns);
        TESTS.put("arcforge_furnace_array_model_in_box", ArcforgeFurnaceArrayGameTests::modelInBox);
        TESTS.put("quarry_needs_room", ArcQuarryGameTests::needsRoom);
        TESTS.put("quarry_shape_follows_model", ArcQuarryGameTests::shapeFollowsModel);
        TESTS.put("quarry_tag_allowlist", ArcQuarryGameTests::tagAllowlist);
        TESTS.put("quarry_ghost_slot_drag", ArcQuarryGameTests::ghostSlotDrag);
        TESTS.put("quarry_denylist", ArcQuarryGameTests::denylist);
        TESTS.put("quarry_replace_mode", ArcQuarryGameTests::replaceMode);
        TESTS.put("quarry_silk_touch", ArcQuarryGameTests::silkTouch);
        TESTS.put("quarry_skips_block_entities_and_fluids", ArcQuarryGameTests::skipsBlockEntitiesAndFluids);
        TESTS.put("quarry_pauses_full_and_unpowered", ArcQuarryGameTests::pausesFullAndUnpowered);
        TESTS.put("quarry_clamps", ArcQuarryGameTests::clamps);
        TESTS.put("quarry_scan_matches_ore", ArcQuarryGameTests::scanMatchesOre);
        TESTS.put("quarry_rechecks_before_mining", ArcQuarryGameTests::rechecksBeforeMining);
        TESTS.put("quarry_break_event_cancel", ArcQuarryGameTests::breakEventCancel);
        TESTS.put("steam_boiler_array_forms", SteamGameTests::boilerArrayForms);
        TESTS.put("steam_turbine_array_spins", SteamGameTests::turbineArraySpins);
        TESTS.put("steam_turbine_array_grade_speed", SteamGameTests::turbineArrayGradeSpeed);
        TESTS.put("steam_turbine_array_menu_reach", SteamGameTests::turbineArrayMenuReach);
        TESTS.put("steam_turbine_array_conduits", SteamGameTests::turbineArrayConduits);
        TESTS.put("steam_boiler_array_rebuild_keeps_sides", SteamGameTests::boilerArrayRebuildKeepsSides);
        TESTS.put("alloy_carbon_dust_carbonizes", AlloyGameTests::carbonDustCarbonizes);
        TESTS.put("alloy_furnace_recipes", AlloyGameTests::furnaceRecipes);
        TESTS.put("alloy_furnace_old_save_migrates", AlloyGameTests::furnaceOldSaveMigrates);
        TESTS.put("alloy_recipes_loaded", AlloyGameTests::recipesLoaded);
        TESTS.put("alloy_tier_upgrade_keeps_contents", AlloyGameTests::tierUpgradeKeepsContents);
        TESTS.put("portable_fluid_rules", AlloyGameTests::portableFluidRules);
        TESTS.put("portable_battery_in_energy_cell", AlloyGameTests::batteryInEnergyCell);
        TESTS.put("portable_canister_in_tank", AlloyGameTests::canisterInTank);
        TESTS.put("portable_cartridge_in_cylinder", AlloyGameTests::cartridgeInCylinder);
        TESTS.put("distillation_column_forms", DistillationGameTests::columnForms);
        TESTS.put("distillation_makes_fractions", DistillationGameTests::columnMakesFractions);
        TESTS.put("distillation_steam_stripping", DistillationGameTests::steamStripping);
        TESTS.put("distillation_steam_tank_mixes_down", DistillationGameTests::steamTankMixesDown);
        TESTS.put("distillation_burn_temperature", DistillationGameTests::burnTemperature);
        TESTS.put("distillation_turbine_lubricant", DistillationGameTests::turbineLubricant);
        TESTS.put("distillation_turbine_array_lubricant", DistillationGameTests::turbineArrayLubricant);
        TESTS.put("distillation_pitch_products", DistillationGameTests::pitchProducts);
        TESTS.put("distillation_wide_columns", DistillationGameTests::wideColumns);
        TESTS.put("distillation_crude_oil_fractions", DistillationGameTests::crudeOilFractions);
        TESTS.put("distillation_sour_crude_fractions", DistillationGameTests::sourCrudeFractions);
        TESTS.put("oil_deposits_follow_the_seed", OilGameTests::depositsFollowTheSeed);
        OIL_TESTS.put("oil_survey_tool", OilGameTests::surveyTool);
        OIL_TESTS.put("oil_derrick_strikes_oil", OilGameTests::derrickStrikesOil);
        OIL_TESTS.put("oil_pumpjack_pumps", OilGameTests::pumpjackPumps);
        OIL_TESTS.put("oil_pumpjack_speed_upgrades", OilGameTests::pumpjackSpeedUpgrades);
        TESTS.put("oil_crude_oil_fluids", OilGameTests::crudeOilFluids);
        TESTS.put("oil_cavern_shape", CavernGameTests::cavernShape);
        TESTS.put("oil_deposit_traits", CavernGameTests::depositTraits);
        TESTS.put("oil_deposit_rescale", CavernGameTests::depositRescale);
        OIL_TESTS.put("oil_cavern_keeps_in_step", CavernGameTests::cavernKeepsInStep);
        OIL_TESTS.put("oil_gas_well", CavernGameTests::gasWell);
        OIL_TESTS.put("oil_pumpjack_pumps_sour", CavernGameTests::pumpjackPumpsSour);
        TESTS.put("oil_sour_fuels", CavernGameTests::sourFuels);
        TESTS.put("oil_survey_records", CavernGameTests::surveyRecords);
        TESTS.put("refinery_hydrotreater_treats", RefineryGameTests::hydrotreaterTreats);
        TESTS.put("refinery_sulfur_recovery_recovers", RefineryGameTests::sulfurRecoveryRecovers);
        TESTS.put("refinery_steam_reformer_reforms", RefineryGameTests::steamReformerReforms);
        TESTS.put("refinery_steam_reformer_energy_negative", RefineryGameTests::steamReformerEnergyNegative);
        TESTS.put("refinery_recipes_present", RefineryGameTests::recipesPresent);
        TESTS.put("refinery_reformer_reforms", RefineryGameTests::reformerReforms);
        TESTS.put("refinery_coker_cokes", RefineryGameTests::cokerCokes);
        TESTS.put("refinery_blender_blends", RefineryGameTests::blenderBlends);
        TESTS.put("refinery_cracking_unit_cracks", RefineryGameTests::crackingUnitCracks);
        TESTS.put("refinery_cracking_modes", RefineryGameTests::crackingModes);
        TESTS.put("refinery_steam_cracker_natural_gas", RefineryGameTests::steamCrackerNaturalGas);
        TESTS.put("refinery_light_oil_on_crude_chain", RefineryGameTests::lightOilOnCrudeChain);
        TESTS.put("refinery_sour_crude_sulfur_yield", RefineryGameTests::sourCrudeSulfurYield);
        TESTS.put("refinery_diesel_generator_generates", RefineryGameTests::dieselGeneratorGenerates);
        TESTS.put("refinery_diesel_engines_scale", RefineryGameTests::dieselEnginesScale);
        TESTS.put("refinery_steam_cracker_cracks", RefineryGameTests::steamCrackerCracks);
        TESTS.put("refinery_flare_stack_burns", RefineryGameTests::flareStackBurns);
        TESTS.put("refinery_fuels_and_lubricant", RefineryGameTests::fuelsAndLubricant);
        TESTS.put("refinery_coke_and_kerosene", RefineryGameTests::cokeAndKerosene);
        TESTS.put("refinery_asphalt_from_bitumen", RefineryGameTests::asphaltFromBitumen);
        TESTS.put("portable_capsule_heat_flows_hot_to_cold", AlloyGameTests::capsuleHeatFlowsHotToCold);
        TESTS.put("steam_copper_parts_and_upgrades", SteamGameTests::copperPartsAndUpgrades);
        TESTS.put("induction_array_casings_dont_mix", InductionGameTests::arrayCasingsDontMix);
        TESTS.put("experience_bank_banks", ChemistryDropGameTests::experienceBankBanks);
        TESTS.put("silica_recipes", ChemistryDropGameTests::silicaRecipes);
        TESTS.put("enchanter_costs", ChemistryDropGameTests::enchanterCosts);
        TESTS.put("enchanter_enchants", ChemistryDropGameTests::enchanterEnchants);
        TESTS.put("enchanter_target_resets", ChemistryDropGameTests::enchanterTargetResets);
        TESTS.put("reactor_array_runs_three_lanes", ChemistryDropGameTests::reactorArrayRunsThreeLanes);
        TESTS.put("auto_eject", InductionGameTests::autoEject);
        FLAKY_TESTS.put("creosote_moves", InductionGameTests::creosoteMoves);
        TESTS.put("carbonizer_forms", MultiblockGameTests::carbonizerForms);
        TESTS.put("furnace_forms", MultiblockGameTests::furnaceForms);
        TESTS.put("carbonizer_takes_coal_blocks", MultiblockGameTests::carbonizerTakesCoalBlocks);
        TESTS.put("carbonizer_big_forms", MultiblockGameTests::carbonizerBigForms);
        TESTS.put("carbonizer_mixed_sizes", MultiblockGameTests::carbonizerMixedSizes);
        LONG_TESTS.put("carbonizer_processes", MultiblockGameTests::carbonizerProcesses);
        LONG_TESTS.put("fischer_tropsch_window", CarbonCaptureGameTests::fischerTropschWindow);
        LONG_TESTS.put("melter_magma_block", MeltingGameTests::magmaBlock);
        LONG_TESTS.put("fermenter_makes_ethanol", FermenterGameTests::makesEthanol);
        LONG_TESTS.put("closed_steam_loop", SteamCycleGameTests::closedSteamLoop);
        LONG_TESTS.put("leach_raw_iron", ChemicalGameTests::leachRawIron);
        LONG_TESTS.put("chain_yield_triple", ChemicalGameTests::chainYieldTriple);
        LONG_TESTS.put("furnace_smelts", MultiblockGameTests::furnaceSmelts);
        LONG_TESTS.put("oxygen_speeds_furnace", ElectrolysisGameTests::oxygenSpeedsFurnace);
        LONG_TESTS.put("cobblestone_loop", AutomationGameTests::cobblestoneLoop);
        LONG_TESTS.put("furnace_burns_coke_blocks", MultiblockGameTests::furnaceBurnsCokeBlocks);
        LONG_TESTS.put("carbonizer_big_batch", MultiblockGameTests::carbonizerBigBatch);
        LONG_TESTS.put("crusher_recipes", CrushingGameTests::crusherRecipes);
        LONG_TESTS.put("array_doubles_ores", CrushingGameTests::arrayDoublesOres);
        LONG_TESTS.put("array_vanilla_recipes", CrushingGameTests::arrayVanillaRecipes);
        LONG_TESTS.put("firebox_heats_plant_from_cold", HeatGameTests::fireboxHeatsPlantFromCold);
        LONG_TESTS.put("induction_furnace_smelts", InductionGameTests::furnaceSmelts);
        LONG_TESTS.put("induction_array_smelts", InductionGameTests::arraySmelts);
        LONG_TESTS.put("arcforge_furnace_array_steel_on_fe", ArcforgeFurnaceArrayGameTests::steelOnFeAlone);
        LONG_TESTS.put("arcforge_furnace_array_three_lanes", ArcforgeFurnaceArrayGameTests::threeLanes);
        LONG_TESTS.put("arcforge_furnace_array_additive_mix_up", ArcforgeFurnaceArrayGameTests::additiveMixUp);
        LONG_TESTS.put("arcforge_furnace_array_routes_by_recipe", ArcforgeFurnaceArrayGameTests::routesByRecipe);
        LONG_TESTS.put("arcforge_furnace_array_recycles_pickaxes", ArcforgeFurnaceArrayGameTests::recyclesPickaxes);
        LONG_TESTS.put("arcforge_furnace_array_oxygen_boost", ArcforgeFurnaceArrayGameTests::oxygenBoost);
        LONG_TESTS.put("arcforge_furnace_array_conduit_fed", ArcforgeFurnaceArrayGameTests::conduitFed);
        LONG_TESTS.put("fiberizer_needs_heat", FiberGameTests::fiberizerNeedsHeat);
        LONG_TESTS.put("infuser_treats_planks", InfusionGameTests::infuserTreatsPlanks);
        LONG_TESTS.put("press_presses", PressingGameTests::pressPresses);
        LONG_TESTS.put("pressing_array_lanes", PressingGameTests::arrayPressesLanes);
        LONG_TESTS.put("cloche_hydroponic_cell_grows_trees", ClocheGameTests::hydroponicCellGrowsTrees);
        LONG_TESTS.put("greenhouse_fully_fed_harvests", GreenhouseGameTests::fullyFedHarvests);
        TESTS.put("solar_model_worked_values", SolarGameTests::modelWorkedValues);
        TESTS.put("ores_crushing_doubles", OreGameTests::crushingDoubles);
        TESTS.put("ores_raw_to_ingot", OreGameTests::rawToIngot);
        TESTS.put("ores_crystals", OreGameTests::crystals);
        TESTS.put("ores_storage_round_trip", OreGameTests::storageRoundTrip);
        TESTS.put("ores_invar_mix", OreGameTests::invarMix);
        TESTS.put("ores_fluorite_flux", OreGameTests::fluoriteFlux);
        TESTS.put("ores_two_additives", OreGameTests::twoAdditives);
        TESTS.put("ores_arcforged_alloy", OreGameTests::arcforgedAlloy);
        TESTS.put("ores_save_migration", OreGameTests::saveMigration);
        TESTS.put("ores_thermoelectric_upgrade", OreGameTests::thermoelectricUpgrade);
        TESTS.put("ores_arcite_pickaxe", OreGameTests::arcitePickaxe);
        TESTS.put("ores_tags", OreGameTests::tags);
        TESTS.put("ores_toggle", OreGameTests::oreToggle);
        TESTS.put("ores_vein_generates", OreGameTests::veinGenerates);
        TESTS.put("iolite_ore", MachineLinkGameTests::ioliteOre);
        TESTS.put("iolite_crushing", MachineLinkGameTests::ioliteCrushing);
        TESTS.put("iolite_generates", MachineLinkGameTests::ioliteGenerates);
        TESTS.put("link_conduit_joins", MachineLinkGameTests::conduitJoins);
        TESTS.put("machine_link_links_a_machine", MachineLinkGameTests::linksAMachine);
        TESTS.put("machine_link_unlink_restores_face", MachineLinkGameTests::unlinkRestoresFace);
        TESTS.put("machine_link_one_per_machine", MachineLinkGameTests::oneLinkPerMachine);
        TESTS.put("machine_link_links_a_multiblock", MachineLinkGameTests::linksAMultiblock);
        TESTS.put("ores_nether_sulfur_step", OreGameTests::netherSulfurStep);
        TESTS.put("machine_control_single_blocks", MachineControlGameTests::singleBlockCoverage);
        TESTS.put("machine_control_non_machines", MachineControlGameTests::nonMachinesHaveNone);
        TESTS.put("machine_control_cube_arrays", MachineControlGameTests::cubeArraysCoverage);
        TESTS.put("machine_control_shell_arrays", MachineControlGameTests::shellArraysCoverage);
        TESTS.put("machine_control_controller_arrays", MachineControlGameTests::controllerArraysCoverage);
        TESTS.put("machine_control_tower_arrays", MachineControlGameTests::towerArraysCoverage);
        TESTS.put("machine_control_furnace_arrays", MachineControlGameTests::furnaceArraysCoverage);
        TESTS.put("machine_control_unformed_controllers", MachineControlGameTests::unformedControllers);
        TESTS.put("machine_control_crusher_status", MachineControlGameTests::crusherStatus);
        TESTS.put("machine_control_generator_and_heat", MachineControlGameTests::generatorAndHeatStatus);
        TESTS.put("machine_control_slot_roles", MachineControlGameTests::slotRoles);
        TESTS.put("machine_control_tank_roles", MachineControlGameTests::tankRoles);
        TESTS.put("machine_control_redstone_and_sides", MachineControlGameTests::redstoneAndSides);
        TESTS.put("machine_control_options", MachineControlGameTests::machineOptions);
        TESTS.put("machine_control_array_ports", MachineControlGameTests::arrayPorts);
        TESTS.put("machine_control_enable_switch", MachineControlGameTests::enableSwitch);
        TESTS.put("machine_control_listeners", MachineControlGameTests::listeners);
        TESTS.put("machine_control_fault_event", MachineControlGameTests::faultEvent);
        TESTS.put("machine_control_statistics", MachineControlGameTests::statistics);
        TESTS.put("machine_control_quarry_footprint", MachineControlGameTests::quarryFootprint);
        TESTS.put("machine_control_array_operations", MachineControlGameTests::arrayOperations);
        TESTS.put("machine_control_box_takes_over", MachineControlGameTests::boxTakesOver);
        TESTS.put("machine_control_single_block_roles", MachineControlGameTests::singleBlockRoles);
        TESTS.put("machine_control_array_roles", MachineControlGameTests::multiblockRoles);
        TESTS.put("gas_api_registry", GasApiGameTests::registry);
        TESTS.put("gas_api_cylinder_tank", GasApiGameTests::cylinderTank);
        TESTS.put("gas_api_machine_tanks", GasApiGameTests::machineTanks);
        TESTS.put("gas_api_machine_coverage", GasApiGameTests::machineCoverage);
        TESTS.put("gas_api_items", GasApiGameTests::items);
        SOLAR_TESTS.put("solar_zero_at_night", SolarGameTests::zeroAtNight);
        SOLAR_TESTS.put("solar_controller_rebuild", SolarGameTests::controllerRebuild);
        SOLAR_TESTS.put("solar_peak_at_noon", SolarGameTests::peakAtNoon);
        SOLAR_TESTS.put("solar_rain_reduces_output", SolarGameTests::rainReducesOutput);
        SOLAR_TESTS.put("solar_thunder_stows_panel", SolarGameTests::thunderStowsPanel);
        SOLAR_TESTS.put("solar_shading_one_collector", SolarGameTests::shadingOneCollector);
        SOLAR_TESTS.put("solar_north_south_beats_east_west", SolarGameTests::northSouthBeatsEastWest);
        SOLAR_TESTS.put("solar_boiler_grades", SolarGameTests::boilerGrades);
        SOLAR_TESTS.put("solar_no_sky", SolarGameTests::noSky);
        TESTS.put("nuclear_ores", NuclearGameTests::ores);
        TESTS.put("nuclear_veins", NuclearGameTests::veins);
        TESTS.put("nuclear_chemistry", NuclearGameTests::chemistry);
        TESTS.put("nuclear_enrichment_math", NuclearGameTests::enrichmentMath);
        TESTS.put("nuclear_cascade_enriches", NuclearGameTests::cascadeEnriches);
        TESTS.put("nuclear_cascade_reenriches_tails", NuclearGameTests::cascadeReenrichesTails);
        TESTS.put("nuclear_cascade_forms_whole_floor", NuclearGameTests::cascadeFormsWholeFloor);
        TESTS.put("nuclear_corrosive_storage", NuclearGameTests::corrosiveStorage);
        TESTS.put("fission_reactor_physics", FissionGameTests::reactorPhysics);
        TESTS.put("fission_fuel_rods", FissionGameTests::fuelRods);
        TESTS.put("fission_fuel_cycle", FissionGameTests::fuelCycle);
        TESTS.put("fission_autopilot", FissionGameTests::autopilot);
        LARGE_TESTS.put("nuclear_turbine_forms", NuclearTurbineGameTests::forms);
        LARGE_TESTS.put("nuclear_turbine_forms_longest", NuclearTurbineGameTests::formsLongest);
        LARGE_TESTS.put("nuclear_turbine_runs_and_trips", NuclearTurbineGameTests::runsAndTrips);
        LARGE_TESTS.put("nuclear_turbine_lubricated_condensing", NuclearTurbineGameTests::lubricatedAndCondensing);
        TESTS.put("nuclear_turbine_rotor_on_shaft", NuclearTurbineGameTests::rotorOnShaft);
        TESTS.put("nuclear_turbine_hitbox_keeps_players_out", NuclearTurbineGameTests::hitboxKeepsPlayersOut);
        LARGE_TESTS.put("helium_turbine_forms", HeliumTurbineGameTests::forms);
        LARGE_TESTS.put("helium_turbine_runs_and_returns_helium", HeliumTurbineGameTests::runsAndReturnsHelium);
        TESTS.put("helium_turbine_rotor_on_shaft", HeliumTurbineGameTests::rotorOnShaft);
        TESTS.put("helium_turbine_hitbox_keeps_players_out", HeliumTurbineGameTests::hitboxKeepsPlayersOut);
        TESTS.put("fission_fuel_fabrication", FissionGameTests::fuelFabrication);
        TESTS.put("fission_contaminated_steam", FissionGameTests::contaminatedSteam);
        TESTS.put("fission_reactor_model", FissionGameTests::reactorModel);
        TESTS.put("fission_steam_generator", FissionGameTests::steamGenerator);
        TESTS.put("fission_heavy_water_tower", FissionGameTests::heavyWaterTower);
        LONG_TESTS.put("fission_reactor_forms", FissionGameTests::reactorForms);
        TESTS.put("fission_reactor_buttons", FissionGameTests::reactorButtons);
        TESTS.put("fusion_plasma", FusionGameTests::plasma);
        TESTS.put("fusion_layout", FusionGameTests::layout);
        TESTS.put("fusion_tritium_and_lithium", FusionGameTests::tritiumAndLithium);
        TESTS.put("fusion_neutron_shielding", FusionGameTests::neutronShielding);
        TESTS.put("fusion_plants", FusionGameTests::plants);
        TESTS.put("nuclear_failures", NuclearSafetyGameTests::failures);
        TESTS.put("nuclear_decay", NuclearSafetyGameTests::decay);
        TESTS.put("nuclear_spent_fuel", NuclearSafetyGameTests::spentFuel);
        TESTS.put("nuclear_waste_recipes", NuclearSafetyGameTests::wasteRecipes);
        TESTS.put("nuclear_advanced_cores", NuclearSafetyGameTests::advancedCores);
        TESTS.put("nuclear_freeze_plug", NuclearSafetyGameTests::freezePlug);
        TESTS.put("nuclear_fallout_layers", NuclearSafetyGameTests::falloutLayers);
        LONG_TESTS.put("nuclear_containment_scan", NuclearSafetyGameTests::containmentScan);
        RADIATION_TESTS.put("nuclear_radiation_field", NuclearGameTests::radiationField);
        RADIATION_TESTS.put("nuclear_hazmat_and_dose", NuclearGameTests::hazmatAndDose);
        RADIATION_TESTS.put("nuclear_low_radiation_dose", NuclearGameTests::lowRadiationDose);
        TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        RADIATION_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        SOLAR_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        OIL_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        LONG_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        FLAKY_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        LARGE_TESTS.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
        FUNCTIONS.register(JADE_PARITY, () -> JadeParityGameTests::multiblocks);
    }

    private ArcforgeGameTests() {}

    public static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(ArcforgeGameTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(environment, Level.OVERWORLD, Identifier.withDefaultNamespace("empty"),
                600, 0, true, Rotation.NONE, false, 1, 1, false, 8);
        TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(function(name), data)));
        TestData<Holder<TestEnvironmentDefinition<?>>> longData = new TestData<>(environment, Level.OVERWORLD, Identifier.withDefaultNamespace("empty"),
                1_500, 0, true, Rotation.NONE, false, 1, 1, false, 8);
        LONG_TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(function(name), longData)));
        TestData<Holder<TestEnvironmentDefinition<?>>> flakyData = new TestData<>(environment, Level.OVERWORLD, Identifier.withDefaultNamespace("empty"),
                600, 0, false, Rotation.NONE, false, 1, 1, false, 8);
        FLAKY_TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(function(name), flakyData)));
        SOLAR_TESTS.keySet().forEach(name -> {
            Holder<TestEnvironmentDefinition<?>> own = event.registerEnvironment(id(name));
            event.registerTest(id(name), new FunctionGameTestInstance(function(name), new TestData<>(own, Level.OVERWORLD,
                    Identifier.withDefaultNamespace("empty"), 1_500, 0, true, Rotation.NONE, false, 1, 1, true, 8)));
        });
        // Each oil test builds across three chunks (deposits are per chunk), so it gets room enough that no other test's
        // area or barrier walls reach into it; each radiation test gets the same, so no other test's sources are in range.
        Holder<TestEnvironmentDefinition<?>> parity = event.registerEnvironment(id(JADE_PARITY));
        event.registerTest(id(JADE_PARITY), new FunctionGameTestInstance(function(JADE_PARITY), new TestData<>(parity, Level.OVERWORLD,
                Identifier.withDefaultNamespace("empty"), 6_000, 0, true, Rotation.NONE, false, 1, 1, false, 48)));
        java.util.stream.Stream.of(OIL_TESTS, RADIATION_TESTS, LARGE_TESTS).flatMap(tests -> tests.keySet().stream()).forEach(name -> {
            Holder<TestEnvironmentDefinition<?>> own = event.registerEnvironment(id(name));
            event.registerTest(id(name), new FunctionGameTestInstance(function(name), new TestData<>(own, Level.OVERWORLD,
                    Identifier.withDefaultNamespace("empty"), 600, 0, true, Rotation.NONE, false, 1, 1, false, 48)));
        });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Arcforge.MODID, path);
    }

    private static ResourceKey<Consumer<GameTestHelper>> function(String path) {
        return ResourceKey.create(Registries.TEST_FUNCTION, id(path));
    }

    // Clicking a redstone button sends a container button packet; the server must apply the mode
    // and the synced menu data must report it back.
    @SuppressWarnings("removal")
    private static void redstoneButtons(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 1, 0);
        helper.setBlock(pos, ModBlocks.GEOTHERMAL_PLANT.get());
        GeothermalPlantBlockEntity plant = helper.getBlockEntity(pos, GeothermalPlantBlockEntity.class);

        ServerPlayer player = TestFixtures.player(helper);
        BlockPos absolute = helper.absolutePos(pos);
        player.snapTo(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        // The mock connection can't receive NeoForge's open-screen payload, so attach the server menu directly.
        GeothermalPlantMenu menu = (GeothermalPlantMenu) plant.createMenu(1, player.getInventory(), player);
        player.containerMenu = menu;

        // Lava next to the plant makes it heat up, which toggles the LIT block state while ticking.
        helper.setBlock(pos.east(), net.minecraft.world.level.block.Blocks.LAVA);

        var sequence = helper.startSequence();
        for (RedstoneMode mode : new RedstoneMode[] { RedstoneMode.LOW, RedstoneMode.HIGH, RedstoneMode.IGNORE }) {
            sequence.thenExecute(() -> player.connection.handleContainerButtonClick(
                            new ServerboundContainerButtonClickPacket(menu.containerId, GeothermalPlantMenu.redstoneButtonId(mode))))
                    .thenIdle(40)
                    .thenExecute(() -> {
                        GeothermalPlantBlockEntity current = helper.getBlockEntity(pos, GeothermalPlantBlockEntity.class);
                        helper.assertTrue(current == plant, "Block entity was replaced while ticking");
                        helper.assertTrue(current.getRedstoneMode() == mode, "Block entity mode is " + current.getRedstoneMode() + ", expected " + mode);
                        helper.assertTrue(menu.getRedstoneMode() == mode, "Menu data reports " + menu.getRedstoneMode() + ", expected " + mode);
                    });
        }
        sequence.thenSucceed();
    }

    // The front face is configurable like any other, and "clear all" sets every face to none.
    @SuppressWarnings("removal")
    private static void sideConfigButtons(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 1, 0);
        helper.setBlock(pos, ModBlocks.GEOTHERMAL_PLANT.get());
        GeothermalPlantBlockEntity plant = helper.getBlockEntity(pos, GeothermalPlantBlockEntity.class);
        ServerPlayer player = TestFixtures.player(helper);
        BlockPos absolute = helper.absolutePos(pos);
        player.snapTo(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        GeothermalPlantMenu menu = (GeothermalPlantMenu) plant.createMenu(1, player.getInventory(), player);
        player.containerMenu = menu;

        // Front starts as none; one "next" click makes it an input.
        player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(menu.containerId,
                GeothermalPlantMenu.sideButtonId(RelativeSide.FRONT, SideConfig.ACTION_NEXT)));
        helper.assertTrue(plant.getSideMode(RelativeSide.FRONT) == SideMode.INPUT, "Front is " + plant.getSideMode(RelativeSide.FRONT) + ", expected INPUT");
        helper.assertTrue(menu.getSideMode(RelativeSide.FRONT) == SideMode.INPUT, "Menu reports front as " + menu.getSideMode(RelativeSide.FRONT));
        var facing = helper.getBlockState(pos).getValue(net.zagdrath.arcforge.block.machine.GeothermalPlantBlock.FACING);
        helper.assertTrue(plant.getFluidHandler(facing) != null, "Front input face does not expose the lava tank");

        player.connection.handleContainerButtonClick(new ServerboundContainerButtonClickPacket(menu.containerId, GeothermalPlantMenu.BUTTON_CLEAR_SIDES));
        for (RelativeSide side : RelativeSide.values()) {
            helper.assertTrue(plant.getSideMode(side) == SideMode.NONE, side + " is " + plant.getSideMode(side) + " after clear all");
        }
        helper.assertTrue(plant.getHeatHandler(facing.getOpposite()) == null, "Back still exposes heat after clear all");
        helper.succeed();
    }
}
