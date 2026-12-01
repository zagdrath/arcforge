/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.nuclear.reactor;

// The sim moves fluid in fractions of a mB a tick, but tanks hold whole mB: this hands out the whole mB of a flow and
// carries the fraction left over to the next tick, so none goes missing (dropping it lost about half a mB a tick: a
// pressurized core's loop drained by tens of buckets an hour until it tripped on low coolant).
public final class WholeMb {
    private double left;

    // The whole mB of this tick's amount and what was carried over; the fraction stays for next tick.
    public int take(double amount) {
        double total = left + Math.max(0.0, amount);
        int whole = (int) Math.floor(total);
        left = total - whole;
        return whole;
    }

    // The fraction waiting for next tick.
    public double left() {
        return left;
    }
}
