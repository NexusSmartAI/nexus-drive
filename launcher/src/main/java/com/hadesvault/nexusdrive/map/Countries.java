/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds the country of a position with a small table inside the app. Nothing is asked from anybody. The table is coarse:
 * near a border two countries can be possible, and then the answer says so.
 */
final class Countries {
    /** The nearest town of the second country is at least this much farther away, or the answer is not clear. */
    private static final double CLEAR = 1.5;

    static final class Guess {
        /** Never null. */
        final Country best;
        /** The next one, or null. */
        final Country other;
        final boolean clear;

        Guess(Country best, Country other, boolean clear) {
            this.best = best;
            this.other = other;
            this.clear = clear;
        }
    }

    final List<Country> all = new ArrayList<>();

    /** Reads the whole table; it is not kept longer than needed. */
    static Countries read(Reader in) throws IOException {
        Countries c = new Countries();
        BufferedReader lines = new BufferedReader(in);
        String line;
        while ((line = lines.readLine()) != null) {
            if (!line.isEmpty() && line.charAt(0) != '#') c.all.add(Country.parse(line));
        }
        return c;
    }

    /** @return null at sea and in places that the table does not have */
    Guess at(double lat, double lon) {
        Country best = null;
        Country other = null;
        double near = Double.MAX_VALUE;
        double next = Double.MAX_VALUE;
        for (Country c : all) {
            if (!c.mayHold(lat, lon)) continue;
            double d = c.distance(lat, lon);
            if (d < near) {
                other = best;
                next = near;
                best = c;
                near = d;
            } else if (d < next) {
                other = c;
                next = d;
            }
        }
        if (best == null) return null;
        return new Guess(best, other, other == null || next > near * CLEAR);
    }
}
