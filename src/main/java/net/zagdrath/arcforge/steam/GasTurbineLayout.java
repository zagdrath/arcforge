/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.zagdrath.arcforge.multiblock.ShellStructure;

// How a formed Gas Turbine Array is laid out as one heavy-duty, cold-end-drive gas turbine-generator set on its skid,
// drawn by GasTurbineArrayRenderer from GasTurbineMesh, named by Jade and given its block shapes by NuclearTurbineShapes,
// in the Helium Gas Turbine's manner (HeliumTurbineLayout) but sized to the array: 3 to 7 blocks across and tall, 7 to 21
// long. Everything is in pixels in the set's own canonical frame: u along the shaft from the intake end (0, where the air
// comes in) to the exhaust end (length x 16, where the Hot Exhaust Gas leaves for a Heat Recovery Steam Generator), x
// across with the front (the walkway) at high x, y up from the bottom of the structure. GasTurbineMesh turns the model end
// for end (ModelMesh's flip) when the intake is the structure's positive end, and mirrors x when the front is at low x.
//
// Intake end to exhaust end, cold-end drive as in a combined-cycle plant:
// - the exciter and the generator (a stator with domed end shields, a cooler on top where there's room, the terminal box
//   on its front);
// - the load coupling between two bearing pedestals;
// - the inlet plenum (a box round the shaft, the air turning down into the compressor's bellmouth), and on it the inlet
//   filter house, reaching back over the coupling and the generator's far end on two legs, its weather hoods facing the
//   intake end;
// - the compressor, narrowing stage by stage;
// - the combustion section: the compressor discharge casing ringed with combustor cans, their fuel pigtails off a
//   manifold ring, the fuel module on the front;
// - the turbine, flaring toward its exhaust, heat-blued;
// - the exhaust diffuser, widening into the exhaust collector, which fills the exhaust end face.
// The skid's baseplate runs under it all, the walkway along its front with a handrail.
// Fitted port spots: the exhaust in the middle of the exhaust end, the fuel module on the front of the combustion
// section's bottom row, the terminal box on the front of the generator's.
public final class GasTurbineLayout {
    public static final float PX = 16.0F;
    // The baseplate's top, and the walkway along the front (canonical x from the front edge in): wide enough to walk
    // between the machine and the handrail.
    public static final float BASE = 4.0F, WALKWAY = 14.0F;
    // The bearing pedestals' length, and the load coupling's gap between the generator and the plenum.
    public static final float PEDESTAL = 2.5F, LOAD_GAP = 9.0F;

    public enum Part {
        FILTER_HOUSE, EXCITER, GENERATOR, BEARING, INLET_PLENUM, COMPRESSOR, COMBUSTOR, TURBINE, EXHAUST, WALKWAY;

        public String translationKey() {
            return "arcforge.gas_turbine_array.part." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Spot {
        NONE, EXHAUST, FUEL, GENERATOR;

        public String translationKey() {
            return "jade.arcforge.gas_turbine.spot." + name().toLowerCase(Locale.ROOT);
        }
    }

    // A stretch along the shaft.
    public record Span(float u0, float u1) {
        public float length() {
            return u1 - u0;
        }

        public float middle() {
            return (u0 + u1) / 2.0F;
        }

        public boolean contains(float u) {
            return u >= u0 && u < u1;
        }
    }

    private final int width, height, length;
    private final boolean intakeLow, frontHigh;
    private final float widthPx, heightPx, lengthPx;
    // The shaft (canonical x, y), the reference radius the casings are sized from, the largest any may be, and the inlet
    // duct's underside.
    private final float shaftX, shaftY, radius, maxRadius, ductBottom;
    private final Span filterHouse, exciter, generator, loadGap, plenum, compressor, combustor, turbine, diffuser, collector;

    private GasTurbineLayout(int width, int height, int length, boolean intakeLow, boolean frontHigh) {
        this.width = width;
        this.height = height;
        this.length = length;
        this.intakeLow = intakeLow;
        this.frontHigh = frontHigh;
        this.widthPx = width * PX;
        this.heightPx = height * PX;
        this.lengthPx = length * PX;
        float ductDepth = Math.max(8.0F, Math.min(22.0F, heightPx * 0.22F));
        this.ductBottom = heightPx - 1.0F - ductDepth;
        this.shaftX = (widthPx - WALKWAY) / 2.0F;
        // A pixel's clearance under the filter house, so the stator's top never touches (or z-fights) its underside.
        this.radius = Math.max(8.0F, Math.min(shaftX - 3.0F, (ductBottom - BASE - 4.0F) / 2.0F));
        this.shaftY = BASE + 3.0F + radius;
        this.maxRadius = Math.min(shaftX - 1.5F, heightPx - 1.5F - shaftY);
        // What's left after the fixed gaps, shared out by weight.
        float fixed = 1.0F + 3.0F + LOAD_GAP;
        float share = lengthPx - fixed;
        float u = 1.0F;
        exciter = new Span(u, u += share * 0.06F);
        u += 3.0F;
        generator = new Span(u, u += share * 0.27F);
        loadGap = new Span(u, u += LOAD_GAP);
        plenum = new Span(u, u += share * 0.09F);
        compressor = new Span(u, u += share * 0.20F);
        combustor = new Span(u, u += share * 0.12F);
        turbine = new Span(u, u += share * 0.10F);
        diffuser = new Span(u, u += share * 0.10F);
        collector = new Span(u, lengthPx);
        // The filter house sits on the plenum and reaches back over the load coupling and the generator's far end.
        float overhang = Math.min(generator.length() * 0.5F, Math.max(12.0F, plenum.length() * 1.2F)) + LOAD_GAP;
        filterHouse = new Span(plenum.u0() - overhang, plenum.u1() + 1.0F);
    }

    public static GasTurbineLayout of(int width, int height, int length, boolean intakeLow, boolean frontHigh) {
        return new GasTurbineLayout(width, height, length, intakeLow, frontHigh);
    }

    // The layout of a formed shell whose intake is at intakeEnd and whose front (the walkway) faces front.
    public static GasTurbineLayout of(ShellStructure.Shell shell, Direction.AxisDirection intakeEnd, Direction front) {
        int width = shell.axis() == Direction.Axis.X ? shell.size(Direction.Axis.Z) : shell.size(Direction.Axis.X);
        boolean intakeLow = intakeEnd == Direction.AxisDirection.NEGATIVE;
        // A front along the axis or up (never chosen for a long side) counts as the structure's high x, as the HRSG's.
        boolean frontAtStructureHigh = front.getAxis() == shell.axis() || front.getAxis().isVertical() || TurbineLayout.frontIsHigh(shell.axis(), front);
        // Turned end for end (intake positive), the structure's high x is the model's low x.
        return new GasTurbineLayout(width, shell.size(Direction.Axis.Y), shell.length(), intakeLow, intakeLow == frontAtStructureHigh);
    }

    // --- The frame ---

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

    // Whether the intake is the structure's negative end (the model isn't turned).
    public boolean intakeLow() {
        return intakeLow;
    }

    public boolean frontHigh() {
        return frontHigh;
    }

    // A canonical x (the front high) in the model's frame before any turn (its own inverse).
    public float x(float canonical) {
        return frontHigh ? canonical : widthPx - canonical;
    }

    public float shaftX() {
        return shaftX;
    }

    public float shaftY() {
        return shaftY;
    }

    public float shaftRadius() {
        return Math.max(2.0F, radius * 0.16F);
    }

    // The reference radius (the generator's stator), and the largest any casing may be.
    public float radius() {
        return radius;
    }

    public float maxRadius() {
        return maxRadius;
    }

    // The filter house's underside (it runs from there to a pixel under the top).
    public float ductBottom() {
        return ductBottom;
    }

    // The machine's front edge (canonical x): the walkway's inner edge.
    public float walkwayX() {
        return widthPx - WALKWAY;
    }

    public Span filterHouse() {
        return filterHouse;
    }

    public Span exciter() {
        return exciter;
    }

    public Span generator() {
        return generator;
    }

    public Span loadGap() {
        return loadGap;
    }

    public Span plenum() {
        return plenum;
    }

    public Span compressor() {
        return compressor;
    }

    public Span combustor() {
        return combustor;
    }

    public Span turbine() {
        return turbine;
    }

    public Span diffuser() {
        return diffuser;
    }

    public Span collector() {
        return collector;
    }

    // The casings' radii.
    public float compressorIn() {
        return Math.min(maxRadius, radius * 0.86F);
    }

    public float compressorOut() {
        return Math.min(maxRadius, radius * 0.62F);
    }

    public float combustorRadius() {
        return Math.min(maxRadius - 1.0F, radius * 0.72F);
    }

    // The combustor cans: how many, the circle they stand on, and each can's radius.
    public int canCount() {
        return radius < 16.0F ? 8 : radius < 30.0F ? 10 : 14;
    }

    public float canRadius() {
        return Math.max(2.0F, radius * 0.15F);
    }

    public float canCircle() {
        return Math.min(maxRadius - canRadius() - 0.5F, combustorRadius() + canRadius() * 0.55F);
    }

    public float turbineIn() {
        return Math.min(maxRadius, radius * 0.82F);
    }

    public float turbineOut() {
        return Math.min(maxRadius, radius * 1.02F);
    }

    // The middle of the block holding u.
    public static float blockMiddle(float u) {
        return ((int) Math.floor(u / PX) + 0.5F) * PX;
    }

    // Where the fuel module and the terminal box stand on the front, along u (on a block's middle, so their ports sit in
    // front of them).
    public float fuelU() {
        return Math.max(combustor.u0() + 3.0F, Math.min(combustor.u1() - 3.0F, blockMiddle(combustor.middle())));
    }

    public float terminalU() {
        return Math.max(generator.u0() + 4.0F, Math.min(generator.u1() - 4.0F, blockMiddle(generator.middle())));
    }

    // --- Blocks (the structure's frame: u from its minimum end, x as TurbineLayout.blockX) ---

    // A canonical block u (from the intake) as the structure's, and back.
    public int blockU(int canonical) {
        return intakeLow ? canonical : length - 1 - canonical;
    }

    // A canonical block x (front high) as the structure's.
    public int blockX(int canonical) {
        int model = frontHigh ? canonical : width - 1 - canonical;
        return intakeLow ? model : width - 1 - model;
    }

    private BlockPos at(ShellStructure.Shell shell, int canonicalU, int y, int canonicalX) {
        return TurbineLayout.blockAt(shell, blockU(Math.max(0, Math.min(length - 1, canonicalU))), y, blockX(Math.max(0, Math.min(width - 1, canonicalX))));
    }

    // The front's direction out of the structure.
    public Direction frontFace(ShellStructure.Shell shell) {
        boolean structureHigh = frontHigh == intakeLow;
        return shell.axis() == Direction.Axis.X ? (structureHigh ? Direction.NORTH : Direction.SOUTH) : (structureHigh ? Direction.EAST : Direction.WEST);
    }

    // The exhaust spot: the exhaust end's middle (ShellStructure.endCenter, where a new array's Exhaust port goes).
    public BlockPos exhaustSpot(ShellStructure.Shell shell) {
        return shell.endCenter(intakeLow ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }

    // The front's bottom row in front of the fuel module, and of the terminal box.
    public BlockPos fuelSpot(ShellStructure.Shell shell) {
        return at(shell, (int) Math.floor(fuelU() / PX), 0, width - 1);
    }

    public BlockPos generatorSpot(ShellStructure.Shell shell) {
        return at(shell, (int) Math.floor(terminalU() / PX), 0, width - 1);
    }

    public Spot spotAt(ShellStructure.Shell shell, BlockPos pos) {
        if (pos.equals(exhaustSpot(shell))) {
            return Spot.EXHAUST;
        }
        if (pos.equals(fuelSpot(shell))) {
            return Spot.FUEL;
        }
        return pos.equals(generatorSpot(shell)) ? Spot.GENERATOR : Spot.NONE;
    }

    // The part a block of the shell shows (for Jade): what's under its middle along the shaft, or the walkway along the
    // front's bottom row.
    public Part partAt(ShellStructure.Shell shell, BlockPos pos) {
        int bu = TurbineLayout.blockU(shell, pos), bx = TurbineLayout.blockX(shell, pos), by = shell.offset(pos, Direction.Axis.Y);
        float u = ((intakeLow ? bu : length - 1 - bu) + 0.5F) * PX;
        int modelX = intakeLow ? bx : width - 1 - bx;
        float cx = (frontHigh ? modelX + 0.5F : width - modelX - 0.5F) * PX;
        if (u >= collector.u0()) {
            return Part.EXHAUST;
        }
        if (by == 0 && cx >= walkwayX()) {
            return Part.WALKWAY;
        }
        if (filterHouse.contains(u) && (by + 0.5F) * PX >= ductBottom) {
            return Part.FILTER_HOUSE;
        }
        if (u < generator.u0()) {
            return Part.EXCITER;
        }
        if (generator.contains(u)) {
            return Part.GENERATOR;
        }
        if (loadGap.contains(u)) {
            return Part.BEARING;
        }
        if (plenum.contains(u)) {
            return Part.INLET_PLENUM;
        }
        if (compressor.contains(u)) {
            return Part.COMPRESSOR;
        }
        if (combustor.contains(u)) {
            return Part.COMBUSTOR;
        }
        if (turbine.contains(u)) {
            return Part.TURBINE;
        }
        return Part.EXHAUST;
    }
}
