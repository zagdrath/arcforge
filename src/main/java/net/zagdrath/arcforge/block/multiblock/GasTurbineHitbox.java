/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.block.multiblock;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.zagdrath.arcforge.blockentity.multiblock.GasTurbineArrayBlockEntity;
import net.zagdrath.arcforge.blockentity.multiblock.ShellMultiblockBlockEntity;
import net.zagdrath.arcforge.machine.config.SideMode;
import net.zagdrath.arcforge.multiblock.MultiblockPorts;
import net.zagdrath.arcforge.multiblock.PortFaces;
import net.zagdrath.arcforge.multiblock.ShellStructure;
import net.zagdrath.arcforge.steam.GasTurbineLayout;
import net.zagdrath.arcforge.steam.NuclearTurbineShapes;
import net.zagdrath.arcforge.steam.TurbineLayout;

// The collision shapes of a formed Gas Turbine Array's casings and windows, as HeliumTurbineHitbox's for the Helium Gas
// Turbine: the pieces of its model in each (see NuclearTurbineShapes), turned into the world's frame, so players walk its
// skid's walkway beside the generator, the plenum and the combustor cans; a casing holding ports gets each port's plate
// and collar too. Kept for each shape of array (its size, intake end, front and axis). Only asked of a real level:
// anything else gets the full cube, as it can't be trusted to reach the array's master.
public final class GasTurbineHitbox {
    private static final int CACHE_LIMIT = 16;

    private record Key(int width, int height, int length, boolean intakeLow, boolean frontHigh, boolean alongX) {}

    private static final class Built {
        final NuclearTurbineShapes frame;
        final int width, height;
        final @Nullable VoxelShape[] shapes;
        final Map<Long, VoxelShape> ported = new ConcurrentHashMap<>();
        final @Nullable VoxelShape[] deep;

        Built(NuclearTurbineShapes frame, int width, int height, int length) {
            this.frame = frame;
            this.width = width;
            this.height = height;
            this.shapes = new VoxelShape[length * width * height];
            this.deep = new VoxelShape[length * width * height];
        }

        int index(int u, int y, int x) {
            return (u * height + y) * width + x;
        }
    }

    private static final Map<Key, Built> CACHE = new ConcurrentHashMap<>();

    private GasTurbineHitbox() {}

    // The shape of the formed casing at pos, or null when it can't tell: then the block keeps a full cube.
    static @Nullable VoxelShape casing(BlockGetter getter, BlockPos pos, BlockState state) {
        if (!(getter instanceof Level level) || !(level.getBlockEntity(pos) instanceof GasTurbineArrayBlockEntity part)) {
            return null;
        }
        ShellStructure.Shell shell = part.getShell();
        if (shell == null || !shell.contains(pos) || shell.isCore(pos)
                || !(level.getBlockEntity(shell.min()) instanceof GasTurbineArrayBlockEntity master) || !shell.equals(master.getShell())) {
            return null;
        }
        VoxelShape shape = shape(shell, master, pos);
        int ports = state.getBlock() instanceof ShellCasingBlock casing && casing.holdsPorts(state) ? portMask(level, pos, shell) : 0;
        if (ports == 0) {
            return shape;
        }
        Built built = built(shell, master);
        int index = built.index(TurbineLayout.blockU(shell, pos), shell.offset(pos, Direction.Axis.Y), TurbineLayout.blockX(shell, pos));
        VoxelShape base = shape;
        return built.ported.computeIfAbsent((long) index << 6 | ports, k -> TurbineHitbox.withPorts(base, ports));
    }

    // The shape of a formed Pressure Glass pane at pos, if it's a window of a Gas Turbine Array, else null.
    static @Nullable VoxelShape glass(BlockGetter getter, BlockPos pos) {
        if (!(getter instanceof Level level)) {
            return null;
        }
        ShellMultiblockBlockEntity found = PressureGlassBlock.findMaster(level, pos);
        if (!(found instanceof GasTurbineArrayBlockEntity master)) {
            return null;
        }
        ShellStructure.Shell shell = master.getShell();
        return shell != null && shell.contains(pos) && !shell.isCore(pos) ? shape(shell, master, pos) : null;
    }

    private static VoxelShape shape(ShellStructure.Shell shell, GasTurbineArrayBlockEntity master, BlockPos pos) {
        Built built = built(shell, master);
        int u = TurbineLayout.blockU(shell, pos), y = shell.offset(pos, Direction.Axis.Y), x = TurbineLayout.blockX(shell, pos);
        int index = built.index(u, y, x);
        VoxelShape shape = built.shapes[index];
        if (shape == null) {
            int[][] boxes = built.frame.at(u, y, x);
            shape = boxes != null ? toWorld(boxes, shell.axis() == Direction.Axis.X) : Shapes.block();
            built.shapes[index] = shape;
        }
        return shape;
    }

    private static Built built(ShellStructure.Shell shell, GasTurbineArrayBlockEntity master) {
        GasTurbineLayout layout = GasTurbineLayout.of(shell, master.getIntakeEnd(), master.getFacing());
        Key key = new Key(layout.width(), layout.height(), layout.length(), layout.intakeLow(), layout.frontHigh(), shell.axis() == Direction.Axis.X);
        Built built = CACHE.get(key);
        if (built == null) {
            if (CACHE.size() >= CACHE_LIMIT) {
                CACHE.clear();
            }
            built = CACHE.computeIfAbsent(key, k -> new Built(NuclearTurbineShapes.of(layout), k.width(), k.height(), k.length()));
        }
        return built;
    }

    // Whether box (a player's) overlaps a part of a formed array's model deep in its core (the middles of the generator,
    // plenum and casings of a 5x5 or bigger), which no collision shape can reach; TurbineDeepCollision keeps the player
    // out of them instead.
    public static boolean overlapsDeep(Level level, AABB box) {
        VoxelShape player = Shapes.create(box);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (!level.getBlockState(pos).isAir()) {
                continue;
            }
            ShellStructure.Shell shell = null;
            GasTurbineArrayBlockEntity master = null;
            // The array's floor is under it, within its height.
            for (int down = 1; down < GasTurbineArrayCasingBlock.MAX_SIDE && shell == null; down++) {
                if (level.getBlockEntity(pos.below(down)) instanceof GasTurbineArrayBlockEntity part && part.getShell() != null
                        && part.getShell().contains(pos) && part.getShell().isCore(pos)
                        && level.getBlockEntity(part.getShell().min()) instanceof GasTurbineArrayBlockEntity m && part.getShell().equals(m.getShell())) {
                    shell = part.getShell();
                    master = m;
                }
            }
            if (shell == null) {
                continue;
            }
            Built built = built(shell, master);
            int u = TurbineLayout.blockU(shell, pos), y = shell.offset(pos, Direction.Axis.Y), x = TurbineLayout.blockX(shell, pos);
            int index = built.index(u, y, x);
            VoxelShape deep = built.deep[index];
            if (deep == null) {
                int[][] boxes = built.frame.deepAt(u, y, x);
                deep = boxes != null ? toWorld(boxes, shell.axis() == Direction.Axis.X) : Shapes.empty();
                built.deep[index] = deep;
            }
            if (!deep.isEmpty() && Shapes.joinIsNotEmpty(deep.move(pos.getX(), pos.getY(), pos.getZ()), player, BooleanOp.AND)) {
                return true;
            }
        }
        return false;
    }

    // The faces of the block at pos holding ports and facing out of the array, a bit per Direction.
    private static int portMask(Level level, BlockPos pos, ShellStructure.Shell shell) {
        PortFaces faces = MultiblockPorts.faces(level, pos);
        if (faces.isEmpty()) {
            return 0;
        }
        int mask = 0;
        for (Direction face : Direction.values()) {
            if (faces.get(face) != SideMode.NONE && !shell.contains(pos.relative(face))) {
                mask |= 1 << face.ordinal();
            }
        }
        return mask;
    }

    // Boxes in the array's frame (x across, y up, u along) to a shape in the block's, as TurbineHitbox does.
    private static VoxelShape toWorld(int[][] boxes, boolean alongX) {
        VoxelShape shape = Shapes.empty();
        for (int[] box : boxes) {
            VoxelShape piece = alongX
                    ? Block.box(box[2], box[1], 16 - box[3], box[5], box[4], 16 - box[0])
                    : Block.box(box[0], box[1], box[2], box[3], box[4], box[5]);
            shape = Shapes.or(shape, piece);
        }
        return shape.optimize();
    }
}
