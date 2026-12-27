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

    public Level get(Light light) {
        return levels.getOrDefault(light, Level.OFF);
    }

    public void set(Light light, Level level) {
        if (get(light) == level) return;
        levels.put(light, level);
        listeners.fire();
    }

    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }
}
