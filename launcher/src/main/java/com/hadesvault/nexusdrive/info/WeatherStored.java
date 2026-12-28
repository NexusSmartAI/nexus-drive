/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/** A report with the time it was loaded and its rounded place, as it is kept in the cache file. */
final class WeatherStored {
    private static final String MARK = "weather1";
    private static final int MAX_HEAD = 100;
    static final int MAX_FILE = WeatherReport.MAX_BYTES + MAX_HEAD;

    /** The player's clock when the report came, milliseconds UTC. */
    final long wallMs;
    /** The same on the elapsed time scale; -1 when the report comes from the cache file. */
    final long elapsedMs;
    final double latitude;
    final double longitude;
    final WeatherReport report;
    private final byte[] body;

    WeatherStored(long wallMs, long elapsedMs, double latitude, double longitude, byte[] body) throws IOException {
        this.wallMs = wallMs;
        this.elapsedMs = elapsedMs;
        this.latitude = Double.parseDouble(WeatherReport.rounded(latitude));
        this.longitude = Double.parseDouble(WeatherReport.rounded(longitude));
        this.body = body;
        this.report = WeatherReport.parse(body);
    }

    byte[] encode() {
        byte[] head = String.format(Locale.ROOT, "%s %d %.2f %.2f\n", MARK, wallMs, latitude, longitude)
                .getBytes(StandardCharsets.US_ASCII);
        byte[] out = Arrays.copyOf(head, head.length + body.length);
        System.arraycopy(body, 0, out, head.length, body.length);
        return out;
    }

    static WeatherStored decode(byte[] file) throws IOException {
        int end = 0;
        while (end < file.length && end < MAX_HEAD && file[end] != '\n') end++;
        if (end == file.length || file[end] != '\n') throw new IOException("bad cache");
        String[] head = new String(file, 0, end, StandardCharsets.US_ASCII).split(" ");
        if (head.length != 4 || !head[0].equals(MARK)) throw new IOException("bad cache");
        try {
            double lat = Double.parseDouble(head[2]);
            double lon = Double.parseDouble(head[3]);
            if (!(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180)) throw new IOException("bad cache");
            return new WeatherStored(Long.parseLong(head[1]), -1, lat, lon,
                    Arrays.copyOfRange(file, end + 1, file.length));
        } catch (NumberFormatException e) {
            throw new IOException("bad cache", e);
        }
    }

    /** Age in milliseconds. Negative when the player's clock has been set back since. */
    long age(long nowWallMs, long nowElapsedMs) {
        return elapsedMs >= 0 ? nowElapsedMs - elapsedMs : nowWallMs - wallMs;
    }
}
