/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.recipe;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.registry.ModRecipes;

// Electron Beam Accelerator (arcforge:irradiating): `count` (default 1) of the ingredient irradiated into the result
// with `energy` FE over `time` ticks. energy and time are optional and follow machines.processing.electronBeamAccelerator
// when left out.
public record IrradiatingRecipe(Ingredient ingredient, Optional<Integer> count, ItemStackTemplate result, Optional<Integer> energy,
        Optional<Integer> time) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<IrradiatingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(IrradiatingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count").forGetter(IrradiatingRecipe::count),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(IrradiatingRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy").forGetter(IrradiatingRecipe::energy),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time").forGetter(IrradiatingRecipe::time))
            .apply(i, IrradiatingRecipe::new));

    private static final StreamCodec<io.netty.buffer.ByteBuf, Optional<Integer>> OPTIONAL_INT = ByteBufCodecs.optional(ByteBufCodecs.VAR_INT);

    public static final StreamCodec<RegistryFriendlyByteBuf, IrradiatingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.ingredient());
                OPTIONAL_INT.encode(buf, recipe.count());
                ItemStackTemplate.STREAM_CODEC.encode(buf, recipe.result());
                OPTIONAL_INT.encode(buf, recipe.energy());
                OPTIONAL_INT.encode(buf, recipe.time());
            },
            buf -> new IrradiatingRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(buf), OPTIONAL_INT.decode(buf),
                    ItemStackTemplate.STREAM_CODEC.decode(buf), OPTIONAL_INT.decode(buf), OPTIONAL_INT.decode(buf)));

    public int inputCount() {
        return count.orElse(1);
    }

    // FE per operation before Energy upgrades.
    public int energyPerOperation() {
        return energy.orElseGet(ArcforgeConfig.ELECTRON_BEAM_ENERGY_PER_OPERATION::getAsInt);
    }

    // Ticks per operation before Speed upgrades.
    public int ticks() {
        return time.orElseGet(ArcforgeConfig.ELECTRON_BEAM_TIME::getAsInt);
    }

    public boolean test(ItemStack stack) {
        return ingredient.test(stack);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return result.create();
    }

    // Machine recipes stay out of the recipe book.
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<IrradiatingRecipe> getSerializer() {
        return ModRecipes.IRRADIATING_SERIALIZER.get();
    }

    @Override
    public RecipeType<IrradiatingRecipe> getType() {
        return ModRecipes.IRRADIATING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipes.MACHINE_CATEGORY.get();
    }
}
