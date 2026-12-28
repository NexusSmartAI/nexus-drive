/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Adds facts of a package to the diagnostics file. */
public interface DiagnosticsSource {
    void collect(Out out);

    /** Accepts only numbers, yes/no and fixed codes, so that no text from outside can get in. */
    interface Out {
        void number(String name, long value);

        void flag(String name, boolean value);

        /** @param code only a to z and underscore, at most 40 characters */
        void code(String name, String code);
    }
}
