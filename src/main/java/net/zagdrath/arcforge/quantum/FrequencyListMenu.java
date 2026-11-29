/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.quantum;

import net.minecraft.server.level.ServerPlayer;
import net.zagdrath.arcforge.network.QuantumFrequencyPayload;

// A menu with a list of named public / private channels keyed by Frequency.Key: the Quantum Tunnel's frequencies and the
// Redstone Link's channels. Both screens send QuantumFrequencyPayloads (select, create, delete, clear) and get the list
// back as QuantumStatePayloads: when the menu opens, after every change and once a second while it's open (see
// LogisticsEvents).
public interface FrequencyListMenu {
    // Applies a request from this menu's player; returns the error key ("" if it worked).
    String apply(ServerPlayer player, QuantumFrequencyPayload request);

    void sendState(ServerPlayer player, String error);

    // Keeps the open screen's list current (other players add and delete entries).
    void tickState(ServerPlayer player);
}
