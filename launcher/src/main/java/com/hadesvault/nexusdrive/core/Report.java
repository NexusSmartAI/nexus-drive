/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.Map;

/** Builds the text of the diagnostics file. */
final class Report implements DiagnosticsSource.Out {
    private final StringBuilder out = new StringBuilder(4096);

    void line(String name, Object value) {
        out.append(name).append(": ").append(value).append('\n');
    }

    void title(String title) {
        out.append("\n[").append(title).append("]\n");
    }

    void states(Map<String, WidgetState> states) {
        title("widgets");
        for (Map.Entry<String, WidgetState> e : states.entrySet()) line(e.getKey(), e.getValue());
    }

    /** One broken source must not spoil the report. */
    void source(String name, DiagnosticsSource source) {
        title(name);
        try {
            source.collect(this);
        } catch (RuntimeException e) {
            line("failed", e.getClass().getName());
        }
    }

    void text(String text) {
        out.append(text);
    }

    @Override
    public void number(String name, long value) {
        line(WidgetState.cleanCode(name), value);
    }

    @Override
    public void flag(String name, boolean value) {
        line(WidgetState.cleanCode(name), value ? "yes" : "no");
    }

    @Override
    public void code(String name, String code) {
        line(WidgetState.cleanCode(name), WidgetState.cleanCode(code));
    }

    @Override
    public String toString() {
        return out.toString();
    }
}
