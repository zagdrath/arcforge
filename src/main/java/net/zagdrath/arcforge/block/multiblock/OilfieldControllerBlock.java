/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zagdrath.arcforge.blockentity.multiblock.OilDerrickBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.CrackingUnitBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.DieselGeneratorBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.SteamCrackerBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.PumpjackBlockEntity;
import net.zagdrath.arcforge.multiblock.MultiblockController;
import net.zagdrath.arcforge.multiblock.OilfieldController;
import net.zagdrath.arcforge.multiblock.OilfieldStructures;
import net.zagdrath.arcforge.multiblock.PlantKind;
import net.zagdrath.arcforge.multiblock.PortHolder;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.sound.MachineSounds;

// The controller of an oil or refinery fixed-size multiblock (see PlantKind): the Oil Derrick's (in the middle of one
// side of the rig's floor, its panel facing out), the Pumpjack's (the middle of the skid's far end, facing away from
// the well), the Cracking Unit's, Steam Cracker's or Diesel Generator's (the middle of the bottom of one end, facing
// out). Its block entity runs the structure and holds its contents. LIT while it works. A formed controller draws
// nothing but its port plates (see OilfieldCasingBlock).
public class OilfieldControllerBlock extends BaseEntityBlock implements OilfieldPart, PortHolder {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final PlantKind kind;

    public OilfieldControllerBlock(BlockBehaviour.Properties properties, PlantKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FORMED, false).setValue(LIT, false));
    }

    public PlantKind getKind() {
        return kind;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case DERRICK -> new OilDerrickBlockEntity(pos, state);
            case PUMPJACK -> new PumpjackBlockEntity(pos, state);
            case CRACKING_UNIT -> new CrackingUnitBlockEntity(pos, state);
            case DIESEL_GENERATOR -> new DieselGeneratorBlockEntity(pos, state);
            case STEAM_CRACKER -> new SteamCrackerBlockEntity(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel serverLevel)) {
            // Clients tick the Diesel Generator for its running sound and exhaust smoke (see
            // DieselGeneratorBlockEntity.clientTick), and the Oil Derrick and Pumpjack for their running loops.
            return switch (kind) {
                case DIESEL_GENERATOR -> createTickerHelper(type, ModBlockEntityTypes.DIESEL_GENERATOR.get(),
                        (innerLevel, pos, blockState, generator) -> generator.clientTick());
                case DERRICK -> createTickerHelper(type, ModBlockEntityTypes.OIL_DERRICK.get(), MachineSounds.clientTicker());
                case PUMPJACK -> createTickerHelper(type, ModBlockEntityTypes.PUMPJACK.get(), MachineSounds.clientTicker());
                default -> null;
            };
        }
        return switch (kind) {
            case DERRICK -> createTickerHelper(type, ModBlockEntityTypes.OIL_DERRICK.get(), (innerLevel, pos, blockState, rig) -> rig.serverTick(serverLevel));
            case PUMPJACK -> createTickerHelper(type, ModBlockEntityTypes.PUMPJACK.get(), (innerLevel, pos, blockState, unit) -> unit.serverTick(serverLevel));
            case CRACKING_UNIT -> createTickerHelper(type, ModBlockEntityTypes.CRACKING_UNIT.get(),
                    (innerLevel, pos, blockState, cracker) -> cracker.serverTick(serverLevel));
            case DIESEL_GENERATOR -> createTickerHelper(type, ModBlockEntityTypes.DIESEL_GENERATOR.get(),
                    (innerLevel, pos, blockState, generator) -> generator.serverTick(serverLevel));
            case STEAM_CRACKER -> createTickerHelper(type, ModBlockEntityTypes.STEAM_CRACKER.get(),
                    (innerLevel, pos, blockState, cracker) -> cracker.serverTick(serverLevel));
        };
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            OilfieldStructures.notifyChanged(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        OilfieldStructures.notifyChanged(level, pos);
    }

    // The controller always opens its GUI, even while the structure is incomplete, so its contents stay reachable.
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MenuProvider menu) {
            player.openMenu(menu, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable MultiblockController findController(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof OilfieldController controller && controller.isFormed() ? controller : null;
    }

    // Wrench (Configure mode): recheck, and say whether the structure is formed.
    @Override
    public InteractionResult useWrench(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof OilfieldController controller)) {
            return InteractionResult.PASS;
        }
        controller.checkNow();
        Player player = context.getPlayer();
        if (player != null) {
            boolean gasWell = !controller.isFormed() && controller instanceof net.zagdrath.arcforge.blockentity.multiblock.PumpjackBlockEntity
                    && OilfieldStructures.gasWellFor(level, pos) != null;
            player.sendOverlayMessage(Component.translatable(controller.isFormed() ? "message.arcforge.oilfield.formed"
                    : gasWell ? "message.arcforge.pumpjack.gas_well" : "message.arcforge.oilfield.incomplete"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED, LIT);
    }

    // A formed controller's shape follows the model (see PlantHitbox).
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(FORMED) ? PlantHitbox.shape(level, pos) : null;
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(FORMED) ? PlantHitbox.shape(level, pos) : null;
        return shape != null ? shape : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) ? Shapes.block() : super.getBlockSupportShape(state, level, pos);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return state.getValue(FORMED) ? Shapes.empty() : super.getOcclusionShape(state);
    }
}
