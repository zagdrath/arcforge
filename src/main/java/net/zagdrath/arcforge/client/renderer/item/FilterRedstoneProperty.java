/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.renderer.item;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.conduit.filter.FilterSettings;

// Select item model property "arcforge:filter_redstone": a Conduit Filter's redstone mode, "ignore", "high" or "low"
// (FilterSettings.Redstone). The filter's item model adds its redstone pip for "high" and "low".
public record FilterRedstoneProperty() implements SelectItemModelProperty<FilterSettings.Redstone> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Arcforge.MODID, "filter_redstone");
    public static final SelectItemModelProperty.Type<FilterRedstoneProperty, FilterSettings.Redstone> TYPE =
            SelectItemModelProperty.Type.create(MapCodec.unit(new FilterRedstoneProperty()), FilterSettings.Redstone.CODEC);

    @Override
    public FilterSettings.Redstone get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext displayContext) {
        return FilterSettings.of(stack).redstone();
    }

    @Override
    public Codec<FilterSettings.Redstone> valueCodec() {
        return FilterSettings.Redstone.CODEC;
    }

    @Override
    public SelectItemModelProperty.Type<FilterRedstoneProperty, FilterSettings.Redstone> type() {
        return TYPE;
    }
}
