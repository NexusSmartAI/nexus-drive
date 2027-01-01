/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Settings;

/**
 * Which pages are shown when home opens. After each start of the player they are the first ones, Radar and the 360 view. Until
 * the next start the choice of the user stays, also when Android ends and restarts the app in between.
 * Many players only sleep when the car is switched off, so a longer sleep counts as a start too. Free of Android types.
 */
final class PageMemory {
    static final long SLEEP_MS = 60_000;

    private PageMemory() {
    }

    /**
     * @param boot  number of starts of the player, -1 when Android does not say
     * @param slept how long the player has slept since its start, in milliseconds
     * @return widget IDs with a space between them, one for each place with pages; a place without one shows its first page
     */
    static String now(Settings settings, long boot, long slept) {
        boolean sameRun = boot >= 0 && boot == settings.get(HomeKeys.PAGE_BOOT)
                && slept - settings.get(HomeKeys.PAGE_SLEPT) < SLEEP_MS;
        return sameRun ? settings.get(HomeKeys.PAGE) : "";
    }

    static void chosen(Settings settings, String widgetIds, long boot, long slept) {
        settings.set(HomeKeys.PAGE, widgetIds);
        settings.set(HomeKeys.PAGE_BOOT, boot);
        settings.set(HomeKeys.PAGE_SLEPT, slept);
    }
}
