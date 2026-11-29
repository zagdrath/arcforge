/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import org.jspecify.annotations.Nullable;

// Where the parts of a formed Arcforge Furnace Array's model go (ArcforgeFurnaceArrayMesh): one compact electric arc
// furnace, a fixed 48 x 48 x 48 px, built of boxes in Immersive Engineering's and Mekanism's manner. In the model's frame
// (see ModelFrame): x across (0 to 48), y up, u from the back (0) to the front (48, the side the structure faces). Seen
// from in front, +x is on the viewer's right: the tapping side (+x) is to their right, the oxygen side (-x) to their left.
//
// - A plinth with corner feet under it all.
// - The vessel: a chamfered square body (two crossed boxes, so its corners step in), refractory brick below a steel band,
//   riveted steel panels above, a stepped roof and its refractory centre.
// - Three square graphite electrodes in a row across the roof, held by copper clamps on a steel beam on two posts.
// - Back right: the transformer box, its FE-red terminal box on its back, and a copper busbar up and over to the beam.
//   Back left: a square fume duct up out of the roof and back to the back's top edge.
// - Front: the slag door at the middle row, the charging chute above it; the tapping spout and launder over the ladle on
//   the +x side; the oxygen valve and lance on the -x side.
public final class ArcforgeFurnaceArrayLayout {
    public static final float SIZE = 48.0F;
    // The vessel's middle.
    public static final float VESSEL_X = 24.0F, VESSEL_U = 24.0F;
    // The plinth's top, the vessel's band (the slag line), the panels' top, the roof's steps.
    public static final float BASE_TOP = 5.0F, BAND_Y0 = 19.0F, BAND_Y1 = 22.0F, SHELL_TOP = 31.0F, ROOF_TOP = 34.0F, DELTA_TOP = 36.0F;
    // The electrodes: square graphite columns in a row across the roof, ELECTRODE_W across, on the beam at BEAM_Y0..Y1.
    public static final float ELECTRODE_W = 3.0F, ELECTRODE_TOP = 47.5F, ELECTRODE_PITCH = 7.0F, BEAM_Y0 = 40.0F, BEAM_Y1 = 44.0F;
    // The transformer box in the back corner at high x.
    public static final float CABINET_X0 = 34.0F, CABINET_X1 = 46.0F, CABINET_U0 = 2.0F, CABINET_U1 = 12.0F, CABINET_TOP = 24.0F;
    // The ladle on the tapping side, under the launder.
    public static final float LADLE_X0 = 40.0F, LADLE_X1 = 47.5F, LADLE_U0 = 20.0F, LADLE_U1 = 28.0F, LADLE_TOP = 12.0F;
    // The slag door's slot (its opening under the raised door), in the front.
    public static final float SLOT_X0 = 20.0F, SLOT_X1 = 28.0F, SLOT_Y0 = 15.0F, SLOT_Y1 = 19.0F, SLOT_U = 41.0F;
    // The fume duct: a square duct up out of the roof at the back left, then back to the back's top edge.
    public static final float DUCT_X0 = 12.0F, DUCT_X1 = 20.0F, DUCT_U1 = 20.0F, DUCT_Y0 = 38.0F, DUCT_Y1 = 46.0F;

    private ArcforgeFurnaceArrayLayout() {}

    // An electrode's centre {x, u}: left to right across the roof.
    public static float[] electrode(int i) {
        return new float[] { VESSEL_X + (i - 1) * ELECTRODE_PITCH, VESSEL_U };
    }

    // The part of the model in each block (x, y, u in the frame), for Jade.
    public enum Part {
        SKID("skid"), HEARTH("hearth"), SHELL("shell"), ROOF("roof"), BUSBAR("busbar"), TRANSFORMER("transformer"), FUME_DUCT("fume_duct"),
        CHUTE("chute"), SLAG_DOOR("slag_door"), TAP("tap"), OXYGEN("oxygen");

        public final String name;

        Part(String name) {
            this.name = name;
        }

        public String translationKey() {
            return "jade.arcforge.arcforge_furnace_array.part." + name;
        }
    }

    // The spots fitted for a port: the block (x, y, u), the face (as a normal in the frame), and the mode a new array's port
    // there gets (the SideMode's name; null for none: the oxygen lance's is the player's to add).
    public enum Spot {
        NONE(-1, -1, -1, 0, 0, 0, null, "none"),
        CHUTE(1, 2, 2, 0, 0, 1, "INPUT", "chute"),
        SLAG_DOOR(1, 1, 2, 0, 0, 1, "BYPRODUCT", "slag_door"),
        TAP(2, 0, 1, 1, 0, 0, "OUTPUT", "tap"),
        TERMINALS(2, 0, 0, 0, 0, -1, "ENERGY", "terminals"),
        OXYGEN(0, 1, 1, -1, 0, 0, null, "oxygen");

        public final int x, y, u, nx, ny, nu;
        public final @Nullable String defaultMode;
        public final String name;

        Spot(int x, int y, int u, int nx, int ny, int nu, @Nullable String defaultMode, String name) {
            this.x = x;
            this.y = y;
            this.u = u;
            this.nx = nx;
            this.ny = ny;
            this.nu = nu;
            this.defaultMode = defaultMode;
            this.name = name;
        }

        public String translationKey() {
            return "jade.arcforge.arcforge_furnace_array.spot." + name;
        }
    }

    public static Part partAt(int x, int y, int u) {
        if (u == 0 && x == 2) {
            return y <= 1 ? Part.TRANSFORMER : Part.BUSBAR;
        }
        if (u == 0 && y == 2) {
            return Part.FUME_DUCT;
        }
        if (u == 2 && x == 1) {
            return y == 2 ? Part.CHUTE : y == 1 ? Part.SLAG_DOOR : Part.SKID;
        }
        if (x == 2 && u == 1 && y == 0) {
            return Part.TAP;
        }
        if (x == 0 && u == 1 && y == 1) {
            return Part.OXYGEN;
        }
        if (y == 2) {
            return Part.ROOF;
        }
        if (y == 1) {
            return Part.SHELL;
        }
        return x == 1 && u == 1 ? Part.HEARTH : Part.SKID;
    }

    public static Spot spotAt(int x, int y, int u) {
        for (Spot spot : Spot.values()) {
            if (spot != Spot.NONE && spot.x == x && spot.y == y && spot.u == u) {
                return spot;
            }
        }
        return Spot.NONE;
    }
}
