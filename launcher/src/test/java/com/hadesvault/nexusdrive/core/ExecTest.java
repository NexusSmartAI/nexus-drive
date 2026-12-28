/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ExecTest {
    /** Only a limit for a hanging test: a busy computer may be slow to start a thread. */
    private static final long WAIT_S = 60;

    private final BlockingQueue<Runnable> posted = new LinkedBlockingQueue<>();
    private final BlockingQueue<Throwable> errors = new LinkedBlockingQueue<>();
    private final Exec exec = new Exec(new Exec.Main() {
        @Override
        public void post(Runnable r) {
            posted.add(r);
        }

        @Override
        public void postDelayed(Runnable r, long delayMs) {
            posted.add(r);
        }

        @Override
        public void remove(Runnable r) {
            posted.remove(r);
        }
    }, errors::add);

    private void runMain() throws InterruptedException {
        Runnable r = posted.poll(WAIT_S, TimeUnit.SECONDS);
        assertTrue("nothing was posted", r != null);
        r.run();
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(WAIT_S, TimeUnit.SECONDS));
    }

    @Test
    public void loadDeliversOnMain() throws Exception {
        List<Object> got = new ArrayList<>();
        exec.load(() -> 7, got::add, got::add);
        runMain();
        IOException fault = new IOException();
        exec.load(() -> {
            throw fault;
        }, got::add, got::add);
        runMain();
        assertEquals(7, got.get(0));
        assertSame(fault, got.get(1));
        assertTrue(errors.isEmpty());
    }

    @Test
    public void cancelledLoadIsNotDelivered() throws Exception {
        List<Object> got = new ArrayList<>();
        Cancel c = exec.load(() -> 7, got::add, got::add);
        Runnable delivery = posted.poll(WAIT_S, TimeUnit.SECONDS);
        assertTrue("nothing was posted", delivery != null);
        c.cancel();
        delivery.run();
        assertTrue(got.isEmpty());
    }

    @Test
    public void runtimeFaultsAreReportedAndTheThreadsLiveOn() throws Exception {
        exec.io(() -> {
            throw new IllegalStateException();
        });
        assertTrue(errors.poll(WAIT_S, TimeUnit.SECONDS) instanceof IllegalStateException);
        CountDownLatch ran = new CountDownLatch(1);
        exec.io(ran::countDown);
        await(ran);
    }

    @Test
    public void lackOfMemoryFailsOnlyThatWork() throws Exception {
        List<Object> got = new ArrayList<>();
        OutOfMemoryError fault = new OutOfMemoryError("test");
        exec.load(() -> {
            throw fault;
        }, got::add, got::add);
        runMain();
        assertTrue(got.get(0) instanceof IOException);
        assertSame(fault, errors.poll(WAIT_S, TimeUnit.SECONDS));
        exec.lane("memory", 1).run(() -> {
            throw fault;
        });
        assertSame(fault, errors.poll(WAIT_S, TimeUnit.SECONDS));
    }

    @Test
    public void hangingNetworkDoesNotHoldUpTheDisk() throws Exception {
        CountDownLatch hang = new CountDownLatch(1);
        CountDownLatch busy = new CountDownLatch(Exec.NET_THREADS);
        List<Cancel> open = new ArrayList<>();
        for (int i = 0; i < Exec.NET_THREADS; i++) {
            open.add(exec.fetch(() -> {
                busy.countDown();
                return hang.await(WAIT_S, TimeUnit.SECONDS);
            }, x -> { }, x -> { }));
        }
        await(busy);
        List<Object> got = new ArrayList<>();
        exec.load(() -> 7, got::add, got::add);
        runMain();
        assertEquals(7, got.get(0));
        for (Cancel c : open) c.cancel();
    }

    @Test
    public void laneCanBeClearedAndUsedAgain() throws Exception {
        Exec.Lane lane = exec.lane("test", 1);
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch stopped = new CountDownLatch(1);
        AtomicBoolean second = new AtomicBoolean();
        lane.run(() -> {
            started.countDown();
            try {
                Thread.sleep(60000);
            } catch (InterruptedException e) {
                stopped.countDown();
            }
        });
        await(started);
        lane.run(() -> second.set(true));
        assertSame("queue is full", Cancel.NONE, lane.run(() -> { }));
        lane.clear();
        await(stopped);
        CountDownLatch third = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        lane.run(() -> {
            interrupted.set(Thread.currentThread().isInterrupted());
            third.countDown();
        });
        await(third);
        assertFalse(second.get());
        assertFalse(interrupted.get());
    }
}
