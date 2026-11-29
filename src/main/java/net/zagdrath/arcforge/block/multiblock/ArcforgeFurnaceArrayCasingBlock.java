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
import net.zagdrath.arcforge.blockentity.multiblock.ArcforgeFurnaceArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.CubeMultiblockBlockEntity;
import net.zagdrath.arcforge.multiblock.CubeMultiblockStructure;
import net.zagdrath.arcforge.multiblock.ModelFrame;
import net.zagdrath.arcforge.registry.ModBlockEntityTypes;
import net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayLayout;

// A casing of the Arcforge Furnace Array; 27 in a solid 3x3x3 cube form the machine (see CubeCasingBlock). Formed, they
// draw nothing but their port plates (the centre's renderer draws the furnace, ArcforgeFurnaceArrayRenderer), but keep
// full collision.
public class ArcforgeFurnaceArrayCasingBlock extends CubeCasingBlock {
    public static final CubeMultiblockStructure<ArcforgeFurnaceArrayBlockEntity> STRUCTURE =
            new CubeMultiblockStructure<>(ArcforgeFurnaceArrayCasingBlock.class, ArcforgeFurnaceArrayBlockEntity.class);

    public ArcforgeFurnaceArrayCasingBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected CubeMultiblockStructure<?> structure() {
        return STRUCTURE;
    }

    @Override
    protected BlockEntityType<? extends CubeMultiblockBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.ARCFORGE_FURNACE_ARRAY.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcforgeFurnaceArrayBlockEntity(pos, state);
    }

    // While the arc burns: sparks out of the slag door's slot, and smoke out of the fume duct at the back's top edge.
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != Part.CENTER || !state.getValue(LIT)) {
            return;
        }
        ModelFrame frame = ModelFrame.toward(state.getValue(FACING), 3, 3, 3);
        BlockPos min = pos.offset(-1, -1, -1);
        if (random.nextInt(3) == 0) {
            float[] slot = frame.worldPoint(ArcforgeFurnaceArrayLayout.VESSEL_X + (random.nextFloat() - 0.5F) * 6.0F,
                    ArcforgeFurnaceArrayLayout.SLOT_Y0 + random.nextFloat() * 2.0F, 44.5F);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, min.getX() + slot[0] / 16.0, min.getY() + slot[1] / 16.0, min.getZ() + slot[2] / 16.0, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(2) == 0) {
            float ductX = (ArcforgeFurnaceArrayLayout.DUCT_X0 + ArcforgeFurnaceArrayLayout.DUCT_X1) / 2.0F;
            float ductY = (ArcforgeFurnaceArrayLayout.DUCT_Y0 + ArcforgeFurnaceArrayLayout.DUCT_Y1) / 2.0F;
            float[] duct = frame.worldPoint(ductX + (random.nextFloat() - 0.5F) * 5.0F, ductY + (random.nextFloat() - 0.5F) * 5.0F, -0.5F);
            float[] back = frame.worldPoint(ductX, ductY, -16.0F);
            double dx = (back[0] - duct[0]) / 16.0 * 0.03, dz = (back[2] - duct[2]) / 16.0 * 0.03;
            level.addParticle(random.nextInt(4) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, min.getX() + duct[0] / 16.0,
                    min.getY() + duct[1] / 16.0, min.getZ() + duct[2] / 16.0, dx, 0.04, dz);
        }
    }
}
