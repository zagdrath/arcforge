/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import java.util.EnumSet;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.zagdrath.arcforge.blockentity.multiblock.HeatRecoverySteamGeneratorBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ShellMultiblockBlockEntity;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.registry.ModBlocks;
import net.zagdrath.arcforge.steam.HrsgLayout;

// A casing of the Heat Recovery Steam Generator (Hardened tier): a box lying along either horizontal axis, 7 to 21 long,
// its cross-section 3 to 7 wide and 3 to 7 tall, all casings (no windows, see ShellStructure.casingsOnly). Its core holds
// HRSG Tube Banks (each takes hrsg.heatPerTubeBank HU/t from the gas), Duct Burners and air. Formed, it's drawn as one heat
// recovery boiler (see HrsgLayout); its casings stay whole blocks to walk on and hang things from.
public class HrsgCasingBlock extends ShellCasingBlock {
    public static final ShellStructure STRUCTURE = ShellStructure.casingsOnlyWithCore(block -> block instanceof HrsgCasingBlock,
            EnumSet.of(Direction.Axis.X, Direction.Axis.Z),
            ShellStructure.tube(HrsgLayout.MIN_SIDE, HrsgLayout.MAX_SIDE, HrsgLayout.MIN_LENGTH, HrsgLayout.MAX_LENGTH),
            state -> state.is(ModBlocks.HRSG_TUBE_BANK.get()) || state.is(ModBlocks.DUCT_BURNER.get()));

    public HrsgCasingBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public ShellStructure structure() {
        return STRUCTURE;
    }

    @Override
    protected BlockEntityType<? extends ShellMultiblockBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.HEAT_RECOVERY_STEAM_GENERATOR.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeatRecoverySteamGeneratorBlockEntity(pos, state);
    }

    // Clients tick the formed master too, for the heat shimmer over its stack (see HeatRecoverySteamGeneratorBlockEntity.clientTick).
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            if (!state.getValue(FORMED) || type != blockEntityType()) {
                return null;
            }
            BlockEntityTicker<HeatRecoverySteamGeneratorBlockEntity> ticker = (innerLevel, pos, blockState, hrsg) -> hrsg.clientTick();
            return (BlockEntityTicker<T>) (BlockEntityTicker<?>) ticker;
        }
        return super.getTicker(level, state, type);
    }
}
