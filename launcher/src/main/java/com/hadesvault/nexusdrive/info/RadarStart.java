/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * Allows one start of Radar without a tap in each start of the player. The number of that start is saved, because Android
 * may end the launcher and start it again: a Radar that the user has stopped must stay stopped then too.
 */
final class RadarStart {
    private RadarStart() {
    }

    /** Whether this answer uses up the one start: Radar is stopped, or it runs already. */
    static boolean counts(RadarSign sign) {
        return sign == RadarSign.STOPPED || sign == RadarSign.LIVE || sign == RadarSign.NO_PICTURE;
    }

    /**
     * @param boot     number of starts of the player, -1 when Android does not say; then only a tap starts Radar
     * @param lastBoot the one in which an answer has counted
     */
    static boolean now(RadarSign sign, long boot, long lastBoot) {
        return sign == RadarSign.STOPPED && boot >= 0 && boot != lastBoot;
    }
}
