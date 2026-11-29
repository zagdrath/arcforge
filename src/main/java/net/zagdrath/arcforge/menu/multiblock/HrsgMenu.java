/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.machine.MachineMenu;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModMenuTypes;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;

// The Heat Recovery Steam Generator's GUI: no slots. Its tanks (exhaust gas, feedwater, each steam, duct burner fuel), its
// tube banks and burners, and what it did last tick (served by the master casing; opened from any casing).
public class HrsgMenu extends MachineMenu {
    public static final int DATA_STATUS = 0;
    public static final int DATA_REDSTONE_MODE = 1;
    public static final int DATA_SIDE_CONFIG = 2;
    public static final int DATA_EXHAUST = 3;
    public static final int DATA_FEED = 4;
    public static final int DATA_HIGH = 5;
    public static final int DATA_LOW = 6;
    public static final int DATA_FUEL = 7;
    public static final int DATA_CAPACITY = 8;
    public static final int DATA_HIGH_FLUID = 9;
    public static final int DATA_FUEL_FLUID = 10;
    public static final int DATA_TUBES = 11;
    public static final int DATA_BURNERS = 12;
    public static final int DATA_MAX_HEAT = 13;
    public static final int DATA_RECOVERED = 14;
    public static final int DATA_FIRING = 15;
    public static final int DATA_GAS_IN = 16;
    public static final int DATA_GAS_CELSIUS = 17;
    public static final int DATA_FIRED_CELSIUS = 18;
    public static final int DATA_HIGH_MADE = 19;
    public static final int DATA_LOW_MADE = 20;
    public static final int DATA_LENGTH = 21;
    // The duct burners' heat a mB of fuel, against the fuel's own, x1000 (Heat upgrades: 1 + n/8).
    public static final int DATA_FIRING_MULTIPLIER = 22;
    public static final int DATA_VALUES = 23;

    // Client constructor, called with the master's position written by the server.
    public HrsgMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(),
                new MachineItemHandler(0, (slot, resource) -> false, HeatRecoverySteamGeneratorBlockEntity.UPGRADES, () -> {}),
                WideIntContainerData.client(DATA_VALUES));
    }

    public HrsgMenu(int containerId, Inventory inventory, BlockPos pos, MachineItemHandler items, ContainerData data) {
        super(ModMenuTypes.HEAT_RECOVERY_STEAM_GENERATOR.get(), containerId, inventory, pos, items, data, DATA_VALUES, ModBlocks.HRSG_CASING.get());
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

    public int get(int index) {
        return value(index);
    }
}
