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
