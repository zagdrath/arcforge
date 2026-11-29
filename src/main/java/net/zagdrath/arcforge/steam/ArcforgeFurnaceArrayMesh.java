/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.steam;

import static net.zagdrath.arcforge.steam.ArcforgeFurnaceArrayLayout.*;

import java.util.List;

// A formed Arcforge Furnace Array as one compact electric arc furnace (see ArcforgeFurnaceArrayLayout), a fixed 48 px cube
// on the sheet block/arcforge_furnace_array/furnace: a large model (docs/TEXTURE_STYLE.md, "Arcforge Furnace Array model")
// built of a few boxes, as Immersive Engineering's and Mekanism's multiblocks are. Its depth comes from steps and insets
// (a plinth with feet, a chamfered body, a band, a stepped roof, a recessed door), not from round parts or small detail.
//
// Every face is plated in grain at 1:1 (docs/TEXTURE_STYLE.md, "Large model texturing"): no flat colours. Steel in the
// machine or generator steel; copper, graphite, safety yellow, FE red and the dark of an opening in their own grained
// materials on this sheet (ModelMesh.Steel COPPER .. SOOT); the bricks in the Arcforge Furnace Bricks at 1:1.
//
// - Machine steel (plated): the plinth and feet, the vessel's band, panels and roof, the electrode beam and posts, the fume
//   duct, the slag door, the charging chute, the spout and launder, and the ladle.
// - Refractory: the vessel's lower body and the roof's centre in the Arcforge Furnace Bricks at 1:1 (AF_BRICK).
// - Graphite: the three electrodes. Copper: their clamps and the busbar.
// - Generator steel: the transformer box; FE red: its terminal box and the valve's handwheel. Safety yellow: the oxygen
//   valve, lance and line.
// - Glow (buildGlow, full-bright while the arc burns): the slag door's slot alone. Nothing else is lit, and the casings
//   give off no light, so the model keeps the world's light.
//
// Built straight in the model's frame (x across, y up, u from the back to the front), turned to the structure's facing by
// ModelMesh's alongX and flip (see ModelFrame.toward).
public final class ArcforgeFurnaceArrayMesh extends ModelMesh {
    public static final int SHEET_W = 128, SHEET_H = 736;
    // The glow's flicker: how many variants buildGlow builds.
    public static final int GLOW_VARIANTS = 3;
    // The vessel's chamfered body: a square HALF px either side of its middle, its corners stepped in by CHAMFER.
    private static final float HALF = 15.0F, CHAMFER = 4.0F;

    public ArcforgeFurnaceArrayMesh(boolean alongX, boolean flip) {
        super(alongX, flip, SIZE, SIZE, 0.0F, 0.0F, SHEET_W, SHEET_H);
        this.modules = true;
    }

    // The still parts and the nozzles of these ports (in the model's frame): {solid, cutout}.
    public float[][] buildStatic(List<Port> ports) {
        startStatic();
        plinth();
        vessel();
        roof();
        electrodes();
        transformer();
        duct();
        slagDoor();
        chute();
        tapping();
        oxygen();
        for (Port port : ports) {
            nozzle(port);
        }
        return new float[][] { solid.toArray(), cutout.toArray() };
    }

    // What glows while the arc burns, in one of GLOW_VARIANTS steps of its flicker (0 the steadiest): the slag door's slot
    // alone, the bath seen through it.
    public float[] buildGlow(int variant) {
        startStatic();
        glowing = true;
        Paint slot = switch (variant) {
            case 1 -> Paint.ARC_WHITE;
            case 2 -> Paint.ARC_HOT;
            default -> Paint.ARC_CORE;
        };
        face(new float[] { SLOT_X0, SLOT_Y0, SLOT_U + 0.1F }, new float[] { 1, 0, 0 }, new float[] { 0, 1, 0 }, SLOT_X1 - SLOT_X0, SLOT_Y1 - SLOT_Y0, slot,
                false);
        glowing = false;
        return glow.toArray();
    }

    // A chamfered square across x and u (two crossed boxes, so its corners step in) from y0 to y1, out by grow.
    private void chamfered(float y0, float y1, float grow, Paint sides, Paint top, Paint bottom) {
        float a = HALF + grow, b = HALF - CHAMFER + grow;
        box(VESSEL_X - a, y0, VESSEL_U - b, VESSEL_X + a, y1, VESSEL_U + b, sides, top, bottom, 0);
        box(VESSEL_X - b, y0, VESSEL_U - a, VESSEL_X + b, y1, VESSEL_U - b, sides, top, bottom, SKIP_POS_U);
        box(VESSEL_X - b, y0, VESSEL_U + b, VESSEL_X + b, y1, VESSEL_U + a, sides, top, bottom, SKIP_NEG_U);
    }

    // --- The plinth, a foot under each corner ---

    private void plinth() {
        box(2.0F, 0.0F, 2.0F, 46.0F, BASE_TOP, 46.0F, Paint.PLATE, Paint.DECK, Paint.PLAIN, SKIP_DOWN);
        for (float[] c : new float[][] { { 1.0F, 1.0F }, { 39.0F, 1.0F }, { 1.0F, 39.0F }, { 39.0F, 39.0F } }) {
            box(c[0], 0.0F, c[1], c[0] + 8.0F, BASE_TOP + 0.5F, c[1] + 8.0F, Paint.FOOTING, Paint.PLAIN, Paint.PLAIN, 0);
        }
        solidBoxes.add(new float[] { 1.0F, 0.0F, 1.0F, 47.0F, BASE_TOP, 47.0F });
    }

    // --- The vessel: bricks below the band, riveted panels above ---

    private void vessel() {
        chamfered(BASE_TOP, BAND_Y0, 0.0F, Paint.AF_BRICK, Paint.AF_BRICK, Paint.PLAIN);
        chamfered(BAND_Y0, BAND_Y1, 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN);
        chamfered(BAND_Y1, SHELL_TOP, 0.0F, Paint.PLATE, Paint.PLAIN, Paint.PLAIN);
        solidBoxes.add(new float[] { VESSEL_X - HALF, BASE_TOP, VESSEL_U - HALF + CHAMFER, VESSEL_X + HALF, SHELL_TOP, VESSEL_U + HALF - CHAMFER });
        solidBoxes.add(new float[] { VESSEL_X - HALF + CHAMFER, BASE_TOP, VESSEL_U - HALF, VESSEL_X + HALF - CHAMFER, SHELL_TOP, VESSEL_U + HALF });
    }

    // --- The roof: a stepped steel lid and its refractory centre ---

    private void roof() {
        float a = HALF - 2.0F, b = a - CHAMFER;
        box(VESSEL_X - a, SHELL_TOP, VESSEL_U - b, VESSEL_X + a, ROOF_TOP, VESSEL_U + b, Paint.PLAIN, Paint.PLATE, null, SKIP_DOWN);
        box(VESSEL_X - b, SHELL_TOP, VESSEL_U - a, VESSEL_X + b, ROOF_TOP, VESSEL_U - b, Paint.PLAIN, Paint.PLATE, null, SKIP_DOWN | SKIP_POS_U);
        box(VESSEL_X - b, SHELL_TOP, VESSEL_U + b, VESSEL_X + b, ROOF_TOP, VESSEL_U + a, Paint.PLAIN, Paint.PLATE, null, SKIP_DOWN | SKIP_NEG_U);
        box(VESSEL_X - 12.0F, ROOF_TOP, VESSEL_U - 5.0F, VESSEL_X + 12.0F, DELTA_TOP, VESSEL_U + 5.0F, Paint.AF_BRICK, Paint.AF_BRICK, null, SKIP_DOWN);
        solidBoxes.add(new float[] { VESSEL_X - a, SHELL_TOP, VESSEL_U - a, VESSEL_X + a, ROOF_TOP, VESSEL_U + a });
        solidBoxes.add(new float[] { VESSEL_X - 12.0F, ROOF_TOP, VESSEL_U - 5.0F, VESSEL_X + 12.0F, DELTA_TOP, VESSEL_U + 5.0F });
    }

    // --- The electrodes in a row, their copper clamps on a steel beam on two posts ---

    private void electrodes() {
        float h = ELECTRODE_W / 2.0F, x0 = VESSEL_X - 12.0F, x1 = VESSEL_X + 12.0F, u0 = VESSEL_U - 2.5F, u1 = VESSEL_U + 2.5F;
        for (float x : new float[] { x0, x1 - 3.0F }) {
            box(x, DELTA_TOP, u0 + 0.5F, x + 3.0F, BEAM_Y0, u1 - 0.5F, Paint.PLAIN, null, null, SKIP_UP | SKIP_DOWN);
        }
        box(x0 - 1.0F, BEAM_Y0, u0, x1 + 1.0F, BEAM_Y1, u1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        for (int i = 0; i < 3; i++) {
            float[] e = electrode(i);
            // The copper clamp round the beam, and the electrode through it.
            box(e[0] - h - 1.0F, BEAM_Y0 - 0.5F, u0 - 1.0F, e[0] + h + 1.0F, BEAM_Y1 + 0.5F, u1 + 1.0F, Paint.CU_PLAIN, Paint.CU_PLAIN,
                    Paint.CU_PLAIN, 0);
            box(e[0] - h, DELTA_TOP, e[1] - h, e[0] + h, ELECTRODE_TOP, e[1] + h, Paint.GR_PLAIN, Paint.GR_PLAIN, null, SKIP_DOWN);
        }
        solidBoxes.add(new float[] { x0 - 1.0F, BEAM_Y0 - 0.5F, u0 - 1.0F, x1 + 1.0F, BEAM_Y1 + 0.5F, u1 + 1.0F });
    }

    // --- Power: the transformer box and its busbar ---

    private void transformer() {
        box(CABINET_X0, BASE_TOP, CABINET_U0, CABINET_X1, CABINET_TOP, CABINET_U1, Paint.GEN_PLAIN, Paint.GEN_PLAIN, null, SKIP_DOWN);
        // A lid step, three louvre slats on its outer side, the FE-red terminal box on its back (a body, a door).
        box(CABINET_X0 - 0.5F, CABINET_TOP, CABINET_U0 - 0.5F, CABINET_X1 + 0.5F, CABINET_TOP + 1.5F, CABINET_U1 + 0.5F, Paint.GEN_PLAIN, Paint.GEN_PLAIN,
                Paint.GEN_PLAIN, 0);
        for (float y = 10.0F; y < 21.0F; y += 3.5F) {
            box(CABINET_X1, y, CABINET_U0 + 2.0F, CABINET_X1 + 0.8F, y + 1.5F, CABINET_U1 - 2.0F, Paint.GEN_PLAIN, Paint.GEN_PLAIN, Paint.GEN_PLAIN, SKIP_NEG_X);
        }
        box(36.5F, BASE_TOP + 1.0F, 1.0F, 43.5F, 14.0F, CABINET_U0, Paint.FE_PLAIN, Paint.FE_PLAIN, Paint.FE_PLAIN, SKIP_POS_U);
        box(37.5F, BASE_TOP + 2.0F, 0.4F, 42.5F, 13.0F, 1.0F, Paint.FE_PLAIN, Paint.FE_PLAIN, Paint.FE_PLAIN, SKIP_POS_U);
        solidBoxes.add(new float[] { CABINET_X0, BASE_TOP, 0.4F, CABINET_X1 + 0.6F, CABINET_TOP + 1.5F, CABINET_U1 + 0.5F });
        // The busbar: a copper bundle up the back corner and over to the beam's end.
        box(37.5F, CABINET_TOP + 1.5F, 4.0F, 41.5F, BEAM_Y1, 8.0F, Paint.CU_PLAIN, Paint.CU_PLAIN, null, SKIP_DOWN);
        box(37.5F, BEAM_Y0, 8.0F, 41.5F, BEAM_Y1, VESSEL_U - 2.5F, Paint.CU_PLAIN, Paint.CU_PLAIN, Paint.CU_PLAIN, SKIP_NEG_U);
        box(VESSEL_X + 13.0F, BEAM_Y0, VESSEL_U - 2.5F, 41.5F, BEAM_Y1, VESSEL_U + 2.5F, Paint.CU_PLAIN, Paint.CU_PLAIN, Paint.CU_PLAIN, 0);
    }

    // --- The fume duct: a square duct up out of the roof at the back left, then back to the back's top edge ---

    private void duct() {
        float u0 = DUCT_U1 - 8.0F, f = 0.8F;
        box(DUCT_X0 + 0.125F, ROOF_TOP - 0.5F, u0, DUCT_X1, DUCT_Y0, DUCT_U1, Paint.PLAIN, null, null, SKIP_UP);
        box(DUCT_X0, DUCT_Y0, 1.0F, DUCT_X1, DUCT_Y1, DUCT_U1, Paint.PLAIN, Paint.PLATE, Paint.PLAIN, SKIP_NEG_U);
        // A flange round its end, a frame round the dark throat.
        box(DUCT_X0 - f, DUCT_Y0 - f, 0.0F, DUCT_X1 + f, DUCT_Y0, 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(DUCT_X0 - f, DUCT_Y1, 0.0F, DUCT_X1 + f, DUCT_Y1 + f, 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(DUCT_X0 - f, DUCT_Y0, 0.0F, DUCT_X0, DUCT_Y1, 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(DUCT_X1, DUCT_Y0, 0.0F, DUCT_X1 + f, DUCT_Y1, 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        face(new float[] { DUCT_X1, DUCT_Y0, 0.5F }, new float[] { -1, 0, 0 }, new float[] { 0, 1, 0 }, DUCT_X1 - DUCT_X0, DUCT_Y1 - DUCT_Y0, Paint.SOOT_PLAIN,
                false);
        solidBoxes.add(new float[] { DUCT_X0 - f, DUCT_Y0 - f, 0.0F, DUCT_X1 + f, DUCT_Y1 + f, DUCT_U1 });
    }

    // --- The front: the slag door, the charging chute above it ---

    private void slagDoor() {
        float u0 = VESSEL_U + HALF - 2.0F, u1 = u0 + 6.0F;
        box(SLOT_X0 - 3.0F, 12.0F, u0, SLOT_X0, 27.0F, u1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(SLOT_X1, 12.0F, u0, SLOT_X1 + 3.0F, 27.0F, u1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(SLOT_X0, 12.0F, u0, SLOT_X1, SLOT_Y0, u1, Paint.PLAIN, Paint.AF_BRICK, Paint.PLAIN, SKIP_NEG_X | SKIP_POS_X);
        box(SLOT_X0, 24.0F, u0, SLOT_X1, 27.0F, u1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, SKIP_NEG_X | SKIP_POS_X);
        // The opening, dark to its back, and the door raised over all of it but the slot.
        box(SLOT_X0, SLOT_Y0, u0, SLOT_X1, 24.0F, SLOT_U, Paint.SOOT_PLAIN, null, null, SKIP_NEG_X | SKIP_POS_X | SKIP_UP | SKIP_DOWN);
        box(SLOT_X0 - 0.5F, SLOT_Y1, u1, SLOT_X1 + 0.5F, 26.0F, u1 + 1.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        solidBoxes.add(new float[] { SLOT_X0 - 3.0F, 12.0F, u0, SLOT_X1 + 3.0F, 27.0F, u1 + 1.0F });
    }

    private void chute() {
        float u0 = VESSEL_U + 10.0F;
        box(VESSEL_X - 4.0F, ROOF_TOP - 1.0F, u0, VESSEL_X + 4.0F, ROOF_TOP + 5.0F, 42.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(VESSEL_X - 6.0F, 33.0F, 42.0F, VESSEL_X + 6.0F, 45.0F, 47.5F, Paint.PLATE, Paint.PLAIN, Paint.PLAIN, 0);
        face(new float[] { VESSEL_X - 4.5F, 45.05F, 46.5F }, new float[] { 1, 0, 0 }, new float[] { 0, 0, -1 }, 9.0F, 3.5F, Paint.SOOT_PLAIN, false);
        solidBoxes.add(new float[] { VESSEL_X - 6.0F, 33.0F, 42.0F, VESSEL_X + 6.0F, 45.0F, 47.5F });
    }

    // --- The tapping side (+x): the spout and launder over the ladle ---

    private void tapping() {
        float lu = (LADLE_U0 + LADLE_U1) / 2.0F, in = 1.5F;
        box(VESSEL_X + HALF - 1.0F, 12.0F, lu - 3.0F, 43.0F, 16.0F, lu + 3.0F, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(43.0F, 13.0F, lu - 2.0F, 46.5F, 15.0F, lu + 2.0F, Paint.PLAIN, Paint.AF_BRICK, Paint.PLAIN, 0);
        // The ladle: a steel box, its rim, and the dark metal in it.
        box(LADLE_X0 + 0.5F, BASE_TOP, LADLE_U0 + 0.5F, LADLE_X1 - 0.5F, LADLE_TOP - 1.5F, LADLE_U1 - 0.5F, Paint.PLAIN, null, null, SKIP_UP | SKIP_DOWN);
        box(LADLE_X0, LADLE_TOP - 1.5F, LADLE_U0, LADLE_X0 + in, LADLE_TOP, LADLE_U1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(LADLE_X1 - in, LADLE_TOP - 1.5F, LADLE_U0, LADLE_X1, LADLE_TOP, LADLE_U1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(LADLE_X0 + in, LADLE_TOP - 1.5F, LADLE_U0, LADLE_X1 - in, LADLE_TOP, LADLE_U0 + in, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        box(LADLE_X0 + in, LADLE_TOP - 1.5F, LADLE_U1 - in, LADLE_X1 - in, LADLE_TOP, LADLE_U1, Paint.PLAIN, Paint.PLAIN, Paint.PLAIN, 0);
        face(new float[] { LADLE_X0 + in, LADLE_TOP - 2.0F, LADLE_U1 - in }, new float[] { 1, 0, 0 }, new float[] { 0, 0, -1 }, LADLE_X1 - LADLE_X0 - 2 * in,
                LADLE_U1 - LADLE_U0 - 2 * in, Paint.SOOT_PLAIN, false);
        solidBoxes.add(new float[] { LADLE_X0, BASE_TOP, LADLE_U0, LADLE_X1, LADLE_TOP, LADLE_U1 });
        solidBoxes.add(new float[] { VESSEL_X + HALF - 1.0F, 12.0F, lu - 3.0F, 46.5F, 16.0F, lu + 3.0F });
    }

    // --- The oxygen side (-x): the valve with its handwheel, the lance into the band, the line down to the plinth ---

    private void oxygen() {
        float u = VESSEL_U;
        box(1.0F, 20.0F, u - 3.0F, 5.0F, 28.0F, u + 3.0F, Paint.Y_PLAIN, Paint.Y_PLAIN, Paint.Y_PLAIN, 0);
        box(0.5F, 28.0F, u - 2.5F, 5.5F, 29.0F, u + 2.5F, Paint.FE_PLAIN, Paint.FE_PLAIN, Paint.FE_PLAIN, 0);
        box(5.0F, 23.0F, u - 1.0F, VESSEL_X - HALF + 0.5F, 25.0F, u + 1.0F, Paint.Y_PLAIN, Paint.Y_PLAIN, Paint.Y_PLAIN, SKIP_POS_X);
        box(2.0F, BASE_TOP, u - 1.0F, 4.0F, 20.0F, u + 1.0F, Paint.Y_PLAIN, Paint.Y_PLAIN, null, SKIP_UP | SKIP_DOWN);
        solidBoxes.add(new float[] { 0.5F, 20.0F, u - 3.0F, 5.5F, 29.0F, u + 3.0F });
    }
}
