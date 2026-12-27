package com.hadesvault.nexusdrive.core;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.LongConsumer;

import javax.net.ssl.HttpsURLConnection;

/**
 * The only place that makes HTTP requests. HTTPS only, a fixed list of first hosts, limited size and time.
 * All methods block: call them with Exec.fetch(). Cancelling (thread interrupt) stops a transfer between two blocks.
 */
public final class Https {
    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList(
            "api.open-meteo.com", "download.mapsforge.org"));
    /** For connecting and for each single read. */
    private static final int TIMEOUT_MS = 15000;
    /** For a small reply as a whole; checked before each redirect and after each read. */
    private static final int TOTAL_MS = 30000;
    /** A download goes on as long as at least this much comes in each minute. */
    private static final int LEAST_BYTES = 64 * 1024;
    private static final int LEAST_WINDOW_MS = 60000;
    private static final int MAX_REDIRECTS = 3;
    private static final int BLOCK = 32 * 1024;

    private Https() {
    }

    /** Loads a small reply. Fails when it is larger than maxBytes. */
    public static byte[] get(String url, int maxBytes) throws IOException {
        Pace pace = Pace.total(Https::millis, TOTAL_MS);
        HttpsURLConnection c = open(url, "GET", pace);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out, maxBytes, null, pace);
            return out.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    /** Size in bytes that the server gives for a file, or -1 when it does not say. */
    public static long size(String url) throws IOException {
        HttpsURLConnection c = open(url, "HEAD", Pace.total(Https::millis, TOTAL_MS));
        try {
            return c.getContentLengthLong();
        } finally {
            c.disconnect();
        }
    }

    /**
     * Loads a file. It is written next to the target and renamed at the end, so the target is never half done.
     *
     * @param progress gets the bytes loaded so far, on the calling thread; may be null
     */
    public static void download(String url, File target, long maxBytes, LongConsumer progress) throws IOException {
        File part = new File(target.getPath() + ".part");
        HttpsURLConnection c = open(url, "GET", Pace.total(Https::millis, TOTAL_MS));
        boolean done = false;
        try {
            long expected = c.getContentLengthLong();
            if (expected > maxBytes) throw new IOException("too large");
            long got;
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                got = copy(in, out, maxBytes, progress, Pace.atLeast(Https::millis, LEAST_BYTES, LEAST_WINDOW_MS));
                out.getFD().sync();
            }
            if (expected >= 0 && got != expected) throw new IOException("incomplete");
            if (!part.renameTo(target)) throw new IOException("cannot rename");
            done = true;
        } finally {
            c.disconnect();
            if (!done) part.delete();
        }
    }

    private static long millis() {
        return System.nanoTime() / 1000000L;
    }

    private static HttpsURLConnection open(String first, String method, Pace pace) throws IOException {
        URL url = check(new URL(first), true);
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            pace.check(0);
            HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", "NexusDrive");
            // Without this Android unpacks gzip by itself and hides the real length.
            c.setRequestProperty("Accept-Encoding", "identity");
            boolean ok = false;
            try {
                int code = c.getResponseCode();
                if (code == 200) {
                    ok = true;
                    return c;
                }
                String next = c.getHeaderField("Location");
                if (code < 301 || code > 308 || code == 304 || next == null) throw new IOException("HTTP " + code);
                url = check(new URL(url, next), false);
            } finally {
                if (!ok) c.disconnect();
            }
        }
        throw new IOException("too many redirects");
    }

    /** A redirect may lead to a mirror on another host, but never away from HTTPS. */
    static URL check(URL url, boolean first) throws IOException {
        if (!"https".equalsIgnoreCase(url.getProtocol())) throw new IOException("not HTTPS");
        if (url.getUserInfo() != null) throw new IOException("bad address");
        if (url.getPort() != -1 && url.getPort() != 443) throw new IOException("bad port");
        if (first && !HOSTS.contains(url.getHost().toLowerCase(Locale.ROOT))) throw new IOException("host not allowed");
        return url;
    }

    static long copy(InputStream in, OutputStream out, long maxBytes, LongConsumer progress, Pace pace)
            throws IOException {
        byte[] block = new byte[BLOCK];
        long total = 0;
        int n;
        while ((n = in.read(block)) >= 0) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            total += n;
            if (total > maxBytes) throw new IOException("too large");
            pace.check(total);
            out.write(block, 0, n);
            if (progress != null) progress.accept(total);
        }
        return total;
    }
}
