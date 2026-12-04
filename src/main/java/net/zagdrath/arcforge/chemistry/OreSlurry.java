/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.chemistry;

import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.registry.ModItems;

// Every ore on the processing ladder (1x to 5x; see the Handbook's Ore Processing page and tools/ore_ladder_gen.py, which
// writes its recipes): the metals, the gem ores and the minerals. Each has a Dirty Slurry and a Slurry (its own fluids,
// dirty_<name>_slurry and <name>_slurry, drawn with one greyscale texture in its tint) and four items, one per rung
// (see OreForm): Concentrate, Amalgam, Clump and Grit. Its product is what the ladder ends in: the dust that smelts into
// the ingot or crystal, or the gem or resource itself.
// The products are looked up lazily: ModItems builds the slurry buckets and the rung items from this enum.
public enum OreSlurry {
    IRON("iron", 0xFFB08A6E, () -> ModItems.IRON_DUST.get()),
    COPPER("copper", 0xFFC0683E, () -> ModItems.COPPER_DUST.get()),
    GOLD("gold", 0xFFD6A93A, () -> ModItems.GOLD_DUST.get()),
    SILVER("silver", 0xFFA8B6C8, () -> ModItems.SILVER_DUST.get()),
    NICKEL("nickel", 0xFFB8AC72, () -> ModItems.NICKEL_DUST.get()),
    TUNGSTEN("tungsten", 0xFF6E7680, () -> ModItems.TUNGSTEN_DUST.get()),
    BISMUTH("bismuth", 0xFFB89CB8, () -> ModItems.BISMUTH_DUST.get()),
    LEAD("lead", 0xFF7C8496, () -> ModItems.LEAD_DUST.get()),
    URANINITE("uraninite", 0xFF4E6A3A, () -> ModItems.URANINITE_DUST.get()),
    ARCITE("arcite", 0xFF3D92A7, () -> ModItems.ARCITE_DUST.get()),
    ANCIENT_DEBRIS("ancient_debris", 0xFF70544A, () -> ModItems.ANCIENT_DEBRIS_DUST.get()),
    FLUORITE("fluorite", 0xFF8E5DBE, () -> ModItems.FLUORITE_DUST.get()),
    IOLITE("iolite", 0xFF5B4CA8, () -> ModItems.IOLITE_DUST.get()),
    NETHER_QUARTZ("nether_quartz", 0xFFCCBEB9, () -> ModItems.NETHER_QUARTZ_DUST.get()),
    DIAMOND("diamond", 0xFF5FD8D0, () -> Items.DIAMOND),
    EMERALD("emerald", 0xFF2FBF62, () -> Items.EMERALD),
    LAPIS("lapis", 0xFF2E55B4, () -> Items.LAPIS_LAZULI),
    REDSTONE("redstone", 0xFFC2281C, () -> Items.REDSTONE),
    COAL("coal", 0xFF303236, () -> Items.COAL),
    SALT("salt", 0xFFC9CDD3, () -> ModItems.SALT.get()),
    SPODUMENE("spodumene", 0xFF769784, () -> ModItems.SPODUMENE_DUST.get()),
    SULFUR("sulfur", 0xFFB3A042, () -> ModItems.SULFUR_DUST.get());

    private final String metal;
    private final int tint;
    private final Supplier<? extends Item> dust;

    OreSlurry(String metal, int tint, Supplier<? extends Item> dust) {
        this.metal = metal;
        this.tint = tint;
        this.dust = dust;
    }

    // The material's name in its fluids and rung items (iron, nether_quartz, ancient_debris).
    public String metal() {
        return metal;
    }

    // The clean slurry's registry name, e.g. iron_slurry.
    public String fluidName() {
        return metal + "_slurry";
    }

    // The dirty slurry's registry name, e.g. dirty_iron_slurry.
    public String dirtyFluidName() {
        return "dirty_" + metal + "_slurry";
    }

    // A rung item's registry name, e.g. iron_clump.
    public String itemName(OreForm form) {
        return metal + "_" + form.suffix();
    }

    // ARGB, for the fluid in the world, buckets, tanks and GUIs.
    public int tint() {
        return tint;
    }

    // ARGB, the dirty slurry's: the tint halfway to a muddy grey.
    public int dirtyTint() {
        int r = ((tint >> 16 & 0xFF) + 0x5A) / 2, g = ((tint >> 8 & 0xFF) + 0x56) / 2, b = ((tint & 0xFF) + 0x4C) / 2;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    // What the ladder ends in: the dust, gem or resource.
    public Item dust() {
        return dust.get();
    }

    public Fluid fluid() {
        return ModFluids.slurry(this).source().get();
    }

    public Fluid dirtyFluid() {
        return ModFluids.dirtySlurry(this).source().get();
    }

    // The rung item (the Concentrate, Amalgam, Clump or Grit).
    public Item item(OreForm form) {
        return ModItems.oreForm(this, form).get();
    }
}
