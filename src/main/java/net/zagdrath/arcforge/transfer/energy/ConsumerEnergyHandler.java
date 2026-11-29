/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.transfer.energy;

import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

// FE buffer for machines that use power: other mods and cables can insert but never extract. The
// owning machine draws from it with consume().
public class ConsumerEnergyHandler extends SimpleEnergyHandler {
    private final Runnable onChanged;
    // The configured buffer and input rate: fitDraw never goes below them.
    private final int baseCapacity, baseMaxInsert;

    public ConsumerEnergyHandler(int capacity, int maxInsert, Runnable onChanged) {
        super(capacity, maxInsert, 0);
        this.onChanged = onChanged;
        this.baseCapacity = capacity;
        this.baseMaxInsert = maxInsert;
    }

    // Keeps the buffer and the input rate up with what the machine draws at full speed (perTick FE/t, Speed upgrades
    // and all): it takes in at least that a tick and holds at least two ticks of it, or the configured values if they're
    // bigger. Without this a machine whose upgrades draw more than its maxEnergyInput starves on a full conduit. Taking
    // upgrades out shrinks them again; FE over the smaller buffer stays until it's used. A handler built with no buffer
    // (a machine without energy) stays without one.
    public void fitDraw(int perTick) {
        if (baseCapacity <= 0) {
            return;
        }
        long draw = Math.max(0, perTick);
        capacity = (int) Math.min(Integer.MAX_VALUE, Math.max(baseCapacity, 2L * draw));
        maxInsert = (int) Math.min(Integer.MAX_VALUE, Math.max(baseMaxInsert, draw));
    }

    // Takes the given FE if it's all there; returns whether it was.
    public boolean consume(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (energy < amount) {
            return false;
        }
        set(energy - amount);
        return true;
    }

    @Override
    protected void onEnergyChanged(int previousAmount) {
        onChanged.run();
    }
}
