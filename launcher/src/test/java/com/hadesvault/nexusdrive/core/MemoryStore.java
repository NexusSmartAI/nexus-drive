/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.HashMap;
import java.util.Map;

/** Settings store for tests of all packages: new Settings(new MemoryStore()). */
public final class MemoryStore implements Settings.Store {
    public final Map<String, String> values = new HashMap<>();

    @Override
    public String get(String name) {
        return values.get(name);
    }

    @Override
    public void put(String name, String value) {
        if (value == null) values.remove(name);
        else values.put(name, value);
    }
}
