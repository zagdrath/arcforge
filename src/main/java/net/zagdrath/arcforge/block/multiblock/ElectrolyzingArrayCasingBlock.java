/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.zagdrath.arcforge.blockentity.multiblock.CubeMultiblockBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ElectrolyzingArrayBlockEntity;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.steam.ElectrolyzingArrayMesh;

// A casing of the Electrolyzing Array; 27 in a solid 3x3x3 cube form the machine (see CubeCasingBlock). Formed, they
// draw nothing but their port plates (the centre's renderer draws the plant, ElectrolyzingArrayRenderer), but keep full
// collision.
public class ElectrolyzingArrayCasingBlock extends CubeCasingBlock {
    public static final CubeMultiblockStructure<ElectrolyzingArrayBlockEntity> STRUCTURE =
            new CubeMultiblockStructure<>(ElectrolyzingArrayCasingBlock.class, ElectrolyzingArrayBlockEntity.class);

    public ElectrolyzingArrayCasingBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected CubeMultiblockStructure<?> structure() {
        return STRUCTURE;
    }

    @Override
    protected BlockEntityType<? extends CubeMultiblockBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.ELECTROLYZING_ARRAY.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectrolyzingArrayBlockEntity(pos, state);
    }

    // While it splits with a vent open: a faint white wisp from that holder's cap, as the HRSG's shimmer.
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != Part.CENTER || !state.getValue(LIT) || !(level.getBlockEntity(pos) instanceof ElectrolyzingArrayBlockEntity array)) {
            return;
        }
        ModelFrame frame = ModelFrame.toward(state.getValue(FACING), 3, 3, 3);
        BlockPos min = pos.offset(-1, -1, -1);
        for (boolean primary : new boolean[] { true, false }) {
            if (!(primary ? array.isVentingPrimary() : array.isVentingSecondary()) || random.nextInt(3) != 0) {
                continue;
            }
            float[] at = ElectrolyzingArrayMesh.ventPoint(primary);
            float[] p = frame.worldPoint(at[0] + (random.nextFloat() - 0.5F) * 1.5F, at[1], at[2] + (random.nextFloat() - 0.5F) * 1.5F);
            level.addParticle(ParticleTypes.CLOUD, min.getX() + p[0] / 16.0, min.getY() + p[1] / 16.0, min.getZ() + p[2] / 16.0, 0.0, 0.03, 0.0);
        }
    }
}
