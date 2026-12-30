/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import com.hadesvault.radar.core.car.PlayerProps;

/**
 * Whether the car drives backwards now. Android has no word for that, but one maker of players writes it into its system
 * properties, which any app may read. While reversing the camera card never opens a camera and lets its own go, and Radar
 * does not start by itself. A Radar that runs already goes on: its owner has tested the reversing view with it.
 * On other players nothing can be read, and the state is UNKNOWN. Any thread; it costs a few microseconds.
 */
public final class Reversing {
    public enum State { YES, NO, UNKNOWN }

    /** Reads one property; "" when there is none. */
    public interface Props {
        String get(String name);
    }

    /** "1" while reversing. */
    public static final String STATUS = "sys.xy.backcar.status";
    /** "start" while reversing. */
    public static final String RUNTIME = "runtime.backcar.status";
    /** The kind of the picture while reversing, for example "hdavm". */
    public static final String TYPE = "runtime.backcar.type";

    private Reversing() {
    }

    public static State now() {
        return now(PlayerProps::get);
    }

    public static State now(Props props) {
        String[] v = new String[3];
        String[] names = {STATUS, RUNTIME, TYPE};
        for (int i = 0; i < v.length; i++) {
            try {
                v[i] = props.get(names[i]);
            } catch (RuntimeException e) {
                v[i] = "";
            }
        }
        return state(v[0], v[1], v[2]);
    }

    /** Only the known values of rest count as rest: every other word means reversing. Null or "" says nothing. */
    public static State state(String status, String runtime, String type) {
        String a = clean(status);
        String b = clean(runtime);
        String c = clean(type);
        if (a.isEmpty() && b.isEmpty() && c.isEmpty()) return State.UNKNOWN;
        boolean rest = (a.isEmpty() || a.equals("0"))
                && (b.isEmpty() || b.equals("none") || b.equals("stop"))
                && (c.isEmpty() || c.equals("none"));
        return rest ? State.NO : State.YES;
    }

    /** One property of the player, or "". */
    static String property(String name) {
        return clean(PlayerProps.get(name));
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
