/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zagdrath.arcforge.blockentity.multiblock.CubeMultiblockBlockEntity;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.multiblock.MultiblockController;
import net.zagdrath.arcforge.multiblock.MultiblockPart;
import net.zagdrath.arcforge.multiblock.PortHolder;
import net.zagdrath.arcforge.sound.MachineSounds;

// A casing of a 3x3x3 cube multiblock (the Arc Crushing Array, the Induction Furnace Array). 27 of the
// same casing form the machine: the centre block (part=center) draws the whole 48px machine model and
// runs it; the others (part=other) draw nothing. Formed casings let light through (the centre is
// enclosed, so its model would otherwise render black) but keep full collision and selection boxes, so
// the machine is still solid and clickable.
public abstract class CubeCasingBlock extends BaseEntityBlock implements MultiblockPart, PortHolder {
    public enum Part implements StringRepresentable {
        NONE("none"), CENTER("center"), OTHER("other");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    // Casings that can form a larger box (see CubeMultiblockStructure) have this too: set while they are part of one.
    public static final BooleanProperty BOX = BooleanProperty.create("box");

    protected CubeCasingBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.NONE).setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public static boolean isFormed(BlockState state) {
        return state.getValue(PART) != Part.NONE;
    }

    // Whether this casing is part of a formed box larger than 3x3x3.
    public static boolean isBox(BlockState state) {
        return state.hasProperty(BOX) && state.getValue(BOX);
    }

    public static BlockState withoutBox(BlockState state) {
        return state.hasProperty(BOX) ? state.setValue(BOX, false) : state;
    }

    // The structure these casings build.
    protected abstract CubeMultiblockStructure<?> structure();

    protected abstract BlockEntityType<? extends CubeMultiblockBlockEntity> blockEntityType();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LIT);
    }

    // Only the centre of a formed cube runs; on clients it keeps its running loop going.
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != Part.CENTER || type != blockEntityType()) {
            return null;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return MachineSounds.clientTicker();
        }
        BlockEntityTicker<CubeMultiblockBlockEntity> ticker = (innerLevel, pos, blockState, machine) -> machine.serverTick(serverLevel, pos, blockState);
        return (BlockEntityTicker<T>) (BlockEntityTicker<?>) ticker;
    }

    // --- Light: formed casings are see-through for light, so the machine model is lit normally ---

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return isFormed(state) ? Shapes.empty() : super.getOcclusionShape(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return isFormed(state);
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return isFormed(state) ? 0 : super.getLightDampening(state);
    }

    // --- Formation: placing, breaking or wrenching a casing re-evaluates its structure ---

    // Completed by a player: the front faces them.
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            structure().rebuild(serverLevel, pos, placer != null ? placer.position() : null);
        }
    }

    // Placed any other way (e.g. by commands), formation runs a tick later.
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        structure().rebuild(level, pos, null);
    }

    // The signal into this casing may have changed: the machine looks again (see CubeMultiblockBlockEntity.isPowered).
    // Redstone updates the neighbours of every block whose signal it changes, as redstone lamps rely on.
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        if (!level.isClientSide() && isFormed(state) && structure().findController(level, pos) instanceof CubeMultiblockBlockEntity machine) {
            machine.invalidatePower();
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (!level.getBlockState(pos).is(this)) {
            structure().rebuildAround(level, pos);
        }
    }

    @Override
    public @Nullable MultiblockController findController(Level level, BlockPos pos) {
        return structure().findController(level, pos);
    }

    // Wrench (Configure mode): on a formed cube, turn it clockwise (as Rotate mode does); otherwise recheck the structure.
    @Override
    public InteractionResult useWrench(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos center = structure().findCenter(level, pos);
        if (center != null) {
            // Turned as Rotate mode turns it, its ports with it.
            if (level.getBlockEntity(center) instanceof CubeMultiblockBlockEntity machine) {
                net.minecraft.network.chat.Component done = machine.turn(true);
                if (done != null && player != null) {
                    player.sendOverlayMessage(done);
                }
            }
        } else {
            structure().rebuild(serverLevel, pos, player != null ? player.position() : null);
        }
        return InteractionResult.SUCCESS;
    }

    // Any casing of a formed cube opens its GUI.
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos center = structure().findCenter(level, pos);
        if (center == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && level.getBlockEntity(center) instanceof CubeMultiblockBlockEntity machine) {
            player.openMenu(machine, center);
        }
        return InteractionResult.SUCCESS;
    }
}
