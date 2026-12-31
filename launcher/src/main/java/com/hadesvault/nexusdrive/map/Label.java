/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** A name on the map. It is drawn upright over the tiles, so it stays readable when the map turns. */
final class Label {
    static final int MAX_LENGTH = 40;

    final String text;
    final Kind kind;
    /** Place in the world square 0..1. */
    final double x;
    final double y;
    /** The way that the street runs, in degrees clockwise from east; 0 for what is not a street. */
    final float angle;
    /** Pixels; set by the painter. */
    float width;

    Label(String text, Kind kind, double x, double y, float angle) {
        this.text = text;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.angle = angle;
    }

    /** The turn on the screen that this name needs, so that it can be read from below. @param bearing of the map */
    float turn(float bearing) {
        if (kind.type != Kind.Type.ROAD) return 0;
        float a = (angle - bearing) % 180;
        return a > 90 ? a - 180 : a <= -90 ? a + 180 : a;
    }

    boolean isPlace() {
        return kind.type == Kind.Type.PLACE;
    }

    /** 0 is placed first. */
    int rank() {
        switch (kind) {
            case CITY:
                return 0;
            case TOWN:
            case MOTORWAY:
            case TRUNK:
                return 1;
            case PRIMARY:
            case SUBURB:
            case VILLAGE:
            case FUEL:
            case HOSPITAL:
                return 2;
            default:
                return 3;
        }
    }

    static final int RANKS = 4;

    /**
     * A name may hold several languages: the default name, then for each language "\r", its code, "\b" and the
     * name. The wanted language is used if present, otherwise the default. Cut to a safe length.
     */
    static String pick(String stored, String language) {
        if (stored == null) return null;
        String found = stored;
        int at = stored.indexOf('\r');
        if (at >= 0) {
            found = stored.substring(0, at);
            while (at >= 0) {
                int next = stored.indexOf('\r', at + 1);
                String part = stored.substring(at + 1, next < 0 ? stored.length() : next);
                if (part.startsWith(language + "\b")) {
                    found = part.substring(language.length() + 1);
                    break;
                }
                at = next;
            }
        }
        StringBuilder clean = new StringBuilder(Math.min(found.length(), MAX_LENGTH));
        for (int i = 0; i < found.length() && clean.length() < MAX_LENGTH; i++) {
            char c = found.charAt(i);
            if (Character.isISOControl(c)) continue;
            // Never cut a character pair in half.
            if (Character.isHighSurrogate(c) && clean.length() == MAX_LENGTH - 1) break;
            clean.append(c);
        }
        String s = clean.toString().trim();
        return s.isEmpty() ? null : s;
    }
}
