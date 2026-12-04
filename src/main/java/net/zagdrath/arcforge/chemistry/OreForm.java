/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.chemistry;

// The rungs of the ore processing ladder below the raw ore, highest first (see OreSlurry): each machine turns one into
// the next, so a higher tier's form drops into the tier below it.
// - CONCENTRATE (5x): crystallised out of the washed Slurry in the Thermal Evaporator Array; amalgamated with Mercury.
// - AMALGAM (4x): raw ore or Concentrate dissolved in Mercury in the Chemical Reactor; retorted in an Induction Furnace.
// - CLUMP (3x): raw ore roasted with Oxygen, or a retorted Amalgam; crushed in the Arc Crusher.
// - GRIT: a crushed Clump; sifted in the Sifter into the product and its byproduct.
public enum OreForm {
    CONCENTRATE("concentrate"),
    AMALGAM("amalgam"),
    CLUMP("clump"),
    GRIT("grit");

    private final String suffix;

    OreForm(String suffix) {
        this.suffix = suffix;
    }

    public String suffix() {
        return suffix;
    }
}
