/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** What a widget is doing, for diagnostics. It can hold no personal data: the reason is a fixed code. */
public final class WidgetState {
    public enum Status {
        /** Shows live or valid data. */
        OK,
        /** Working on it: searching, connecting, loading. */
        WAITING,
        /** The user has to do something first: permission, file, adapter. */
        NEEDS_SETUP,
        /** Something went wrong. */
        ERROR,
        /** Set by the runner, not by widgets. */
        NOT_CREATED, HIDDEN, FAILED
    }

    public final Status status;
    public final String code;

    private WidgetState(Status status, String code) {
        this.status = status;
        this.code = code;
    }

    /** @param code short fixed reason such as "no_permission": only a to z and underscore, or empty */
    public static WidgetState of(Status status, String code) {
        return new WidgetState(status, cleanCode(code));
    }

    public static WidgetState ok() {
        return new WidgetState(Status.OK, "");
    }

    /** Anything that is not a plain code is replaced, so that a value can never reach the diagnostics file. */
    static String cleanCode(String code) {
        return code != null && code.matches("[a-z_]{0,40}") ? code : "not_a_code";
    }

    @Override
    public String toString() {
        return code.isEmpty() ? status.name() : status.name() + " " + code;
    }
}
