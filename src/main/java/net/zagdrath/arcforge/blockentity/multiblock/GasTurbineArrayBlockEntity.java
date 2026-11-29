/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.multiblock;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.advancement.ArcforgeAdvancements;
import net.zagdrath.arcforge.block.multiblock.GasTurbineArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.HrsgCasingBlock;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.heat.BurnerFuel;
import net.zagdrath.arcforge.heat.FlueGas;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.PowerGeneration;
import net.zagdrath.arcforge.machine.config.RedstoneMode;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.multiblock.GasTurbineArrayMenu;
import net.zagdrath.arcforge.multiblock.FlippableMultiblock;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.registry.ModSounds;
import net.zagdrath.arcforge.steam.ExhaustGas;
import net.zagdrath.arcforge.steam.Lubricant;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.energy.GeneratorEnergyHandler;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;
import net.zagdrath.arcforge.upgrade.UpgradeType;
import net.zagdrath.arcforge.machine.output.OutputLimit;
import net.zagdrath.arcforge.machine.output.OutputLimited;

// The Gas Turbine Array (see ShellMultiblockBlockEntity): a turbine 5 to 9 blocks long that burns Fuel Burner fuels
// straight to FE. It burns up to maxFuelHeatPerLength x L HU/t of fuel (2,500 x L: about 157,000 FE/t at 9 long) (the
// limit is heat, so Hydrogen's thin HU/mB isn't punished), scaled by the throttle: full in the standard redstone modes,
// signal / 15 in THROTTLE. Each HU makes simpleCycleFactor FE (7.0, a real gas turbine's 35-40%), less for fuels burning
// cooler than the reference temperature, scaled by how close the rotor is to its speed, +8% with lubricant (+12% with
// Lubricant), and times power.generationMultiplier. Its output cap is its full-throttle lubricated output, and its FE
// buffer energyBufferTicks of that. exhaustFraction of the heat (0.6) leaves as Hot Exhaust Gas at half the burn
// temperature (see ExhaustGas: its heat follows its temperature), pushed out of Exhaust ports into Pressurized Conduits
// or a touching Heat Recovery Steam Generator; what nothing has taken by the next tick is vented. One end is the
// intake, which needs air in front of it; the other is the exhaust. Starting takes 20 ticks of ignition; running dry is a
// flameout, and it waits 20 ticks before it can ignite again. Burning a carbon fuel, its Carbon Dioxide (in proportion to
// the fuel's heat, see FlueGas) travels with the exhaust gas; the share in exhaust that vents goes out of its Gas Output
// ports (named Flue Gas) instead, if it has any. Hydrogen gives none. Turbines saved with Heat ports get Exhaust ports
// in their place. Which end is the intake: see chooseIntake. The Wrench in Rotate mode swaps the ends or moves the front
// (FlippableMultiblock), and the ports on the faces that move go with them.
public class GasTurbineArrayBlockEntity extends ShellMultiblockBlockEntity implements OutputLimited, FlippableMultiblock {
    public static final Set<UpgradeType> UPGRADES = EnumSet.noneOf(UpgradeType.class);
    // Eight blades look the same every 45°, so a turn of more than 22.5° a tick would look like it went
    // backwards; the stagger hides most of that, and full speed turns 60° a tick.
    private static final double MAX_DEGREES_PER_TICK = 60.0;
    private static final List<SideMode> SIDE_MODES = List.of(SideMode.NONE, SideMode.INPUT, SideMode.ENERGY, SideMode.LUBRICANT, SideMode.EXHAUST,
            SideMode.GAS_OUTPUT);
    // The rotor's state is sent to clients at most this often, and only once it has changed noticeably: the speed or
    // the load by SYNC_SHARE of full, the exhaust's heat by EXHAUST_SHARE of what it was (or the venting stops or starts).
    private static final int SYNC_INTERVAL = 10;
    private static final double SYNC_SHARE = 0.02, EXHAUST_SHARE = 0.05;
    private static final int SIGNAL_CHECK_INTERVAL = 10;

    public enum Phase {
        OFF, IGNITING, RUNNING;

        static Phase byId(int id) {
            Phase[] values = values();
            return id >= 0 && id < values.length ? values[id] : OFF;
        }
    }

    // Replaced (keeping what it holds) when the length changes, since its size and rate follow it.
    private GeneratorEnergyHandler energy;
    private final OutputLimit outputLimit = new OutputLimit(OutputLimit.Unit.FE);
    private final FilteredFluidTank fuel;
    private final ResourceHandler<FluidResource> fuelInput;
    private final FilteredFluidTank lubricant;
    private final ResourceHandler<FluidResource> lubricantInput;
    private final ResourceHandler<FluidResource> fluidAutomation;
    // Hot Exhaust Gas made this tick, waiting for the Exhaust ports (and conduits pulling on their own tick) until the next.
    private final FilteredFluidTank exhaust;
    private final ResourceHandler<FluidResource> exhaustOutput;
    private final ContainerData data;
    private final List<BlockCapabilityCache<EnergyHandler, @Nullable Direction>> energyTargets = new ArrayList<>();
    private final List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> exhaustTargets = new ArrayList<>();
    private final List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> flueTargets = new ArrayList<>();
    private final FlueGas flue;
    private boolean targetsDirty = true;
    // Whether Heat ports from before the exhaust was a gas have been turned into Exhaust ports.
    private boolean portsMigrated;

    private Phase phase = Phase.OFF;
    private int ignitionLeft;
    private int reignitionDelay;
    // Which end is the intake (chosen when the structure forms, see chooseIntake), whether the player set it with the Wrench,
    // and whether it has air in front of it.
    private Direction.AxisDirection intakeEnd = Direction.AxisDirection.NEGATIVE;
    private boolean intakeSet;
    // Whether ports left where they can't be held have been cleared since it loaded (see tidyPorts).
    private boolean portsTidied;
    private boolean intakeOpen = true;
    private boolean intakeChecked;
    // The strongest redstone signal into any casing (-1 until read).
    private int signal = -1;
    // Fuel drained from the tank but not yet burned (mB), and lubricant used but not yet taken.
    private double fuelBuffered;
    private double lubricantUsed;
    private double rpm;
    private double burnedHu;
    private int fePerTick;
    private int exhaustHu;
    private int exhaustCelsius;
    private int exhaustMb;
    // Exhaust gas owed below a whole mB, carried to the next tick.
    private double exhaustOwed;
    // Exhaust vented last tick (HU): what nothing took.
    private int ventedHu;
    private float syncedRpm;
    private float syncedLoad;
    private boolean syncedVenting;
    private int syncedExhaustHu;
    private long lastSync;

    // Client side: the rotor angle, advanced as frames are drawn.
    private float clientAngle;
    private double clientTime = -1;

    public GasTurbineArrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.GAS_TURBINE_ARRAY.get(), pos, state, 0, (slot, resource) -> false, UPGRADES,
                new SideConfig(SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE),
                SIDE_MODES);
        this.energy = newEnergy(5);
        this.fuel = new FilteredFluidTank(ArcforgeConfig.GAS_TURBINE_TANK_PER_LENGTH.getAsInt() * GasTurbineArrayCasingBlock.MIN_LENGTH, GasTurbineArrayBlockEntity::isFuel, this::setChanged);
        this.fuelInput = new AutomationResourceHandler<>(fuel, index -> true, index -> false);
        this.lubricant = new FilteredFluidTank(ArcforgeConfig.TURBINE_ARRAY_LUBRICANT_CAPACITY.getAsInt(), Lubricant::isLubricant, this::setChanged);
        this.lubricantInput = new AutomationResourceHandler<>(lubricant, index -> true, index -> false);
        this.fluidAutomation = new CombinedResourceHandler<>(fuelInput, lubricantInput);
        this.exhaust = new FilteredFluidTank(ArcforgeConfig.GAS_TURBINE_EXHAUST_TANK.getAsInt(), ExhaustGas::is, this::setChanged);
        this.exhaustOutput = new AutomationResourceHandler<>(exhaust, index -> false, index -> true);
        this.flue = new FlueGas(ArcforgeConfig.FLUE_GAS_ARRAY_TANK_CAPACITY.getAsInt(), this::setChanged);
        this.data = new WideIntContainerData(GasTurbineArrayMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                return switch (index) {
                    case GasTurbineArrayMenu.DATA_ENERGY -> energy.getAmountAsInt();
                    case GasTurbineArrayMenu.DATA_CAPACITY -> energy.getCapacityAsInt();
                    case GasTurbineArrayMenu.DATA_FUEL -> fuel.getAmount() > 0 ? BuiltInRegistries.FLUID.getId(fuel.getResource(0).getFluid()) : -1;
                    case GasTurbineArrayMenu.DATA_FUEL_AMOUNT -> fuel.getAmount();
                    case GasTurbineArrayMenu.DATA_FUEL_CAPACITY -> fuel.getCapacity();
                    case GasTurbineArrayMenu.DATA_FUEL_MB_X100 -> (int) Math.round(fuelPerTick() * 100.0);
                    case GasTurbineArrayMenu.DATA_THROTTLE -> (int) Math.round(throttle() * 100.0);
                    case GasTurbineArrayMenu.DATA_FE_PER_TICK -> fePerTick;
                    case GasTurbineArrayMenu.DATA_RPM -> (int) Math.round(rpm);
                    case GasTurbineArrayMenu.DATA_MAX_RPM -> maxRpm();
                    case GasTurbineArrayMenu.DATA_LENGTH -> getLength();
                    case GasTurbineArrayMenu.DATA_STATUS -> status.ordinal();
                    case GasTurbineArrayMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case GasTurbineArrayMenu.DATA_SIDE_CONFIG -> packedSides();
                    case GasTurbineArrayMenu.DATA_LUBRICANT -> lubricant.getAmount();
                    case GasTurbineArrayMenu.DATA_LUBRICANT_CAPACITY -> lubricant.getCapacity();
                    case GasTurbineArrayMenu.DATA_LUBRICANT_FLUID -> lubricant.getAmount() > 0
                            ? net.minecraft.core.registries.BuiltInRegistries.FLUID.getId(lubricant.getResource(0).getFluid()) : -1;
                    case GasTurbineArrayMenu.DATA_EXHAUST_HU -> exhaustHu;
                    case GasTurbineArrayMenu.DATA_EXHAUST_CELSIUS -> exhaustCelsius;
                    case GasTurbineArrayMenu.DATA_VENTED_HU -> ventedHu;
                    case GasTurbineArrayMenu.DATA_EXHAUST_MB -> exhaustMb;
                    case GasTurbineArrayMenu.DATA_FE_PER_MB_X10 -> (int) Math.round(fePerMb(BurnerFuel.of(fuel.getResource(0))) * 10.0);
                    default -> 0;
                };
            }
        };
    }

    // A fuel the turbine burns: a Fuel Burner fuel not marked "gas_turbine": false.
    public static boolean isFuel(FluidResource resource) {
        BurnerFuel fuel = BurnerFuel.of(resource);
        return fuel != null && fuel.gasTurbine();
    }

    // --- The numbers (see the class comment) ---

    // The fuel's burn temperature, or the reference temperature if it doesn't say.
    public static int burnTemperature(BurnerFuel fuel) {
        return fuel.burnTemperature().orElse(ArcforgeConfig.GAS_TURBINE_REFERENCE_TEMPERATURE.getAsInt());
    }

    public static double efficiency(int celsius) {
        return Math.min(1.0, celsius / (double) ArcforgeConfig.GAS_TURBINE_REFERENCE_TEMPERATURE.getAsInt());
    }

    // FE per HU burned, at full rotor speed, without lubricant and before the power multiplier.
    public static double fePerHu(int celsius) {
        return ArcforgeConfig.GAS_TURBINE_SIMPLE_CYCLE_FACTOR.getAsDouble() * efficiency(celsius);
    }

    // FE per mB of this fuel as GUIs and JEI show it: at full rotor speed, without lubricant, times the power multiplier.
    public static double fePerMb(@Nullable BurnerFuel fuel) {
        return fuel == null ? 0.0 : fuel.huPerMb() * fePerHu(burnTemperature(fuel)) * PowerGeneration.multiplier();
    }

    public static int exhaustCelsius(BurnerFuel fuel) {
        return (int) Math.round(burnTemperature(fuel) * ArcforgeConfig.GAS_TURBINE_EXHAUST_TEMPERATURE_FACTOR.getAsDouble());
    }

    public int getLength() {
        ShellStructure.Shell shell = getShell();
        return shell != null ? shell.length() : GasTurbineArrayCasingBlock.MIN_LENGTH;
    }

    // How big it is for its rating: a block of length of a 3x3 counts 1, a wider one width x height / 9 a block, so a
    // 3x3x9 counts 9, a 5x5x9 25 and a 7x7x21 114.33.
    public static double sections(ShellStructure.Shell shell) {
        return shell.length() * shell.a() * shell.b() / 9.0;
    }

    // Width x height x length, as the title shows it.
    public String sizeText() {
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return "3×3×" + GasTurbineArrayCasingBlock.MIN_LENGTH;
        }
        int width = shell.size(shell.axis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        return width + "×" + shell.size(Direction.Axis.Y) + "×" + shell.length();
    }

    public double getSections() {
        ShellStructure.Shell shell = getShell();
        return shell != null ? sections(shell) : GasTurbineArrayCasingBlock.MIN_LENGTH;
    }

    public int maxHuPerTick() {
        return (int) Math.round(ArcforgeConfig.GAS_TURBINE_MAX_HU_PER_LENGTH.getAsInt() * getSections());
    }

    // The most FE/t it makes at this size (in sections): full throttle on a fuel at the reference temperature,
    // lubricated, times the power multiplier. Also the most its energy ports push out a tick.
    public static int maxOutput(double sections) {
        return PowerGeneration.cap(Math.round(ArcforgeConfig.GAS_TURBINE_MAX_HU_PER_LENGTH.getAsInt() * sections)
                * ArcforgeConfig.GAS_TURBINE_SIMPLE_CYCLE_FACTOR.getAsDouble() * Lubricant.best());
    }

    public int maxOutput() {
        return maxOutput(getSections());
    }

    private int tankCapacity(double sections) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(ArcforgeConfig.GAS_TURBINE_TANK_PER_LENGTH.getAsInt() * sections));
    }

    private GeneratorEnergyHandler newEnergy(double sections) {
        int output = maxOutput(sections);
        long capacity = (long) output * ArcforgeConfig.GAS_TURBINE_ENERGY_BUFFER_TICKS.getAsInt();
        return new GeneratorEnergyHandler((int) Math.min(Integer.MAX_VALUE, capacity), output, this::setChanged);
    }

    public static int maxRpm() {
        return ArcforgeConfig.GAS_TURBINE_MAX_RPM.getAsInt();
    }

    // How hard it is asked to run (0-1): signal / 15 in THROTTLE, else full.
    public double throttle() {
        return redstoneMode == RedstoneMode.THROTTLE ? Math.max(0, signal) / 15.0 : 1.0;
    }

    // The fuel it burns at the current throttle, in mB/t (0 when not running).
    public double fuelPerTick() {
        BurnerFuel burning = BurnerFuel.of(fuel.getResource(0));
        return phase == Phase.RUNNING && burning != null ? burnedHu / burning.huPerMb() : 0.0;
    }

    @Override
    protected ShellStructure structure() {
        return GasTurbineArrayCasingBlock.STRUCTURE;
    }

    @Override
    public List<RedstoneMode> getAllowedRedstoneModes() {
        return RedstoneMode.THROTTLED;
    }

    @Override
    public void setShell(ShellStructure.@Nullable Shell shell) {
        super.setShell(shell);
        if (shell != null) {
            fuel.setCapacity(tankCapacity(sections(shell)));
            GeneratorEnergyHandler resized = newEnergy(sections(shell));
            if (resized.getCapacityAsInt() != energy.getCapacityAsInt()) {
                resized.generate(energy.getAmountAsInt());
                energy = resized;
            }
        }
        targetsDirty = true;
    }

    // The intake end is chosen when it forms (see chooseIntake); the two end-centre casings are marked, and if the ends
    // swapped since it last formed, the ports on its end faces swap with them.
    @Override
    public void onFormed(@Nullable Direction facing) {
        ShellStructure.Shell shell = getShell();
        if (shell != null && level != null) {
            boolean before = wasFormedBefore();
            Direction.AxisDirection previous = intakeEnd;
            intakeEnd = chooseIntake(level, shell, before);
            endsChanged(level, shell, before && previous != intakeEnd);
        }
        super.onFormed(facing);
        if (shell != null && level != null) {
            recheckHrsgs(level, shell);
        }
    }

    // Which end is the intake, in order: the end the player set with the Wrench; the end away from a Heat Recovery Steam
    // Generator whose casing the middle of the other end touches (the exhaust meets the HRSG); the end with air in front
    // of its middle (if only one has); the end it had, if it has formed before (so breaking and replacing a casing never
    // turns it round); else the negative end.
    private Direction.AxisDirection chooseIntake(Level level, ShellStructure.Shell shell, boolean before) {
        if (intakeSet && before) {
            return intakeEnd;
        }
        boolean hrsgNegative = touchesHrsg(level, shell, Direction.AxisDirection.NEGATIVE);
        boolean hrsgPositive = touchesHrsg(level, shell, Direction.AxisDirection.POSITIVE);
        if (hrsgNegative != hrsgPositive) {
            return hrsgNegative ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        }
        boolean negativeOpen = openAt(level, shell, Direction.AxisDirection.NEGATIVE);
        boolean positiveOpen = openAt(level, shell, Direction.AxisDirection.POSITIVE);
        if (negativeOpen != positiveOpen) {
            return positiveOpen ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        }
        return before ? intakeEnd : Direction.AxisDirection.NEGATIVE;
    }

    private static boolean touchesHrsg(Level level, ShellStructure.Shell shell, Direction.AxisDirection end) {
        return level.getBlockState(shell.endCenter(end).relative(Direction.fromAxisAndDirection(shell.axis(), end))).getBlock() instanceof HrsgCasingBlock;
    }

    // After the intake end is set: marks the end casings, moves the end faces' ports if the ends swapped (swapped), clears
    // any port left where it can't be held, and sends the change to clients (the model and the hitbox follow intakeEnd).
    private void endsChanged(Level level, ShellStructure.Shell shell, boolean swapped) {
        markEnd(level, shell.endCenter(intakeEnd), GasTurbineArrayCasingBlock.End.INTAKE);
        markEnd(level, shell.endCenter(intakeEnd.opposite()), GasTurbineArrayCasingBlock.End.EXHAUST);
        if (swapped) {
            swapEndPorts(level, shell);
        }
        tidyPorts(level, shell);
        intakeOpen = openAt(level, shell, intakeEnd);
        intakeChecked = true;
        setChanged();
        sync();
    }

    // The ports on the two end faces change ends, mirrored along the length (the exhaust's goes to the new exhaust end;
    // one that lands on the intake's middle, which holds none, is dropped). Ports on the sides stay where they are.
    private void swapEndPorts(Level level, ShellStructure.Shell shell) {
        Direction.Axis axis = shell.axis();
        MultiblockPorts.move(level, this, (pos, face) -> face.getAxis() == axis, pos -> MultiblockPorts.mirror(this, pos, axis),
                face -> face.getAxis() == axis ? face.getOpposite() : face);
    }

    // A port on the intake's middle (left there by turbines formed before ports followed the ends round) goes to the
    // matching face of the exhaust end's middle if that has none; then every port that can't be held is cleared.
    private void tidyPorts(Level level, ShellStructure.Shell shell) {
        portsTidied = true;
        BlockPos intake = shell.endCenter(intakeEnd), exhaustEnd = shell.endCenter(intakeEnd.opposite());
        Direction out = Direction.fromAxisAndDirection(shell.axis(), intakeEnd);
        SideMode stuck = MultiblockPorts.get(level, intake, out);
        if (stuck != SideMode.NONE && MultiblockPorts.get(level, exhaustEnd, out.getOpposite()) == SideMode.NONE
                && MultiblockPorts.canHold(level, this, exhaustEnd)) {
            MultiblockPorts.set(level, this, exhaustEnd, stuck, out.getOpposite());
        }
        MultiblockPorts.tidy(level, this);
    }

    // Asks the Heat Recovery Steam Generator at either end, if any, to choose its hot end again.
    private void recheckHrsgs(Level level, ShellStructure.Shell shell) {
        for (Direction.AxisDirection end : Direction.AxisDirection.values()) {
            BlockPos next = shell.endCenter(end).relative(Direction.fromAxisAndDirection(shell.axis(), end));
            if (level.getBlockEntity(next) instanceof HeatRecoverySteamGeneratorBlockEntity part
                    && part.getMaster() instanceof HeatRecoverySteamGeneratorBlockEntity hrsg) {
                hrsg.recheckHotEnd();
            }
        }
    }

    // A Heat Recovery Steam Generator at one end formed or turned round: chooses the intake end again (the Wrench's
    // choice still wins). Doesn't ask the HRSG back.
    public void recheckIntake() {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null || level.isClientSide() || !isMaster()) {
            return;
        }
        Direction.AxisDirection next = chooseIntake(level, shell, true);
        if (next != intakeEnd) {
            intakeEnd = next;
            endsChanged(level, shell, true);
        }
    }

    // --- The Wrench in Rotate mode (FlippableMultiblock) ---

    // Swaps the intake and exhaust ends, as the player's choice.
    @Override
    public @Nullable Component flipEnds() {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null || !isMaster()) {
            return null;
        }
        intakeEnd = intakeEnd.opposite();
        intakeSet = true;
        endsChanged(level, shell, true);
        recheckHrsgs(level, shell);
        return Component.translatable("message.arcforge.wrench.intake_facing", directionName(intakeFacing()));
    }

    // Moves the front (the walkway, the fuel module and the terminal box) to the opposite long side; every port is
    // mirrored across the width with it.
    @Override
    public @Nullable Component flipFront() {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null || !isMaster()) {
            return null;
        }
        Direction front = net.zagdrath.arcforge.steam.GasTurbineLayout.of(shell, intakeEnd, getFacing()).frontFace(shell).getOpposite();
        setStructureFacing(front);
        Direction.Axis across = shell.axis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        MultiblockPorts.move(level, this, (pos, face) -> true, pos -> MultiblockPorts.mirror(this, pos, across),
                face -> face.getAxis() == across ? face.getOpposite() : face);
        setChanged();
        sync();
        return Component.translatable("message.arcforge.wrench.walkway_side", directionName(front));
    }

    public static Component directionName(Direction direction) {
        return Component.translatable("message.arcforge.wrench.direction." + direction.getSerializedName());
    }

    public boolean isIntakeSet() {
        return intakeSet;
    }

    private static void markEnd(Level level, BlockPos pos, GasTurbineArrayCasingBlock.End end) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof GasTurbineArrayCasingBlock && state.getValue(GasTurbineArrayCasingBlock.END) != end) {
            level.setBlock(pos, state.setValue(GasTurbineArrayCasingBlock.END, end), Block.UPDATE_ALL);
        }
    }

    private static boolean openAt(Level level, ShellStructure.Shell shell, Direction.AxisDirection end) {
        return level.getBlockState(shell.endCenter(end).relative(Direction.fromAxisAndDirection(shell.axis(), end))).isAir();
    }

    // The direction the intake faces out of the structure.
    public Direction intakeFacing() {
        ShellStructure.Shell shell = getShell();
        return Direction.fromAxisAndDirection(shell != null ? shell.axis() : Direction.Axis.X, intakeEnd);
    }

    public Direction.AxisDirection getIntakeEnd() {
        return intakeEnd;
    }

    public boolean isIntakeOpen() {
        return intakeOpen;
    }

    @Override
    public void onPortsChanged() {
        targetsDirty = true;
    }

    @Override
    protected void onSideConfigChanged() {
        super.onSideConfigChanged();
        targetsDirty = true;
    }

    @Override
    protected void tickMaster(ServerLevel level) {
        // Once a second: full speed counts for the advancements (arcforge:turbine_full_speed), with the throttle
        // signal (15 in any mode but Throttle).
        if (level.getGameTime() % 20 == 0 && rpm >= 0.99 * maxRpm()) {
            int throttleSignal = getRedstoneMode() == RedstoneMode.THROTTLE ? Math.max(signal, 0) : 15;
            ArcforgeAdvancements.turbineFullSpeed(this, multiblockId(), length(), throttleSignal);
        }
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return;
        }
        if (!portsMigrated) {
            migratePorts(level);
        }
        if (!portsTidied) {
            tidyPorts(level, shell);
        }
        long time = level.getGameTime();
        if (!intakeChecked || time % ArcforgeConfig.GAS_TURBINE_INTAKE_CHECK_INTERVAL.getAsInt() == 0) {
            intakeOpen = openAt(level, shell, intakeEnd);
            intakeChecked = true;
        }
        if (signal < 0 || time % SIGNAL_CHECK_INTERVAL == 0) {
            signal = readSignal(level);
        }
        // Switched off through the machine control API it stops as if the throttle were at zero (or the signal said stop).
        boolean allowed = isControlEnabled() && (redstoneMode == RedstoneMode.THROTTLE ? signal > 0 : redstoneMode.canRun(isPowered()));
        BurnerFuel burning = BurnerFuel.of(fuel.getResource(0));
        // Read before burning can empty the tank.
        boolean carbon = FlueGas.isCarbonFuel(fuel.getResource(0).getFluid());
        boolean hasFuel = burning != null && burning.gasTurbine() && fuel.getAmount() > 0;
        boolean canRun = allowed && intakeOpen && !energy.isFull();
        if (reignitionDelay > 0) {
            reignitionDelay--;
        }

        burnedHu = 0;
        boolean flamedOut = false;
        switch (phase) {
            case OFF -> {
                if (canRun && hasFuel && reignitionDelay == 0) {
                    phase = Phase.IGNITING;
                    ignitionLeft = ArcforgeConfig.GAS_TURBINE_IGNITION_TICKS.getAsInt();
                    playSound(level, shell, ModSounds.GAS_TURBINE_ARRAY_IGNITE.get());
                }
            }
            case IGNITING -> {
                if (!canRun || !hasFuel) {
                    phase = Phase.OFF;
                } else if (--ignitionLeft <= 0) {
                    phase = Phase.RUNNING;
                }
            }
            case RUNNING -> {
                if (!canRun) {
                    phase = Phase.OFF;
                } else if (!burn(burning)) {
                    flamedOut = true;
                }
            }
        }
        if (flamedOut) {
            phase = Phase.OFF;
            fuelBuffered = 0;
            reignitionDelay = ArcforgeConfig.GAS_TURBINE_REIGNITION_DELAY.getAsInt();
            playSound(level, shell, ModSounds.GAS_TURBINE_ARRAY_FLAMEOUT.get());
        }

        int maxHu = maxHuPerTick();
        boolean lubricated = lubricant.getAmount() > 0;
        double target = maxRpm() * burnedHu / maxHu;
        double lubricantBoost = lubricated && burnedHu > 0 ? ArcforgeConfig.GAS_TURBINE_LUBRICANT_SPIN_UP.getAsDouble() : 1.0;
        double spinUp = ArcforgeConfig.GAS_TURBINE_SPIN_UP.getAsDouble() * lubricantBoost;
        if (target > rpm) {
            // Speeding up closes a share of the gap, but never more than full speed / spoolTime a tick, so a throttle
            // slammed from 0 to 15 takes spoolTime ticks to wind up while small changes still follow quickly.
            double maxStep = maxRpm() * lubricantBoost / Math.max(1, ArcforgeConfig.GAS_TURBINE_SPOOL_TIME.getAsInt());
            rpm += Math.min((target - rpm) * spinUp, maxStep);
        } else {
            rpm += (target - rpm) * ArcforgeConfig.GAS_TURBINE_SPIN_DOWN.getAsDouble();
        }
        if (rpm < 0.5 && target == 0) {
            rpm = 0;
        }
        if (targetsDirty) {
            refreshTargets(level);
        }
        // Exhaust gas nothing took since last tick is vented (its Carbon Dioxide out of a Flue Gas port, if there is one).
        // Exhaust ports push it out in pushExhaust, but Pressurized Conduits pull it on their own tick, after this one, so it
        // has to wait a tick for them.
        ventedHu = vent();
        fePerTick = 0;
        exhaustHu = 0;
        exhaustMb = 0;
        if (burnedHu > 0 && burning != null) {
            int celsius = burnTemperature(burning);
            double spun = Mth.clamp(rpm / Math.max(target, 1.0), 0.0, 1.0);
            double bonus = Lubricant.bonus(lubricant.getResource(0));
            fePerTick = energy.generate(PowerGeneration.fe(burnedHu * fePerHu(celsius) * spun * bonus));
            if (lubricated) {
                useLubricant();
            }
            exhaustHu = (int) Math.round(burnedHu * ArcforgeConfig.GAS_TURBINE_EXHAUST_FRACTION.getAsDouble());
            exhaustCelsius = ExhaustGas.snap(exhaustCelsius(burning));
            makeExhaust(carbon);
            setChanged();
        } else {
            exhaustOwed = 0;
        }
        flue.pushTo(flueTargets);
        // Exhaust gas goes out of the Exhaust ports; whatever nothing takes by next tick is vented (above).
        pushExhaust();

        status = status(allowed, hasFuel, target);
        pushEnergy(level);
        // What it would make at its throttle on this fuel, at full speed with the lubricant as it stands, against its FE buffer.
        int rated = burning == null || !burning.gasTurbine() ? 0 : PowerGeneration.fe(maxHu * throttle() * fePerHu(burnTemperature(burning))
                * Lubricant.bonus(lubricant.getResource(0)));
        outputLimit.tick(level, allowed && intakeOpen && hasFuel,
                () -> OutputLimit.anyPortTakes(level, this, SideMode.ENERGY, OutputLimit.Unit.FE),
                energy.getAmountAsInt(), energy.getCapacityAsInt(), energy.drained(), rated);
        boolean changed = Math.abs(rpm - syncedRpm) >= SYNC_SHARE * maxRpm() || isVenting() != syncedVenting
                || Math.abs(load() - syncedLoad) >= SYNC_SHARE + 0.01 || Math.abs(exhaustHu - syncedExhaustHu) > EXHAUST_SHARE * Math.max(syncedExhaustHu, 1)
                || (exhaustHu == 0) != (syncedExhaustHu == 0);
        if (changed && time - lastSync >= SYNC_INTERVAL || (rpm == 0 && syncedRpm != 0)) {
            syncedRpm = (float) rpm;
            syncedLoad = load();
            syncedVenting = isVenting();
            syncedExhaustHu = exhaustHu;
            lastSync = time;
            sync();
        }
    }

    // Vents the exhaust gas left from last tick; returns the heat it carried (HU). Its Carbon Dioxide goes into the flue for
    // the Flue Gas ports, if there are any.
    private int vent() {
        int left = exhaust.getAmount();
        if (left <= 0) {
            flue.idle();
            return 0;
        }
        FluidResource gas = exhaust.getResource(0);
        ExhaustGas.State state = ExhaustGas.state(gas);
        try (Transaction tx = Transaction.openRoot()) {
            exhaust.extract(0, gas, left, tx);
            tx.commit();
        }
        flue.idle();
        if (!flueTargets.isEmpty() && state.carbonDioxide() > 0) {
            controlState.producedFluid(flue.add(left * state.carbonDioxide() / 1_000.0));
        }
        return (int) Math.round(left * ExhaustGas.heatPerMb(state.celsius()));
    }

    // This tick's exhaust as Hot Exhaust Gas: exhaustHu at exhaustCelsius, with the fuel's Carbon Dioxide (if a carbon
    // fuel) in mB per 1,000 mB of gas. Gas too cool to carry heat past the stack is lost straight away.
    private void makeExhaust(boolean carbon) {
        double exact = ExhaustGas.mbFor(exhaustHu, exhaustCelsius);
        if (exact <= 0) {
            ventedHu += exhaustHu;
            return;
        }
        exhaustOwed += exact;
        int whole = (int) exhaustOwed;
        exhaustOwed -= whole;
        if (whole <= 0) {
            return;
        }
        int carbonDioxide = carbon ? (int) Math.round(FlueGas.carbonDioxideFor(burnedHu) / exact * 1_000.0) : 0;
        int fit = Math.min(whole, exhaust.getSpace());
        if (fit > 0) {
            try (Transaction tx = Transaction.openRoot()) {
                exhaustMb = exhaust.insert(0, ExhaustGas.of(exhaustCelsius, carbonDioxide), fit, tx);
                tx.commit();
            }
            controlState.producedFluid(exhaustMb);
        }
        if (whole > fit) {
            ventedHu += (int) Math.round((whole - fit) * ExhaustGas.heatPerMb(exhaustCelsius));
        }
    }

    // Burns this tick's fuel; false if the tank can't cover it (a flameout).
    private boolean burn(@Nullable BurnerFuel burning) {
        if (burning == null || !burning.gasTurbine()) {
            return false;
        }
        double wantHu = maxHuPerTick() * throttle();
        double needMb = wantHu / burning.huPerMb();
        if (fuelBuffered < needMb) {
            int drain = (int) Math.min(Math.ceil(needMb - fuelBuffered - 1.0E-9), fuel.getAmount());
            if (drain > 0) {
                try (Transaction tx = Transaction.openRoot()) {
                    int drained = fuel.extract(0, fuel.getResource(0), drain, tx);
                    tx.commit();
                    fuelBuffered += drained;
                    controlState.consumedFluid(drained);
                }
            }
        }
        if (fuelBuffered + 1.0E-9 < needMb) {
            return false;
        }
        fuelBuffered = Math.max(0.0, fuelBuffered - needMb);
        burnedHu = wantHu;
        return true;
    }

    private MachineStatus status(boolean allowed, boolean hasFuel, double target) {
        if (!isControlEnabled()) {
            return stoppedStatus();
        }
        if (!allowed) {
            return redstoneMode == RedstoneMode.THROTTLE ? MachineStatus.NO_SIGNAL : MachineStatus.DISABLED;
        }
        if (!intakeOpen) {
            return MachineStatus.INTAKE_SHUT;
        }
        if (energy.isFull()) {
            return MachineStatus.FULL;
        }
        return switch (phase) {
            case IGNITING -> MachineStatus.IGNITING;
            case RUNNING -> rpm < target * 0.95 ? MachineStatus.SPOOLING : MachineStatus.RUNNING;
            case OFF -> reignitionDelay > 0 ? MachineStatus.FLAMEOUT
                    : !hasFuel ? (rpm > 1 ? MachineStatus.COASTING : MachineStatus.NO_FUEL)
                    : MachineStatus.COASTING;
        };
    }

    // The share of full heat throughput burning now (what the combustor glow shows).
    private float load() {
        int maxHu = maxHuPerTick();
        return maxHu > 0 ? (float) Mth.clamp(burnedHu / maxHu, 0.0, 1.0) : 0.0F;
    }

    private int readSignal(ServerLevel level) {
        int best = 0;
        for (BlockPos pos : BlockPos.betweenClosed(getMinCorner(), getMaxCorner())) {
            if (isPart(pos)) {
                best = Math.max(best, level.getBestNeighborSignal(pos));
                if (best >= 15) {
                    break;
                }
            }
        }
        return best;
    }

    private void playSound(ServerLevel level, ShellStructure.Shell shell, net.minecraft.sounds.SoundEvent sound) {
        Vec3 centre = Vec3.atCenterOf(shell.min()).add(Vec3.atCenterOf(shell.max())).scale(0.5);
        level.playSound(null, centre.x, centre.y, centre.z, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // 1 mB every lubricantInterval ticks for every 3 blocks of length (as the Steam Turbine Array).
    private void useLubricant() {
        lubricantUsed += getSections() / 3.0 / ArcforgeConfig.TURBINE_ARRAY_LUBRICANT_INTERVAL.getAsInt();
        int whole = (int) Math.min(Math.floor(lubricantUsed), lubricant.getAmount());
        if (whole > 0) {
            lubricantUsed -= whole;
            try (Transaction tx = Transaction.openRoot()) {
                lubricant.extract(0, lubricant.getResource(0), whole, tx);
                tx.commit();
            }
            controlState.consumedFluid(whole);
        }
    }

    // What touches the energy and Heat port faces, found again when the ports change.
    private void refreshTargets(ServerLevel level) {
        targetsDirty = false;
        energyTargets.clear();
        exhaustTargets.clear();
        flueTargets.clear();
        for (MultiblockPorts.Port port : MultiblockPorts.list(level, this)) {
            BlockPos target = port.pos().relative(port.face()).immutable();
            if (port.mode() == SideMode.ENERGY) {
                energyTargets.add(BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, target, port.face().getOpposite()));
            } else if (port.mode() == SideMode.EXHAUST) {
                exhaustTargets.add(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, target, port.face().getOpposite()));
            } else if (port.mode() == SideMode.GAS_OUTPUT) {
                flueTargets.add(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, target, port.face().getOpposite()));
            }
        }
    }

    private void pushEnergy(ServerLevel level) {
        if (targetsDirty) {
            refreshTargets(level);
        }
        int budget = Math.min(energy.getAmountAsInt(), maxOutput());
        for (BlockCapabilityCache<EnergyHandler, @Nullable Direction> target : energyTargets) {
            if (budget <= 0) {
                break;
            }
            EnergyHandler handler = target.getCapability();
            if (handler != null) {
                budget -= EnergyHandlerUtil.move(energy, handler, budget, null);
            }
        }
    }

    // Pushes the exhaust gas into what touches the Exhaust ports (a Pressurized Conduit, an HRSG's Exhaust port).
    private void pushExhaust() {
        for (BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction> target : exhaustTargets) {
            if (exhaust.getAmount() <= 0) {
                return;
            }
            ResourceHandler<FluidResource> handler = target.getCapability();
            if (handler != null) {
                ResourceHandlerUtil.move(exhaustOutput, handler, resource -> true, exhaust.getAmount(), null);
            }
        }
    }

    // Turns Heat ports saved from before the exhaust was a gas into Exhaust ports.
    private void migratePorts(ServerLevel level) {
        portsMigrated = true;
        for (MultiblockPorts.Port port : MultiblockPorts.list(level, this)) {
            if (port.mode() == SideMode.HEAT) {
                MultiblockPorts.set(level, this, port.pos(), SideMode.EXHAUST, port.face());
            }
        }
    }

    // A new turbine's exhaust port: in the middle of its exhaust end, facing out, where an HRSG's inlet duct meets it.
    @Override
    public java.util.Map<BlockPos, MultiblockPorts.DefaultPort> defaultPorts(Level level) {
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return java.util.Map.of();
        }
        Direction.AxisDirection end = intakeEnd.opposite();
        return java.util.Map.of(shell.endCenter(end), new MultiblockPorts.DefaultPort(SideMode.EXHAUST, Direction.fromAxisAndDirection(shell.axis(), end)));
    }

    public GeneratorEnergyHandler getEnergy() {
        return energy;
    }

    public FilteredFluidTank getFuel() {
        return fuel;
    }

    public FilteredFluidTank getLubricant() {
        return lubricant;
    }

    public FlueGas getFlue() {
        return flue;
    }

    public Phase getPhase() {
        return phase;
    }

    public double getRpm() {
        return rpm;
    }

    public int getFePerTick() {
        return fePerTick;
    }

    public double getBurnedHu() {
        return burnedHu;
    }

    // The Hot Exhaust Gas made this tick, waiting for the Exhaust ports.
    public FilteredFluidTank getExhaust() {
        return exhaust;
    }

    // mB of Hot Exhaust Gas made last tick.
    public int getExhaustMb() {
        return exhaustMb;
    }

    public int getExhaustHu() {
        return exhaustHu;
    }

    public int getExhaustCelsius() {
        return exhaustCelsius;
    }

    public boolean isVenting() {
        return ventedHu > 0;
    }

    public int getVentedHu() {
        return ventedHu;
    }

    // --- Client side ---

    // The client sets the hook (to GasTurbineArraySound.keepPlaying and the exhaust haze), so this class never
    // loads client code on a server.
    public static Consumer<GasTurbineArrayBlockEntity> clientHook = turbine -> {};

    public void clientTick() {
        if (isMaster()) {
            clientHook.accept(this);
        }
    }

    public float getSyncedRpm() {
        return syncedRpm;
    }

    // The last synced share of full heat throughput (0-1).
    public float getSyncedLoad() {
        return syncedLoad;
    }

    public boolean isSyncedVenting() {
        return syncedVenting;
    }

    public int getSyncedExhaustHu() {
        return syncedExhaustHu;
    }

    // The rotor angle in degrees at this moment, at the last synced speed, on the Steam Turbine Array's
    // square-root curve.
    public float advanceAngle(double time) {
        if (clientTime >= 0) {
            double share = Mth.clamp(syncedRpm / (double) maxRpm(), 0.0, 1.0);
            clientAngle = (float) ((clientAngle + (time - clientTime) * Math.sqrt(share) * MAX_DEGREES_PER_TICK) % 360.0);
        }
        clientTime = time;
        return clientAngle;
    }

    // --- Capabilities (MultiblockController) ---

    @Override
    public @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable SideMode mode) {
        return null;
    }

    @Override
    public @Nullable ResourceHandler<FluidResource> getFluidHandler(@Nullable SideMode mode) {
        if (mode == null) {
            return fluidAutomation;
        }
        return switch (mode) {
            case INPUT -> fuelInput;
            case LUBRICANT -> lubricantInput;
            case GAS_OUTPUT -> flue.getOutput();
            case EXHAUST -> exhaustOutput;
            default -> null;
        };
    }

    public @Nullable EnergyHandler energyHandlerAt(BlockPos pos, @Nullable Direction side) {
        if (side == null) {
            return energy;
        }
        return faceMode(pos, side) == SideMode.ENERGY ? energy : null;
    }

    // Liquid fuel through fluid conduits and gaseous fuel (Hydrogen) through gas conduits, both into Input
    // ports; lubricant through fluid conduits; exhaust gas and flue gas out through gas conduits.
    @Override
    public ConnectionMode getConduitConnection(SideMode mode, ConduitType type) {
        return switch (type) {
            case GAS -> mode == SideMode.INPUT ? ConnectionMode.INPUT
                    : mode == SideMode.GAS_OUTPUT || mode == SideMode.EXHAUST ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case FLUID -> mode == SideMode.INPUT || mode == SideMode.LUBRICANT ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case ENERGY -> mode == SideMode.ENERGY ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case THERMAL, ITEM -> ConnectionMode.NONE;
        };
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuel.setCapacity(tankCapacity(getSections()));
        energy = newEnergy(getSections());
        energy.deserialize(input.childOrEmpty("energy"));
        fuel.deserialize(input.childOrEmpty("fuel"));
        lubricant.deserialize(input.childOrEmpty("lubricant"));
        flue.load(input);
        exhaust.deserialize(input.childOrEmpty("exhaust_gas"));
        exhaustOwed = input.getDoubleOr("exhaust_owed", 0.0);
        phase = Phase.byId(input.getIntOr("phase", 0));
        ignitionLeft = input.getIntOr("ignition_left", 0);
        reignitionDelay = input.getIntOr("reignition_delay", 0);
        intakeEnd = input.getBooleanOr("intake_positive", false) ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        intakeSet = input.getBooleanOr("intake_set", false);
        intakeOpen = input.getBooleanOr("intake_open", true);
        fuelBuffered = input.getDoubleOr("fuel_buffered", 0.0);
        lubricantUsed = input.getDoubleOr("lubricant_used", 0.0);
        rpm = input.getDoubleOr("rpm", 0.0);
        syncedRpm = (float) rpm;
        syncedLoad = input.getFloatOr("load", 0.0F);
        ventedHu = input.getIntOr("vented_hu", 0);
        syncedVenting = isVenting();
        exhaustHu = input.getIntOr("exhaust_hu", 0);
        exhaustMb = input.getIntOr("exhaust_mb", 0);
        syncedExhaustHu = exhaustHu;
        targetsDirty = true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        energy.serialize(output.child("energy"));
        fuel.serialize(output.child("fuel"));
        lubricant.serialize(output.child("lubricant"));
        flue.save(output);
        exhaust.serialize(output.child("exhaust_gas"));
        output.putDouble("exhaust_owed", exhaustOwed);
        output.putInt("phase", phase.ordinal());
        output.putInt("ignition_left", ignitionLeft);
        output.putInt("reignition_delay", reignitionDelay);
        output.putBoolean("intake_positive", intakeEnd == Direction.AxisDirection.POSITIVE);
        output.putBoolean("intake_set", intakeSet);
        output.putBoolean("intake_open", intakeOpen);
        output.putDouble("fuel_buffered", fuelBuffered);
        output.putDouble("lubricant_used", lubricantUsed);
        output.putDouble("rpm", rpm);
        output.putFloat("load", load());
        output.putInt("vented_hu", ventedHu);
        output.putInt("exhaust_hu", exhaustHu);
        output.putInt("exhaust_mb", exhaustMb);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.arcforge.gas_turbine_array.sized", sizeText());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GasTurbineArrayMenu(containerId, inventory, worldPosition, items, data);
    }
    @Override
    public OutputLimit getOutputLimit() {
        return outputLimit;
    }
}
