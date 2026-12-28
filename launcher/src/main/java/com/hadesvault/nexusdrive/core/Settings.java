/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.HashMap;
import java.util.Map;

/** Typed settings. Reading is allowed on any thread; writing and listening only on the main thread. */
public final class Settings {
    /** Where the texts are kept. Android's implementation is PrefsStore. */
    public interface Store {
        String get(String name);

        /** A null value removes the entry. */
        void put(String name, String value);
    }

    private final Store store;
    private final Map<String, Listeners> listeners = new HashMap<>();

    public Settings(Store store) {
        this.store = store;
    }

    public <T> T get(Key<T> key) {
        return key.decode(store.get(key.name));
    }

    /** Saves a value. Listeners are called at once, but only if the stored text has changed. */
    public <T> void set(Key<T> key, T value) {
        String text = key.format(value);
        if (text.equals(store.get(key.name))) return;
        store.put(key.name, text);
        tell(key);
    }

    public void reset(Key<?> key) {
        if (store.get(key.name) == null) return;
        store.put(key.name, null);
        tell(key);
    }

    /** Calls r after each change of the key, until cancelled. */
    public Cancel listen(Key<?> key, Runnable r) {
        return listeners.computeIfAbsent(key.name, n -> new Listeners()).add(r);
    }

    private void tell(Key<?> key) {
        Listeners list = listeners.get(key.name);
        if (list != null) list.fire();
    }
}
