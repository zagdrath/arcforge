/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.conduit;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.redstone.Orientation;
import net.zagdrath.arcforge.item.conduit.ConduitFacadeItem;
import net.zagdrath.arcforge.conduit.ConduitFacades;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.zagdrath.arcforge.blockentity.conduit.ConduitBlockEntity;
import net.zagdrath.arcforge.conduit.ConduitCapabilities;
import net.zagdrath.arcforge.conduit.ConduitTier;
import net.zagdrath.arcforge.conduit.ConduitType;
import net.zagdrath.arcforge.conduit.ConnectionMode;
import net.zagdrath.arcforge.conduit.SideSetting;
import net.zagdrath.arcforge.conduit.network.ConduitNetworkManager;
import net.zagdrath.arcforge.item.conduit.ConduitFilterItem;
import net.zagdrath.arcforge.menu.conduit.ConduitFilterMenu;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.zagdrath.arcforge.registry.ModItems;

// A 6px pipe that auto-connects to conduits of the same type (any tier) and to machines. A side facing a
// machine follows the machine's side configuration ("auto"), unless the wrench forces it to input,
// output or disabled. The block state holds the resulting connection; the setting lives in the block
// entity. Whether a run is drawn as one straight tube is derived from the six sides (see straightAxis)
// rather than stored, which keeps the block state count down.
public class ConduitBlock extends BaseEntityBlock {
    public static final EnumProperty<ConnectionMode> NORTH = EnumProperty.create("north", ConnectionMode.class);
    public static final EnumProperty<ConnectionMode> SOUTH = EnumProperty.create("south", ConnectionMode.class);
    public static final EnumProperty<ConnectionMode> EAST = EnumProperty.create("east", ConnectionMode.class);
    public static final EnumProperty<ConnectionMode> WEST = EnumProperty.create("west", ConnectionMode.class);
    public static final EnumProperty<ConnectionMode> UP = EnumProperty.create("up", ConnectionMode.class);
    public static final EnumProperty<ConnectionMode> DOWN = EnumProperty.create("down", ConnectionMode.class);
    private static final Map<Direction, EnumProperty<ConnectionMode>> PROPERTIES = new EnumMap<>(Map.of(
            Direction.NORTH, NORTH, Direction.SOUTH, SOUTH, Direction.EAST, EAST,
            Direction.WEST, WEST, Direction.UP, UP, Direction.DOWN, DOWN));

    private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> PIPE_ARMS = Shapes.rotateAll(Block.box(5, 5, 0, 11, 11, 5));
    private static final Map<Direction, VoxelShape> INPUT_ARMS = Shapes.rotateAll(Shapes.or(Block.box(5, 5, 2, 11, 11, 5), Block.box(6, 6, 0, 10, 10, 2)));
    private static final Map<Direction, VoxelShape> OUTPUT_ARMS = Shapes.rotateAll(Shapes.or(Block.box(5, 5, 2, 11, 11, 5), Block.box(4, 4, 0, 12, 12, 2)));
    private static final Map<Direction.Axis, VoxelShape> STRAIGHT = Shapes.rotateAllAxis(Block.box(5, 5, 0, 11, 11, 16));
    // A Conduit Facade: a 16x16x1 panel over the side.
    private static final Map<Direction, VoxelShape> FACADES = Shapes.rotateAll(Block.box(0, 0, 0, 16, 16, 1));

    private final ConduitType conduitType;
    // The conduit being placed from a dyed item (see placing): its colour, before its block entity has it.
    private static final ThreadLocal<@Nullable Placing> PLACING = new ThreadLocal<>();

    private record Placing(BlockPos pos, @Nullable DyeColor color) {}
    private final ConduitTier tier;
    private final Map<BlockState, VoxelShape> shapeCache = new ConcurrentHashMap<>();
    // The shapes with facades, by state and which sides have one.
    private final Map<ShapeKey, VoxelShape> facadeShapeCache = new ConcurrentHashMap<>();

    private record ShapeKey(BlockState state, int facades) {}

    public ConduitBlock(BlockBehaviour.Properties properties, ConduitType conduitType, ConduitTier tier) {
        super(properties);
        this.conduitType = conduitType;
        this.tier = tier;
        BlockState state = stateDefinition.any();
        for (EnumProperty<ConnectionMode> property : PROPERTIES.values()) {
            state = state.setValue(property, ConnectionMode.NONE);
        }
        registerDefaultState(state);
    }

    public ConduitType getConduitType() {
        return conduitType;
    }

    public ConduitTier getTier() {
        return tier;
    }

    public static EnumProperty<ConnectionMode> property(Direction side) {
        return PROPERTIES.get(side);
    }

    public static ConnectionMode mode(BlockState state, Direction side) {
        return state.getValue(PROPERTIES.get(side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    // --- Shape ---

    // The axis of a straight run: both sides on one axis are pipes and the other four are empty.
    public static Direction.@Nullable Axis straightAxis(BlockState state) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            if (mode(state, positive) != ConnectionMode.PIPE || mode(state, positive.getOpposite()) != ConnectionMode.PIPE) {
                continue;
            }
            boolean othersEmpty = true;
            for (Direction side : Direction.values()) {
                if (side.getAxis() != axis && mode(state, side) != ConnectionMode.NONE) {
                    othersEmpty = false;
                }
            }
            if (othersEmpty) {
                return axis;
            }
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        ConduitFacades facades = facades(level, pos);
        if (facades.isEmpty()) {
            return shapeCache.computeIfAbsent(state, ConduitBlock::buildShape);
        }
        // Six facades enclose the conduit: a solid block to stand on and walk against. Otherwise the conduit and its panels.
        return facadeShapeCache.computeIfAbsent(new ShapeKey(state, facades.mask()), key -> {
            if (key.facades() == 0b111111) {
                return Shapes.block();
            }
            VoxelShape shape = shapeCache.computeIfAbsent(key.state(), ConduitBlock::buildShape);
            for (Direction side : Direction.values()) {
                if ((key.facades() & 1 << side.ordinal()) != 0) {
                    shape = Shapes.or(shape, FACADES.get(side));
                }
            }
            return shape.optimize();
        });
    }

    // The facade panel on a side, for working out whether a hit landed on it.
    public static VoxelShape facade(Direction side) {
        return FACADES.get(side);
    }

    public static ConduitFacades facades(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit ? conduit.getFacades() : ConduitFacades.NONE;
    }

    private static VoxelShape buildShape(BlockState state) {
        Direction.Axis straight = straightAxis(state);
        if (straight != null) {
            return STRAIGHT.get(straight);
        }
        VoxelShape shape = CORE;
        for (Direction side : Direction.values()) {
            shape = switch (mode(state, side)) {
                case PIPE -> Shapes.or(shape, PIPE_ARMS.get(side));
                case INPUT -> Shapes.or(shape, INPUT_ARMS.get(side));
                case OUTPUT -> Shapes.or(shape, OUTPUT_ARMS.get(side));
                case NONE -> shape;
            };
        }
        return shape.optimize();
    }

    // --- Connections ---

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(property(side), computeSide(context.getLevel(), context.getClickedPos(), side, ConnectionMode.NONE));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        ConnectionMode current = mode(state, side);
        ConnectionMode updated = computeSide(level, pos, side, current);
        if (updated != current && level instanceof ServerLevel serverLevel) {
            ConduitNetworkManager.get(serverLevel).markDirty(pos);
        }
        return state.setValue(property(side), updated);
    }

    // A neighbour changed: a filter with a redstone mode follows the conduit's own redstone input (see
    // ConduitBlockEntity.updatePowered). Only conduits that take filters care.
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && ConduitBlockEntity.acceptsFilters(conduitType) && level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit) {
            conduit.updatePowered();
        }
    }

    // Decides a side's connection from its wrench setting:
    //  - a same-type conduit connects unless either end is disabled, the two are sheathed in different colours,
    //    or (for fluid conduits) the two hold different fluids;
    //  - next to anything else, auto asks the block (see ConduitCapabilities.autoMode), a forced
    //    input/output applies while the block has the capability, and disabled never connects;
    //  - once the neighbour is gone (air) the setting goes back to auto.
    ConnectionMode computeSide(LevelReader level, BlockPos pos, Direction side, ConnectionMode current) {
        BlockPos neighbourPos = pos.relative(side);
        ConduitBlockEntity own = level.getBlockEntity(pos) instanceof ConduitBlockEntity be ? be : null;
        SideSetting setting = own != null ? own.getSetting(side) : SideSetting.AUTO;
        BlockState neighbourState = level.getBlockState(neighbourPos);

        if (neighbourState.getBlock() instanceof ConduitBlock other && other.conduitType == conduitType) {
            ConduitBlockEntity neighbour = level.getBlockEntity(neighbourPos) instanceof ConduitBlockEntity be ? be : null;
            boolean disabled = setting == SideSetting.DISABLED || (neighbour != null && neighbour.isSideDisabled(side.getOpposite()));
            if (disabled || hasConflictingFluids(own, neighbour) || !ConduitBlockEntity.colorsMatch(colorAt(pos, own), colorAt(neighbourPos, neighbour))) {
                return ConnectionMode.NONE;
            }
            return ConnectionMode.PIPE;
        }

        // Capabilities can only be queried on a full level with the neighbour loaded; keep what we have.
        if (!(level instanceof Level fullLevel) || !fullLevel.isLoaded(neighbourPos)) {
            return current == ConnectionMode.PIPE ? ConnectionMode.NONE : current;
        }
        if (neighbourState.isAir()) {
            if (own != null) {
                own.setSetting(side, SideSetting.AUTO);
            }
            return ConnectionMode.NONE;
        }
        return switch (setting) {
            case AUTO -> ConduitCapabilities.autoMode(fullLevel, pos, side, conduitType);
            case INPUT -> ConduitCapabilities.canConnect(fullLevel, pos, side, conduitType) ? ConnectionMode.INPUT : ConnectionMode.NONE;
            case OUTPUT -> ConduitCapabilities.canConnect(fullLevel, pos, side, conduitType) ? ConnectionMode.OUTPUT : ConnectionMode.NONE;
            case DISABLED -> ConnectionMode.NONE;
        };
    }

    // Runs place (an item placing a conduit at pos) with that conduit's colour already known. A placed block only gets
    // its item's colour after it's in the world, and in between it and its neighbours work out their joins: without
    // this it would count as unsheathed and join a differently coloured neighbour for a moment (long enough for the
    // client to show the arm and items or fluid moving through it).
    public static <T> T placing(BlockPos pos, @Nullable DyeColor color, Supplier<T> place) {
        Placing outer = PLACING.get();
        PLACING.set(new Placing(pos.immutable(), color));
        try {
            return place.get();
        } finally {
            PLACING.set(outer);
        }
    }

    private static @Nullable DyeColor colorAt(BlockPos pos, @Nullable ConduitBlockEntity conduit) {
        Placing placing = PLACING.get();
        if (placing != null && placing.pos().equals(pos)) {
            return placing.color();
        }
        return conduit != null ? conduit.getColor() : null;
    }

    // A fluid network carries one fluid at a time, so conduits holding different fluids stay apart.
    private static boolean hasConflictingFluids(@Nullable ConduitBlockEntity a, @Nullable ConduitBlockEntity b) {
        if (a == null || b == null) {
            return false;
        }
        FluidStack fa = a.getFluid();
        FluidStack fb = b.getFluid();
        return !fa.isEmpty() && !fb.isEmpty() && !FluidStack.isSameFluidSameComponents(fa, fb);
    }

    // Once placed (and its item's colour applied), it and its neighbours reconsider their joins.
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.@Nullable LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit) {
            conduit.setColor(net.zagdrath.arcforge.item.conduit.ConduitBlockItem.color(stack));
        }
        if (!level.isClientSide()) {
            refreshConnections(level, pos);
            for (Direction side : Direction.values()) {
                refreshConnections(level, pos.relative(side));
            }
        }
    }

    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        var drops = super.getDrops(state, params);
        var entity = params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        DyeColor color = entity instanceof ConduitBlockEntity conduit ? conduit.getColor() : null;
        return drops.stream().map(stack -> stack.getItem() instanceof net.zagdrath.arcforge.item.conduit.ConduitBlockItem
                ? net.zagdrath.arcforge.item.conduit.ConduitBlockItem.recolor(stack, color) : stack).toList();
    }

    // Re-evaluates the conduits touching a machine, e.g. after its side configuration or facing changed.
    public static void refreshAround(Level level, BlockPos machinePos) {
        if (level.isClientSide()) {
            return;
        }
        for (Direction side : Direction.values()) {
            refreshConnections(level, machinePos.relative(side));
        }
    }

    // Re-evaluates every side, e.g. after a fluid network empties and can now merge with its neighbours.
    public static void refreshConnections(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ConduitBlock conduit)) {
            return;
        }
        BlockState updated = state;
        for (Direction side : Direction.values()) {
            updated = updated.setValue(property(side), conduit.computeSide(level, pos, side, mode(state, side)));
        }
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            if (level instanceof ServerLevel serverLevel) {
                ConduitNetworkManager.get(serverLevel).markDirty(pos);
            }
        }
    }

    // --- Wrench (server side; see WrenchItem): the clicked side cycles its setting (sneaking: backward) ---

    public InteractionResult useWrench(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState state = level.getBlockState(pos);
        boolean sneaking = player != null && player.isSecondaryUseActive();

        Vec3 offset = context.getClickLocation().subtract(Vec3.atCenterOf(pos));

        Direction side = Direction.getApproximateNearest(offset);
        BlockPos neighbourPos = pos.relative(side);
        Component result;

        ConduitBlockEntity own = level.getBlockEntity(pos) instanceof ConduitBlockEntity be ? be : null;
        BlockState neighbourState = level.getBlockState(neighbourPos);

        if (own == null) {
            result = Component.translatable("message.arcforge.conduit.nothing");
        } else if (neighbourState.getBlock() instanceof ConduitBlock other && other.conduitType == conduitType
                && level.getBlockEntity(neighbourPos) instanceof ConduitBlockEntity neighbour) {
            SideSetting setting = mode(state, side) == ConnectionMode.PIPE ? SideSetting.DISABLED : SideSetting.AUTO;
            own.setSetting(side, setting);
            neighbour.setSetting(side.getOpposite(), setting);
            refreshConnections(level, pos);
            refreshConnections(level, neighbourPos);
            boolean connected = mode(level.getBlockState(pos), side) == ConnectionMode.PIPE;
            result = Component.translatable(connected ? "message.arcforge.conduit.connected" : "message.arcforge.conduit.disconnected");
        } else if (!neighbourState.isAir()
                && (own.getSetting(side) != SideSetting.AUTO || ConduitCapabilities.canConnect(level, pos, side, conduitType))) {
            SideSetting next = own.getSetting(side).next(sneaking);
            own.setSetting(side, next);
            refreshConnections(level, pos);
            ConnectionMode effective = mode(level.getBlockState(pos), side);
            result = next == SideSetting.AUTO
                    ? Component.translatable("message.arcforge.conduit.auto", effective.getDisplayName())
                    : next.getDisplayName();
        } else {
            result = Component.translatable("message.arcforge.conduit.nothing");
        }

        if (player != null) {
            player.sendOverlayMessage(Component.translatable("message.arcforge.conduit.side",
                    Component.translatable("conduit_side.arcforge." + side.getSerializedName()), result));
        }
        return InteractionResult.SUCCESS;
    }

    // --- Conduit Filters (see ConduitFilterItem) ---

    // The side of the conduit at pos that a click at `hit` points at, as the Wrench works it out.
    public static Direction sideAt(BlockPos pos, Vec3 hit) {
        return Direction.getApproximateNearest(hit.subtract(Vec3.atCenterOf(pos)));
    }

    // A Conduit Filter in hand goes on to the item (installing it) rather than being handled here. A Conduit Facade goes on
    // the side the crosshair is toward (facadeSide), connected or not; a block used on a facade dresses it in that block
    // (handing back the block it had).
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ConduitFilterItem) {
            return InteractionResult.PASS;
        }
        if (stack.is(ModItems.CONDUIT_FACADE.get())) {
            Direction side = facadeSide(level, pos, hit.getLocation(), hit.getDirection());
            return side != null ? attachFacade(stack, level, pos, player, side) : InteractionResult.FAIL;
        }
        Direction facade = facadeAt(level, pos, hit.getLocation());
        BlockState dress = facade != null ? ConduitFacadeItem.targetFor(stack) : null;
        if (dress != null) {
            return dress(level, pos, player, facade, dress, stack);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    // Mounts a facade (blank, or the block it carries) on a side of the conduit at pos; FAIL when that side has one.
    public static InteractionResult attachFacade(ItemStack stack, Level level, BlockPos pos, Player player, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit) || conduit.getFacades().has(side)) {
            return InteractionResult.FAIL;
        }
        BlockState target = ConduitFacadeItem.target(stack);
        if (target != null && !ConduitFacadeItem.canCopy(target)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            conduit.setFacade(side, new ConduitFacades.Facade(target));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    // Where a facade used at a point on the conduit goes: the side the point lies toward from the middle (an arm's side
    // too, so a connected side can take one), else the face clicked; null when both have one.
    public static @Nullable Direction facadeSide(BlockGetter level, BlockPos pos, Vec3 hit, Direction face) {
        ConduitFacades facades = facades(level, pos);
        Direction toward = sideAt(pos, hit);
        if (!facades.has(toward)) {
            return toward;
        }
        return !facades.has(face) ? face : null;
    }

    // The facade a point on the conduit lies on, or null.
    public static @Nullable Direction facadeAt(BlockGetter level, BlockPos pos, Vec3 hit) {
        ConduitFacades facades = facades(level, pos);
        Vec3 local = hit.subtract(pos.getX(), pos.getY(), pos.getZ());
        for (Direction side : Direction.values()) {
            if (facades.has(side) && FACADES.get(side).bounds().inflate(1.0E-4).contains(local)) {
                return side;
            }
        }
        return null;
    }

    // Dresses the facade on a side in a block (one taken from the stack), or undresses it (block null); the block it
    // had goes back to the player.
    private static InteractionResult dress(Level level, BlockPos pos, Player player, Direction side, @Nullable BlockState block, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit)) {
            return InteractionResult.FAIL;
        }
        BlockState old = conduit.getFacades().target(side);
        if (block != null && old != null && old.getBlock() == block.getBlock()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            conduit.setFacade(side, new ConduitFacades.Facade(block));
            if (!player.hasInfiniteMaterials()) {
                if (block != null) {
                    stack.consume(1, player);
                }
                if (old != null) {
                    ItemStack back = new ItemStack(old.getBlock());
                    if (!player.getInventory().add(back)) {
                        Block.popResourceFromFace(level, pos, side, back);
                    }
                }
            }
            level.playSound(null, pos, (block != null ? block : old).getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    // Takes the facade off a side and drops it (with the block it was dressed in); false when there's none.
    public static boolean detachFacade(Level level, BlockPos pos, @Nullable Player player, Direction side) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit) || !conduit.getFacades().has(side)) {
            return false;
        }
        if (!level.isClientSide()) {
            if (player == null || !player.hasInfiniteMaterials()) {
                conduit.getFacades().drops(side).forEach(drop -> Block.popResourceFromFace(level, pos, side, drop));
            }
            conduit.setFacade(side, null);
            level.playSound(null, pos, SoundEvents.METAL_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }

    // Sneak-use with an empty hand on a facade: a dressed one gives its block back first, then the facade comes off.
    // Otherwise an empty hand on a filtered side opens that filter's settings.
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Direction facade = facadeAt(level, pos, hit.getLocation());
        if (player.isSecondaryUseActive() && facade != null) {
            if (facades(level, pos).target(facade) != null) {
                return dress(level, pos, player, facade, null, ItemStack.EMPTY);
            }
            detachFacade(level, pos, player, facade);
            return InteractionResult.SUCCESS;
        }
        Direction side = sideAt(pos, hit.getLocation());
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit) || !conduit.hasFilter(side)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ConduitFilterMenu(id, inventory, pos, side),
                    Component.translatable("gui.arcforge.conduit_filter.title")), buf -> {
                        buf.writeBlockPos(pos);
                        Direction.STREAM_CODEC.encode(buf, side);
                    });
        }
        return InteractionResult.SUCCESS;
    }

    // Mining a conduit takes off the facade you're looking at first; the conduit itself goes once none is in the way.
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack toolStack, boolean willHarvest,
            FluidState fluid) {
        Direction facade = facadeLookedAt(level, pos, player);
        if (facade != null) {
            detachFacade(level, pos, player, facade);
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, toolStack, willHarvest, fluid);
    }

    // Pick block (and Jade's name and icon): the facade you're looking at, otherwise the conduit.
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        Direction side = facadeLookedAt(level, pos, player);
        ConduitFacades.Facade facade = side != null ? facades(level, pos).get(side) : null;
        if (facade != null) {
            return facade.toItem();
        }
        ItemStack result = super.getCloneItemStack(level, pos, state, includeData, player);
        return net.zagdrath.arcforge.item.conduit.ConduitBlockItem.recolor(result,
                level.getBlockEntity(pos) instanceof ConduitBlockEntity conduit ? conduit.getColor() : null);
    }

    private static @Nullable Direction facadeLookedAt(BlockGetter level, BlockPos pos, Player player) {
        if (facades(level, pos).isEmpty()) {
            return null;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos)) {
            return null;
        }
        return facadeAt(level, pos, blockHit.getLocation());
    }

    // A facade of an opaque block hides the neighbour's face behind it, like a full block would.
    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir) {
        ConduitFacades facades = level.getModelData(pos).get(ConduitBlockEntity.FACADES);
        if (facades == null || !facades.has(dir)) {
            return false;
        }
        BlockState target = facades.target(dir);
        return target == null || target.canOcclude();
    }

    // --- Block entity ---

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConduitBlockEntity(pos, state);
    }

    // Clients move item packets between server updates; everything else is driven by the network manager.
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && conduitType == ConduitType.ITEM
                ? createTickerHelper(type, ModBlockEntityTypes.TRANSPARENT_CONDUIT.get(), ConduitBlockEntity::clientTick)
                : null;
    }
}
