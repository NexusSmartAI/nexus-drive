/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.EnumMap;
import java.util.Map;

/** Small connection states that home shows as icons. The owner of a light sets it. Main thread only. */
public final class StatusBoard {
    /** GPS is set by info, OBD by obd. Wi-Fi and Bluetooth are read by home itself. */
    public enum Light { GPS, OBD }

    public enum Level { OFF, WAITING, ON, ERROR }

    private final Map<Light, Level> levels = new EnumMap<>(Light.class);
    private final Listeners listeners = new Listeners();
    private Extra extra = new Extra(0, "", Level.OFF);

    /** One more small icon, for a part that has no light of its own. */
    public static final class Extra {
        public final int iconRes;
        /** Spoken text. */
        public final String words;
        public final Level level;

        Extra(int iconRes, String words, Level level) {
            this.iconRes = iconRes;
            this.words = words;
            this.level = level;
        }
    }

    public Level get(Light light) {
        return levels.getOrDefault(light, Level.OFF);
    }

    public void set(Light light, Level level) {
        if (get(light) == level) return;
        levels.put(light, level);
        listeners.fire();
    }

    public Extra extra() {
        return extra;
    }

    public void extra(int iconRes, String words, Level level) {
        if (extra.iconRes == iconRes && extra.level == level && extra.words.equals(words)) return;
        extra = new Extra(iconRes, words, level);
        listeners.fire();
    }

    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }
}
