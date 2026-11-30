/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.menu.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import net.zagdrath.arcforge.blockentity.machine.MachineBlockEntity;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.machine.config.RelativeSide;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.machine.output.OutputLimit;
import net.zagdrath.arcforge.machine.output.OutputLimited;
import net.zagdrath.arcforge.menu.common.MachineMenuButtons;
import net.zagdrath.arcforge.menu.common.MenuReach;
import net.zagdrath.arcforge.menu.common.PortSync;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.slot.ToggleableSlot;
import net.zagdrath.arcforge.network.PortsPayload;
import net.zagdrath.arcforge.security.SecuredMenu;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;

// Shared menu for single-block machines: the machine's own slots, then its upgrade slots (which live in
// the Upgrades side tab), then the player's inventory. Subclasses add their slots in the constructor
// before calling finish(), and declare where the status, redstone and side data sit.
public abstract class MachineMenu extends AbstractContainerMenu implements SecuredMenu {
    public static final int BUTTON_CLEAR_SIDES = MachineMenuButtons.CLEAR_SIDES;
    // Upgrade slots sit in the Upgrades side tab. It's always the third tab on the right (after Redstone and Sides or
    // Ports; the readouts are on the left), and SideTabPanel stacks those 20 px tabs 1 px apart from x 172, y 6, with
    // UpgradesTab's slot frames at +8,+24 (so the items at +9,+25).
    public static final int UPGRADE_SLOT_X = 172 + 9, UPGRADE_SLOT_Y = 6 + 2 * 21 + 25, UPGRADE_SLOT_PITCH = 20;

    protected final MachineItemHandler items;
    protected final ContainerLevelAccess access;
    private final BlockPos pos;
    private final PortSync ports;
    private final boolean multiblock;
    private final ContainerData data;
    private final Block block;
    private final List<ToggleableSlot> upgradeSlots = new ArrayList<>();
    private int machineSlots;
    // The "Limited by connections" warning of producers (OutputLimited); zeros for every other machine.
    private ContainerData outputLimit = OutputLimit.emptyData();
    private ContainerData gasVents = WideIntContainerData.client(net.zagdrath.arcforge.machine.GasVents.VALUES);

    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory, BlockPos pos, MachineItemHandler items,
            ContainerData data, int dataValues, Block block) {
        super(type, containerId);
        checkContainerDataCount(data, dataValues * 2);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.ports = new PortSync(inventory, pos);
        this.multiblock = PortSync.isMultiblock(inventory, pos);
        this.items = items;
        this.data = data;
        this.block = block;
    }

    // Whether this is a multiblock's menu: its screen shows its ports instead of the Sides tab.
    public boolean isMultiblock() {
        return multiblock;
    }

    // Multiblocks: their ports, for the Ports tab (see PortSync).
    public List<PortsPayload.Entry> getPorts() {
        return PortsPayload.forMenu(containerId);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        ports.update(containerId);
    }

    protected void addMachineSlot(int index, int x, int y) {
        addSlot(new ResourceHandlerSlot(items, items::set, index, x, y));
    }

    // An output slot that runs onTake (on the server) whenever a player takes from it, e.g. to pay out XP.
    protected void addOutputSlot(int index, int x, int y, Consumer<Player> onTake) {
        addSlot(new ResourceHandlerSlot(items, items::set, index, x, y) {
            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (!player.level().isClientSide()) {
                    onTake.accept(player);
                }
            }
        });
    }

    // Adds the upgrade slots (in the Upgrades tab), the player inventory and the data slots. Call once, after the
    // machine's own slots.
    protected void finish(Inventory inventory) {
        finish(inventory, 84);
    }

    // For taller GUIs: the player inventory's top row at inventoryY (the hotbar 58 below it).
    protected void finish(Inventory inventory, int inventoryY) {
        finish(inventory, 8, inventoryY);
    }

    // The GUI's width (the screen's imageWidth): wider GUIs override it so the Upgrades tab's slots follow their edge.
    protected int guiWidth() {
        return 176;
    }

    // Where the first upgrade slot sits: in the Upgrades tab, which hangs 4 px inside the GUI's right edge (a wider GUI
    // moves it out with its edge).
    protected int upgradeSlotX() {
        return UPGRADE_SLOT_X + guiWidth() - 176;
    }

    // For wider GUIs too: the player inventory's left edge at inventoryX (8 on a 176-wide GUI).
    protected void finish(Inventory inventory, int inventoryX, int inventoryY) {
        items.normalizeUpgrades();
        for (int i = 0; i < items.getUpgradeTypes().size(); i++) {
            ToggleableSlot slot = new ToggleableSlot(items, items::set, items.getFirstUpgradeSlot() + i, upgradeSlotX() + i * UPGRADE_SLOT_PITCH,
                    UPGRADE_SLOT_Y).forUpgrade(items.getUpgradeTypes().get(i));
            upgradeSlots.add(slot);
            addSlot(slot);
        }
        machineSlots = slots.size();
        addStandardInventorySlots(inventory, inventoryX, inventoryY);
        addDataSlots(data);
        if (!inventory.player.level().isClientSide() && inventory.player.level().getBlockEntity(pos) instanceof OutputLimited limited) {
            outputLimit = limited.getOutputLimit().data(inventory.player.level()::getGameTime);
        }
        addDataSlots(outputLimit);
        if (!inventory.player.level().isClientSide() && inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            gasVents = machine.gasVents.data();
        }
        addDataSlots(gasVents);
    }

    public int ventCount() { return WideIntContainerData.read(gasVents, 0); }

    public boolean ventEnabled(int index) { return (WideIntContainerData.read(gasVents, 1) & (1 << index)) != 0; }

    public net.minecraft.world.level.material.Fluid ventFluid(int index) {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(WideIntContainerData.read(gasVents, 2 + index));
    }

    // The warning to show, or null when the machine isn't held back (or doesn't give anything out).
    public OutputLimit.@Nullable Shown getOutputLimit() {
        return OutputLimit.read(outputLimit);
    }

    public static int redstoneButtonId(RedstoneMode mode) {
        return MachineMenuButtons.redstoneButtonId(mode);
    }

    public static int sideButtonId(RelativeSide side, int action) {
        return MachineMenuButtons.sideButtonId(side, action);
    }

    // Runs on the server when the client clicks a redstone or side-config button.
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        return MachineMenuButtons.handle(access, player, buttonId);
    }

    // Shift-click: machine slots go to the player; player items go to the first machine slot that
    // accepts them, else between the inventory and the hotbar.
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int inventoryEnd = machineSlots + 27;
        int hotbarEnd = inventoryEnd + 9;

        if (slotIndex < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, hotbarEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveIntoMachine(stack)) {
            boolean moved = slotIndex < inventoryEnd
                    ? moveItemStackTo(stack, inventoryEnd, hotbarEnd, false)
                    : moveItemStackTo(stack, machineSlots, inventoryEnd, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    // Shift-click from the player's inventory: into the first machine slot that takes it. Machines with their own routing
    // override it.
    protected boolean moveIntoMachine(ItemStack stack) {
        ItemResource resource = ItemResource.of(stack);
        for (int i = 0; i < machineSlots && !stack.isEmpty(); i++) {
            if (slots.get(i) instanceof ResourceHandlerSlot machineSlot && items.isValid(machineSlot.getContainerSlot(), resource)
                    && moveItemStackTo(stack, i, i + 1, false)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ContainerLevelAccess securityAccess() {
        return access;
    }

    @Override
    public boolean stillValid(Player player) {
        return MenuReach.stillValid(access, player, block);
    }

    // Where the machine is (the client reads the world around it, e.g. the Block Breaker's target).
    public BlockPos getPos() {
        return pos;
    }

    public List<ToggleableSlot> getUpgradeSlots() {
        return upgradeSlots;
    }

    protected int value(int index) {
        return WideIntContainerData.read(data, index);
    }

    protected abstract int statusIndex();

    protected abstract int redstoneIndex();

    protected abstract int sidesIndex();

    public MachineStatus getStatus() {
        return MachineStatus.byId(value(statusIndex()));
    }

    public RedstoneMode getRedstoneMode() {
        return RedstoneMode.byId(value(redstoneIndex()));
    }

    // A face's mode; the face a Wired Machine Link's cable is on shows as MACHINE_LINK (locked while it's there).
    public SideMode getSideMode(RelativeSide side) {
        int packed = value(sidesIndex());
        return side == SideConfig.unpackLinkSide(packed) ? SideMode.MACHINE_LINK : SideConfig.unpack(packed, side);
    }

    public boolean isAutoEject() {
        return SideConfig.unpackAutoEject(value(sidesIndex()));
    }
}
