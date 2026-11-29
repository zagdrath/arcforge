/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.multiblock;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.advancement.ArcforgeAdvancements;
import net.zagdrath.arcforge.block.multiblock.ElectrolyzingArrayCasingBlock;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.heat.EnergyBalance;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.multiblock.ElectrolyzingArrayMenu;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.multiblock.MultiblockAutomation;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.recipe.ElectrolyzingRecipe;
import net.zagdrath.arcforge.recipe.MachineRecipes;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayLayout;
import net.zagdrath.arcforge.steam.Gases;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;
import net.zagdrath.arcforge.transfer.item.MachineItemHandler;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Electrolyzing Array (see CubeMultiblockBlockEntity): a solid 3x3x3 that does the Electrolyzer's work in bulk. It
// runs every arcforge:electrolyzing recipe the Electrolyzer runs, in three lanes sharing one input tank (water, Brine,
// Heavy Water...), one primary gas tank (Hydrogen, or Deuterium), one secondary gas tank (Oxygen, Chlorine or Fluorine)
// and one liquid tank (Lye, Potassium Hydroxide Solution). All three lanes run the recipe the input tank's fluid
// matches; each claims its batch of input when it starts (so two lanes never count on the same mB), pays the batch's FE
// at up to energyPerTickPerLane a tick (Speed upgrades draw it faster), and gives its products when it's paid.
//
// A batch costs what the Electrolyzer charges for it: the recipe's energy, cut by Energy upgrades, but never below
// EnergyBalance.minEnergyFor (the floor that keeps burning the hydrogen from giving back more than it cost). The array is
// faster, never cheaper. A full gas tank stops it unless that gas's vent is on (the overflow is released, as the
// Electrolyzer's); the liquid can't be vented.
//
// Ports go only in its fitted bays (see ElectrolyzingArrayLayout.Spot), one mode each, and a new array gets one in every
// bay: Input (the plinth's left side), Energy (the terminal panel on the plinth's back), Hydrogen and the secondary gas (on
// the holders' caps) and Output (the plinth's front). Its products always push out of their bays.
public class ElectrolyzingArrayBlockEntity extends CubeMultiblockBlockEntity {
    public static final int LANES = 3;
    public static final Set<UpgradeType> UPGRADES = EnumSet.of(UpgradeType.SPEED, UpgradeType.ENERGY);
    private static final List<SideMode> MODES = List.of(SideMode.NONE, SideMode.INPUT, SideMode.HYDROGEN, SideMode.OXYGEN, SideMode.OUTPUT,
            SideMode.ENERGY);
    private static final Set<SideMode> PUSHED = Set.of(SideMode.HYDROGEN, SideMode.OXYGEN, SideMode.OUTPUT);
    // Clients see the tanks (for the model's electrolyte and the vents' wisps) at most this often.
    private static final int SYNC_INTERVAL = 20;

    private final FilteredFluidTank input;
    private final FilteredFluidTank primary;
    private final FilteredFluidTank secondary;
    private final FilteredFluidTank liquid;
    private final ResourceHandler<FluidResource> inputHandler;
    private final ResourceHandler<FluidResource> primaryOutput;
    private final ResourceHandler<FluidResource> secondaryOutput;
    private final ResourceHandler<FluidResource> liquidOutput;
    private final ResourceHandler<FluidResource> fluidAll;
    private final ContainerData data;

    // Per lane: whether it has claimed a batch, and the FE paid into it so far.
    private final boolean[] active = new boolean[LANES];
    private final int[] spent = new int[LANES];
    // What one batch of the input's recipe costs now (0 with none), for the GUI.
    private int cost;
    // The recipe for what's in the input tank (or for water, while it's empty), for the GUI and Jade.
    private @Nullable ElectrolyzingRecipe shown;
    // Venting (set per gas in the GUI): a full tank's overflow is released, so splitting carries on.
    private boolean ventPrimary;
    private boolean ventSecondary;
    // mB made in the last second, per product (primary, secondary, liquid), and what's counting now, for the GUI.
    private final int[] madeLastSecond = new int[3];
    private final int[] madeThisSecond = new int[3];
    // What clients last saw (see syncIfChanged).
    private long syncedKey = Long.MIN_VALUE;

    public ElectrolyzingArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.ELECTROLYZING_ARRAY.get(), pos, state, 0, (level, slot, resource) -> false, UPGRADES,
                new SideConfig(SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE), MODES, true,
                ArcforgeConfig.ELECTROLYZING_ARRAY_ENERGY_CAPACITY.getAsInt(), ArcforgeConfig.ELECTROLYZING_ARRAY_MAX_INPUT.getAsInt(), new int[0],
                slot -> false);
        int gas = ArcforgeConfig.ELECTROLYZING_ARRAY_GAS_CAPACITY.getAsInt();
        this.input = new FilteredFluidTank(ArcforgeConfig.ELECTROLYZING_ARRAY_INPUT_CAPACITY.getAsInt(),
                resource -> MachineRecipes.isElectrolyzerInput(level, resource), this::setChanged);
        this.primary = new FilteredFluidTank(gas, Gases::isGas, this::setChanged);
        this.secondary = new FilteredFluidTank(gas, Gases::isGas, this::setChanged);
        this.liquid = new FilteredFluidTank(ArcforgeConfig.ELECTROLYZING_ARRAY_LIQUID_CAPACITY.getAsInt(), resource -> !Gases.isGas(resource),
                this::setChanged);
        this.inputHandler = new AutomationResourceHandler<>(input, index -> true, index -> false);
        this.primaryOutput = new AutomationResourceHandler<>(primary, index -> false, index -> true);
        this.secondaryOutput = new AutomationResourceHandler<>(secondary, index -> false, index -> true);
        this.liquidOutput = new AutomationResourceHandler<>(liquid, index -> false, index -> true);
        this.fluidAll = new CombinedResourceHandler<>(inputHandler, primaryOutput, secondaryOutput, liquidOutput);
        this.data = new WideIntContainerData(ElectrolyzingArrayMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                if (index >= ElectrolyzingArrayMenu.DATA_LANE_FIRST && index < ElectrolyzingArrayMenu.DATA_LANE_FIRST + LANES) {
                    // A lane's progress through its batch, in thousandths (0 idle).
                    int lane = index - ElectrolyzingArrayMenu.DATA_LANE_FIRST;
                    return active[lane] && cost > 0 ? Math.max(1, (int) (1000L * spent[lane] / cost)) : 0;
                }
                return switch (index) {
                    case ElectrolyzingArrayMenu.DATA_ENERGY -> energy.getAmountAsInt();
                    case ElectrolyzingArrayMenu.DATA_CAPACITY -> energy.getCapacityAsInt();
                    case ElectrolyzingArrayMenu.DATA_USAGE -> usage;
                    case ElectrolyzingArrayMenu.DATA_STATUS -> status.ordinal();
                    case ElectrolyzingArrayMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case ElectrolyzingArrayMenu.DATA_SIDE_CONFIG -> packedSides();
                    case ElectrolyzingArrayMenu.DATA_INPUT_FLUID -> fluidId(input);
                    case ElectrolyzingArrayMenu.DATA_INPUT -> input.getAmount();
                    case ElectrolyzingArrayMenu.DATA_INPUT_CAPACITY -> input.getCapacity();
                    case ElectrolyzingArrayMenu.DATA_PRIMARY_FLUID -> fluidId(primary);
                    case ElectrolyzingArrayMenu.DATA_PRIMARY -> primary.getAmount();
                    case ElectrolyzingArrayMenu.DATA_SECONDARY_FLUID -> fluidId(secondary);
                    case ElectrolyzingArrayMenu.DATA_SECONDARY -> secondary.getAmount();
                    case ElectrolyzingArrayMenu.DATA_GAS_CAPACITY -> primary.getCapacity();
                    case ElectrolyzingArrayMenu.DATA_LIQUID_FLUID -> fluidId(liquid);
                    case ElectrolyzingArrayMenu.DATA_LIQUID -> liquid.getAmount();
                    case ElectrolyzingArrayMenu.DATA_LIQUID_CAPACITY -> liquid.getCapacity();
                    case ElectrolyzingArrayMenu.DATA_VENT -> (ventPrimary ? 1 : 0) | (ventSecondary ? 2 : 0);
                    case ElectrolyzingArrayMenu.DATA_COST -> cost;
                    case ElectrolyzingArrayMenu.DATA_FLOOR -> shown != null ? EnergyBalance.minEnergyFor(shown) : 0;
                    case ElectrolyzingArrayMenu.DATA_RECIPE_PRIMARY -> shown != null ? shown.primary().amount() : 0;
                    case ElectrolyzingArrayMenu.DATA_MADE_PRIMARY -> madeLastSecond[0];
                    case ElectrolyzingArrayMenu.DATA_MADE_SECONDARY -> madeLastSecond[1];
                    case ElectrolyzingArrayMenu.DATA_MADE_LIQUID -> madeLastSecond[2];
                    default -> 0;
                };
            }
        };
    }

    private static int fluidId(FilteredFluidTank tank) {
        return tank.getAmount() > 0 ? BuiltInRegistries.FLUID.getId(tank.getResource(0).getFluid()) : -1;
    }

    // A client-side copy of the (upgrade) slots, for the menu.
    public static MachineItemHandler clientItems() {
        return new MachineItemHandler(0, (slot, resource) -> false, UPGRADES, () -> {});
    }

    @Override
    protected CubeMultiblockStructure<?> structure() {
        return ElectrolyzingArrayCasingBlock.STRUCTURE;
    }

    // --- Cost and speed ---

    // FE for one batch of this recipe: Energy upgrades cut it, down to the balance floor (the Electrolyzer's rule).
    public int costFor(ElectrolyzingRecipe recipe) {
        int upgraded = EnergyBalance.ceil(recipe.totalEnergy() * UpgradeType.energyCostMultiplier(upgrades(UpgradeType.ENERGY)));
        return Math.max(upgraded, EnergyBalance.minEnergyFor(recipe));
    }

    // FE/t each working lane draws: Speed upgrades draw it faster (2^(n/2)).
    public int energyPerTickPerLane() {
        return (int) Math.min(Integer.MAX_VALUE, Math.ceil(ArcforgeConfig.ELECTROLYZING_ARRAY_ENERGY_PER_TICK_PER_LANE.getAsInt() * speedMultiplier()));
    }

    // --- Running ---

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        tickPorts(level);
        if (!isFormed()) {
            return;
        }
        usage = 0;
        // The Energy bay takes in what the three lanes draw at full speed, Speed upgrades and all.
        energy.fitDraw((int) Math.min(Integer.MAX_VALUE, (long) LANES * energyPerTickPerLane()));
        Optional<RecipeHolder<ElectrolyzingRecipe>> found = input.getAmount() > 0 ? MachineRecipes.electrolyzing(level, input.getResource(0))
                : Optional.empty();
        ElectrolyzingRecipe recipe = found.map(RecipeHolder::value).orElse(null);
        shown = recipe != null ? recipe : MachineRecipes.electrolyzing(level, FluidResource.of(Fluids.WATER)).map(RecipeHolder::value).orElse(null);
        cost = recipe != null ? costFor(recipe) : 0;
        boolean enabled = canRun(level);
        boolean working = false, noPower = false, full = false;
        if (recipe == null) {
            // Nothing to run: a lane holding a claim (its tank emptied some other way) lets it go.
            java.util.Arrays.fill(active, false);
            java.util.Arrays.fill(spent, 0);
        } else if (enabled) {
            int need = recipe.input().amount();
            for (int lane = 0; lane < LANES; lane++) {
                if (!active[lane]) {
                    // A new batch: its input must be there, beyond what the other lanes have claimed, and its products fit.
                    if (input.getAmount() - claimed() < need) {
                        continue;
                    }
                    if (!fits(recipe)) {
                        full = true;
                        continue;
                    }
                    active[lane] = true;
                    spent[lane] = 0;
                }
                if (spent[lane] < cost) {
                    // Whatever's there, up to the lane's rate: short of FE it runs slower rather than waiting for a
                    // whole tick's worth.
                    int draw = Math.min(Math.min(energyPerTickPerLane(), cost - spent[lane]), energy.getAmountAsInt());
                    if (draw <= 0 || !energy.consume(draw)) {
                        noPower = true;
                        continue;
                    }
                    usage += draw;
                    spent[lane] += draw;
                    working = true;
                }
                if (spent[lane] >= cost) {
                    if (fits(recipe)) {
                        finish(level, recipe);
                        active[lane] = false;
                        spent[lane] = 0;
                    } else {
                        full = true;
                    }
                }
            }
        }
        if (!enabled) {
            status = stoppedStatus();
        } else if (working) {
            status = MachineStatus.SPLITTING;
        } else if (noPower) {
            status = MachineStatus.NO_POWER;
        } else if (full) {
            status = MachineStatus.OUTPUT_FULL;
        } else {
            status = MachineStatus.IDLE;
        }
        setLit(working);
        if (working) {
            setChanged();
        }
        if (level.getGameTime() % 20 == 0) {
            System.arraycopy(madeThisSecond, 0, madeLastSecond, 0, 3);
            java.util.Arrays.fill(madeThisSecond, 0);
        }
        // The products' only way out, so their bays always push.
        MultiblockAutomation.pushFluids(level, this, PUSHED, ArcforgeConfig.ELECTROLYZING_ARRAY_OUTPUT_RATE.getAsInt());
        syncIfChanged(level);
    }

    // mB of input the working lanes have claimed for their batches.
    private int claimed() {
        int lanes = 0;
        for (boolean a : active) {
            lanes += a ? 1 : 0;
        }
        return shown != null ? lanes * shown.input().amount() : 0;
    }

    // Whether one batch's products fit in their tanks right now (a venting gas always does). The liquid can't be vented.
    private boolean fits(ElectrolyzingRecipe recipe) {
        try (Transaction tx = Transaction.openRoot()) {
            FluidStack made = recipe.primary().create();
            if (!ventPrimary && primary.insert(0, FluidResource.of(made), made.getAmount(), tx) != made.getAmount()) {
                return false;
            }
            if (recipe.secondary().isPresent() && !ventSecondary) {
                FluidStack gas = recipe.secondary().get().create();
                if (secondary.insert(0, FluidResource.of(gas), gas.getAmount(), tx) != gas.getAmount()) {
                    return false;
                }
            }
            if (recipe.tertiary().isPresent()) {
                FluidStack wet = recipe.tertiary().get().create();
                return liquid.insert(0, FluidResource.of(wet), wet.getAmount(), tx) == wet.getAmount();
            }
            return true;
        }
    }

    // One batch done: its input taken, its products into their tanks (what a venting tank can't hold is released).
    private void finish(ServerLevel level, ElectrolyzingRecipe recipe) {
        int used;
        int vented = 0;
        List<FluidStack> kept = new java.util.ArrayList<>();
        try (Transaction tx = Transaction.openRoot()) {
            used = input.extract(0, input.getResource(0), recipe.input().amount(), tx);
            FluidStack made = recipe.primary().create();
            int primaryKept = primary.insert(0, FluidResource.of(made), made.getAmount(), tx);
            vented += made.getAmount() - primaryKept;
            kept.add(made.copyWithAmount(primaryKept));
            madeThisSecond[0] += made.getAmount();
            if (recipe.secondary().isPresent()) {
                FluidStack gas = recipe.secondary().get().create();
                int secondaryKept = secondary.insert(0, FluidResource.of(gas), gas.getAmount(), tx);
                vented += gas.getAmount() - secondaryKept;
                kept.add(gas.copyWithAmount(secondaryKept));
                madeThisSecond[1] += gas.getAmount();
            }
            if (recipe.tertiary().isPresent()) {
                FluidStack wet = recipe.tertiary().get().create();
                kept.add(wet.copyWithAmount(liquid.insert(0, FluidResource.of(wet), wet.getAmount(), tx)));
                madeThisSecond[2] += wet.getAmount();
            }
            tx.commit();
        }
        controlState.completed(List.of(), kept, 0, used);
        ArcforgeAdvancements.produced(this, net.minecraft.world.item.ItemStack.EMPTY, recipe.primary().create().getFluid(), null);
        recipe.secondary().ifPresent(gas -> ArcforgeAdvancements.produced(this, net.minecraft.world.item.ItemStack.EMPTY, gas.create().getFluid(), null));
        recipe.tertiary().ifPresent(wet -> ArcforgeAdvancements.produced(this, net.minecraft.world.item.ItemStack.EMPTY, wet.create().getFluid(), null));
        if (vented > 0) {
            setChanged();
        }
    }

    // Sends the tanks to clients (the model's electrolyte, the marker band's tint, the vents' wisps) when what they show
    // has changed: the fluids, the vents, and each tank's level in sixteenths. At most once every SYNC_INTERVAL ticks.
    private void syncIfChanged(ServerLevel level) {
        if (level.getGameTime() % SYNC_INTERVAL != 0) {
            return;
        }
        long key = 17;
        for (FilteredFluidTank tank : new FilteredFluidTank[] { input, primary, secondary, liquid }) {
            key = key * 31 + fluidId(tank);
            key = key * 31 + (tank.getCapacity() > 0 ? 16L * tank.getAmount() / tank.getCapacity() : 0);
        }
        key = key * 31 + (ventPrimary ? 1 : 0) + (ventSecondary ? 2 : 0);
        if (key != syncedKey) {
            syncedKey = key;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- The GUI's vent switches ---

    public boolean isVentingPrimary() {
        return ventPrimary;
    }

    public boolean isVentingSecondary() {
        return ventSecondary;
    }

    public void setVenting(boolean primaryGas, boolean on) {
        if (primaryGas) {
            ventPrimary = on;
        } else {
            ventSecondary = on;
        }
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            syncedKey = Long.MIN_VALUE;
            serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Accessors (GameTests, the machine control API, Jade, the renderer) ---

    public FilteredFluidTank getInput() {
        return input;
    }

    // The primary gas's tank (Hydrogen, or Deuterium from Heavy Water).
    public FilteredFluidTank getPrimary() {
        return primary;
    }

    // The secondary gas's tank (Oxygen, Chlorine or Fluorine).
    public FilteredFluidTank getSecondary() {
        return secondary;
    }

    // The liquid by-product's tank (Lye, Potassium Hydroxide Solution).
    public FilteredFluidTank getLiquid() {
        return liquid;
    }

    public int getCost() {
        return cost;
    }

    public @Nullable ElectrolyzingRecipe getShownRecipe() {
        return shown;
    }

    public boolean isLaneActive(int lane) {
        return active[lane];
    }

    // FE paid into a lane's batch so far (0 idle).
    public int getSpent(int lane) {
        return active[lane] ? spent[lane] : 0;
    }

    // What a lane's batch costs (0 idle).
    public int getLaneCost(int lane) {
        return active[lane] ? cost : 0;
    }

    // How many lanes are splitting now.
    public int workingLanes() {
        int count = 0;
        for (boolean a : active) {
            count += a ? 1 : 0;
        }
        return count;
    }

    // mB of each product (primary, secondary, liquid) made in the last second.
    public int madeLastSecond(int product) {
        return madeLastSecond[product];
    }

    // The fluid in a tank, or EMPTY (for the client's renderer).
    public static Fluid fluidOf(FilteredFluidTank tank) {
        return tank.getAmount() > 0 ? tank.getResource(0).getFluid() : Fluids.EMPTY;
    }

    // --- Ports: the fitted bays (see ElectrolyzingArrayLayout.Spot) ---

    // The model's frame: u from the back to the front (the facing), x across (see ModelFrame).
    public ModelFrame frame() {
        return ModelFrame.toward(getStructureFacing(), 3, 3, 3);
    }

    // The bay on this outer face of pos, or NONE.
    public ElectrolyzingArrayLayout.Spot spotAt(BlockPos pos, Direction face) {
        ModelFrame frame = frame();
        BlockPos min = getMinCorner();
        int[] block = frame.frameBlock(pos.getX() - min.getX(), pos.getY() - min.getY(), pos.getZ() - min.getZ());
        int[] normal = frame.frameNormal(face.getStepX(), face.getStepY(), face.getStepZ());
        return ElectrolyzingArrayLayout.spotAt(block[0], block[1], block[2], normal[0], normal[1], normal[2]);
    }

    // Ports go only in the bays, each in its one mode.
    @Override
    public @Nullable List<SideMode> portModesAt(BlockPos pos, Direction face) {
        ElectrolyzingArrayLayout.Spot spot = spotAt(pos, face);
        return spot == ElectrolyzingArrayLayout.Spot.NONE || spot.mode == null ? List.of() : List.of(SideMode.valueOf(spot.mode));
    }

    @Override
    public Map<BlockPos, MultiblockPorts.DefaultPort> defaultPorts(Level level) {
        ModelFrame frame = frame();
        BlockPos min = getMinCorner();
        Map<BlockPos, MultiblockPorts.DefaultPort> ports = new LinkedHashMap<>();
        for (ElectrolyzingArrayLayout.Spot spot : ElectrolyzingArrayLayout.Spot.values()) {
            if (spot.mode == null) {
                continue;
            }
            ports.putIfAbsent(spotPos(frame, min, spot),
                    new MultiblockPorts.DefaultPort(SideMode.valueOf(spot.mode), worldFace(frame, spot.nx, spot.ny, spot.nu)));
        }
        return ports;
    }

    // A face in the model's frame {x, y, u} as a world direction.
    public static Direction worldFace(ModelFrame frame, int nx, int ny, int nu) {
        return ArcforgeFurnaceArrayBlockEntity.worldFace(frame, nx, ny, nu);
    }

    // The block of a bay in the world.
    public static BlockPos spotPos(ModelFrame frame, BlockPos min, ElectrolyzingArrayLayout.Spot spot) {
        float[] world = frame.worldPoint((spot.x + 0.5F) * 16.0F, (spot.y + 0.5F) * 16.0F, (spot.u + 0.5F) * 16.0F);
        return min.offset((int) Math.floor(world[0] / 16.0F), (int) Math.floor(world[1] / 16.0F), (int) Math.floor(world[2] / 16.0F));
    }

    // --- Capabilities ---

    @Override
    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable SideMode mode) {
        return null;
    }

    // Input bays fill the input tank; Hydrogen, Oxygen (the secondary gas) and Output bays give their tanks. Unsided, all.
    @Override
    public @Nullable ResourceHandler<FluidResource> getFluidHandler(@Nullable SideMode mode) {
        if (mode == null) {
            return fluidAll;
        }
        return switch (mode) {
            case INPUT -> inputHandler;
            case HYDROGEN -> primaryOutput;
            case OXYGEN -> secondaryOutput;
            case OUTPUT -> liquidOutput;
            default -> null;
        };
    }

    @Override
    public ConnectionMode getConduitConnection(SideMode mode, ConduitType type) {
        return switch (type) {
            case ENERGY -> mode == SideMode.ENERGY ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case GAS -> mode == SideMode.HYDROGEN || mode == SideMode.OXYGEN ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case FLUID -> mode == SideMode.INPUT ? ConnectionMode.INPUT : mode == SideMode.OUTPUT ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case ITEM, THERMAL -> ConnectionMode.NONE;
        };
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.input.deserialize(input.childOrEmpty("input"));
        primary.deserialize(input.childOrEmpty("primary"));
        secondary.deserialize(input.childOrEmpty("secondary"));
        liquid.deserialize(input.childOrEmpty("liquid"));
        ventPrimary = input.getBooleanOr("vent_primary", false);
        ventSecondary = input.getBooleanOr("vent_secondary", false);
        int lane = 0;
        for (ValueInput entry : input.childrenListOrEmpty("lanes")) {
            if (lane < LANES) {
                active[lane] = entry.getBooleanOr("active", false);
                spent[lane] = entry.getIntOr("spent", 0);
                lane++;
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        input.serialize(output.child("input"));
        primary.serialize(output.child("primary"));
        secondary.serialize(output.child("secondary"));
        liquid.serialize(output.child("liquid"));
        output.putBoolean("vent_primary", ventPrimary);
        output.putBoolean("vent_secondary", ventSecondary);
        ValueOutput.ValueOutputList list = output.childrenList("lanes");
        for (int lane = 0; lane < LANES; lane++) {
            ValueOutput entry = list.addChild();
            entry.putBoolean("active", active[lane]);
            entry.putInt("spent", spent[lane]);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.arcforge.electrolyzing_array");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ElectrolyzingArrayMenu(containerId, inventory, worldPosition, items, data);
    }
}
