/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.recipe;

import java.util.Optional;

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
import net.zagdrath.arcforge.registry.ModRecipes;

// Melting a worn metal tool, weapon or piece of armour back down in the Arcforge Furnace Array (only there: the coke
// furnace doesn't recycle). The item goes in a lane's metal slot, with no additives and no coke. What comes back is
// "count" of "result" (the metal it was made of) scaled by how much of it is left: count x remaining durability / max
// durability. The whole items come out as "result"; the rest, if "nugget" is set, as that many ninths in nuggets
// (floored). An undamaged item gives the full count, an item with nothing left gives one Slag and no metal, and an item
// without durability counts as undamaged. Enchantments are lost. "byproduct" (none by default) is added on top, as the
// smelting recipes' slag is. Like a smelt it only progresses at or above min_temp, and takes "time" ticks (times the
// array's timeMultiplier).
public record RecyclingRecipe(Ingredient ingredient, ItemStackTemplate result, int count, Optional<ItemStackTemplate> nugget, int minHeat, int time,
        Optional<ItemStackTemplate> byproduct) implements Recipe<SingleRecipeInput> {
    public static final int DEFAULT_TIME = 300;
    public static final int DEFAULT_MIN_HEAT = 1_200;
    // Nuggets to an ingot (or a gem to its nuggets).
    public static final int NUGGETS = 9;

    public static final MapCodec<RecyclingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(RecyclingRecipe::ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(RecyclingRecipe::result),
            ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(RecyclingRecipe::count),
            ItemStackTemplate.CODEC.optionalFieldOf("nugget").forGetter(RecyclingRecipe::nugget),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min_temp", DEFAULT_MIN_HEAT).forGetter(RecyclingRecipe::minHeat),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(RecyclingRecipe::time),
            ItemStackTemplate.CODEC.optionalFieldOf("byproduct").forGetter(RecyclingRecipe::byproduct))
            .apply(i, RecyclingRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<ItemStackTemplate>> OPTIONAL_TEMPLATE =
            ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC);

    public static final StreamCodec<RegistryFriendlyByteBuf, RecyclingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.ingredient());
                ItemStackTemplate.STREAM_CODEC.encode(buf, recipe.result());
                ByteBufCodecs.VAR_INT.encode(buf, recipe.count());
                OPTIONAL_TEMPLATE.encode(buf, recipe.nugget());
                ByteBufCodecs.VAR_INT.encode(buf, recipe.minHeat());
                ByteBufCodecs.VAR_INT.encode(buf, recipe.time());
                OPTIONAL_TEMPLATE.encode(buf, recipe.byproduct());
            },
            buf -> new RecyclingRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(buf), ItemStackTemplate.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), OPTIONAL_TEMPLATE.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), OPTIONAL_TEMPLATE.decode(buf)));

    // What one item gives back: the whole results, the nuggets for the rest, and whether it was worn out (then one Slag).
    public record Return(int whole, int nuggets, boolean wornOut) {}

    // count x remaining / max, in ninths when there's a nugget: the whole part as results, the rest as nuggets.
    public Return returnFor(ItemStack stack) {
        int max = stack.getMaxDamage();
        if (!stack.isDamageableItem() || max <= 0) {
            return new Return(count, 0, false);
        }
        int remaining = Math.max(0, max - stack.getDamageValue());
        if (remaining == 0) {
            return new Return(0, 0, true);
        }
        long ninths = (long) count * NUGGETS * remaining / max;
        int whole = (int) (ninths / NUGGETS);
        int nuggets = nugget.isPresent() ? (int) (ninths % NUGGETS) : 0;
        if (nugget.isEmpty()) {
            whole = (int) ((long) count * remaining / max);
        }
        // Nothing whole and no nugget to give: as good as worn out.
        if (whole == 0 && nuggets == 0) {
            return new Return(0, 0, true);
        }
        return new Return(whole, nuggets, false);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return result.create();
    }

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
    public RecipeSerializer<RecyclingRecipe> getSerializer() {
        return ModRecipes.RECYCLING_SERIALIZER.get();
    }

    @Override
    public RecipeType<RecyclingRecipe> getType() {
        return ModRecipes.RECYCLING.get();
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
