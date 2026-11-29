/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.blockentity.multiblock;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.zagdrath.arcforge.block.multiblock.GasTurbineArrayCasingBlock;
import net.zagdrath.arcforge.block.multiblock.HrsgCasingBlock;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.heat.BurnerFuel;
import net.zagdrath.arcforge.heat.FlueGas;
import net.zagdrath.arcforge.machine.MachineStatus;
import net.zagdrath.arcforge.machine.config.SideConfig;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.menu.data.WideIntContainerData;
import net.zagdrath.arcforge.menu.multiblock.HrsgMenu;
import net.zagdrath.arcforge.multiblock.FlippableMultiblock;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.registry.ModFluids;
import net.zagdrath.arcforge.steam.ExhaustGas;
import net.zagdrath.arcforge.steam.HrsgLayout;
import net.zagdrath.arcforge.transfer.AutomationResourceHandler;
import net.zagdrath.arcforge.transfer.fluid.FilteredFluidTank;
import net.zagdrath.arcforge.upgrade.UpgradeType;

// The Heat Recovery Steam Generator (see ShellMultiblockBlockEntity and HrsgCasingBlock): a horizontal boiler that takes a
// Gas Turbine Array's Hot Exhaust Gas in through its Exhaust ports and cools it to the stack (hrsg.stackTemperature),
// turning the heat it gives up into steam for the Steam Turbine Arrays.
//  - The gas carries heatPerMbPerDegree HU a mB for every °C above the stack (see ExhaustGas). The tube banks take up to
//    heatPerTubeBank HU/t each, so they set how much gas it cools a tick.
//  - Duct Burners inside fire extra fuel (any Fuel Burner fuel, from its fuel tank through an Input port) into the
//    exhaust: up to ductBurnerHeat HU/t each, only into tube capacity the exhaust leaves spare, never hotter than the fuel
//    burns or maxFiringTemperature. Firing hot enough (superheatTemperature) makes Superheated Steam. Heat upgrades get
//    more heat out of each mB of fuel, as a Fuel Burner's do: x(1 + n/8), x2 with all 8 (see firingMultiplier).
//  - The heat above lowPressureTemperature goes to the high-pressure section (High-Pressure Steam, highPressureHeatPerMb
//    HU a mB, or Superheated Steam at superheatedHeatPerMb), the heat below it to the low-pressure section (Steam,
//    lowPressureHeatPerMb). With no Low-Pressure Steam port (OUTPUT) it's a single-pressure boiler: the low-pressure
//    section only preheats the feedwater, and all the heat goes to High-Pressure Steam. Each mB of steam takes a mB of
//    feedwater (Water, through an Input port). Every steam cost matches about 6 FE per HU in a Steam Turbine Array.
//  - The cooled exhaust goes up the stack. The Carbon Dioxide that came with it (and the duct burners' own, on a carbon
//    fuel) goes out of its Gas Output ports (the stack's flue gas) if it has any, else up the stack with the rest.
// Ports: Exhaust (gas in), Input (feedwater and duct burner fuel), Steam (High-Pressure or Superheated Steam out), Output
// (Steam out), Gas Output (flue gas out); a new one gets them on the model's fitted spots (see HrsgLayout). The hot end is
// the end a Gas Turbine Array's casing stands against when it forms, else the end with an Exhaust port, else the negative
// (see findHotEnd). The Wrench in Rotate mode swaps the ends or moves the front (FlippableMultiblock), and the ports on the
// faces that move go with them.
public class HeatRecoverySteamGeneratorBlockEntity extends ShellMultiblockBlockEntity implements FlippableMultiblock {
    public static final Set<UpgradeType> UPGRADES = EnumSet.of(UpgradeType.HEAT);
    private static final List<SideMode> SIDE_MODES = List.of(SideMode.NONE, SideMode.EXHAUST, SideMode.INPUT, SideMode.STEAM, SideMode.OUTPUT,
            SideMode.GAS_OUTPUT);
    private static final int COUNT_INTERVAL = 40;
    private static final int SYNC_INTERVAL = 20;

    private final FilteredFluidTank exhaust;
    private final FilteredFluidTank feed;
    private final FilteredFluidTank fuel;
    private final FilteredFluidTank highSteam;
    private final FilteredFluidTank lowSteam;
    private final FlueGas flue;
    private final ResourceHandler<FluidResource> exhaustInput;
    private final ResourceHandler<FluidResource> input;
    private final ResourceHandler<FluidResource> highOutput;
    private final ResourceHandler<FluidResource> lowOutput;
    private final ResourceHandler<FluidResource> fluidAutomation;
    private final ContainerData data;
    private final List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> highTargets = new ArrayList<>();
    private final List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> lowTargets = new ArrayList<>();
    private final List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> flueTargets = new ArrayList<>();
    private boolean targetsDirty = true;
    private boolean hasLowPort;

    private Direction.AxisDirection hotEnd = Direction.AxisDirection.NEGATIVE;
    // Whether the player set the hot end or the front with the Wrench (kept when it forms again).
    private boolean hotSet, frontSet;
    // Whether ports left where they can't be held have been cleared since it loaded.
    private boolean portsTidied;
    private int tubes;
    private int burners;
    private long lastCount = Long.MIN_VALUE / 2;
    // What happened last tick.
    private int gasIn;
    private int gasCelsius;
    private int firedCelsius;
    private int recoveredHu;
    private int firingHu;
    private int highMade;
    private int lowMade;
    private boolean superheating;
    // Fractions carried to the next tick.
    private double highOwed, lowOwed, fuelOwed;
    private boolean syncedRunning;
    private long lastSync;

    public HeatRecoverySteamGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.HEAT_RECOVERY_STEAM_GENERATOR.get(), pos, state, 0, (slot, resource) -> false, UPGRADES,
                new SideConfig(SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE, SideMode.NONE), SIDE_MODES);
        int tank = ArcforgeConfig.HRSG_MIN_TANK.getAsInt();
        this.exhaust = new FilteredFluidTank(tank, ExhaustGas::is, this::setChanged);
        this.feed = new FilteredFluidTank(tank, resource -> resource.is(Fluids.WATER), this::setChanged);
        this.fuel = new FilteredFluidTank(tank, resource -> BurnerFuel.of(resource) != null, this::setChanged);
        this.highSteam = new FilteredFluidTank(tank, resource -> resource.is(ModFluids.HIGH_PRESSURE_STEAM.get()) || resource.is(ModFluids.SUPERHEATED_STEAM.get()),
                this::setChanged);
        this.lowSteam = new FilteredFluidTank(tank, resource -> resource.is(ModFluids.STEAM.get()), this::setChanged);
        this.flue = new FlueGas(ArcforgeConfig.FLUE_GAS_ARRAY_TANK_CAPACITY.getAsInt(), this::setChanged);
        this.exhaustInput = new AutomationResourceHandler<>(exhaust, index -> true, index -> false);
        this.input = new CombinedResourceHandler<>(new AutomationResourceHandler<>(feed, index -> true, index -> false),
                new AutomationResourceHandler<>(fuel, index -> true, index -> false));
        this.highOutput = new AutomationResourceHandler<>(highSteam, index -> false, index -> true);
        this.lowOutput = new AutomationResourceHandler<>(lowSteam, index -> false, index -> true);
        this.fluidAutomation = new CombinedResourceHandler<>(exhaustInput, input, highOutput, lowOutput, flue.getOutput());
        this.data = new WideIntContainerData(HrsgMenu.DATA_VALUES) {
            @Override
            protected int getValue(int index) {
                return switch (index) {
                    case HrsgMenu.DATA_STATUS -> status.ordinal();
                    case HrsgMenu.DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                    case HrsgMenu.DATA_SIDE_CONFIG -> packedSides();
                    case HrsgMenu.DATA_EXHAUST -> exhaust.getAmount();
                    case HrsgMenu.DATA_FEED -> feed.getAmount();
                    case HrsgMenu.DATA_HIGH -> highSteam.getAmount();
                    case HrsgMenu.DATA_LOW -> lowSteam.getAmount();
                    case HrsgMenu.DATA_FUEL -> fuel.getAmount();
                    case HrsgMenu.DATA_CAPACITY -> exhaust.getCapacity();
                    case HrsgMenu.DATA_HIGH_FLUID -> fluidId(highSteam);
                    case HrsgMenu.DATA_FUEL_FLUID -> fluidId(fuel);
                    case HrsgMenu.DATA_TUBES -> tubes;
                    case HrsgMenu.DATA_BURNERS -> burners;
                    case HrsgMenu.DATA_FIRING_MULTIPLIER -> (int) Math.round(firingMultiplier() * 1_000);
                    case HrsgMenu.DATA_MAX_HEAT -> maxHeat();
                    case HrsgMenu.DATA_RECOVERED -> recoveredHu;
                    case HrsgMenu.DATA_FIRING -> firingHu;
                    case HrsgMenu.DATA_GAS_IN -> gasIn;
                    case HrsgMenu.DATA_GAS_CELSIUS -> gasCelsius;
                    case HrsgMenu.DATA_FIRED_CELSIUS -> firedCelsius;
                    case HrsgMenu.DATA_HIGH_MADE -> highMade;
                    case HrsgMenu.DATA_LOW_MADE -> lowMade;
                    case HrsgMenu.DATA_LENGTH -> getLength();
                    default -> 0;
                };
            }
        };
    }

    private static int fluidId(FilteredFluidTank tank) {
        return tank.getAmount() > 0 ? BuiltInRegistries.FLUID.getId(tank.getResource(0).getFluid()) : -1;
    }

    @Override
    protected ShellStructure structure() {
        return HrsgCasingBlock.STRUCTURE;
    }

    public int getLength() {
        ShellStructure.Shell shell = getShell();
        return shell != null ? shell.length() : HrsgLayout.MIN_LENGTH;
    }

    // The most heat (HU/t) its tube banks take from the gas.
    public int maxHeat() {
        return (int) Math.min(Integer.MAX_VALUE, (long) tubes * ArcforgeConfig.HRSG_HEAT_PER_TUBE_BANK.getAsInt());
    }

    public @Nullable HrsgLayout layout() {
        ShellStructure.Shell shell = getShell();
        return shell != null ? HrsgLayout.of(shell, hotEnd, getFacing()) : null;
    }

    public Direction.AxisDirection getHotEnd() {
        return hotEnd;
    }

    // Whether box (a player's) is on one of the formed HRSG's ladders: the caged one in the block in front of its casing,
    // or the stack's (see DerrickLadders, HrsgLayout.climbBoxes). Asked of the master.
    public boolean onLadder(net.minecraft.world.phys.AABB box) {
        ShellStructure.Shell shell = getShell();
        HrsgLayout layout = layout();
        if (shell == null || layout == null) {
            return false;
        }
        for (net.minecraft.world.phys.AABB zone : layout.climbBoxes(shell)) {
            if (zone.intersects(box)) {
                return true;
            }
        }
        return false;
    }

    // The formed HRSG whose casing is within reach below or beside pos (the stack's ladder and platform stand up to about
    // 12 blocks over the roof), or null.
    public static @Nullable HeatRecoverySteamGeneratorBlockEntity near(net.minecraft.world.level.Level level, BlockPos pos) {
        for (int dy = 1; dy >= -14; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos at = pos.offset(dx, dy, dz);
                    if (level.getBlockState(at).is(net.zagdrath.arcforge.registry.ModBlocks.HRSG_CASING.get())
                            && level.getBlockEntity(at) instanceof HeatRecoverySteamGeneratorBlockEntity casing
                            && casing.getMaster() instanceof HeatRecoverySteamGeneratorBlockEntity master) {
                        return master;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void setShell(ShellStructure.@Nullable Shell shell) {
        super.setShell(shell);
        targetsDirty = true;
    }

    @Override
    public void onFormed(@Nullable Direction facing) {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null) {
            super.onFormed(facing);
            return;
        }
        boolean before = wasFormedBefore();
        Direction.AxisDirection previous = hotEnd;
        hotEnd = findHotEnd(level, shell);
        // As the turbines: a rebuilt one keeps its front (the Wrench's choice, or the one it had); a new one faces the player
        // who finished it if they stood beside a long side, else the side clockwise of the hot end.
        Direction preferred = Direction.fromAxisAndDirection(shell.axis(), hotEnd).getClockWise();
        boolean keepFront = (before || frontSet) && getFacing().getAxis() != shell.axis() && getFacing().getAxis().isHorizontal();
        Direction front = keepFront ? getFacing()
                : facing != null && facing.getAxis() != shell.axis() && facing.getAxis().isHorizontal() ? facing : preferred;
        setStructureFacing(front);
        if (before && previous != hotEnd) {
            swapEndPorts(level, shell);
        }
        tidyPorts(level);
        count(level);
        super.onFormed(null);
        recheckTurbines(level, shell);
    }

    // The end the player set with the Wrench; else the end a Gas Turbine Array stands against; else the end with an Exhaust
    // port; else the end it had, if it has formed before; else the negative end.
    private Direction.AxisDirection findHotEnd(Level level, ShellStructure.Shell shell) {
        if (hotSet && wasFormedBefore()) {
            return hotEnd;
        }
        for (Direction.AxisDirection end : Direction.AxisDirection.values()) {
            Direction out = Direction.fromAxisAndDirection(shell.axis(), end);
            if (level.getBlockState(shell.endCenter(end).relative(out)).getBlock() instanceof GasTurbineArrayCasingBlock) {
                return end;
            }
        }
        for (MultiblockPorts.Port port : MultiblockPorts.list(level, this)) {
            if (port.mode() == SideMode.EXHAUST && port.face().getAxis() == shell.axis()) {
                return port.face().getAxisDirection();
            }
        }
        return wasFormedBefore() ? hotEnd : Direction.AxisDirection.NEGATIVE;
    }

    // The ports on the two end faces (the hot end's Exhaust and Input inlets, the cold end's Gas Output) change ends,
    // mirrored along the length. Ports on the sides stay where they are.
    private void swapEndPorts(Level level, ShellStructure.Shell shell) {
        Direction.Axis axis = shell.axis();
        MultiblockPorts.move(level, this, (pos, face) -> face.getAxis() == axis, pos -> MultiblockPorts.mirror(this, pos, axis),
                face -> face.getAxis() == axis ? face.getOpposite() : face);
    }

    private void tidyPorts(Level level) {
        portsTidied = true;
        MultiblockPorts.tidy(level, this);
    }

    // Asks the Gas Turbine Array at either end, if any, to choose its intake end again.
    private void recheckTurbines(Level level, ShellStructure.Shell shell) {
        for (Direction.AxisDirection end : Direction.AxisDirection.values()) {
            BlockPos next = shell.endCenter(end).relative(Direction.fromAxisAndDirection(shell.axis(), end));
            if (level.getBlockEntity(next) instanceof GasTurbineArrayBlockEntity part && part.getMaster() instanceof GasTurbineArrayBlockEntity turbine) {
                turbine.recheckIntake();
            }
        }
    }

    // A Gas Turbine Array at one end formed or turned round: chooses the hot end again (the Wrench's choice still wins).
    // Doesn't ask the turbine back.
    public void recheckHotEnd() {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null || level.isClientSide() || !isMaster()) {
            return;
        }
        Direction.AxisDirection next = findHotEnd(level, shell);
        if (next != hotEnd) {
            hotEnd = next;
            swapEndPorts(level, shell);
            tidyPorts(level);
            setChanged();
            sync();
        }
    }

    // --- The Wrench in Rotate mode (FlippableMultiblock) ---

    // Swaps the hot and cold ends, as the player's choice.
    @Override
    public @Nullable Component flipEnds() {
        ShellStructure.Shell shell = getShell();
        if (shell == null || level == null || !isMaster()) {
            return null;
        }
        hotEnd = hotEnd.opposite();
        hotSet = true;
        swapEndPorts(level, shell);
        tidyPorts(level);
        setChanged();
        sync();
        recheckTurbines(level, shell);
        return Component.translatable("message.arcforge.wrench.hot_end_facing",
                GasTurbineArrayBlockEntity.directionName(Direction.fromAxisAndDirection(shell.axis(), hotEnd)));
    }

    // Moves the front (the caged ladder, the walkways and the feedwater inlet) to the opposite long side; every port is
    // mirrored across the width with it.
    @Override
    public @Nullable Component flipFront() {
        ShellStructure.Shell shell = getShell();
        HrsgLayout layout = layout();
        if (shell == null || layout == null || level == null || !isMaster()) {
            return null;
        }
        Direction front = layout.frontFace(shell).getOpposite();
        setStructureFacing(front);
        frontSet = true;
        Direction.Axis across = shell.axis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        MultiblockPorts.move(level, this, (pos, face) -> true, pos -> MultiblockPorts.mirror(this, pos, across),
                face -> face.getAxis() == across ? face.getOpposite() : face);
        setChanged();
        sync();
        return Component.translatable("message.arcforge.wrench.ladder_side", GasTurbineArrayBlockEntity.directionName(front));
    }

    public boolean isHotSet() {
        return hotSet;
    }

    // A new one's ports, on the model's fitted spots.
    @Override
    public Map<BlockPos, MultiblockPorts.DefaultPort> defaultPorts(Level level) {
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return Map.of();
        }
        HrsgLayout layout = HrsgLayout.of(shell, hotEnd, getFacing());
        Map<BlockPos, MultiblockPorts.DefaultPort> ports = new LinkedHashMap<>();
        ports.put(layout.exhaustSpot(shell), new MultiblockPorts.DefaultPort(SideMode.EXHAUST, layout.hotFace(shell)));
        ports.putIfAbsent(layout.feedwaterSpot(shell), new MultiblockPorts.DefaultPort(SideMode.INPUT, layout.frontFace(shell)));
        ports.putIfAbsent(layout.highSteamSpot(shell), new MultiblockPorts.DefaultPort(SideMode.STEAM, layout.backFace(shell)));
        ports.putIfAbsent(layout.lowSteamSpot(shell), new MultiblockPorts.DefaultPort(SideMode.OUTPUT, layout.backFace(shell)));
        ports.putIfAbsent(layout.stackSpot(shell), new MultiblockPorts.DefaultPort(SideMode.GAS_OUTPUT, layout.coldFace(shell)));
        return ports;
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

    // The tube banks and duct burners inside, and the tanks sized to them.
    private void count(Level level) {
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return;
        }
        int t = 0, b = 0;
        for (BlockPos pos : shell.positions()) {
            if (shell.isCore(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.HRSG_TUBE_BANK.get())) {
                    t++;
                } else if (state.is(ModBlocks.DUCT_BURNER.get())) {
                    b++;
                }
            }
        }
        tubes = t;
        burners = b;
        int capacity = Math.max(ArcforgeConfig.HRSG_MIN_TANK.getAsInt(), t * ArcforgeConfig.HRSG_TANK_PER_TUBE_BANK.getAsInt());
        for (FilteredFluidTank tank : List.of(exhaust, feed, fuel, highSteam, lowSteam)) {
            tank.setCapacity(capacity);
        }
        lastCount = level.getGameTime();
    }

    @Override
    protected void tickMaster(ServerLevel level) {
        ShellStructure.Shell shell = getShell();
        if (shell == null) {
            return;
        }
        if (!portsTidied) {
            tidyPorts(level);
        }
        if (level.getGameTime() - lastCount >= COUNT_INTERVAL) {
            count(level);
        }
        if (targetsDirty) {
            refreshTargets(level);
        }
        gasIn = 0;
        recoveredHu = 0;
        firingHu = 0;
        highMade = 0;
        lowMade = 0;
        superheating = false;
        flue.idle();
        boolean running = canRun(level);
        FluidResource gas = exhaust.getResource(0);
        ExhaustGas.State state = ExhaustGas.state(gas);
        gasCelsius = exhaust.getAmount() > 0 ? state.celsius() : 0;
        firedCelsius = gasCelsius;
        if (!running) {
            status = stoppedStatus();
        } else if (tubes <= 0) {
            status = MachineStatus.IDLE;
        } else if (exhaust.getAmount() <= 0) {
            status = MachineStatus.NO_FLUID;
        } else if (ExhaustGas.heatPerMb(gasCelsius) <= 0) {
            status = MachineStatus.TOO_COLD;
        } else if (feed.getAmount() <= 0) {
            status = MachineStatus.NO_WATER;
        } else {
            status = recover(level, gas, state);
        }
        pushAll();
        boolean active = gasIn > 0;
        if (active != syncedRunning || active && level.getGameTime() - lastSync >= SYNC_INTERVAL * 10) {
            syncedRunning = active;
            lastSync = level.getGameTime();
            sync();
        }
    }

    // The duct burners' heat a mB of fuel against the fuel's own HU/mB: 1 + ductBurnerHeatUpgradeBonus x n with n Heat
    // upgrades (1 + n/8, as a Fuel Burner's), x2 with all 8.
    public double firingMultiplier() {
        return firingMultiplier(upgrades(UpgradeType.HEAT));
    }

    public static double firingMultiplier(int heatUpgrades) {
        return 1.0 + ArcforgeConfig.HRSG_DUCT_BURNER_UPGRADE_BONUS.getAsDouble() * Math.max(0, heatUpgrades);
    }

    // Cools as much gas as the tube banks, the feedwater and the steam tanks allow, firing the duct burners into it.
    private MachineStatus recover(ServerLevel level, FluidResource gas, ExhaustGas.State state) {
        double cp = ArcforgeConfig.HRSG_GAS_HEAT_PER_DEGREE.getAsDouble();
        int stack = ArcforgeConfig.HRSG_STACK_TEMPERATURE.getAsInt();
        int split = Math.max(stack, ArcforgeConfig.HRSG_LOW_PRESSURE_TEMPERATURE.getAsInt());
        int tIn = state.celsius();
        double perMb = cp * (tIn - stack);
        double capacity = maxHeat();
        // The gas it can take on its tube banks alone.
        double mb = Math.min(exhaust.getAmount(), capacity / perMb);
        // Duct firing into what the tube banks have spare: toward the hottest the fuel allows.
        double firing = 0;
        BurnerFuel burning = BurnerFuel.of(fuel.getResource(0));
        if (burners > 0 && burning != null && fuel.getAmount() > 0 && mb > 0) {
            int cap = Math.min(ArcforgeConfig.HRSG_MAX_FIRING_TEMPERATURE.getAsInt(),
                    burning.burnTemperature(ArcforgeConfig.HRSG_MAX_FIRING_TEMPERATURE.getAsInt()));
            double toCap = Math.max(0.0, cp * (cap - tIn)) * mb;
            double fuelHeat = (fuel.getAmount() + fuelOwed) * burning.huPerMb() * firingMultiplier();
            firing = Math.max(0.0, Math.min(Math.min((double) burners * ArcforgeConfig.HRSG_DUCT_BURNER_HEAT.getAsInt(), toCap),
                    Math.min(capacity - mb * perMb, fuelHeat)));
        }
        double fired = tIn + (mb > 0 ? firing / (cp * mb) : 0.0);
        // Heat to each section: above the split to high pressure, below it to low pressure (or, with no low-pressure
        // port, preheating the feedwater for high pressure).
        double high = mb * cp * Math.max(0.0, fired - split) , low = mb * cp * Math.max(0.0, Math.min(fired, split) - stack);
        // An Output port with nothing on it counts as none, so a Steam tank nothing drains never stops the whole HRSG.
        boolean lowConnected = hasLowPort && lowTargets.stream().anyMatch(target -> target.getCapability() != null);
        if (!lowConnected) {
            high += low;
            low = 0;
        }
        boolean superheat = fired >= ArcforgeConfig.HRSG_SUPERHEAT_TEMPERATURE.getAsInt();
        Fluid highFluid = superheat ? ModFluids.SUPERHEATED_STEAM.get() : ModFluids.HIGH_PRESSURE_STEAM.get();
        double highCost = superheat ? ArcforgeConfig.HRSG_SUPERHEATED_HEAT.getAsDouble() : ArcforgeConfig.HRSG_HIGH_PRESSURE_HEAT.getAsDouble();
        double highMb = high / highCost, lowMb = low / ArcforgeConfig.HRSG_LOW_PRESSURE_HEAT.getAsDouble();
        // The high-pressure tank holds one grade: steam of the other waits for it to empty.
        boolean highFits = highSteam.getAmount() == 0 || highSteam.getResource(0).is(highFluid);
        double highRoom = highFits ? highSteam.getSpace() : 0.0, lowRoom = lowSteam.getSpace();
        double scale = 1.0;
        if (highMb > 0) {
            scale = Math.min(scale, highRoom / highMb);
        }
        if (lowMb > 0) {
            scale = Math.min(scale, lowRoom / lowMb);
        }
        double water = highMb + lowMb;
        if (water > 0) {
            scale = Math.min(scale, feed.getAmount() / water);
        }
        scale = Math.max(0.0, Math.min(1.0, scale));
        int taken = (int) Math.floor(mb * scale);
        if (taken <= 0) {
            return highMb > 0 && highRoom <= 0 || lowMb > 0 && lowRoom <= 0 ? MachineStatus.STEAM_FULL
                    : feed.getAmount() <= 0 ? MachineStatus.NO_WATER : MachineStatus.IDLE;
        }
        double share = taken / mb;
        firing *= share;
        highMb *= share;
        lowMb *= share;
        // The gas, its Carbon Dioxide and the duct burners' fuel.
        try (Transaction tx = Transaction.openRoot()) {
            exhaust.extract(0, gas, taken, tx);
            tx.commit();
        }
        gasIn = taken;
        double carbonDioxide = taken * state.carbonDioxide() / 1_000.0;
        if (firing > 0 && burning != null) {
            if (FlueGas.isCarbonFuel(fuel.getResource(0).getFluid())) {
                carbonDioxide += FlueGas.carbonDioxideFor(firing);
            }
            fuelOwed -= firing / (burning.huPerMb() * firingMultiplier());
            int drain = (int) Math.ceil(Math.max(0.0, -fuelOwed) - 1.0E-9);
            if (drain > 0) {
                try (Transaction tx = Transaction.openRoot()) {
                    int drained = fuel.extract(0, fuel.getResource(0), Math.min(drain, fuel.getAmount()), tx);
                    tx.commit();
                    fuelOwed += drained;
                    controlState.consumedFluid(drained);
                }
            }
            firingHu = (int) Math.round(firing);
        }
        if (!flueTargets.isEmpty()) {
            controlState.producedFluid(flue.add(carbonDioxide));
        }
        // Feedwater in, steam out.
        highOwed += highMb;
        lowOwed += lowMb;
        int wholeHigh = (int) highOwed, wholeLow = (int) lowOwed;
        highOwed -= wholeHigh;
        lowOwed -= wholeLow;
        int used = Math.min(feed.getAmount(), wholeHigh + wholeLow);
        if (used > 0) {
            try (Transaction tx = Transaction.openRoot()) {
                feed.extract(0, feed.getResource(0), used, tx);
                tx.commit();
            }
            controlState.consumedFluid(used);
        }
        if (wholeHigh > 0) {
            highSteam.set(0, FluidResource.of(highFluid), highSteam.getAmount() + wholeHigh);
            highMade = wholeHigh;
        }
        if (wholeLow > 0) {
            lowSteam.set(0, FluidResource.of(ModFluids.STEAM.get()), lowSteam.getAmount() + wholeLow);
            lowMade = wholeLow;
        }
        controlState.consumedFluid(taken);
        controlState.producedFluid(wholeHigh + wholeLow);
        recoveredHu = (int) Math.round(taken * (fired - ArcforgeConfig.HRSG_STACK_TEMPERATURE.getAsInt()) * cp);
        firedCelsius = (int) Math.round(fired);
        superheating = superheat;
        setChanged();
        return MachineStatus.BOILING;
    }

    // What touches the steam and flue ports, found again when the ports change; and whether it has a low-pressure port.
    private void refreshTargets(ServerLevel level) {
        targetsDirty = false;
        highTargets.clear();
        lowTargets.clear();
        flueTargets.clear();
        hasLowPort = false;
        for (MultiblockPorts.Port port : MultiblockPorts.list(level, this)) {
            BlockPos target = port.pos().relative(port.face()).immutable();
            switch (port.mode()) {
                case STEAM -> highTargets.add(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, target, port.face().getOpposite()));
                case OUTPUT -> {
                    hasLowPort = true;
                    lowTargets.add(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, target, port.face().getOpposite()));
                }
                case GAS_OUTPUT -> flueTargets.add(BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, target, port.face().getOpposite()));
                default -> {}
            }
        }
    }

    private void pushAll() {
        push(highOutput, highSteam, highTargets);
        push(lowOutput, lowSteam, lowTargets);
        flue.pushTo(flueTargets);
    }

    private static void push(ResourceHandler<FluidResource> from, FilteredFluidTank tank,
            List<BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction>> targets) {
        for (BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction> target : targets) {
            if (tank.getAmount() <= 0) {
                return;
            }
            ResourceHandler<FluidResource> handler = target.getCapability();
            if (handler != null) {
                ResourceHandlerUtil.move(from, handler, resource -> true, tank.getAmount(), null);
            }
        }
    }

    public FilteredFluidTank getExhaust() {
        return exhaust;
    }

    public FilteredFluidTank getFeed() {
        return feed;
    }

    public FilteredFluidTank getFuel() {
        return fuel;
    }

    public FilteredFluidTank getHighSteam() {
        return highSteam;
    }

    public FilteredFluidTank getLowSteam() {
        return lowSteam;
    }

    public FlueGas getFlue() {
        return flue;
    }

    public int getTubes() {
        return tubes;
    }

    public int getBurners() {
        return burners;
    }

    public int getGasIn() {
        return gasIn;
    }

    public int getGasCelsius() {
        return gasCelsius;
    }

    public int getFiredCelsius() {
        return firedCelsius;
    }

    public int getRecoveredHu() {
        return recoveredHu;
    }

    public int getFiringHu() {
        return firingHu;
    }

    public int getHighMade() {
        return highMade;
    }

    public int getLowMade() {
        return lowMade;
    }

    public boolean isSuperheating() {
        return superheating;
    }

    // --- Client side ---

    // The client sets the hook (the heat shimmer over the stack), so this class never loads client code on a server.
    public static Consumer<HeatRecoverySteamGeneratorBlockEntity> clientHook = hrsg -> {};

    public void clientTick() {
        if (isMaster()) {
            clientHook.accept(this);
        }
    }

    // Whether it was cooling gas at the last sync (what the shimmer shows).
    public boolean isSyncedRunning() {
        return syncedRunning;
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
            case EXHAUST -> exhaustInput;
            case INPUT -> input;
            case STEAM -> highOutput;
            case OUTPUT -> lowOutput;
            case GAS_OUTPUT -> flue.getOutput();
            default -> null;
        };
    }

    // Exhaust gas, flue gas and steam through Pressurized Conduits; feedwater and liquid fuel through fluid conduits, gaseous
    // fuel through Pressurized Conduits, both into Input ports.
    @Override
    public ConnectionMode getConduitConnection(SideMode mode, ConduitType type) {
        return switch (type) {
            case GAS -> switch (mode) {
                case EXHAUST, INPUT -> ConnectionMode.INPUT;
                case STEAM, OUTPUT, GAS_OUTPUT -> ConnectionMode.OUTPUT;
                default -> ConnectionMode.NONE;
            };
            case FLUID -> mode == SideMode.INPUT ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case ENERGY, ITEM, THERMAL -> ConnectionMode.NONE;
        };
    }

    // --- Saving ---

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tubes = input.getIntOr("tubes", 0);
        burners = input.getIntOr("burners", 0);
        int capacity = Math.max(ArcforgeConfig.HRSG_MIN_TANK.getAsInt(), tubes * ArcforgeConfig.HRSG_TANK_PER_TUBE_BANK.getAsInt());
        for (FilteredFluidTank tank : List.of(exhaust, feed, fuel, highSteam, lowSteam)) {
            tank.setCapacity(capacity);
        }
        exhaust.deserialize(input.childOrEmpty("exhaust_gas"));
        feed.deserialize(input.childOrEmpty("feedwater"));
        fuel.deserialize(input.childOrEmpty("fuel"));
        highSteam.deserialize(input.childOrEmpty("high_pressure_steam"));
        lowSteam.deserialize(input.childOrEmpty("low_pressure_steam"));
        flue.load(input);
        hotEnd = input.getBooleanOr("hot_positive", false) ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        hotSet = input.getBooleanOr("hot_set", false);
        frontSet = input.getBooleanOr("front_set", false);
        highOwed = input.getDoubleOr("high_owed", 0.0);
        lowOwed = input.getDoubleOr("low_owed", 0.0);
        fuelOwed = input.getDoubleOr("fuel_owed", 0.0);
        syncedRunning = input.getBooleanOr("running", false);
        targetsDirty = true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("tubes", tubes);
        output.putInt("burners", burners);
        exhaust.serialize(output.child("exhaust_gas"));
        feed.serialize(output.child("feedwater"));
        fuel.serialize(output.child("fuel"));
        highSteam.serialize(output.child("high_pressure_steam"));
        lowSteam.serialize(output.child("low_pressure_steam"));
        flue.save(output);
        output.putBoolean("hot_positive", hotEnd == Direction.AxisDirection.POSITIVE);
        output.putBoolean("hot_set", hotSet);
        output.putBoolean("front_set", frontSet);
        output.putDouble("high_owed", highOwed);
        output.putDouble("low_owed", lowOwed);
        output.putDouble("fuel_owed", fuelOwed);
        output.putBoolean("running", syncedRunning);
    }

    @Override
    public Component getDisplayName() {
        HrsgLayout layout = layout();
        String size = layout != null ? layout.width() + "×" + layout.height() + "×" + layout.length() : "";
        return Component.translatable("container.arcforge.heat_recovery_steam_generator.sized", size);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new HrsgMenu(containerId, inventory, worldPosition, items, data);
    }
}
