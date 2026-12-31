/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CrashTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();
    private long now;

    /** Each call stands for a new process. */
    private CrashLog start() {
        return new CrashLog(folder.getRoot(), () -> now);
    }

    private void crashAt(long ms) {
        now = ms;
        start().crash("main", new IllegalStateException("x"));
    }

    @Test
    public void rule() {
        assertFalse(SafeMode.needed(new long[] {1, 2}));
        assertTrue(SafeMode.needed(new long[] {0, 60000, 120000}));
        assertFalse(SafeMode.needed(new long[] {0, 60000, 120001}));
        assertTrue(SafeMode.needed(new long[] {0, 900000, 900001, 900002}));
        // The player was restarted between the crashes.
        assertFalse(SafeMode.needed(new long[] {50000, 60000, 1000}));
    }

    @Test
    public void safeModeAfterThreeCrashesThenNormalAgain() {
        crashAt(1000);
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
        crashAt(2000);
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
        crashAt(3000);
        assertEquals(CrashLog.Start.SAFE, start().takeStart());
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
    }

    private void threeCrashes(long ms) {
        for (int i = 0; i < 3; i++) {
            assertEquals(CrashLog.Start.NORMAL, start().takeStart());
            crashAt(ms + i * 1000);
        }
    }

    @Test
    public void aCrashInSafeModeLeadsToThePlainPageUntilTryAgain() {
        threeCrashes(1000);
        CrashLog safe = start();
        assertEquals(CrashLog.Start.SAFE, safe.takeStart());
        safe.safeModeBegins();
        crashAt(4000);
        assertEquals(CrashLog.Start.PLAIN, start().takeStart());
        assertEquals("also when Android ends that process", CrashLog.Start.PLAIN, start().takeStart());
        start().tryAgain();
        // The crash of safe mode does not count any more, and the whole way can be gone again.
        threeCrashes(5000);
        assertEquals(CrashLog.Start.SAFE, start().takeStart());
    }

    /** For example a fault of native code, which no handler of ours sees. */
    @Test
    public void theMarkNeedsNoCrashThatWasHeard() {
        start().safeModeBegins();
        assertEquals(CrashLog.Start.PLAIN, start().takeStart());
    }

    @Test
    public void safeModeThatWasSeenIsFollowedByANormalStart() {
        threeCrashes(1000);
        CrashLog safe = start();
        assertEquals(CrashLog.Start.SAFE, safe.takeStart());
        safe.safeModeBegins();
        safe.safeModeSeen();
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
    }

    @Test
    public void aNormalStartWritesNothing() {
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
        assertEquals(0, folder.getRoot().list().length);
    }

    @Test
    public void handledFaultsDoNotCount() {
        CrashLog log = start();
        for (int i = 0; i < 5; i++) log.note("test", new RuntimeException());
        assertEquals(CrashLog.Start.NORMAL, start().takeStart());
        assertTrue(log.read().contains("handled in test"));
    }

    @Test
    public void privateMessagesAreDropped() {
        String s = CrashLog.trace(new IllegalStateException("lat 6.9271", new NullPointerException("null array")));
        assertFalse(s.contains("6.9271"));
        assertTrue(s.contains("java.lang.IllegalStateException"));
        assertTrue(s.contains("caused by java.lang.NullPointerException: null array"));
        assertTrue(s.contains("CrashTest"));
    }

    @Test
    public void fileStaysSmallAndKeepsTheNewest() {
        for (int i = 0; i < 100; i++) {
            now = i * 1000000L;
            start().crash("t" + i, new IllegalStateException());
        }
        String s = start().read();
        assertTrue(s.length() <= CrashLog.MAX_BYTES);
        assertTrue(s.startsWith("== "));
        assertTrue(s.contains("CRASH in t99,"));
        start().clear();
        assertEquals("", start().read());
    }
}
