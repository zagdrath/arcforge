/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.multiblock;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.zagdrath.arcforge.blockentity.multiblock.InductionFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModMenuTypes;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;

// Served by the centre casing of an Induction Furnace Array; opened from any of its casings.
public class InductionFurnaceArrayMenu extends MachineMenu {
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_USAGE = 2;
    public static final int DATA_SPEED_TENTHS = 3;
    public static final int DATA_POWER_SAVING = 4;
    public static final int DATA_STATUS = 5;
    public static final int DATA_REDSTONE_MODE = 6;
    public static final int DATA_SIDE_CONFIG = 7;
    public static final int DATA_PROGRESS_FIRST = 8;
    public static final int DATA_TOTAL_FIRST = DATA_PROGRESS_FIRST + InductionFurnaceArrayBlockEntity.LANES;
    // The Liquid Experience banked, and its tank (added after the lanes).
    public static final int DATA_XP = DATA_TOTAL_FIRST + InductionFurnaceArrayBlockEntity.LANES;
    public static final int DATA_XP_CAPACITY = DATA_XP + 1;
    // The Mercury retorting gave back: its fluid id (-1 empty), amount and the tank's size.
    public static final int DATA_MERCURY_FLUID = DATA_XP_CAPACITY + 1;
    public static final int DATA_MERCURY_AMOUNT = DATA_MERCURY_FLUID + 1;
    public static final int DATA_MERCURY_CAPACITY = DATA_MERCURY_AMOUNT + 1;
    public static final int DATA_VALUES = DATA_MERCURY_CAPACITY + 1;

    // Slot positions from induction_furnace_array_gui_layout.json: one row per lane.
    public static final int INPUT_X = 31, OUTPUT_X = 83, FIRST_LANE_Y = 19, LANE_PITCH = 18;

    // Client constructor, called with the centre's position written by the server.
    public InductionFurnaceArrayMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(), InductionFurnaceArrayBlockEntity.clientItems(),
                WideIntContainerData.client(DATA_VALUES), player -> {});
    }

    // onTakeOutput: pays out the stored XP when a player takes smelted items.
    public InductionFurnaceArrayMenu(int containerId, Inventory inventory, BlockPos pos, MachineItemHandler items, ContainerData data,
            Consumer<Player> onTakeOutput) {
        super(ModMenuTypes.INDUCTION_FURNACE_ARRAY.get(), containerId, inventory, pos, items, data, DATA_VALUES,
                ModBlocks.INDUCTION_FURNACE_ARRAY_CASING.get());
        for (int lane = 0; lane < InductionFurnaceArrayBlockEntity.LANES; lane++) {
            int y = FIRST_LANE_Y + lane * LANE_PITCH;
            addMachineSlot(InductionFurnaceArrayBlockEntity.inputSlot(lane), INPUT_X, y);
            addOutputSlot(InductionFurnaceArrayBlockEntity.outputSlot(lane), OUTPUT_X, y, onTakeOutput);
        }
        finish(inventory);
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

    // How much faster each lane is than an Induction Furnace, in tenths (20 = x2).
    public int getSpeedTenths() {
        return value(DATA_SPEED_TENTHS);
    }

    public int getPowerSaving() {
        return value(DATA_POWER_SAVING);
    }

    public int getProgress(int lane) {
        return value(DATA_PROGRESS_FIRST + lane);
    }

    public int getTotal(int lane) {
        return value(DATA_TOTAL_FIRST + lane);
    }

    // The Liquid Experience banked, and its tank.
    public int getXp() {
        return value(DATA_XP);
    }

    public int getXpCapacity() {
        return value(DATA_XP_CAPACITY);
    }

    public net.minecraft.world.level.material.Fluid getMercuryFluid() {
        int id = value(DATA_MERCURY_FLUID);
        return id < 0 ? net.minecraft.world.level.material.Fluids.EMPTY : net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(id);
    }

    public int getMercuryAmount() {
        return value(DATA_MERCURY_AMOUNT);
    }

    public int getMercuryCapacity() {
        return value(DATA_MERCURY_CAPACITY);
    }
}
