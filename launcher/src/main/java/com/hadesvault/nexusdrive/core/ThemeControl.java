/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.TimeZone;
import java.util.function.LongSupplier;

/**
 * Chooses day or night and holds the current colours. Main thread only.
 * It has no timer: NexusActivity calls refresh() with Android's minute tick, and only while a screen is visible.
 */
public final class ThemeControl {
    /** 1 January 2026. Old receivers count their weeks wrong and may give a date about 20 years back. */
    private static final long EARLIEST_UTC = 1767225600000L;

    private final Settings settings;
    private final LongSupplier utcMillis;
    private final LongSupplier elapsedMillis;
    private final Listeners listeners = new Listeners();
    private double latitude = Double.NaN;
    private double longitude = Double.NaN;
    /** GPS time minus elapsed time; 0 while unknown. It stays right when the player's clock is set. */
    private long gpsStart;
    private Palette palette;
    private Palette.Accent accent;

    public ThemeControl(Settings settings, LongSupplier utcMillis, LongSupplier elapsedMillis) {
        this.settings = settings;
        this.utcMillis = utcMillis;
        this.elapsedMillis = elapsedMillis;
        settings.listen(CoreKeys.THEME, this::refresh);
        settings.listen(CoreKeys.ACCENT, this::refresh);
        refresh();
    }

    public Palette palette() {
        return palette;
    }

    /**
     * The place for sunrise and sunset, and the time from GPS, because the player's own clock may be wrong.
     * Kept in memory only. Info calls this with new fixes.
     *
     * @param utcMs     as Fix.utcMs, 0 when unknown
     * @param elapsedMs as Fix.elapsedMs
     */
    public void setPosition(double latitude, double longitude, long utcMs, long elapsedMs) {
        this.latitude = latitude;
        this.longitude = longitude;
        if (utcMs >= EARLIEST_UTC) gpsStart = utcMs - elapsedMs;
        refresh();
    }

    /** Works out day or night again and tells the listeners if the colours have changed. */
    public void refresh() {
        boolean night = night();
        Palette.Accent wanted = settings.get(CoreKeys.ACCENT);
        if (palette != null && palette.night == night && accent == wanted) return;
        accent = wanted;
        palette = Palette.of(night, wanted);
        listeners.fire();
    }

    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    private boolean night() {
        switch (settings.get(CoreKeys.THEME)) {
            case DAY:
                return false;
            case NIGHT:
                return true;
            default:
                long now = utcMillis.getAsLong();
                if (!Double.isNaN(latitude)) {
                    return SunClock.isNight(latitude, longitude,
                            gpsStart == 0 ? now : gpsStart + elapsedMillis.getAsLong());
                }
                // No position yet: use the player's own clock.
                long local = now + TimeZone.getDefault().getOffset(now);
                long hour = Math.floorMod(local / 3600000L, 24L);
                return hour < 6 || hour >= 18;
        }
    }
}
