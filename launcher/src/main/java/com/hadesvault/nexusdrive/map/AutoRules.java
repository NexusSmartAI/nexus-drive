/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.List;

/** What to do about the map of the place where the car is. Free of Android. */
final class AutoRules {
    /** What the map settings say about it. */
    enum Phase {
        OFF, PLACE, INTERNET, LOOKING, LOADING, DONE,
        /** The user uses a file of his own. */
        OWN_MAP,
        /** The user has stopped it or deleted the map. */
        STOPPED, NOT_OFFERED, TOO_LARGE, NO_SPACE,
        /** The file of the server has come, and this version cannot use it. */
        UNREADABLE,
        /** Something went wrong; the next try comes by itself. */
        LATER
    }

    enum Act { NOTHING, USE, RESUME, FIND }

    /** A part of a country counts as the right one while the place is not close to the edge of its area. */
    static final double WELL_INSIDE = 0.6;

    /** A downloaded map whose area holds the place. */
    static final class Here {
        final String path;
        final double edge;

        Here(String path, double edge) {
            this.path = path;
            this.edge = edge;
        }
    }

    static final class Facts {
        boolean auto;
        MapKeys.Source source;
        String region;
        /** Null when the place is in no country that we know. */
        Countries.Guess guess;
        List<Here> here;
        PendingMap pending;
        String notWanted;
        boolean internet;
        /** The search near this place has already led to an answer that will not change soon. */
        boolean asked;
        /** How often in a row the country was not clear. */
        int unclear;
    }

    static final int UNCLEAR_MOST = 3;

    final Act act;
    final Phase phase;
    /** USE: which one. */
    final String path;

    private AutoRules(Act act, Phase phase, String path) {
        this.act = act;
        this.phase = phase;
        this.path = path;
    }

    /** Something is still to do for which home need not be on the screen. */
    static boolean goesOn(Phase phase) {
        switch (phase) {
            case PLACE:
            case INTERNET:
            case LOOKING:
            case LOADING:
            case LATER:
                return true;
            default:
                return false;
        }
    }

    /** @param fault of a transfer; true when the same file would fail again */
    static boolean unreadable(String fault) {
        return !fault.equals("transfer") && !fault.equals("busy") && !fault.equals("no_space");
    }

    private static AutoRules rest(Phase phase) {
        return new AutoRules(Act.NOTHING, phase, "");
    }

    static AutoRules of(Facts f) {
        boolean own = f.source == MapKeys.Source.COPIED || f.source == MapKeys.Source.PICKED;
        boolean goOn = f.pending != null && !f.pending.path.equals(f.notWanted);
        // The user has asked for this one, whatever the switch says.
        if (goOn && f.pending.byHand) return f.internet ? new AutoRules(Act.RESUME, Phase.LOADING, "")
                : rest(Phase.INTERNET);
        if (own) return rest(Phase.OWN_MAP);
        Here right = best(f);
        if (right != null && !(right.path.equals(f.region) && f.source == MapKeys.Source.DOWNLOADED)
                && !right.path.equals(f.notWanted)) {
            return new AutoRules(Act.USE, Phase.DONE, right.path);
        }
        if (right != null && (f.asked || !f.guess.best.isPart(right.path) || right.edge < WELL_INSIDE)) {
            return rest(Phase.DONE);
        }
        if (!f.auto) return rest(Phase.OFF);
        if (f.guess == null) return rest(Phase.PLACE);
        if (!f.guess.clear && f.unclear < UNCLEAR_MOST) return rest(right != null ? Phase.DONE : Phase.PLACE);
        if (stopped(f)) return rest(Phase.STOPPED);
        if (f.asked && !goOn) return rest(Phase.NOT_OFFERED);
        if (!f.internet) return rest(right != null ? Phase.DONE : Phase.INTERNET);
        if (goOn && f.guess.best.owns(f.pending.path)) return new AutoRules(Act.RESUME, Phase.LOADING, "");
        return new AutoRules(Act.FIND, Phase.LOOKING, "");
    }

    /** Of the maps of this country that hold the place, the one in whose middle it lies most. The present one if near. */
    private static Here best(Facts f) {
        if (f.guess == null) return null;
        Here best = null;
        for (Here h : f.here) {
            boolean right = f.guess.best.owns(h.path)
                    || !f.guess.clear && f.guess.other.owns(h.path) && h.path.equals(f.region);
            if (!right) continue;
            // Not to and fro at the edge between two parts.
            double edge = h.path.equals(f.region) ? h.edge - 0.15 : h.edge;
            if (best == null || edge < best.edge) best = new Here(h.path, edge);
        }
        return best;
    }

    /** The map that was stopped or deleted is the one for this place. Of a country in parts only a search can tell. */
    private static boolean stopped(Facts f) {
        if (f.notWanted.isEmpty() || !f.guess.best.owns(f.notWanted)) return false;
        return !f.guess.best.isPart(f.notWanted) || f.pending != null && f.pending.path.equals(f.notWanted);
    }
}
