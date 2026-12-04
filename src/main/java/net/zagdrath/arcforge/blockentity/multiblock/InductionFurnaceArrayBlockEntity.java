/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.multiblock;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.block.multiblock.InductionFurnaceArrayCasingBlock;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.machine.ExperienceBank;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.SmeltingLane;
import net.zagdrath.arcforge.machine.StoredExperience;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.multiblock.InductionFurnaceArrayMenu;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Induction Furnace Array (see CubeMultiblockBlockEntity). Three smelting lanes work in parallel,
// each twice as fast as an Induction Furnace and for 60% less FE an item. Smelting never doubles
// outputs. It retorts the ore ladder's amalgams as the Induction Furnace does: the Mercury boils off into one by-product
// tank shared by the lanes, drained through By-product ports. The recipes' XP is banked as Liquid Experience (see ExperienceBank), given out of Experience faces; once that
// tank is full it's held until a player takes an output, like a vanilla furnace.
public class InductionFurnaceArrayBlockEntity extends CubeMultiblockBlockEntity {
    public static final int LANES = 3;
    public static final int MACHINE_SLOTS = LANES * 2;
    public static final Set<UpgradeType> UPGRADES = EnumSet.of(UpgradeType.SPEED, UpgradeType.ENERGY);
    private static final List<SideMode> MODES = List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.BYPRODUCT, SideMode.ENERGY,
            SideMode.EXPERIENCE);

    private final SmeltingLane[] lanes = new SmeltingLane[LANES];
    private final ExperienceBank bank = new ExperienceBank(ArcforgeConfig.INDUCTION_ARRAY_EXPERIENCE_TANK.getAsInt(), this::setChanged);
    private final StoredExperience experience = new StoredExperience(this::setChanged, bank);
    // The Mercury retorting gives back, out through By-product ports.
    private final FilteredFluidTank mercury = new FilteredFluidTank(ArcforgeConfig.INDUCTION_ARRAY_MERCURY_TANK.getAsInt(), resource -> true,
            this::setChanged);
    private final ResourceHandler<FluidResource> mercuryOutput = new AutomationResourceHandler<>(mercury, index -> false, index -> true);
    // Unsided (for Jade): the banked Liquid Experience and the retorted Mercury.
    private final ResourceHandler<FluidResource> fluidAll = new CombinedResourceHandler<>(bank.getOutput(), mercuryOutput);
    private final SmeltingLane.FluidOutput mercurySink = new SmeltingLane.FluidOutput() {
        @Override
        public boolean fits(FluidStack fluid) {
            try (Transaction tx = Transaction.openRoot()) {
                return mercury.insert(0, FluidResource.of(fluid), fluid.getAmount(), tx) == fluid.getAmount();
            }
        }

        @Override
        public void add(FluidStack fluid) {
            try (Transaction tx = Transaction.openRoot()) {
                mercury.insert(0, FluidResource.of(fluid), fluid.getAmount(), tx);
                tx.commit();
            }
        }
    };
    private final ContainerData data;

    public InductionFurnaceArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.INDUCTION_FURNACE_ARRAY.get(), pos, state, MACHINE_SLOTS, InductionFurnaceArrayBlockEntity::isItemValid, UPGRADES,
                new SideConfig(SideMode.INPUT, SideMode.OUTPUT, SideMode.NONE, SideMode.NONE, SideMode.ENERGY, SideMode.NONE), MODES, true,
                ArcforgeConfig.INDUCTION_ARRAY_ENERGY_CAPACITY.getAsInt(), ArcforgeConfig.INDUCTION_ARRAY_MAX_INPUT.getAsInt(),
                new int[] { inputSlot(0), inputSlot(1), inputSlot(2) }, InductionFurnaceArrayBlockEntity::isOutputSlot);
        for (int lane = 0; lane < LANES; lane++) {
            lanes[lane] = new SmeltingLane(inputSlot(lane), outputSlot(lane));
        }
        this.data = new WideIntContainerData(InductionFurnaceArrayMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                if (index >= InductionFurnaceArrayMenu.DATA_PROGRESS_FIRST && index < InductionFurnaceArrayMenu.DATA_PROGRESS_FIRST + LANES) {
                    return lanes[index - InductionFurnaceArrayMenu.DATA_PROGRESS_FIRST].getProgress();
                }
                if (index >= InductionFurnaceArrayMenu.DATA_TOTAL_FIRST && index < InductionFurnaceArrayMenu.DATA_TOTAL_FIRST + LANES) {
                    return lanes[index - InductionFurnaceArrayMenu.DATA_TOTAL_FIRST].getTotal();
                }
                return switch (index) {
                    case InductionFurnaceArrayMenu.DATA_ENERGY -> energy.getAmountAsInt();
                    case InductionFurnaceArrayMenu.DATA_CAPACITY -> energy.getCapacityAsInt();
                    case InductionFurnaceArrayMenu.DATA_USAGE -> usage;
                    case InductionFurnaceArrayMenu.DATA_SPEED_TENTHS -> speedTenths();
                    case InductionFurnaceArrayMenu.DATA_POWER_SAVING -> powerSaving();
                    case InductionFurnaceArrayMenu.DATA_STATUS -> status.ordinal();
                    case InductionFurnaceArrayMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case InductionFurnaceArrayMenu.DATA_SIDE_CONFIG -> packedSides();
                    case InductionFurnaceArrayMenu.DATA_XP -> bank.getAmount();
                    case InductionFurnaceArrayMenu.DATA_XP_CAPACITY -> bank.getCapacity();
                    case InductionFurnaceArrayMenu.DATA_MERCURY_FLUID -> mercury.getAmount() > 0 ? BuiltInRegistries.FLUID.getId(mercury.getResource(0).getFluid()) : -1;
                    case InductionFurnaceArrayMenu.DATA_MERCURY_AMOUNT -> mercury.getAmount();
                    case InductionFurnaceArrayMenu.DATA_MERCURY_CAPACITY -> mercury.getCapacity();
                    default -> 0;
                };
            }
        };
    }

    public static int inputSlot(int lane) {
        return lane * 2;
    }

    public static int outputSlot(int lane) {
        return lane * 2 + 1;
    }

    private static boolean isOutputSlot(int slot) {
        return slot < MACHINE_SLOTS && slot % 2 == 1;
    }

    public static boolean isItemValid(@Nullable Level level, int slot, ItemResource resource) {
        return slot < MACHINE_SLOTS && slot % 2 == 0 && MachineRecipes.isInductionFurnaceInput(level, resource.toStack(1));
    }

    // A client-side copy of the slots, for the menu.
    public static MachineItemHandler clientItems() {
        return new MachineItemHandler(MACHINE_SLOTS, (slot, resource) -> isItemValid(null, slot, resource), UPGRADES, () -> {});
    }

    // --- Running ---

    // FE/t per working lane: Speed draws it faster, Energy cuts it.
    public int energyPerTick() {
        return (int) Math.ceil(ArcforgeConfig.INDUCTION_ARRAY_ENERGY_PER_TICK.getAsInt() * speedMultiplier()
                * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY)));
    }

    // How much faster each lane is than an Induction Furnace, in tenths (20 = x2).
    private static int speedTenths() {
        return (int) Math.round(10.0 * ArcforgeConfig.INDUCTION_TIME_MULTIPLIER.getAsDouble()
                / ArcforgeConfig.INDUCTION_ARRAY_TIME_MULTIPLIER.getAsDouble());
    }

    // FE saved per item compared with an un-upgraded Induction Furnace, in percent (60 without upgrades).
    private int powerSaving() {
        double furnace = ArcforgeConfig.INDUCTION_ENERGY_PER_TICK.getAsInt() * ArcforgeConfig.INDUCTION_TIME_MULTIPLIER.getAsDouble();
        double array = ArcforgeConfig.INDUCTION_ARRAY_ENERGY_PER_TICK.getAsInt() * ArcforgeConfig.INDUCTION_ARRAY_TIME_MULTIPLIER.getAsDouble()
                * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY));
        return (int) Math.round(100.0 * (1.0 - array / furnace));
    }

    @Override
    protected CubeMultiblockStructure<?> structure() {
        return InductionFurnaceArrayCasingBlock.STRUCTURE;
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        tickPorts(level);
        if (!isFormed()) {
            return;
        }
        usage = 0;
        boolean working = false;
        if (!canRun(level)) {
            status = stoppedStatus();
        } else {
            SmeltingLane.Settings settings = new SmeltingLane.Settings(
                    ArcforgeConfig.INDUCTION_ARRAY_TIME_MULTIPLIER.getAsDouble() / speedMultiplier(), energyPerTick());
            boolean full = false;
            boolean noPower = false;
            for (int index = 0; index < LANES; index++) {
                int[] slots = { inputSlot(index), outputSlot(index) };
                int[] before = laneCounts(slots);
                SmeltingLane.State laneState = lanes[index].tick(level, items, energy, experience, settings, mercurySink, (made, used) -> {});
                recordLane(slots, before);
                switch (laneState) {
                    case WORKING -> {
                        working = true;
                        usage += settings.energyPerTick();
                    }
                    case OUTPUT_FULL -> full = true;
                    case NO_POWER -> noPower = true;
                    case IDLE -> { }
                }
            }
            status = working ? MachineStatus.SMELTING : full ? MachineStatus.OUTPUT_FULL : noPower ? MachineStatus.NO_POWER : MachineStatus.IDLE;
            if (working) {
                setChanged();
            }
        }
        setLit(working);
        if (level.getGameTime() % ArcforgeConfig.MULTIBLOCK_PUSH_INTERVAL.getAsInt() == 0) {
            pushOutputs(level);
        }
    }

    // Pays the stored smelting XP out to a player who took an output.
    public void awardExperience(Player player) {
        if (level instanceof ServerLevel serverLevel) {
            experience.award(serverLevel, player.position());
        }
    }

    public SmeltingLane getLane(int lane) {
        return lanes[lane];
    }

    public StoredExperience getExperience() {
        return experience;
    }

    // The Liquid Experience it has banked.
    public ExperienceBank getBank() {
        return bank;
    }

    // The Mercury retorting has given back.
    public FilteredFluidTank getMercuryTank() {
        return mercury;
    }

    // --- Capabilities: Experience ports give the banked Liquid Experience, By-product ports the retorted Mercury (and
    // items and FE as the other arrays); unsided, both fluids are there (for Jade) ---

    @Override
    public @Nullable ResourceHandler<FluidResource> getFluidHandler(@Nullable SideMode mode) {
        if (mode == null) {
            return fluidAll;
        }
        return switch (mode) {
            case EXPERIENCE -> bank.getOutput();
            case BYPRODUCT -> mercuryOutput;
            default -> null;
        };
    }

    @Override
    public ConnectionMode getConduitConnection(SideMode mode, ConduitType type) {
        return type == ConduitType.FLUID ? (mode == SideMode.EXPERIENCE || mode == SideMode.BYPRODUCT ? ConnectionMode.OUTPUT : ConnectionMode.NONE)
                : super.getConduitConnection(mode, type);
    }

    // The centre broken: the XP drops where it stood.
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel serverLevel) {
            experience.award(serverLevel, Vec3.atCenterOf(pos));
        }
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int lane = 0;
        for (ValueInput entry : input.childrenListOrEmpty("lanes")) {
            if (lane < LANES) {
                lanes[lane++].deserialize(entry);
            }
        }
        experience.deserialize(input);
        bank.deserialize(input);
        mercury.deserialize(input.childOrEmpty("mercury_tank"));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput.ValueOutputList list = output.childrenList("lanes");
        for (SmeltingLane lane : lanes) {
            lane.serialize(list.addChild());
        }
        experience.serialize(output);
        bank.serialize(output);
        mercury.serialize(output.child("mercury_tank"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.arcforge.induction_furnace_array");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InductionFurnaceArrayMenu(containerId, inventory, worldPosition, items, data, this::awardExperience);
    }
}
