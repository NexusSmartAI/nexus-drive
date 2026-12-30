/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PermissionQuestion;

/** Asks for permissions and explains the way on when Android has stopped asking. */
final class PermissionAsk {
    private final PermissionQuestion question = new PermissionQuestion();

    void ask(Activity a, int code, String... permissions) {
        question.ask(a, code, permissions);
    }

    /** Call it with every answer. @return whether everything is granted */
    boolean answered(Activity a, Palette p, String[] permissions, int[] results) {
        explained(a, p, permissions, results, () -> { });
        return PermissionQuestion.granted(results);
    }

    /** @param after when the explanation has gone. @return whether there is one */
    boolean explained(Activity a, Palette p, String[] permissions, int[] results, Runnable after) {
        boolean blocked = question.blocked(a, permissions, results);
        if (blocked) {
            new Sheet(a, p, a.getString(R.string.home_blocked_title))
                    .text(a.getString(R.string.home_blocked_text))
                    .button(a.getString(R.string.home_cancel), false, true, () -> { })
                    .button(a.getString(R.string.home_app_permissions), true, true,
                            () -> HomeApps.openAppInfo(a, a.getPackageName()))
                    .gone(after)
                    .show();
        }
        return blocked;
    }
}
