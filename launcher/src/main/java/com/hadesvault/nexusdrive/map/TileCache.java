/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Keeps the tiles used last within a fixed number of bytes. Lookups with a changing key are done for each
 * frame, so the key is written into one reused object. One thread only.
 */
final class TileCache<T> {
    private static final class Id {
        long value;

        @Override
        public boolean equals(Object o) {
            return o instanceof Id && ((Id) o).value == value;
        }

        @Override
        public int hashCode() {
            return Long.hashCode(value * 0x9E3779B97F4A7C15L);
        }
    }

    private static final class Entry<T> {
        final Id id = new Id();
        T value;
        int bytes;
        Entry<T> newer;
        Entry<T> older;
    }

    private final Map<Id, Entry<T>> map = new HashMap<>();
    private final Id probe = new Id();
    private final Consumer<T> dropped;
    private final long limit;
    private Entry<T> newest;
    private Entry<T> oldest;
    private long bytes;

    /** @param dropped gets each value that is thrown out */
    TileCache(long limit, Consumer<T> dropped) {
        this.limit = limit;
        this.dropped = dropped;
    }

    /** Marks the tile as used. */
    T get(long key) {
        probe.value = key;
        Entry<T> e = map.get(probe);
        if (e == null) return null;
        if (e != newest) {
            unlink(e);
            link(e);
        }
        return e.value;
    }

    void put(long key, T value, int size) {
        probe.value = key;
        Entry<T> old = map.get(probe);
        if (old != null) remove(old);
        Entry<T> e = new Entry<>();
        e.id.value = key;
        e.value = value;
        e.bytes = size;
        map.put(e.id, e);
        link(e);
        bytes += size;
        shrink(limit);
    }

    /** Throws out one value, if it is still the one under this key. */
    void remove(long key, T value) {
        probe.value = key;
        Entry<T> e = map.get(probe);
        if (e != null && e.value == value) remove(e);
    }

    /** Throws out the oldest tiles until at most this many bytes are left. */
    void shrink(long to) {
        while (bytes > to && oldest != null) remove(oldest);
    }

    void clear() {
        while (oldest != null) remove(oldest);
    }

    long bytes() {
        return bytes;
    }

    int count() {
        return map.size();
    }

    private void remove(Entry<T> e) {
        map.remove(e.id);
        unlink(e);
        bytes -= e.bytes;
        dropped.accept(e.value);
    }

    private void link(Entry<T> e) {
        e.older = newest;
        e.newer = null;
        if (newest != null) newest.newer = e;
        newest = e;
        if (oldest == null) oldest = e;
    }

    private void unlink(Entry<T> e) {
        if (e.newer != null) e.newer.older = e.older;
        else newest = e.older;
        if (e.older != null) e.older.newer = e.newer;
        else oldest = e.newer;
    }
}
