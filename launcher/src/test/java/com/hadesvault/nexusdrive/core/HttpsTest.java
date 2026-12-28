/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public class HttpsTest {
    private static void refused(String url, boolean first) {
        assertThrows(IOException.class, () -> Https.check(new URL(url), first));
    }

    @Test
    public void addresses() throws Exception {
        Https.check(new URL("https://api.open-meteo.com/v1/forecast"), true);
        Https.check(new URL("https://mirror.example.org/a.map"), false);
        refused("http://api.open-meteo.com/", true);
        refused("http://mirror.example.org/a.map", false);
        refused("https://example.org/", true);
        refused("https://api.open-meteo.com.example.org/", true);
        refused("https://api.open-meteo.com@example.org/", false);
        refused("https://mirror.example.org:8080/", false);
    }

    @Test
    public void sizeIsLimited() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Pace pace = Pace.total(() -> 0, 1000);
        assertEquals(100, Https.copy(new ByteArrayInputStream(new byte[100]), out, 100, null, pace));
        assertThrows(IOException.class,
                () -> Https.copy(new ByteArrayInputStream(new byte[101]), out, 100, null, pace));
    }

    @Test
    public void theMapServerIsAllowedAndKnowsWhoAsks() throws Exception {
        Https.check(new URL("https://tile.openstreetmap.org/16/47315/31500.png"), true);
        refused("https://a.tile.openstreetmap.org/16/1/1.png", true);
        refused("http://tile.openstreetmap.org/16/1/1.png", true);
        assertEquals("NexusDrive/0.2.0 (+https://nexus.hadesvault.com)", Https.agent("0.2.0"));
        assertEquals("only the numbers", Https.agent("0.2.0"), Https.agent("0.2.0-test1"));
        assertEquals("NexusDrive (+https://nexus.hadesvault.com)", Https.agent(null));
    }

    @Test
    public void howLongAReplyMayBeKept() {
        assertEquals(604800_000L, Https.keep("max-age=604800, stale-while-revalidate=604800", 0, 0));
        assertEquals(5000, Https.keep("public, Max-Age=5", 99, 1));
        assertEquals("max-age counts more than the date", 0, Https.keep("max-age=0", 9000, 1000));
        assertEquals(8000, Https.keep(null, 9000, 1000));
        assertEquals(8000, Https.keep("public", 9000, 1000));
        assertEquals(0, Https.keep("max-age=never", 9000, 1000));
        assertEquals(0, Https.keep(null, 0, 1000));
        assertEquals(0, Https.keep(null, 1000, 9000));
    }

    /** One byte for each read, and some time passes. */
    private InputStream drip(long stepMs) {
        return new InputStream() {
            @Override
            public int read() {
                now += stepMs;
                return 1;
            }

            @Override
            public int read(byte[] to, int from, int count) {
                to[from] = (byte) read();
                return 1;
            }
        };
    }

    private long now;

    @Test
    public void aServerThatDripsIsLeft() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertThrows(IOException.class,
                () -> Https.copy(drip(10000), out, 65536, null, Pace.total(() -> now, 30000)));
        assertEquals(30000, now);
        now = 0;
        assertThrows(IOException.class,
                () -> Https.copy(drip(10000), out, 65536, null, Pace.atLeast(() -> now, 1000, 60000)));
        assertEquals(60000, now);
    }

    @Test
    public void aLongDownloadMayGoOnWhileEnoughComes() throws Exception {
        Pace pace = Pace.atLeast(() -> now, 1000, 60000);
        long bytes = 0;
        for (int i = 0; i < 100; i++) {
            now += 30000;
            bytes += 600;
            pace.check(bytes);
        }
        now += 60000;
        long same = bytes + 999;
        assertThrows(IOException.class, () -> pace.check(same));
    }
}
