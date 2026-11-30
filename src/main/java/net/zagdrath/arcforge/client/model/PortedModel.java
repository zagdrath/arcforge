/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.client.model;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.zagdrath.arcforge.block.multiblock.CarbonizerBlock;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPart;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortFaces;

// An ordinary block model (the fields of a plain blockstate variant: model, x, y, uvlock) with the port
// plate on its outer faces when the block is one of its structure's ports (see MultiblockPorts): the faces
// not against another multiblock block or the hollow inside a structure. Used by the Carbonizer and the
// Arcforge Furnace bricks: {"type": "arcforge:ported", "model": ..., "y": 90}.
//
// "grain_variants": n (optional, default 1) gives the block n versions of its model, model, model_v1 ... model_v<n-1>
// (the same shape with other windows of the large-model steel grain, see tools/carbonizer_texture_gen.py), one picked
// per block by its position, so a big face's grain doesn't repeat block by block. The same block always gets the same
// one.
public final class PortedModel {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("arcforge", "ported");

    private PortedModel() {}

    public record Unbaked(Variant variant, int grainVariants) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Variant.MAP_CODEC.forGetter(Unbaked::variant),
                Codec.intRange(1, 16).optionalFieldOf("grain_variants", 1).forGetter(Unbaked::grainVariants))
                .apply(i, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }

        // The model's versions: itself, then model_v1, model_v2 ...
        private List<Variant> variants() {
            List<Variant> all = new ArrayList<>();
            all.add(variant);
            Identifier model = variant.modelLocation();
            for (int k = 1; k < grainVariants; k++) {
                all.add(variant.withModel(model.withSuffix("_v" + k)));
            }
            return all;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            for (Variant version : variants()) {
                version.resolveDependencies(resolver);
            }
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            List<BlockStateModelPart> bases = new ArrayList<>();
            for (Variant version : variants()) {
                bases.add(version.bake(baker));
            }
            return new Baked(List.copyOf(bases), new PortOverlays(baker, variant.modelLocation()));
        }
    }

    private static final class Baked implements DynamicBlockStateModel {
        private final List<BlockStateModelPart> bases;
        private final BlockStateModelPart base;
        private final PortOverlays ports;

        Baked(List<BlockStateModelPart> bases, PortOverlays ports) {
            this.bases = bases;
            this.base = bases.getFirst();
            this.ports = ports;
        }

        // The version for this block: a hash of its position, so it's the same every frame and every load.
        private BlockStateModelPart base(BlockPos pos) {
            if (bases.size() == 1) {
                return base;
            }
            long h = pos.asLong() * 0x9E3779B97F4A7C15L;
            return bases.get((int) Math.floorMod(h ^ (h >>> 29), (long) bases.size()));
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
            parts.add(base(pos));
            PortFaces faces = MultiblockPorts.faces(level, pos);
            if (faces.isEmpty() || !isFormed(state)) {
                return;
            }
            QuadCollection.Builder quads = new QuadCollection.Builder();
            for (Direction face : Direction.values()) {
                BakedQuad port = ports.get(faces.get(face), face);
                if (port != null && isOuter(level, pos.relative(face))) {
                    quads.addCulledFace(face, port);
                }
            }
            parts.add(new SimpleModelWrapper(quads.build(), true, base.particleMaterial()));
        }

        // Blocks with no formed state of their own (the furnace bricks) always show their port.
        private static boolean isFormed(BlockState state) {
            return !(state.getBlock() instanceof CarbonizerBlock) || CarbonizerBlock.isFormed(state);
        }

        // Outside the structure: not another multiblock block, nor air walled in by them on both
        // horizontal axes (the furnace's stack).
        static boolean isOuter(BlockAndTintGetter level, BlockPos across) {
            BlockState state = level.getBlockState(across);
            if (state.getBlock() instanceof MultiblockPart) {
                return false;
            }
            if (!state.isAir()) {
                return true;
            }
            return !(isPart(level, across.north()) && isPart(level, across.south()) && isPart(level, across.east()) && isPart(level, across.west()));
        }

        private static boolean isPart(BlockAndTintGetter level, BlockPos pos) {
            return level.getBlockState(pos).getBlock() instanceof MultiblockPart;
        }

        @Override
        public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
            return null;
        }

        @Override
        public Material.Baked particleMaterial() {
            return base.particleMaterial();
        }

        @Override
        @BakedQuad.MaterialFlags
        public int materialFlags() {
            int flags = ports.materialFlags();
            for (BlockStateModelPart version : bases) {
                flags |= version.materialFlags();
            }
            return flags;
        }
    }
}
