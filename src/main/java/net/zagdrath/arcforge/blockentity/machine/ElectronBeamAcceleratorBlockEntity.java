/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.machine;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.zagdrath.arcforge.advancement.ArcforgeAdvancements;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.machine.ElectronBeamAcceleratorMenu;
import net.zagdrath.arcforge.recipe.IrradiatingRecipe;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.energy.ConsumerEnergyHandler;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Electron Beam Accelerator: a tungsten cathode's electrons accelerated through copper cavities into the item under
// the beam window (arcforge:irradiating). The beam knocks electrons out of the iron in Synthetic Quartz, leaving the colour
// centres that make it Amethyst, and cross-links Raw Rubber into Rubber. Needs only FE, nothing radioactive. Each
// operation's FE (electronBeamAccelerator.energyPerOperation) is spread over its time and drawn every tick. Speed upgrades
// make it faster (drawing FE just as much faster), Energy upgrades cut the FE per operation.
public class ElectronBeamAcceleratorBlockEntity extends MachineBlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int MACHINE_SLOTS = 2;
    public static final Set<UpgradeType> UPGRADES = EnumSet.of(UpgradeType.SPEED, UpgradeType.ENERGY);
    private static final List<SideMode> SIDE_MODES = List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.ENERGY);

    private final ConsumerEnergyHandler energy;
    private final ResourceHandler<ItemResource> itemInput;
    private final ResourceHandler<ItemResource> itemOutput;
    private final ResourceHandler<ItemResource> itemAutomation;
    private final ContainerData data;

    private int progress;
    private int total;
    private int usage;
    // FE not yet paid for this operation's ticks (it isn't a whole number per tick).
    private double energyOwed;

    public ElectronBeamAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        // Defaults: items in on top, out of the bottom, FE into the back.
        super(ModBlockEntityTypes.ELECTRON_BEAM_ACCELERATOR.get(), pos, state, MACHINE_SLOTS, ElectronBeamAcceleratorBlockEntity::isItemValid,
                UPGRADES, new SideConfig(SideMode.INPUT, SideMode.OUTPUT, SideMode.NONE, SideMode.NONE, SideMode.ENERGY, SideMode.NONE),
                SIDE_MODES);
        this.energy = new ConsumerEnergyHandler(ArcforgeConfig.ELECTRON_BEAM_ENERGY_CAPACITY.getAsInt(),
                ArcforgeConfig.ELECTRON_BEAM_MAX_INPUT.getAsInt(), this::setChanged);
        this.itemInput = new AutomationResourceHandler<>(items, slot -> slot == SLOT_INPUT, slot -> false);
        this.itemOutput = new AutomationResourceHandler<>(items, slot -> false, slot -> slot == SLOT_OUTPUT);
        this.itemAutomation = new AutomationResourceHandler<>(items, slot -> slot == SLOT_INPUT, slot -> slot == SLOT_OUTPUT);
        this.data = new WideIntContainerData(ElectronBeamAcceleratorMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                return switch (index) {
                    case ElectronBeamAcceleratorMenu.DATA_ENERGY -> energy.getAmountAsInt();
                    case ElectronBeamAcceleratorMenu.DATA_CAPACITY -> energy.getCapacityAsInt();
                    case ElectronBeamAcceleratorMenu.DATA_USAGE -> usage;
                    case ElectronBeamAcceleratorMenu.DATA_PROGRESS -> progress;
                    case ElectronBeamAcceleratorMenu.DATA_TOTAL -> total;
                    case ElectronBeamAcceleratorMenu.DATA_STATUS -> status.ordinal();
                    case ElectronBeamAcceleratorMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case ElectronBeamAcceleratorMenu.DATA_SIDE_CONFIG -> packedSides();
                    default -> 0;
                };
            }
        };
    }

    public static boolean isItemValid(@Nullable Level level, int slot, ItemResource resource) {
        return slot == SLOT_INPUT && MachineRecipes.isIrradiatorInput(level, resource.toStack(1));
    }

    public static MachineItemHandler clientItems() {
        return new MachineItemHandler(MACHINE_SLOTS, (slot, resource) -> isItemValid(null, slot, resource), UPGRADES, () -> {});
    }

    public int ticksFor(IrradiatingRecipe recipe) {
        return UpgradeType.time(recipe.ticks(), upgrades(UpgradeType.SPEED));
    }

    // FE per operation after Energy upgrades.
    public long energyFor(IrradiatingRecipe recipe) {
        return (long) Math.ceil(recipe.energyPerOperation() * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY)));
    }

    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        usage = 0;
        if (!canRun(level)) {
            status = stoppedStatus();
        } else {
            status = work(level);
        }
        setLit(status == MachineStatus.IRRADIATING);
        autoEject(level, itemOutput);
    }

    private MachineStatus work(ServerLevel level) {
        ItemStack input = items.getStack(SLOT_INPUT);
        RecipeHolder<IrradiatingRecipe> holder = input.isEmpty() ? null : MachineRecipes.irradiating(level, input).orElse(null);
        if (holder == null) {
            progress = 0;
            total = 0;
            energyOwed = 0;
            return MachineStatus.IDLE;
        }
        IrradiatingRecipe recipe = holder.value();
        total = ticksFor(recipe);
        if (input.getCount() < recipe.inputCount()) {
            return MachineStatus.MISSING_ITEMS;
        }
        ItemStack result = recipe.result().create();
        ItemStack slot = items.getStack(SLOT_OUTPUT);
        if (!slot.isEmpty() && !(ItemStack.isSameItemSameComponents(slot, result) && slot.getCount() + result.getCount() <= slot.getMaxStackSize())) {
            return MachineStatus.OUTPUT_FULL;
        }
        // This tick's share of the operation's FE (whole units, the rest carried to the next tick).
        double fePerTick = energyFor(recipe) / (double) Math.max(1, total);
        int fe = (int) Math.ceil(fePerTick + energyOwed - 1.0E-9);
        if (fe > 0 && !energy.consume(fe)) {
            return MachineStatus.NO_POWER;
        }
        energyOwed += fePerTick - fe;
        usage = fe;
        if (++progress >= total) {
            items.setStack(SLOT_INPUT, input.copyWithCount(input.getCount() - recipe.inputCount()));
            items.setStack(SLOT_OUTPUT, slot.isEmpty() ? result : slot.copyWithCount(slot.getCount() + result.getCount()));
            ArcforgeAdvancements.produced(this, result, null, "irradiating");
            controlState.completed(result.copy(), recipe.inputCount());
            progress = 0;
            energyOwed = 0;
        }
        setChanged();
        return MachineStatus.IRRADIATING;
    }

    public int getUsage() {
        return usage;
    }

    public ConsumerEnergyHandler getEnergy() {
        return energy;
    }

    public int getProgress() {
        return progress;
    }

    public int getTotal() {
        return total;
    }

    // --- Capabilities. A null side is an internal/unsided query and sees the full automation view. ---

    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable Direction side) {
        SideMode mode = modeFor(side);
        if (mode == null) {
            return itemAutomation;
        }
        return switch (mode) {
            case INPUT -> itemInput;
            case OUTPUT -> itemOutput;
            default -> null;
        };
    }

    public @Nullable EnergyHandler getEnergyHandler(@Nullable Direction side) {
        SideMode mode = modeFor(side);
        return mode == null || mode == SideMode.ENERGY ? energy : null;
    }

    @Override
    public ConnectionMode getConduitConnection(Direction side, ConduitType type) {
        SideMode mode = modeFor(side);
        return switch (type) {
            case ITEM -> mode == SideMode.INPUT ? ConnectionMode.INPUT : mode == SideMode.OUTPUT ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case ENERGY -> mode == SideMode.ENERGY ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case FLUID, GAS, THERMAL -> ConnectionMode.NONE;
        };
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.deserialize(input.childOrEmpty("energy"));
        progress = input.getIntOr("progress", 0);
        energyOwed = input.getDoubleOr("energy_owed", 0.0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        energy.serialize(output.child("energy"));
        output.putInt("progress", progress);
        output.putDouble("energy_owed", energyOwed);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.arcforge.electron_beam_accelerator");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ElectronBeamAcceleratorMenu(containerId, inventory, worldPosition, items, data);
    }
}
