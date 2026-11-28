/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import java.util.EnumSet;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ShellMultiblockBlockEntity;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;

// A casing of the Gas Turbine Array: a tube 3 to 7 blocks across (width and height each) and 7 to 21 long along
// either horizontal axis, with Pressure Glass windows (on its faces, not its edges, once it's wider than 3x3). Formed, its
// casings and windows draw nothing but their port plates: GasTurbineArrayRenderer draws one gas turbine-generator set
// (see GasTurbineLayout), and each collides as the model's pieces in it. The casings in the middle of the two end faces must be casings: END marks the
// intake (which needs air in front of it, and can't hold a port) and the exhaust. The master picks which is
// which when the structure forms (see GasTurbineArrayBlockEntity.onFormed).
public class GasTurbineArrayCasingBlock extends ShellCasingBlock {
    public enum End implements StringRepresentable {
        NONE("none"), INTAKE("intake"), EXHAUST("exhaust");

        private final String name;

        End(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<End> END = EnumProperty.create("end", End.class);
    // Its sizes: the Heat Recovery Steam Generator's, 3 to 7 across (width and height each) and 7 to 21 long.
    public static final int MIN_SIDE = 3, MAX_SIDE = 7, MIN_LENGTH = 7, MAX_LENGTH = 21;
    public static final ShellStructure STRUCTURE = new ShellStructure(block -> block instanceof GasTurbineArrayCasingBlock,
            EnumSet.of(Direction.Axis.X, Direction.Axis.Z), ShellStructure.tube(MIN_SIDE, MAX_SIDE, MIN_LENGTH, MAX_LENGTH), true);

    public GasTurbineArrayCasingBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(END, End.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(END);
    }

    @Override
    public BlockState looseState(BlockState state) {
        return super.looseState(state).setValue(END, End.NONE);
    }

    // The intake's middle stays open to the air, so it never holds a port.
    @Override
    public boolean holdsPorts(BlockState state) {
        return state.getValue(END) != End.INTAKE;
    }

    // Formed, it collides as the pieces of the model in it (see GasTurbineHitbox), so players walk the skid's walkway; it's
    // picked as a full block, so the whole array is one target with one outline (see TurbineOutline).
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(FORMED) ? GasTurbineHitbox.casing(level, pos, state) : null;
        return shape != null ? shape : super.getCollisionShape(state, level, pos, context);
    }

    // Still a whole block to whatever hangs on it (levers, buttons, torches, redstone), so the array keeps its controls.
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) ? Shapes.block() : super.getBlockSupportShape(state, level, pos);
    }

    @Override
    public ShellStructure structure() {
        return STRUCTURE;
    }

    @Override
    protected BlockEntityType<? extends ShellMultiblockBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.GAS_TURBINE_ARRAY.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasTurbineArrayBlockEntity(pos, state);
    }

    // Clients tick the formed master too, for its running sound and exhaust haze (see GasTurbineArrayBlockEntity.clientTick).
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            if (!state.getValue(FORMED) || type != blockEntityType()) {
                return null;
            }
            BlockEntityTicker<GasTurbineArrayBlockEntity> ticker = (innerLevel, pos, blockState, turbine) -> turbine.clientTick();
            return (BlockEntityTicker<T>) (BlockEntityTicker<?>) ticker;
        }
        return super.getTicker(level, state, type);
    }
}
