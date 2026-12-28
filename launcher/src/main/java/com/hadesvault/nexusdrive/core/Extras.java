/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Loads feature modules that a variant of this app brings along. This app names none, see values/core_extras.xml. */
final class Extras {
    private Extras() {
    }

    /** A module that is missing or broken is reported like any other; it stops nothing else. */
    static void add(Registry registry, String... classNames) {
        for (String name : classNames) registry.add("extra", r -> module(name).register(r));
    }

    private static FeatureModule module(String name) {
        try {
            return (FeatureModule) Class.forName(name).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
