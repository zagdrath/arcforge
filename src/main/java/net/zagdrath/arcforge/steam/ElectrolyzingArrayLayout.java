/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import org.jspecify.annotations.Nullable;

// Where the parts of a formed Electrolyzing Array's model go (ElectrolyzingArrayMesh): one solid machine filling its
// 48 x 48 x 48 px cube, as Mekanism's large machines and Immersive Engineering's multiblocks are built: its depth from
// stepped tiers, recesses and parts set into it, never from parts standing apart with empty space between them.
// In the model's frame (see ModelFrame): x across (0 to 48), y up, u from the back (0) to the front (48, the side the
// structure faces). Seen from in front, +x is on the viewer's right.
//
// - The plinth over the whole footprint, 1 px in from the cube's faces, on a toe. The three low bays (Input on the left,
//   Energy at the back, Output at the front) sit on its faces, their flanges standing out to the cube's face.
// - Above it the body, 2 px in from the cube's faces, in two rows:
//   - at the front, the cell stack across the whole width: an end plate at each side, three ribs splitting it into
//     four cell groups, a recessed inspection window in the middle of its front; on its top, the terminal box with two
//     copper busbars through it on porcelain bushings;
//   - at the back, the hydrogen holder (left, the tallest), the secondary gas's holder (oxygen, Chlorine or Fluorine;
//     middle) and the rectifier cabinet (right, louvres down its outer side, a status screen on its front above the
//     stack). Each holder has a marker band in its gas's tint near its top, a sight strip down its back, and a cap with
//     its gas bay on top.
public final class ElectrolyzingArrayLayout {
    public static final float SIZE = 48.0F;
    // The toe, the plinth (1 px in) and the body (2 px in from the cube's faces).
    public static final float TOE_TOP = 2.0F, PLINTH_TOP = 14.0F, PLINTH_IN = 1.0F, BODY_IN = 2.0F;
    // The cell stack: from the holders' fronts to the front, its top, the end plates' width, the ribs' left edges.
    public static final float STACK_U0 = 16.0F, STACK_TOP = 38.0F, END_PLATE = 2.0F, RIB = 1.5F;
    public static final float[] RIBS = { 12.0F, 23.25F, 34.5F };
    // The inspection window: its opening (x, y), the cavity's back and the glass (u), its frame's width.
    public static final float WINDOW_X0 = 18.0F, WINDOW_X1 = 30.0F, WINDOW_Y0 = 18.0F, WINDOW_Y1 = 34.0F, WINDOW_BACK = 44.0F,
            WINDOW_GLASS = 45.8F, WINDOW_FRAME = 1.5F;
    // The holders (x from, to; top; the cap's top) and the rectifier, all from u BODY_IN to STACK_U0.
    public static final float H2_X0 = 2.0F, H2_X1 = 15.0F, H2_TOP = 45.0F, H2_CAP = 47.0F;
    public static final float O2_X0 = 17.0F, O2_X1 = 31.0F, O2_TOP = 43.0F, O2_CAP = 45.0F;
    public static final float CABINET_X0 = 33.0F, CABINET_X1 = 46.0F, CABINET_TOP = 46.0F;
    // The marker bands (y from, to), the sight strips down the holders' backs (half-width, y from, to; the slab the
    // opening is cut through, the glass in it).
    public static final float MARK0 = 40.0F, MARK1 = 42.5F;
    public static final float GLASS_HALF = 2.0F, STRIP_Y0 = 18.0F, STRIP_Y1 = 37.0F, STRIP_BACK = 3.5F, STRIP_GLASS = 2.3F;
    // The rectifier's status screen, on its front above the stack.
    public static final float SCREEN_X0 = 35.5F, SCREEN_X1 = 43.5F, SCREEN_Y0 = 40.0F, SCREEN_Y1 = 45.0F;

    public static float h2X() {
        return (H2_X0 + H2_X1) / 2.0F;
    }

    public static float o2X() {
        return (O2_X0 + O2_X1) / 2.0F;
    }

    private ElectrolyzingArrayLayout() {}

    // The part of the model in each block (x, y, u in the frame), for Jade.
    public enum Part {
        PLINTH("plinth"), CELL_STACK("cell_stack"), WINDOW("window"), BUSBARS("busbars"), HYDROGEN_SEPARATOR("hydrogen_separator"),
        SECONDARY_SEPARATOR("secondary_separator"), RECTIFIER("rectifier");

        public final String name;

        Part(String name) {
            this.name = name;
        }

        public String translationKey() {
            return "jade.arcforge.electrolyzing_array.part." + name;
        }
    }

    // The bays: the block (x, y, u), the face (as a normal in the frame) and the one mode a port there may have (the
    // SideMode's name). Ports go only here; a new array gets one in every bay.
    public enum Spot {
        NONE(-1, -1, -1, 0, 0, 0, null, "none"),
        INLET(0, 0, 1, -1, 0, 0, "INPUT", "inlet"),
        TERMINALS(2, 0, 0, 0, 0, -1, "ENERGY", "terminals"),
        HYDROGEN_HEAD(0, 2, 0, 0, 1, 0, "HYDROGEN", "hydrogen_head"),
        SECONDARY_HEAD(1, 2, 0, 0, 1, 0, "OXYGEN", "secondary_head"),
        DRAIN(1, 0, 2, 0, 0, 1, "OUTPUT", "drain");

        public final int x, y, u, nx, ny, nu;
        public final @Nullable String mode;
        public final String name;

        Spot(int x, int y, int u, int nx, int ny, int nu, @Nullable String mode, String name) {
            this.x = x;
            this.y = y;
            this.u = u;
            this.nx = nx;
            this.ny = ny;
            this.nu = nu;
            this.mode = mode;
            this.name = name;
        }

        public String translationKey() {
            return "jade.arcforge.electrolyzing_array.spot." + name;
        }
    }

    public static Part partAt(int x, int y, int u) {
        if (y == 0) {
            return Part.PLINTH;
        }
        if (u == 0) {
            return x == 0 ? Part.HYDROGEN_SEPARATOR : x == 1 ? Part.SECONDARY_SEPARATOR : Part.RECTIFIER;
        }
        if (y == 2) {
            return Part.BUSBARS;
        }
        return u == 2 && x == 1 ? Part.WINDOW : Part.CELL_STACK;
    }

    // The bay on this face of the block (x, y, u), or NONE.
    public static Spot spotAt(int x, int y, int u, int nx, int ny, int nu) {
        for (Spot spot : Spot.values()) {
            if (spot != Spot.NONE && spot.x == x && spot.y == y && spot.u == u && spot.nx == nx && spot.ny == ny && spot.nu == nu) {
                return spot;
            }
        }
        return Spot.NONE;
    }

    // The bay on any face of the block (x, y, u), or NONE (Jade names it when looking at the block).
    public static Spot spotAt(int x, int y, int u) {
        for (Spot spot : Spot.values()) {
            if (spot != Spot.NONE && spot.x == x && spot.y == y && spot.u == u) {
                return spot;
            }
        }
        return Spot.NONE;
    }
}
