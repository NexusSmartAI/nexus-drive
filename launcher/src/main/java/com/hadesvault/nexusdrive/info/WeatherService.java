package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.net.ConnectivityManager;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Https;
import com.hadesvault.nexusdrive.core.PositionSource;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;

/** Gives WeatherFeed its clock, network and cache file. One object, so that the 30 minutes outlive the widget. */
final class WeatherService implements WeatherFeed.Env {
    private static WeatherService one;

    final WeatherFeed feed;
    private final Core core;
    private final File file;

    private WeatherService(Core core) {
        this.core = core;
        this.file = new File(core.app().getCacheDir(), "info_weather");
        this.feed = new WeatherFeed(this);
    }

    static WeatherService get(Core core) {
        if (one == null) one = new WeatherService(core);
        return one;
    }

    static void collect(DiagnosticsSource.Out out) {
        out.flag("weather_used", one != null);
        if (one == null) return;
        out.code("weather_need", one.feed.need().name().toLowerCase(Locale.ROOT));
        out.number("weather_failures", one.feed.failures());
        WeatherStored s = one.feed.stored();
        if (s != null) out.number("weather_age_minutes", s.age(one.wallMs(), one.elapsedMs()) / 60000);
    }

    @Override
    public long wallMs() {
        return System.currentTimeMillis();
    }

    @Override
    public long elapsedMs() {
        return Core.elapsed();
    }

    @Override
    public boolean online() {
        ConnectivityManager m = (ConnectivityManager) core.app().getSystemService(Context.CONNECTIVITY_SERVICE);
        return m != null && m.getActiveNetwork() != null;
    }

    @Override
    public Cancel later(long delayMs, Runnable r) {
        return core.exec().later(delayMs, r);
    }

    @Override
    public PositionSource position() {
        return core.position();
    }

    @Override
    public Cancel load(Consumer<WeatherStored> done) {
        return core.exec().load(this::read, done, e -> done.accept(null));
    }

    @Override
    public Cancel fetch(double lat, double lon, Consumer<WeatherStored> done, Runnable failed) {
        return core.exec().fetch(() -> {
            byte[] body = Https.get(WeatherReport.url(lat, lon), WeatherReport.MAX_BYTES);
            WeatherStored s = new WeatherStored(wallMs(), elapsedMs(), lat, lon, body);
            write(s);
            return s;
        }, done, e -> failed.run());
    }

    private WeatherStored read() throws IOException {
        long size = file.length();
        if (size <= 0 || size > WeatherStored.MAX_FILE) return null;
        byte[] all = new byte[(int) size];
        try (FileInputStream in = new FileInputStream(file)) {
            int at = 0;
            int n;
            while (at < all.length && (n = in.read(all, at, all.length - at)) > 0) at += n;
            if (at < all.length) throw new IOException("short file");
        }
        return WeatherStored.decode(all);
    }

    /** A cache that cannot be written is no reason to hide a good report. */
    private void write(WeatherStored s) {
        File part = new File(file.getPath() + ".part");
        try (FileOutputStream out = new FileOutputStream(part)) {
            out.write(s.encode());
        } catch (IOException e) {
            core.report("weather_cache", e);
            part.delete();
            return;
        }
        if (!part.renameTo(file)) part.delete();
    }
}
