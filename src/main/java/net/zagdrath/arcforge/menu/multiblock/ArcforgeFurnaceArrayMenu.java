/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModMenuTypes;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;

// Served by the centre casing of an Arcforge Furnace Array; opened from any of its casings (220x230, the inventory
// centred; tools/arcforge_furnace_array_gui_gen.py draws it): the FE gauge and oxygen tank on the left, a screen with the
// status, temperature, FE use and the temperature track (each lane's minimum ticked on it) in the middle, the experience
// tank on the right; under them one row per lane (metal, two additives, its progress, result, slag, a lamp and its
// progress or "Idle"), and the shared coke slot to their left.
public class ArcforgeFurnaceArrayMenu extends MachineMenu {
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_USAGE = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_REDSTONE_MODE = 4;
    public static final int DATA_SIDE_CONFIG = 5;
    public static final int DATA_HEAT = 6;
    public static final int DATA_MAX_HEAT = 7;
    public static final int DATA_OXYGEN = 8;
    public static final int DATA_OXYGEN_CAPACITY = 9;
    // 0: empty, 1: Oxygen, 2: Oxy-Acetylene.
    public static final int DATA_OXYGEN_KIND = 10;
    public static final int DATA_XP = 11;
    public static final int DATA_XP_CAPACITY = 12;
    // Bits 0-2: each lane's smelt is boosted; bits 3-5: each lane is recycling; bit 6: the arc burns.
    public static final int DATA_LANE_FLAGS = 13;
    public static final int DATA_COKE = 14;
    public static final int DATA_PROGRESS_FIRST = 15;
    public static final int DATA_TOTAL_FIRST = DATA_PROGRESS_FIRST + ArcforgeFurnaceArrayBlockEntity.LANES;
    public static final int DATA_MIN_HEAT_FIRST = DATA_TOTAL_FIRST + ArcforgeFurnaceArrayBlockEntity.LANES;
    public static final int DATA_VALUES = DATA_MIN_HEAT_FIRST + ArcforgeFurnaceArrayBlockEntity.LANES;

    public static final int WIDTH = 220, HEIGHT = 230;
    // Each lane's row: metal, two additives, (the arrow), result, slag.
    public static final int METAL_X = 30, ADDITIVE_X = 48, ADDITIVE_2_X = 66, RESULT_X = 114, SLAG_X = 132;
    public static final int FIRST_LANE_Y = 78, LANE_PITCH = 20;
    public static final int COKE_X = 8, COKE_Y = FIRST_LANE_Y + LANE_PITCH;
    public static final int INVENTORY_X = (WIDTH - 176) / 2 + 8, INVENTORY_Y = 148;

    public ArcforgeFurnaceArrayMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(), ArcforgeFurnaceArrayBlockEntity.clientItems(), WideIntContainerData.client(DATA_VALUES));
    }

    public ArcforgeFurnaceArrayMenu(int containerId, Inventory inventory, BlockPos pos, MachineItemHandler items, ContainerData data) {
        super(ModMenuTypes.ARCFORGE_FURNACE_ARRAY.get(), containerId, inventory, pos, items, data, DATA_VALUES,
                ModBlocks.ARCFORGE_FURNACE_ARRAY_CASING.get());
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES; lane++) {
            int y = laneY(lane);
            addMachineSlot(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.METAL), METAL_X, y);
            addMachineSlot(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.ADDITIVE), ADDITIVE_X, y);
            addMachineSlot(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.ADDITIVE_2), ADDITIVE_2_X, y);
            addMachineSlot(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.RESULT), RESULT_X, y);
            addMachineSlot(ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.SLAG), SLAG_X, y);
        }
        addMachineSlot(ArcforgeFurnaceArrayBlockEntity.COKE_SLOT, COKE_X, COKE_Y);
        finish(inventory, INVENTORY_X, INVENTORY_Y);
    }

    // The menu slot showing a machine slot (they're added in the machine's slot order).
    public Slot getSlotFor(int machineSlot) {
        return slots.get(machineSlot);
    }

    public static int laneY(int lane) {
        return FIRST_LANE_Y + lane * LANE_PITCH;
    }

    // Coal Coke (and its block) goes to the coke slot, and on only to lanes whose metal slot already holds it, baking it
    // into Graphite, as through a port: put coke in a lane's metal slot by hand to start a Graphite lane. Else the first
    // slot that takes it.
    @Override
    protected boolean moveIntoMachine(ItemStack stack) {
        if (!ArcforgeFurnaceArrayBlockEntity.isCoke(stack)) {
            return super.moveIntoMachine(stack);
        }
        int coke = ArcforgeFurnaceArrayBlockEntity.COKE_SLOT;
        boolean moved = moveItemStackTo(stack, coke, coke + 1, false);
        for (int lane = 0; lane < ArcforgeFurnaceArrayBlockEntity.LANES && !stack.isEmpty(); lane++) {
            int metal = ArcforgeFurnaceArrayBlockEntity.slot(lane, ArcforgeFurnaceArrayBlockEntity.METAL);
            if (ItemStack.isSameItemSameComponents(getSlotFor(metal).getItem(), stack)) {
                moved |= moveItemStackTo(stack, metal, metal + 1, false);
            }
        }
        return moved;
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

    public int getHeat() {
        return value(DATA_HEAT);
    }

    public int getMaxHeat() {
        return value(DATA_MAX_HEAT);
    }

    public int getOxygen() {
        return value(DATA_OXYGEN);
    }

    public int getOxygenCapacity() {
        return value(DATA_OXYGEN_CAPACITY);
    }

    public int getOxygenKind() {
        return value(DATA_OXYGEN_KIND);
    }

    public int getXp() {
        return value(DATA_XP);
    }

    public int getXpCapacity() {
        return value(DATA_XP_CAPACITY);
    }

    public int getCoke() {
        return value(DATA_COKE);
    }

    public int getProgress(int lane) {
        return value(DATA_PROGRESS_FIRST + lane);
    }

    public int getTotal(int lane) {
        return value(DATA_TOTAL_FIRST + lane);
    }

    // The min temperature of the lane's recipe, or -1 when it has none.
    public int getMinHeat(int lane) {
        return value(DATA_MIN_HEAT_FIRST + lane);
    }

    public boolean isBoosted(int lane) {
        return (value(DATA_LANE_FLAGS) & 1 << lane) != 0;
    }

    public boolean isRecycling(int lane) {
        return (value(DATA_LANE_FLAGS) & 1 << (lane + 3)) != 0;
    }

    public boolean isArcOn() {
        return (value(DATA_LANE_FLAGS) & 1 << 6) != 0;
    }
}
