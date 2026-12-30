/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.HomeListener;
import com.hadesvault.nexusdrive.core.Internet;
import com.hadesvault.nexusdrive.core.Listeners;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Registry;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Brings the map of the country in which the car is, without a question. It looks soon after the home screen has come. Until
 * the map is there it goes on behind other apps too, because home may be seen only for a moment on each drive; after that it
 * looks now and then while home is shown. The country is found
 * inside the app, so the position goes to nobody. Main thread only.
 */
final class AutoMap implements HomeListener, PositionSource.Listener {
    /** The player has more important work in the first minutes. Without any map it waits less. */
    private static final long FIRST_MS = 3 * 60_000;
    private static final long NO_MAP_MS = 45_000;
    private static final long SOON_MS = 20_000;
    private static final long MINUTE_MS = 60_000;
    private static final long REST_MS = 15 * 60_000;
    /** So long GPS may take to become sure; then a pause. */
    private static final long PLACE_MS = 3 * 60_000;
    /** Behind another app Android gives positions rarely, so there a sure one counts for so long. */
    private static final long KNOWN_MS = 30 * 60_000;
    private static final long[] AGAIN_MS = {MINUTE_MS, 2 * MINUTE_MS, 5 * MINUTE_MS, 15 * MINUTE_MS};
    /** The answer of a search counts in this surrounding (degrees) until the app starts again. */
    private static final double NEAR = 0.25;

    private static final class Look {
        Countries.Guess guess;
        final List<AutoRules.Here> here = new ArrayList<>();
        PendingMap pending;
    }

    private final Registry registry;
    private final Listeners changed = new Listeners();
    private final SurePlace place = new SurePlace();
    private AutoRules.Phase phase = AutoRules.Phase.PLACE;
    private PendingMap interrupted;
    /** What is being loaded, or was last. */
    private PendingMap loading;
    private boolean home;
    private long notBefore = -1;
    /** When the next look is planned. */
    private long dueMs;
    /** When the place was sure the last time; 0: not yet. */
    private long sureMs;
    private Cancel timer = Cancel.NONE;
    private Cancel gps = Cancel.NONE;
    private Cancel net = Cancel.NONE;
    private Cancel work = Cancel.NONE;
    private Cancel transfer = Cancel.NONE;
    private boolean working;
    private int failures;
    private int unclear;
    private AutoRules.Phase answer;
    private double answerLat;
    private double answerLon;

    AutoMap(Registry registry) {
        this.registry = registry;
    }

    private Core core() {
        return registry.core();
    }

    AutoRules.Phase phase() {
        return core().settings().get(MapKeys.AUTO) || phase == AutoRules.Phase.LOADING ? phase : AutoRules.Phase.OFF;
    }

    /** The download that waits for going on, or null. */
    PendingMap interrupted() {
        return interrupted;
    }

    Cancel listen(Runnable r) {
        return changed.add(r);
    }

    @Override
    public void shown(Activity ignored) {
        if (home) return;
        home = true;
        long now = Core.elapsed();
        if (notBefore < 0) {
            notBefore = now + (core().settings().get(MapKeys.SOURCE) == MapKeys.Source.NONE ? NO_MAP_MS : FIRST_MS);
        } else if (gps != Cancel.NONE) {
            // It is looking for the place just now.
            return;
        }
        plan(Math.max(SOON_MS, (phase == AutoRules.Phase.LATER ? dueMs : notBefore) - now));
    }

    @Override
    public void hidden(Activity ignored) {
        home = false;
        // A search is short and ends by itself; a download goes on.
        if (AutoRules.goesOn(phase)) return;
        timer.cancel();
        endListening();
    }

    /** The user has changed something: look again soon, also at what was settled. */
    void again() {
        answer = null;
        failures = 0;
        notBefore = 0;
        plan(1000);
    }

    /** The user has chosen this map from the list and has seen its size. */
    void byHand(String path, long size) {
        core().settings().set(MapKeys.NOT_WANTED, "");
        timer.cancel();
        endListening();
        load(new PendingMap(path, size, true));
    }

    /** From the settings: go on with what was stopped. */
    void goOn() {
        core().settings().set(MapKeys.NOT_WANTED, "");
        again();
    }

    /** From the settings: stops the download that runs, and it does not begin again by itself. */
    void stop() {
        MapTransfer t = MapStore.get(core()).transfer;
        if (!t.path().isEmpty()) core().settings().set(MapKeys.NOT_WANTED, t.path());
        interrupted = loading;
        // First, so that the end of the transfer is not taken for a success.
        set(AutoRules.Phase.STOPPED);
        t.stop();
        next(REST_MS);
    }

    /** The switch was put off: ends what was begun without a question. A map that the user has chosen goes on. */
    void stopOwn() {
        MapTransfer t = MapStore.get(core()).transfer;
        if (!t.running() || loading == null || loading.byHand) return;
        interrupted = loading;
        set(AutoRules.Phase.STOPPED);
        t.stop();
    }

    private void plan(long ms) {
        timer.cancel();
        dueMs = Core.elapsed() + ms;
        timer = core().exec().later(ms, this::begin);
    }

    private void endListening() {
        gps.cancel();
        gps = Cancel.NONE;
        net.cancel();
        net = Cancel.NONE;
    }

    private void set(AutoRules.Phase next) {
        if (phase == next) return;
        phase = next;
        changed.fire();
    }

    private void begin() {
        endListening();
        if (working) return;
        if (MapStore.get(core()).transfer.running()) {
            plan(MINUTE_MS);
            return;
        }
        if (!home && sureMs > 0 && Core.elapsed() - sureMs < KNOWN_MS) {
            look(true);
            return;
        }
        place.reset();
        // When GPS does not find the place, a download that was begun can go on all the same.
        timer = core().exec().later(PLACE_MS, () -> look(false));
        gps = core().position().listen(this);
    }

    @Override
    public void onFix(Fix fix) {
        if (place.add(fix.latitude, fix.longitude, fix.accuracy, fix.elapsedMs)) {
            sureMs = Core.elapsed();
            look(true);
        }
    }

    @Override
    public void onState(PositionSource.State state) {
        if (state == PositionSource.State.SEARCHING) place.reset();
    }

    private void look(boolean known) {
        timer.cancel();
        endListening();
        if (working) return;
        double lat = place.latitude();
        double lon = place.longitude();
        working = true;
        work = core().exec().load(() -> look(known, lat, lon), found -> {
            working = false;
            decide(found, lat, lon);
        }, e -> {
            working = false;
            plan(REST_MS);
        });
    }

    /** In the background. */
    private Look look(boolean known, double lat, double lon) throws IOException {
        Look out = new Look();
        File folder = MapTransfer.folder(core());
        out.pending = MapTransfer.pending(folder);
        if (!known) return out;
        try (Reader in = new InputStreamReader(core().app().getResources().openRawResource(R.raw.map_countries),
                StandardCharsets.UTF_8)) {
            out.guess = Countries.read(in).at(lat, lon);
        }
        MapTransfer.downloaded(folder, core().settings().get(MapKeys.REGION));
        for (MapShelf.Item i : MapShelf.items(folder)) {
            byte[] first = new byte[MapBox.BYTES];
            try (FdBytes bytes = MapStore.open(i.file)) {
                bytes.read(0, first, 0, first.length);
            } catch (IOException e) {
                continue;
            }
            MapBox box = MapBox.read(first);
            if (box != null && box.holds(lat, lon)) out.here.add(new AutoRules.Here(i.path, box.edge(lat, lon)));
        }
        return out;
    }

    private void decide(Look l, double lat, double lon) {
        interrupted = l.pending;
        if (l.guess != null && l.guess.clear) {
            core().settings().set(CoreKeys.TRAFFIC,
                    l.guess.best.drivesLeft ? CoreKeys.Traffic.LEFT : CoreKeys.Traffic.RIGHT);
        }
        unclear = l.guess != null && !l.guess.clear ? unclear + 1 : 0;
        AutoRules.Facts f = new AutoRules.Facts();
        f.auto = core().settings().get(MapKeys.AUTO);
        f.source = core().settings().get(MapKeys.SOURCE);
        f.region = core().settings().get(MapKeys.REGION);
        f.guess = l.guess;
        f.here = l.here;
        f.pending = l.pending;
        f.notWanted = core().settings().get(MapKeys.NOT_WANTED);
        f.internet = core().internet().state() != Internet.State.NONE;
        f.asked = answer != null && Math.abs(lat - answerLat) < NEAR && Math.abs(lon - answerLon) < NEAR;
        f.unclear = unclear;
        MapStore store = MapStore.get(core());
        if (store.transfer.running()) {
            next(MINUTE_MS);
            return;
        }
        AutoRules r = AutoRules.of(f);
        set(r.phase == AutoRules.Phase.NOT_OFFERED && answer != null ? answer : r.phase);
        switch (r.act) {
            case USE:
                store.use(r.path);
                next(REST_MS);
                break;
            case RESUME:
                load(l.pending);
                break;
            case FIND:
                find(l.guess.best, lat, lon);
                break;
            default:
                next(r.phase == AutoRules.Phase.PLACE ? 5 * MINUTE_MS : REST_MS);
                if (r.phase == AutoRules.Phase.INTERNET) waitForInternet();
        }
    }

    /** Listens to Android and not to a clock. */
    private void waitForInternet() {
        net.cancel();
        net = core().internet().listen(came -> {
            if (came) plan(SOON_MS);
        });
    }

    private void next(long ms) {
        if (home || AutoRules.goesOn(phase)) plan(ms);
    }

    private void find(Country country, double lat, double lon) {
        working = true;
        work = core().exec().fetch(() -> new MapFinder(MapFinder.REAL, TransferRules.AUTO_BYTES)
                .find(country, lat, lon), found -> {
            working = false;
            failures = 0;
            boolean there = found.path.equals(core().settings().get(MapKeys.REGION))
                    && core().settings().get(MapKeys.SOURCE) == MapKeys.Source.DOWNLOADED;
            if (there || found.path.equals(core().settings().get(MapKeys.NOT_WANTED))) {
                settle(there ? AutoRules.Phase.DONE : AutoRules.Phase.STOPPED, lat, lon);
            } else if (found.mark().equals(core().settings().get(MapKeys.UNREADABLE))) {
                settle(AutoRules.Phase.UNREADABLE, lat, lon);
            } else {
                load(found);
            }
        }, e -> {
            working = false;
            if (e instanceof MapFormatException) {
                settle(((MapFormatException) e).code.equals("too_large") ? AutoRules.Phase.TOO_LARGE
                        : AutoRules.Phase.NOT_OFFERED, lat, lon);
            } else {
                failed();
            }
        });
    }

    private void settle(AutoRules.Phase result, double lat, double lon) {
        answer = result;
        answerLat = lat;
        answerLon = lon;
        set(result);
        next(REST_MS);
    }

    private void failed() {
        set(AutoRules.Phase.LATER);
        next(AGAIN_MS[Math.min(failures++, AGAIN_MS.length - 1)]);
        if (core().internet().state() == Internet.State.NONE) waitForInternet();
    }

    private void load(PendingMap map) {
        MapTransfer t = MapStore.get(core()).transfer;
        // The user may have begun something else, or changed his mind, while the search ran.
        if (t.running() || !map.byHand && !core().settings().get(MapKeys.AUTO)) {
            next(MINUTE_MS);
            return;
        }
        set(AutoRules.Phase.LOADING);
        transfer.cancel();
        loading = map;
        t.download(map);
        long[] best = {0};
        transfer = t.listen(() -> {
            if (t.running()) {
                // Something comes: after the next interruption begin with short pauses again.
                if (best[0] == 0) best[0] = t.doneBytes();
                else if (t.doneBytes() - best[0] > 4 * TransferRules.MB) failures = 0;
                return;
            }
            transfer.cancel();
            interrupted = map;
            if (phase == AutoRules.Phase.STOPPED) return;
            if (t.fault() == null) {
                interrupted = null;
                set(AutoRules.Phase.DONE);
                next(REST_MS);
            } else if (t.fault().equals("no_space")) {
                set(AutoRules.Phase.NO_SPACE);
                next(REST_MS);
            } else if (AutoRules.unreadable(t.fault())) {
                // The whole file has come and is of no use. It costs the data of the phone, so the same one never comes again
                // by itself. The next search finds out whether the server has another one by then.
                interrupted = null;
                core().settings().set(MapKeys.UNREADABLE, map.mark());
                set(AutoRules.Phase.UNREADABLE);
                next(REST_MS);
            } else {
                failed();
            }
        });
    }

    void collect(DiagnosticsSource.Out out) {
        out.code("auto", phase().name().toLowerCase(Locale.ROOT));
        out.number("auto_failures", failures);
    }
}
