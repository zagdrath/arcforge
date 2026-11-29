/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import static net.zagdrath.arcforge.steam.ElectrolyzingArrayLayout.*;

import java.util.List;

import org.jspecify.annotations.Nullable;

// A formed Electrolyzing Array as one solid machine filling its cube (see ElectrolyzingArrayLayout), a fixed 48 px cube on
// the sheet block/electrolyzing_array/electrolyzer: a large model (docs/TEXTURE_STYLE.md, "Electrolyzing Array model")
// built as Mekanism's large machines and Immersive Engineering's multiblocks are: big plain stepped volumes (the plinth,
// the cell stack, the two holders, the rectifier) set against each other, and a handful of focal details (the window,
// the copper busbars, the marker bands, the sight strips, the screen).
//
// Every face is plated in grain at 1:1 (docs/TEXTURE_STYLE.md, "Large model texturing"): no flat colours.
// - Machine steel, plain: the plinth (a deck top), the stack's cell groups, the holders; riveted: the stack's end plates.
// - Generator steel: the rectifier cabinet and the terminal box. FE red: the terminal box's band and the Energy bay's
//   panel. Copper: the busbars. Porcelain: their bushings.
// - The hydrogen holder's marker band in hydrogen's pale blue; the other holder's in the neutral marker grey, drawn apart
//   (buildMarker) so the renderer tints it with the gas it holds.
// - Glass: the window and the sight strips, laid at 1:1; behind them the renderer draws the electrolyte in the input's
//   colour and, while it runs, bubbles (buildBubbles).
// - Glow (buildGlow, full-bright while it runs): the rectifier's status screen alone.
//
// Built straight in the model's frame (x across, y up, u from the back to the front), turned to the structure's facing by
// ModelMesh's alongX and flip (see ModelFrame.toward).
public final class ElectrolyzingArrayMesh extends ModelMesh {
    public static final int SHEET_W = 128, SHEET_H = 960;
    // How many frames the bubbles' rise loops over (see buildBubbles).
    public static final int BUBBLE_FRAMES = 16;
    private static final float S = SIZE, P = PLINTH_IN, B = BODY_IN;

    public ElectrolyzingArrayMesh(boolean alongX, boolean flip) {
        super(alongX, flip, SIZE, SIZE, 0.0F, 0.0F, SHEET_W, SHEET_H);
        this.modules = true;
    }

    // The still parts and, at each bay, the nozzle of its port or its blind flange (ports in the model's frame):
    // {solid, cutout}.
    public float[][] buildStatic(List<Port> ports) {
        startStatic();
        plinth();
        stack();
        busbars();
        holder(H2_X0, H2_X1, H2_TOP, H2_CAP, Paint.H2_PLAIN);
        holder(O2_X0, O2_X1, O2_TOP, O2_CAP, null);
        rectifier();
        for (Spot spot : Spot.values()) {
            if (spot == Spot.NONE) {
                continue;
            }
            Port fitted = null;
            for (Port port : ports) {
                if (port.x() == spot.x && port.y() == spot.y && port.u() == spot.u && port.nx() == spot.nx && port.ny() == spot.ny
                        && port.nu() == spot.nu) {
                    fitted = port;
                }
            }
            if (fitted != null) {
                nozzle(fitted);
            } else {
                blindFlange(spot);
            }
        }
        return new float[][] { solid.toArray(), cutout.toArray() };
    }

    // What glows while it runs: the rectifier's status screen.
    public float[] buildGlow() {
        startStatic();
        glowing = true;
        face(new float[] { SCREEN_X0, SCREEN_Y0, STACK_U0 + 0.65F }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, SCREEN_X1 - SCREEN_X0,
                SCREEN_Y1 - SCREEN_Y0, Paint.M_SCREEN, false);
        glowing = false;
        return glow.toArray();
    }

    // The secondary holder's marker band alone, in the neutral marker grey, for the renderer to tint with its gas.
    public float[] buildMarker() {
        startStatic();
        band(O2_X0, O2_X1, Paint.MK_PLAIN);
        return solid.toArray();
    }

    // Bubbles rising through the window and the two sight strips at frame (0 to BUBBLE_FRAMES - 1) of their loop, up to
    // the electrolyte's level in each (window, hydrogen, secondary: 0-1): 1 px squares facing out, in the bubble's white.
    public float[] buildBubbles(int frame, float windowLevel, float hydrogenLevel, float secondaryLevel) {
        startStatic();
        float t = Math.floorMod(frame, BUBBLE_FRAMES) / (float) BUBBLE_FRAMES;
        bubbles(WINDOW_X0 + 0.5F, WINDOW_X1 - 1.5F, WINDOW_Y0, WINDOW_Y0 + (WINDOW_Y1 - WINDOW_Y0) * windowLevel, WINDOW_GLASS - 0.3F, false, 9, t,
                11L);
        float strip = STRIP_GLASS + 0.3F;
        bubbles(h2X() - GLASS_HALF + 0.5F, h2X() + GLASS_HALF - 1.5F, STRIP_Y0, STRIP_Y0 + (STRIP_Y1 - STRIP_Y0) * hydrogenLevel, strip, true, 4, t,
                23L);
        bubbles(o2X() - GLASS_HALF + 0.5F, o2X() + GLASS_HALF - 1.5F, STRIP_Y0, STRIP_Y0 + (STRIP_Y1 - STRIP_Y0) * secondaryLevel, strip, true, 3,
                t, 37L);
        return solid.toArray();
    }

    // The electrolyte behind the window and the sight strips at these levels (0-1), as boxes in blocks from the
    // structure's minimum corner {x0, y0, z0, x1, y1, z1} (turned with the model), for the renderer's fluid.
    public float[][] liquidBoxes(float windowLevel, float hydrogenLevel, float secondaryLevel) {
        float s0 = STRIP_GLASS + 0.1F, s1 = STRIP_BACK - 0.05F;
        return new float[][] {
                out(WINDOW_X0, WINDOW_Y0, WINDOW_BACK + 0.05F, WINDOW_X1, WINDOW_Y0 + (WINDOW_Y1 - WINDOW_Y0) * windowLevel, WINDOW_GLASS - 0.1F),
                out(h2X() - GLASS_HALF, STRIP_Y0, s0, h2X() + GLASS_HALF, STRIP_Y0 + (STRIP_Y1 - STRIP_Y0) * hydrogenLevel, s1),
                out(o2X() - GLASS_HALF, STRIP_Y0, s0, o2X() + GLASS_HALF, STRIP_Y0 + (STRIP_Y1 - STRIP_Y0) * secondaryLevel, s1) };
    }

    // Where a vent's wisp leaves a holder's cap (the hydrogen's, else the secondary's), in the model's frame (px).
    public static float[] ventPoint(boolean hydrogen) {
        float u = (B + STACK_U0) / 2.0F;
        return hydrogen ? new float[] { h2X(), H2_CAP + 0.5F, u } : new float[] { o2X(), O2_CAP + 0.5F, u };
    }

    // A box in the frame (px, any two corners) in the output's frame (blocks from the minimum corner, turned as quad turns).
    private float[] out(float x0, float y0, float u0, float x1, float y1, float u1) {
        float[] a = point(x0, y0, u0), b = point(x1, y1, u1);
        return new float[] { Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]), Math.max(a[0], b[0]), Math.max(a[1], b[1]),
                Math.max(a[2], b[2]) };
    }

    private float[] point(float x, float y, float u) {
        float[] axis = axis(x, y, u, 0, 0, 0);
        return new float[] { axis[0], axis[1], axis[2] };
    }

    // A solid box that also stops nozzles (see ray).
    private void solidBox(float x0, float y0, float u0, float x1, float y1, float u1, Paint sides, @Nullable Paint top, int skip) {
        box(x0, y0, u0, x1, y1, u1, sides, top, null, skip);
        solidBoxes.add(new float[] { x0, y0, u0, x1, y1, u1 });
    }

    // A slab from u0 to u1 over x0-x1, y0-y1 with a rectangular opening (ox0-ox1, oy0-oy1) through it: four boxes, so the
    // opening's walls are the boxes' inner faces. Its lower boxes skip their bottoms (it stands on something).
    private void slabWithOpening(float x0, float y0, float x1, float y1, float u0, float u1, float ox0, float oy0, float ox1, float oy1,
            Paint paint) {
        slabWithOpening(x0, y0, x1, y1, u0, u1, ox0, oy0, ox1, oy1, paint, SKIP_DOWN);
    }

    // As above, lowerSkip on its three lower boxes: 0 when the slab stands proud of what it sits on, so its bottom shows.
    private void slabWithOpening(float x0, float y0, float x1, float y1, float u0, float u1, float ox0, float oy0, float ox1, float oy1,
            Paint paint, int lowerSkip) {
        solidBox(x0, y0, u0, ox0, y1, u1, paint, null, lowerSkip);
        solidBox(ox1, y0, u0, x1, y1, u1, paint, null, lowerSkip);
        solidBox(ox0, y0, u0, ox1, oy0, u1, paint, null, lowerSkip);
        solidBox(ox0, oy1, u0, ox1, y1, u1, paint, null, 0);
    }

    // --- The plinth: on a toe, over the whole footprint; an access panel on its front, the Energy bay's red panel ---

    private void plinth() {
        box(3.0F, 0.0F, 3.0F, S - 3.0F, TOE_TOP, S - 3.0F, Paint.PLAIN, null, null, SKIP_DOWN | SKIP_UP);
        solidBox(P, TOE_TOP, P, S - P, PLINTH_TOP, S - P, Paint.PLAIN, Paint.DECK, 0);
        // A raised access panel on the front, right of the drain bay.
        box(34.0F, 4.0F, S - P, 44.0F, 12.0F, S - P + 0.4F, Paint.PLAIN, null, null, SKIP_NEG_U);
        // The Energy bay's terminal panel on the back, in FE red.
        box(34.5F, 3.0F, P - 0.25F, 45.5F, 13.0F, P, Paint.FE_PLAIN, null, null, SKIP_POS_U);
    }

    // --- The cell stack: end plates, cell groups and ribs, the recessed window ---

    private void stack() {
        float u0 = STACK_U0, u1 = S - B, top = STACK_TOP, f = WINDOW_FRAME;
        // The body behind the window's cavity, and the front slab round the window's frame.
        solidBox(B + END_PLATE, PLINTH_TOP, u0, S - B - END_PLATE, top, WINDOW_BACK, Paint.PLAIN, Paint.PLAIN, SKIP_DOWN);
        slabWithOpening(B + END_PLATE, PLINTH_TOP, S - B - END_PLATE, top, WINDOW_BACK, u1, WINDOW_X0 - f, WINDOW_Y0 - f, WINDOW_X1 + f,
                WINDOW_Y1 + f, Paint.PLAIN);
        // The window's frame, standing half a pixel proud (its bottom drawn: it shows from below); the cavity's dark
        // back; the glass.
        slabWithOpening(WINDOW_X0 - f, WINDOW_Y0 - f, WINDOW_X1 + f, WINDOW_Y1 + f, WINDOW_BACK, u1 + 0.5F, WINDOW_X0, WINDOW_Y0, WINDOW_X1,
                WINDOW_Y1, Paint.PLAIN, 0);
        face(new float[] { WINDOW_X0, WINDOW_Y0, WINDOW_BACK + 0.02F }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, WINDOW_X1 - WINDOW_X0,
                WINDOW_Y1 - WINDOW_Y0, Paint.SOOT_PLAIN, false);
        face(new float[] { WINDOW_X0, WINDOW_Y0, WINDOW_GLASS }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, WINDOW_X1 - WINDOW_X0,
                WINDOW_Y1 - WINDOW_Y0, Paint.GLASS, true);
        // The end plates, riveted, a pixel proud of the cell groups on the front and the top.
        solidBox(B, PLINTH_TOP, u0, B + END_PLATE, top + 1.0F, u1 + 1.0F, Paint.PLATE, Paint.PLAIN, SKIP_DOWN);
        solidBox(S - B - END_PLATE, PLINTH_TOP, u0, S - B, top + 1.0F, u1 + 1.0F, Paint.PLATE, Paint.PLAIN, SKIP_DOWN);
        // The ribs between the cell groups, half a pixel proud; the middle one split round the window's frame.
        for (float rx : RIBS) {
            if (rx + RIB > WINDOW_X0 - f && rx < WINDOW_X1 + f) {
                box(rx, PLINTH_TOP, u1 - 1.0F, rx + RIB, WINDOW_Y0 - f, u1 + 0.5F, Paint.GEN_PLAIN, null, null, SKIP_DOWN | SKIP_NEG_U);
                box(rx, WINDOW_Y1 + f, u0, rx + RIB, top + 0.5F, u1 + 0.5F, Paint.GEN_PLAIN, null, null, SKIP_DOWN);
            } else {
                box(rx, PLINTH_TOP, u0, rx + RIB, top + 0.5F, u1 + 0.5F, Paint.GEN_PLAIN, null, null, SKIP_DOWN);
            }
        }
    }

    // --- The busbars on the stack's top: two copper bars across on porcelain bushings, through the terminal box ---

    private void busbars() {
        float top = STACK_TOP;
        for (float bu : new float[] { 24.0F, 38.0F }) {
            box(7.0F, top + 1.0F, bu - 1.0F, S - 7.0F, top + 2.5F, bu + 1.0F, Paint.CU_PLAIN, null, null, SKIP_NEG_X | SKIP_POS_X);
            for (float bx : new float[] { B + END_PLATE + 1.0F, S - B - END_PLATE - 4.0F }) {
                box(bx, top, bu - 1.5F, bx + 3.0F, top + 3.0F, bu + 1.5F, Paint.PO_PLAIN, null, null, SKIP_DOWN);
            }
        }
        // The terminal box between them, generator steel with an FE red band round its top.
        float x0 = 19.0F, x1 = 29.0F, ua = 21.0F, ub = 41.0F;
        solidBox(x0, top, ua, x1, top + 4.0F, ub, Paint.GEN_PLATE, Paint.GEN_PLAIN, SKIP_DOWN);
        // Its underside drawn: the band stands 0.3 px proud of the box, and the gap shows from below.
        box(x0 - 0.3F, top + 4.0F, ua - 0.3F, x1 + 0.3F, top + 5.0F, ub + 0.3F, Paint.FE_PLAIN, null, null, 0);
        box(x0 + 1.0F, top + 5.0F, ua + 1.0F, x1 - 1.0F, top + 5.5F, ub - 1.0F, Paint.GEN_PLAIN, null, null, SKIP_DOWN);
    }

    // --- A gas holder at the back: its body, the cap the gas bay sits on, its marker band, the sight strip down its back ---

    private void holder(float x0, float x1, float top, float cap, @Nullable Paint marker) {
        float cx = (x0 + x1) / 2.0F;
        // The body behind the sight strip, and the back slab the strip's opening is cut through.
        solidBox(x0, PLINTH_TOP, STRIP_BACK, x1, top, STACK_U0, Paint.PLAIN, Paint.PLAIN, SKIP_DOWN);
        slabWithOpening(x0, PLINTH_TOP, x1, top, B, STRIP_BACK, cx - GLASS_HALF, STRIP_Y0, cx + GLASS_HALF, STRIP_Y1, Paint.PLAIN);
        // The strip's housing, a pixel proud of the back; its cavity's dark back; the glass.
        box(cx - GLASS_HALF - 1.0F, STRIP_Y0 - 1.0F, B - 0.8F, cx + GLASS_HALF + 1.0F, STRIP_Y0, B, Paint.PLAIN, null, null, SKIP_POS_U);
        box(cx - GLASS_HALF - 1.0F, STRIP_Y1, B - 0.8F, cx + GLASS_HALF + 1.0F, STRIP_Y1 + 1.0F, B, Paint.PLAIN, null, null, SKIP_POS_U);
        box(cx - GLASS_HALF - 1.0F, STRIP_Y0, B - 0.8F, cx - GLASS_HALF, STRIP_Y1, B, Paint.PLAIN, null, null, SKIP_POS_U | SKIP_UP | SKIP_DOWN);
        box(cx + GLASS_HALF, STRIP_Y0, B - 0.8F, cx + GLASS_HALF + 1.0F, STRIP_Y1, B, Paint.PLAIN, null, null, SKIP_POS_U | SKIP_UP | SKIP_DOWN);
        face(new float[] { cx + GLASS_HALF, STRIP_Y0, STRIP_BACK - 0.02F }, new float[] { -1, 0, 0 }, new float[] { 0, 1, 0 }, 2.0F * GLASS_HALF,
                STRIP_Y1 - STRIP_Y0, Paint.SOOT_PLAIN, false);
        face(new float[] { cx + GLASS_HALF, STRIP_Y0, STRIP_GLASS }, new float[] { -1, 0, 0 }, new float[] { 0, 1, 0 }, 2.0F * GLASS_HALF,
                STRIP_Y1 - STRIP_Y0, Paint.GLASS, true);
        // The cap: a stepped tier the gas bay's flange sits on.
        solidBox(x0 + 1.5F, top, B + 1.5F, x1 - 1.5F, cap, STACK_U0 - 1.5F, Paint.PLAIN, Paint.PLAIN, SKIP_DOWN);
        if (marker != null) {
            band(x0, x1, marker);
        }
    }

    // A holder's marker band: half a pixel proud of its body all round.
    private void band(float x0, float x1, Paint paint) {
        box(x0 - 0.5F, MARK0, B - 0.5F, x1 + 0.5F, MARK1, STACK_U0 + 0.5F, paint, null, null, 0);
    }

    // --- The rectifier cabinet: louvres down its outer side, the status screen on its front, a stepped top ---

    private void rectifier() {
        float u0 = B, u1 = STACK_U0;
        solidBox(CABINET_X0, PLINTH_TOP, u0, CABINET_X1, CABINET_TOP, u1, Paint.GEN_PLATE, Paint.GEN_PLAIN, SKIP_DOWN);
        box(CABINET_X0 + 1.5F, CABINET_TOP, u0 + 1.5F, CABINET_X1 - 1.5F, CABINET_TOP + 1.0F, u1 - 1.5F, Paint.GEN_PLAIN, null, null, SKIP_DOWN);
        for (float y = 18.0F; y < 42.0F; y += 3.0F) {
            box(CABINET_X1, y, u0 + 3.0F, CABINET_X1 + 0.6F, y + 1.5F, u1 - 3.0F, Paint.GEN_PLAIN, null, null, SKIP_NEG_X);
        }
        // The screen's bezel and its dark face (lit by buildGlow while it runs).
        box(SCREEN_X0 - 1.0F, SCREEN_Y0 - 1.0F, u1, SCREEN_X1 + 1.0F, SCREEN_Y1 + 1.0F, u1 + 0.6F, Paint.GEN_PLAIN, null, null, SKIP_NEG_U);
        face(new float[] { SCREEN_X0, SCREEN_Y0, u1 + 0.62F }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, SCREEN_X1 - SCREEN_X0,
                SCREEN_Y1 - SCREEN_Y0, Paint.SOOT_PLAIN, false);
    }

    // --- A bay without a port: its bare blind flange on the model, where the port's collar would meet it ---

    private void blindFlange(Spot spot) {
        float[] n = { spot.nx, spot.ny, spot.nu };
        float[] centre = { (spot.x + 0.5F + spot.nx * 0.5F) * PX, (spot.y + 0.5F + spot.ny * 0.5F) * PX, (spot.u + 0.5F + spot.nu * 0.5F) * PX };
        float[] in = { -n[0], -n[1], -n[2] };
        float depth = ray(centre, in);
        if (depth < 0.0F) {
            return;
        }
        float h = 4.0F, thick = Math.min(1.0F, depth);
        if (thick < 0.3F) {
            return;
        }
        float[] surface = { centre[0] + in[0] * depth, centre[1] + in[1] * depth, centre[2] + in[2] * depth };
        float[] min = new float[3], max = new float[3];
        for (int k = 0; k < 3; k++) {
            if (n[k] != 0) {
                min[k] = Math.min(surface[k], surface[k] + n[k] * thick);
                max[k] = Math.max(surface[k], surface[k] + n[k] * thick);
            } else {
                min[k] = surface[k] - h;
                max[k] = surface[k] + h;
            }
        }
        box(min[0], min[1], min[2], max[0], max[1], max[2], Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
    }

    // count 1 px bubbles from x0 to x1 rising from y0 to y1 at u (facing +u, or -u on the back), at t (0-1) through
    // their loop.
    private void bubbles(float x0, float x1, float y0, float y1, float u, boolean back, int count, float t, long seed) {
        if (y1 - y0 < 1.5F) {
            return;
        }
        long state = seed;
        for (int i = 0; i < count; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            float bx = x0 + ((state >>> 33) % 1000) / 1000.0F * Math.max(0.0F, x1 - x0);
            float phase = ((state >>> 13) % 1000) / 1000.0F;
            float rise = (phase + t) % 1.0F;
            float by = y0 + rise * (y1 - y0 - 1.0F);
            if (back) {
                face(new float[] { bx + 1.0F, by, u }, new float[] { -1, 0, 0 }, new float[] { 0, 1, 0 }, 1.0F, 1.0F, Paint.BUBBLE, false);
            } else {
                face(new float[] { bx, by, u }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, 1.0F, 1.0F, Paint.BUBBLE, false);
            }
        }
    }
}
