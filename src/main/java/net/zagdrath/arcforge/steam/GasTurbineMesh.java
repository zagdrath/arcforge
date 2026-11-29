/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import java.util.List;

import org.jspecify.annotations.Nullable;

// A formed Gas Turbine Array as one heavy-duty, cold-end-drive gas turbine-generator set on its skid (see
// GasTurbineLayout), on the sheet block/gas_turbine_array/turbine: a large model in the Helium Gas Turbine's and Nuclear
// Steam Turbine's manner (docs/TEXTURE_STYLE.md, "Gas Turbine Array model"), its sheet the Nuclear Steam Turbine's with the
// enamel in a warm sand, plus safety yellow, the Hardened heat-blue ramp and its flat tones.
//
// - In the sand enamel (EN_PLAIN plates, the ENAMEL ramp on round parts): the inlet filter house, the inlet duct, the
//   inlet plenum, the exciter, the generator and the compressor.
// - In machine steel: the skid's baseplate and its girder edge, the bearing pedestals, the combustion section's wrapper
//   and combustor cans, the exhaust diffuser, the exhaust collector, the support legs, the fuel module and every flange.
//   The turbine casing is heat-blued (HARDENED: the Hardened purple ramp across it).
// - Safety yellow: the walkway's handrail and the fuel manifold and pigtails. FE red: the generator's terminal box alone.
//
// Built as HeliumTurbineMesh is: the still parts (buildStatic), and the parts that turn with the shaft (the exposed shaft
// and the load coupling: buildRotor, built at rest and turned as a whole about rotorAxis()), with a few-quad stand-in for
// them at a distance (buildRotorLod). Placed in the layout's canonical frame (the intake at u = 0, the front at high x)
// through x(...), turned end for end by ModelMesh when the intake is the structure's positive end.
public final class GasTurbineMesh extends ModelMesh {
    public static final int SHEET_W = 128, SHEET_H = 384;
    private static final int PIPE = 8;
    private static final float BASE = GasTurbineLayout.BASE;

    private final GasTurbineLayout layout;
    private final float w, h, l, sx, sy, r;

    public GasTurbineMesh(GasTurbineLayout layout, boolean alongX) {
        super(alongX, !layout.intakeLow(), layout.widthPx(), layout.lengthPx(), layout.x(layout.shaftX()), layout.shaftY(), SHEET_W, SHEET_H);
        this.layout = layout;
        this.w = layout.widthPx();
        this.h = layout.heightPx();
        this.l = layout.lengthPx();
        this.sx = layout.shaftX();
        this.sy = layout.shaftY();
        this.r = layout.radius();
        this.modules = true;
    }

    // --- The model ---

    // The still parts and the nozzles of these ports (in the model's unturned frame): {solid, cutout}.
    public float[][] buildStatic(List<Port> ports) {
        startStatic();
        baseplate();
        walkway();
        filterHouse();
        exciter();
        generator();
        pedestals();
        plenum();
        compressor();
        combustion();
        turbine();
        diffuser();
        collector();
        auxiliaries();
        for (Port port : ports) {
            nozzle(port);
        }
        return new float[][] { solid.toArray(), cutout.toArray() };
    }

    // The parts that turn with the shaft, at rest: the shaft from the exciter to the plenum (seen in the gaps) and the
    // load coupling, its bolt heads showing it turn.
    public float[] buildRotor() {
        startRotor(0.0F);
        float x = x(sx), sr = layout.shaftRadius();
        prismU(x, sy, new float[][] { { layout.exciter().u0() - 1.5F, sr }, { layout.plenum().u0() + 1.0F, sr } }, PIPE, 0.0, Paint.BANDED, Paint.MID,
                Paint.MID, null);
        coupling(x, layout.loadGap().middle(), sr);
        return solid.toArray();
    }

    // A few quads for the turning parts far off: a plain shaft and the coupling as a plain disc.
    public float[] buildRotorLod() {
        boolean was = modules;
        modules = false;
        startRotor(0.0F);
        float x = x(sx), sr = layout.shaftRadius();
        prismU(x, sy, new float[][] { { layout.exciter().u0() - 1.5F, sr }, { layout.plenum().u0() + 1.0F, sr } }, 6, 0.0, Paint.BANDED, null, null, null);
        float u = layout.loadGap().middle();
        prismU(x, sy, new float[][] { { u - 1.5F, sr * 2.0F }, { u + 1.5F, sr * 2.0F } }, 8, 0.0, Paint.BANDED, Paint.MID, Paint.SHADE, null);
        modules = was;
        return solid.toArray();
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

    // A pipe through canonical points, each run carried past its inner ends so the bends close. Every other run is a
    // touch thinner (and carried only as far), so its end sits inside its neighbour's instead of sharing its faces.
    private void pipe(float radius, int sides, Paint paint, float[]... points) {
        for (int i = 0; i + 1 < points.length; i++) {
            float[] a = points[i], b = points[i + 1];
            float[] d = normalize(sub(b, a));
            float rr = i % 2 == 0 ? radius : radius * 0.85F;
            // A thick run is carried its radius past a bend, closing the elbow; a thin one only a little, so its corners stay
            // inside the thick one (carried as far, they poke out of its sides).
            float carry = i % 2 == 0 ? rr : radius * 0.3F;
            float ea = i == 0 ? 0.0F : carry, eb = i + 2 == points.length ? 0.0F : carry;
            float[] from = p(a[0] - d[0] * ea, a[1] - d[1] * ea, a[2] - d[2] * ea), to = p(b[0] + d[0] * eb, b[1] + d[1] * eb, b[2] + d[2] * eb);
            tube(from, to, rr, sides, paint);
            // Close the ends carried past a bend: the thinner neighbour no longer hides them.
            if (ea > 0.0F) {
                tubeCap(from, to, rr, sides, false, capLit(paint), capShade(paint));
            }
            if (eb > 0.0F) {
                tubeCap(from, to, rr, sides, true, capLit(paint), capShade(paint));
            }
        }
    }

    // A round ring about the shaft axis at (canonical) x, y: major radius big at u, a tube r round (sides facets) bent
    // through segments straight pieces. Each facet goes through roundFacet as a tube's does, so a round paint is ramped.
    private void torusU(float cx, float cy, float u, float big, float r, int segments, int sides, Paint paint) {
        float fw = 2.0F * r * (float) Math.sin(Math.PI / sides), along = 2.0F * big * (float) Math.sin(Math.PI / segments);
        for (int k = 0; k < segments; k++) {
            double t0 = 2.0 * Math.PI * k / segments, t1 = 2.0 * Math.PI * (k + 1) / segments, tm = (t0 + t1) / 2.0;
            for (int f = 0; f < sides; f++) {
                double f0 = 2.0 * Math.PI * f / sides, f1 = 2.0 * Math.PI * (f + 1) / sides, fm = (f0 + f1) / 2.0;
                float[] p0 = torusPoint(cx, cy, u, big, r, t0, f0), p1 = torusPoint(cx, cy, u, big, r, t0, f1);
                float[] p2 = torusPoint(cx, cy, u, big, r, t1, f1), p3 = torusPoint(cx, cy, u, big, r, t1, f0);
                // The outward normal at the facet's middle, through the same frame as the points.
                float[] centre = p(cx + (float) Math.cos(tm) * big, cy + (float) Math.sin(tm) * big, u);
                float[] tip = p(cx + (float) (Math.cos(tm) * (big + Math.cos(fm))), cy + (float) (Math.sin(tm) * (big + Math.cos(fm))),
                        u + (float) Math.sin(fm));
                roundFacet(p0, p1, p2, p3, sub(tip, centre), paint, f, sides, fw, along);
            }
        }
    }

    private float[] torusPoint(float cx, float cy, float u, float big, float r, double around, double round) {
        float reach = big + r * (float) Math.cos(round);
        return p(cx + (float) Math.cos(around) * reach, cy + (float) Math.sin(around) * reach, u + r * (float) Math.sin(round));
    }

    // A ring band round the shaft from u0 to u1 at radius rr (a flange or a stage joint).
    private void band(float u0, float u1, float rr, int sides) {
        prismU(x(sx), sy, new float[][] { { u0, rr }, { u1, rr } }, sides, 0.0, Paint.BANDED, Paint.PLAIN, Paint.SHADE, null);
    }

    // A bolt head s px across standing on a face at y (canonical x0 its low corner).
    private void bolt(float x0, float y, float u, float s) {
        cbox(x0, y, u - s / 2.0F, x0 + s, y + s * 0.8F, u + s / 2.0F, Paint.RIVET, Paint.RIVET, Paint.RIVET, SKIP_DOWN);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    // --- The skid ---

    // The baseplate under the machine: deck plates on top, the girder flange round its edge.
    private void baseplate() {
        float front = layout.walkwayX();
        cbox(0.5F, 0.0F, 0.5F, front, BASE, layout.collector().u0(), Paint.STRAP, Paint.DECK, Paint.FOOTING, 0);
        solidBox(0.5F, 0.0F, 0.5F, front, BASE, layout.collector().u0());
    }

    // The walkway along the front, from the filter house to the exhaust collector: a grating on a girder stringer, and a
    // safety-yellow handrail on its outer edge (posts every block, top and knee rails and a toe board), open in front of
    // the fuel module and the terminal box where their ports go.
    private void walkway() {
        float x0 = layout.walkwayX(), from = 0.5F, to = layout.collector().u0();
        cbox(x0, BASE - 1.0F, from, w - 0.5F, BASE, to, Paint.DARK, Paint.GRATE, Paint.DARK, 0);
        cbox(w - 2.0F, 0.0F, from, w - 0.5F, BASE - 1.0F, to, Paint.STRAP, Paint.FOOTING, null, SKIP_DOWN);
        cbox(x0, 0.0F, from, x0 + 1.5F, BASE - 1.0F, to, Paint.STRAP, Paint.FOOTING, null, SKIP_DOWN);
        float top = BASE + 13.0F, knee = BASE + 6.5F;
        float[][] gaps = { { layout.fuelU() - 6.0F, layout.fuelU() + 6.0F }, { layout.terminalU() - 6.0F, layout.terminalU() + 6.0F } };
        // The rails in runs between the gaps.
        float runFrom = from;
        java.util.List<float[]> runs = new java.util.ArrayList<>();
        float[][] sorted = gaps[0][0] < gaps[1][0] ? gaps : new float[][] { gaps[1], gaps[0] };
        for (float[] gap : sorted) {
            if (gap[0] > runFrom + 2.0F) {
                runs.add(new float[] { runFrom, gap[0] });
            }
            runFrom = Math.max(runFrom, gap[1]);
        }
        if (to > runFrom + 2.0F) {
            runs.add(new float[] { runFrom, to });
        }
        for (float[] run : runs) {
            cbox(w - 1.75F, top - 1.0F, run[0], w - 0.5F, top, run[1], Paint.Y, Paint.Y_LIT, Paint.Y_DARK, 0);
            cbox(w - 1.375F, knee - 0.4F, run[0] + 0.125F, w - 0.875F, knee + 0.4F, run[1] - 0.125F, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, 0);
            cbox(w - 1.25F, BASE, run[0] + 0.125F, w - 0.625F, BASE + 1.5F, run[1] - 0.125F, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, 0);
            cbox(w - 1.5F, BASE, run[0], w - 0.5F, top - 1.0F, run[0] + 1.0F, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, SKIP_DOWN);
            cbox(w - 1.5F, BASE, run[1] - 1.0F, w - 0.5F, top - 1.0F, run[1], Paint.Y, Paint.Y_LIT, Paint.Y_DARK, SKIP_DOWN);
            for (float u = run[0] + PX; u < run[1] - 4.0F; u += PX) {
                cbox(w - 1.5F, BASE, u, w - 0.5F, top - 1.0F, u + 1.0F, Paint.Y, Paint.Y_LIT, Paint.Y_DARK, SKIP_DOWN);
            }
        }
    }

    // --- Intake end ---

    // The inlet filter house: an enamel box on the plenum from the filter house's underside to the top, reaching back over
    // the coupling and the generator's far end on two legs; its face toward the intake end a stack of weather hoods (a
    // louvred filter face under each hood) where the air is drawn in, framed round; stiffeners down its sides.
    private void filterHouse() {
        GasTurbineLayout.Span f = layout.filterHouse();
        float x0 = 1.0F, x1 = layout.walkwayX() - 0.5F, y0 = layout.ductBottom(), top = h - 1.0F, face = f.u0() + 2.0F;
        cbox(x0, y0, face, x1, top, f.u1(), Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        solidBox(x0, y0, f.u0(), x1, top, f.u1());
        // The hood rows, bottom up: a louvred face, then the hood over it reaching out.
        int rows = Math.max(1, Math.round((top - y0 - 2.0F) / 9.0F));
        float pitch = (top - y0 - 2.0F) / rows;
        for (int i = 0; i < rows; i++) {
            float r0 = y0 + 1.0F + i * pitch, r1 = r0 + pitch;
            cbox(x0 + 1.5F, r0, face - 0.5F, x1 - 1.5F, r1 - 2.0F, face, Paint.VENT, Paint.SHADE, Paint.SHADE, SKIP_POS_U);
            cbox(x0 + 1.5F, r1 - 2.0F, f.u0(), x1 - 1.5F, r1, face, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_U);
        }
        // The frame round the face, the lid, and its underside's edge.
        cbox(x0, y0, f.u0(), x0 + 1.5F, top, face, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_U);
        cbox(x1 - 1.5F, y0, f.u0(), x1, top, face, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_U);
        cbox(x0 + 1.5F, y0, f.u0(), x1 - 1.5F, y0 + 1.0F, face, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_U);
        cbox(x0 - 0.5F, top, f.u0() - 0.5F, x1 + 0.5F, top + 1.0F, f.u1() + 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, 0);
        for (float u = face + PX; u < f.u1() - 4.0F; u += PX) {
            cbox(x0 - 0.75F, y0, u - 0.75F, x0, top, u + 0.75F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
            cbox(x1, y0, u - 0.75F, x1 + 0.75F, top, u + 0.75F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
        }
        // Its legs under the overhang, on base plates, with a cross brace.
        float lu = f.u0() + 2.0F;
        for (float lx : new float[] { x0, x1 - 2.625F }) {
            cbox(lx, BASE, lu, lx + 2.5F, y0, lu + 2.5F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
            cbox(lx - 0.5F, BASE, lu - 0.5F, lx + 3.0F, BASE + 0.75F, lu + 3.0F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        }
        cbox(x0 + 2.5F, y0 - 2.0F, lu + 0.5F, x1 - 2.5F, y0, lu + 2.0F, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
    }

    // The exciter: a small enamel housing on the shaft at the generator's intake end, its sides ribbed for cooling.
    private void exciter() {
        GasTurbineLayout.Span e = layout.exciter();
        float half = Math.max(4.0F, r * 0.55F), top = Math.min(layout.ductBottom() - 1.0F, sy + r * 0.55F);
        cbox(sx - half, BASE, e.u0(), sx + half, top, e.u1(), Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
        cbox(sx - half + 1.0F, top, e.u0() + 0.75F, sx + half - 1.0F, top + 1.0F, e.u1() - 0.75F, Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
        for (float u = e.u0() + 1.5F; u + 0.5F <= e.u1() - 1.0F; u += 2.0F) {
            cbox(sx + half, BASE + 2.0F, u, sx + half + 1.0F, top - 1.5F, u + 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
            cbox(sx - half - 1.0F, BASE + 2.0F, u, sx - half, top - 1.5F, u + 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
        }
        solidBox(sx - half, BASE, e.u0(), sx + half, top + 1.0F, e.u1());
    }

    // The generator: a 16-sided stator with domed end shields on two feet, a cooler on top where the duct leaves room,
    // and the terminal box (FE red) on its front at its foot, reaching out to the walkway.
    private void generator() {
        GasTurbineLayout.Span g = layout.generator();
        float rs = r * 0.96F, e = rs * 0.68F, shield = Math.min(6.0F, g.length() * 0.18F);
        prismU(x(sx), sy, new float[][] { { g.u0(), e }, { g.u0() + shield * 0.5F, e + (rs - e) * 0.7F }, { g.u0() + shield, rs }, { g.u1() - shield, rs },
                { g.u1() - shield * 0.5F, e + (rs - e) * 0.7F }, { g.u1(), e } }, 16, 0.0, Paint.ENAMEL, Paint.EN_PLAIN, Paint.EN_PLAIN, null);
        solidCylinders.add(new float[] { x(sx), sy, rs, g.u0(), g.u1() });
        // Its feet, and the girth bands at the shields.
        for (float u : new float[] { g.u0() + shield, g.u1() - shield - 5.0F }) {
            cbox(sx - rs * 0.8F, BASE, u, sx + rs * 0.8F, sy - rs * 0.55F, u + 5.0F, Paint.PLAIN, Paint.PLAIN, null, SKIP_DOWN);
        }
        band(g.u0() + shield - 0.5F, g.u0() + shield + 0.5F, rs + 0.5F, 16);
        band(g.u1() - shield - 0.5F, g.u1() - shield + 0.5F, rs + 0.5F, 16);
        // The cooler on top, where the duct leaves it room.
        float room = layout.ductBottom() - (sy + rs);
        if (room >= 5.0F) {
            float ch = Math.min(room - 1.0F, 8.0F), c0 = g.u0() + shield + 2.0F, c1 = g.u1() - shield - 2.0F, half = rs * 0.5F;
            cbox(sx - half, sy + rs - 2.0F, c0, sx + half, sy + rs - 2.0F + ch, c1, Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
            for (float u = c0 + 1.5F; u + 0.5F <= c1 - 1.0F; u += 2.0F) {
                cbox(sx + half, sy + rs, u, sx + half + 1.5F, sy + rs - 2.0F + ch - 1.0F, u + 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
                cbox(sx - half - 1.5F, sy + rs, u, sx - half, sy + rs - 2.0F + ch - 1.0F, u + 0.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
            }
        }
        // The terminal box: up from the baseplate on the stator's front, out to the walkway, in the darker red with a
        // raised door panel in the brighter red, a cable gland on its front.
        float tu = layout.terminalU(), bx0 = sx + rs * 0.55F, bx1 = layout.walkwayX() - 0.5F;
        float top = Math.max(BASE + 12.0F, Math.min(sy, BASE + 18.0F));
        cbox(bx0, BASE, tu - 6.0F, bx1, top, tu + 6.0F, Paint.RED_PLAIN, Paint.RED_PLAIN, null, SKIP_DOWN);
        cbox(bx1, BASE + 2.0F, tu - 4.5F, bx1 + 0.4F, top - 2.0F, tu + 4.5F, Paint.RED_PLAIN, Paint.RED_PLAIN, Paint.RED_PLAIN, SKIP_NEG_X);
        cbox(bx0 - 0.5F, top, tu - 6.5F, bx1 + 0.5F, top + 1.0F, tu + 6.5F, Paint.RED_PLAIN, Paint.RED_PLAIN, Paint.RED_PLAIN, 0);
        solidBox(bx0, BASE, tu - 6.0F, bx1, top + 1.0F, tu + 6.0F);
    }

    // A bearing pedestal across the shaft from u0 to u1, with its bearing cap on top and an oil drain down its back.
    private void pedestal(float u0, float u1) {
        float half = Math.max(4.0F, Math.min(r * 0.45F, 10.0F)), sr = layout.shaftRadius(), top = sy + sr + 1.5F;
        cbox(sx - half, BASE, u0, sx + half, top, u1, Paint.PLATE, Paint.PLAIN, null, SKIP_DOWN);
        cbox(sx - half + 1.5F, top, u0 + 0.3F, sx + half - 1.5F, top + 1.5F, u1 - 0.3F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        solidBox(sx - half, BASE, u0, sx + half, top + 1.5F, u1);
    }

    private void pedestals() {
        GasTurbineLayout.Span gap = layout.loadGap();
        pedestal(gap.u0(), gap.u0() + GasTurbineLayout.PEDESTAL);
        pedestal(gap.u1() - GasTurbineLayout.PEDESTAL, gap.u1());
        // The generator's outboard bearing between it and the exciter.
        float u = layout.generator().u0();
        pedestal(u - 2.75F, u - 0.25F);
    }

    // The inlet plenum: an enamel box round the shaft under the filter house; stiffeners up its sides, and the compressor's
    // bellmouth flange on its far face.
    private void plenum() {
        GasTurbineLayout.Span p = layout.plenum();
        float half = Math.min(sx - 1.0F, r * 1.0F), top = layout.ductBottom();
        cbox(sx - half, BASE, p.u0(), sx + half, top, p.u1(), Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
        for (float u : new float[] { p.u0() + 0.5F, p.u1() - 2.0F }) {
            cbox(sx - half - 1.0F, BASE + 2.0F, u, sx - half, top - 1.0F, u + 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
            cbox(sx + half, BASE + 2.0F, u, sx + half + 1.0F, top - 1.0F, u + 1.5F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
        }
        for (float y = BASE + 10.0F; y < top - 6.0F; y += 12.0F) {
            cbox(sx - half - 1.0F, y, p.u0() + 2.0F, sx - half, y + 1.5F, p.u1() - 2.0F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_POS_X);
            cbox(sx + half, y, p.u0() + 2.0F, sx + half + 1.0F, y + 1.5F, p.u1() - 2.0F, Paint.EN_PLAIN, Paint.EN_PLAIN, Paint.EN_PLAIN, SKIP_NEG_X);
        }
        solidBox(sx - half, BASE, p.u0(), sx + half, top + 1.0F, p.u1());
        band(p.u1(), p.u1() + 1.0F, layout.compressorIn() + 1.5F, 16);
    }

    // The compressor: a 16-sided enamel casing narrowing from its inlet to its discharge, a stage joint every few pixels,
    // its horizontal split flange along both sides with bolts on top, and a support at its discharge end.
    private void compressor() {
        GasTurbineLayout.Span c = layout.compressor();
        float rin = layout.compressorIn(), rout = layout.compressorOut();
        prismU(x(sx), sy, new float[][] { { c.u0(), rin }, { c.u1(), rout } }, 16, 0.0, Paint.ENAMEL, Paint.EN_PLAIN, Paint.EN_PLAIN, null);
        solidCylinders.add(new float[] { x(sx), sy, rin, c.u0(), c.u1() });
        int stages = Math.max(3, Math.round(c.length() / 6.0F));
        for (int i = 1; i < stages; i++) {
            float u = c.u0() + c.length() * i / stages, rr = lerp(rin, rout, (u - c.u0()) / c.length());
            band(u - 0.4F, u + 0.4F, rr + 0.8F, 16);
        }
        splitFlange(c.u0() + 1.0F, c.u1() - 1.0F, c.u0(), rin, c.u1(), rout, true);
    }

    // A casing's horizontal split flange along both sides at the shaft's height, from u0 to u1, following its radius
    // (from rA at uA to rB at uB), 2 px deep, bolted on top every 4 px when bolted.
    private void splitFlange(float u0, float u1, float uA, float rA, float uB, float rB, boolean bolted) {
        for (float s0 = u0; s0 < u1 - 0.01F; s0 += 2.0F) {
            float s1 = Math.min(u1, s0 + 2.0F), rr = lerp(rA, rB, Math.max(0.0F, Math.min(1.0F, ((s0 + s1) / 2.0F - uA) / (uB - uA))));
            cbox(sx - rr - 1.5F, sy - 0.75F, s0, sx - rr + 0.5F, sy + 0.75F, s1, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
            cbox(sx + rr - 0.5F, sy - 0.75F, s0, sx + rr + 1.5F, sy + 0.75F, s1, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        }
        if (bolted) {
            for (float u = u0 + 2.0F; u <= u1 - 1.0F; u += 4.0F) {
                float rr = lerp(rA, rB, Math.max(0.0F, Math.min(1.0F, (u - uA) / (uB - uA))));
                bolt(sx - rr - 1.2F, sy + 0.75F, u, 0.8F);
                bolt(sx + rr + 0.4F, sy + 0.75F, u, 0.8F);
            }
        }
    }

    // The combustion section: the compressor discharge casing (steel) with flanges at both ends, ringed by the combustor
    // cans (each a steel can leaning in toward the turbine, its cover flange at the cold end), a safety-yellow fuel
    // manifold ring with a pigtail to every cover, and the fuel module on the front at the baseplate, its feed rising to
    // the ring.
    private void combustion() {
        GasTurbineLayout.Span b = layout.combustor();
        float wrap = layout.combustorRadius(), circle = layout.canCircle(), can = layout.canRadius();
        prismU(x(sx), sy, new float[][] { { b.u0(), layout.compressorOut() }, { b.u0() + 1.5F, wrap }, { b.u1() - 1.0F, wrap },
                { b.u1(), layout.turbineIn() * 0.95F } }, 16, 0.0, Paint.BANDED, Paint.PLAIN, Paint.PLAIN, null);
        band(b.u0() + 1.0F, b.u0() + 2.0F, wrap + 1.0F, 16);
        band(b.u1() - 1.5F, b.u1() - 0.5F, wrap + 1.0F, 16);
        solidCylinders.add(new float[] { x(sx), sy, circle + can, b.u0(), b.u1() });
        int n = layout.canCount();
        float cu0 = b.u0() + 2.0F, cu1 = b.u1() - 1.5F, ring = circle + can + 1.6F, ringU = cu0 - 0.6F;
        float[] prev = null, first = null;
        // The fuel manifold: a round ring, its safety yellow ramped across it as the other round parts are.
        torusU(sx, sy, ringU, ring, 0.55F, 32, 6, Paint.Y_ROUND);
        for (int i = 0; i <= n; i++) {
            double a = 2.0 * Math.PI * i / n + Math.PI / n;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            float[] pt = { sx + c * ring, sy + s * ring, ringU };
            prev = pt;
            if (i == n) {
                break;
            }
            float ra = circle + can * 0.35F, rb = circle - can * 0.35F;
            float[] from = { sx + c * ra, sy + s * ra, cu0 }, to = { sx + c * rb, sy + s * rb, cu1 };
            tube(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), can, PIPE, Paint.BANDED);
            tubeCap(p(from[0], from[1], from[2]), p(to[0], to[1], to[2]), can, PIPE, true, Paint.PLAIN, Paint.SHADE);
            // The cover flange at the cold end, and the pigtail from the ring to its middle.
            float[] f0 = { sx + c * ra, sy + s * ra, cu0 - 0.8F }, f1 = { sx + c * ra, sy + s * ra, cu0 + 0.4F };
            tube(p(f0[0], f0[1], f0[2]), p(f1[0], f1[1], f1[2]), can + 0.7F, PIPE, Paint.BANDED);
            tubeCap(p(f0[0], f0[1], f0[2]), p(f1[0], f1[1], f1[2]), can + 0.7F, PIPE, false, Paint.PLAIN, Paint.SHADE);
            tubeCap(p(f0[0], f0[1], f0[2]), p(f1[0], f1[1], f1[2]), can + 0.7F, PIPE, true, Paint.PLAIN, Paint.SHADE);
            pipe(0.4F, 4, Paint.Y_ROUND, pt, new float[] { f0[0], f0[1], f0[2] - 0.2F });
            if (first == null) {
                first = pt;
            }
        }
        // The fuel module on the front: a steel cabinet on the baseplate with a louvred side, its feed up to the ring.
        float fu = layout.fuelU(), mx0 = layout.walkwayX() - 7.0F, mx1 = layout.walkwayX() - 0.5F, mtop = BASE + Math.max(10.0F, Math.min(16.0F, r * 0.6F));
        cbox(mx0, BASE, fu - 5.0F, mx1, mtop, fu + 5.0F, Paint.PLATE, Paint.PLAIN, null, SKIP_DOWN);
        cbox(mx1, BASE + 2.0F, fu - 3.5F, mx1 + 0.4F, mtop - 2.0F, fu + 3.5F, Paint.VENT, Paint.MID, Paint.SHADE, SKIP_NEG_X);
        solidBox(mx0, BASE, fu - 5.0F, mx1, mtop, fu + 5.0F);
        float fx = mx0 + 2.0F, ringFront = sx + ring * 0.75F;
        float[] lowest = { Math.min(fx, ringFront), sy - ring * 0.66F, ringU };
        pipe(0.6F, 4, Paint.Y_ROUND, new float[] { fx, mtop, fu }, new float[] { fx, mtop + 2.0F, fu }, new float[] { fx, mtop + 2.0F, ringU },
                new float[] { lowest[0], Math.max(mtop + 2.0F, lowest[1]), ringU });
        cbox(fx - 1.0F, mtop, fu - 1.5F, fx + 1.0F, mtop + 1.0F, fu + 1.5F, Paint.RED_PLAIN, Paint.RED_PLAIN, Paint.RED_PLAIN, 0);
    }

    // The turbine: a 16-sided casing flaring from its inlet to its exhaust end, heat-blued, with flanges at both ends and
    // its split flange.
    private void turbine() {
        GasTurbineLayout.Span t = layout.turbine();
        float rin = layout.turbineIn(), rout = layout.turbineOut();
        // Stepped, a stage casing each, so every facet is straight and carries the heat-blue ramp across it; a flange at
        // each step.
        int stages = Math.max(2, Math.round(t.length() / 7.0F));
        float[][] profile = new float[stages * 2][];
        for (int i = 0; i < stages; i++) {
            float rr = lerp(rin, rout, (i + 0.5F) / stages);
            profile[2 * i] = new float[] { t.u0() + t.length() * i / stages, rr };
            profile[2 * i + 1] = new float[] { t.u0() + t.length() * (i + 1) / stages, rr };
        }
        prismU(x(sx), sy, profile, 16, 0.0, Paint.HARDENED, null, null, null);
        solidCylinders.add(new float[] { x(sx), sy, rout, t.u0(), t.u1() });
        band(t.u0(), t.u0() + 1.0F, rin + 1.0F, 16);
        band(t.u1() - 1.0F, t.u1(), rout + 1.0F, 16);
        for (int i = 1; i < stages; i++) {
            float u = t.u0() + t.length() * i / stages;
            band(u - 0.5F, u + 0.5F, lerp(rin, rout, (float) i / stages) + 0.9F, 16);
        }
        splitFlange(t.u0() + 1.0F, t.u1() - 1.0F, t.u0(), rin, t.u1(), rout, true);
    }

    // The exhaust diffuser: a steel cone widening from the turbine into the collector, two stiffener rings round it, on
    // a pair of support legs at the turbine's exhaust frame.
    private void diffuser() {
        GasTurbineLayout.Span d = layout.diffuser();
        float rin = layout.turbineOut(), rout = Math.min(layout.maxRadius(), rin * 1.12F);
        prismU(x(sx), sy, new float[][] { { d.u0(), rin }, { d.u1(), rout } }, 16, 0.0, Paint.BANDED, Paint.PLAIN, Paint.PLAIN, null);
        solidCylinders.add(new float[] { x(sx), sy, rout, d.u0(), d.u1() });
        for (float t : new float[] { 0.35F, 0.7F }) {
            float u = lerp(d.u0(), d.u1(), t);
            band(u - 0.5F, u + 0.5F, lerp(rin, rout, t) + 0.8F, 16);
        }
        // The exhaust frame's legs.
        float lu = d.u0() + 1.0F, spread = rin * 0.6F, foot = sy - rin * 0.75F;
        for (float lx : new float[] { sx - spread, sx + spread - 2.5F }) {
            cbox(lx, BASE, lu, lx + 2.5F, foot, lu + 2.5F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
            cbox(lx - 0.75F, BASE, lu - 0.75F, lx + 3.25F, BASE + 0.75F, lu + 3.25F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        }
    }

    // The exhaust collector at the exhaust end: a plated steel box across the whole end (the walkway stops at it), its
    // end face a flanged frame round the dark exhaust opening the Hot Exhaust Gas leaves by, and corner angles.
    private void collector() {
        GasTurbineLayout.Span c = layout.collector();
        float x0 = 1.0F, x1 = w - 1.0F, top = h - 1.0F, end = l - 1.5F;
        cbox(x0, BASE, c.u0(), x1, top, end, Paint.PLATE, Paint.PLAIN, null, SKIP_DOWN | SKIP_POS_U);
        solidBox(x0, 0.0F, c.u0(), x1, top, l);
        cbox(x0 + 0.5F, 0.0F, c.u0(), x1 - 0.5F, BASE, l - 0.5F, Paint.STRAP, Paint.DECK, Paint.FOOTING, SKIP_UP);
        // The end face: the opening, and the flange round it.
        float ox0 = w * 0.22F, ox1 = w - w * 0.22F, oy0 = Math.max(BASE + 2.0F, h * 0.2F), oy1 = h * 0.78F;
        cbox(ox0, oy0, end - 0.5F, ox1, oy1, end, Paint.DEEP_PLAIN, Paint.DEEP_PLAIN, Paint.DEEP_PLAIN, SKIP_NEG_U);
        cbox(x0, BASE, end, x1, oy0, l, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(x0, oy1, end, x1, top, l, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(x0, oy0, end, ox0, oy1, l, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        cbox(ox1, oy0, end, x1, oy1, l, Paint.PLAIN, Paint.MID, Paint.SHADE, 0);
        // Stiffener angles up the collector's sides and over its top.
        float mid = c.middle();
        cbox(x0 - 0.75F, BASE, mid - 0.75F, x0, top, mid + 0.75F, Paint.MID, Paint.MID, Paint.SHADE, SKIP_POS_X);
        cbox(x1, BASE, mid - 0.75F, x1 + 0.75F, top, mid + 0.75F, Paint.MID, Paint.MID, Paint.SHADE, SKIP_NEG_X);
        cbox(x0, top, mid - 0.75F, x1, top + 0.75F, mid + 0.75F, Paint.MID, Paint.MID, Paint.SHADE, SKIP_DOWN);
    }

    // The lube oil module on the back, where a wide, low array leaves the skid room beside the machine: an enamel
    // cabinet along the generator with a louvred end, its reservoir tank on top on two saddles, two pumps standing on it,
    // and the oil lines across to the pedestals.
    private void auxiliaries() {
        float room = sx - r * 1.05F - 2.5F;
        if (room < 10.0F) {
            return;
        }
        GasTurbineLayout.Span g = layout.generator();
        float x0 = 1.5F, x1 = x0 + Math.min(room - 1.0F, 22.0F), u0 = g.u0() + 2.0F, u1 = layout.loadGap().u1() - 1.0F;
        float top = BASE + Math.min(14.0F, Math.max(9.0F, h * 0.25F));
        cbox(x0, BASE, u0, x1, top, u1, Paint.EN_PLAIN, Paint.EN_PLAIN, null, SKIP_DOWN);
        cbox(x0 + 1.5F, BASE + 2.0F, u0 - 0.4F, x1 - 1.5F, top - 2.0F, u0, Paint.VENT, Paint.SHADE, Paint.SHADE, SKIP_POS_U);
        solidBox(x0, BASE, u0, x1, top, u1);
        float tr = Math.min((x1 - x0) * 0.3F, 6.0F), tx = (x0 + x1) / 2.0F, ty = top + 1.5F + tr;
        float t0 = u0 + 2.0F, t1 = u0 + (u1 - u0) * 0.6F;
        prismU(x(tx), ty, new float[][] { { t0, tr * 0.6F }, { t0 + 1.5F, tr }, { t1 - 1.5F, tr }, { t1, tr * 0.6F } }, 12, 0.0, Paint.ENAMEL, Paint.EN_PLAIN,
                Paint.EN_PLAIN, null);
        for (float su : new float[] { t0 + 3.0F, t1 - 4.5F }) {
            cbox(tx - tr * 0.7F, top, su, tx + tr * 0.7F, ty - tr * 0.6F, su + 1.5F, Paint.PLAIN, Paint.MID, null, SKIP_DOWN);
        }
        float pr = Math.max(1.5F, tr * 0.45F);
        for (float pu : new float[] { t1 + pr + 2.0F, t1 + 3.0F * pr + 4.0F }) {
            if (pu + pr < u1 - 1.0F) {
                prismY(x(tx), pu, top, top + pr * 3.0F, pr, Paint.BANDED, Paint.PLAIN);
                prismY(x(tx), pu, top + pr * 3.0F, top + pr * 3.0F + 1.5F, pr * 0.7F, Paint.BANDED, Paint.MID);
            }
        }
        // The oil lines across the skid to the load-coupling pedestals.
        float lineY = BASE + 1.2F, pu = layout.loadGap().u0() + 1.2F;
        pipe(0.6F, 4, Paint.BANDED, new float[] { x1, lineY, Math.min(pu, u1 - 1.0F) }, new float[] { sx - 4.0F, lineY, Math.min(pu, u1 - 1.0F) });
    }

    // --- The turning parts ---

    // The load coupling at u: a 12-sided disc pair with six bolt heads on each face.
    private void coupling(float x, float u, float sr) {
        float cr = Math.max(4.0F, sr * 2.0F), c0 = u - 1.5F, c1 = u + 1.5F;
        prismU(x, sy, new float[][] { { c0, cr }, { u - 0.25F, cr } }, 12, 0.0, Paint.BANDED, Paint.PLAIN, Paint.SHADE, null);
        prismU(x, sy, new float[][] { { u + 0.25F, cr }, { c1, cr } }, 12, 0.0, Paint.BANDED, Paint.PLAIN, Paint.SHADE, null);
        prismU(x, sy, new float[][] { { u - 0.25F, cr - 1.2F }, { u + 0.25F, cr - 1.2F } }, 12, 0.0, Paint.BANDED, null, null, null);
        for (int b = 0; b < 6; b++) {
            double a = 2.0 * Math.PI * (b + 0.5) / 6.0;
            float bx = x + (float) Math.cos(a) * (cr - 1.8F), by = sy + (float) Math.sin(a) * (cr - 1.8F);
            box(bx - 0.5F, by - 0.5F, c0 - 0.6F, bx + 0.5F, by + 0.5F, c0, Paint.RIVET, Paint.RIVET, Paint.RIVET, SKIP_POS_U);
            box(bx - 0.5F, by - 0.5F, c1, bx + 0.5F, by + 0.5F, c1 + 0.6F, Paint.RIVET, Paint.RIVET, Paint.RIVET, SKIP_NEG_U);
        }
    }
}
