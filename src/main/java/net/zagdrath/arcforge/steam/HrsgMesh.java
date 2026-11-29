/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import java.util.List;

import org.jspecify.annotations.Nullable;

// A formed Heat Recovery Steam Generator as one packaged horizontal heat recovery boiler (see HrsgLayout), on the sheet
// block/heat_recovery_steam_generator/hrsg: a large model (docs/TEXTURE_STYLE.md, "Large model texturing" and "Heat
// Recovery Steam Generator model"), its sheet the Nuclear Steam Turbine's with the turbine enamel turned to a
// heat-resistant aluminium paint, plus the corrugated cladding, safety yellow and structural teal.
//
// - The casing stands on two teal I-beam skids, clad in corrugated aluminium (SIDING) between aluminium battens, with a
//   dark base channel, a cap flashing along its roof edge, corner trims and bolted access doors down the front.
// - The inlet duct (dark plated steel) runs straight from the gas turbine through an expansion joint, then flares to the
//   casing, on teal legs; the feedwater pump skid (pump, coupling guard in safety yellow, motor) sits under it.
// - The outlet section behind its own expansion joint is plated machine steel; over it a tapering transition hood
//   carries the stack: dark steel with an aluminium band, stiffening rings and a lip, its round sampling platform
//   (grating, safety-yellow rails and toe board, teal brackets) reached from a landing over the hood.
// - Two steam drums (the aluminium, ENAMEL) lie end to end along the roof on saddles, each with dished heads, an
//   insulated steam line over to the back with its stop valve, safety valves with red-capped vents and downcomers down
//   the back to the bottom header; the high-pressure drum also has a manway and a red water column.
// - A grating walkway with safety-yellow rails runs along the front of the roof, reached by a caged yellow ladder up the
//   front; a teal control cabinet stands at the outlet section; each Duct Burner shows as a register on the front with
//   its yellow gas line.
//
// Everything is still: built once (and again when the ports or burners change) and baked into the chunk mesh. Built in
// the layout's canonical frame (the hot end at u = 0, the front at high x) through x(...), turned end for end by
// ModelMesh when the hot end is the structure's positive end.
public final class HrsgMesh extends ModelMesh {
    public static final int SHEET_W = 128, SHEET_H = 384;
    private static final int PIPE = 8;
    private static final float BASE = HrsgLayout.SKID;

    private final HrsgLayout layout;
    private final float w, h, l, top, u0, u1;
    private final boolean alongX;
    private List<Burner> burners = List.of();
    private List<Port> ports = List.of();

    public HrsgMesh(HrsgLayout layout, boolean alongX) {
        super(alongX, !layout.hotLow(), layout.widthPx(), layout.lengthPx(), 0.0F, 0.0F, SHEET_W, SHEET_H);
        this.layout = layout;
        this.w = layout.widthPx();
        this.h = layout.heightPx();
        this.l = layout.lengthPx();
        this.top = layout.roof();
        this.u0 = HrsgLayout.INLET;
        this.u1 = l - layout.stackBay();
        this.alongX = alongX;
        this.modules = true;
    }

    // A Duct Burner inside: its canonical u (px, the block's middle) and its height (px, the block's middle).
    public record Burner(float u, float y) {}

    // The still parts, the burner registers and the nozzles of these ports (in the model's unturned frame): {solid, cutout}.
    public float[][] buildStatic(List<Port> ports, List<Burner> burners) {
        startStatic();
        this.burners = burners;
        this.ports = ports;
        skids();
        casing();
        accessDoors();
        inletDuct();
        pumpSkid();
        outletSection();
        hood();
        drum(layout.highDrumU0(), layout.highDrumU1(), layout.highDrumRadius(), true);
        drum(layout.lowDrumU0(), layout.lowDrumU1(), layout.lowDrumRadius(), false);
        header();
        walkway();
        ladder(HrsgLayout.LADDER_U);
        stack();
        cabinet();
        for (Burner burner : burners) {
            burnerRegister(burner);
        }
        for (Port port : ports) {
            nozzle(port);
        }
        return new float[][] { solid.toArray(), cutout.toArray() };
    }

    // The stack's top in the output's frame (blocks from the structure's minimum corner): where its shimmer rises.
    public float[] stackTop() {
        float x = layout.x(layout.stackX()), u = layout.stackU();
        if (!layout.hotLow()) {
            x = w - x;
            u = l - u;
        }
        float y = layout.stackTop() / PX;
        return alongX ? new float[] { u / PX, y, (w - x) / PX } : new float[] { x / PX, y, u / PX };
    }

    // --- Placing in the canonical frame ---

    private float x(float canonical) {
        return layout.x(canonical);
    }

    private void cbox(float x0, float y0, float u0, float x1, float y1, float u1, Paint sides, @Nullable Paint top, @Nullable Paint bottom, int skip) {
        float a = x(x0), b = x(x1);
        if (!layout.frontHigh()) {
            int neg = skip & SKIP_NEG_X, pos = skip & SKIP_POS_X;
            skip = skip & ~(SKIP_NEG_X | SKIP_POS_X) | (neg != 0 ? SKIP_POS_X : 0) | (pos != 0 ? SKIP_NEG_X : 0);
        }
        box(Math.min(a, b), y0, u0, Math.max(a, b), y1, u1, sides, top, bottom, skip);
    }

    private void solidBox(float x0, float y0, float u0, float x1, float y1, float u1) {
        float a = x(x0), b = x(x1);
        solidBoxes.add(new float[] { Math.min(a, b), y0, u0, Math.max(a, b), y1, u1 });
    }

    private float[] p(float x, float y, float u) {
        return new float[] { x(x), y, u };
    }

    // A pipe through canonical points, each run carried past its ends so the bends close. Every other run is a touch
    // thinner (and carried only as far), so its end sits inside its neighbour's instead of sharing its faces.
    private void pipe(float r, int sides, Paint paint, float[]... points) {
        for (int i = 0; i + 1 < points.length; i++) {
            float[] a = points[i], b = points[i + 1];
            float[] d = normalize(sub(b, a));
            float rr = i % 2 == 0 ? r : r * 0.85F;
            // A thick run is carried its radius past a bend, closing the elbow; a thin one only a little, so its corners stay
            // inside the thick one (carried as far, they poke out of its sides).
            float carry = i % 2 == 0 ? rr : r * 0.3F;
            float ea = i == 0 ? 0.0F : carry, eb = i + 2 == points.length ? 0.0F : carry;
            float[] from = { a[0] - d[0] * ea, a[1] - d[1] * ea, a[2] - d[2] * ea };
            float[] to = { b[0] + d[0] * eb, b[1] + d[1] * eb, b[2] + d[2] * eb };
            tube(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), rr, sides, paint);
            // Close the ends carried past a bend: the thinner neighbour no longer hides them.
            if (ea > 0.0F) {
                tubeCap(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), rr, sides, false, capLit(paint), capShade(paint));
            }
            if (eb > 0.0F) {
                tubeCap(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), rr, sides, true, capLit(paint), capShade(paint));
            }
        }
    }

    // A rail or bar: a box 1 px across round the line from (x0, y0, u0) to (x1, y1, u1) along one axis, in safety
    // yellow (lit on top, shade below).
    private void rail(float x0, float y0, float u0, float x1, float y1, float u1) {
        cbox(x0, y0, u0, x1, y1, u1, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, 0);
    }

    private boolean burnerNear(float u, float reach) {
        for (Burner burner : burners) {
            if (Math.abs(burner.u() - u) < reach) {
                return true;
            }
        }
        return false;
    }

    // The middle of a canonical block u (px).
    private static float blockMiddle(float u) {
        return ((int) Math.floor(u / PX) + 0.5F) * PX;
    }

    // --- The boiler ---

    // Two teal I-beam skids along the casing (bottom flange, web, top flange), and cross beams at the ends and every two
    // blocks between them.
    private void skids() {
        float from = u0 + 1.0F, to = l - 1.5F;
        for (float sx : new float[] { 3.0F, w - 8.0F }) {
            cbox(sx, 0.0F, from, sx + 5.0F, 1.0F, to, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, null, SKIP_DOWN);
            cbox(sx + 2.0F, 1.0F, from, sx + 3.0F, BASE - 1.0F, to, Paint.TEAL_DARK, Paint.TEAL_DARK, null, SKIP_DOWN | SKIP_UP);
            cbox(sx, BASE - 1.0F, from, sx + 5.0F, BASE, to, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, Paint.TEAL_DARK, 0);
        }
        for (float u = from; u < to; u += 2.0F * PX) {
            cbox(8.0F, 1.0F, u, w - 8.0F, BASE - 1.0F, Math.min(to, u + 2.0F), Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, null, SKIP_DOWN);
        }
        cbox(8.0F, 1.0F, to - 2.0F, w - 8.0F, BASE - 1.0F, to, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, null, SKIP_DOWN);
    }

    // The casing: corrugated aluminium cladding on the skids, a dark base channel, aluminium battens down both long sides
    // every two blocks (a girt across them halfway up a tall one), corner trims, a cap flashing round the roof and roof
    // stiffeners.
    private void casing() {
        cbox(1.5F, BASE, u0, w - 1.5F, top, u1, Paint.SIDING, Paint.EN_PLAIN, Paint.PLAIN, 0);
        solidBox(1.5F, BASE, u0, w - 1.5F, top, u1);
        // The base channel, broken round a port on a long side's bottom row so it doesn't cut across the port's collar.
        float runFrom = u0;
        for (Port port : ports.stream().sorted(java.util.Comparator.comparingInt(Port::u)).toList()) {
            float pu0 = port.u() * PX, pu1 = pu0 + PX;
            if (port.nx() != 0 && port.y() == 0 && pu1 > runFrom && pu0 < u1) {
                if (pu0 > runFrom) {
                    cbox(1.0F, BASE, runFrom, w - 1.0F, BASE + 2.0F, pu0, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
                }
                runFrom = Math.max(runFrom, pu1);
            }
        }
        if (runFrom < u1) {
            cbox(1.0F, BASE, runFrom, w - 1.0F, BASE + 2.0F, u1, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        }
        cbox(1.0F, top - 1.5F, u0, w - 1.0F, top + 0.5F, u1, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        for (float u = u0 + PX; u < u1 - 4.0F; u += 2.0F * PX) {
            if (!burnerNear(u, 5.0F)) {
                cbox(w - 1.5F, BASE + 2.0F, u - 1.0F, w - 0.75F, top - 1.5F, u + 1.0F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
            }
            cbox(0.75F, BASE + 2.0F, u - 1.0F, 1.5F, top - 1.5F, u + 1.0F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
        }
        // A girt across the battens halfway up a tall casing, and roof stiffeners every two blocks behind the walkway.
        if (top - BASE > 44.0F) {
            float gy = Math.round((BASE + top) / 2.0F);
            cbox(0.625F, gy - 0.75F, u0 + 1.5F, 1.5F, gy + 0.75F, u1 - 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
            cbox(w - 1.5F, gy - 0.75F, u0 + 1.5F, w - 0.625F, gy + 0.75F, u1 - 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
        }
        for (float u = u0 + 2.0F * PX; u < u1 - 4.0F; u += 2.0F * PX) {
            cbox(2.0F, top + 0.5F, u - 0.75F, w - 1.5F - HrsgLayout.WALKWAY, top + 1.25F, u + 0.75F, Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
        }
        for (float u : new float[] { u0, u1 - 1.5F }) {
            cbox(0.75F, BASE + 2.0F, u, 2.5F, top - 1.5F, u + 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
            cbox(w - 2.5F, BASE + 2.0F, u, w - 0.75F, top - 1.5F, u + 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        }
    }

    // Bolted access doors down the front between the battens, clear of the ladder, the burner registers and the
    // feedwater port: a raised aluminium panel with two hinges and a handle.
    private void accessDoors() {
        float doorH = Math.min(16.0F, (top - BASE) * 0.45F);
        if (doorH < 8.0F) {
            return;
        }
        float feed = blockMiddle(layout.lowDrumU());
        float y0 = BASE + 4.0F, y1 = y0 + doorH;
        for (float uc = u0 + 2.0F * PX; uc + 6.0F < u1 - 2.0F; uc += 2.0F * PX) {
            if (burnerNear(uc, 12.0F) || Math.abs(uc - feed) < 12.0F || Math.abs(uc - HrsgLayout.LADDER_U) < 16.0F) {
                continue;
            }
            cbox(w - 1.5F, y0, uc - 5.0F, w - 0.75F, y1, uc + 5.0F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
            for (float hy : new float[] { y0 + 2.0F, y1 - 4.0F }) {
                cbox(w - 0.75F, hy, uc - 5.5F, w - 0.25F, hy + 2.0F, uc - 4.0F, Paint.MID, Paint.LIT, Paint.SHADE, SKIP_NEG_X);
            }
            float mid = (y0 + y1) / 2.0F;
            cbox(w - 0.75F, mid - 1.5F, uc + 3.0F, w - 0.25F, mid + 1.5F, uc + 3.75F, Paint.LIT, Paint.LIT, Paint.SHADE, SKIP_NEG_X);
        }
    }

    // The inlet duct (dark plated steel): a straight neck from the gas turbine's exhaust with a bellows expansion joint,
    // then flaring to the casing's section over the rest of INLET px, a flange where it meets the casing, and teal legs.
    private void inletDuct() {
        float in = u0, neck = 8.0F;
        float mx0 = w * 0.24F, mx1 = w - w * 0.24F, my0 = Math.max(BASE + 5.0F, h * 0.2F), my1 = h * 0.72F;
        float hx0 = 1.5F, hx1 = w - 1.5F, hy0 = BASE, hy1 = top;
        // The neck: a straight box from the mouth to the flare.
        cbox(mx0, my0, 1.5F, mx1, my1, neck, Paint.PLATE, Paint.PLATE, Paint.PLATE, SKIP_NEG_U | SKIP_POS_U);
        // The bellows: two raised ribs round the neck.
        for (float bu : new float[] { 3.0F, 5.0F }) {
            cbox(mx0 - 1.0F, my0 - 1.0F, bu, mx1 + 1.0F, my1 + 1.0F, bu + 1.0F, Paint.SHADE, Paint.MID, Paint.DARK, 0);
        }
        // The flare: bottom, top, back and front quads from the neck's section to the casing's.
        float[] a0 = p(mx0, my0, neck), a1 = p(mx1, my0, neck), a2 = p(mx1, my1, neck), a3 = p(mx0, my1, neck);
        float[] b0 = p(hx0, hy0, in), b1 = p(hx1, hy0, in), b2 = p(hx1, hy1, in), b3 = p(hx0, hy1, in);
        orient(a0, a1, b1, b0, new float[] { 0, -1, 0 }, Paint.PLATE);
        orient(a3, a2, b2, b3, new float[] { 0, 1, 0 }, Paint.PLATE);
        orient(a0, a3, b3, b0, new float[] { x(-1.0F) - x(0.0F), 0, 0 }, Paint.PLATE);
        orient(a1, a2, b2, b1, new float[] { x(1.0F) - x(0.0F), 0, 0 }, Paint.PLATE);
        // The mouth, dark where it opens onto the turbine, and its flange.
        cbox(mx0, my0, 1.0F, mx1, my1, 1.5F, Paint.DEEP, Paint.DEEP, Paint.DEEP, SKIP_POS_U);
        cbox(mx0 - 1.5F, my0 - 1.5F, 0.0F, mx1 + 1.5F, my0, 1.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(mx0 - 1.5F, my1, 0.0F, mx1 + 1.5F, my1 + 1.5F, 1.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(mx0 - 1.5F, my0, 0.0F, mx0, my1, 1.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(mx1, my0, 0.0F, mx1 + 1.5F, my1, 1.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        // The flange where it meets the casing.
        cbox(1.0F, BASE - 0.5F, in - 1.0F, w - 1.0F, top + 0.5F, in, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        // Teal legs under the neck, on a base plate.
        for (float sx : new float[] { mx0 + 1.0F, mx1 - 3.5F }) {
            cbox(sx, 0.0F, neck - 3.0F, sx + 2.5F, my0, neck - 0.5F, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, Paint.TEAL_DARK, 0);
            cbox(sx - 0.75F, 0.0F, neck - 3.75F, sx + 3.25F, 0.75F, neck + 0.25F, Paint.TEAL_PLAIN, Paint.TEAL_LIT, null, SKIP_DOWN);
        }
        cbox(mx0 + 1.125F, my0 - 2.0F, neck - 2.875F, mx1 - 1.125F, my0, neck - 0.625F, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, Paint.TEAL_DARK, 0);
        solidBox(mx0, my0, 0.0F, mx1, my1, in);
    }

    // The feedwater pump skid under the flare, in front of the legs: a teal base frame, the pump (a steel casing on its
    // pedestal), a safety-yellow coupling guard and the motor, its discharge running into the casing's base.
    private void pumpSkid() {
        float ub = 9.0F, ue = u0 - 2.0F;
        if (ue - ub < 10.0F) {
            return;
        }
        float xc = w * 0.62F, half = Math.min(4.5F, w * 0.08F);
        cbox(xc - half, 0.0F, ub, xc + half, 1.0F, ue, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, null, SKIP_DOWN);
        float py = 3.0F, mid = (ub + ue) / 2.0F;
        // The pump: a short casing along u with its suction from the back, on a pedestal.
        cbox(xc - 1.5F, 1.0F, ub + 1.0F, xc + 1.5F, 1.5F, mid - 1.0F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        prismU(x(xc), py, new float[][] { { ub + 1.0F, 1.8F }, { mid - 1.5F, 1.8F } }, PIPE, Math.PI / PIPE, Paint.BANDED, Paint.MID, Paint.SHADE, null);
        // The coupling guard and the motor.
        cbox(xc - 1.25F, 1.0F, mid - 1.5F, xc + 1.25F, py + 1.5F, mid + 1.0F, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, SKIP_DOWN);
        cbox(xc - 2.0F, 1.0F, mid + 1.0F, xc + 2.0F, py + 2.0F, ue - 1.0F, Paint.M_MOTOR, Paint.GEN_PLAIN, null, SKIP_DOWN);
        // The discharge, up and into the casing's base.
        pipe(0.8F, 6, Paint.BANDED, new float[] { xc, py + 1.5F, ub + 2.5F }, new float[] { xc, BASE + 1.0F, ub + 2.5F }, new float[] { xc, BASE + 1.0F, u0 });
    }

    // The outlet section over the last stackBay() px: clad as the casing, a little inside it, behind a dark expansion
    // joint, with its own base channel, cap flashing and corner angles.
    private void outletSection() {
        cbox(1.0F, BASE, u1, w - 1.0F, top + 0.5F, u1 + 1.5F, Paint.DARK, Paint.DARK, Paint.DARK, 0);
        cbox(2.0F, BASE, u1 + 1.5F, w - 2.0F, top, l - 1.0F, Paint.SIDING, Paint.EN_PLAIN, Paint.PLAIN, 0);
        cbox(1.5F, BASE, u1 + 1.5F, w - 1.5F, BASE + 2.0F, l - 0.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(1.5F, top - 1.5F, u1 + 1.5F, w - 1.5F, top + 0.5F, l - 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        solidBox(2.0F, BASE, u1, w - 2.0F, top, l - 1.0F);
        // Its corner angles.
        for (float cx : new float[] { 1.25F, w - 2.75F }) {
            cbox(cx, BASE + 2.0F, l - 2.5F, cx + 1.5F, top - 1.5F, l - 0.75F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        }
    }

    // The transition hood: four plated faces tapering from the outlet section's roof (behind the walkway) to a square
    // round the stack's foot, on a base flange, its top plate under the stack.
    private void hood() {
        float hx0 = layout.hoodX0(), hx1 = layout.hoodX1(), hu0 = u1 + 2.5F, hu1 = l - 2.5F;
        float sx = layout.stackX(), su = layout.stackU(), half = layout.stackRadius() + 2.5F, ht = layout.hoodTop();
        float base = top + 1.0F;
        cbox(hx0 - 0.5F, top, hu0 - 0.5F, hx1 + 0.5F, base, hu1 + 0.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, SKIP_DOWN);
        float[] a0 = p(hx0, base, hu0), a1 = p(hx1, base, hu0), a2 = p(hx1, base, hu1), a3 = p(hx0, base, hu1);
        float[] b0 = p(sx - half, ht, su - half), b1 = p(sx + half, ht, su - half), b2 = p(sx + half, ht, su + half), b3 = p(sx - half, ht, su + half);
        orient(a0, a1, b1, b0, new float[] { 0, 0.5F, -1 }, Paint.PLATE);
        orient(a2, a3, b3, b2, new float[] { 0, 0.5F, 1 }, Paint.PLATE);
        orient(a3, a0, b0, b3, new float[] { x(-1.0F) - x(0.0F), 0.5F, 0 }, Paint.PLATE);
        orient(a1, a2, b2, b1, new float[] { x(1.0F) - x(0.0F), 0.5F, 0 }, Paint.PLATE);
        cbox(sx - half - 0.5F, ht - 1.0F, su - half - 0.5F, sx + half + 0.5F, ht, su + half + 0.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        solidBox(sx - half, base, su - half, sx + half, ht, su + half);
    }

    // A steam drum along the roof from ua to ub (its shell; the dished heads past it) in the aluminium, on two saddles,
    // with its steam line over to the back and down to the roof (the port's nozzle meets it there), a stop valve with a
    // red handwheel, two safety valves with red-capped vents, and two downcomers down the back to the bottom header. The
    // high-pressure drum also has a manway on its hot head and a red water column on its front.
    private void drum(float ua, float ub, float r, boolean high) {
        if (ub - ua < 6.0F) {
            return;
        }
        float dx = layout.drumX(), cy = layout.drumY(r);
        float head = Math.min(4.0F, r * 0.45F);
        prismU(x(dx), cy, new float[][] { { ua - head, r * 0.55F }, { ua - head * 0.55F, r * 0.86F }, { ua - head * 0.15F, r * 0.98F }, { ua, r },
                { ub, r }, { ub + head * 0.15F, r * 0.98F }, { ub + head * 0.55F, r * 0.86F }, { ub + head, r * 0.55F } }, 16, Math.PI / 16,
                Paint.ENAMEL, Paint.EN_PLAIN, Paint.EN_PLAIN, null);
        solidCylinders.add(new float[] { x(dx), cy, r, ua - head, ub + head });
        // Girth bands at the saddles, and the saddles on their base plates.
        for (float t : new float[] { 0.18F, 0.82F }) {
            float su = ua + (ub - ua) * t;
            prismU(x(dx), cy, new float[][] { { su - 1.0F, r + 0.4F }, { su + 1.0F, r + 0.4F } }, 16, Math.PI / 16, Paint.BANDED, Paint.MID, Paint.SHADE, null);
            cbox(dx - r * 0.75F, top, su - 1.5F, dx + r * 0.75F, cy - r * 0.6F, su + 1.5F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
            cbox(dx - r * 0.9F, top, su - 2.0F, dx + r * 0.9F, top + 0.75F, su + 2.0F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        }
        // The steam line: up from the drum's top over the port's block, over to the back and down to the roof, with its
        // stop valve and a flange at the roof.
        float us = Math.max(ua + 2.5F, Math.min(ub - 2.5F, blockMiddle((ua + ub) / 2.0F)));
        float lineY = cy + r + 4.0F, back = 2.5F, lr = Math.min(2.0F, r * 0.25F);
        pipe(lr, PIPE, Paint.ENAMEL, new float[] { dx, cy + r - 1.0F, us }, new float[] { dx, lineY, us }, new float[] { back, lineY, us },
                new float[] { back, top + 1.0F, us });
        float vx = (dx + back) / 2.0F;
        cbox(vx - 2.0F, lineY - lr - 0.5F, us - lr - 0.5F, vx + 2.0F, lineY + lr + 0.5F, us + lr + 0.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        prismY(x(vx), us, lineY + lr + 0.5F, lineY + lr + 3.0F, 0.5F, Paint.BANDED, Paint.PLAIN);
        cbox(vx - 1.25F, lineY + lr + 3.0F, us - 1.25F, vx + 1.25F, lineY + lr + 4.0F, us + 1.25F, Paint.RED_GRAIN, Paint.RED_GRAIN, Paint.RED_GRAIN, 0);
        cbox(back - 2.5F, top, us - lr - 1.0F, back + 2.5F, top + 1.0F, us + lr + 1.0F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        // Safety valves on top, off the steam line: a nozzle, the valve body, and its vent rising to a red cap.
        // On a short drum the two would land on each other: then only one.
        float lastValve = Float.NaN;
        for (float t : new float[] { 0.3F, 0.7F }) {
            float vu = ua + (ub - ua) * t;
            if (Math.abs(vu - us) < 4.0F) {
                vu += vu < us ? -4.0F : 4.0F;
            }
            if (Math.abs(vu - lastValve) < 4.0F) {
                continue;
            }
            lastValve = vu;
            float sx = dx + r * 0.25F, sy = cy + r * 0.97F;
            prismY(x(sx), vu, sy - 0.5F, sy + 2.0F, 1.1F, Paint.BANDED, Paint.PLAIN);
            cbox(sx - 1.5F, sy + 2.0F, vu - 1.5F, sx + 1.5F, sy + 5.0F, vu + 1.5F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
            float vent = sy + 5.0F + Math.min(16.0F, 6.0F + r);
            prismY(x(sx), vu, sy + 5.0F, vent, 0.7F, Paint.BANDED, Paint.PLAIN);
            cbox(sx - 1.0F, vent, vu - 1.0F, sx + 1.0F, vent + 1.5F, vu + 1.0F, Paint.RED_GRAIN, Paint.RED_GRAIN, Paint.RED_GRAIN, 0);
        }
        // Downcomers: from the drum's underside at each end, back over the roof and down the back to the bottom header.
        for (float du : new float[] { ua + 2.0F, ub - 2.0F }) {
            pipe(1.4F, PIPE, Paint.BANDED, new float[] { dx - r * 0.6F, cy - r * 0.7F, du }, new float[] { 0.0F, top + 1.5F, du },
                    new float[] { 0.0F, BASE + 4.0F, du });
            for (float y = BASE + 12.0F; y < top - 4.0F; y += 16.0F) {
                cbox(-0.75F, y, du - 2.0F, 1.5F, y + 1.0F, du + 2.0F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
            }
        }
        if (high) {
            // The manway on the hot head: a bolted cover on a short neck.
            prismU(x(dx), cy, new float[][] { { ua - head - 1.5F, r * 0.32F }, { ua - head + 0.2F, r * 0.32F } }, 12, 0.0, Paint.BANDED, Paint.MID, Paint.SHADE, null);
            prismU(x(dx), cy, new float[][] { { ua - head - 2.25F, r * 0.4F }, { ua - head - 1.5F, r * 0.4F } }, 12, 0.0, Paint.BANDED, Paint.MID, Paint.SHADE, null);
            // The water column on the front: a red gauge pipe on two connections.
            float wx = dx + r + 2.0F, wu = ua + 3.0F;
            if (wx + 1.0F < layout.widthPx() - HrsgLayout.WALKWAY - 1.0F) {
                cbox(wx - 0.75F, cy - r * 0.7F, wu - 0.75F, wx + 0.75F, cy + r * 0.6F, wu + 0.75F, Paint.RED_GRAIN, Paint.RED_GRAIN, Paint.RED_GRAIN, 0);
                for (float cyc : new float[] { cy - r * 0.45F, cy + r * 0.35F }) {
                    pipe(0.5F, 4, Paint.BANDED, new float[] { dx + r * 0.8F, cyc, wu }, new float[] { wx, cyc, wu });
                }
            }
        }
    }

    // The bottom header the downcomers feed, along the back at the casing's foot.
    private void header() {
        prismU(x(0.0F), BASE + 4.0F, new float[][] { { u0 + 3.0F, 1.8F }, { u1 - 3.0F, 1.8F } }, PIPE, Math.PI / PIPE, Paint.BANDED, Paint.PLAIN, Paint.PLAIN, null);
    }

    // The roof walkway along the front, the whole length: a grating strip with safety-yellow posts, top and mid rails
    // and a toe board along its outer edge (open where the ladder comes up), and end rails.
    private void walkway() {
        float floor = top, from = u0 + 0.5F, to = layout.walkwayEnd();
        float inner = w - 1.0F - HrsgLayout.WALKWAY;
        cbox(inner, floor, from, w - 0.5F, floor + 1.0F, to, Paint.DARK, Paint.GRATE, Paint.DARK, SKIP_DOWN);
        float rail = floor + 13.0F, gap0 = HrsgLayout.LADDER_U - HrsgLayout.LADDER_HALF + 0.5F,
                gap1 = HrsgLayout.LADDER_U + HrsgLayout.LADDER_HALF - 0.5F;
        for (float[] run : new float[][] { { from, gap0 - 0.125F }, { gap1 + 0.125F, to } }) {
            rail(w - 1.75F, rail - 1.0F, run[0], w - 0.5F, rail, run[1]);
            rail(w - 1.5F, floor + 6.5F, run[0], w - 0.75F, floor + 7.25F, run[1]);
            rail(w - 1.25F, floor + 1.0F, run[0], w - 0.625F, floor + 2.5F, run[1]);
        }
        for (float u = from + 0.5F; u <= to - 1.0F; u += PX) {
            if (u + 1.0F > gap0 && u < gap1) {
                continue;
            }
            rail(w - 1.5F, floor + 1.0F, u, w - 0.5F, rail - 1.0F, u + 1.0F);
        }
        for (float u : new float[] { gap0 - 1.0F, gap1, to - 1.0F }) {
            rail(w - 1.5F, floor + 1.0F, u, w - 0.5F, rail - 1.0F, u + 1.0F);
        }
        // The end rail at the hot end (the other end runs on up the step to the landing).
        for (float u : new float[] { from }) {
            rail(inner, rail - 1.0F, u, w - 1.75F, rail, u + 1.0F);
            rail(inner, floor + 6.5F, u + 0.25F, w - 1.5F, floor + 7.25F, u + 0.75F);
            rail(inner, floor + 1.0F, u, inner + 1.0F, rail - 1.0F, u + 1.0F);
        }
    }

    // A caged safety-yellow ladder up the front at u, from the ground to the walkway: two stiles a little narrower apart
    // than a player (rungs 8 px across), rungs every 3 px, stand-offs to the casing, a round cage from head height (hoops
    // on one circle through both stiles, straps up it), and at the top a handrail and knee rail from each stile over to
    // the walkway's post beside it. Climbed from the block in front (HrsgLayout.climbBoxes).
    private void ladder(float u) {
        float out = w + 1.5F, ladderTop = layout.ladderTop(), half = HrsgLayout.LADDER_HALF;
        rail(out - 0.5F, 0.0F, u - half - 0.5F, out + 0.5F, ladderTop, u - half + 0.5F);
        rail(out - 0.5F, 0.0F, u + half - 0.5F, out + 0.5F, ladderTop, u + half + 0.5F);
        for (float y = 3.0F; y < top + 1.0F; y += 3.0F) {
            cbox(out - 0.4F, y, u - half + 0.5F, out + 0.4F, y + 0.5F, u + half - 0.5F, Paint.Y_DARK, Paint.Y, Paint.Y_DARK, 0);
        }
        for (float y = 8.0F; y < top; y += 24.0F) {
            cbox(w - 1.5F, y, u - half - 0.5F, out - 0.5F, y + 1.0F, u - half + 0.5F, Paint.MID, Paint.MID, Paint.SHADE, 0);
            cbox(w - 1.5F, y, u + half - 0.5F, out - 0.5F, y + 1.0F, u + half + 0.5F, Paint.MID, Paint.MID, Paint.SHADE, 0);
        }
        for (float s : new float[] { u - half, u + half }) {
            rail(w - 0.5F, ladderTop - 1.0F, s - 0.5F, out - 0.5F, ladderTop, s + 0.5F);
            rail(w - 0.5F, top + 6.5F, s - 0.5F, out - 0.5F, top + 7.25F, s + 0.5F);
        }
        float cageFrom = 30.0F;
        if (ladderTop - cageFrom < 10.0F) {
            return;
        }
        // The circle through both stiles' middles, as deep as fits in the block in front.
        float cr = 7.75F, cx = out + (float) Math.sqrt(cr * cr - half * half);
        double end = Math.acos((out - cx) / cr);
        for (float y = cageFrom; y <= ladderTop - 1.0F; y += 7.0F) {
            hoopY(cx, y, u, cr, 0.4F, -end, end, 18, 6, Paint.Y_ROUND);
        }
        for (double a : new double[] { -1.7, -0.6, 0.6, 1.7 }) {
            float[] s0 = p(cx + (float) Math.cos(a) * cr, cageFrom, u + (float) Math.sin(a) * cr);
            float[] s1 = p(cx + (float) Math.cos(a) * cr, ladderTop - 1.0F, u + (float) Math.sin(a) * cr);
            tube(s0, s1, 0.35F, 6, Paint.Y_ROUND);
            tubeCap(s0, s1, 0.35F, 6, false, Paint.Y, Paint.Y_DARK);
            tubeCap(s0, s1, 0.35F, 6, true, Paint.Y, Paint.Y_DARK);
        }
    }

    // The stack on the hood: a base ring, dark steel with stiffening rings, an aluminium band two fifths up, a lip and an
    // open dark mouth; its round sampling platform (a grating deck, safety-yellow toe board, posts and two ring rails,
    // teal brackets), a landing over the hood from the walkway (a yellow ladder up to it) and a yellow ladder on up the
    // stack to the platform.
    private void stack() {
        float cx = layout.stackX(), sx = x(cx), su = layout.stackU(), r = layout.stackRadius(), base = layout.hoodTop(), tip = layout.stackTop();
        float band0 = base + (tip - base) * 0.42F, band1 = base + (tip - base) * 0.66F;
        uprightTube(sx, su, new float[][] { { base, r + 1.5F }, { base + 2.0F, r + 1.5F } }, 16, 0.0, Paint.BANDED, Paint.MID);
        uprightTube(sx, su, new float[][] { { base + 2.0F, r }, { band0, r } }, 16, 0.0, Paint.BANDED, null);
        uprightTube(sx, su, new float[][] { { band0, r + 0.3F }, { band1, r + 0.3F } }, 16, 0.0, Paint.ENAMEL, null);
        // Close the band's rims: its 0.3 px step over the stack is otherwise an open ring you can see the sky through.
        uprightDisc(sx, band0, su, r + 0.3F, 16, 0.0, false, Paint.DARK);
        uprightDisc(sx, band1, su, r + 0.3F, 16, 0.0, true, Paint.DARK);
        uprightTube(sx, su, new float[][] { { band1, r }, { tip - 2.0F, r } }, 16, 0.0, Paint.BANDED, null);
        for (float y = base + 18.0F; y < tip - 6.0F; y += 24.0F) {
            if (y > band0 - 1.0F && y < band1 + 1.0F) {
                continue;
            }
            uprightTube(sx, su, new float[][] { { y, r + 0.6F }, { y + 1.0F, r + 0.6F } }, 16, 0.0, Paint.BANDED, Paint.DARK);
            uprightDisc(sx, y, su, r + 0.6F, 16, 0.0, false, Paint.DARK);
        }
        // The lip and the open mouth: a ring over the lip and the stack's wall, the wall's inside, and the inset's dark
        // floor STACK_INSET down, where the plume rises from (HrsgShimmer).
        float mouth = r - 0.6F, floorY = tip - HrsgLayout.STACK_INSET;
        uprightTube(sx, su, new float[][] { { tip - 2.0F, r + 1.0F }, { tip, r + 1.0F } }, 16, 0.0, Paint.BANDED, null);
        uprightAnnulus(sx, tip - 2.0F, su, r, r + 1.0F, 16, false, Paint.DARK);
        uprightAnnulus(sx, tip, su, mouth, r + 1.0F, 16, true, Paint.DARK);
        uprightInner(sx, su, floorY, tip, mouth, 16, Paint.DARK);
        uprightDisc(sx, floorY, su, mouth, 16, 0.0, true, Paint.DEEP_PLAIN);
        uprights.add(new float[] { sx, su, r + 1.5F, base, tip });
        // The sampling platform: a round grating deck with its toe board, posts and two ring rails, on teal brackets.
        float py = band1 + 4.0F, deck = r + 6.0F;
        uprightTube(sx, su, new float[][] { { py - 1.0F, deck }, { py, deck } }, 16, 0.0, Paint.DARK, null);
        uprightDisc(sx, py, su, deck, 16, 0.0, true, Paint.GRATE);
        uprightDisc(sx, py - 1.0F, su, deck, 16, 0.0, false, Paint.DARK);
        uprightTube(sx, su, new float[][] { { py, deck - 0.1F }, { py + 1.5F, deck - 0.1F } }, 16, 0.0, Paint.Y, null);
        uprightInner(sx, su, py, py + 1.5F, deck - 0.2F, 16, Paint.Y_DARK);
        ringRail(cx, su, py + 6.5F, deck - 0.5F);
        ringRail(cx, su, py + 12.0F, deck - 0.5F);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0 + Math.PI / 8.0;
            float px = cx + (float) Math.cos(a) * (deck - 0.5F), pu = su + (float) Math.sin(a) * (deck - 0.5F);
            rail(px - 0.5F, py, pu - 0.5F, px + 0.5F, py + 12.0F, pu + 0.5F);
            float[] from = { cx + (float) Math.cos(a) * r, py - 7.0F, su + (float) Math.sin(a) * r };
            float[] to = { cx + (float) Math.cos(a) * (deck - 1.5F), py - 1.0F, su + (float) Math.sin(a) * (deck - 1.5F) };
            tube(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), 0.6F, 4, Paint.TEAL);
        }
        // The landing on the stack's front over the hood (a pixel over the hood's top, clear of its collar), and the step
        // up to it from the walkway's end, both walked up: grating decks, the landing's on teal posts, a safety-yellow rail
        // along their outer edge and across the landing's far end. The landing's other end is open to the step.
        float landX0 = layout.landingX0(), landX1 = layout.landingX1(), landY = layout.landingY();
        float lu0 = layout.landingU0(), lu1 = layout.landingU1(), stepU = layout.stepU0(), stepY = layout.stepY();
        float walkInner = w - 1.0F - HrsgLayout.WALKWAY;
        cbox(walkInner, top, stepU, landX1, stepY, lu0, Paint.DARK, Paint.GRATE, Paint.DARK, SKIP_DOWN);
        cbox(landX0, landY - 1.0F, lu0, landX1, landY, lu1, Paint.DARK, Paint.GRATE, Paint.DARK, 0);
        for (float pu : new float[] { lu0, lu1 - 1.0F }) {
            cbox(landX1 - 1.0F, top + 1.0F, pu, landX1, landY - 1.0F, pu + 1.0F, Paint.TEAL, Paint.TEAL_LIT, null, 0);
        }
        rail(w - 1.75F, landY + 11.0F, stepU, w - 0.5F, landY + 12.0F, lu1);
        rail(w - 1.5F, landY + 6.5F, stepU, w - 0.75F, landY + 7.25F, lu1);
        rail(w - 1.5F, stepY, stepU, w - 0.5F, landY + 11.0F, stepU + 1.0F);
        rail(w - 1.5F, landY, lu0, w - 0.5F, landY + 11.0F, lu0 + 1.0F);
        rail(w - 1.5F, landY, lu1 - 1.0F, w - 0.5F, landY + 11.0F, lu1);
        rail(landX0, landY + 11.0F, lu1 - 1.0F, w - 1.75F, landY + 12.0F, lu1);
        rail(landX0, landY + 6.5F, lu1 - 0.75F, w - 1.5F, landY + 7.25F, lu1 - 0.25F);
        rail(landX0, landY, lu1 - 1.0F, landX0 + 1.0F, landY + 11.0F, lu1);
        // The ladder up the stack's front from the landing to the platform.
        float lx = layout.stackLadderX();
        float sh = HrsgLayout.STACK_LADDER_HALF;
        rail(lx - 0.5F, base, su - sh - 0.5F, lx + 0.5F, py + 12.0F, su - sh + 0.5F);
        rail(lx - 0.5F, base, su + sh - 0.5F, lx + 0.5F, py + 12.0F, su + sh + 0.5F);
        for (float y = base + 3.0F; y < py + 11.0F; y += 3.0F) {
            if (y > py - 1.5F && y < py + 0.5F) {
                continue;
            }
            cbox(lx - 0.4F, y, su - sh + 0.5F, lx + 0.4F, y + 0.5F, su + sh - 0.5F, Paint.Y_DARK, Paint.Y, Paint.Y_DARK, 0);
        }
        // A sampling port on the platform's side of the stack.
        pipe(0.8F, 6, Paint.BANDED, new float[] { cx - r + 0.5F, py + 5.0F, su }, new float[] { cx - r - 1.5F, py + 5.0F, su });
        tubeCap(p(cx - r + 0.5F, py + 5.0F, su), p(cx - r - 1.5F, py + 5.0F, su), 0.8F, 6, true, Paint.PLAIN, Paint.SHADE);
    }

    // A round rail of 16 safety-yellow runs at height y.
    private void ringRail(float cx, float su, float y, float radius) {
        hoopY(cx, y, su, radius, 0.45F, 0.0, 2.0 * Math.PI, 24, 6, Paint.Y_ROUND);
    }

    // A round hoop about an upright axis at (canonical) x, u, at height y: major radius big, a tube r round (sides
    // facets), from angle a0 to a1 (from +x toward +u) in segments straight pieces, each facet through roundFacet as a
    // tube's, so a round paint is ramped and no joint opens. A part ring's ends are left open (they go into a stile).
    private void hoopY(float cx, float y, float cu, float big, float r, double a0, double a1, int segments, int sides, Paint paint) {
        float fw = 2.0F * r * (float) Math.sin(Math.PI / sides), along = 2.0F * big * (float) Math.sin((a1 - a0) / segments / 2.0);
        for (int k = 0; k < segments; k++) {
            double t0 = a0 + (a1 - a0) * k / segments, t1 = a0 + (a1 - a0) * (k + 1) / segments, tm = (t0 + t1) / 2.0;
            for (int f = 0; f < sides; f++) {
                double f0 = 2.0 * Math.PI * f / sides, f1 = 2.0 * Math.PI * (f + 1) / sides, fm = (f0 + f1) / 2.0;
                float[] p0 = hoopPoint(cx, y, cu, big, r, t0, f0), p1 = hoopPoint(cx, y, cu, big, r, t0, f1);
                float[] p2 = hoopPoint(cx, y, cu, big, r, t1, f1), p3 = hoopPoint(cx, y, cu, big, r, t1, f0);
                float[] centre = p(cx + (float) Math.cos(tm) * big, y, cu + (float) Math.sin(tm) * big);
                float[] tip = p(cx + (float) (Math.cos(tm) * (big + Math.cos(fm))), y + (float) Math.sin(fm),
                        cu + (float) (Math.sin(tm) * (big + Math.cos(fm))));
                roundFacet(p0, p1, p2, p3, sub(tip, centre), paint, f, sides, fw, along);
            }
        }
    }

    private float[] hoopPoint(float cx, float y, float cu, float big, float r, double around, double round) {
        float reach = big + r * (float) Math.cos(round);
        return p(cx + (float) Math.cos(around) * reach, y + r * (float) Math.sin(round), cu + (float) Math.sin(around) * reach);
    }

    // The control cabinet: a teal cabinet on the ground against the outlet section's front, its door seam, hinges,
    // handle and a conduit up into the section (left out where a burner register is).
    private void cabinet() {
        float uc = u1 + 10.0F, ch = Math.min(18.0F, top - 4.0F);
        if (burnerNear(uc, 10.0F) || ch < 10.0F || uc + 6.0F > l - 3.0F) {
            return;
        }
        cbox(w - 2.0F, 0.0F, uc - 5.0F, w + 1.5F, ch, uc + 5.0F, Paint.TEAL_PLAIN, Paint.TEAL_PLAIN, null, SKIP_DOWN | SKIP_NEG_X);
        cbox(w + 1.5F, 1.0F, uc - 0.25F, w + 1.75F, ch - 1.0F, uc + 0.25F, Paint.TEAL_DARK, Paint.TEAL_DARK, Paint.TEAL_DARK, SKIP_NEG_X);
        for (float hy : new float[] { 3.0F, ch - 5.0F }) {
            cbox(w + 1.5F, hy, uc - 4.75F, w + 2.0F, hy + 2.0F, uc - 4.0F, Paint.MID, Paint.LIT, Paint.SHADE, SKIP_NEG_X);
        }
        cbox(w + 1.5F, ch / 2.0F - 1.5F, uc + 1.0F, w + 2.0F, ch / 2.0F + 1.5F, uc + 1.75F, Paint.LIT, Paint.LIT, Paint.SHADE, SKIP_NEG_X);
        cbox(w - 2.0F, ch, uc - 5.5F, w + 2.0F, ch + 0.75F, uc + 5.5F, Paint.TEAL_PLAIN, Paint.TEAL_LIT, Paint.TEAL_DARK, 0);
        pipe(0.6F, 4, Paint.BANDED, new float[] { w, ch + 0.75F, uc + 3.0F }, new float[] { w, ch + 3.0F, uc + 3.0F }, new float[] { w - 2.0F, ch + 3.0F, uc + 3.0F });
    }

    // A Duct Burner's register on the front: a dark burner box on the casing at the burner's height and u, with its
    // safety-yellow gas line running up to the roof through a red-handled valve.
    private void burnerRegister(Burner burner) {
        float u = burner.u(), y = Math.max(BASE + 5.0F, Math.min(top - 5.0F, burner.y()));
        cbox(w - 1.5F, y - 4.0F, u - 4.0F, w + 1.0F, y + 4.0F, u + 4.0F, Paint.PLAIN, Paint.MID, Paint.SHADE, SKIP_NEG_X);
        cbox(w + 1.0F, y - 2.5F, u - 2.5F, w + 1.5F, y + 2.5F, u + 2.5F, Paint.VENT, Paint.MID, Paint.SHADE, SKIP_NEG_X);
        float gx = w + 1.75F, gu = u + 5.0F;
        pipe(0.7F, 4, Paint.Y_ROUND, new float[] { w + 1.0F, y, u + 4.0F }, new float[] { gx, y, gu }, new float[] { gx, top - 1.0F, gu });
        float vy = Math.min(top - 4.0F, y + 6.0F);
        cbox(gx - 1.0F, vy - 1.0F, gu - 1.0F, gx + 1.0F, vy + 1.0F, gu + 1.0F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(gx + 1.0F, vy - 0.25F, gu - 2.0F, gx + 1.5F, vy + 0.25F, gu + 2.0F, Paint.RED_GRAIN, Paint.RED_GRAIN, Paint.RED_GRAIN, 0);
    }
}
