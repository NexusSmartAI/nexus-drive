/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * The shared executors for disk work and for network work, plus posting to the main thread. Two and three threads, so
 * that a slow server never holds up the disk work. Bounded queues, and the threads end when there is nothing to do.
 */
public final class Exec {
    static final int THREADS = 2;
    static final int QUEUE = 64;
    /** One for a long map transfer, the others for everything short: weather, and at most two pieces of the map. */
    static final int NET_THREADS = 3;
    static final int NET_QUEUE = 8;
    private static final long IDLE_SECONDS = 15;
    /** Somebody waits on the screen for a list, an icon or a piece of the map. Below the screen itself in any case. */
    private static final int SHORT_WORK = Thread.NORM_PRIORITY - 1;
    /** The internet is slower than any processor, and a map transfer must disturb nothing. */
    private static final int LONG_WORK = Thread.MIN_PRIORITY + 1;

    /** The main thread, as an interface so that logic can be tested without Android. */
    public interface Main {
        void post(Runnable r);

        void postDelayed(Runnable r, long delayMs);

        void remove(Runnable r);
    }

    private final Main main;
    private final Consumer<Throwable> errors;
    private final ThreadPoolExecutor io;
    private final ThreadPoolExecutor net;

    /** @param errors receives unexpected faults of background work, also lack of memory; must be thread safe */
    public Exec(Main main, Consumer<Throwable> errors) {
        this.main = main;
        this.errors = errors;
        this.io = pool("nexusdrive-io", THREADS, QUEUE, SHORT_WORK);
        this.net = pool("nexusdrive-net", NET_THREADS, NET_QUEUE, LONG_WORK);
    }

    /** Runs on the main thread, soon. */
    public Cancel main(Runnable r) {
        Job job = new Job(r);
        main.post(job);
        return () -> {
            job.cancel();
            main.remove(job);
        };
    }

    /** Runs once on the main thread after a pause. Cancel it in hide(). */
    public Cancel later(long delayMs, Runnable r) {
        Job job = new Job(r);
        main.postDelayed(job, Math.max(0, delayMs));
        return () -> {
            job.cancel();
            main.remove(job);
        };
    }

    /** Runs in the background. Cancelling prevents the start or interrupts the thread. */
    public Cancel io(Runnable r) {
        return submit(io, r, null);
    }

    /**
     * Loads something from this player in the background and delivers it on the main thread.
     * After cancel() neither callback is called. Lack of memory counts as failed.
     */
    public <T> Cancel load(Callable<T> work, Consumer<T> done, Consumer<Exception> failed) {
        return load(io, work, done, failed);
    }

    /** Like load(), for everything that uses the network or moves a very large file. */
    public <T> Cancel fetch(Callable<T> work, Consumer<T> done, Consumer<Exception> failed) {
        return load(net, work, done, failed);
    }

    private <T> Cancel load(ThreadPoolExecutor pool, Callable<T> work, Consumer<T> done, Consumer<Exception> failed) {
        Job delivery = new Job(null);
        Runnable body = () -> {
            T value;
            try {
                value = work.call();
            } catch (Exception e) {
                if (e instanceof RuntimeException) errors.accept(e);
                deliver(delivery, () -> failed.accept(e));
                return;
            } catch (OutOfMemoryError e) {
                errors.accept(e);
                deliver(delivery, () -> failed.accept(new IOException("no memory", e)));
                return;
            }
            deliver(delivery, () -> done.accept(value));
        };
        Cancel running = submit(pool, body, e -> deliver(delivery, () -> failed.accept(e)));
        return () -> {
            delivery.cancel();
            running.cancel();
        };
    }

    /**
     * A lane with one own thread, for work that would block the shared threads for long
     * (map drawing, the OBD link). At most one per package. The thread ends when idle.
     */
    public Lane lane(String name, int queue) {
        return new Lane(pool("nexusdrive-" + name, 1, queue, SHORT_WORK));
    }

    /** One background thread that runs its work in order. */
    public final class Lane {
        private final ThreadPoolExecutor pool;
        private final Set<Cancel> open = new HashSet<>();

        private Lane(ThreadPoolExecutor pool) {
            this.pool = pool;
        }

        /** When the queue is full the work is dropped and Cancel.NONE is returned. */
        public Cancel run(Runnable r) {
            Cancel[] self = new Cancel[1];
            // The lock makes sure that self is set before a very short job tries to forget it.
            synchronized (open) {
                self[0] = submit(pool, () -> {
                    try {
                        r.run();
                    } finally {
                        forget(self);
                    }
                }, null);
                if (self[0] == Cancel.NONE) return Cancel.NONE;
                open.add(self[0]);
            }
            return () -> {
                self[0].cancel();
                forget(self);
            };
        }

        /** Drops waiting work and interrupts the running one. The lane can be used again. */
        public void clear() {
            Cancel[] all;
            synchronized (open) {
                all = open.toArray(new Cancel[0]);
                open.clear();
            }
            for (Cancel c : all) c.cancel();
        }

        private void forget(Cancel[] self) {
            synchronized (open) {
                open.remove(self[0]);
            }
        }
    }

    private void deliver(Job delivery, Runnable r) {
        main.post(() -> {
            if (!delivery.cancelled) r.run();
        });
    }

    private Cancel submit(ThreadPoolExecutor pool, Runnable r, Consumer<Exception> rejected) {
        Job job = new Job(() -> {
            try {
                r.run();
            } catch (RuntimeException | OutOfMemoryError e) {
                errors.accept(e);
            }
        });
        try {
            pool.execute(job);
            return () -> {
                job.cancel();
                pool.remove(job);
            };
        } catch (RejectedExecutionException e) {
            if (rejected != null) rejected.accept(e);
            return Cancel.NONE;
        }
    }

    private static ThreadPoolExecutor pool(String name, int threads, int queue, int priority) {
        ThreadPoolExecutor p = new ThreadPoolExecutor(threads, threads, IDLE_SECONDS, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queue), r -> {
            Thread t = new Thread(r, name);
            t.setPriority(priority);
            t.setDaemon(true);
            return t;
        });
        p.allowCoreThreadTimeOut(true);
        return p;
    }

    /** A piece of work that can be cancelled before or while it runs. */
    private static final class Job implements Runnable, Cancel {
        private final Runnable body;
        private Thread runner;
        volatile boolean cancelled;

        Job(Runnable body) {
            this.body = body;
        }

        @Override
        public void run() {
            synchronized (this) {
                if (cancelled) return;
                runner = Thread.currentThread();
            }
            try {
                body.run();
            } finally {
                synchronized (this) {
                    runner = null;
                    // Do not let a late cancel disturb the next job of this thread.
                    if (cancelled) Thread.interrupted();
                }
            }
        }

        @Override
        public synchronized void cancel() {
            cancelled = true;
            if (runner != null && runner != Thread.currentThread()) runner.interrupt();
        }
    }
}
