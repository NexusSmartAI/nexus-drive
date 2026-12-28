/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.ArrayList;
import java.util.List;

/** A list of listeners that may be changed while it is being called. Main thread only. */
public final class Listeners {
    private final List<Entry> entries = new ArrayList<>();

    private static final class Entry {
        final Runnable body;
        boolean active = true;

        Entry(Runnable body) {
            this.body = body;
        }
    }

    public Cancel add(Runnable r) {
        Entry e = new Entry(r);
        entries.add(e);
        return () -> {
            e.active = false;
            entries.remove(e);
        };
    }

    public void fire() {
        for (Entry e : entries.toArray(new Entry[0])) {
            if (e.active) e.body.run();
        }
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
