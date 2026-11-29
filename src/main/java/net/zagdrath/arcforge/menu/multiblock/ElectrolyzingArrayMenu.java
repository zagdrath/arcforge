/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.material.Fluid;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.machine.ElectricPumpMenu;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModMenuTypes;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;

// Served by the centre casing of an Electrolyzing Array; opened from any of its casings (220x176, the inventory centred;
// tools/electrolyzing_array_gui_gen.py draws it), built from the Electrolyzer's and the Chemical Reactor Array's: the FE
// gauge and the input tank on the left, a screen with the status, FE/t, each product's mB/t and the three lanes' tracks,
// then the liquid by-product's tank and the two gas tanks with a vent switch under each.
public class ElectrolyzingArrayMenu extends MachineMenu {
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_USAGE = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_REDSTONE_MODE = 4;
    public static final int DATA_SIDE_CONFIG = 5;
    // Each tank: its fluid's registry id (-1 empty) and amount; the input's and the liquid's sizes, the gases' (shared).
    public static final int DATA_INPUT_FLUID = 6;
    public static final int DATA_INPUT = 7;
    public static final int DATA_INPUT_CAPACITY = 8;
    public static final int DATA_PRIMARY_FLUID = 9;
    public static final int DATA_PRIMARY = 10;
    public static final int DATA_SECONDARY_FLUID = 11;
    public static final int DATA_SECONDARY = 12;
    public static final int DATA_GAS_CAPACITY = 13;
    public static final int DATA_LIQUID_FLUID = 14;
    public static final int DATA_LIQUID = 15;
    public static final int DATA_LIQUID_CAPACITY = 16;
    // Bit 0: the primary gas vents; bit 1: the secondary gas vents.
    public static final int DATA_VENT = 17;
    // FE a batch costs now, the floor under it, and the batch's primary gas (mB), for the FE per mB.
    public static final int DATA_COST = 18;
    public static final int DATA_FLOOR = 19;
    public static final int DATA_RECIPE_PRIMARY = 20;
    // mB of each product made in the last second.
    public static final int DATA_MADE_PRIMARY = 21;
    public static final int DATA_MADE_SECONDARY = 22;
    public static final int DATA_MADE_LIQUID = 23;
    // Each lane's progress through its batch, in thousandths (0 idle).
    public static final int DATA_LANE_FIRST = 24;
    public static final int DATA_VALUES = DATA_LANE_FIRST + ElectrolyzingArrayBlockEntity.LANES;

    public static final int BUTTON_VENT_PRIMARY = 200;
    public static final int BUTTON_VENT_SECONDARY = 201;

    public static final int WIDTH = 220, HEIGHT = 176;
    public static final int INVENTORY_X = (WIDTH - 176) / 2 + 8, INVENTORY_Y = 94;

    public ElectrolyzingArrayMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(), ElectrolyzingArrayBlockEntity.clientItems(), WideIntContainerData.client(DATA_VALUES));
    }

    public ElectrolyzingArrayMenu(int containerId, Inventory inventory, BlockPos pos, MachineItemHandler items, ContainerData data) {
        super(ModMenuTypes.ELECTROLYZING_ARRAY.get(), containerId, inventory, pos, items, data, DATA_VALUES, ModBlocks.ELECTROLYZING_ARRAY_CASING.get());
        finish(inventory, INVENTORY_X, INVENTORY_Y);
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == BUTTON_VENT_PRIMARY || buttonId == BUTTON_VENT_SECONDARY) {
            boolean primary = buttonId == BUTTON_VENT_PRIMARY;
            access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof ElectrolyzingArrayBlockEntity array) {
                    array.setVenting(primary, !(primary ? array.isVentingPrimary() : array.isVentingSecondary()));
                }
            });
            return true;
        }
        return super.clickMenuButton(player, buttonId);
    }

    @Override
    protected int guiWidth() {
        return WIDTH;
    }

    @Override
    protected int statusIndex() {
        return DATA_STATUS;
    }

    @Override
    protected int redstoneIndex() {
        return DATA_REDSTONE_MODE;
    }

    @Override
    protected int sidesIndex() {
        return DATA_SIDE_CONFIG;
    }

    public int getEnergy() {
        return value(DATA_ENERGY);
    }

    public int getCapacity() {
        return value(DATA_CAPACITY);
    }

    public int getUsage() {
        return value(DATA_USAGE);
    }

    public Fluid getInputFluid() {
        return ElectricPumpMenu.fluid(value(DATA_INPUT_FLUID));
    }

    public int getInput() {
        return value(DATA_INPUT);
    }

    public int getInputCapacity() {
        return value(DATA_INPUT_CAPACITY);
    }

    public Fluid getPrimaryFluid() {
        return ElectricPumpMenu.fluid(value(DATA_PRIMARY_FLUID));
    }

    public int getPrimary() {
        return value(DATA_PRIMARY);
    }

    public Fluid getSecondaryFluid() {
        return ElectricPumpMenu.fluid(value(DATA_SECONDARY_FLUID));
    }

    public int getSecondary() {
        return value(DATA_SECONDARY);
    }

    public int getGasCapacity() {
        return value(DATA_GAS_CAPACITY);
    }

    public Fluid getLiquidFluid() {
        return ElectricPumpMenu.fluid(value(DATA_LIQUID_FLUID));
    }

    public int getLiquid() {
        return value(DATA_LIQUID);
    }

    public int getLiquidCapacity() {
        return value(DATA_LIQUID_CAPACITY);
    }

    public boolean isVentingPrimary() {
        return (value(DATA_VENT) & 1) != 0;
    }

    public boolean isVentingSecondary() {
        return (value(DATA_VENT) & 2) != 0;
    }

    public int getCost() {
        return value(DATA_COST);
    }

    public int getFloor() {
        return value(DATA_FLOOR);
    }

    public int getRecipePrimary() {
        return value(DATA_RECIPE_PRIMARY);
    }

    // mB of a product (0 primary, 1 secondary, 2 liquid) made in the last second.
    public int getMadePerSecond(int product) {
        return value(DATA_MADE_PRIMARY + product);
    }

    // A lane's progress through its batch, 0-1 (0 idle).
    public float getLaneProgress(int lane) {
        return value(DATA_LANE_FIRST + lane) / 1000.0F;
    }
}
