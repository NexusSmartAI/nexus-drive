/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.content.pm.PackageManager;

/** Asks for permissions and notices when Android has stopped asking, so that a tap never seems to do nothing. */
public final class PermissionQuestion {
    /** An answer this quick comes from Android itself, not from a person. */
    static final long NOT_SHOWN_MS = 400;
    private long askedAt = -1;

    public void ask(Activity a, int code, String... permissions) {
        askedAt = Core.elapsed();
        a.requestPermissions(permissions, code);
    }

    /** Call it with every answer. True when the question was not shown at all: only Android's settings help then. */
    public boolean blocked(Activity a, String[] permissions, int[] results) {
        long since = askedAt < 0 ? Long.MAX_VALUE : Core.elapsed() - askedAt;
        askedAt = -1;
        boolean mayAskAgain = false;
        for (String s : permissions) mayAskAgain |= a.shouldShowRequestPermissionRationale(s);
        return blocked(granted(results), permissions.length, since, mayAskAgain);
    }

    public static boolean granted(int[] results) {
        for (int r : results) {
            if (r != PackageManager.PERMISSION_GRANTED) return false;
        }
        return results.length > 0;
    }

    static boolean blocked(boolean granted, int count, long sinceMs, boolean mayAskAgain) {
        return !granted && count > 0 && !mayAskAgain && sinceMs < NOT_SHOWN_MS;
    }
}
