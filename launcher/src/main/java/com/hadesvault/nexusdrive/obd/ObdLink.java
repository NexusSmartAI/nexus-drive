/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.StatusBoard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The one link to the adapter, shared by the widget and the screen. It exists only while somebody watches it: the
 * first viewer opens it, the last one closes it. Main thread only.
 */
final class ObdLink {
    /** Viewers are told about new values at most this often. */
    private static final long TELL_MS = 150;
    /** The limits of the link are 4 to 30 s, so this need not be exact. */
    private static final long CHECK_MS = 2000;
    /** An adapter may be paired later. */
    private static final long LOOK_AGAIN_MS = 2 * 60_000;

    private static ObdLink instance;

    private static final class Viewer {
        final PollScheduler.Rate rate;
        final Runnable changed;

        Viewer(PollScheduler.Rate rate, Runnable changed) {
            this.rate = rate;
            this.changed = changed;
        }
    }

    private static final LinkRunner.Clock CLOCK = new LinkRunner.Clock() {
        @Override
        public long now() {
            return Core.elapsed();
        }

        @Override
        public void waitOn(Object lock, long ms) throws InterruptedException {
            lock.wait(ms);
        }
    };

    private final Core core;
    private final Exec.Lane lane;
    private final List<Viewer> viewers = new ArrayList<>();
    private final List<Cancel> settingListeners = new ArrayList<>();
    private LinkBoard board = new LinkBoard();
    private LinkRunner runner;
    private Metric focus;
    private Cancel check = Cancel.NONE;
    /** The look at the paired devices. */
    private Cancel looking = Cancel.NONE;
    /** Null when the user has named the adapter. */
    private AdapterSearch search;
    private Cancel telling = Cancel.NONE;
    /** For a runner that has ended although nobody stopped it, for example after a lack of memory. */
    private final Backoff revive = Backoff.adapter();

    private ObdLink(Core core) {
        this.core = core;
        this.lane = core.exec().lane("obd", 8);
    }

    static ObdLink get(Core core) {
        if (instance == null) instance = new ObdLink(core);
        return instance;
    }

    /** Facts for the diagnostics file. Does not create the link. */
    static void diagnose(DiagnosticsSource.Out out) {
        ObdLink l = instance;
        out.flag("used", l != null);
        if (l == null) return;
        out.code("adapter", l.core.settings().get(ObdKeys.KIND).name().toLowerCase(Locale.ROOT));
        out.code("phase", l.board.phase().code());
        out.code("protocol", l.board.protocol().code);
        out.number("viewers", l.viewers.size());
        out.number("values_offered", l.board.metrics().size());
        out.number("answers", l.board.answers());
        out.number("misses", l.board.misses());
        out.number("drops", l.board.drops());
    }

    /** The state of the link and the two values that tell whether the engine runs. Does not create the link. */
    static Map<String, Object> present() {
        Map<String, Object> out = new LinkedHashMap<>();
        LinkBoard b = instance == null ? new LinkBoard() : instance.board;
        long now = Core.elapsed();
        out.put("phase", b.phase().code());
        out.put("protocol", b.protocol().code);
        out.put(Metric.ENGINE_SPEED.id, b.value(Metric.ENGINE_SPEED, now));
        out.put(Metric.LOAD.id, b.value(Metric.LOAD, now));
        return out;
    }

    /**
     * Keeps the link open until cancelled.
     *
     * @param changed called on the main thread when there is something new; read it from board()
     */
    Cancel watch(PollScheduler.Rate rate, Runnable changed) {
        Viewer v = new Viewer(rate, changed);
        viewers.add(v);
        if (viewers.size() == 1) {
            listenToSettings();
            open();
        } else {
            plan();
        }
        return () -> {
            if (!viewers.remove(v)) return;
            if (viewers.isEmpty()) {
                for (Cancel c : settingListeners) c.cancel();
                settingListeners.clear();
                close();
            } else {
                plan();
            }
        };
    }

    /** The present state. Ask for it again each time: a new connection has a new board. */
    LinkBoard board() {
        return board;
    }

    /** The value that is read most often and whose history is kept, or null. */
    void focus(Metric m) {
        focus = m;
        plan();
    }

    void request(LinkRunner.Task task) {
        if (runner != null) runner.request(task);
    }

    void cancel(LinkRunner.Task task) {
        if (runner != null) runner.cancel(task);
    }

    boolean waiting(LinkRunner.Task task) {
        return runner != null && runner.waiting(task);
    }

    void retryNow() {
        if (runner != null) runner.retryNow();
    }

    private void listenToSettings() {
        Settings s = core.settings();
        settingListeners.add(s.listen(ObdKeys.KIND, this::reopen));
        settingListeners.add(s.listen(ObdKeys.BLUETOOTH, this::reopen));
        settingListeners.add(s.listen(ObdKeys.WIFI, this::reopen));
        for (Key<String> key : ObdKeys.SHOWN) settingListeners.add(s.listen(key, this::plan));
    }

    private void reopen() {
        close();
        open();
        tellNow();
    }

    private void open() {
        board = new LinkBoard();
        search = null;
        AdapterAddress address = ObdKeys.address(core.settings());
        if (address != null) {
            run(() -> AdapterSocket.to(core.app(), address));
            return;
        }
        board.phase(Phase.NO_ADAPTER);
        light();
        if (core.settings().get(ObdKeys.KIND) == AdapterAddress.Kind.AUTO) look();
    }

    /** Without a choice of the user only paired devices with the usual names of an adapter are tried. */
    private void look() {
        String before = core.settings().get(ObdKeys.FOUND);
        looking = core.exec().load(() -> {
            PairedDevices paired = PairedDevices.of(core.app());
            return AdapterSearch.likely(paired.addresses, paired.plain, before);
        }, found -> {
            if (found.isEmpty()) {
                looking = core.exec().later(LOOK_AGAIN_MS, this::look);
                return;
            }
            AdapterSearch s = new AdapterSearch(found);
            search = s;
            run(() -> AdapterSocket.to(core.app(), AdapterAddress.bluetooth(s.next())));
            tellNow();
        }, e -> looking = core.exec().later(LOOK_AGAIN_MS, this::look));
    }

    private void run(LinkRunner.Connector way) {
        board.phase(Phase.CONNECTING);
        LinkRunner[] self = new LinkRunner[1];
        AtomicBoolean pending = new AtomicBoolean();
        LinkRunner r = new LinkRunner(way, board, CLOCK,
                () -> tellSoon(self[0], pending), e -> core.report("obd_link", e));
        self[0] = r;
        runner = r;
        plan();
        // The lane has one thread: an old connection is closed completely before this one starts.
        lane.run(r);
        check = core.exec().later(CHECK_MS, this::check);
        light();
    }

    private void close() {
        check.cancel();
        check = Cancel.NONE;
        looking.cancel();
        looking = Cancel.NONE;
        telling.cancel();
        telling = Cancel.NONE;
        LinkRunner r = runner;
        runner = null;
        if (r != null) {
            closeAside(r.stop());
            lane.clear();
        }
        board = new LinkBoard();
        light();
    }

    private void plan() {
        if (runner == null) return;
        PollScheduler.Rate rate = PollScheduler.Rate.WIDGET;
        for (Viewer v : viewers) {
            if (v.rate == PollScheduler.Rate.DASHBOARD) rate = PollScheduler.Rate.DASHBOARD;
        }
        runner.plan(ObdKeys.shown(core.settings()), rate == PollScheduler.Rate.DASHBOARD ? focus : null, rate);
    }

    /** A blocked Bluetooth read cannot be interrupted; closing the line is the only way to end it. */
    private void check() {
        if (runner == null) return;
        closeAside(runner.stalled());
        if (board.phase() == Phase.OFF) {
            check = core.exec().later(revive.next(), this::reopen);
            return;
        }
        check = core.exec().later(CHECK_MS, this::check);
    }

    private void closeAside(Connection c) {
        if (c == null) return;
        // Closing may block, so not here; but if the queue is full it must still happen.
        if (core.exec().io(c::close) == Cancel.NONE) c.close();
    }

    /**
     * Called by the link's thread. Many changes in a short time become one message.
     *
     * @param pending belongs to this runner, so that a late call of an old one cannot block the new one
     */
    private void tellSoon(LinkRunner from, AtomicBoolean pending) {
        if (!pending.compareAndSet(false, true)) return;
        core.exec().main(() -> {
            if (from != runner) return;
            telling = core.exec().later(TELL_MS, () -> {
                pending.set(false);
                tellNow();
            });
        });
    }

    private void tellNow() {
        if (board.phase() == Phase.CONNECTED) {
            revive.reset();
            if (search != null) {
                search.keep();
                search.again();
                core.settings().set(ObdKeys.FOUND, search.last());
            }
        }
        if (board.phase() == Phase.CONNECTED && !board.metrics().isEmpty()) {
            core.settings().set(ObdKeys.HYBRID, board.metrics().contains(Metric.HYBRID_BATTERY));
        }
        light();
        for (Viewer v : new ArrayList<>(viewers)) v.changed.run();
    }

    private void light() {
        StatusBoard.Level level;
        switch (board.phase()) {
            case CONNECTED:
                level = StatusBoard.Level.ON;
                break;
            case CONNECTING:
            case RETRY:
                // An adapter that was only guessed must not make the light blink for ever.
                level = search == null ? StatusBoard.Level.WAITING : StatusBoard.Level.OFF;
                break;
            case WAITING_CAR:
                level = StatusBoard.Level.WAITING;
                break;
            case NO_PERMISSION:
            case BLUETOOTH_OFF:
            case NOT_PAIRED:
            case NO_LOCAL_NETWORK:
                level = search == null ? StatusBoard.Level.ERROR : StatusBoard.Level.OFF;
                break;
            default:
                level = StatusBoard.Level.OFF;
        }
        core.status().set(StatusBoard.Light.OBD, level);
    }
}
