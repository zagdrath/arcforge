/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.redstone;

import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;

// The Redstone Link: a small plate placed on any face of a block, like a button, that sends or receives a redstone signal
// on a named channel (RedstoneChannels), anywhere in range.
// - SENDER: reads the strongest signal going into the block it's on and into itself, and sends it on its channel.
// - Receiver: puts out the strongest signal from the senders on its channel in range, weakly round it and strongly into
//   the block it's on, as a lever does, so that block powers what's beside it.
// POWER is what it sends or puts out (0-15), and lights the antenna's tip. A Link is placed as a receiver, or a sender
// when placed sneaking; sneak-right-click with an empty hand (or the Wrench in Configure mode) switches it.
// Right-click opens its channel list (RedstoneLinkMenu).
public class RedstoneLinkBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty SENDER = BooleanProperty.create("sender");
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    private final Function<BlockState, VoxelShape> shapes;

    public RedstoneLinkBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL).setValue(SENDER, false)
                .setValue(POWER, 0));
        shapes = makeShapes();
    }

    // The 10 x 10 plate, 3 px off the face it's on (z 16 here, as the Throttle Lever's shape is built), turned for each
    // face and facing. The thin antenna is left out, so the plate is what you click.
    private Function<BlockState, VoxelShape> makeShapes() {
        Map<AttachFace, Map<Direction, VoxelShape>> byFace = Shapes.rotateAttachFace(Block.boxZ(10.0, 10.0, 13.0, 16.0));
        return getShapeForEachState(state -> byFace.get(state.getValue(FACE)).get(state.getValue(FACING)), SENDER, POWER);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, SENDER, POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    // Placed sneaking: a sender.
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        Player player = context.getPlayer();
        return state == null ? null : state.setValue(SENDER, player != null && player.isSecondaryUseActive());
    }

    // The direction from the Link to the block it's on (getConnectedDirection points away from it, as a lever's does).
    public static Direction attachedTo(BlockState state) {
        return getConnectedDirection(state).getOpposite();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                toggle(state, level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RedstoneLinkBlockEntity link) {
            serverPlayer.openMenu(link, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    // Switches between sender and receiver, saying which in the action bar (sneak-right-click, the Wrench).
    public void toggle(BlockState state, Level level, BlockPos pos, @Nullable Player player) {
        boolean sender = !state.getValue(SENDER);
        setMode(state, level, pos, sender);
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, sender ? 0.55F : 0.5F);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(sender ? "gui.arcforge.redstone_link.sender" : "gui.arcforge.redstone_link.receiver"));
        }
    }

    // Sets the mode: a switched Link starts dark, then reads its input (sender) or its channel (receiver).
    public void setMode(BlockState state, Level level, BlockPos pos, boolean sender) {
        if (state.getValue(SENDER) == sender) {
            return;
        }
        BlockState after = state.setValue(SENDER, sender).setValue(POWER, 0);
        level.setBlockAndUpdate(pos, after);
        if (state.getValue(POWER) > 0 && !state.getValue(SENDER)) {
            updateNeighbours(after, level, pos);
        }
        if (level.getBlockEntity(pos) instanceof RedstoneLinkBlockEntity link) {
            link.onModeChanged();
        }
    }

    // A receiver's output: set it and tell the neighbours and the block it's on.
    public void setPower(BlockState state, Level level, BlockPos pos, int power) {
        BlockState after = state.setValue(POWER, power);
        level.setBlock(pos, after, Block.UPDATE_ALL);
        updateNeighbours(after, level, pos);
    }

    // A sender reads its input whenever something round it changes.
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && state.getValue(SENDER) && level.getBlockEntity(pos) instanceof RedstoneLinkBlockEntity link) {
            link.readInput();
        }
    }

    // Scheduled when a sender loads or is placed (see RedstoneLinkBlockEntity.onLoad, onPlace).
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SENDER) && level.getBlockEntity(pos) instanceof RedstoneLinkBlockEntity link) {
            link.readInput();
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this) && state.getValue(SENDER)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!movedByPiston && !state.getValue(SENDER) && state.getValue(POWER) > 0) {
            updateNeighbours(state, level, pos);
        }
    }

    // --- Signal: receivers only ---

    @Override
    protected boolean isSignalSource(BlockState state) {
        return !state.getValue(SENDER);
    }

    @Override
    protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(SENDER) ? 0 : state.getValue(POWER);
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return !state.getValue(SENDER) && getConnectedDirection(state) == direction ? state.getValue(POWER) : 0;
    }

    // As LeverBlock: tell the neighbours and the block it's on (and that block's neighbours).
    private void updateNeighbours(BlockState state, Level level, BlockPos pos) {
        Direction front = getConnectedDirection(state).getOpposite();
        Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, front,
                front.getAxis().isHorizontal() ? Direction.UP : state.getValue(FACING));
        level.updateNeighborsAt(pos, this, orientation);
        level.updateNeighborsAt(pos.relative(front), this, orientation);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RedstoneLinkBlockEntity(pos, state);
    }
}
