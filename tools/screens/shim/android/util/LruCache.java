/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.util;

import java.util.LinkedHashMap;
import java.util.Map;

public class LruCache<K, V> {
    private final Map<K, V> all = new LinkedHashMap<>();

    public LruCache(int max) {
    }

    public final synchronized V get(K k) {
        return all.get(k);
    }

    public final synchronized V put(K k, V v) {
        return all.put(k, v);
    }

    public final synchronized V remove(K k) {
        return all.remove(k);
    }

    public final synchronized void evictAll() {
        all.clear();
    }

    protected int sizeOf(K k, V v) {
        return 1;
    }
}
