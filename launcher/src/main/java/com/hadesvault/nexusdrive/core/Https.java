/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.pm.PackageManager;
import android.net.Network;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.net.ssl.HttpsURLConnection;

/**
 * The only place that makes HTTP requests. HTTPS only, a fixed list of first hosts, limited size and time.
 * Used for weather and map only (tested). Each connection runs over a network that Internet has chosen.
 * All methods block: call them with Exec.fetch(). Cancelling (thread interrupt) stops a transfer between two blocks.
 */
public final class Https {
    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList(
            "api.open-meteo.com", "download.mapsforge.org", "tile.openstreetmap.org"));
    /** For connecting and for each single read. */
    private static final int TIMEOUT_MS = 15000;
    /** For a small reply as a whole; checked before each redirect and after each read. */
    private static final int TOTAL_MS = 30000;
    /** A download goes on as long as at least this much comes in each minute. */
    private static final int LEAST_BYTES = 64 * 1024;
    private static final int LEAST_WINDOW_MS = 60000;
    private static final int MAX_REDIRECTS = 3;
    private static final int BLOCK = 32 * 1024;

    /** During a download the file is made safe each time so much has come. */
    private static final long SAVE_BYTES = 16L * 1024 * 1024;
    private static final String NOT_THIS = "If-None-Match";
    private static final String NOT_SINCE = "If-Modified-Since";
    private static final String RANGE = "Range";

    private static volatile Internet internet;
    private static volatile String agent;

    /** The server has answered, but with a refusal. */
    public static final class Refused extends IOException {
        public final int code;

        public Refused(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }

    /** A small reply with what the server says about keeping it. */
    public static final class Page {
        /** Null when the copy that the caller has is still right. */
        public final byte[] body;
        /** How long the server allows to use it without asking again; 0 when it does not say. */
        public final long keepMs;
        /** Marks for the next question; may be empty. */
        public final String etag;
        public final String modified;

        Page(byte[] body, long keepMs, String etag, String modified) {
            this.body = body;
            this.keepMs = keepMs;
            this.etag = etag == null ? "" : etag;
            this.modified = modified == null ? "" : modified;
        }
    }

    private Https() {
    }

    /** Called once by Core. */
    static void use(Internet chooser) {
        internet = chooser;
    }

    /** Loads a small reply. Fails when it is larger than maxBytes. */
    public static byte[] get(String url, int maxBytes) throws IOException {
        Pace pace = Pace.total(Https::millis, TOTAL_MS);
        HttpsURLConnection c = open(url, "GET", pace, Collections.emptyMap());
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out, maxBytes, null, pace);
            return out.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    /**
     * Loads a small reply that is kept. The marks of an old copy may be empty. After success the line stays open for a
     * moment, and the next request to the same server uses it again. That works only because Internet always gives
     * the same object for a network.
     */
    public static Page page(String url, int maxBytes, String etag, String modified) throws IOException {
        Pace pace = Pace.total(Https::millis, TOTAL_MS);
        HttpsURLConnection c = open(url, "GET", pace, marks(etag, modified));
        boolean done = false;
        try {
            byte[] body = null;
            if (c.getResponseCode() != HttpsURLConnection.HTTP_NOT_MODIFIED) {
                try (InputStream in = c.getInputStream()) {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    copy(in, out, maxBytes, null, pace);
                    body = out.toByteArray();
                }
            }
            Page p = new Page(body, keep(c.getHeaderField("Cache-Control"), c.getExpiration(), c.getDate()),
                    c.getHeaderField("ETag"), c.getHeaderField("Last-Modified"));
            done = true;
            return p;
        } finally {
            if (!done) c.disconnect();
        }
    }

    /**
     * How long a reply may be kept, from its headers.
     *
     * @param expires and date in milliseconds UTC, 0 when missing
     */
    static long keep(String control, long expires, long date) {
        if (control != null) {
            for (String part : control.toLowerCase(Locale.ROOT).split(",")) {
                String p = part.trim();
                if (!p.startsWith("max-age=")) continue;
                try {
                    return Math.max(0, Math.min(Integer.MAX_VALUE, Long.parseLong(p.substring(8)))) * 1000;
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }
        return expires > 0 && date > 0 ? Math.max(0, expires - date) : 0;
    }

    /** Size in bytes that the server gives for a file, or -1 when it does not say. */
    public static long size(String url) throws IOException {
        HttpsURLConnection c = open(url, "HEAD", Pace.total(Https::millis, TOTAL_MS), Collections.emptyMap());
        try {
            return c.getContentLengthLong();
        } finally {
            c.disconnect();
        }
    }

    /** The first bytes of a file and the size of the whole; see beginning(). */
    public static final class Beginning {
        public final byte[] body;
        /** -1 when the server does not say. */
        public final long size;

        public Beginning(byte[] body, long size) {
            this.body = body;
            this.size = size;
        }
    }

    /** Loads only the first bytes of a file. */
    public static Beginning beginning(String url, int bytes) throws IOException {
        HttpsURLConnection c = open(url, "GET", Pace.total(Https::millis, TOTAL_MS),
                Collections.singletonMap(RANGE, "bytes=0-" + (bytes - 1)));
        boolean part = false;
        try {
            part = c.getResponseCode() == HttpsURLConnection.HTTP_PARTIAL;
            byte[] out = new byte[bytes];
            int at = 0;
            try (InputStream in = c.getInputStream()) {
                int n;
                while (at < bytes && (n = in.read(out, at, bytes - at)) > 0) at += n;
                // To the end, so that the line can be used for the next question.
                if (part) while (in.read() >= 0) if (++at > 2 * bytes) break;
                // Closing would read the rest of a whole file.
                if (!part) c.disconnect();
            }
            return new Beginning(Arrays.copyOf(out, Math.min(at, bytes)),
                    part ? PartMark.totalOf(c.getHeaderField("Content-Range")) : c.getContentLengthLong());
        } finally {
            if (!part) c.disconnect();
        }
    }

    /** Called after each block of a download, on the thread of the download. It may wait, and it may end it. */
    public interface Step {
        /** @param bytes of the whole file so far */
        void at(long bytes) throws IOException;
    }

    /**
     * Loads a file. It is written next to the target and renamed at the end, so the target is never half done. After an
     * interruption the first part stays (see forget()), and the next call goes on there if the file on the server is
     * still the same; else it begins again.
     */
    public static void download(String url, File target, long maxBytes, Step step) throws IOException {
        File part = part(target);
        File markFile = mark(target);
        PartMark mark = read(markFile);
        long from = mark == null ? 0 : mark.from(part.length());
        Map<String, String> ask = new HashMap<>();
        if (from > 0) {
            ask.put(RANGE, "bytes=" + from + "-");
            ask.put("If-Range", mark.version);
        }
        boolean keep = false;
        HttpsURLConnection c = null;
        try {
            // Not reached: that says nothing about the part that we have.
            keep = mark != null;
            c = open(url, "GET", Pace.total(Https::millis, TOTAL_MS), ask);
            if (c.getResponseCode() == HttpsURLConnection.HTTP_PARTIAL) {
                keep = mark != null && mark.continues(c.getHeaderField("Content-Range"), from);
                if (!keep) throw new IOException("another part");
            } else {
                from = 0;
                long total = c.getContentLengthLong();
                mark = PartMark.of(c.getHeaderField("Last-Modified"), c.getHeaderField("ETag"), total);
                markFile.delete();
                try (FileOutputStream empty = new FileOutputStream(part)) {
                    empty.getFD().sync();
                }
                keep = mark != null;
                if (keep) write(markFile, mark);
                if (total > maxBytes) {
                    keep = false;
                    throw new IOException("too large");
                }
            }
            long expected = mark == null ? c.getContentLengthLong() : mark.total;
            try (RandomAccessFile cut = new RandomAccessFile(part, "rw")) {
                cut.setLength(from);
            }
            long before = from;
            long got;
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part, true)) {
                long[] saved = {0};
                got = before + copy(in, out, maxBytes - before, n -> {
                    if (n - saved[0] >= SAVE_BYTES) {
                        saved[0] = n;
                        out.getFD().sync();
                    }
                    if (step != null) step.at(before + n);
                }, Pace.atLeast(Https::millis, LEAST_BYTES, LEAST_WINDOW_MS));
                out.getFD().sync();
            }
            if (expected >= 0 && got != expected) throw new IOException("incomplete");
            keep = false;
            if (!part.renameTo(target)) throw new IOException("cannot rename");
        } catch (Refused e) {
            keep = keep && e.code >= 500;
            throw e;
        } finally {
            if (c != null) c.disconnect();
            if (!keep) forget(target);
        }
    }

    /** Bytes of an interrupted download that can still be used. */
    public static long waiting(File target) {
        return mark(target).isFile() ? part(target).length() : 0;
    }

    /** Deletes what an interrupted download has left. */
    public static void forget(File target) {
        mark(target).delete();
        part(target).delete();
    }

    private static File part(File target) {
        return new File(target.getPath() + ".part");
    }

    private static File mark(File target) {
        return new File(target.getPath() + ".mark");
    }

    private static PartMark read(File file) {
        if (!file.isFile() || file.length() > 1000) return null;
        try {
            return PartMark.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    private static void write(File file, PartMark mark) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(mark.text().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
    }

    private static long millis() {
        return System.nanoTime() / 1000000L;
    }

    private static Map<String, String> marks(String etag, String modified) {
        Map<String, String> out = new HashMap<>();
        if (!etag.isEmpty()) out.put(NOT_THIS, etag);
        if (!modified.isEmpty()) out.put(NOT_SINCE, modified);
        return out;
    }

    /** @param ask further headers of the request; they decide which answers count as good */
    private static HttpsURLConnection open(String first, String method, Pace pace, Map<String, String> ask)
            throws IOException {
        URL url = check(new URL(first), true);
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            HttpsURLConnection c = connect(url, method, pace, ask);
            boolean ok = false;
            try {
                int code = c.getResponseCode();
                boolean asked = ask.containsKey(NOT_THIS) || ask.containsKey(NOT_SINCE);
                if (code == 200 || code == 304 && asked || code == 206 && ask.containsKey(RANGE)) {
                    ok = true;
                    return c;
                }
                String next = c.getHeaderField("Location");
                if (code < 301 || code > 308 || code == 304 || next == null) throw new Refused(code);
                url = check(new URL(url, next), false);
            } finally {
                if (!ok) c.disconnect();
            }
        }
        throw new IOException("too many redirects");
    }

    /** Reaches the server over the best network, or else over the next ones. */
    private static HttpsURLConnection connect(URL url, String method, Pace pace, Map<String, String> ask)
            throws IOException {
        Internet chooser = internet;
        List<Network> ways = chooser == null ? Collections.singletonList(null) : chooser.ways();
        IOException last = new IOException("no network");
        for (Network way : ways) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            pace.check(0);
            HttpsURLConnection c = (HttpsURLConnection) (way == null ? url.openConnection() : way.openConnection(url));
            c.setRequestMethod(method);
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent", agent());
            // Without this Android unpacks gzip by itself and hides the real length.
            c.setRequestProperty("Accept-Encoding", "identity");
            for (Map.Entry<String, String> h : ask.entrySet()) c.setRequestProperty(h.getKey(), h.getValue());
            try {
                c.getResponseCode();
                if (way != null) chooser.worked(way);
                return c;
            } catch (IOException e) {
                c.disconnect();
                // Stopped by us: that says nothing about the network.
                if (Thread.currentThread().isInterrupted()) throw e;
                if (way != null) chooser.didNotWork(way);
                last = e;
            }
        }
        throw last;
    }

    private static String agent() {
        String a = agent;
        Internet chooser = internet;
        if (a != null || chooser == null) return a == null ? agent("") : a;
        try {
            a = agent(chooser.app().getPackageManager().getPackageInfo(chooser.app().getPackageName(), 0).versionName);
        } catch (PackageManager.NameNotFoundException e) {
            a = agent("");
        }
        agent = a;
        return a;
    }

    /** Servers want to know which app asks and where its makers can be found. Only the numbers of the version go out. */
    static String agent(String version) {
        String number = version == null ? "" : version.split("-", 2)[0];
        return (number.isEmpty() ? "NexusDrive" : "NexusDrive/" + number)
                + " (+https://nexus.hadesvault.com)";
    }

    /** A redirect may lead to a mirror on another host, but never away from HTTPS. */
    static URL check(URL url, boolean first) throws IOException {
        if (!"https".equalsIgnoreCase(url.getProtocol())) throw new IOException("not HTTPS");
        if (url.getUserInfo() != null) throw new IOException("bad address");
        if (url.getPort() != -1 && url.getPort() != 443) throw new IOException("bad port");
        if (first && !HOSTS.contains(url.getHost().toLowerCase(Locale.ROOT))) throw new IOException("host not allowed");
        return url;
    }

    static long copy(InputStream in, OutputStream out, long maxBytes, Step progress, Pace pace)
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
            if (progress != null) progress.at(total);
        }
        return total;
    }
}
