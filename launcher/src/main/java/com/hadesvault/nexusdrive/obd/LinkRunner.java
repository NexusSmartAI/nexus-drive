/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The work of the link from connecting to closing, on the link's own thread. Asks one thing at a time, waits when
 * nothing is due, and tries again with growing pauses. stop() may come from any thread at any moment.
 */
final class LinkRunner implements Runnable, ElmSession.Watch {
    interface Connector {
        /** Prepares a connection without connecting yet. */
        Connection create() throws IOException;
    }

    /** Time, as an interface so that tests do not have to wait. */
    interface Clock {
        long now();

        /** Like lock.wait(ms); the caller holds the lock. */
        void waitOn(Object lock, long ms) throws InterruptedException;
    }

    /** Things that are read once, when a screen asks for them. */
    enum Task { FAULTS, READINESS, VEHICLE_ID, CAR_FACTS }

    private static final long CONNECT_MS = 20_000;
    /** After this many failures in a row the car is asked the basic question again. */
    private static final int DOUBT = 5;
    /** A connection that lasted this long was a good one: start again with short pauses. */
    private static final long GOOD_MS = 30_000;

    private static final long SETUP_PAUSE_MS = 5000;

    private final Connector connector;
    private final LinkBoard board;
    private final Clock clock;
    private final Runnable changed;
    private final Consumer<Throwable> faults;
    private final Backoff adapterPause = Backoff.adapter();

    private final Object lock = new Object();
    private final Set<Task> tasks = EnumSet.noneOf(Task.class);
    private List<Metric> chosen = Collections.emptyList();
    private Metric focus;
    private PollScheduler.Rate rate = PollScheduler.Rate.WIDGET;
    private boolean planChanged = true;
    private boolean poke;
    private boolean retry;

    private volatile boolean stopped;
    private volatile Connection current;
    /** Moment at which the running step is overdue, or 0. */
    private volatile long deadline;

    /**
     * @param changed called on the link's thread after each change of the board
     * @param faults  gets unexpected runtime exceptions
     */
    LinkRunner(Connector connector, LinkBoard board, Clock clock, Runnable changed, Consumer<Throwable> faults) {
        this.connector = connector;
        this.board = board;
        this.clock = clock;
        this.changed = changed;
        this.faults = faults;
    }

    /** Sets what is visible. Any thread. At WIDGET rate only the chosen values are read, otherwise all. */
    void plan(Collection<Metric> chosen, Metric focus, PollScheduler.Rate rate) {
        synchronized (lock) {
            this.chosen = new ArrayList<>(chosen);
            this.focus = focus;
            this.rate = rate;
            planChanged = true;
            poke = true;
            lock.notifyAll();
        }
        board.focus(focus);
    }

    /** Any thread. A task that is already waiting is not added twice. */
    void request(Task task) {
        synchronized (lock) {
            tasks.add(task);
            poke = true;
            lock.notifyAll();
        }
    }

    /** Any thread. An answer that is still on its way is thrown away. */
    void cancel(Task task) {
        synchronized (lock) {
            tasks.remove(task);
        }
    }

    boolean waiting(Task task) {
        synchronized (lock) {
            return tasks.contains(task);
        }
    }

    /** Ends the present pause between attempts. */
    void retryNow() {
        synchronized (lock) {
            retry = true;
            lock.notifyAll();
        }
    }

    /** Ends everything. Returns the connection to close, or null; closing may block, so it is left to the caller. */
    Connection stop() {
        stopped = true;
        synchronized (lock) {
            lock.notifyAll();
        }
        return current;
    }

    /** Any thread, about once a second. Returns a connection that hangs and must be closed, or null. */
    Connection stalled() {
        long limit = deadline;
        return limit != 0 && clock.now() > limit ? current : null;
    }

    @Override
    public void arm(long limitMs) {
        deadline = clock.now() + limitMs;
    }

    @Override
    public void disarm() {
        deadline = 0;
    }

    @Override
    public void pause(long ms) throws InterruptedException {
        sleep(ms, false);
    }

    @Override
    public void run() {
        try {
            while (!stopped) attempt();
        } catch (InterruptedException e) {
            // stop() was called.
        } finally {
            phase(Phase.OFF);
        }
    }

    private void attempt() throws InterruptedException {
        long began = clock.now();
        Phase after = Phase.RETRY;
        synchronized (lock) {
            retry = false;
        }
        try {
            phase(Phase.CONNECTING);
            current = connector.create();
            // stop() may have come before there was anything to close.
            if (stopped) return;
            arm(CONNECT_MS);
            current.connect();
            disarm();
            ElmSession session = new ElmSession(current.gate(), current.input(), this);
            session.start();
            serve(session);
        } catch (SetupException e) {
            after = e.phase;
        } catch (IOException e) {
            board.dropped();
        } catch (RuntimeException e) {
            board.dropped();
            faults.accept(e);
        } finally {
            disarm();
            Connection c = current;
            current = null;
            if (c != null) c.close();
        }
        if (stopped) return;
        if (clock.now() - began > GOOD_MS && after == Phase.RETRY) adapterPause.reset();
        phase(after);
        // Setup problems are noticed without using the radio, so looking again soon costs nothing.
        sleep(after.needsUser() ? SETUP_PAUSE_MS : adapterPause.next(), false);
    }

    /** The adapter works. Looks for the car again and again, and reads while the car answers. */
    private void serve(ElmSession session) throws IOException, InterruptedException {
        Backoff pause = Backoff.car();
        while (!stopped) {
            phase(Phase.WAITING_CAR);
            board.value(Metric.BATTERY, session.voltage(), clock.now());
            changed.run();
            if (discover(session)) {
                pause.reset();
                phase(Phase.CONNECTED);
                poll(session);
            } else {
                sleep(pause.next(), false);
            }
        }
    }

    private boolean discover(ElmSession session) throws IOException, InterruptedException {
        PidSet pids = new PidSet();
        if (!pids.add(0, session.findCar())) return false;
        for (int block = pids.blockAfter(0); block > 0 && !stopped; block = pids.blockAfter(block)) {
            String command = PidSet.command(block);
            // A list that got lost would hide values, so it is asked for once more.
            if (!pids.add(block, session.ask(command)) && !pids.add(block, session.ask(command))) break;
        }
        board.car(session.protocol(), pids.metrics());
        synchronized (lock) {
            planChanged = true;
        }
        return true;
    }

    /** Reads until the car falls silent. */
    private void poll(ElmSession session) throws IOException, InterruptedException {
        PollScheduler scheduler = new PollScheduler();
        int silent = 0;
        while (!stopped) {
            replan(scheduler);
            Task task = nextTask();
            if (task != null) {
                perform(session, task);
                continue;
            }
            Metric m = scheduler.next(clock.now());
            if (m == null) {
                sleep(scheduler.pause(clock.now()), true);
                continue;
            }
            long asked = clock.now();
            boolean carLost = false;
            double value;
            if (m.fromAdapter()) {
                value = session.voltage();
            } else {
                Reply reply = session.ask(m.command());
                value = m.read(reply);
                carLost = reply.status == Reply.Status.NO_CAR;
                silent = reply.ok() ? 0 : silent + 1;
            }
            long now = clock.now();
            board.value(m, value, now);
            if (Double.isNaN(value)) scheduler.missed(m, now, now - asked);
            else scheduler.answered(m, now, now - asked);
            board.keep(Math.max(15_000, 5 * scheduler.longestInterval() / 2));
            changed.run();
            if (carLost) return;
            if (silent >= DOUBT) {
                if (!session.ask("0100").ok()) return;
                silent = 0;
            }
        }
    }

    private void replan(PollScheduler scheduler) {
        List<Metric> offered = board.metrics();
        synchronized (lock) {
            if (!planChanged) return;
            planChanged = false;
            List<Metric> wanted = new ArrayList<>(offered);
            if (rate == PollScheduler.Rate.WIDGET) wanted.retainAll(chosen);
            scheduler.plan(wanted, focus, rate);
        }
    }

    private Task nextTask() {
        synchronized (lock) {
            return tasks.isEmpty() ? null : tasks.iterator().next();
        }
    }

    private void perform(ElmSession session, Task task) throws IOException, InterruptedException {
        Runnable store = () -> { };
        try {
            switch (task) {
                case FAULTS:
                    FaultCodes stored = FaultCodes.of(session.ask("03"));
                    FaultCodes pending = FaultCodes.of(session.ask("07"));
                    FaultCodes permanent = FaultCodes.of(session.ask("0A"));
                    store = () -> board.faults(stored, pending, permanent);
                    break;
                case READINESS:
                    Readiness readiness = Readiness.of(session.ask("0101"));
                    store = () -> board.readiness(readiness);
                    break;
                case VEHICLE_ID:
                    String id = VehicleId.of(session.ask("0902"));
                    store = () -> board.vehicleId(id);
                    break;
                case CAR_FACTS:
                    Map<String, Object> facts = CarFacts.read(session, clock::now);
                    store = () -> board.facts(facts);
                    break;
            }
        } finally {
            // Also after a fault: a question that upsets the adapter must not come back after each reconnect.
            synchronized (lock) {
                if (tasks.remove(task)) store.run();
            }
        }
        changed.run();
    }

    private void phase(Phase p) {
        board.phase(p);
        changed.run();
    }

    /** @param forWork true when a new plan or task ends the pause too */
    private void sleep(long ms, boolean forWork) throws InterruptedException {
        long end = clock.now() + ms;
        synchronized (lock) {
            while (!stopped && !retry && !(forWork && poke)) {
                long left = end - clock.now();
                if (left <= 0) break;
                clock.waitOn(lock, left);
            }
            retry = false;
            if (forWork) poke = false;
        }
    }
}
