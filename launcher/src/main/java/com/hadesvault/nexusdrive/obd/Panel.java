/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.view.View;

/** One page of the OBD screen. All calls on the main thread. */
interface Panel {
    View view();

    /** The page can be seen: ask for what it needs. */
    void show();

    /** Something on the link's board has changed. */
    void refresh();

    /** The page cannot be seen any more. */
    void hide();
}
