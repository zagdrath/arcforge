/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.registry.ModDataComponents;
import net.zagdrath.arcforge.registry.ModFluids;

// Hot Exhaust Gas: what a Gas Turbine Array blows out of its Exhaust ports, for a Heat Recovery Steam Generator. Each
// stack carries its state (ModDataComponents.EXHAUST_GAS): its temperature, and the Carbon Dioxide from a carbon fuel
// travelling with it (the Flue Gas share, in mB for every 1,000 mB of gas), so the HRSG's stack can give that out. Its
// heat follows the temperature: heatPerMbPerDegree HU a mB for each °C above the HRSG's stack temperature, the most an
// HRSG can take out of it. Tanks and conduits only merge equal stacks, so the temperature is held to STEP °C (and a
// fuel's exhaust is always the same): gas at another temperature waits for its own tank.
//
// Without a component a stack counts as DEFAULT (exhaust at 600 °C with no carbon), so a bucket-less creative fill or
// another mod's insert still means something.
public final class ExhaustGas {
    public static final int STEP = 5;
    public static final int MAX_CELSIUS = 3_000;
    public static final State DEFAULT = new State(600, 0);

    // Temperature in °C, and Carbon Dioxide in mB per 1,000 mB of gas.
    public record State(int celsius, int carbonDioxide) {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, MAX_CELSIUS).fieldOf("celsius").forGetter(State::celsius),
                Codec.intRange(0, 1_000_000).optionalFieldOf("carbon_dioxide", 0).forGetter(State::carbonDioxide))
                .apply(i, State::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::celsius,
                ByteBufCodecs.VAR_INT, State::carbonDioxide,
                State::new);
    }

    private ExhaustGas() {}

    public static boolean is(FluidResource resource) {
        return !resource.isEmpty() && resource.is(ModFluids.HOT_EXHAUST_GAS.get());
    }

    // The gas at this temperature (held to the STEP grid and 0..MAX_CELSIUS) carrying this much Carbon Dioxide.
    public static FluidResource of(int celsius, int carbonDioxide) {
        FluidStack stack = new FluidStack(ModFluids.HOT_EXHAUST_GAS.get(), 1);
        stack.set(ModDataComponents.EXHAUST_GAS.get(), new State(snap(celsius), Math.max(0, carbonDioxide)));
        return FluidResource.of(stack);
    }

    public static int snap(int celsius) {
        return Math.max(0, Math.min(MAX_CELSIUS, Math.round(celsius / (float) STEP) * STEP));
    }

    public static State state(FluidResource resource) {
        if (!is(resource)) {
            return DEFAULT;
        }
        State state = resource.toStack(1).get(ModDataComponents.EXHAUST_GAS.get());
        return state != null ? state : DEFAULT;
    }

    public static int celsius(FluidResource resource) {
        return state(resource).celsius();
    }

    // HU in a mB of gas at this temperature: what an HRSG takes out of it cooling it to the stack.
    public static double heatPerMb(int celsius) {
        return Math.max(0.0, ArcforgeConfig.HRSG_GAS_HEAT_PER_DEGREE.getAsDouble() * (celsius - ArcforgeConfig.HRSG_STACK_TEMPERATURE.getAsInt()));
    }

    public static double heatPerMb(FluidResource resource) {
        return heatPerMb(celsius(resource));
    }

    // mB of gas that carries this much heat at this temperature (0 when it carries none).
    public static double mbFor(double hu, int celsius) {
        double per = heatPerMb(celsius);
        return per > 0 ? hu / per : 0.0;
    }
}
