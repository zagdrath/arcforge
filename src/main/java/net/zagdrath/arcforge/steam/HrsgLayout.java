/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.zagdrath.arcforge.multiblock.ShellStructure;

// How a formed Heat Recovery Steam Generator is laid out as one horizontal heat recovery boiler, drawn by HrsgRenderer from
// HrsgMesh and named by Jade. Everything is in pixels in its own canonical frame: u along the gas path from the hot end
// (0, where the gas turbine's exhaust comes in) to the cold end (length x 16), x across with the front (the walkway and
// ladder) at high x, y up from the bottom of the structure. HrsgMesh puts the hot end at the structure's positive end by
// turning the model end for end (ModelMesh's flip) and mirrors x when the front is at low x.
//
// Hot end to cold end, after a packaged horizontal HRSG:
// - the inlet duct: a straight neck from the gas turbine's exhaust with an expansion joint, flaring out to the boiler's
//   full section over the first INLET px, on steel supports, the feedwater pump skid under it;
// - the boiler casing on its skids, clad in corrugated aluminium: the high-pressure section (superheater, evaporator and
//   economizer banks) under the High-Pressure Drum, then the low-pressure section under the Low-Pressure Drum;
// - the outlet section over the last stackBay() px (two blocks, three on a section 6 or 7 wide): a plated box behind an expansion joint, a tapering transition hood
//   and the stack with its sampling platform.
// The two steam drums lie along the roof on saddles, end to end, each with its steam line, safety valves and downcomers
// down the back to the bottom header; a walkway with safety-yellow rails runs along the front of the roof the whole
// length, reached by a caged ladder up the front.
// Fitted port spots: the exhaust inlet in the middle of the hot end, feedwater at the bottom of the front under the LP
// drum, each drum's steam line on the top row of the back under its drum, and the flue gas on the top row of the cold
// end.
public final class HrsgLayout {
    public static final int MIN_SIDE = 3, MAX_SIDE = 7, MIN_LENGTH = 7, MAX_LENGTH = 21;
    public static final float PX = 16.0F;
    // The inlet duct's run, and the cold-end bay the stack stands over.
    public static final float INLET = 24.0F;
    // The roof walkway's width (canonical x from the front edge in), and how high the casing stands on its skids.
    public static final float WALKWAY = 10.0F, SKID = 4.0F;

    public enum Part {
        INLET_DUCT, HIGH_PRESSURE, LOW_PRESSURE, STACK;

        public String translationKey() {
            return "arcforge.heat_recovery_steam_generator.part." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Spot {
        NONE, EXHAUST_INLET, FEEDWATER, HIGH_PRESSURE_STEAM, LOW_PRESSURE_STEAM, STACK;

        public String translationKey() {
            return "jade.arcforge.hrsg.spot." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final int width, height, length;
    private final boolean hotLow, frontHigh;
    private final float widthPx, heightPx, lengthPx;

    private HrsgLayout(int width, int height, int length, boolean hotLow, boolean frontHigh) {
        this.width = width;
        this.height = height;
        this.length = length;
        this.hotLow = hotLow;
        this.frontHigh = frontHigh;
        this.widthPx = width * PX;
        this.heightPx = height * PX;
        this.lengthPx = length * PX;
    }

    // The layout of a shell whose hot end is at hotEnd and whose front faces front (a side across the axis).
    public static HrsgLayout of(ShellStructure.Shell shell, Direction.AxisDirection hotEnd, Direction front) {
        int width = shell.axis() == Direction.Axis.X ? shell.size(Direction.Axis.Z) : shell.size(Direction.Axis.X);
        boolean hotLow = hotEnd == Direction.AxisDirection.NEGATIVE;
        // The structure frame's x: for an X shell, x runs toward -Z (TurbineLayout.blockX), for a Z shell toward +X.
        Direction highX = shell.axis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
        // Turned end for end (hot end positive), the structure's high x is the model's low x.
        boolean frontAtStructureHigh = front == highX || front.getAxis() == shell.axis() || front.getAxis().isVertical();
        boolean frontHigh = hotLow == frontAtStructureHigh;
        return new HrsgLayout(width, shell.size(Direction.Axis.Y), shell.length(), hotLow, frontHigh);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int length() {
        return length;
    }

    public float widthPx() {
        return widthPx;
    }

    public float heightPx() {
        return heightPx;
    }

    public float lengthPx() {
        return lengthPx;
    }

    // Whether the hot end is at the structure's negative end (the model isn't turned).
    public boolean hotLow() {
        return hotLow;
    }

    public boolean frontHigh() {
        return frontHigh;
    }

    // A canonical x (front high) in the model's frame before any turn.
    public float x(float canonical) {
        return frontHigh ? canonical : widthPx - canonical;
    }

    // Where the high-pressure section gives way to the low-pressure section (canonical u): about 60% of the boiler.
    public float sectionSplit() {
        return INLET + (lengthPx - INLET - stackBay()) * 0.6F;
    }

    // The outlet section's run at the cold end (px): two blocks, or three on a section 6 or 7 wide, so its stack can be
    // wider.
    public float stackBay() {
        return Math.max(width, height) >= 6 ? 3.0F * PX : 2.0F * PX;
    }

    // The casing's roof (the drums' saddles and the walkway stand on it).
    public float roof() {
        return heightPx - 2.0F;
    }

    // Each drum's run along u (its shell, not its heads) and centre: the high-pressure drum over the high-pressure
    // section, the low-pressure one over the rest, end to end with a gap for their heads.
    public float highDrumU0() {
        return INLET + 6.0F;
    }

    public float highDrumU1() {
        return sectionSplit() - 4.0F;
    }

    public float lowDrumU0() {
        return sectionSplit() + 4.0F;
    }

    public float lowDrumU1() {
        return lengthPx - stackBay() - 5.0F;
    }

    public float highDrumU() {
        return (highDrumU0() + highDrumU1()) / 2.0F;
    }

    public float lowDrumU() {
        return (lowDrumU0() + lowDrumU1()) / 2.0F;
    }

    public float highDrumRadius() {
        return Math.min(12.0F, 4.0F + 1.2F * height);
    }

    public float lowDrumRadius() {
        return highDrumRadius() - 2.0F;
    }

    // The drums' axis across (canonical x: behind the walkway) and height (on saddles 2 px over the roof).
    public float drumX() {
        return (widthPx - WALKWAY - 1.0F) / 2.0F;
    }

    public float drumY(float radius) {
        return roof() + 2.0F + radius;
    }

    // The outlet section's hood, across (canonical x): behind the walkway, which runs on past it.
    public float hoodX0() {
        return 2.5F;
    }

    public float hoodX1() {
        return widthPx - WALKWAY - 1.5F;
    }

    // The stack: its axis (canonical x, u), radius and top.
    public float stackX() {
        return (hoodX0() + hoodX1()) / 2.0F;
    }

    public float stackU() {
        return lengthPx - stackBay() / 2.0F;
    }

    public float stackRadius() {
        return Math.min(stackBay() / 2.0F - 5.0F, (hoodX1() - hoodX0()) * 0.27F);
    }

    // The transition hood's top (where the stack stands on it), and the stack's top.
    public float hoodTop() {
        return roof() + 1.0F + Math.min(14.0F, 6.0F + height * 1.5F);
    }

    public float stackTop() {
        return heightPx + 56.0F + Math.max(width, height) * 16.0F;
    }

    // The caged ladder up the front: its middle (canonical u, the middle of the casing's third block from the hot end, so
    // it spans that block), and the block in front of the casing a player climbs it from, in the world.
    public static final float LADDER_U = INLET + PX;
    // Half the caged ladder's width between its stiles' middles: rungs 8 px across, a little narrower than a player.
    public static final float LADDER_HALF = 4.5F;
    // Half the stack ladder's width: a little wider, rungs 6 px across.
    public static final float STACK_LADDER_HALF = 3.5F;
    // How deep the stack's open mouth is (px): the dark inset the plume rises from.
    public static final float STACK_INSET = 4.0F;

    public float ladderTop() {
        return roof() + 13.0F;
    }

    // --- The way up the stack (canonical px): the walkway ends at a step up to the landing over the hood, the stack's
    // ladder rises from the landing to the round sampling platform. ---

    // The landing: from just clear of the hood's collar out to the walkway's outer edge, 10 px along, its deck's top at
    // landingY (a pixel over the hood's top, so it never cuts into the hood or its collar).
    public float landingX0() {
        return stackX() + stackRadius() + 3.0F;
    }

    public float landingX1() {
        return widthPx - 0.5F;
    }

    public float landingU0() {
        return stackU() - 5.0F;
    }

    public float landingU1() {
        return stackU() + 5.0F;
    }

    public float landingY() {
        return hoodTop() + 1.0F;
    }

    // The step up from the walkway to the landing, across the walkway's width: half the climb, so it's walked up.
    public float stepU0() {
        return landingU0() - 6.0F;
    }

    public float stepY() {
        return roof() + Math.round((landingY() - roof()) / 2.0F);
    }

    // Where the walkway ends (at the step).
    public float walkwayEnd() {
        return stepU0();
    }

    // The sampling platform's deck (its top) and radius, round the stack.
    public float platformY() {
        float base = hoodTop(), tip = stackTop();
        return base + (tip - base) * 0.66F + 4.0F;
    }

    public float platformRadius() {
        return stackRadius() + 6.0F;
    }

    // The stack's ladder, from the hood's top to a rail's height over the platform, against the stack's front.
    public float stackLadderX() {
        return stackX() + stackRadius() + 1.0F;
    }

    // --- In the world ---

    // A point in the model's canonical frame (px) in the world (blocks).
    public net.minecraft.world.phys.Vec3 world(ShellStructure.Shell shell, float canonicalX, float y, float canonicalU) {
        float x = x(canonicalX), u = canonicalU;
        if (!hotLow) {
            x = widthPx - x;
            u = lengthPx - u;
        }
        BlockPos min = shell.min();
        return shell.axis() == Direction.Axis.X ? new net.minecraft.world.phys.Vec3(min.getX() + u / PX, min.getY() + y / PX, min.getZ() + (widthPx - x) / PX)
                : new net.minecraft.world.phys.Vec3(min.getX() + x / PX, min.getY() + y / PX, min.getZ() + u / PX);
    }

    // A canonical box (px) in the world.
    public net.minecraft.world.phys.AABB worldBox(ShellStructure.Shell shell, float x0, float y0, float u0, float x1, float y1, float u1) {
        return new net.minecraft.world.phys.AABB(world(shell, x0, y0, u0), world(shell, x1, y1, u1));
    }

    // Where a player climbs each ladder: the caged one from the block in front of the casing, the stack's from the
    // landing in front of it.
    public java.util.List<net.minecraft.world.phys.AABB> climbBoxes(ShellStructure.Shell shell) {
        float lx = stackLadderX();
        return java.util.List.of(
                worldBox(shell, widthPx, 0.0F, LADDER_U - PX / 2.0F, widthPx + PX, ladderTop() + 8.0F, LADDER_U + PX / 2.0F),
                worldBox(shell, lx - 1.0F, hoodTop(), stackU() - 4.0F, lx + 8.0F, platformY() + 20.0F, stackU() + 4.0F));
    }

    // Floors a player stands on above the roof: the step, the landing, and the platform's square inside its round deck
    // (the round edge is kept by keepOnPlatform).
    public java.util.List<net.minecraft.world.phys.AABB> floors(ShellStructure.Shell shell) {
        float inner = widthPx - 1.0F - WALKWAY, cx = stackX(), su = stackU(), deck = platformRadius() - 1.0F;
        return java.util.List.of(
                worldBox(shell, inner, roof(), stepU0(), landingX1(), stepY(), landingU0()),
                worldBox(shell, landingX0(), landingY() - 1.0F, landingU0(), landingX1(), landingY(), landingU1()),
                worldBox(shell, cx - deck, platformY() - 1.0F, su - deck, cx + deck, platformY(), su + deck));
    }

    // The solid parts over the roof a player is kept out of: the hood (its full footprint up to its top) and the stack.
    // As {x, z, radius, y0, y1} cylinders (the stack) and boxes.
    public net.minecraft.world.phys.AABB hoodBox(ShellStructure.Shell shell) {
        return worldBox(shell, hoodX0(), roof() + 1.0F, lengthPx - stackBay() + 2.5F, hoodX1(), hoodTop(), lengthPx - 2.5F);
    }

    public net.minecraft.world.phys.Vec3 stackAxis(ShellStructure.Shell shell) {
        return world(shell, stackX(), hoodTop(), stackU());
    }

    // The middle of the stack's top in the world (where its shimmer rises).
    public net.minecraft.world.phys.Vec3 stackTopInWorld(ShellStructure.Shell shell) {
        float x = x(stackX()), u = stackU();
        if (!hotLow) {
            x = widthPx - x;
            u = lengthPx - u;
        }
        BlockPos min = shell.min();
        double y = min.getY() + stackTop() / PX;
        return shell.axis() == Direction.Axis.X ? new net.minecraft.world.phys.Vec3(min.getX() + u / PX, y, min.getZ() + (widthPx - x) / PX)
                : new net.minecraft.world.phys.Vec3(min.getX() + x / PX, y, min.getZ() + u / PX);
    }

    public Part partAt(int canonicalBlockU) {
        float u = (canonicalBlockU + 0.5F) * PX;
        if (u < INLET) {
            return Part.INLET_DUCT;
        }
        if (u >= lengthPx - stackBay()) {
            return Part.STACK;
        }
        return u < sectionSplit() ? Part.HIGH_PRESSURE : Part.LOW_PRESSURE;
    }

    // --- Blocks (in the structure's frame: u from the minimum end, x as TurbineLayout.blockX) ---

    // A canonical block u (from the hot end) as the structure's.
    public int blockU(int canonical) {
        return hotLow ? canonical : length - 1 - canonical;
    }

    // A canonical block x (front high) as the structure's.
    public int blockX(int canonical) {
        int model = frontHigh ? canonical : width - 1 - canonical;
        return hotLow ? model : width - 1 - model;
    }

    private BlockPos at(ShellStructure.Shell shell, int canonicalU, int y, int canonicalX) {
        return TurbineLayout.blockAt(shell, blockU(Math.max(0, Math.min(length - 1, canonicalU))), y, blockX(Math.max(0, Math.min(width - 1, canonicalX))));
    }

    // The direction the hot end faces out of the structure.
    public Direction hotFace(ShellStructure.Shell shell) {
        return Direction.fromAxisAndDirection(shell.axis(), hotLow ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
    }

    // The front's direction out of the structure.
    public Direction frontFace(ShellStructure.Shell shell) {
        boolean structureHigh = frontHigh == hotLow;
        return shell.axis() == Direction.Axis.X ? (structureHigh ? Direction.NORTH : Direction.SOUTH) : (structureHigh ? Direction.EAST : Direction.WEST);
    }

    public BlockPos exhaustSpot(ShellStructure.Shell shell) {
        return at(shell, 0, height / 2, width / 2);
    }

    public BlockPos feedwaterSpot(ShellStructure.Shell shell) {
        return at(shell, (int) Math.floor(lowDrumU() / PX), 0, width - 1);
    }

    // The back's direction out of the structure (where the steam lines come down).
    public Direction backFace(ShellStructure.Shell shell) {
        return frontFace(shell).getOpposite();
    }

    // The cold end's direction out of the structure (the flue gas port).
    public Direction coldFace(ShellStructure.Shell shell) {
        return hotFace(shell).getOpposite();
    }

    public BlockPos highSteamSpot(ShellStructure.Shell shell) {
        return at(shell, (int) Math.floor(highDrumU() / PX), height - 1, 0);
    }

    public BlockPos lowSteamSpot(ShellStructure.Shell shell) {
        return at(shell, (int) Math.floor(lowDrumU() / PX), height - 1, 0);
    }

    public BlockPos stackSpot(ShellStructure.Shell shell) {
        return at(shell, length - 1, height - 1, (int) Math.floor(stackX() / PX));
    }

    public Spot spotAt(ShellStructure.Shell shell, BlockPos pos) {
        if (pos.equals(exhaustSpot(shell))) {
            return Spot.EXHAUST_INLET;
        }
        if (pos.equals(feedwaterSpot(shell))) {
            return Spot.FEEDWATER;
        }
        if (pos.equals(highSteamSpot(shell))) {
            return Spot.HIGH_PRESSURE_STEAM;
        }
        if (pos.equals(lowSteamSpot(shell))) {
            return Spot.LOW_PRESSURE_STEAM;
        }
        return pos.equals(stackSpot(shell)) ? Spot.STACK : Spot.NONE;
    }

    // The block's slice from the hot end.
    public int canonicalBlockU(ShellStructure.Shell shell, BlockPos pos) {
        int u = TurbineLayout.blockU(shell, pos);
        return hotLow ? u : length - 1 - u;
    }
}
