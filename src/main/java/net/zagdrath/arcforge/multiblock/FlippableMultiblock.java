/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.multiblock;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;

// A formed structure the Wrench in Rotate mode turns round (the Gas Turbine Array, Steam Turbine Array, Nuclear Steam
// Turbine, Helium Gas Turbine and Heat Recovery Steam Generator): right-click swaps its ends, sneak-right-click moves its
// front to the opposite long side. A cube array (CubeMultiblockBlockEntity) turns a quarter round instead, either way. Each is kept as the player's
// choice when the structure forms again (a new controller, from breaking its master block, starts fresh), and the ports
// on the faces that moved go with them (see MultiblockPorts.move). Called on the master, server side.
public interface FlippableMultiblock {
    // Swaps the ends; returns what to tell the player, or null if it isn't formed.
    @Nullable Component flipEnds();

    // Moves the front to the opposite long side; returns what to tell the player, or null if it isn't formed.
    @Nullable Component flipFront();
}
