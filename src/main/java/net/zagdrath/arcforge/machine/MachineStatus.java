/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.zagdrath.arcforge.Arcforge;

// Status shown on a machine's GUI screen, with its matching LED sprite.
public enum MachineStatus {
    RUNNING("running", "led_running"),
    FULL("full", "led_idle"),
    NO_FUEL("no_fuel", "led_blocked"),
    DISABLED("disabled", "led_off"),
    NO_LAVA("no_lava", "led_blocked"),
    NO_HEAT("no_heat", "led_blocked"),
    CRUSHING("crushing", "led_running"),
    IDLE("idle", "led_idle"),
    NO_POWER("no_power", "led_blocked"),
    OUTPUT_FULL("output_full", "led_blocked"),
    SMELTING("smelting", "led_running"),
    FIBERIZING("fiberizing", "led_running"),
    TOO_COLD("too_cold", "led_blocked"),
    INFUSING("infusing", "led_running"),
    NO_FLUID("no_fluid", "led_blocked"),
    BURNING("burning", "led_running"),
    PRESSING("pressing", "led_running"),
    NO_DIE("no_die", "led_blocked"),
    PUMPING("pumping", "led_running"),
    NO_SOURCE("no_source", "led_blocked"),
    TANK_FULL("tank_full", "led_blocked"),
    BOILING("boiling", "led_running"),
    HEATING("heating", "led_idle"),
    NO_WATER("no_water", "led_blocked"),
    STEAM_FULL("steam_full", "led_blocked"),
    GENERATING("generating", "led_running"),
    NO_STEAM("no_steam", "led_blocked"),
    SPINNING_UP("spinning_up", "led_running"),
    COASTING("coasting", "led_idle"),
    NO_FEED("no_feed", "led_blocked"),
    NOT_FORMED("not_formed", "led_off"),
    // The Solar Thermal Array.
    TRACKING("tracking", "led_running"),
    STOWED("stowed", "led_blocked"),
    NIGHT("night", "led_idle"),
    NO_SKY("no_sky", "led_blocked"),
    // The Arc Melter.
    MELTING("melting", "led_running"),
    // The Chemical Reactor.
    REACTING("reacting", "led_running"),
    MISSING_FLUID("missing_fluid", "led_blocked"),
    // The Superheater and Condenser Arrays.
    SUPERHEATING("superheating", "led_running"),
    CONDENSING("condensing", "led_running"),
    // The Electrolyzer.
    SPLITTING("splitting", "led_running"),
    // The Assembler.
    CRAFTING("crafting", "led_running"),
    NO_PATTERN("no_pattern", "led_idle"),
    MISSING_ITEMS("missing_items", "led_blocked"),
    // The Block Breaker.
    BREAKING("breaking", "led_running"),
    CANNOT_BREAK("cannot_break", "led_blocked"),
    NOTHING_TO_BREAK("nothing_to_break", "led_idle"),
    // The Block Placer.
    PLACING("placing", "led_running"),
    FRONT_BLOCKED("front_blocked", "led_blocked"),
    NOTHING_TO_PLACE("nothing_to_place", "led_idle"),
    // The Vacuum Collector.
    COLLECTING("collecting", "led_running"),
    // Pulse redstone mode, between pulses.
    WAITING_PULSE("waiting_pulse", "led_idle"),
    // The Arc Quarry.
    MINING("mining", "led_running"),
    SCANNING("scanning", "led_running"),
    OUT_OF_REPLACE("out_of_replace", "led_blocked"),
    WAITING_CHUNK("waiting_chunk", "led_blocked"),
    FINISHED("finished", "led_idle"),
    STOPPED("stopped", "led_off"),
    // The Fermenter.
    FERMENTING("fermenting", "led_running"),
    // The Gas Turbine Array.
    SPOOLING("spooling", "led_running"),
    IGNITING("igniting", "led_running"),
    FLAMEOUT("flameout", "led_blocked"),
    INTAKE_SHUT("intake_shut", "led_blocked"),
    NO_SIGNAL("no_signal", "led_off"),
    // A Firebox or Fuel Burner burning with oxygen.
    OXY_FUEL("oxy_fuel", "led_running"),
    // The same, on Oxy-Acetylene.
    OXY_ACETYLENE("oxy_acetylene", "led_running"),
    // Farm processing: the Mill, the Seed Extractor and the Grain Dryer (the Oil Press says PRESSING).
    MILLING("milling", "led_running"),
    EXTRACTING("extracting", "led_running"),
    DRYING("drying", "led_running"),
    // The Electric Composter.
    COMPOSTING("composting", "led_running"),
    // Farm chemistry: the Air Separator (NO_AIR in the End), the Haber Reactor and the Biogas Digester.
    SEPARATING("separating", "led_running"),
    NO_AIR("no_air", "led_blocked"),
    SYNTHESIZING("synthesizing", "led_running"),
    DIGESTING("digesting", "led_running"),
    // The automated farms: the Glass Cloche, Grow Chamber and Hydroponic Cell.
    GROWING("growing", "led_running"),
    NO_SOIL("no_soil", "led_idle"),
    CANT_GROW("cant_grow", "led_blocked"),
    NO_NUTRIENTS("no_nutrients", "led_blocked"),
    // The Greenhouse Array (TOO_COLD for cold air too).
    NO_CROPS("no_crops", "led_idle"),
    NO_LIGHT("no_light", "led_idle"),
    TOO_HOT("too_hot", "led_blocked"),
    // The Thermal Evaporator Array (TOO_COLD below 100°C, NO_FLUID when its input is empty).
    EVAPORATING("evaporating", "led_running"),
    // The Infuser, for a recipe that takes an additive (Pine Resin) it doesn't have.
    NO_ADDITIVE("no_additive", "led_blocked"),
    // The Vulcanizer (TOO_COLD below 140°C).
    VULCANIZING("vulcanizing", "led_running"),
    // The Battery Array: taking in more than it gives out, or giving out more (FULL, IDLE and DISABLED otherwise).
    CHARGING("charging", "led_running"),
    DISCHARGING("discharging", "led_running"),
    // The Hydrothermal Carbonizer (TOO_COLD below 200°C, NO_WATER without water).
    CARBONIZING("carbonizing", "led_running"),
    // The Tree Cutter: felling a tree, planting a sapling, or waiting with nothing grown and no sapling to plant.
    FELLING("felling", "led_running"),
    PLANTING("planting", "led_running"),
    GROWING_TREES("growing_trees", "led_idle"),
    NO_SAPLINGS("no_saplings", "led_idle"),
    // Carbon capture: the Carbon Reclaimer at work, the Gasifier at work (NO_STEAM without steam, TOO_COLD under
    // 800°C), and the Fischer-Tropsch Reactor without iron or nickel dust in its catalyst slot (it shows SYNTHESIZING
    // at work, TOO_COLD under 200°C and TOO_HOT over 350°C).
    RECLAIMING("reclaiming", "led_running"),
    GASIFYING("gasifying", "led_running"),
    NO_CATALYST("no_catalyst", "led_blocked"),
    // The Sifter at work, and without a mesh. (The Diamond Press shows PRESSING, TOO_COLD under 1,400°C.)
    SIFTING("sifting", "led_running"),
    NO_MESH("no_mesh", "led_blocked"),
    // The Steam Boiler Array blowing off overpressure: steam that doesn't fit its full tank, or heat past its band.
    VENTING("venting", "led_idle"),
    // Switched off through the machine control API (docs/API.md), whatever its redstone mode.
    SWITCHED_OFF("switched_off", "led_off"),
    // The Distillation Array with a feed its height makes nothing from (Crude Oil needs 6 blocks).
    TOO_SHORT("too_short", "led_blocked"),
    // The Oil Derrick at work, without oil under it (the Pumpjack too), and out of Steel Pipe. (The Pumpjack shows
    // PUMPING.)
    DRILLING("drilling", "led_running"),
    NO_OIL("no_oil", "led_blocked"),
    NO_PIPE("no_pipe", "led_blocked"),
    // The refinery's downstream units, the Flare Stack and the Diesel Generator.
    CRACKING("cracking", "led_running"),
    REFORMING("reforming", "led_running"),
    COKING("coking", "led_running"),
    BLENDING("blending", "led_running"),
    FLARING("flaring", "led_running"),
    THROTTLED("throttled", "led_idle"),
    // Sour crude and natural gas: the Hydrotreater, the Sulfur Recovery Unit and the Steam Methane Reformer at work, and
    // the second feeds they can lack.
    HYDROTREATING("hydrotreating", "led_running"),
    RECOVERING_SULFUR("recovering_sulfur", "led_running"),
    STEAM_REFORMING("steam_reforming", "led_running"),
    NO_HYDROGEN("no_hydrogen", "led_blocked"),
    NO_OXYGEN("no_oxygen", "led_blocked"),
    // The Steam Cracker at work.
    STEAM_CRACKING("steam_cracking", "led_running"),
    // The Gas Centrifuge Cascade at work, with feed it can't enrich to its target (already as rich, or no richer than
    // its tails), and with product or tails of another assay still in its tanks.
    ENRICHING("enriching", "led_running"),
    FEED_TOO_RICH("feed_too_rich", "led_blocked"),
    // The cascade's feed is no richer than its tails assay (Depleted UF6 with the tails left at 0.25%).
    FEED_TOO_LEAN("feed_too_lean", "led_blocked"),
    ASSAY_MISMATCH("assay_mismatch", "led_blocked"),
    // The Fission Reactor: critical (making power), subcritical (shut down or starting up), tripped (its rods dropped
    // in by the protection system), and with its core damaged (the fuel melted). The Heavy Water Tower: exchanging.
    CRITICAL("critical", "led_running"),
    SUBCRITICAL("subcritical", "led_idle"),
    SCRAMMED("scrammed", "led_blocked"),
    CORE_DAMAGED("core_damaged", "led_blocked"),
    EXCHANGING("exchanging", "led_running"),
    // The waste and reprocessing machines: the Waste Compactor (without an empty Waste Drum), the Vitrification Plant
    // (without glass), the PUREX Plant (without acid or solvent, with a rod for the other mode, with a rod still too hot
    // to dissolve). A reactor's core destroyed (its vessel burst or blown apart).
    COMPACTING("compacting", "led_running"),
    NO_DRUM("no_drum", "led_blocked"),
    VITRIFYING("vitrifying", "led_running"),
    NO_GLASS("no_glass", "led_blocked"),
    REPROCESSING("reprocessing", "led_running"),
    NO_ACID("no_acid", "led_blocked"),
    NO_SOLVENT("no_solvent", "led_blocked"),
    WRONG_MODE("wrong_mode", "led_blocked"),
    ROD_TOO_HOT("rod_too_hot", "led_blocked"),
    DESTROYED("destroyed", "led_blocked"),
    // The Electric Enchanter: at work, short of Lapis or Liquid Experience, or with no target enchantments set.
    ENCHANTING("enchanting", "led_running"),
    NO_LAPIS("no_lapis", "led_blocked"),
    NO_EXPERIENCE("no_experience", "led_blocked"),
    NO_TARGET("no_target", "led_idle"),
    // The Nuclear Steam Turbine: tripped on low steam flow, coasting down until the steam holds over its minimum.
    TRIPPED("tripped", "led_blocked"),
    // The fusion tier: a plasma burning, a reactor working through its start-up, and the cryogenic and tritium machines.
    FUSING("fusing", "led_running"),
    STARTING("starting", "led_idle"),
    LIQUEFYING("liquefying", "led_running"),
    DISTILLING("distilling", "led_running"),
    BAKING("baking", "led_running"),
    NO_ROD("no_rod", "led_blocked"),
    WAITING_SHUTDOWN("waiting_shutdown", "led_idle"),
    // The Electron Beam Accelerator at work.
    IRRADIATING("irradiating", "led_running"),
    // A Pumpjack over a deposit whose gas cap still holds gas: it flows the gas first, under the cap's pressure and with
    // no FE, before any oil. (Last: the Arc Quarry saves its status by ordinal.)
    FLOWING_GAS("flowing_gas", "led_running");

    private final String name;
    private final String led;

    MachineStatus(String name, String led) {
        this.name = name;
        this.led = led;
    }

    public Component getDescription() {
        return Component.translatable("gui.arcforge.status." + name);
    }

    // LED sprite inside the given machine's sprite folder, e.g. container/geothermal_plant/led_running.
    public Identifier getLedSprite(String machine) {
        return Identifier.fromNamespaceAndPath(Arcforge.MODID, "container/" + machine + "/" + led);
    }

    public static MachineStatus byId(int id) {
        MachineStatus[] values = values();
        return id >= 0 && id < values.length ? values[id] : NO_FUEL;
    }
}
